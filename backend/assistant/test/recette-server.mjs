// Serveur de RECETTE (tests uniquement, jamais en production) : base en mémoire, IA de test, deux comptes :
//   plugin@recette.test / recette123 (gratuit) et premium@recette.test / recette123 (Premium offert 30 jours).
//   PORT=8099 node test/recette-server.mjs
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createMemoryDb, forumStoreOn } from '../src/db.mjs';
import { createAccounts } from '../src/account/accounts.mjs';
import { createMemoryMailer } from '../src/account/mailer.mjs';
import { createContest } from '../src/lives/contest.mjs';
import { createProvider } from '../src/providers/provider.mjs';

const db = createMemoryDb();
const accounts = createAccounts({ db, mailer: createMemoryMailer(), forumStore: forumStoreOn(db) });
const contest = createContest({ db, log: {} });
const provider = await createProvider('test', { LMA_TEST_SERVER: '1' });
for (const [email, pseudo, premium] of [['plugin@recette.test', 'Plugin', false], ['premium@recette.test', 'Premium', true]]) {
  const r = await accounts.register({ email, password: 'recette123', pseudo });
  if (premium) await db.put('premium_grants', r.value.account.id, { until: Date.now() + 30 * 86_400_000, history: [] });
}
const port = Number(process.env.PORT || 8099);
createServer(createHandler({ provider, accounts, db, contest })).listen(port, () => console.log(`Serveur de recette : http://127.0.0.1:${port}`));
