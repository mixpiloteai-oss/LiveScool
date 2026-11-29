/**
 * Réglages modifiables par l'admin depuis l'app (document Firestore config/app), avec cache court.
 * - announcement : bandeau affiché sur l'accueil de l'app (vide = aucun)
 * - forumMode : open (normal) | readonly (lecture seule) | closed (forum fermé)
 * - topicsPerDay, repliesPerDay, hideAfterReports : limites du forum ; livesMode, livesPerDay : partage de lives
 * - bannedWords : mots interdits ajoutés au filtre intégré
 */
export const DEFAULT_SETTINGS = Object.freeze({
  announcement: '',
  forumMode: 'open',
  topicsPerDay: 5,
  repliesPerDay: 40,
  hideAfterReports: 3,
  bannedWords: [],
  livesMode: 'open',
  livesPerDay: 3,
});

const MODES = ['open', 'readonly', 'closed'];
const int = (v, min, max) => (Number.isInteger(v) && v >= min && v <= max ? v : null);

/** Valide une modification partielle ; renvoie { ok, value } (réglages complets) ou { ok: false, message }. */
export function mergeSettings(current, patch) {
  if (!patch || typeof patch !== 'object') return { ok: false, message: 'Réglages illisibles.' };
  const next = { ...current };
  if ('announcement' in patch) {
    if (typeof patch.announcement !== 'string' || patch.announcement.length > 280) return { ok: false, message: 'Annonce : 280 caractères maximum.' };
    next.announcement = patch.announcement.trim();
  }
  if ('livesMode' in patch) {
    if (!MODES.includes(patch.livesMode)) return { ok: false, message: 'Mode des lives : open, readonly ou closed.' };
    next.livesMode = patch.livesMode;
  }
  if ('forumMode' in patch) {
    if (!MODES.includes(patch.forumMode)) return { ok: false, message: 'Mode du forum : open, readonly ou closed.' };
    next.forumMode = patch.forumMode;
  }
  for (const [k, min, max] of [['topicsPerDay', 0, 100], ['repliesPerDay', 0, 500], ['hideAfterReports', 1, 50], ['livesPerDay', 0, 50]]) {
    if (k in patch) {
      const v = int(patch[k], min, max);
      if (v === null) return { ok: false, message: `${k} : nombre entier de ${min} à ${max}.` };
      next[k] = v;
    }
  }
  if ('bannedWords' in patch) {
    if (!Array.isArray(patch.bannedWords) || patch.bannedWords.length > 200) return { ok: false, message: 'Mots interdits : 200 maximum.' };
    next.bannedWords = [...new Set(patch.bannedWords.filter((w) => typeof w === 'string').map((w) => w.trim().toLowerCase()).filter((w) => w.length >= 2 && w.length <= 40))];
  }
  return { ok: true, value: next };
}

export function createSettings({ db, ttlMs = 30_000, now = () => Date.now() }) {
  let cache = null;
  let at = 0;
  return {
    async get() {
      if (cache && now() - at < ttlMs) return cache;
      const stored = db ? await db.get('config', 'app') : null;
      cache = { ...DEFAULT_SETTINGS, ...(stored ?? {}) };
      delete cache.id;
      at = now();
      return cache;
    },
    async update(patch) {
      const merged = mergeSettings(await this.get(), patch);
      if (!merged.ok) return { ok: false, status: 422, code: 'invalid', message: merged.message };
      if (db) await db.put('config', 'app', { id: 'app', ...merged.value });
      cache = merged.value;
      at = now();
      return { ok: true, value: { settings: merged.value } };
    },
    /** Ce que l'app peut lire sans être admin. */
    async publicView() {
      const s = await this.get();
      return { announcement: s.announcement, forumMode: s.forumMode, livesMode: s.livesMode };
    },
  };
}
