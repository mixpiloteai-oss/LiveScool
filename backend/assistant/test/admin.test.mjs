import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createMemoryDb, forumStoreOn } from '../src/db.mjs';
import { createForum } from '../src/forum/forum.mjs';
import { createAccounts } from '../src/account/accounts.mjs';
import { createSettings, mergeSettings, DEFAULT_SETTINGS } from '../src/admin/settings.mjs';

const A = '11111111-1111-4111-8111-111111111111';

test('réglages : validation et fusion partielle', () => {
  assert.equal(mergeSettings(DEFAULT_SETTINGS, { forumMode: 'x' }).ok, false);
  assert.equal(mergeSettings(DEFAULT_SETTINGS, { topicsPerDay: -1 }).ok, false);
  assert.equal(mergeSettings(DEFAULT_SETTINGS, { announcement: 'a'.repeat(281) }).ok, false);
  const r = mergeSettings(DEFAULT_SETTINGS, { forumMode: 'readonly', bannedWords: [' Spam ', 'spam', 'x', 3] });
  assert.equal(r.value.forumMode, 'readonly');
  assert.deepEqual(r.value.bannedWords, ['spam']);
  assert.equal(r.value.repliesPerDay, DEFAULT_SETTINGS.repliesPerDay);
});

async function server() {
  const db = createMemoryDb();
  const forumStore = forumStoreOn(db);
  const settings = createSettings({ db, ttlMs: 0 });
  const forum = createForum({ store: forumStore, settings: () => settings.get() });
  const accounts = createAccounts({ db, forumStore, adminEmails: ['Admin@Mail.com'] });
  const s = createServer(createHandler({ provider: { name: 'fake' }, forum, accounts, db, settings, log: {} }));
  await new Promise((r) => s.listen(0, r));
  const base = `http://127.0.0.1:${s.address().port}`;
  const call = async (method, path, body, token) => {
    const r = await fetch(`${base}${path}`, {
      method,
      headers: { 'content-type': 'application/json', 'x-lma-install': A, ...(token ? { authorization: `Bearer ${token}` } : {}) },
      body: body ? JSON.stringify(body) : undefined,
    });
    return { status: r.status, json: await r.json() };
  };
  const register = async (email, pseudo) => (await call('POST', '/v1/account/register', { email, password: 'motdepasse1', pseudo })).json;
  return { call, register, close: () => new Promise((r) => s.close(r)) };
}

test('admin : rôle par e-mail serveur, réglages, annonce, modes du forum', async () => {
  const { call, register, close } = await server();
  try {
    const admin = await register('admin@mail.com', 'Tif');
    const user = await register('user@mail.com', 'Max');
    assert.equal(admin.account.admin, true);
    assert.equal(user.account.admin, false);
    assert.equal((await call('GET', '/v1/admin/stats', null, user.token)).status, 403);
    assert.equal((await call('GET', '/v1/admin/stats')).status, 401);
    const stats = await call('GET', '/v1/admin/stats', null, admin.token);
    assert.equal(stats.status, 200);
    assert.equal(stats.json.accounts, 2);

    assert.equal((await call('PUT', '/v1/admin/settings', { announcement: 'Nouveau cours DFAM !', forumMode: 'readonly' }, admin.token)).status, 200);
    assert.deepEqual((await call('GET', '/v1/config')).json, { announcement: 'Nouveau cours DFAM !', forumMode: 'readonly', livesMode: 'open' });
    const topic = { machineId: 'moog-dfam', title: 'Kick tribe', body: 'Question' };
    assert.equal((await call('POST', '/v1/forum/topics', topic, user.token)).json.error.code, 'forum_readonly');
    assert.equal((await call('POST', '/v1/forum/topics', topic, admin.token)).status, 200); // l'admin peut annoncer
    await call('PUT', '/v1/admin/settings', { forumMode: 'closed' }, admin.token);
    assert.equal((await call('GET', '/v1/forum/topics?machineId=moog-dfam', null, user.token)).json.error.code, 'forum_closed');
    await call('PUT', '/v1/admin/settings', { forumMode: 'open', bannedWords: ['arnaque'] }, admin.token);
    assert.equal((await call('POST', '/v1/forum/topics', { ...topic, body: 'une arnaque' }, user.token)).status, 422);
  } finally {
    await close();
  }
});

test('admin : file de modération, épingler, verrouiller, supprimer, rétablir', async () => {
  const { call, register, close } = await server();
  try {
    const admin = await register('admin@mail.com', 'Tif');
    const u1 = await register('u1@mail.com', 'Un');
    const u2 = await register('u2@mail.com', 'Deux');
    const t1 = (await call('POST', '/v1/forum/topics', { machineId: 'moog-dfam', title: 'Premier sujet', body: 'Texte A' }, u1.token)).json.topic;
    const t2 = (await call('POST', '/v1/forum/topics', { machineId: 'moog-dfam', title: 'Second sujet', body: 'Texte B' }, u1.token)).json.topic;
    // épingler le plus ancien : il passe en tête
    await call('POST', '/v1/admin/moderate', { kind: 'topic', id: t1.id, action: 'pin' }, admin.token);
    let list = (await call('GET', '/v1/forum/topics?machineId=moog-dfam', null, u2.token)).json.topics;
    assert.deepEqual(list.map((t) => t.id), [t1.id, t2.id]);
    assert.equal(list[0].pinned, true);
    // verrouiller : plus de réponses (sauf admin)
    await call('POST', '/v1/admin/moderate', { kind: 'topic', id: t1.id, action: 'lock' }, admin.token);
    assert.equal((await call('POST', `/v1/forum/topics/${t1.id}/replies`, { body: 'Re' }, u2.token)).json.error.code, 'topic_locked');
    assert.equal((await call('POST', `/v1/forum/topics/${t1.id}/replies`, { body: 'Sujet clos' }, admin.token)).status, 200);
    // un signalement : dans la file, encore visible
    await call('POST', '/v1/forum/report', { kind: 'topic', id: t2.id }, u2.token);
    let flagged = (await call('GET', '/v1/admin/flagged', null, admin.token)).json.items;
    assert.equal(flagged.length, 1);
    assert.equal(flagged[0].hidden, false);
    await call('POST', '/v1/admin/moderate', { kind: 'topic', id: t2.id, action: 'dismiss' }, admin.token);
    assert.equal((await call('GET', '/v1/admin/flagged', null, admin.token)).json.items.length, 0);
    await call('POST', '/v1/admin/moderate', { kind: 'topic', id: t2.id, action: 'delete' }, admin.token);
    list = (await call('GET', '/v1/forum/topics?machineId=moog-dfam', null, u2.token)).json.topics;
    assert.deepEqual(list.map((t) => t.id), [t1.id]);
    assert.equal((await call('POST', '/v1/admin/moderate', { kind: 'reply', id: t1.id, action: 'pin' }, admin.token)).status, 404);
    assert.equal((await call('POST', '/v1/admin/moderate', { kind: 'topic', id: t1.id, action: 'boom' }, admin.token)).status, 400);
  } finally {
    await close();
  }
});

test('admin : recherche et suspension des utilisateurs', async () => {
  const { call, register, close } = await server();
  try {
    const admin = await register('admin@mail.com', 'Tif');
    const u = await register('user@mail.com', 'Zoé_B');
    assert.equal((await call('GET', '/v1/admin/users?q=x', null, admin.token)).status, 422);
    const byPseudo = (await call('GET', `/v1/admin/users?q=${encodeURIComponent('zoe b')}`, null, admin.token)).json.users;
    assert.equal(byPseudo.length, 1);
    assert.equal((await call('GET', '/v1/admin/users?q=USER@mail.com', null, admin.token)).json.users[0].pseudo, 'Zoé_B');
    assert.equal((await call('POST', '/v1/admin/users/ban', { accountId: u.account.id, banned: true }, admin.token)).json.account.banned, true);
    const topic = { machineId: 'moog-dfam', title: 'Kick tribe', body: 'Question' };
    assert.equal((await call('POST', '/v1/forum/topics', topic, u.token)).json.error.code, 'account_banned');
    assert.equal((await call('GET', '/v1/account/me', null, u.token)).json.account.banned, true);
    await call('POST', '/v1/admin/users/ban', { accountId: u.account.id, banned: false }, admin.token);
    assert.equal((await call('POST', '/v1/forum/topics', topic, u.token)).status, 200);
    assert.equal((await call('POST', '/v1/admin/users/ban', { accountId: admin.account.id, banned: true }, admin.token)).status, 422);
  } finally {
    await close();
  }
});
