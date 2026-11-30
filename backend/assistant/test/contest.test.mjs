import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createMemoryDb, forumStoreOn } from '../src/db.mjs';
import { createForum } from '../src/forum/forum.mjs';
import { createAccounts } from '../src/account/accounts.mjs';
import { createLives } from '../src/lives/lives.mjs';
import { createMemoryBlobStore } from '../src/lives/blob.mjs';
import { createContest, monthEnd, monthKey } from '../src/lives/contest.mjs';

const mp3 = () => Buffer.concat([Buffer.from('ID3\u0003\u0000\u0000\u0000\u0000\u0000\u0000', 'latin1'), Buffer.alloc(20_000, 7)]);
const DAY = 86_400_000;

test('mois à l\'heure de Paris', () => {
  assert.equal(monthKey(Date.UTC(2026, 10, 30, 22, 59)), '2026-11');
  assert.equal(monthKey(Date.UTC(2026, 10, 30, 23, 1)), '2026-12');
  assert.equal(new Date(monthEnd('2026-11')).toISOString(), '2026-11-30T23:00:00.000Z');
  assert.equal(new Date(monthEnd('2026-07')).toISOString(), '2026-07-31T22:00:00.000Z');
});

test('concours mensuel : classement, anti-fraude, clôture unique, mois de Premium offerts', async () => {
  let t = Date.UTC(2026, 9, 1, 12);
  const now = () => t;
  const db = createMemoryDb();
  const forumStore = forumStoreOn(db);
  const forum = createForum({ store: forumStore, now });
  const accounts = createAccounts({ db, forumStore, now });
  const lives = createLives({ db, blobs: createMemoryBlobStore(), hashOf: forum.hashOf, now });
  const contest = createContest({ db, now, log: {} });
  const acc = {};
  for (const n of ['Ana', 'Bob', 'Cid', 'Dan', 'Eve']) {
    const r = await accounts.register({ email: `${n}@m.fr`, password: 'motdepasse1', pseudo: n });
    acc[n] = r.value.account;
  }
  t = Date.UTC(2026, 10, 5, 12);
  const id = {};
  for (const n of ['Ana', 'Bob', 'Cid', 'Dan']) {
    const r = await lives.create(acc[n], { title: `Live de ${n}`, machineId: 'behringer-td-3' }, mp3());
    assert.equal(r.ok, true, JSON.stringify(r));
    id[n] = r.value.id ?? r.value.live?.id;
    t += 60_000;
  }
  const like = (who, live) => lives.toggleLike(acc[who], id[live]);
  for (const w of ['Bob', 'Cid', 'Eve']) await like(w, 'Ana');
  await like('Ana', 'Ana'); // like de l'auteur : ne compte pas
  for (const w of ['Cid', 'Eve']) await like(w, 'Bob');
  await like('Eve', 'Cid');
  // compte récent : ses likes ne comptent pas
  t = Date.UTC(2026, 10, 20, 12);
  acc.Fay = (await accounts.register({ email: 'fay@m.fr', password: 'motdepasse1', pseudo: 'Fay' })).value.account;
  t += DAY;
  await lives.toggleLike(acc.Fay, id.Dan);

  let v = await contest.view(lives.toPublic);
  assert.equal(v.month, '2026-11');
  assert.deepEqual(v.standings.map((s) => [s.live.author, s.likes]), [['Ana', 3], ['Bob', 2], ['Cid', 1], ['Dan', 0]]);
  assert.deepEqual(v.prizes, [12, 6, 3]);

  // un like de décembre ne compte pas pour novembre
  t = Date.UTC(2026, 11, 2, 12);
  await like('Dan', 'Cid');
  await like('Bob', 'Cid');
  v = await contest.view(lives.toPublic);
  assert.equal(v.month, '2026-12');
  assert.equal(v.previous[0].month, '2026-11');
  assert.deepEqual(v.previous[0].winners.map((w) => [w.rank, w.author, w.likes, w.prizeMonths]), [[1, 'Ana', 3, 12], [2, 'Bob', 2, 6], [3, 'Cid', 1, 3]]);
  assert.ok(!('accountId' in v.previous[0].winners[0]), 'identifiant de compte jamais exposé');

  const until = await contest.premiumUntil(acc.Ana.id);
  assert.ok(until > t + 360 * DAY && until < t + 370 * DAY);
  assert.ok((await contest.premiumUntil(acc.Cid.id)) > t + 85 * DAY);
  assert.equal(await contest.premiumUntil(acc.Dan.id), 0);
  assert.equal(await contest.closePrevious(true), null); // pas de seconde clôture
  assert.equal(await contest.premiumUntil(acc.Ana.id), until);
  assert.deepEqual((await db.get('lives', id.Ana)).award, { month: '2026-11', rank: 1 });
});
