import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createForum } from '../src/forum/forum.mjs';
import { createFirestoreForumStore, createMemoryForumStore, firestoreCodec } from '../src/forum/store.mjs';
import { parseReply, parseTopic, rejectReason } from '../src/forum/moderation.mjs';

const A = '11111111-1111-4111-8111-111111111111';
const B = '22222222-2222-4222-9222-222222222222';
const C = '33333333-3333-4333-a333-333333333333';
const D = '44444444-4444-4444-b444-444444444444';
const topic = (extra = {}) => ({ machineId: 'moog-dfam', style: 'Tribe', title: 'Kick tribe sur DFAM', body: 'Comment régler le pitch du VCO 1 ?', author: 'Tif', ...extra });

test('modération : insultes, liens, contacts refusés ; musique acceptée', () => {
  assert.equal(rejectReason('Le retard du delay est trop long, je crève de chaud'), null);
  assert.equal(rejectReason('Super patch, merci !'), null);
  assert.match(rejectReason('t\'es un CONNARD'), /insultants/);
  assert.match(rejectReason('Enculé va'), /insultants/);
  assert.match(rejectReason('voir https://exemple.com'), /liens/);
  assert.match(rejectReason('regarde www.site.fr'), /liens/);
  assert.match(rejectReason('écris-moi a.b@mail.com'), /e-mail/);
  assert.match(rejectReason('appelle 06 12 34 56 78'), /téléphone/);
  assert.equal(parseTopic(topic({ title: 'ok' })).ok, false);
  assert.equal(parseTopic(topic({ machineId: '../x' })).ok, false);
  assert.equal(parseTopic(topic({ author: 'x' })).ok, false);
  assert.equal(parseTopic(topic({ author: '<script>' })).ok, false);
  assert.equal(parseReply({ body: 'a'.repeat(2001), author: 'Tif' }).ok, false);
  const ok = parseTopic(topic({ title: '  Kick   tribe  ', body: 'a\n\n\n\n\nb' }));
  assert.equal(ok.value.title, 'Kick tribe');
  assert.equal(ok.value.body, 'a\n\nb');
});

test('forum : sujets, réponses, tri par activité, aucun identifiant stocké en clair', async () => {
  let t = 1000;
  const store = createMemoryForumStore();
  const forum = createForum({ store, now: () => t });
  const s1 = (await forum.createTopic(A, topic())).value.topic;
  t = 2000;
  const s2 = (await forum.createTopic(B, topic({ title: 'Acid sur DFAM', style: 'Acidcore' }))).value.topic;
  assert.equal(s1.mine, true);
  let list = (await forum.list(A, 'moog-dfam')).value.topics;
  assert.deepEqual(list.map((x) => x.id), [s2.id, s1.id]);
  assert.equal(list[0].mine, false);
  t = 3000;
  const r = await forum.reply(B, s1.id, { body: 'Tourne PITCH 1 doucement.', author: 'Max' });
  assert.equal(r.ok, true);
  list = (await forum.list(A, 'moog-dfam')).value.topics;
  assert.equal(list[0].id, s1.id);
  assert.equal(list[0].replyCount, 1);
  assert.equal((await forum.list(A, 'moog-dfam', 'Acidcore')).value.topics.length, 1);
  assert.equal((await forum.list(A, 'roland-tr-8s')).value.topics.length, 0);
  const full = (await forum.get(A, s1.id)).value;
  assert.equal(full.replies.length, 1);
  assert.equal(full.replies[0].author, 'Max');
  const raw = JSON.stringify([...(await store.listTopics('moog-dfam')), ...(await store.listReplies(s1.id))]);
  assert.ok(!raw.includes(A) && !raw.includes(B));
});

test('forum : masqué au 3e signalement d\'appareils différents, admin restaure ou supprime', async () => {
  const forum = createForum({ store: createMemoryForumStore() });
  const s = (await forum.createTopic(A, topic())).value.topic;
  assert.equal((await forum.report(A, 'topic', s.id)).ok, false); // son propre message
  assert.equal((await forum.report(B, 'topic', s.id)).value.hidden, false);
  assert.equal((await forum.report(B, 'topic', s.id)).value.hidden, false); // même appareil compté une fois
  assert.equal((await forum.report(C, 'topic', s.id)).value.hidden, false);
  assert.equal((await forum.report(D, 'topic', s.id)).value.hidden, true);
  assert.equal((await forum.list(A, 'moog-dfam')).value.topics.length, 0);
  assert.equal((await forum.get(A, s.id)).status, 404);
  assert.equal((await forum.hiddenItems()).value.items.length, 1);
  await forum.moderate('topic', s.id, 'restore');
  assert.equal((await forum.list(A, 'moog-dfam')).value.topics.length, 1);
  await forum.moderate('topic', s.id, 'delete');
  assert.equal((await forum.list(A, 'moog-dfam')).value.topics.length, 0);
  assert.equal((await forum.hiddenItems()).value.items.length, 0);
});

test('forum : limites par appareil et par jour', async () => {
  const forum = createForum({ store: createMemoryForumStore(), limits: { ...(await import('../src/forum/moderation.mjs')).FORUM_LIMITS, topicsPerDay: 2 } });
  assert.equal((await forum.createTopic(A, topic())).ok, true);
  assert.equal((await forum.createTopic(A, topic())).ok, true);
  const third = await forum.createTopic(A, topic());
  assert.equal(third.status, 429);
  assert.equal((await forum.createTopic(B, topic())).ok, true);
});

test('Firestore REST : encodage, requêtes par égalité, jeton Bearer', async () => {
  const obj = { id: 'x', n: 3, ok: true, s: 'é', arr: ['a'], nul: null };
  assert.deepEqual(firestoreCodec.fromFields(firestoreCodec.toFields(obj)), obj);
  const docs = new Map();
  const calls = [];
  const fetchImpl = async (url, init) => {
    calls.push({ url, init });
    assert.equal(init.headers.authorization, 'Bearer tok');
    const json = (v, status = 200) => ({ ok: status < 300, status, json: async () => v, text: async () => JSON.stringify(v) });
    if (init.method === 'PATCH') { docs.set(url.split('/documents/')[1], JSON.parse(init.body).fields); return json({}); }
    if (init.method === 'GET') { const f = docs.get(url.split('/documents/')[1]); return f ? json({ fields: f }) : json({}, 404); }
    const q = JSON.parse(init.body).structuredQuery;
    const col = q.from[0].collectionId;
    const { fieldPath } = q.where.fieldFilter.field;
    const want = Object.values(q.where.fieldFilter.value)[0];
    return json([...docs.entries()].filter(([k, f]) => k.startsWith(`${col}/`) && Object.values(f[fieldPath] ?? {})[0] === want).map(([, f]) => ({ document: { fields: f } })));
  };
  const store = createFirestoreForumStore({ projectId: 'p', token: async () => 'tok', fetchImpl });
  const forum = createForum({ store });
  const s = (await forum.createTopic(A, topic())).value.topic;
  await forum.reply(B, s.id, { body: 'Réponse', author: 'Max' });
  const full = (await forum.get(A, s.id)).value;
  assert.equal(full.topic.replyCount, 1);
  assert.equal(full.replies[0].body, 'Réponse');
  assert.equal((await forum.get(A, '00000000-0000-4000-8000-000000000000')).status, 404);
  assert.ok(calls[0].url.startsWith('https://firestore.googleapis.com/v1/projects/p/databases/(default)/documents/forum_topics/'));
});

async function serve(handler) {
  const server = createServer(handler);
  await new Promise((r) => server.listen(0, r));
  const base = `http://127.0.0.1:${server.address().port}`;
  return { base, close: () => new Promise((r) => server.close(r)) };
}

test('HTTP : routes du forum, identifiant obligatoire, admin protégé', async () => {
  const forum = createForum({ store: createMemoryForumStore() });
  const { base, close } = await serve(createHandler({ provider: { name: 'fake', complete: async () => ({ text: 'x' }) }, forum, forumAdminKey: 'secret-admin', log: {} }));
  try {
    const h = (id) => ({ 'content-type': 'application/json', 'x-lma-install': id });
    assert.equal((await fetch(`${base}/v1/forum/topics?machineId=moog-dfam`)).status, 400);
    const created = await fetch(`${base}/v1/forum/topics`, { method: 'POST', headers: h(A), body: JSON.stringify(topic()) });
    assert.equal(created.status, 200);
    const { topic: t } = await created.json();
    const bad = await fetch(`${base}/v1/forum/topics`, { method: 'POST', headers: h(A), body: JSON.stringify(topic({ body: 'sale connard' })) });
    assert.equal(bad.status, 422);
    assert.match((await bad.json()).error.message, /insultants/);
    const rep = await fetch(`${base}/v1/forum/topics/${t.id}/replies`, { method: 'POST', headers: h(B), body: JSON.stringify({ body: 'Merci', author: 'Max' }) });
    assert.equal(rep.status, 200);
    const got = await (await fetch(`${base}/v1/forum/topics/${t.id}`, { headers: h(A) })).json();
    assert.equal(got.replies.length, 1);
    const list = await (await fetch(`${base}/v1/forum/topics?machineId=moog-dfam`, { headers: h(B) })).json();
    assert.equal(list.topics.length, 1);
    const rp = await fetch(`${base}/v1/forum/report`, { method: 'POST', headers: h(B), body: JSON.stringify({ kind: 'reply', id: got.replies[0].id }) });
    assert.equal(rp.status, 422); // propre réponse
    assert.equal((await fetch(`${base}/v1/forum/admin/hidden`, { headers: { 'x-lma-admin': 'non' } })).status, 403);
    assert.equal((await fetch(`${base}/v1/forum/admin/hidden`, { headers: { 'x-lma-admin': 'secret-admin' } })).status, 200);
    const del = await fetch(`${base}/v1/forum/admin/moderate`, { method: 'POST', headers: { 'x-lma-admin': 'secret-admin' }, body: JSON.stringify({ kind: 'topic', id: t.id, action: 'delete' }) });
    assert.equal(del.status, 200);
    assert.equal((await fetch(`${base}/v1/forum/topics/${t.id}`, { headers: h(A) })).status, 404);
    const health = await (await fetch(`${base}/health`)).json();
    assert.equal(health.forum, 'memory');
  } finally {
    await close();
  }
});

test('HTTP : forum désactivé et admin sans clé configurée', async () => {
  const { base, close } = await serve(createHandler({ provider: { name: 'fake' }, log: {} }));
  try {
    assert.equal((await fetch(`${base}/v1/forum/topics?machineId=x1`, { headers: { 'x-lma-install': A } })).status, 503);
  } finally {
    await close();
  }
  const forum = createForum({ store: createMemoryForumStore() });
  const s2 = await serve(createHandler({ provider: { name: 'fake' }, forum, log: {} }));
  try {
    assert.equal((await fetch(`${s2.base}/v1/forum/admin/hidden`, { headers: { 'x-lma-admin': '' } })).status, 403);
  } finally {
    await s2.close();
  }
});
