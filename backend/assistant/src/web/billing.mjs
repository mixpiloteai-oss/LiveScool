import { createHmac, timingSafeEqual } from 'node:crypto';

/** Offres vendues sur le site (prix affichés ; le prix réel est celui du « Price » Stripe correspondant). */
export const WEB_PLANS = Object.freeze({
  monthly: { label: 'Mensuel', price: '7,99 €', period: 'mois' },
  yearly: { label: 'Annuel', price: '59,99 €', period: 'an', note: 'soit 5,00 € par mois' },
});

/** États Stripe qui donnent Premium jusqu'à la fin de la période payée. */
const PREMIUM_STATUSES = new Set(['active', 'trialing', 'past_due']);
const STATUS_LABELS = {
  active: 'actif', trialing: 'essai', past_due: 'paiement en retard', canceled: 'résilié', unpaid: 'impayé',
  incomplete: 'paiement en cours', incomplete_expired: 'paiement expiré', paused: 'en pause',
};

const form = (obj, prefix = '', out = new URLSearchParams()) => {
  for (const [k, v] of Object.entries(obj)) {
    if (v === undefined || v === null) continue;
    const key = prefix ? `${prefix}[${k}]` : k;
    if (typeof v === 'object') form(v, key, out); else out.append(key, String(v));
  }
  return out;
};

/** Client Stripe minimal (API REST, sans dépendance). La clé secrète reste sur le serveur. */
export function createStripeClient({ secretKey, fetchImpl = fetch }) {
  const call = async (method, path, params) => {
    const r = await fetchImpl(`https://api.stripe.com/v1/${path}`, {
      method,
      headers: { authorization: `Bearer ${secretKey}`, 'content-type': 'application/x-www-form-urlencoded' },
      body: params ? form(params).toString() : undefined,
    });
    const json = await r.json().catch(() => ({}));
    if (!r.ok) throw new Error(`stripe ${path} ${r.status}: ${json?.error?.message ?? ''}`.slice(0, 240));
    return json;
  };
  return {
    name: 'stripe',
    createCheckout: (params) => call('POST', 'checkout/sessions', params),
    createPortal: (params) => call('POST', 'billing_portal/sessions', params),
    getSubscription: (id) => call('GET', `subscriptions/${encodeURIComponent(id)}`),
    cancelSubscription: (id) => call('DELETE', `subscriptions/${encodeURIComponent(id)}`),
  };
}

/** Vérifie l'en-tête Stripe-Signature (HMAC SHA-256 de « t.corps », tolérance 5 min). */
export function verifyStripeSignature(raw, header, secret, nowSec = Math.floor(Date.now() / 1000), tolerance = 300) {
  const parts = String(header ?? '').split(',').map((p) => p.split('='));
  const t = Number(parts.find(([k]) => k === 't')?.[1]);
  const sigs = parts.filter(([k]) => k === 'v1').map(([, v]) => v);
  if (!secret || !Number.isFinite(t) || !sigs.length || Math.abs(nowSec - t) > tolerance) return false;
  const expected = createHmac('sha256', secret).update(`${t}.${raw}`).digest();
  return sigs.some((s) => {
    const got = Buffer.from(s, 'hex');
    return got.length === expected.length && timingSafeEqual(got, expected);
  });
}

/** Abonnement Stripe → enregistrement interne (collection `web_subscriptions`, id = compte). */
export function toWebRecord(accountId, sub, prices) {
  const item = sub?.items?.data?.[0] ?? {};
  const periodEnd = Number(item.current_period_end ?? sub.current_period_end ?? 0) * 1000;
  const priceId = item.price?.id ?? null;
  const plan = priceId === prices.yearly ? 'yearly' : priceId === prices.monthly ? 'monthly' : null;
  return {
    accountId,
    customerId: typeof sub.customer === 'string' ? sub.customer : sub.customer?.id ?? null,
    subscriptionId: sub.id,
    status: sub.status ?? 'incomplete',
    periodEndMs: Number.isFinite(periodEnd) ? periodEnd : 0,
    cancelAtPeriodEnd: Boolean(sub.cancel_at_period_end),
    priceId,
    plan,
    livemode: Boolean(sub.livemode),
    updatedAt: Date.now(),
  };
}

export const isWebPremium = (r, now = Date.now()) => Boolean(r && PREMIUM_STATUSES.has(r.status) && r.periodEndMs > now);

export function describeWeb(r, now = Date.now()) {
  if (!r) return null;
  return {
    active: isWebPremium(r, now), status: STATUS_LABELS[r.status] ?? r.status, plan: r.plan,
    periodEndMs: r.periodEndMs, cancelAtPeriodEnd: r.cancelAtPeriodEnd, test: !r.livemode,
  };
}

/**
 * Abonnements vendus sur le site (Stripe Checkout + portail client).
 * Premium n'est accordé que d'après l'abonnement relu chez Stripe (webhook signé), jamais d'après le navigateur.
 */
export function createWebBilling({ db, stripe, prices, webhookSecret, baseUrl, now = () => Date.now(), log = console }) {
  const COL = 'web_subscriptions';
  const configured = Boolean(stripe && prices?.monthly && prices?.yearly && webhookSecret && baseUrl);
  const base = String(baseUrl ?? '').replace(/\/+$/, '');

  async function save(accountId, subscriptionId) {
    const sub = await stripe.getSubscription(subscriptionId);
    const id = accountId || sub?.metadata?.accountId;
    if (!id) { log.warn?.('stripe: abonnement sans compte'); return null; }
    const record = toWebRecord(id, sub, prices);
    await db.put(COL, id, record);
    return record;
  }

  return {
    configured,
    plans: WEB_PLANS,
    record: (accountId) => db.get(COL, accountId),

    /** Fin de la période Premium du compte (ms), 0 si aucune. */
    async premiumUntil(accountId) {
      if (!accountId) return 0;
      const r = await db.get(COL, accountId);
      return isWebPremium(r, now()) ? r.periodEndMs : 0;
    },

    async status(account, giftUntil = 0) {
      return {
        subscription: describeWeb(await db.get(COL, account.id), now()), plans: WEB_PLANS, configured,
        gift: giftUntil > now() ? { until: giftUntil } : null,
      };
    },

    /** Suppression du compte : l'abonnement Stripe est résilié tout de suite (plus aucun prélèvement), puis effacé. */
    async removeAccount(accountId) {
      const r = await db.get(COL, accountId);
      if (r?.subscriptionId && stripe && !['canceled', 'incomplete_expired'].includes(r.status)) {
        await stripe.cancelSubscription(r.subscriptionId);
      }
      await db.del(COL, accountId);
    },

    async checkout(account, plan, waiver) {
      if (!configured) return { ok: false, status: 503, code: 'billing_not_configured', message: 'Paiement en ligne pas encore ouvert.' };
      if (!WEB_PLANS[plan]) return { ok: false, status: 400, code: 'invalid_plan', message: 'Offre inconnue.' };
      if (waiver !== true) return { ok: false, status: 400, code: 'waiver_required', message: 'Coche la case sur l\'accès immédiat pour continuer.' };
      const existing = await db.get(COL, account.id);
      if (isWebPremium(existing, now())) return { ok: false, status: 409, code: 'already_premium', message: 'Tu as déjà un abonnement actif : gère-le depuis « Gérer mon abonnement ».' };
      const session = await stripe.createCheckout({
        mode: 'subscription',
        line_items: { 0: { price: prices[plan], quantity: 1 } },
        success_url: `${base}/abonnement?paiement=ok`,
        cancel_url: `${base}/abonnement?paiement=annule`,
        client_reference_id: account.id,
        ...(existing?.customerId ? { customer: existing.customerId } : { customer_email: account.email }),
        metadata: { accountId: account.id, withdrawalWaiver: 'true' },
        subscription_data: { metadata: { accountId: account.id } },
        allow_promotion_codes: 'true',
        locale: 'fr',
      });
      return { ok: true, value: { url: session.url } };
    },

    async portal(account) {
      if (!configured) return { ok: false, status: 503, code: 'billing_not_configured', message: 'Paiement en ligne pas encore ouvert.' };
      const r = await db.get(COL, account.id);
      if (!r?.customerId) return { ok: false, status: 404, code: 'no_subscription', message: 'Aucun abonnement sur ce compte.' };
      const session = await stripe.createPortal({ customer: r.customerId, return_url: `${base}/abonnement` });
      return { ok: true, value: { url: session.url } };
    },

    /** Événement Stripe déjà authentifié : on relit l'abonnement chez Stripe au lieu de croire le message. */
    async onEvent(event) {
      const o = event?.data?.object ?? {};
      switch (event?.type) {
        case 'checkout.session.completed':
          if (o.mode === 'subscription' && o.subscription) await save(o.client_reference_id || o.metadata?.accountId, o.subscription);
          break;
        case 'customer.subscription.created':
        case 'customer.subscription.updated':
        case 'customer.subscription.deleted':
          if (o.id) await save(o.metadata?.accountId, o.id);
          break;
        case 'invoice.paid':
        case 'invoice.payment_failed': {
          const subId = o.subscription ?? o.parent?.subscription_details?.subscription;
          if (subId) await save(o.subscription_details?.metadata?.accountId ?? o.parent?.subscription_details?.metadata?.accountId, subId);
          break;
        }
        default: break;
      }
    },
  };
}
