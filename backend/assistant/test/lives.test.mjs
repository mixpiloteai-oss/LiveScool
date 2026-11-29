import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createMemoryDb, forumStoreOn } from '../src/db.mjs';
import { createForum } from '../src/forum/forum.mjs';
import { createAccounts } from '../src/account/accounts.mjs';
import { createSettings } from '../src/admin/settings.mjs';
import { createLives } from '../src/lives/lives.mjs';
import { createMemoryBlobStore, parseRange, sniffAudio } from '../src/lives/blob.mjs';

const mp3 = () => Buffer.concat([Buffer.from('ID3\u0003\u0000\u0000\u0000\u0000\u0000\u0000', 'latin1'), Buffer.alloc(20_000, 7)]);

test('formats audio reconnus par leurs octets, plages d\'octets', () => {
  assert.equal(sniffAudio(mp3()).ext, 'mp3');
  assert.equal(sniffAudio(Buffer.concat([Buffer.from('RIFF\u0000\u0000\u0000\u0000WAVE', 'latin1'), Buffer.alloc(10)])).ext, 'wav');
  assert.equal(sniffAudio(Buffer.concat([Buffer.alloc(4), Buffer.from('ftypM4A ', 'latin1')])).ext, 'm4a');
  assert.equal(sniffAudio(Buffer.from('%PDF-1.7 pas un son')), null);
  assert.deepEqual(parseRange('bytes=0-99', 1000), { start: 0, end: 99 });
  assert.deepEqual(parseRange('bytes=900-', 1000), { start: 900, end: 999 });
  assert.deepEqual(parseRange('bytes=-100', 1000), { start: 900, end: 999 });
  assert.equal(parseRange('bytes=2000-', 1000), null);
});

async function setup() {
  const db = createMemoryDb();
  const forumStore = forumStoreOn(db);
  const settings = createSettings({ db, ttlMs: 0 });
  const forum = createForum({ store: forumStore, settings: () => settings.get() });
  const accounts = createAccounts({ db, forumStore, adminEmails: ['admin@mail.com'] });
  const blobs = createMemoryBlobStore();
  const lives = createLives({ db, blobs, hashOf: forum.hashOf, settings: () => settings.get() });
  const s = createServer(createHandler({ provider: { name: 'fake' }, forum, accounts, db, settings, lives, log: {} }));
  await new Promise((r) => s.listen(0, r));
  const base = `http://127.0.0.1:${s.address().port}`;
  const call = async (method, path, body, token, raw = false) => {
    const r = await fetch(`${base}${path}`, {
      method,
      headers: { ...(raw ? { 'content-type': 'application/octet-stream' } : { 'content-type': 'application/json' }), ...(token ? { authorization: `Bearer ${token}` } : {}) },
      body: body === undefined || body === null ? undefined : raw ? body : JSON.stringify(body),
    });
    return { status: r.status, json: r.headers.get('content-type')?.includes('json') ? await r.json() : null, res: r };
  };
  const register = async (email, pseudo) => (await call('POST', '/v1/account/register', { email, password: 'motdepasse1', pseudo })).json;
  const post = (token, q, buf = mp3()) => call('POST', `/v1/lives?${new URLSearchParams(q)}`, buf, token, true);
  return { db, blobs, base, call, register, post, close: () => new Promise((r) => s.close(r)) };
}

test('lives : publier, écouter (plages), liker une fois par compte, commenter', async () => {
  const { call, register, post, blobs, close } = await setup();
  try {
    const a = await register('a@mail.com', 'Tif');
    const b = await register('b@mail.com', 'Max');
    const q = { title: 'Live tribe 175', description: 'DFAM + TD-3', machineId: 'moog-dfam', style: 'Tribe' };
    assert.equal((await post(null, q)).status, 401);
    assert.equal((await post(a.token, q, Buffer.from('%PDF-1.7 ' + 'x'.repeat(10_000)))).status, 415);
    assert.equal((await post(a.token, { ...q, title: 'x' })).status, 422);
    const created = await post(a.token, q);
    assert.equal(created.status, 200);
    const live = created.json.live;
    assert.equal(live.author, 'Tif');
    assert.equal(live.mine, true);
    assert.equal(blobs.has(`lives/${live.id}.mp3`), true);

    const list = (await call('GET', '/v1/lives')).json.lives;
    assert.equal(list.length, 1);
    assert.equal(list[0].liked, false);

    const l1 = (await call('POST', `/v1/lives/${live.id}/like`, {}, b.token)).json;
    assert.deepEqual(l1, { liked: true, likeCount: 1 });
    assert.equal((await call('GET', '/v1/lives?sort=top', null, b.token)).json.lives[0].liked, true);
    const l2 = (await call('POST', `/v1/lives/${live.id}/like`, {}, b.token)).json;
    assert.deepEqual(l2, { liked: false, likeCount: 0 });
    await call('POST', `/v1/lives/${live.id}/like`, {}, b.token);

    assert.equal((await call('POST', `/v1/lives/${live.id}/comments`, { body: 'sale connard' }, b.token)).status, 422);
    const com = (await call('POST', `/v1/lives/${live.id}/comments`, { body: 'Gros kick, bravo !' }, b.token)).json.comment;
    assert.equal(com.author, 'Max');
    const detail = (await call('GET', `/v1/lives/${live.id}`, null, a.token)).json;
    assert.equal(detail.live.likeCount, 1);
    assert.equal(detail.live.commentCount, 1);
    assert.equal(detail.comments[0].body, 'Gros kick, bravo !');
    // on ne supprime pas la publication d'un autre
    assert.equal((await call('POST', '/v1/lives/delete', { kind: 'live', id: live.id }, b.token)).status, 403);
    assert.equal((await call('POST', '/v1/lives/delete', { kind: 'comment', id: com.id }, b.token)).status, 200);
    assert.equal((await call('GET', `/v1/lives/${live.id}`)).json.live.commentCount, 0);
    assert.equal((await call('POST', '/v1/lives/delete', { kind: 'live', id: live.id }, a.token)).status, 200);
    assert.equal(blobs.has(`lives/${live.id}.mp3`), false);
    assert.equal((await call('GET', '/v1/lives')).json.lives.length, 0);
  } finally {
    await close();
  }
});

test('lives : audio en lecture continue avec plages d\'octets', async () => {
  const { base, register, post, close } = await setup();
  try {
    const a = await register('a@mail.com', 'Tif');
    const live = (await post(a.token, { title: 'Set acid', machineId: 'behringer-td-3' })).json.live;
    const full = await fetch(`${base}/v1/lives/${live.id}/audio`);
    assert.equal(full.status, 200);
    assert.equal(full.headers.get('content-type'), 'audio/mpeg');
    assert.equal((await full.arrayBuffer()).byteLength, mp3().length);
    const part = await fetch(`${base}/v1/lives/${live.id}/audio`, { headers: { range: 'bytes=0-99' } });
    assert.equal(part.status, 206);
    assert.equal(part.headers.get('content-range'), `bytes 0-99/${mp3().length}`);
    assert.equal((await part.arrayBuffer()).byteLength, 100);
  } finally {
    await close();
  }
});

test('lives : signalements, modération admin, limites, suppression du compte', async () => {
  const { call, register, post, db, close } = await setup();
  try {
    const admin = await register('admin@mail.com', 'Admin');
    const a = await register('a@mail.com', 'Tif');
    const users = [];
    for (const n of ['Un', 'Deux', 'Trois']) users.push(await register(`${n}@mail.com`, n));
    const live = (await post(a.token, { title: 'Live hardtek', machineId: 'moog-dfam' })).json.live;
    await call('POST', '/v1/lives/report', { kind: 'live', id: live.id }, users[0].token);
    let flagged = (await call('GET', '/v1/admin/flagged', null, admin.token)).json.items;
    assert.equal(flagged[0].kind, 'live');
    assert.equal(flagged[0].hidden, false);
    for (const u of users.slice(1)) await call('POST', '/v1/lives/report', { kind: 'live', id: live.id }, u.token);
    assert.equal((await call('GET', '/v1/lives')).json.lives.length, 0); // masqué au 3e
    await call('POST', '/v1/admin/moderate', { kind: 'live', id: live.id, action: 'restore' }, admin.token);
    assert.equal((await call('GET', '/v1/lives')).json.lives.length, 1);
    // limite par jour (réglage admin)
    await call('PUT', '/v1/admin/settings', { livesPerDay: 1 }, admin.token);
    assert.equal((await post(a.token, { title: 'Deuxième live', machineId: 'moog-dfam' })).status, 429);
    // lecture seule
    await call('PUT', '/v1/admin/settings', { livesMode: 'readonly' }, admin.token);
    assert.equal((await call('POST', `/v1/lives/${live.id}/comments`, { body: 'Top' }, users[0].token)).json.error.code, 'lives_readonly');
    await call('PUT', '/v1/admin/settings', { livesMode: 'open' }, admin.token);
    await call('POST', `/v1/lives/${live.id}/like`, {}, users[0].token);
    // suppression du compte de l'auteur : live et fichier effacés
    assert.equal((await call('POST', '/v1/account/delete', { password: 'motdepasse1' }, a.token)).status, 200);
    assert.equal((await call('GET', '/v1/lives')).json.lives.length, 0);
    assert.equal((await db.where('live_likes', 'liveId', live.id)).length, 0);
    const stats = (await call('GET', '/v1/admin/stats', null, admin.token)).json;
    assert.equal(stats.lives, 1);
  } finally {
    await close();
  }
});
