import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { createHandler } from '../src/app.mjs';
import { createMemoryDb, forumStoreOn } from '../src/db.mjs';
import { createAccounts } from '../src/account/accounts.mjs';
import { createMemoryMailer } from '../src/account/mailer.mjs';
import { createContest } from '../src/lives/contest.mjs';
import { PLUGIN_AI_PER_DAY } from '../src/plugin/routes.mjs';

async function serve(provider = { name: 'fake', complete: async () => ({ text: 'Ouvre le navigateur à gauche (p. 120).', truncated: false }) }) {
  const db = createMemoryDb();
  const accounts = createAccounts({ db, mailer: createMemoryMailer(), forumStore: forumStoreOn(db) });
  const contest = createContest({ db, log: {} });
  const server = createServer(createHandler({ provider, accounts, db, contest, log: {} }));
  await new Promise((r) => server.listen(0, r));
  const base = `http://127.0.0.1:${server.address().port}`;
  const call = async (method, path, token, body) => {
    const r = await fetch(base + path, { method, headers: { 'content-type': 'application/json', ...(token ? { authorization: `Bearer ${token}` } : {}) }, body: body ? JSON.stringify(body) : undefined });
    return { status: r.status, json: await r.json() };
  };
  return { call, db, close: () => server.close() };
}

const question = {
  machine: { id: 'ableton-live-12', name: 'Ableton Live 12' },
  lesson: { id: 'abl12-m1-l1', title: 'Installer, régler le son' },
  context: [{ title: 'Installer', text: 'Les Réglages regroupent la langue et le zoom.', ref: 'Manuel Ableton Live 12, p. 25' }],
  history: [],
  message: 'Où règle-t-on la langue ?',
};

test('plugin : statut Premium calculé par le serveur, assistant réservé à Premium', async () => {
  const s = await serve();
  try {
    assert.equal((await s.call('GET', '/v1/account/premium')).status, 401);
    const { token, account } = (await s.call('POST', '/v1/account/register', null, { email: 'p@b.fr', password: 'motdepasse1', pseudo: 'Pia' })).json;
    let st = await s.call('GET', '/v1/account/premium', token);
    assert.equal(st.json.premium, false);
    const refused = await s.call('POST', '/v1/plugin/assistant', token, question);
    assert.equal(refused.status, 403);
    assert.equal(refused.json.error.code, 'premium_required');
    // Mois de Premium gagnés au concours
    await s.db.put('premium_grants', account.id, { until: Date.now() + 30 * 86_400_000, history: [] });
    st = await s.call('GET', '/v1/account/premium', token);
    assert.equal(st.json.premium, true);
    assert.deepEqual(st.json.sources, ['concours']);
    const ok = await s.call('POST', '/v1/plugin/assistant', token, question);
    assert.equal(ok.status, 200);
    assert.match(ok.json.reply, /navigateur/);
    assert.equal(ok.json.remaining, PLUGIN_AI_PER_DAY - 1);
    assert.equal((await s.call('POST', '/v1/plugin/assistant', token, { ...question, message: '' })).status, 400);
  } finally { s.close(); }
});

test('plugin : une erreur du fournisseur ne consomme pas de quota', async () => {
  let fail = true;
  const s = await serve({ name: 'fake', complete: async () => { if (fail) throw new Error('boom'); return { text: 'ok', truncated: false }; } });
  try {
    const { token, account } = (await s.call('POST', '/v1/account/register', null, { email: 'q@b.fr', password: 'motdepasse1', pseudo: 'Quentin' })).json;
    await s.db.put('premium_grants', account.id, { until: Date.now() + 86_400_000, history: [] });
    assert.equal((await s.call('POST', '/v1/plugin/assistant', token, question)).status, 502);
    fail = false;
    assert.equal((await s.call('POST', '/v1/plugin/assistant', token, question)).json.remaining, PLUGIN_AI_PER_DAY - 1);
  } finally { s.close(); }
});
