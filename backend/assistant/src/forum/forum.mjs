import { createHash, randomUUID } from 'node:crypto';
import { FORUM_LIMITS, MACHINE_ID, parseReply, parseTopic } from './moderation.mjs';

/**
 * Forum communautaire : sujets par machine (style facultatif), réponses, signalements.
 * - L'identifiant de l'auteur n'est jamais stocké : seulement son empreinte salée (auteur, signalements).
 * - Un message est masqué au N-ième signalement (réglage admin, 3 par défaut) ; l'admin peut le supprimer ou le rétablir.
 * - Sujets épinglés (en tête de liste) et verrouillés (plus de réponses) par l'admin.
 * - Limites par auteur et par jour, mode du forum (ouvert, lecture seule, fermé) et mots interdits : réglages admin.
 */
export function createForum({
  store, salt = 'lma-forum', now = () => Date.now(), limits = FORUM_LIMITS, settings = async () => ({}),
}) {
  const hash = (who) => createHash('sha256').update(`${salt}:${who}`).digest('hex').slice(0, 32);
  const counters = new Map();
  const take = (kind, who, max) => {
    const key = `${kind}:${who}:${new Date(now()).toISOString().slice(0, 10)}`;
    const used = counters.get(key) ?? 0;
    if (used >= max) return false;
    counters.set(key, used + 1);
    if (counters.size > 50_000) counters.clear(); // garde-fou mémoire
    return true;
  };
  const current = async () => {
    const s = await settings();
    return {
      ...limits,
      topicsPerDay: s.topicsPerDay ?? limits.topicsPerDay,
      repliesPerDay: s.repliesPerDay ?? limits.repliesPerDay,
      hideAfterReports: s.hideAfterReports ?? limits.hideAfterReports,
      bannedWords: s.bannedWords ?? [],
      forumMode: s.forumMode ?? 'open',
    };
  };
  const visible = (x) => x && !x.hidden && !x.deleted;
  const publicTopic = (t, me) => ({
    id: t.id, machineId: t.machineId, style: t.style ?? null, title: t.title, body: t.body, author: t.author,
    createdAt: t.createdAt, lastActivity: t.lastActivity, replyCount: t.replyCount ?? 0, mine: t.authorHash === me,
    pinned: !!t.pinned, locked: !!t.locked,
  });
  const publicReply = (r, me) => ({ id: r.id, topicId: r.topicId, body: r.body, author: r.author, createdAt: r.createdAt, mine: r.authorHash === me });
  const fail = (status, code, message) => ({ ok: false, status, code, message });
  const closed = (mode, writing) =>
    (mode === 'closed' ? fail(403, 'forum_closed', 'Le forum est fermé pour le moment.')
      : writing && mode === 'readonly' ? fail(403, 'forum_readonly', 'Le forum est en lecture seule pour le moment.') : null);
  const getItem = (kind, id) => (kind === 'topic' ? store.getTopic(id) : store.getReply(id));
  const putItem = (kind, x) => (kind === 'topic' ? store.putTopic(x) : store.putReply(x));

  return {
    storeName: store.name,
    /** Empreinte stockée pour un auteur (« acct:<id> » pour un compte, sinon l'identifiant d'installation). */
    hashOf: hash,

    async list(who, machineId, style = null) {
      if (!MACHINE_ID.test(machineId ?? '')) return fail(400, 'invalid_request', 'Machine inconnue.');
      const c = await current();
      const blocked = closed(c.forumMode, false);
      if (blocked) return blocked;
      const me = hash(who);
      const topics = (await store.listTopics(machineId))
        .filter(visible)
        .filter((t) => !style || t.style === style)
        .sort((a, b) => (b.pinned ? 1 : 0) - (a.pinned ? 1 : 0) || b.lastActivity - a.lastActivity)
        .slice(0, c.pageSize);
      return { ok: true, value: { topics: topics.map((t) => publicTopic(t, me)), forumMode: c.forumMode } };
    },

    async get(who, topicId, { admin = false } = {}) {
      const c = await current();
      const blocked = admin ? null : closed(c.forumMode, false);
      if (blocked) return blocked;
      const t = await store.getTopic(topicId);
      if (!t || t.deleted || (t.hidden && !admin)) return fail(404, 'not_found', 'Sujet introuvable ou masqué.');
      const me = hash(who);
      const replies = (await store.listReplies(topicId)).filter((r) => !r.deleted && (admin || !r.hidden)).sort((a, b) => a.createdAt - b.createdAt);
      return { ok: true, value: { topic: publicTopic(t, me), replies: replies.map((r) => publicReply(r, me)), forumMode: c.forumMode } };
    },

    async createTopic(who, input, { admin = false } = {}) {
      const c = await current();
      const blocked = admin ? null : closed(c.forumMode, true);
      if (blocked) return blocked;
      const parsed = parseTopic(input, c.bannedWords);
      if (!parsed.ok) return fail(422, 'rejected', parsed.message);
      const me = hash(who);
      if (!admin && !take('topic', me, c.topicsPerDay)) return fail(429, 'forum_limit', `Limite de ${c.topicsPerDay} sujets par jour atteinte.`);
      const t = now();
      const topic = {
        id: randomUUID(), ...parsed.value, authorHash: me, createdAt: t, lastActivity: t, replyCount: 0,
        reports: [], flagged: false, hidden: false, deleted: false, pinned: false, locked: false,
      };
      await store.putTopic(topic);
      return { ok: true, value: { topic: publicTopic(topic, me) } };
    },

    async reply(who, topicId, input, { admin = false } = {}) {
      const c = await current();
      const blocked = admin ? null : closed(c.forumMode, true);
      if (blocked) return blocked;
      const topic = await store.getTopic(topicId);
      if (!visible(topic)) return fail(404, 'not_found', 'Sujet introuvable ou masqué.');
      if (topic.locked && !admin) return fail(403, 'topic_locked', 'Ce sujet est verrouillé : plus de nouvelles réponses.');
      const parsed = parseReply(input, c.bannedWords);
      if (!parsed.ok) return fail(422, 'rejected', parsed.message);
      const me = hash(who);
      if (!admin && !take('reply', me, c.repliesPerDay)) return fail(429, 'forum_limit', `Limite de ${c.repliesPerDay} réponses par jour atteinte.`);
      const t = now();
      const reply = {
        id: randomUUID(), topicId, machineId: topic.machineId, ...parsed.value, authorHash: me, createdAt: t,
        reports: [], flagged: false, hidden: false, deleted: false,
      };
      await store.putReply(reply);
      await store.putTopic({ ...topic, lastActivity: t, replyCount: (topic.replyCount ?? 0) + 1 });
      return { ok: true, value: { reply: publicReply(reply, me) } };
    },

    /** Signalement : un auteur compte une fois ; le message passe dans la file de modération, masqué au seuil. */
    async report(who, kind, id) {
      if (kind !== 'topic' && kind !== 'reply') return fail(400, 'invalid_request', 'Type inconnu.');
      const c = await current();
      const item = await getItem(kind, id);
      if (!visible(item)) return fail(404, 'not_found', 'Message introuvable.');
      const me = hash(who);
      if (item.authorHash === me) return fail(422, 'rejected', 'Tu ne peux pas signaler ton propre message.');
      if (!take('report', me, c.reportsPerDay)) return fail(429, 'forum_limit', 'Trop de signalements aujourd\'hui.');
      const reports = [...new Set([...(item.reports ?? []), me])];
      const hidden = reports.length >= c.hideAfterReports;
      await putItem(kind, { ...item, reports, hidden, flagged: true });
      return { ok: true, value: { hidden } };
    },

    // ---- Administration ----
    /** File de modération : messages signalés ou masqués, non traités. */
    async flaggedItems() {
      const items = await store.listFlagged();
      const out = [];
      for (const x of items) {
        const kind = x.topicId ? 'reply' : 'topic';
        const topic = kind === 'reply' ? await store.getTopic(x.topicId) : x;
        out.push({
          kind, id: x.id, topicId: kind === 'reply' ? x.topicId : x.id, topicTitle: topic?.title ?? '', machineId: x.machineId,
          title: kind === 'topic' ? x.title : null, body: x.body, author: x.author, reports: (x.reports ?? []).length,
          hidden: !!x.hidden, createdAt: x.createdAt,
        });
      }
      out.sort((a, b) => b.reports - a.reports || b.createdAt - a.createdAt);
      return { ok: true, value: { items: out } };
    },
    /** Compatibilité : ancienne route admin par clé. */
    async hiddenItems() {
      const r = await this.flaggedItems();
      return { ok: true, value: { items: r.value.items.filter((x) => x.hidden) } };
    },
    async moderate(kind, id, action) {
      if (kind !== 'topic' && kind !== 'reply') return fail(400, 'invalid_request', 'Type inconnu.');
      const item = await getItem(kind, id);
      if (!item) return fail(404, 'not_found', 'Message introuvable.');
      const topicOnly = ['pin', 'unpin', 'lock', 'unlock'];
      if (topicOnly.includes(action) && kind !== 'topic') return fail(400, 'invalid_request', 'Action réservée aux sujets.');
      const changes = {
        delete: { deleted: true, hidden: true, flagged: false, body: '', ...(kind === 'topic' ? { title: '[supprimé]', pinned: false } : {}) },
        restore: { hidden: false, flagged: false, reports: [] },
        dismiss: { flagged: false },
        pin: { pinned: true },
        unpin: { pinned: false },
        lock: { locked: true },
        unlock: { locked: false },
      }[action];
      if (!changes) return fail(400, 'invalid_request', 'Action inconnue.');
      await putItem(kind, { ...item, ...changes });
      if (action === 'delete' && kind === 'reply') {
        const topic = await store.getTopic(item.topicId);
        if (topic && !item.deleted) await store.putTopic({ ...topic, replyCount: Math.max(0, (topic.replyCount ?? 1) - 1) });
      }
      return { ok: true, value: { id, action } };
    },
  };
}
