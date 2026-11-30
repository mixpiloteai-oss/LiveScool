import { createServer } from 'node:http';
import { createDailyBudget, createHandler } from './app.mjs';
import { createProvider } from './providers/provider.mjs';
import { loadPlanConfig } from './commerce/config.mjs';
import { createStore } from './commerce/store.mjs';
import { createCommerce, loadSigningKey } from './commerce/entitlements.mjs';
import { createFakePlayClient, createGooglePlayClient } from './commerce/googlePlay.mjs';
import { createForum } from './forum/forum.mjs';
import { metadataProjectId, metadataTokenSource } from './forum/store.mjs';
import { createFirestoreDb, createMemoryDb, forumStoreOn } from './db.mjs';
import { createAccounts } from './account/accounts.mjs';
import { createBrevoMailer } from './account/mailer.mjs';
import { createSettings } from './admin/settings.mjs';
import { createLives } from './lives/lives.mjs';
import { createContest } from './lives/contest.mjs';
import { createGcsBlobStore, createMemoryBlobStore } from './lives/blob.mjs';
import { createStripeClient, createWebBilling } from './web/billing.mjs';

// Variables (toutes côté serveur, jamais dans l'app) :
//   ANTHROPIC_API_KEY, ASSISTANT_PROVIDER, ASSISTANT_MODEL, ASSISTANT_EFFORT, PORT
//   LMA_ENTITLEMENT_PRIVATE_KEY (PEM EC P-256) : active offres et quotas ; la clé publique va dans l'app
//   LMA_PLAN_CONFIG (JSON partiel) : limites gratuites/Premium, modules gratuits, produits
//   LMA_DATA_FILE : fichier JSON des abonnements et compteurs (sinon mémoire)
//   BILLING_MODE = google | fake (fake : recette interne uniquement, jamais en production)
//   PLAY_PACKAGE_NAME, GOOGLE_SERVICE_ACCOUNT_JSON (compte de service Play Console), RTDN_SECRET
//   FORUM_STORE = firestore | memory | off (défaut memory) ; FORUM_PROJECT_ID (sinon projet Cloud Run),
//   FORUM_DATABASE (défaut « (default) »), FORUM_ADMIN_KEY (modération), FORUM_SALT (empreinte des appareils)
//   Comptes (même base que le forum) : ACCOUNTS=off pour les couper ; BREVO_API_KEY + MAIL_FROM (+ MAIL_FROM_NAME)
//   pour les e-mails « mot de passe oublié » ; ADMIN_EMAILS (e-mails des comptes admin, séparés par des virgules)
//   LIVES_BUCKET : bucket Cloud Storage des fichiers audio des lives (sinon mémoire : perdus au redémarrage)
//   Site + abonnements : STRIPE_SECRET_KEY et STRIPE_WEBHOOK_SECRET (secrets), STRIPE_PRICE_MONTHLY, STRIPE_PRICE_YEARLY
//   (ids price_…), WEB_BASE_URL (adresse publique du site, ex. l'URL Cloud Run)
const env = process.env;
const provider = await createProvider(env.ASSISTANT_PROVIDER || 'anthropic', env);
if (provider.configured === false) {
  console.error('ATTENTION : ANTHROPIC_API_KEY absente, l\'assistant répondra 503 provider_not_configured.');
}

const planConfig = loadPlanConfig(env);
let commerce = null;
if (env.LMA_ENTITLEMENT_PRIVATE_KEY) {
  let play;
  if (env.BILLING_MODE === 'fake') {
    console.warn('BILLING_MODE=fake : achats simulés, NE PAS utiliser en production.');
    play = createFakePlayClient();
  } else if (env.GOOGLE_SERVICE_ACCOUNT_JSON && env.PLAY_PACKAGE_NAME) {
    play = createGooglePlayClient({ serviceAccount: JSON.parse(env.GOOGLE_SERVICE_ACCOUNT_JSON), packageName: env.PLAY_PACKAGE_NAME });
  } else {
    play = { name: 'none', getSubscription: async () => { throw new Error('Google Play non configuré'); }, acknowledge: async () => {} };
  }
  commerce = createCommerce({
    store: createStore({ file: env.LMA_DATA_FILE || null }),
    config: planConfig,
    play,
    signingKey: loadSigningKey(env.LMA_ENTITLEMENT_PRIVATE_KEY),
  });
}

let forum = null;
let accounts = null;
let lives = null;
let contest = null;
const forumMode = env.FORUM_STORE || 'memory';
let db = null;
if (forumMode === 'firestore') {
  const projectId = env.FORUM_PROJECT_ID || env.GOOGLE_CLOUD_PROJECT || await metadataProjectId();
  db = createFirestoreDb({ projectId, database: env.FORUM_DATABASE || '(default)', token: metadataTokenSource() });
} else if (forumMode === 'memory') {
  console.warn('Forum et comptes en mémoire : tout est perdu au redémarrage (FORUM_STORE=firestore en production).');
  db = createMemoryDb();
}
const settings = createSettings({ db });
if (db) {
  const forumStore = forumStoreOn(db);
  forum = createForum({ store: forumStore, salt: env.FORUM_SALT || 'lma-forum', settings: () => settings.get() });
  if (env.ACCOUNTS !== 'off') {
    const mailer = env.BREVO_API_KEY && env.MAIL_FROM
      ? createBrevoMailer({ apiKey: env.BREVO_API_KEY, from: env.MAIL_FROM, fromName: env.MAIL_FROM_NAME || 'Live Machine Academy' })
      : null;
    if (!mailer) console.warn('BREVO_API_KEY/MAIL_FROM absents : « mot de passe oublié » indisponible.');
    const adminEmails = (env.ADMIN_EMAILS || '').split(',').map((e) => e.trim()).filter(Boolean);
    if (!adminEmails.length) console.warn('ADMIN_EMAILS vide : aucun compte admin.');
    accounts = createAccounts({ db, mailer, forumStore, adminEmails });
    const blobs = env.LIVES_BUCKET ? createGcsBlobStore({ bucket: env.LIVES_BUCKET, token: metadataTokenSource() }) : createMemoryBlobStore();
    if (!env.LIVES_BUCKET) console.warn('LIVES_BUCKET absent : fichiers des lives en mémoire (perdus au redémarrage).');
    lives = createLives({ db, blobs, hashOf: forum.hashOf, settings: () => settings.get() });
    contest = createContest({ db });
  }
}

let webBilling = null;
if (db && accounts) {
  webBilling = createWebBilling({
    db,
    stripe: env.STRIPE_SECRET_KEY ? createStripeClient({ secretKey: env.STRIPE_SECRET_KEY }) : null,
    prices: { monthly: env.STRIPE_PRICE_MONTHLY || '', yearly: env.STRIPE_PRICE_YEARLY || '' },
    webhookSecret: env.STRIPE_WEBHOOK_SECRET || '',
    baseUrl: env.WEB_BASE_URL || '',
  });
  if (!webBilling.configured) console.warn('Stripe non configuré : le site s\'affiche mais le paiement est fermé.');
}

const port = Number(env.PORT || 8080);
createServer(createHandler({ provider, commerce, rtdnSecret: env.RTDN_SECRET || null, dailyBudget: createDailyBudget(planConfig.dailyBudget), forum, forumAdminKey: env.FORUM_ADMIN_KEY || null, accounts, db, settings, lives, contest, webBilling, stripeWebhookSecret: env.STRIPE_WEBHOOK_SECRET || null })).listen(port, () => {
  console.log(`Live Machine Academy : port ${port}, IA ${provider.name}, offres ${commerce ? 'actives' : 'désactivées'}, forum ${forum?.storeName ?? 'off'}, comptes ${accounts ? 'actifs' : 'off'}`);
});
