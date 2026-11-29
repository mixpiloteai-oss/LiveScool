/**
 * Stockage du forum. Deux implémentations, même interface asynchrone :
 * - mémoire (tests, développement : tout est perdu au redémarrage) ;
 * - Firestore via son API REST (production Cloud Run) : jeton du compte de service lu sur le serveur
 *   de métadonnées, aucune clé dans le code ni dans l'app. Aucune dépendance npm.
 * Requêtes limitées à une égalité sur un champ (index automatiques, aucun index composite à créer).
 *
 * Collections : forum_topics (sujets), forum_replies (réponses).
 */

export function createMemoryForumStore() {
  const topics = new Map();
  const replies = new Map();
  const copy = (x) => (x ? structuredClone(x) : null);
  return {
    name: 'memory',
    listTopics: async (machineId) => [...topics.values()].filter((t) => t.machineId === machineId).map(copy),
    getTopic: async (id) => copy(topics.get(id)),
    putTopic: async (t) => { topics.set(t.id, copy(t)); },
    listReplies: async (topicId) => [...replies.values()].filter((r) => r.topicId === topicId).map(copy),
    getReply: async (id) => copy(replies.get(id)),
    putReply: async (r) => { replies.set(r.id, copy(r)); },
    listHidden: async () => [...topics.values(), ...replies.values()].filter((x) => x.hidden && !x.deleted).map(copy),
    listFlagged: async () => [...topics.values(), ...replies.values()].filter((x) => (x.hidden || x.flagged) && !x.deleted).map(copy),
  };
}

// ---- Firestore (REST) ----

function encode(value) {
  if (value === null || value === undefined) return { nullValue: null };
  if (typeof value === 'boolean') return { booleanValue: value };
  if (typeof value === 'number') return Number.isInteger(value) ? { integerValue: String(value) } : { doubleValue: value };
  if (typeof value === 'string') return { stringValue: value };
  if (Array.isArray(value)) return { arrayValue: { values: value.map(encode) } };
  return { mapValue: { fields: Object.fromEntries(Object.entries(value).map(([k, v]) => [k, encode(v)])) } };
}

function decode(v) {
  if (!v || 'nullValue' in v) return null;
  if ('booleanValue' in v) return v.booleanValue;
  if ('integerValue' in v) return Number(v.integerValue);
  if ('doubleValue' in v) return v.doubleValue;
  if ('stringValue' in v) return v.stringValue;
  if ('timestampValue' in v) return Date.parse(v.timestampValue);
  if ('arrayValue' in v) return (v.arrayValue.values ?? []).map(decode);
  if ('mapValue' in v) return Object.fromEntries(Object.entries(v.mapValue.fields ?? {}).map(([k, x]) => [k, decode(x)]));
  return null;
}

export const firestoreCodec = {
  toFields: (obj) => Object.fromEntries(Object.entries(obj).map(([k, v]) => [k, encode(v)])),
  fromFields: (fields) => Object.fromEntries(Object.entries(fields ?? {}).map(([k, v]) => [k, decode(v)])),
};

const METADATA = 'http://metadata.google.internal/computeMetadata/v1';

/** Jeton d'accès du compte de service Cloud Run (serveur de métadonnées), mis en cache jusqu'à son expiration. */
export function metadataTokenSource(fetchImpl = fetch, now = () => Date.now()) {
  let cached = null;
  return async () => {
    if (cached && cached.expires - 60_000 > now()) return cached.token;
    const r = await fetchImpl(`${METADATA}/instance/service-accounts/default/token`, { headers: { 'Metadata-Flavor': 'Google' } });
    if (!r.ok) throw new Error(`metadata token ${r.status}`);
    const j = await r.json();
    cached = { token: j.access_token, expires: now() + (j.expires_in ?? 300) * 1000 };
    return cached.token;
  };
}

export async function metadataProjectId(fetchImpl = fetch) {
  const r = await fetchImpl(`${METADATA}/project/project-id`, { headers: { 'Metadata-Flavor': 'Google' } });
  if (!r.ok) throw new Error(`metadata project ${r.status}`);
  return (await r.text()).trim();
}

export function createFirestoreForumStore({ projectId, database = '(default)', token, fetchImpl = fetch }) {
  const base = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/${database}/documents`;
  const call = async (method, url, body) => {
    const r = await fetchImpl(url, {
      method,
      headers: { authorization: `Bearer ${await token()}`, 'content-type': 'application/json' },
      body: body ? JSON.stringify(body) : undefined,
    });
    if (r.status === 404 && method === 'GET') return null;
    if (!r.ok) throw new Error(`firestore ${method} ${r.status}: ${(await r.text()).slice(0, 200)}`);
    return r.json();
  };
  const get = async (col, id) => {
    const doc = await call('GET', `${base}/${col}/${encodeURIComponent(id)}`);
    return doc ? firestoreCodec.fromFields(doc.fields) : null;
  };
  const put = (col, obj) => call('PATCH', `${base}/${col}/${encodeURIComponent(obj.id)}`, { fields: firestoreCodec.toFields(obj) });
  const where = async (col, field, op, value, limit = 500) => {
    const rows = await call('POST', `${base}:runQuery`, {
      structuredQuery: { from: [{ collectionId: col }], where: { fieldFilter: { field: { fieldPath: field }, op, value: encode(value) } }, limit },
    });
    return (rows ?? []).filter((x) => x.document).map((x) => firestoreCodec.fromFields(x.document.fields));
  };
  return {
    name: 'firestore',
    listTopics: (machineId) => where('forum_topics', 'machineId', 'EQUAL', machineId),
    getTopic: (id) => get('forum_topics', id),
    putTopic: (t) => put('forum_topics', t),
    listReplies: (topicId) => where('forum_replies', 'topicId', 'EQUAL', topicId),
    getReply: (id) => get('forum_replies', id),
    putReply: (r) => put('forum_replies', r),
    listHidden: async () => [
      ...(await where('forum_topics', 'hidden', 'EQUAL', true, 200)),
      ...(await where('forum_replies', 'hidden', 'EQUAL', true, 200)),
    ].filter((x) => !x.deleted),
    listFlagged: async () => [
      ...(await where('forum_topics', 'flagged', true, 200)),
      ...(await where('forum_replies', 'flagged', true, 200)),
    ].filter((x) => !x.deleted),
  };
}
