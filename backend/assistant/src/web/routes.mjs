import { readFileSync } from 'node:fs';
import { readJson } from '../forum/routes.mjs';
import { verifyStripeSignature } from './billing.mjs';

const dir = new URL('./public/', import.meta.url);
const FILES = {
  '/': ['index.html', 'text/html; charset=utf-8'],
  '/abonnement': ['index.html', 'text/html; charset=utf-8'],
  '/site.css': ['site.css', 'text/css; charset=utf-8'],
  '/site.js': ['site.js', 'text/javascript; charset=utf-8'],
};
const cache = new Map();
const file = (name) => {
  if (!cache.has(name)) cache.set(name, readFileSync(new URL(name, dir)));
  return cache.get(name);
};

const SECURITY_HEADERS = {
  'content-security-policy': "default-src 'self'; script-src 'self'; style-src 'self' https://fonts.googleapis.com; font-src https://fonts.gstatic.com; img-src 'self' data:; connect-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'",
  'x-content-type-options': 'nosniff',
  'referrer-policy': 'same-origin',
  'strict-transport-security': 'max-age=31536000',
};

/**
 * Site web (présentation + abonnement) et paiement Stripe :
 * - GET  /, /abonnement, /site.css, /site.js : pages statiques
 * - GET  /v1/web/subscription (Bearer) → { subscription, plans, configured }
 * - POST /v1/web/checkout (Bearer) { plan: monthly|yearly, waiver: true } → { url } page de paiement Stripe
 * - POST /v1/web/portal (Bearer) → { url } portail client Stripe (résilier, changer de carte, factures)
 * - POST /v1/web/stripe/webhook : événements Stripe signés (Stripe-Signature)
 */
export async function handleWeb({ req, res, path, account, webBilling, contest = null, webhookSecret, limiter, ip, send, error, log }) {
  if (req.method === 'GET' && FILES[path]) {
    const [name, type] = FILES[path];
    res.writeHead(200, { 'content-type': type, 'cache-control': name === 'index.html' ? 'no-cache' : 'public, max-age=300', ...SECURITY_HEADERS });
    res.end(file(name));
    return true;
  }
  if (!path.startsWith('/v1/web/')) return false;
  if (!webBilling) { error(503, 'billing_not_configured', 'Paiement en ligne pas encore ouvert.'); return true; }

  if (path === '/v1/web/stripe/webhook') {
    if (req.method !== 'POST') { error(405, 'method_not_allowed', 'Utiliser POST.'); return true; }
    const chunks = [];
    let size = 0;
    for await (const c of req) { size += c.length; if (size > 512 * 1024) { error(413, 'payload_too_large', 'Trop volumineux.'); return true; } chunks.push(c); }
    const raw = Buffer.concat(chunks).toString('utf8');
    if (!verifyStripeSignature(raw, req.headers['stripe-signature'], webhookSecret)) { error(400, 'bad_signature', 'Signature invalide.'); return true; }
    try {
      await webBilling.onEvent(JSON.parse(raw));
      send(200, { received: true });
    } catch (e) {
      log.warn?.(`stripe webhook: ${e.message}`);
      error(500, 'webhook_failed', 'Traitement impossible, Stripe réessaiera.'); // Stripe renvoie l'événement plus tard
    }
    return true;
  }

  if (!limiter(ip)) { error(429, 'rate_limited', 'Trop de demandes : réessaie dans quelques minutes.'); return true; }
  if (!account) { error(401, 'unauthorized', 'Connecte-toi pour continuer.'); return true; }
  const reply = (r) => (r.ok ? send(200, r.value) : error(r.status, r.code, r.message));
  try {
    switch (`${req.method} ${path}`) {
      case 'GET /v1/web/subscription': send(200, await webBilling.status(account, contest ? await contest.premiumUntil(account.id) : 0)); break;
      case 'POST /v1/web/checkout': {
        const b = await readJson(req, 4096);
        if (!b.ok) { error(400, 'invalid_request', 'JSON invalide.'); break; }
        reply(await webBilling.checkout(account, b.value?.plan, b.value?.waiver));
        break;
      }
      case 'POST /v1/web/portal': reply(await webBilling.portal(account)); break;
      default: error(404, 'not_found', 'Ressource inconnue.');
    }
  } catch (e) {
    log.warn?.(`web billing: ${e.message}`);
    error(502, 'billing_unavailable', 'Paiement momentanément indisponible, réessaie.');
  }
  return true;
}
