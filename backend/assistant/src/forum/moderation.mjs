/**
 * Modération automatique du forum : validation des champs, filtre de mots interdits, liens refusés.
 * Le reste de la modération : signalements (message masqué au 3e signalement) et suppression par l'admin.
 */

export const FORUM_LIMITS = {
  titleMin: 4,
  titleMax: 100,
  bodyMin: 2,
  bodyMax: 2000,
  authorMin: 2,
  authorMax: 24,
  hideAfterReports: 3,
  topicsPerDay: 5,
  repliesPerDay: 40,
  reportsPerDay: 30,
  pageSize: 50,
};

export const MACHINE_ID = /^[a-z0-9][a-z0-9-]{1,59}$/;
const AUTHOR = /^[\p{L}\p{N}][\p{L}\p{N} _.'-]*$/u;

// Insultes et termes haineux courants (fr/en), comparés sans accents ni majuscules, mot entier.
// « retard », « crève » exclus : sens musicaux ou courants (retard = délai).
const BANNED = [
  'connard', 'connasse', 'salope', 'salaud', 'encule', 'enculé', 'pute', 'putain de ta', 'fdp', 'ntm', 'nique ta',
  'batard', 'bâtard', 'pd', 'tapette', 'negre', 'nègre', 'bougnoule', 'youpin', 'bicot', 'sale arabe', 'sale noir',
  'sale juif', 'trisomique', 'suicide toi', 'va te pendre',
  'fuck you', 'motherfucker', 'nigger', 'nigga', 'faggot', 'kill yourself', 'kys',
];

export const normalize = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
const bannedPatterns = [...new Set(BANNED.map(normalize))].map(
  (w) => new RegExp(`(^|[^\\p{L}\\p{N}])${w.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}($|[^\\p{L}\\p{N}])`, 'u'),
);
const LINK = /(https?:\/\/|www\.|\b[a-z0-9-]+\.(com|fr|net|org|io|be|ch|ly|gg|me|xyz|ru)\b)/i;
const CONTACT = /(\b[\w.+-]+@[\w-]+\.[\w.]+\b|(\+33|\b0)[1-9]([ .-]?\d{2}){4}\b)/;

/** Raison du refus d'un texte, ou null s'il est acceptable. */
const wordPattern = (w) => new RegExp(`(^|[^\\p{L}\\p{N}])${normalize(w).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}($|[^\\p{L}\\p{N}])`, 'u');

/** [extra] : mots interdits ajoutés par l'admin (réglages du serveur). */
export function rejectReason(text, extra = []) {
  const n = normalize(text);
  const extraPatterns = extra.filter((w) => typeof w === 'string' && w.trim().length >= 2).map((w) => wordPattern(w.trim()));
  if ([...bannedPatterns, ...extraPatterns].some((p) => p.test(n))) return 'Message refusé : propos insultants ou haineux.';
  if (CONTACT.test(text)) return 'Pas d\'adresse e-mail ni de numéro de téléphone sur le forum.';
  if (LINK.test(text)) return 'Les liens ne sont pas autorisés sur le forum.';
  return null;
}

const clean = (v) => (typeof v === 'string' ? v.replace(/[\u0000-\u0008\u000b-\u001f\u007f]/g, '').replace(/\n{3,}/g, '\n\n').trim() : '');

export function checkAuthor(raw, extra = []) {
  const author = clean(raw).replace(/\s+/g, ' ');
  if (author.length < FORUM_LIMITS.authorMin || author.length > FORUM_LIMITS.authorMax || !AUTHOR.test(author)) {
    return { ok: false, message: `Pseudo de ${FORUM_LIMITS.authorMin} à ${FORUM_LIMITS.authorMax} caractères (lettres, chiffres, espace, _ . ' -).` };
  }
  const reason = rejectReason(author, extra);
  return reason ? { ok: false, message: 'Pseudo refusé.' } : { ok: true, value: author };
}

function checkBody(raw, extra = []) {
  const body = clean(raw);
  if (body.length < FORUM_LIMITS.bodyMin || body.length > FORUM_LIMITS.bodyMax) {
    return { ok: false, message: `Message de ${FORUM_LIMITS.bodyMin} à ${FORUM_LIMITS.bodyMax} caractères.` };
  }
  const reason = rejectReason(body, extra);
  return reason ? { ok: false, message: reason } : { ok: true, value: body };
}

/** Valide un nouveau sujet : { machineId, style?, title, body, author }. */
export function parseTopic(input, extra = []) {
  if (!input || typeof input !== 'object') return { ok: false, message: 'Requête illisible.' };
  if (typeof input.machineId !== 'string' || !MACHINE_ID.test(input.machineId)) return { ok: false, message: 'Machine inconnue.' };
  const title = clean(input.title).replace(/\s+/g, ' ');
  if (title.length < FORUM_LIMITS.titleMin || title.length > FORUM_LIMITS.titleMax) {
    return { ok: false, message: `Titre de ${FORUM_LIMITS.titleMin} à ${FORUM_LIMITS.titleMax} caractères.` };
  }
  const titleReason = rejectReason(title, extra);
  if (titleReason) return { ok: false, message: titleReason };
  const body = checkBody(input.body, extra);
  if (!body.ok) return body;
  const author = checkAuthor(input.author, extra);
  if (!author.ok) return author;
  const style = clean(input.style).slice(0, 40);
  return { ok: true, value: { machineId: input.machineId, style: style || null, title, body: body.value, author: author.value } };
}

/** Valide une réponse : { body, author }. */
export function parseReply(input, extra = []) {
  if (!input || typeof input !== 'object') return { ok: false, message: 'Requête illisible.' };
  const body = checkBody(input.body, extra);
  if (!body.ok) return body;
  const author = checkAuthor(input.author, extra);
  if (!author.ok) return author;
  return { ok: true, value: { body: body.value, author: author.value } };
}
