import { readJson } from '../forum/routes.mjs';

/** Jeton de session de l'en-tête « Authorization: Bearer … ». */
export const bearer = (req) => {
  const m = /^Bearer\s+(\S+)$/i.exec(String(req.headers.authorization ?? ''));
  return m ? m[1] : null;
};

/**
 * Routes des comptes et de la synchronisation :
 * - POST /v1/account/register         { email, password, pseudo } → { token, account }
 * - POST /v1/account/login            { email, password } → { token, account }
 * - POST /v1/account/logout           (Bearer)
 * - GET  /v1/account/me               (Bearer) → { account }
 * - POST /v1/account/password/forgot  { email } → code par e-mail
 * - POST /v1/account/password/reset   { email, code, password } → { token, account }
 * - POST /v1/account/password/change  (Bearer) { oldPassword, newPassword } → { token, account }
 * - POST /v1/account/delete           (Bearer) { password }
 * - GET  /v1/sync/progress?machineId= (Bearer) → { machineId, data, updatedAt }
 * - PUT  /v1/sync/progress            (Bearer) { machineId, data }
 * Retourne false si le chemin n'est pas concerné.
 */
export async function handleAccount({ req, path, url, accounts, account, forum, lives = null, webBilling = null, contest = null, limiter, ip, send, error, log }) {
  if (!path.startsWith('/v1/account/') && path !== '/v1/sync/progress') return false;
  if (!accounts) { error(503, 'accounts_disabled', 'Comptes non configurés sur ce serveur.'); return true; }
  if (!limiter(ip)) { error(429, 'rate_limited', 'Trop de demandes : réessaie dans quelques minutes.'); return true; }
  const reply = (r) => (r.ok ? send(200, r.value) : error(r.status, r.code, r.message));
  const body = async () => {
    const b = await readJson(req, path === '/v1/sync/progress' ? 160 * 1024 : 16 * 1024);
    if (!b.ok) { error(b.status, b.status === 413 ? 'payload_too_large' : 'invalid_request', b.status === 413 ? 'Requête trop volumineuse.' : 'JSON invalide.'); return null; }
    return b.value;
  };
  const needAccount = () => { if (!account) error(401, 'unauthorized', 'Session expirée : reconnecte-toi.'); return account; };
  const route = `${req.method} ${path}`;
  try {
    switch (route) {
      case 'POST /v1/account/register': { const b = await body(); if (b) reply(await accounts.register(b)); break; }
      case 'POST /v1/account/login': { const b = await body(); if (b) reply(await accounts.login(b)); break; }
      case 'POST /v1/account/logout': reply(await accounts.logout(bearer(req))); break;
      case 'GET /v1/account/me': if (needAccount()) send(200, { account }); break;
      case 'POST /v1/account/password/forgot': { const b = await body(); if (b) reply(await accounts.forgot(b)); break; }
      case 'POST /v1/account/password/reset': { const b = await body(); if (b) reply(await accounts.reset(b)); break; }
      case 'POST /v1/account/password/change': {
        if (!needAccount()) break;
        const b = await body(); if (b) reply(await accounts.changePassword(account, b)); break;
      }
      case 'POST /v1/account/delete': {
        if (!needAccount()) break;
        const b = await body();
        if (!b) break;
        // Mot de passe vérifié avant toute résiliation : on ne résilie pas l'abonnement sur une demande refusée.
        if (!(await accounts.checkPassword(account, b.password))) { error(401, 'bad_credentials', 'Mot de passe incorrect.'); break; }
        if (webBilling) {
          try { await webBilling.removeAccount(account.id); } catch (e) {
            log.warn?.(`suppression : résiliation Stripe impossible (${e.message})`);
            error(502, 'billing_unavailable', 'Résiliation de l\'abonnement impossible pour le moment : réessaie dans quelques minutes.');
            break;
          }
        }
        if (contest) await contest.removeAccount(account.id);
        const r = await accounts.remove(account, b, forum?.hashOf?.(`acct:${account.id}`));
        if (r.ok && lives && forum?.hashOf) await lives.removeAccountContent(account.id, forum.hashOf(`acct:${account.id}`));
        reply(r);
        break;
      }
      case 'GET /v1/sync/progress': if (needAccount()) reply(await accounts.getProgress(account, url.searchParams.get('machineId'))); break;
      case 'PUT /v1/sync/progress': {
        if (!needAccount()) break;
        const b = await body(); if (b) reply(await accounts.putProgress(account, b)); break;
      }
      default: error(404, 'not_found', 'Ressource inconnue.');
    }
  } catch (e) {
    log.warn?.(`account: ${e.message}`);
    error(502, 'account_unavailable', 'Service de compte momentanément indisponible, réessaie.');
  }
  return true;
}
