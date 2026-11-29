import { createServer } from 'node:http';
import { createDailyBudget, createHandler } from './app.mjs';
import { createProvider } from './providers/provider.mjs';
import { loadPlanConfig } from './commerce/config.mjs';
import { createStore } from './commerce/store.mjs';
import { createCommerce, loadSigningKey } from './commerce/entitlements.mjs';
import { createFakePlayClient, createGooglePlayClient } from './commerce/googlePlay.mjs';
import { createForum } from './forum/forum.mjs';
import { createFirestoreForumStore, createMemoryForumStore, metadataProjectId, metadataTokenSource } from './forum/store.mjs';

// Variables (toutes côté serveur, jamais dans l'app) :
//   ANTHROPIC_API_KEY, ASSISTANT_PROVIDER, ASSISTANT_MODEL, ASSISTANT_EFFORT, PORT
//   LMA_ENTITLEMENT_PRIVATE_KEY (PEM EC P-256) : active offres et quotas ; la clé publique va dans l'app
//   LMA_PLAN_CONFIG (JSON partiel) : limites gratuites/Premium, modules gratuits, produits
//   LMA_DATA_FILE : fichier JSON des abonnements et compteurs (sinon mémoire)
//   BILLING_MODE = google | fake (fake : recette interne uniquement, jamais en production)
//   PLAY_PACKAGE_NAME, GOOGLE_SERVICE_ACCOUNT_JSON (compte de service Play Console), RTDN_SECRET
//   FORUM_STORE = firestore | memory | off (défaut memory) ; FORUM_PROJECT_ID (sinon projet Cloud Run),
//   FORUM_DATABASE (défaut « (default) »), FORUM_ADMIN_KEY (modération), FORUM_SALT (empreinte des appareils)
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
const forumMode = env.FORUM_STORE || 'memory';
if (forumMode === 'firestore') {
  const projectId = env.FORUM_PROJECT_ID || env.GOOGLE_CLOUD_PROJECT || await metadataProjectId();
  forum = createForum({
    store: createFirestoreForumStore({ projectId, database: env.FORUM_DATABASE || '(default)', token: metadataTokenSource() }),
    salt: env.FORUM_SALT || 'lma-forum',
  });
} else if (forumMode === 'memory') {
  console.warn('Forum en mémoire : messages perdus au redémarrage (FORUM_STORE=firestore en production).');
  forum = createForum({ store: createMemoryForumStore(), salt: env.FORUM_SALT || 'lma-forum' });
}

const port = Number(env.PORT || 8080);
createServer(createHandler({ provider, commerce, rtdnSecret: env.RTDN_SECRET || null, dailyBudget: createDailyBudget(planConfig.dailyBudget), forum, forumAdminKey: env.FORUM_ADMIN_KEY || null })).listen(port, () => {
  console.log(`Live Machine Academy : port ${port}, IA ${provider.name}, offres ${commerce ? 'actives' : 'désactivées'}, forum ${forum?.storeName ?? 'off'}`);
});
