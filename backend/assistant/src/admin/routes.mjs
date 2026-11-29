import { readJson } from '../forum/routes.mjs';

/**
 * Routes d'administration (compte admin connecté : e-mail listé dans ADMIN_EMAILS côté serveur) :
 * - GET  /v1/admin/stats                      comptes, sujets, réponses, file de modération
 * - GET  /v1/admin/settings                   réglages
 * - PUT  /v1/admin/settings                   modification partielle des réglages
 * - GET  /v1/admin/flagged                    messages signalés ou masqués
 * - POST /v1/admin/moderate                   { kind, id, action: delete|restore|dismiss|pin|unpin|lock|unlock }
 * - GET  /v1/admin/users?q=                   recherche par e-mail ou pseudo
 * - POST /v1/admin/users/ban                  { accountId, banned }
 * Et pour tous : GET /v1/config → { announcement, forumMode }.
 */
export async function handleAdmin({ req, path, url, account, accounts, forum, settings, db, limiter, ip, send, error, log }) {
  if (path === '/v1/config' && req.method === 'GET') {
    try { send(200, await settings.publicView()); } catch (e) { log.warn?.(`config: ${e.message}`); send(200, { announcement: '', forumMode: 'open' }); }
    return true;
  }
  if (!path.startsWith('/v1/admin/')) return false;
  if (!limiter(ip)) { error(429, 'rate_limited', 'Trop de demandes : réessaie dans quelques minutes.'); return true; }
  if (!account) { error(401, 'unauthorized', 'Session expirée : reconnecte-toi.'); return true; }
  if (!account.admin) { error(403, 'forbidden', 'Réservé à l\'administration.'); return true; }
  const reply = (r) => (r.ok ? send(200, r.value) : error(r.status, r.code, r.message));
  const body = async () => {
    const b = await readJson(req);
    if (!b.ok) { error(b.status, 'invalid_request', 'Requête invalide.'); return null; }
    return b.value;
  };
  try {
    switch (`${req.method} ${path}`) {
      case 'GET /v1/admin/stats': {
        const count = async (c) => (db?.count ? db.count(c) : null);
        const flagged = forum ? (await forum.flaggedItems()).value.items : [];
        send(200, {
          accounts: await count('accounts'),
          topics: await count('forum_topics'),
          replies: await count('forum_replies'),
          flagged: flagged.length,
          hidden: flagged.filter((x) => x.hidden).length,
          settings: await settings.get(),
          store: db?.name ?? 'off',
        });
        break;
      }
      case 'GET /v1/admin/settings': send(200, { settings: await settings.get() }); break;
      case 'PUT /v1/admin/settings': { const b = await body(); if (b) reply(await settings.update(b)); break; }
      case 'GET /v1/admin/flagged': reply(await forum.flaggedItems()); break;
      case 'POST /v1/admin/moderate': { const b = await body(); if (b) reply(await forum.moderate(b.kind, String(b.id ?? ''), b.action)); break; }
      case 'GET /v1/admin/users': reply(await accounts.findUsers(url.searchParams.get('q'))); break;
      case 'POST /v1/admin/users/ban': { const b = await body(); if (b) reply(await accounts.setBanned(b.accountId, b.banned)); break; }
      default: error(404, 'not_found', 'Ressource inconnue.');
    }
  } catch (e) {
    log.warn?.(`admin: ${e.message}`);
    error(502, 'admin_unavailable', 'Service momentanément indisponible, réessaie.');
  }
  return true;
}
