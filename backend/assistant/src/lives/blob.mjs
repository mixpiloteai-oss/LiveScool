/**
 * Stockage des fichiers audio des lives.
 * - mémoire : tests et développement ;
 * - Google Cloud Storage (API JSON) : production, jeton du compte de service Cloud Run (aucune clé).
 * Interface : put(name, buffer, contentType), get(name, range?) → { status, body, headers } | null, del(name).
 */
export function createMemoryBlobStore() {
  const files = new Map();
  return {
    name: 'memory',
    async put(name, buffer, contentType) { files.set(name, { buffer: Buffer.from(buffer), contentType }); },
    async get(name, range) {
      const f = files.get(name);
      if (!f) return null;
      const size = f.buffer.length;
      const r = parseRange(range, size);
      if (r) {
        return {
          status: 206,
          body: f.buffer.subarray(r.start, r.end + 1),
          headers: { 'content-type': f.contentType, 'content-range': `bytes ${r.start}-${r.end}/${size}`, 'content-length': String(r.end - r.start + 1), 'accept-ranges': 'bytes' },
        };
      }
      return { status: 200, body: f.buffer, headers: { 'content-type': f.contentType, 'content-length': String(size), 'accept-ranges': 'bytes' } };
    },
    async del(name) { files.delete(name); },
    has: (name) => files.has(name),
  };
}

/** « bytes=début-fin » → { start, end } (fin incluse), ou null si absent/invalide. */
export function parseRange(header, size) {
  const m = /^bytes=(\d*)-(\d*)$/.exec(String(header ?? '').trim());
  if (!m || (m[1] === '' && m[2] === '')) return null;
  let start;
  let end;
  if (m[1] === '') { start = Math.max(0, size - Number(m[2])); end = size - 1; } else { start = Number(m[1]); end = m[2] === '' ? size - 1 : Math.min(Number(m[2]), size - 1); }
  if (start > end || start >= size) return null;
  return { start, end };
}

export function createGcsBlobStore({ bucket, token, fetchImpl = fetch }) {
  const enc = encodeURIComponent;
  const auth = async () => ({ authorization: `Bearer ${await token()}` });
  return {
    name: 'gcs',
    async put(name, buffer, contentType) {
      const r = await fetchImpl(`https://storage.googleapis.com/upload/storage/v1/b/${enc(bucket)}/o?uploadType=media&name=${enc(name)}`, {
        method: 'POST', headers: { ...(await auth()), 'content-type': contentType }, body: buffer,
      });
      if (!r.ok) throw new Error(`gcs put ${r.status}: ${(await r.text()).slice(0, 200)}`);
    },
    async get(name, range) {
      const headers = await auth();
      if (range) headers.range = range;
      const r = await fetchImpl(`https://storage.googleapis.com/storage/v1/b/${enc(bucket)}/o/${enc(name)}?alt=media`, { headers });
      if (r.status === 404) return null;
      if (!r.ok && r.status !== 206) throw new Error(`gcs get ${r.status}`);
      const out = { 'accept-ranges': 'bytes' };
      for (const h of ['content-type', 'content-length', 'content-range']) { const v = r.headers.get(h); if (v) out[h] = v; }
      return { status: r.status, body: Buffer.from(await r.arrayBuffer()), headers: out };
    },
    async del(name) {
      const r = await fetchImpl(`https://storage.googleapis.com/storage/v1/b/${enc(bucket)}/o/${enc(name)}`, { method: 'DELETE', headers: await auth() });
      if (!r.ok && r.status !== 404) throw new Error(`gcs delete ${r.status}`);
    },
  };
}

/** Type audio d'après les premiers octets (on ne fait pas confiance à l'extension ni au Content-Type envoyé). */
export function sniffAudio(buf) {
  if (buf.length < 12) return null;
  const s = (a, b) => buf.subarray(a, b).toString('latin1');
  if (s(0, 4) === 'RIFF' && s(8, 12) === 'WAVE') return { mime: 'audio/wav', ext: 'wav' };
  if (s(0, 3) === 'ID3' || (buf[0] === 0xff && (buf[1] & 0xe0) === 0xe0)) return { mime: 'audio/mpeg', ext: 'mp3' };
  if (s(4, 8) === 'ftyp') return { mime: 'audio/mp4', ext: 'm4a' };
  if (s(0, 4) === 'OggS') return { mime: 'audio/ogg', ext: 'ogg' };
  if (s(0, 4) === 'fLaC') return { mime: 'audio/flac', ext: 'flac' };
  if (s(0, 4) === 'FORM' && (s(8, 12) === 'AIFF' || s(8, 12) === 'AIFC')) return { mime: 'audio/aiff', ext: 'aiff' };
  return null;
}
