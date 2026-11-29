import { timingSafeEqual } from 'node:crypto';

const BODY_MAX = 16 * 1024;

export async function readJson(req, max = BODY_MAX) {
  const chunks = [];
  let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > max) return { ok: false, status: 413 };
    chunks.push(chunk);
  }
  try {
    return { ok: true, value: JSON.parse(Buffer.concat(chunks).toString('utf8') || '{}') };
  } catch {
    return { ok: false, status: 400 };
  }
}

const sameKey = (a, b) => {
  const x = Buffer.from(String(a ?? ''));
  const y = Buffer.from(String(b ?? ''));
  return x.length === y.length && x.length > 0 && timingSafeEqual(x, y);
};

/**
 * Routes du forum (préfixe /v1/forum) :
 * - GET  /topics?machineId=…&style=…   sujets visibles d'une machine (les plus actifs d'abord)
 * - POST /topics                         nouveau sujet { machineId, style?, title, body, author }
 * - GET  /topics/:id                     sujet + réponses visibles
 * - POST /topics/:id/replies             réponse { body, author }
 * - POST /report                         signalement { kind: topic|reply, id }
 * - GET  /admin/hidden                   messages masqués (en-tête X-LMA-Admin)
 * - POST /admin/moderate                 { kind, id, action: delete|restore } (en-tête X-LMA-Admin)
 * Retourne false si le chemin n'est pas une route du forum.
 */
export async function handleForum({
  req, path, url, installId, validInstall, forum, adminKey, limiter, ip, send, error, log, account = null, accountsEnabled = false,
}) {
  if (!path.startsWith('/v1/forum/')) return false;
  if (!forum) { error(503, 'forum_disabled', 'Forum non configuré sur ce serveur.'); return true; }
  const sub = path.slice('/v1/forum'.length);
  const isAdmin = sub.startsWith('/admin/');
  if (isAdmin && !sameKey(req.headers['x-lma-admin'], adminKey)) { error(403, 'forbidden', 'Accès refusé.'); return true; }
  if (!isAdmin && !validInstall) { error(400, 'install_required', 'Identifiant d\'installation manquant.'); return true; }
  if (!limiter(ip)) { error(429, 'rate_limited', 'Trop de demandes : réessaie dans quelques minutes.'); return true; }

  const reply = (r) => (r.ok ? send(200, r.value) : error(r.status, r.code, r.message));
  const body = async () => {
    const b = await readJson(req);
    if (!b.ok) { error(b.status, b.status === 413 ? 'payload_too_large' : 'invalid_request', b.status === 413 ? 'Message trop long.' : 'JSON invalide.'); return null; }
    return b.value;
  };
  const topicMatch = /^\/topics\/([0-9a-f-]{36})(\/replies)?$/.exec(sub);
  // Avec les comptes : écrire et signaler exigent d'être connecté ; le pseudo est celui du compte (unique).
  const who = account ? `acct:${account.id}` : installId;
  const writing = req.method === 'POST' && !isAdmin;
  if (writing && accountsEnabled && !account) { error(401, 'login_required', 'Connecte-toi à ton compte pour écrire sur le forum.'); return true; }
  if (writing && account?.banned) { error(403, 'account_banned', 'Ton compte est suspendu : tu ne peux plus écrire sur le forum.'); return true; }
  const opts = { admin: !!account?.admin };
  const withAuthor = (b) => (account ? { ...b, author: account.pseudo } : b);

  try {
    if (req.method === 'GET' && sub === '/topics') {
      reply(await forum.list(who, url.searchParams.get('machineId'), url.searchParams.get('style') || null));
    } else if (req.method === 'POST' && sub === '/topics') {
      const b = await body(); if (b) reply(await forum.createTopic(who, withAuthor(b), opts));
    } else if (req.method === 'GET' && topicMatch && !topicMatch[2]) {
      reply(await forum.get(who, topicMatch[1], opts));
    } else if (req.method === 'POST' && topicMatch && topicMatch[2]) {
      const b = await body(); if (b) reply(await forum.reply(who, topicMatch[1], withAuthor(b), opts));
    } else if (req.method === 'POST' && sub === '/report') {
      const b = await body(); if (b) reply(await forum.report(who, b.kind, String(b.id ?? '')));
    } else if (req.method === 'GET' && sub === '/admin/hidden') {
      reply(await forum.hiddenItems());
    } else if (req.method === 'POST' && sub === '/admin/moderate') {
      const b = await body(); if (b) reply(await forum.moderate(b.kind, String(b.id ?? ''), b.action));
    } else {
      error(404, 'not_found', 'Ressource inconnue.');
    }
  } catch (e) {
    log.warn?.(`forum: ${e.message}`);
    error(502, 'forum_unavailable', 'Forum momentanément indisponible, réessaie.');
  }
  return true;
}
