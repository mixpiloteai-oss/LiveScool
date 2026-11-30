import { readJson } from '../forum/routes.mjs';

const LIVE_PATH = /^\/v1\/lives\/([0-9a-f-]{36})(\/audio|\/like|\/comments)?$/;

async function readRaw(req, max) {
  const declared = Number(req.headers['content-length'] ?? 0);
  if (declared > max) return { ok: false, status: 413 };
  const chunks = [];
  let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > max) return { ok: false, status: 413 };
    chunks.push(chunk);
  }
  return { ok: true, value: Buffer.concat(chunks) };
}

/**
 * Partage de lives :
 * - GET  /v1/lives?sort=recent|top&machineId=     liste (lecture libre ; « liked » si connecté)
 * - POST /v1/lives?title=&description=&machineId=&style=   corps = fichier audio brut (Bearer)
 * - GET  /v1/lives/contest                         concours du mois (classement, lots, règles, gagnants)
 * - GET  /v1/lives/:id                             fiche + commentaires
 * - GET  /v1/lives/:id/audio                       fichier audio (plages d'octets, lecture publique)
 * - POST /v1/lives/:id/like                        like / retirer le like (Bearer)
 * - POST /v1/lives/:id/comments                    { body } (Bearer)
 * - POST /v1/lives/report                          { kind: live|comment, id } (Bearer)
 * - POST /v1/lives/delete                          { kind, id } : auteur ou admin (Bearer)
 */
export async function handleLives({ req, res, path, url, account, lives, contest = null, limiter, uploadLimiter, ip, send, error, log, maxBytes }) {
  if (path !== '/v1/lives' && !path.startsWith('/v1/lives/')) return false;
  if (!lives) { error(503, 'lives_disabled', 'Partage de lives non configuré sur ce serveur.'); return true; }
  const m = LIVE_PATH.exec(path);
  const isAudio = req.method === 'GET' && m?.[2] === '/audio';
  if (!isAudio && !limiter(ip)) { error(429, 'rate_limited', 'Trop de demandes : réessaie dans quelques minutes.'); return true; }
  const reply = (r) => (r.ok ? send(200, r.value) : error(r.status, r.code, r.message));
  const writing = req.method === 'POST';
  if (writing && !account) { error(401, 'login_required', 'Connecte-toi à ton compte pour publier, liker ou commenter.'); return true; }
  if (writing && account?.banned) { error(403, 'account_banned', 'Ton compte est suspendu.'); return true; }
  const body = async () => {
    const b = await readJson(req);
    if (!b.ok) { error(b.status, 'invalid_request', 'Requête invalide.'); return null; }
    return b.value;
  };
  try {
    if (req.method === 'GET' && path === '/v1/lives/contest') {
      if (!contest) { error(503, 'contest_disabled', 'Concours non configuré.'); return true; }
      send(200, await contest.view(lives.toPublic));
    } else if (req.method === 'GET' && path === '/v1/lives') {
      reply(await lives.list(account, { sort: url.searchParams.get('sort') === 'top' ? 'top' : 'recent', machineId: url.searchParams.get('machineId') || null }));
    } else if (req.method === 'POST' && path === '/v1/lives') {
      if (!uploadLimiter(ip)) { error(429, 'rate_limited', 'Trop d\'envois : réessaie plus tard.'); return true; }
      const raw = await readRaw(req, maxBytes);
      if (!raw.ok) { error(413, 'too_large', `Fichier trop lourd (${Math.round(maxBytes / 1048576)} Mo maximum).`); return true; }
      const q = url.searchParams;
      reply(await lives.create(account, { title: q.get('title'), description: q.get('description'), machineId: q.get('machineId'), style: q.get('style') }, raw.value));
    } else if (isAudio) {
      const r = await lives.audio(m[1], req.headers.range, !!account?.admin);
      if (!r) { error(404, 'not_found', 'Audio introuvable.'); return true; }
      res.writeHead(r.status, { ...r.headers, 'cache-control': 'public, max-age=3600' });
      res.end(r.body);
    } else if (req.method === 'GET' && m && !m[2]) {
      reply(await lives.get(account, m[1]));
    } else if (req.method === 'POST' && m?.[2] === '/like') {
      reply(await lives.toggleLike(account, m[1]));
    } else if (req.method === 'POST' && m?.[2] === '/comments') {
      const b = await body(); if (b) reply(await lives.comment(account, m[1], b));
    } else if (req.method === 'POST' && path === '/v1/lives/report') {
      const b = await body(); if (b) reply(await lives.report(account, b.kind, String(b.id ?? '')));
    } else if (req.method === 'POST' && path === '/v1/lives/delete') {
      const b = await body(); if (b) reply(await lives.remove(account, b.kind, String(b.id ?? '')));
    } else {
      error(404, 'not_found', 'Ressource inconnue.');
    }
  } catch (e) {
    log.warn?.(`lives: ${e.message}`);
    error(502, 'lives_unavailable', 'Service momentanément indisponible, réessaie.');
  }
  return true;
}
