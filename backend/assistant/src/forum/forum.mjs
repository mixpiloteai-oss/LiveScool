import { createHash, randomUUID } from 'node:crypto';
import { FORUM_LIMITS, MACHINE_ID, parseReply, parseTopic } from './moderation.mjs';

/**
 * Forum communautaire : sujets par machine (style facultatif), réponses, signalements.
 * - L'identifiant d'installation n'est jamais stocké : seulement son empreinte salée (auteur, signalements).
 * - Un message est masqué au 3e signalement d'appareils différents ; l'admin peut le supprimer ou le rétablir.
 * - Limites par appareil et par jour : sujets, réponses, signalements.
 */
export function createForum({ store, salt = 'lma-forum', now = () => Date.now(), limits = FORUM_LIMITS }) {
  const hash = (installId) => createHash('sha256').update(`${salt}:${installId}`).digest('hex').slice(0, 32);
  const counters = new Map();
  const take = (kind, who, max) => {
    const key = `${kind}:${who}:${new Date(now()).toISOString().slice(0, 10)}`;
    const used = counters.get(key) ?? 0;
    if (used >= max) return false;
    counters.set(key, used + 1);
    if (counters.size > 50_000) counters.clear(); // garde-fou mémoire
    return true;
  };
  const visible = (x) => x && !x.hidden && !x.deleted;
  const publicTopic = (t, me) => ({
    id: t.id, machineId: t.machineId, style: t.style ?? null, title: t.title, body: t.body, author: t.author,
    createdAt: t.createdAt, lastActivity: t.lastActivity, replyCount: t.replyCount ?? 0, mine: t.authorHash === me,
  });
  const publicReply = (r, me) => ({ id: r.id, topicId: r.topicId, body: r.body, author: r.author, createdAt: r.createdAt, mine: r.authorHash === me });
  const fail = (status, code, message) => ({ ok: false, status, code, message });

  return {
    storeName: store.name,
    /** Empreinte stockée pour un auteur (« acct:<id> » pour un compte, sinon l'identifiant d'installation). */
    hashOf: hash,

    async list(installId, machineId, style = null) {
      if (!MACHINE_ID.test(machineId ?? '')) return fail(400, 'invalid_request', 'Machine inconnue.');
      const me = hash(installId);
      const topics = (await store.listTopics(machineId))
        .filter(visible)
        .filter((t) => !style || t.style === style)
        .sort((a, b) => b.lastActivity - a.lastActivity)
        .slice(0, limits.pageSize);
      return { ok: true, value: { topics: topics.map((t) => publicTopic(t, me)) } };
    },

    async get(installId, topicId) {
      const t = await store.getTopic(topicId);
      if (!visible(t)) return fail(404, 'not_found', 'Sujet introuvable ou masqué.');
      const me = hash(installId);
      const replies = (await store.listReplies(topicId)).filter(visible).sort((a, b) => a.createdAt - b.createdAt);
      return { ok: true, value: { topic: publicTopic(t, me), replies: replies.map((r) => publicReply(r, me)) } };
    },

    async createTopic(installId, input) {
      const parsed = parseTopic(input);
      if (!parsed.ok) return fail(422, 'rejected', parsed.message);
      const me = hash(installId);
      if (!take('topic', me, limits.topicsPerDay)) return fail(429, 'forum_limit', `Limite de ${limits.topicsPerDay} sujets par jour atteinte.`);
      const t = now();
      const topic = { id: randomUUID(), ...parsed.value, authorHash: me, createdAt: t, lastActivity: t, replyCount: 0, reports: [], hidden: false, deleted: false };
      await store.putTopic(topic);
      return { ok: true, value: { topic: publicTopic(topic, me) } };
    },

    async reply(installId, topicId, input) {
      const topic = await store.getTopic(topicId);
      if (!visible(topic)) return fail(404, 'not_found', 'Sujet introuvable ou masqué.');
      const parsed = parseReply(input);
      if (!parsed.ok) return fail(422, 'rejected', parsed.message);
      const me = hash(installId);
      if (!take('reply', me, limits.repliesPerDay)) return fail(429, 'forum_limit', `Limite de ${limits.repliesPerDay} réponses par jour atteinte.`);
      const t = now();
      const reply = { id: randomUUID(), topicId, machineId: topic.machineId, ...parsed.value, authorHash: me, createdAt: t, reports: [], hidden: false, deleted: false };
      await store.putReply(reply);
      await store.putTopic({ ...topic, lastActivity: t, replyCount: (topic.replyCount ?? 0) + 1 });
      return { ok: true, value: { reply: publicReply(reply, me) } };
    },

    /** Signalement : un appareil compte une fois ; masqué à partir de [limits.hideAfterReports]. */
    async report(installId, kind, id) {
      const isTopic = kind === 'topic';
      if (!isTopic && kind !== 'reply') return fail(400, 'invalid_request', 'Type inconnu.');
      const item = await (isTopic ? store.getTopic(id) : store.getReply(id));
      if (!visible(item)) return fail(404, 'not_found', 'Message introuvable.');
      const me = hash(installId);
      if (item.authorHash === me) return fail(422, 'rejected', 'Tu ne peux pas signaler ton propre message.');
      if (!take('report', me, limits.reportsPerDay)) return fail(429, 'forum_limit', 'Trop de signalements aujourd\'hui.');
      const reports = [...new Set([...(item.reports ?? []), me])];
      const hidden = reports.length >= limits.hideAfterReports;
      await (isTopic ? store.putTopic : store.putReply)({ ...item, reports, hidden });
      return { ok: true, value: { hidden } };
    },

    // ---- Administration (clé admin côté serveur) ----
    async hiddenItems() {
      const items = await store.listHidden();
      return { ok: true, value: { items: items.map((x) => ({ kind: x.title ? 'topic' : 'reply', id: x.id, machineId: x.machineId, title: x.title ?? null, body: x.body, author: x.author, reports: (x.reports ?? []).length })) } };
    },
    async moderate(kind, id, action) {
      const isTopic = kind === 'topic';
      const item = await (isTopic ? store.getTopic(id) : store.getReply(id));
      if (!item) return fail(404, 'not_found', 'Message introuvable.');
      const next = action === 'delete' ? { ...item, deleted: true, hidden: true, body: '', title: isTopic ? '[supprimé]' : undefined }
        : action === 'restore' ? { ...item, hidden: false, reports: [] }
          : null;
      if (!next) return fail(400, 'invalid_request', 'Action inconnue (delete, restore).');
      if (!isTopic) delete next.title;
      await (isTopic ? store.putTopic : store.putReply)(next);
      return { ok: true, value: { id, action } };
    },
  };
}
