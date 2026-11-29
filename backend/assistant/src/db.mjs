import { firestoreCodec } from './forum/store.mjs';

/**
 * Petite base de documents (collections → id → objet), même interface en mémoire et sur Firestore (REST).
 * - get(col, id) → objet | null
 * - create(col, id, obj) → true, ou false si l'id existe déjà (création atomique : garantit l'unicité)
 * - put(col, id, obj) : crée ou remplace
 * - del(col, id)
 * - where(col, field, value) → objets dont le champ vaut exactement value (index automatique Firestore)
 */
export function createMemoryDb() {
  const cols = new Map();
  const col = (name) => { if (!cols.has(name)) cols.set(name, new Map()); return cols.get(name); };
  const copy = (x) => (x ? structuredClone(x) : null);
  return {
    name: 'memory',
    get: async (c, id) => copy(col(c).get(id)),
    create: async (c, id, obj) => { if (col(c).has(id)) return false; col(c).set(id, copy(obj)); return true; },
    put: async (c, id, obj) => { col(c).set(id, copy(obj)); },
    del: async (c, id) => { col(c).delete(id); },
    where: async (c, field, value) => [...col(c).values()].filter((x) => x[field] === value).map(copy),
    count: async (c) => col(c).size,
  };
}

export function createFirestoreDb({ projectId, database = '(default)', token, fetchImpl = fetch }) {
  const base = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/${database}/documents`;
  const request = async (method, url, body) => fetchImpl(url, {
    method,
    headers: { authorization: `Bearer ${await token()}`, 'content-type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
  });
  const fail = async (r, what) => { throw new Error(`firestore ${what} ${r.status}: ${(await r.text()).slice(0, 200)}`); };
  const docUrl = (c, id) => `${base}/${c}/${encodeURIComponent(id)}`;
  return {
    name: 'firestore',
    async get(c, id) {
      const r = await request('GET', docUrl(c, id));
      if (r.status === 404) return null;
      if (!r.ok) await fail(r, 'get');
      return firestoreCodec.fromFields((await r.json()).fields);
    },
    async create(c, id, obj) {
      const r = await request('POST', `${base}/${c}?documentId=${encodeURIComponent(id)}`, { fields: firestoreCodec.toFields(obj) });
      if (r.status === 409) return false;
      if (!r.ok) await fail(r, 'create');
      return true;
    },
    async put(c, id, obj) {
      const r = await request('PATCH', docUrl(c, id), { fields: firestoreCodec.toFields(obj) });
      if (!r.ok) await fail(r, 'put');
    },
    async del(c, id) {
      const r = await request('DELETE', docUrl(c, id));
      if (!r.ok && r.status !== 404) await fail(r, 'delete');
    },
    async where(c, field, value) {
      const enc = firestoreCodec.toFields({ v: value }).v;
      const r = await request('POST', `${base}:runQuery`, {
        structuredQuery: { from: [{ collectionId: c }], where: { fieldFilter: { field: { fieldPath: field }, op: 'EQUAL', value: enc } }, limit: 500 },
      });
      if (!r.ok) await fail(r, 'query');
      return ((await r.json()) ?? []).filter((x) => x.document).map((x) => firestoreCodec.fromFields(x.document.fields));
    },
    /** Nombre de documents d'une collection (agrégation côté Firestore, sans lire les documents). */
    async count(c) {
      const r = await request('POST', `${base}:runAggregationQuery`, {
        structuredAggregationQuery: { structuredQuery: { from: [{ collectionId: c }] }, aggregations: [{ alias: 'n', count: {} }] },
      });
      if (!r.ok) await fail(r, 'count');
      const rows = (await r.json()) ?? [];
      return Number(rows[0]?.result?.aggregateFields?.n?.integerValue ?? 0);
    },
  };
}

/** Stockage du forum construit sur la base de documents (remplace les deux implémentations dédiées). */
export function forumStoreOn(db) {
  return {
    name: db.name,
    listTopics: (machineId) => db.where('forum_topics', 'machineId', machineId),
    getTopic: (id) => db.get('forum_topics', id),
    putTopic: (t) => db.put('forum_topics', t.id, t),
    listReplies: (topicId) => db.where('forum_replies', 'topicId', topicId),
    getReply: (id) => db.get('forum_replies', id),
    putReply: (r) => db.put('forum_replies', r.id, r),
    listHidden: async () => [...(await db.where('forum_topics', 'hidden', true)), ...(await db.where('forum_replies', 'hidden', true))].filter((x) => !x.deleted),
    /** Signalés non traités + masqués (messages antérieurs au champ « flagged » compris). */
    async listFlagged() {
      const all = [
        ...(await db.where('forum_topics', 'flagged', true)), ...(await db.where('forum_replies', 'flagged', true)),
        ...(await this.listHidden()),
      ].filter((x) => !x.deleted);
      return [...new Map(all.map((x) => [x.id, x])).values()];
    },
    /** Remplace le pseudo par « [compte supprimé] » sur tous les messages d'un auteur. */
    async anonymize(authorHash) {
      for (const [c, put] of [['forum_topics', 'putTopic'], ['forum_replies', 'putReply']]) {
        for (const x of await db.where(c, 'authorHash', authorHash)) await this[put]({ ...x, author: '[compte supprimé]', authorHash: 'deleted' });
      }
    },
  };
}
