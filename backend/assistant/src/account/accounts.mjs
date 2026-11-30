import { createHash, randomBytes, randomInt, randomUUID, scrypt, timingSafeEqual } from 'node:crypto';
import { promisify } from 'node:util';
import { checkAuthor, normalize } from '../forum/moderation.mjs';

const scryptAsync = promisify(scrypt);

export const ACCOUNT_LIMITS = {
  passwordMin: 8,
  passwordMax: 128,
  emailMax: 254,
  sessionDays: 180,
  resetMinutes: 15,
  resetAttempts: 5,
  loginFailures: 8, // par e-mail et par quart d'heure
  progressMaxBytes: 128 * 1024,
};

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const sha = (s) => createHash('sha256').update(s).digest('hex');
export const normalizeEmail = (e) => String(e ?? '').trim().toLowerCase();
export const pseudoKey = (p) => normalize(String(p ?? '')).replace(/[\s_.'-]+/g, '');

/** Hachage scrypt (sel aléatoire) ; format « scrypt$N$r$p$sel$hash ». Le mot de passe n'est jamais stocké. */
export async function hashPassword(password) {
  const salt = randomBytes(16);
  const key = await scryptAsync(password, salt, 64, { N: 16384, r: 8, p: 1 });
  return `scrypt$16384$8$1$${salt.toString('base64')}$${key.toString('base64')}`;
}

export async function verifyPassword(password, stored) {
  const [kind, N, r, p, salt, hash] = String(stored ?? '').split('$');
  if (kind !== 'scrypt') return false;
  const expected = Buffer.from(hash, 'base64');
  const key = await scryptAsync(password, Buffer.from(salt, 'base64'), expected.length, { N: Number(N), r: Number(r), p: Number(p) });
  return timingSafeEqual(key, expected);
}

export function passwordError(password) {
  if (typeof password !== 'string' || password.length < ACCOUNT_LIMITS.passwordMin || password.length > ACCOUNT_LIMITS.passwordMax) {
    return `Mot de passe de ${ACCOUNT_LIMITS.passwordMin} à ${ACCOUNT_LIMITS.passwordMax} caractères.`;
  }
  if (!/\p{L}/u.test(password) || !/\p{N}/u.test(password)) return 'Le mot de passe doit contenir au moins une lettre et un chiffre.';
  return null;
}

export function emailError(email) {
  const e = normalizeEmail(email);
  return e.length > ACCOUNT_LIMITS.emailMax || !EMAIL.test(e) ? 'Adresse e-mail invalide.' : null;
}

/**
 * Comptes : e-mail + mot de passe, pseudo unique (sans tenir compte des accents, majuscules, espaces et ponctuation),
 * sessions par jeton aléatoire (seule son empreinte est stockée), code de réinitialisation par e-mail,
 * suppression complète (compte, sessions, progression ; messages du forum anonymisés), copie de la progression.
 *
 * Collections : accounts, account_emails, account_pseudos, account_sessions, account_resets, account_progress.
 */
export function createAccounts({
  db, mailer = null, forumStore = null, now = () => Date.now(), limits = ACCOUNT_LIMITS, adminEmails = [],
}) {
  const admins = new Set(adminEmails.map(normalizeEmail).filter(Boolean));
  const isAdmin = (a) => admins.has(a.email);
  const failures = new Map();
  const fail = (status, code, message) => ({ ok: false, status, code, message });
  const publicAccount = (a) => ({ id: a.id, email: a.email, pseudo: a.pseudo, createdAt: a.createdAt, admin: isAdmin(a), banned: !!a.banned });

  async function newSession(accountId) {
    const token = randomBytes(32).toString('base64url');
    const id = sha(token);
    await db.put('account_sessions', id, { id, accountId, createdAt: now(), expiresAt: now() + limits.sessionDays * 86_400_000 });
    return token;
  }

  async function dropSessions(accountId) {
    for (const s of await db.where('account_sessions', 'accountId', accountId)) {
      await db.del('account_sessions', s.id);
    }
  }

  const failKey = (email) => `${sha(email)}:${Math.floor(now() / 900_000)}`;

  return {
    /** Compte de la session, ou null (jeton absent, inconnu ou expiré). */
    async authenticate(token) {
      if (typeof token !== 'string' || token.length < 20 || token.length > 100) return null;
      const s = await db.get('account_sessions', sha(token));
      if (!s || s.expiresAt < now()) return null;
      const a = await db.get('accounts', s.accountId);
      return a ? { id: a.id, email: a.email, pseudo: a.pseudo, admin: isAdmin(a), banned: !!a.banned } : null;
    },

    async register(input) {
      const email = normalizeEmail(input?.email);
      const e = emailError(email) ?? passwordError(input?.password);
      if (e) return fail(422, 'invalid', e);
      const pseudo = checkAuthor(input?.pseudo);
      if (!pseudo.ok) return fail(422, 'invalid', pseudo.message);
      const id = randomUUID();
      if (!(await db.create('account_emails', sha(email), { accountId: id }))) {
        return fail(409, 'email_taken', 'Un compte existe déjà avec cet e-mail. Connecte-toi ou utilise « Mot de passe oublié ».');
      }
      if (!(await db.create('account_pseudos', pseudoKey(pseudo.value), { accountId: id, pseudo: pseudo.value }))) {
        await db.del('account_emails', sha(email));
        return fail(409, 'pseudo_taken', 'Ce pseudo est déjà pris, choisis-en un autre.');
      }
      const account = { id, email, pseudo: pseudo.value, passwordHash: await hashPassword(input.password), createdAt: now() };
      await db.put('accounts', id, account);
      const token = await newSession(id);
      return { ok: true, value: { token, account: publicAccount(account) } };
    },

    async login(input) {
      const email = normalizeEmail(input?.email);
      const key = failKey(email);
      if ((failures.get(key) ?? 0) >= limits.loginFailures) return fail(429, 'too_many_attempts', 'Trop d\'essais : réessaie dans 15 minutes.');
      const wrong = () => {
        failures.set(key, (failures.get(key) ?? 0) + 1);
        if (failures.size > 50_000) failures.clear();
        return fail(401, 'bad_credentials', 'E-mail ou mot de passe incorrect.');
      };
      const link = await db.get('account_emails', sha(email));
      const account = link && (await db.get('accounts', link.accountId));
      if (!account || typeof input?.password !== 'string' || !(await verifyPassword(input.password, account.passwordHash))) return wrong();
      return { ok: true, value: { token: await newSession(account.id), account: publicAccount(account) } };
    },

    async logout(token) {
      if (typeof token === 'string') await db.del('account_sessions', sha(token));
      return { ok: true, value: { ok: true } };
    },

    /** Envoie un code à 6 chiffres. Réponse identique que le compte existe ou non (pas de divulgation). */
    async forgot(input) {
      if (!mailer) return fail(503, 'mail_not_configured', 'Réinitialisation par e-mail pas encore disponible.');
      const email = normalizeEmail(input?.email);
      if (emailError(email)) return fail(422, 'invalid', 'Adresse e-mail invalide.');
      const link = await db.get('account_emails', sha(email));
      if (link) {
        const code = String(randomInt(0, 1_000_000)).padStart(6, '0');
        await db.put('account_resets', link.accountId, { codeHash: sha(`${link.accountId}:${code}`), expiresAt: now() + limits.resetMinutes * 60_000, attempts: 0 });
        await mailer.send({
          to: email,
          subject: 'Live Machine Academy : ton code de réinitialisation',
          text: `Ton code pour choisir un nouveau mot de passe : ${code}\n\nIl est valable ${limits.resetMinutes} minutes. Si tu n'as rien demandé, ignore ce message : ton mot de passe ne change pas.`,
        });
      }
      return { ok: true, value: { sent: true } };
    },

    async reset(input) {
      const email = normalizeEmail(input?.email);
      const pe = passwordError(input?.password);
      if (pe) return fail(422, 'invalid', pe);
      const bad = fail(400, 'bad_code', 'Code incorrect ou expiré. Demande un nouveau code.');
      const link = await db.get('account_emails', sha(email));
      if (!link) return bad;
      const r = await db.get('account_resets', link.accountId);
      if (!r || r.expiresAt < now() || r.attempts >= limits.resetAttempts) return bad;
      if (r.codeHash !== sha(`${link.accountId}:${String(input?.code ?? '').trim()}`)) {
        await db.put('account_resets', link.accountId, { ...r, attempts: r.attempts + 1 });
        return bad;
      }
      const account = await db.get('accounts', link.accountId);
      if (!account) return bad;
      await db.del('account_resets', link.accountId);
      await db.put('accounts', account.id, { ...account, passwordHash: await hashPassword(input.password) });
      await dropSessions(account.id);
      return { ok: true, value: { token: await newSession(account.id), account: publicAccount(account) } };
    },

    async changePassword(user, input) {
      const account = await db.get('accounts', user.id);
      if (!account || !(await verifyPassword(String(input?.oldPassword ?? ''), account.passwordHash))) return fail(401, 'bad_credentials', 'Mot de passe actuel incorrect.');
      const pe = passwordError(input?.newPassword);
      if (pe) return fail(422, 'invalid', pe);
      await db.put('accounts', account.id, { ...account, passwordHash: await hashPassword(input.newPassword) });
      await dropSessions(account.id);
      return { ok: true, value: { token: await newSession(account.id), account: publicAccount(account) } };
    },

    /** Suppression définitive (RGPD) : mot de passe exigé. */
    /** Vérifie le mot de passe du compte connecté (avant une action irréversible). */
    async checkPassword(user, password) {
      const account = await db.get('accounts', user.id);
      return Boolean(account && typeof password === 'string' && (await verifyPassword(password, account.passwordHash)));
    },

    async remove(user, input, forumHash) {
      const account = await db.get('accounts', user.id);
      if (!account || !(await verifyPassword(String(input?.password ?? ''), account.passwordHash))) return fail(401, 'bad_credentials', 'Mot de passe incorrect.');
      await dropSessions(account.id);
      for (const p of await db.where('account_progress', 'accountId', account.id)) await db.del('account_progress', p.id);
      await db.del('account_resets', account.id);
      await db.del('account_pseudos', pseudoKey(account.pseudo));
      await db.del('account_emails', sha(account.email));
      await db.del('accounts', account.id);
      if (forumStore?.anonymize && forumHash) await forumStore.anonymize(forumHash);
      return { ok: true, value: { deleted: true } };
    },

    // ---- Administration ----
    /** Recherche exacte par e-mail ou par pseudo (mêmes règles d'équivalence que l'unicité). */
    async findUsers(q) {
      const query = String(q ?? '').trim();
      if (query.length < 2) return fail(422, 'invalid', 'Tape au moins 2 caractères.');
      const ids = new Set();
      const byEmail = await db.get('account_emails', sha(normalizeEmail(query)));
      if (byEmail) ids.add(byEmail.accountId);
      const byPseudo = await db.get('account_pseudos', pseudoKey(query));
      if (byPseudo) ids.add(byPseudo.accountId);
      const users = [];
      for (const id of ids) {
        const a = await db.get('accounts', id);
        if (a) users.push(publicAccount(a));
      }
      return { ok: true, value: { users } };
    },

    /** Suspension : le compte reste mais ne peut plus écrire sur le forum. Un admin ne peut pas être suspendu. */
    async setBanned(accountId, banned) {
      const a = await db.get('accounts', String(accountId ?? ''));
      if (!a) return fail(404, 'not_found', 'Compte introuvable.');
      if (isAdmin(a)) return fail(422, 'invalid', 'Un compte admin ne peut pas être suspendu.');
      await db.put('accounts', a.id, { ...a, banned: !!banned });
      return { ok: true, value: { account: publicAccount({ ...a, banned: !!banned }) } };
    },

    async countAccounts() {
      return db.count ? db.count('accounts') : null;
    },

    // ---- Copie de la progression (une entrée par machine) ----
    async getProgress(user, machineId) {
      if (!/^[a-z0-9][a-z0-9-]{1,59}$/.test(machineId ?? '')) return fail(400, 'invalid', 'Machine inconnue.');
      const p = await db.get('account_progress', `${user.id}__${machineId}`);
      return { ok: true, value: { machineId, data: p?.data ? JSON.parse(p.data) : null, updatedAt: p?.updatedAt ?? null } };
    },

    async putProgress(user, input) {
      const machineId = input?.machineId;
      if (!/^[a-z0-9][a-z0-9-]{1,59}$/.test(machineId ?? '')) return fail(400, 'invalid', 'Machine inconnue.');
      if (!input?.data || typeof input.data !== 'object') return fail(400, 'invalid', 'Progression manquante.');
      const data = JSON.stringify(input.data);
      if (data.length > limits.progressMaxBytes) return fail(413, 'too_large', 'Progression trop volumineuse.');
      const id = `${user.id}__${machineId}`;
      await db.put('account_progress', id, { id, accountId: user.id, machineId, data, updatedAt: now() });
      return { ok: true, value: { machineId, updatedAt: now() } };
    },
  };
}
