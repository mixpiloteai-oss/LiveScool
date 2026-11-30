// Concours mensuel des lives : les 3 lives publiés dans le mois qui ont reçu le plus de likes pendant ce mois
// gagnent des mois de Premium (accordés automatiquement au compte de l'auteur à la clôture).

export const CONTEST_PRIZES = Object.freeze([12, 6, 3]); // mois de Premium pour les places 1, 2, 3
const TZ = 'Europe/Paris';
const DAY = 86_400_000;
/** Un like ne compte que si le compte qui like existe depuis au moins 3 jours (anti faux comptes). */
export const MIN_ACCOUNT_AGE_MS = 3 * DAY;
const MONTHS = ['janvier', 'février', 'mars', 'avril', 'mai', 'juin', 'juillet', 'août', 'septembre', 'octobre', 'novembre', 'décembre'];

const parts = (t) => {
  const p = Object.fromEntries(new Intl.DateTimeFormat('en-GB', { timeZone: TZ, year: 'numeric', month: '2-digit' })
    .formatToParts(new Date(t)).map((x) => [x.type, x.value]));
  return { y: Number(p.year), m: Number(p.month) };
};
/** Mois au format AAAA-MM, heure de Paris. */
export const monthKey = (t) => { const { y, m } = parts(t); return `${y}-${String(m).padStart(2, '0')}`; };
export const monthLabel = (key) => { const [y, m] = key.split('-').map(Number); return `${MONTHS[m - 1]} ${y}`; };
export const previousMonth = (key) => { const [y, m] = key.split('-').map(Number); return m === 1 ? `${y - 1}-12` : `${y}-${String(m - 1).padStart(2, '0')}`; };

/** Décalage de Paris par rapport à UTC (ms) à l'instant t. */
function parisOffset(t) {
  const name = new Intl.DateTimeFormat('en-US', { timeZone: TZ, timeZoneName: 'shortOffset' }).formatToParts(new Date(t)).find((x) => x.type === 'timeZoneName')?.value ?? 'GMT+1';
  const m = /GMT([+-]\d+)(?::(\d+))?/.exec(name);
  return m ? (Number(m[1]) * 60 + Math.sign(Number(m[1])) * Number(m[2] ?? 0)) * 60_000 : 3_600_000;
}
/** Fin du mois (1er du mois suivant à 0 h, heure de Paris), en ms. */
export function monthEnd(key) {
  const [y, m] = key.split('-').map(Number);
  const utc = Date.UTC(m === 12 ? y + 1 : y, m === 12 ? 0 : m, 1);
  return utc - parisOffset(utc - 3_600_000 * 3);
}

function addMonths(from, months) {
  const d = new Date(from);
  d.setUTCMonth(d.getUTCMonth() + months);
  return d.getTime();
}

/**
 * Collections : contest_results (id AAAA-MM, création atomique = une seule clôture),
 * premium_grants (id = compte : { until, history }).
 */
export function createContest({ db, now = () => Date.now(), log = console }) {
  let cache = null; // { key, at, standings }
  let lastCloseCheck = 0;

  async function standings(key) {
    if (cache && cache.key === key && now() - cache.at < 60_000) return cache.standings;
    const ages = new Map();
    const accountCreated = async (id) => {
      if (!ages.has(id)) ages.set(id, (await db.get('accounts', id))?.createdAt ?? null);
      return ages.get(id);
    };
    const rows = [];
    for (const l of await db.where('lives', 'deleted', false)) {
      if (l.hidden || monthKey(l.createdAt) !== key) continue;
      const author = await db.get('accounts', l.accountId);
      if (!author || author.banned) continue;
      let likes = 0;
      for (const lk of await db.where('live_likes', 'liveId', l.id)) {
        if (lk.accountId === l.accountId || monthKey(lk.createdAt) !== key) continue;
        const created = await accountCreated(lk.accountId);
        if (created != null && lk.createdAt - created >= MIN_ACCOUNT_AGE_MS) likes++;
      }
      rows.push({ live: l, likes });
    }
    rows.sort((a, b) => b.likes - a.likes || a.live.createdAt - b.live.createdAt);
    const out = rows.map((r, i) => ({ rank: i + 1, likes: r.likes, live: r.live }));
    if (key === monthKey(now())) cache = { key, at: now(), standings: out };
    return out;
  }

  async function grant(accountId, months, reason) {
    const g = (await db.get('premium_grants', accountId)) ?? { until: 0, history: [] };
    const until = addMonths(Math.max(g.until ?? 0, now()), months);
    await db.put('premium_grants', accountId, { until, history: [...(g.history ?? []), { at: now(), months, reason }].slice(-24) });
    return until;
  }

  /** Clôture le mois précédent s'il ne l'est pas encore (appelé au plus toutes les 10 min). */
  async function closePrevious(force = false) {
    if (!force && now() - lastCloseCheck < 600_000) return null;
    lastCloseCheck = now();
    const key = previousMonth(monthKey(now()));
    if (await db.get('contest_results', key)) return null;
    const top = (await standings(key)).filter((s) => s.likes > 0).slice(0, CONTEST_PRIZES.length);
    const winners = top.map((s, i) => ({
      rank: i + 1, liveId: s.live.id, title: s.live.title, author: s.live.author, accountId: s.live.accountId,
      machineId: s.live.machineId, likes: s.likes, prizeMonths: CONTEST_PRIZES[i],
    }));
    if (!(await db.create('contest_results', key, { month: key, closedAt: now(), winners }))) return null; // déjà clôturé ailleurs
    for (const w of winners) {
      try {
        await grant(w.accountId, w.prizeMonths, `Concours des lives ${monthLabel(key)} : ${w.rank}e place`);
        const l = await db.get('lives', w.liveId);
        if (l) await db.put('lives', l.id, { ...l, award: { month: key, rank: w.rank } });
      } catch (e) { log.warn?.(`concours: lot non accordé (${e.message})`); }
    }
    return winners;
  }

  const publicWinner = ({ accountId, ...w }) => w;

  return {
    closePrevious,
    standings,

    /** Suppression du compte : les mois offerts sont effacés. */
    removeAccount: (accountId) => db.del('premium_grants', accountId),

    /** Fin de la période Premium offerte (ms), 0 si aucune. */
    async premiumUntil(accountId) {
      if (!accountId) return 0;
      const g = await db.get('premium_grants', accountId);
      return g?.until > now() ? g.until : 0;
    },

    /** Vue publique : classement provisoire du mois, lots, règles, derniers gagnants. */
    async view(publicLive) {
      await closePrevious();
      const key = monthKey(now());
      const top = (await standings(key)).slice(0, 10).map((s) => ({ rank: s.rank, likes: s.likes, live: publicLive(s.live) }));
      const previous = [];
      for (let k = previousMonth(key), i = 0; i < 3; i++, k = previousMonth(k)) {
        const r = await db.get('contest_results', k);
        if (r) previous.push({ month: k, label: monthLabel(k), winners: r.winners.map(publicWinner) });
      }
      return {
        month: key, label: monthLabel(key), endsAt: monthEnd(key), prizes: CONTEST_PRIZES, standings: top, previous,
        rules: [
          'Participent les lives publiés pendant le mois (heure de Paris).',
          'Seuls comptent les likes reçus pendant le mois, un par compte, hors like de l\'auteur.',
          'Les likes de comptes créés depuis moins de 3 jours ne comptent pas.',
          'Lives supprimés ou masqués et comptes suspendus exclus. À égalité, le live publié en premier l\'emporte.',
          `Lots : ${CONTEST_PRIZES[0]} mois de Premium (1er), ${CONTEST_PRIZES[1]} mois (2e), ${CONTEST_PRIZES[2]} mois (3e), activés automatiquement sur le compte à la clôture.`,
        ],
      };
    },
  };
}
