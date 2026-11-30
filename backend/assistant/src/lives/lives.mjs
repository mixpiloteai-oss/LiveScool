import { randomUUID } from 'node:crypto';
import { MACHINE_ID, parseReply, rejectReason } from '../forum/moderation.mjs';
import { sniffAudio } from './blob.mjs';

export const LIVE_LIMITS = {
  maxBytes: 25 * 1024 * 1024,
  minBytes: 8 * 1024,
  titleMin: 3,
  titleMax: 80,
  descriptionMax: 500,
  livesPerDay: 3,
  commentsPerDay: 60,
  pageSize: 40,
};

const clean = (v) => (typeof v === 'string' ? v.replace(/[\u0000-\u0008\u000b-\u001f\u007f]/g, '').trim() : '');

/**
 * Partage de lives : un membre connecté publie l'enregistrement audio de son live (machine, style, titre,
 * description), les autres l'écoutent, likent (un like par compte) et commentent. Signalements et modération
 * comme le forum (masqué au seuil, file admin). Fichiers dans [blobs] ; fiches dans la base [db].
 * Collections : lives, live_likes (id « <live>__<compte> »), live_comments.
 */
export function createLives({ db, blobs, hashOf, settings = async () => ({}), now = () => Date.now(), limits = LIVE_LIMITS }) {
  const counters = new Map();
  const take = (kind, who, max) => {
    const key = `${kind}:${who}:${new Date(now()).toISOString().slice(0, 10)}`;
    const used = counters.get(key) ?? 0;
    if (used >= max) return false;
    counters.set(key, used + 1);
    if (counters.size > 50_000) counters.clear();
    return true;
  };
  const fail = (status, code, message) => ({ ok: false, status, code, message });
  const visible = (x) => x && !x.hidden && !x.deleted;
  const current = async () => {
    const s = await settings();
    return { ...limits, livesPerDay: s.livesPerDay ?? limits.livesPerDay, hideAfterReports: s.hideAfterReports ?? 3, bannedWords: s.bannedWords ?? [], livesMode: s.livesMode ?? 'open' };
  };
  const publicLive = (l, liked = false, me = null) => ({
    id: l.id, machineId: l.machineId, style: l.style ?? null, title: l.title, description: l.description ?? '', author: l.author,
    createdAt: l.createdAt, likeCount: l.likeCount ?? 0, commentCount: l.commentCount ?? 0, sizeBytes: l.sizeBytes, mime: l.mime,
    liked, mine: !!me && l.authorHash === me, award: l.award ?? null,
  });
  const publicComment = (c, me) => ({ id: c.id, liveId: c.liveId, body: c.body, author: c.author, createdAt: c.createdAt, mine: !!me && c.authorHash === me });
  const likeId = (liveId, accountId) => `${liveId}__${accountId}`;
  const closed = (mode, writing, admin) => (admin ? null
    : mode === 'closed' ? fail(403, 'lives_closed', 'Le partage de lives est fermé pour le moment.')
      : writing && mode === 'readonly' ? fail(403, 'lives_readonly', 'Le partage de lives est en lecture seule pour le moment.') : null);

  return {
    toPublic: (l) => publicLive(l),

    /** [sort] : recent | top ; [machineId] facultatif. */
    async list(account, { sort = 'recent', machineId = null } = {}) {
      const c = await current();
      const blocked = closed(c.livesMode, false, account?.admin);
      if (blocked) return blocked;
      if (machineId && !MACHINE_ID.test(machineId)) return fail(400, 'invalid', 'Machine inconnue.');
      const all = machineId ? await db.where('lives', 'machineId', machineId) : await db.where('lives', 'deleted', false);
      const items = all.filter(visible)
        .sort(sort === 'top' ? (a, b) => (b.likeCount ?? 0) - (a.likeCount ?? 0) || b.createdAt - a.createdAt : (a, b) => b.createdAt - a.createdAt)
        .slice(0, limits.pageSize);
      const me = account ? hashOf(`acct:${account.id}`) : null;
      const out = [];
      for (const l of items) out.push(publicLive(l, account ? !!(await db.get('live_likes', likeId(l.id, account.id))) : false, me));
      return { ok: true, value: { lives: out, livesMode: c.livesMode } };
    },

    async get(account, id) {
      const l = await db.get('lives', id);
      if (!l || l.deleted || (l.hidden && !account?.admin)) return fail(404, 'not_found', 'Live introuvable.');
      const me = account ? hashOf(`acct:${account.id}`) : null;
      const comments = (await db.where('live_comments', 'liveId', id)).filter((x) => !x.deleted && (account?.admin || !x.hidden)).sort((a, b) => a.createdAt - b.createdAt);
      const liked = account ? !!(await db.get('live_likes', likeId(id, account.id))) : false;
      return { ok: true, value: { live: publicLive(l, liked, me), comments: comments.map((x) => publicComment(x, me)) } };
    },

    /** [meta] : { title, description, machineId, style } ; [buffer] : fichier audio brut. */
    async create(account, meta, buffer) {
      const c = await current();
      const blocked = closed(c.livesMode, true, account.admin);
      if (blocked) return blocked;
      const title = clean(meta.title).replace(/\s+/g, ' ');
      if (title.length < limits.titleMin || title.length > limits.titleMax) return fail(422, 'invalid', `Titre de ${limits.titleMin} à ${limits.titleMax} caractères.`);
      const description = clean(meta.description).replace(/\n{3,}/g, '\n\n');
      if (description.length > limits.descriptionMax) return fail(422, 'invalid', `Description : ${limits.descriptionMax} caractères maximum.`);
      const reason = rejectReason(`${title}\n${description}`, c.bannedWords);
      if (reason) return fail(422, 'rejected', reason);
      if (!MACHINE_ID.test(meta.machineId ?? '')) return fail(422, 'invalid', 'Machine inconnue.');
      if (!buffer || buffer.length < limits.minBytes) return fail(422, 'invalid', 'Fichier audio manquant ou trop court.');
      if (buffer.length > limits.maxBytes) return fail(413, 'too_large', `Fichier trop lourd (${Math.round(limits.maxBytes / 1048576)} Mo maximum).`);
      const kind = sniffAudio(buffer);
      if (!kind) return fail(415, 'unsupported_format', 'Format non reconnu : MP3, M4A/AAC, WAV, OGG, FLAC ou AIFF.');
      if (!account.admin && !take('live', account.id, c.livesPerDay)) return fail(429, 'lives_limit', `Limite de ${c.livesPerDay} lives par jour atteinte.`);
      const id = randomUUID();
      const object = `lives/${id}.${kind.ext}`;
      await blobs.put(object, buffer, kind.mime);
      const live = {
        id, machineId: meta.machineId, style: clean(meta.style).slice(0, 40) || null, title, description, author: account.pseudo,
        accountId: account.id, authorHash: hashOf(`acct:${account.id}`), createdAt: now(), object, mime: kind.mime, sizeBytes: buffer.length,
        likeCount: 0, commentCount: 0, reports: [], flagged: false, hidden: false, deleted: false,
      };
      await db.put('lives', id, live);
      return { ok: true, value: { live: publicLive(live, false, live.authorHash) } };
    },

    /** Fichier audio (lecture publique d'un live visible ; plages d'octets pour la lecture en continu). */
    async audio(id, range, admin = false) {
      const l = await db.get('lives', id);
      if (!l || l.deleted || (l.hidden && !admin)) return null;
      return blobs.get(l.object, range);
    },

    /** Like / retire le like (un par compte). */
    async toggleLike(account, id) {
      const l = await db.get('lives', id);
      if (!visible(l)) return fail(404, 'not_found', 'Live introuvable.');
      const lid = likeId(id, account.id);
      let liked;
      if (await db.create('live_likes', lid, { liveId: id, accountId: account.id, createdAt: now() })) liked = true;
      else { await db.del('live_likes', lid); liked = false; }
      const count = Math.max(0, (l.likeCount ?? 0) + (liked ? 1 : -1));
      await db.put('lives', id, { ...l, likeCount: count });
      return { ok: true, value: { liked, likeCount: count } };
    },

    async comment(account, id, input) {
      const c = await current();
      const blocked = closed(c.livesMode, true, account.admin);
      if (blocked) return blocked;
      const l = await db.get('lives', id);
      if (!visible(l)) return fail(404, 'not_found', 'Live introuvable.');
      const parsed = parseReply({ body: input?.body, author: account.pseudo }, c.bannedWords);
      if (!parsed.ok) return fail(422, 'rejected', parsed.message);
      if (!account.admin && !take('comment', account.id, limits.commentsPerDay)) return fail(429, 'lives_limit', 'Trop de commentaires aujourd\'hui.');
      const me = hashOf(`acct:${account.id}`);
      const comment = {
        id: randomUUID(), liveId: id, machineId: l.machineId, body: parsed.value.body, author: account.pseudo, authorHash: me,
        createdAt: now(), reports: [], flagged: false, hidden: false, deleted: false,
      };
      await db.put('live_comments', comment.id, comment);
      await db.put('lives', id, { ...l, commentCount: (l.commentCount ?? 0) + 1 });
      return { ok: true, value: { comment: publicComment(comment, me) } };
    },

    /** [kind] : live | comment. */
    async report(account, kind, id) {
      const col = kind === 'live' ? 'lives' : kind === 'comment' ? 'live_comments' : null;
      if (!col) return fail(400, 'invalid', 'Type inconnu.');
      const c = await current();
      const item = await db.get(col, id);
      if (!visible(item)) return fail(404, 'not_found', 'Introuvable.');
      const me = hashOf(`acct:${account.id}`);
      if (item.authorHash === me) return fail(422, 'rejected', 'Tu ne peux pas signaler ta propre publication.');
      if (!take('report', account.id, 30)) return fail(429, 'lives_limit', 'Trop de signalements aujourd\'hui.');
      const reports = [...new Set([...(item.reports ?? []), me])];
      const hidden = reports.length >= c.hideAfterReports;
      await db.put(col, id, { ...item, reports, hidden, flagged: true });
      return { ok: true, value: { hidden } };
    },

    /** Suppression par l'auteur (live ou commentaire) ou par un admin. */
    async remove(account, kind, id) {
      const col = kind === 'live' ? 'lives' : kind === 'comment' ? 'live_comments' : null;
      if (!col) return fail(400, 'invalid', 'Type inconnu.');
      const item = await db.get(col, id);
      if (!item || item.deleted) return fail(404, 'not_found', 'Introuvable.');
      if (!account.admin && item.authorHash !== hashOf(`acct:${account.id}`)) return fail(403, 'forbidden', 'Tu ne peux supprimer que tes propres publications.');
      return this.moderate(kind, id, 'delete');
    },

    // ---- Administration ----
    async flaggedItems() {
      const items = [
        ...(await db.where('lives', 'flagged', true)).map((x) => ({ ...x, _kind: 'live' })),
        ...(await db.where('live_comments', 'flagged', true)).map((x) => ({ ...x, _kind: 'comment' })),
      ].filter((x) => !x.deleted);
      const out = [];
      for (const x of items) {
        const live = x._kind === 'comment' ? await db.get('lives', x.liveId) : x;
        out.push({
          kind: x._kind === 'live' ? 'live' : 'live_comment', id: x.id, topicId: live?.id ?? '', topicTitle: live?.title ?? '', machineId: x.machineId,
          title: x._kind === 'live' ? x.title : null, body: x._kind === 'live' ? (x.description ?? '') : x.body, author: x.author,
          reports: (x.reports ?? []).length, hidden: !!x.hidden, createdAt: x.createdAt,
        });
      }
      return out;
    },

    async moderate(kind, id, action) {
      const col = kind === 'live' ? 'lives' : kind === 'comment' || kind === 'live_comment' ? 'live_comments' : null;
      if (!col) return fail(400, 'invalid', 'Type inconnu.');
      const item = await db.get(col, id);
      if (!item) return fail(404, 'not_found', 'Introuvable.');
      if (action === 'delete') {
        if (col === 'lives') {
          await blobs.del(item.object).catch(() => {});
          for (const lk of await db.where('live_likes', 'liveId', id)) await db.del('live_likes', `${lk.liveId}__${lk.accountId}`);
          await db.put(col, id, { ...item, deleted: true, hidden: true, flagged: false, title: '[supprimé]', description: '' });
        } else {
          await db.put(col, id, { ...item, deleted: true, hidden: true, flagged: false, body: '' });
          const l = await db.get('lives', item.liveId);
          if (l && !item.deleted) await db.put('lives', l.id, { ...l, commentCount: Math.max(0, (l.commentCount ?? 1) - 1) });
        }
      } else if (action === 'restore') await db.put(col, id, { ...item, hidden: false, flagged: false, reports: [] });
      else if (action === 'dismiss') await db.put(col, id, { ...item, flagged: false });
      else return fail(400, 'invalid', 'Action inconnue.');
      return { ok: true, value: { id, action } };
    },

    /** Suppression de compte (RGPD) : ses lives et fichiers sont effacés, ses commentaires anonymisés. */
    async removeAccountContent(accountId, authorHash) {
      for (const l of await db.where('lives', 'accountId', accountId)) if (!l.deleted) await this.moderate('live', l.id, 'delete');
      for (const c of await db.where('live_comments', 'authorHash', authorHash)) await db.put('live_comments', c.id, { ...c, author: '[compte supprimé]', authorHash: 'deleted' });
      for (const lk of await db.where('live_likes', 'accountId', accountId)) {
        await db.del('live_likes', `${lk.liveId}__${lk.accountId}`);
        const l = await db.get('lives', lk.liveId);
        if (l) await db.put('lives', l.id, { ...l, likeCount: Math.max(0, (l.likeCount ?? 1) - 1) });
      }
    },
  };
}
