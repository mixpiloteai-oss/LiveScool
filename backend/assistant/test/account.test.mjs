import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createMemoryDb, createFirestoreDb, forumStoreOn } from '../src/db.mjs';
import { createForum } from '../src/forum/forum.mjs';
import { createAccounts, hashPassword, passwordError, pseudoKey, verifyPassword } from '../src/account/accounts.mjs';
import { createMemoryMailer } from '../src/account/mailer.mjs';

const A = '11111111-1111-4111-8111-111111111111';

test('mots de passe : scrypt salé, vérification, règles', async () => {
  const h = await hashPassword('secret123');
  assert.match(h, /^scrypt\$16384\$8\$1\$/);
  assert.notEqual(h, await hashPassword('secret123'));
  assert.equal(await verifyPassword('secret123', h), true);
  assert.equal(await verifyPassword('secret124', h), false);
  assert.ok(passwordError('court1'));
  assert.ok(passwordError('sanschiffre'));
  assert.ok(passwordError('12345678'));
  assert.equal(passwordError('motdepasse8'), null);
  assert.equal(pseudoKey('Zoé_B.'), pseudoKey('zoe b'));
});

function setup() {
  let t = 1_000_000;
  const db = createMemoryDb();
  const mailer = createMemoryMailer();
  const forumStore = forumStoreOn(db);
  const forum = createForum({ store: forumStore, now: () => t });
  const accounts = createAccounts({ db, mailer, forumStore, now: () => t });
  return { db, mailer, forum, accounts, forumStore, advance: (ms) => { t += ms; } };
}

test('inscription : e-mail et pseudo uniques, connexion, déconnexion', async () => {
  const { accounts, db } = setup();
  const r = await accounts.register({ email: ' Tif@Mail.com ', password: 'motdepasse1', pseudo: 'Tif' });
  assert.equal(r.ok, true);
  assert.equal(r.value.account.email, 'tif@mail.com');
  const raw = JSON.stringify(await db.get('accounts', r.value.account.id));
  assert.ok(!raw.includes('motdepasse1'));
  assert.equal((await accounts.register({ email: 'tif@mail.com', password: 'motdepasse1', pseudo: 'Autre' })).code, 'email_taken');
  assert.equal((await accounts.register({ email: 'b@mail.com', password: 'motdepasse1', pseudo: 'TIF' })).code, 'pseudo_taken');
  // l'e-mail réservé par l'essai refusé est libéré
  assert.equal((await accounts.register({ email: 'b@mail.com', password: 'motdepasse1', pseudo: 'Bob' })).ok, true);
  assert.equal((await accounts.login({ email: 'tif@mail.com', password: 'mauvais1' })).status, 401);
  const l = await accounts.login({ email: 'TIF@mail.com', password: 'motdepasse1' });
  assert.equal(l.ok, true);
  assert.equal((await accounts.authenticate(l.value.token)).pseudo, 'Tif');
  await accounts.logout(l.value.token);
  assert.equal(await accounts.authenticate(l.value.token), null);
  assert.equal(await accounts.authenticate('n'.repeat(43)), null);
});

test('connexion : blocage après trop d\'échecs, session expirée', async () => {
  const { accounts, advance } = setup();
  await accounts.register({ email: 'x@mail.com', password: 'motdepasse1', pseudo: 'Xavier' });
  for (let i = 0; i < 8; i++) assert.equal((await accounts.login({ email: 'x@mail.com', password: 'faux12345' })).status, 401);
  assert.equal((await accounts.login({ email: 'x@mail.com', password: 'motdepasse1' })).status, 429);
  advance(16 * 60_000);
  const ok = await accounts.login({ email: 'x@mail.com', password: 'motdepasse1' });
  assert.equal(ok.ok, true);
  advance(181 * 86_400_000);
  assert.equal(await accounts.authenticate(ok.value.token), null);
});

test('mot de passe oublié : code par e-mail, essais limités, anciennes sessions fermées', async () => {
  const { accounts, mailer, advance } = setup();
  const r = await accounts.register({ email: 'x@mail.com', password: 'motdepasse1', pseudo: 'Xavier' });
  assert.equal((await accounts.forgot({ email: 'inconnu@mail.com' })).ok, true); // pas de divulgation
  assert.equal(mailer.sent.length, 0);
  await accounts.forgot({ email: 'X@mail.com' });
  assert.equal(mailer.sent.length, 1);
  const code = /(\d{6})/.exec(mailer.sent[0].text)[1];
  assert.equal((await accounts.reset({ email: 'x@mail.com', code: '000000' === code ? '111111' : '000000', password: 'nouveau123' })).code, 'bad_code');
  const ok = await accounts.reset({ email: 'x@mail.com', code, password: 'nouveau123' });
  assert.equal(ok.ok, true);
  assert.equal(await accounts.authenticate(r.value.token), null);
  assert.equal((await accounts.login({ email: 'x@mail.com', password: 'nouveau123' })).ok, true);
  assert.equal((await accounts.reset({ email: 'x@mail.com', code, password: 'encore1234' })).code, 'bad_code'); // code à usage unique
  await accounts.forgot({ email: 'x@mail.com' });
  const code2 = /(\d{6})/.exec(mailer.sent[1].text)[1];
  advance(16 * 60_000);
  assert.equal((await accounts.reset({ email: 'x@mail.com', code: code2, password: 'encore1234' })).code, 'bad_code'); // expiré
  const noMail = createAccounts({ db: createMemoryDb() });
  assert.equal((await noMail.forgot({ email: 'x@mail.com' })).status, 503);
});

test('progression copiée par machine ; suppression du compte complète et forum anonymisé', async () => {
  const { accounts, forum, db } = setup();
  const r = await accounts.register({ email: 'x@mail.com', password: 'motdepasse1', pseudo: 'Xavier' });
  const user = await accounts.authenticate(r.value.token);
  assert.equal((await accounts.getProgress(user, 'moog-dfam')).value.data, null);
  await accounts.putProgress(user, { machineId: 'moog-dfam', data: { completedLessons: ['dfam-m1-l1'] } });
  assert.deepEqual((await accounts.getProgress(user, 'moog-dfam')).value.data.completedLessons, ['dfam-m1-l1']);
  assert.equal((await accounts.putProgress(user, { machineId: '../x', data: {} })).status, 400);
  const t = (await forum.createTopic(`acct:${user.id}`, { machineId: 'moog-dfam', title: 'Kick tribe', body: 'Question', author: user.pseudo })).value.topic;
  assert.equal((await accounts.remove(user, { password: 'faux12345' }, forum.hashOf(`acct:${user.id}`))).status, 401);
  assert.equal((await accounts.remove(user, { password: 'motdepasse1' }, forum.hashOf(`acct:${user.id}`))).ok, true);
  assert.equal(await accounts.authenticate(r.value.token), null);
  assert.equal(await db.get('accounts', user.id), null);
  assert.equal((await db.where('account_progress', 'accountId', user.id)).length, 0);
  assert.equal((await forum.get(A, t.id)).value.topic.author, '[compte supprimé]');
  // e-mail et pseudo de nouveau libres
  assert.equal((await accounts.register({ email: 'x@mail.com', password: 'motdepasse1', pseudo: 'Xavier' })).ok, true);
});

test('Firestore : création atomique (409 = déjà pris)', async () => {
  const docs = new Map();
  const fetchImpl = async (url, init) => {
    const res = (status, v = {}) => ({ ok: status < 300, status, json: async () => v, text: async () => '' });
    if (init.method === 'POST' && url.includes('?documentId=')) {
      const [col, id] = [url.split('/documents/')[1].split('?')[0], decodeURIComponent(url.split('documentId=')[1])];
      if (docs.has(`${col}/${id}`)) return res(409);
      docs.set(`${col}/${id}`, JSON.parse(init.body).fields);
      return res(200);
    }
    if (init.method === 'GET') { const f = docs.get(decodeURIComponent(url.split('/documents/')[1])); return f ? res(200, { fields: f }) : res(404); }
    if (init.method === 'DELETE') { docs.delete(decodeURIComponent(url.split('/documents/')[1])); return res(200); }
    if (init.method === 'PATCH') { docs.set(decodeURIComponent(url.split('/documents/')[1]), JSON.parse(init.body).fields); return res(200); }
    return res(200, []);
  };
  const db = createFirestoreDb({ projectId: 'p', token: async () => 'tok', fetchImpl });
  assert.equal(await db.create('account_pseudos', 'tif', { accountId: '1' }), true);
  assert.equal(await db.create('account_pseudos', 'tif', { accountId: '2' }), false);
  assert.equal((await db.get('account_pseudos', 'tif')).accountId, '1');
  await db.del('account_pseudos', 'tif');
  assert.equal(await db.get('account_pseudos', 'tif'), null);
});

test('HTTP : comptes, synchro et forum réservé aux comptes connectés', async () => {
  const db = createMemoryDb();
  const forumStore = forumStoreOn(db);
  const forum = createForum({ store: forumStore });
  const accounts = createAccounts({ db, mailer: createMemoryMailer(), forumStore });
  const server = createServer(createHandler({ provider: { name: 'fake' }, forum, accounts, log: {} }));
  await new Promise((r) => server.listen(0, r));
  const base = `http://127.0.0.1:${server.address().port}`;
  const post = (path, body, token) => fetch(`${base}${path}`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'x-lma-install': A, ...(token ? { authorization: `Bearer ${token}` } : {}) },
    body: JSON.stringify(body),
  });
  try {
    const reg = await post('/v1/account/register', { email: 'x@mail.com', password: 'motdepasse1', pseudo: 'Xavier' });
    assert.equal(reg.status, 200);
    const { token } = await reg.json();
    assert.equal((await post('/v1/account/register', { email: 'y@mail.com', password: 'motdepasse1', pseudo: 'xavier' })).status, 409);
    const me = await (await fetch(`${base}/v1/account/me`, { headers: { authorization: `Bearer ${token}` } })).json();
    assert.equal(me.account.pseudo, 'Xavier');
    assert.equal((await fetch(`${base}/v1/account/me`)).status, 401);
    const topic = { machineId: 'moog-dfam', title: 'Kick tribe', body: 'Question', author: 'Usurpateur' };
    assert.equal((await post('/v1/forum/topics', topic)).status, 401);
    const created = await (await post('/v1/forum/topics', topic, token)).json();
    assert.equal(created.topic.author, 'Xavier'); // pseudo du compte, pas celui envoyé
    assert.equal(created.topic.mine, true);
    const list = await (await fetch(`${base}/v1/forum/topics?machineId=moog-dfam`, { headers: { 'x-lma-install': A } })).json();
    assert.equal(list.topics.length, 1); // lecture libre
    const put = await fetch(`${base}/v1/sync/progress`, {
      method: 'PUT', headers: { 'content-type': 'application/json', authorization: `Bearer ${token}` },
      body: JSON.stringify({ machineId: 'moog-dfam', data: { completedLessons: ['dfam-m1-l1'] } }),
    });
    assert.equal(put.status, 200);
    const got = await (await fetch(`${base}/v1/sync/progress?machineId=moog-dfam`, { headers: { authorization: `Bearer ${token}` } })).json();
    assert.deepEqual(got.data.completedLessons, ['dfam-m1-l1']);
    assert.equal((await post('/v1/account/logout', {}, token)).status, 200);
    assert.equal((await fetch(`${base}/v1/sync/progress?machineId=moog-dfam`, { headers: { authorization: `Bearer ${token}` } })).status, 401);
    const health = await (await fetch(`${base}/health`)).json();
    assert.equal(health.accounts, 'on');
  } finally {
    await new Promise((r) => server.close(r));
  }
});
