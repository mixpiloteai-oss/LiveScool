import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createHmac } from 'node:crypto';
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createMemoryDb, forumStoreOn } from '../src/db.mjs';
import { createAccounts } from '../src/account/accounts.mjs';
import { createMemoryMailer } from '../src/account/mailer.mjs';
import { loadPlanConfig } from '../src/commerce/config.mjs';
import { createStore } from '../src/commerce/store.mjs';
import { createCommerce, generateSigningKey } from '../src/commerce/entitlements.mjs';
import { createFakePlayClient } from '../src/commerce/googlePlay.mjs';
import { createWebBilling, isWebPremium, toWebRecord, verifyStripeSignature } from '../src/web/billing.mjs';

const INSTALL = '11111111-1111-4111-8111-111111111111';
const SECRET = 'whsec_test';
const PRICES = { monthly: 'price_m', yearly: 'price_y' };
const sign = (raw, t = Math.floor(Date.now() / 1000)) => `t=${t},v1=${createHmac('sha256', SECRET).update(`${t}.${raw}`).digest('hex')}`;

test('signature Stripe : valide, falsifiée, trop ancienne', () => {
  const raw = '{"type":"x"}';
  assert.equal(verifyStripeSignature(raw, sign(raw), SECRET), true);
  assert.equal(verifyStripeSignature(raw + ' ', sign(raw), SECRET), false);
  assert.equal(verifyStripeSignature(raw, sign(raw, Math.floor(Date.now() / 1000) - 1000), SECRET), false);
  assert.equal(verifyStripeSignature(raw, 'n\'importe quoi', SECRET), false);
  assert.equal(verifyStripeSignature(raw, sign(raw), ''), false);
});

test('abonnement Stripe → Premium jusqu\'à la fin de période (anciens et nouveaux champs)', () => {
  const end = Math.floor(Date.now() / 1000) + 3600;
  const r = toWebRecord('acc', { id: 'sub_1', customer: 'cus_1', status: 'active', items: { data: [{ current_period_end: end, price: { id: 'price_y' } }] } }, PRICES);
  assert.equal(r.plan, 'yearly');
  assert.equal(isWebPremium(r), true);
  const old = toWebRecord('acc', { id: 'sub_1', customer: 'cus_1', status: 'active', current_period_end: end, items: { data: [{ price: { id: 'price_m' } }] } }, PRICES);
  assert.equal(old.plan, 'monthly');
  assert.equal(isWebPremium(old), true);
  assert.equal(isWebPremium({ ...r, status: 'canceled' }), false);
  assert.equal(isWebPremium({ ...r, status: 'unpaid' }), false);
  assert.equal(isWebPremium({ ...r, periodEndMs: Date.now() - 1 }), false);
});

function fakeStripe() {
  const subs = new Map();
  const calls = [];
  return {
    calls, subs,
    createCheckout: async (p) => { calls.push(['checkout', p]); return { url: 'https://checkout.stripe.com/c/pay/test' }; },
    createPortal: async (p) => { calls.push(['portal', p]); return { url: 'https://billing.stripe.com/p/session/test' }; },
    getSubscription: async (id) => subs.get(id),
  };
}

async function serve() {
  const db = createMemoryDb();
  const accounts = createAccounts({ db, mailer: createMemoryMailer(), forumStore: forumStoreOn(db) });
  const stripe = fakeStripe();
  const webBilling = createWebBilling({ db, stripe, prices: PRICES, webhookSecret: SECRET, baseUrl: 'https://site.test/', log: {} });
  const commerce = createCommerce({ store: createStore(), config: loadPlanConfig({}), play: createFakePlayClient(), signingKey: generateSigningKey(), log: {} });
  const server = createServer(createHandler({ provider: { name: 'fake', complete: async () => ({ text: 'ok' }) }, accounts, db, commerce, webBilling, stripeWebhookSecret: SECRET, log: {} }));
  await new Promise((r) => server.listen(0, r));
  const base = `http://127.0.0.1:${server.address().port}`;
  const call = async (method, path, { token, body, headers = {}, raw } = {}) => {
    const r = await fetch(base + path, {
      method,
      headers: { ...(token ? { authorization: `Bearer ${token}` } : {}), ...(body ? { 'content-type': 'application/json' } : {}), ...headers },
      body: raw ?? (body ? JSON.stringify(body) : undefined),
    });
    const text = await r.text();
    let json = null; try { json = JSON.parse(text); } catch { /* page HTML */ }
    return { status: r.status, json, text, headers: r.headers };
  };
  return { call, stripe, db, close: () => server.close() };
}

test('site : pages servies avec en-têtes de sécurité', async () => {
  const s = await serve();
  try {
    const home = await s.call('GET', '/');
    assert.equal(home.status, 200);
    assert.match(home.text, /Live Machine Academy/);
    assert.match(home.headers.get('content-security-policy'), /default-src 'self'/);
    assert.equal((await s.call('GET', '/abonnement')).status, 200);
    assert.match((await s.call('GET', '/site.js')).headers.get('content-type'), /javascript/);
    assert.ok(!home.text.includes('style="'), 'pas de style en ligne (CSP)');
  } finally { s.close(); }
});

test('abonnement : connexion requise, case de rétractation, paiement, webhook, Premium dans l\'app', async () => {
  const s = await serve();
  try {
    assert.equal((await s.call('POST', '/v1/web/checkout', { body: { plan: 'monthly', waiver: true } })).status, 401);
    const reg = await s.call('POST', '/v1/account/register', { body: { email: 'a@b.fr', password: 'motdepasse1', pseudo: 'Ana' } });
    const token = reg.json.token;
    const accountId = reg.json.account.id;
    assert.equal((await s.call('POST', '/v1/web/checkout', { token, body: { plan: 'monthly' } })).json.error.code, 'waiver_required');
    assert.equal((await s.call('POST', '/v1/web/checkout', { token, body: { plan: 'gratuit', waiver: true } })).json.error.code, 'invalid_plan');
    const co = await s.call('POST', '/v1/web/checkout', { token, body: { plan: 'yearly', waiver: true } });
    assert.equal(co.status, 200);
    assert.match(co.json.url, /^https:\/\/checkout\.stripe\.com\//);
    const params = s.stripe.calls[0][1];
    assert.equal(params.client_reference_id, accountId);
    assert.equal(params.line_items[0].price, 'price_y');
    assert.equal(params.success_url, 'https://site.test/abonnement?paiement=ok');

    // Avant le paiement : offre gratuite
    let ent = await s.call('GET', '/v1/entitlement', { token, headers: { 'x-lma-install': INSTALL } });
    assert.equal(ent.json.plan, 'free');

    // Webhook non signé refusé
    const end = Math.floor(Date.now() / 1000) + 30 * 86400;
    s.stripe.subs.set('sub_1', { id: 'sub_1', customer: 'cus_1', status: 'active', metadata: { accountId }, items: { data: [{ current_period_end: end, price: { id: 'price_y' } }] } });
    const event = JSON.stringify({ type: 'checkout.session.completed', data: { object: { mode: 'subscription', subscription: 'sub_1', client_reference_id: accountId } } });
    assert.equal((await s.call('POST', '/v1/web/stripe/webhook', { raw: event, headers: { 'stripe-signature': 't=1,v1=00' } })).status, 400);
    assert.equal((await s.call('POST', '/v1/web/stripe/webhook', { raw: event, headers: { 'stripe-signature': sign(event) } })).status, 200);

    const st = await s.call('GET', '/v1/web/subscription', { token });
    assert.equal(st.json.subscription.active, true);
    assert.equal(st.json.subscription.plan, 'yearly');
    assert.equal((await s.call('POST', '/v1/web/checkout', { token, body: { plan: 'monthly', waiver: true } })).json.error.code, 'already_premium');

    // L'app connectée au même compte reçoit Premium ; sans compte, non.
    ent = await s.call('GET', '/v1/entitlement', { token, headers: { 'x-lma-install': INSTALL } });
    assert.equal(ent.json.plan, 'premium');
    assert.equal(ent.json.usage.ai.limit, 60);
    assert.equal((await s.call('GET', '/v1/entitlement', { headers: { 'x-lma-install': INSTALL } })).json.plan, 'free');

    // Portail client puis résiliation définitive
    assert.match((await s.call('POST', '/v1/web/portal', { token })).json.url, /billing\.stripe\.com/);
    s.stripe.subs.set('sub_1', { ...s.stripe.subs.get('sub_1'), status: 'canceled' });
    const del = JSON.stringify({ type: 'customer.subscription.deleted', data: { object: { id: 'sub_1', metadata: { accountId } } } });
    await s.call('POST', '/v1/web/stripe/webhook', { raw: del, headers: { 'stripe-signature': sign(del) } });
    assert.equal((await s.call('GET', '/v1/entitlement', { token, headers: { 'x-lma-install': INSTALL } })).json.plan, 'free');
  } finally { s.close(); }
});

test('paiement fermé tant que Stripe n\'est pas configuré', async () => {
  const db = createMemoryDb();
  const billing = createWebBilling({ db, stripe: null, prices: {}, webhookSecret: '', baseUrl: '' });
  assert.equal(billing.configured, false);
  assert.equal((await billing.checkout({ id: 'a', email: 'a@b.fr' }, 'monthly', true)).code, 'billing_not_configured');
});

test('suppression du compte : abonnement Stripe résilié et données d\'abonnement effacées', async () => {
  const s = await serve();
  try {
    const reg = await s.call('POST', '/v1/account/register', { body: { email: 'z@b.fr', password: 'motdepasse1', pseudo: 'Zed' } });
    const { token } = reg.json;
    const accountId = reg.json.account.id;
    const end = Math.floor(Date.now() / 1000) + 30 * 86400;
    s.stripe.subs.set('sub_9', { id: 'sub_9', customer: 'cus_9', status: 'active', metadata: { accountId }, items: { data: [{ current_period_end: end, price: { id: 'price_m' } }] } });
    let cancelled = null;
    s.stripe.cancelSubscription = async (id) => { cancelled = id; return { id, status: 'canceled' }; };
    const ev = JSON.stringify({ type: 'customer.subscription.created', data: { object: { id: 'sub_9', metadata: { accountId } } } });
    await s.call('POST', '/v1/web/stripe/webhook', { raw: ev, headers: { 'stripe-signature': sign(ev) } });
    // mauvais mot de passe : rien n'est résilié
    assert.equal((await s.call('POST', '/v1/account/delete', { token, body: { password: 'faux12345' } })).status, 401);
    assert.equal(cancelled, null);
    assert.equal((await s.call('POST', '/v1/account/delete', { token, body: { password: 'motdepasse1' } })).status, 200);
    assert.equal(cancelled, 'sub_9');
    assert.equal(await s.db.get('web_subscriptions', accountId), null);
  } finally { s.close(); }
});
