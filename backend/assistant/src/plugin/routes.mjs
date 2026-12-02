import { readJson } from '../forum/routes.mjs';
import { buildConversation, parseRequest } from '../prompt.mjs';
import { ProviderError } from '../providers/provider.mjs';

/** Questions à l'assistant par jour et par compte Premium depuis le plugin. */
export const PLUGIN_AI_PER_DAY = 60;

/**
 * Plugin VST3 « Live Machine Academy » (dans Ableton Live) :
 * - GET  /v1/account/premium   (Bearer) → { premium, until, sources } : Premium calculé par le serveur
 * - POST /v1/plugin/assistant  (Bearer, Premium obligatoire) : même contrat que /v1/assistant, quota par compte
 * Le plugin ne décide jamais lui-même qu'un compte est Premium.
 */
export function createPluginRoutes({ provider, premiumSources = [], dailyBudget, limiter, now = () => Date.now(), log = console }) {
  const counters = new Map();
  const dayKey = () => new Date(now()).toISOString().slice(0, 10);

  async function premiumOf(accountId) {
    let until = 0;
    const sources = [];
    for (const { name, source } of premiumSources) {
      if (!source) continue;
      try {
        const u = await source.premiumUntil(accountId);
        if (u > now()) { sources.push(name); until = Math.max(until, u); }
      } catch (e) { log.warn?.(`premium ${name}: ${e.message}`); }
    }
    return { premium: until > now(), until: until || null, sources };
  }

  return async function handle({ req, path, account, ip, send, error }) {
    if (path !== '/v1/account/premium' && path !== '/v1/plugin/assistant') return false;
    if (!account) { error(401, 'unauthorized', 'Connecte-toi à ton compte Live Machine Academy.'); return true; }
    if (!limiter(ip)) { error(429, 'rate_limited', 'Trop de demandes : réessaie dans quelques minutes.'); return true; }

    if (path === '/v1/account/premium') {
      if (req.method !== 'GET') { error(405, 'method_not_allowed', 'Utiliser GET.'); return true; }
      send(200, { ...(await premiumOf(account.id)), aiPerDay: PLUGIN_AI_PER_DAY });
      return true;
    }

    if (req.method !== 'POST') { error(405, 'method_not_allowed', 'Utiliser POST.'); return true; }
    const p = await premiumOf(account.id);
    if (!p.premium) { error(403, 'premium_required', 'L\'assistant IA du plugin est réservé aux membres Premium.'); return true; }
    const b = await readJson(req, 64 * 1024);
    if (!b.ok) { error(b.status === 413 ? 413 : 400, 'invalid_request', 'Requête invalide.'); return true; }
    const parsed = parseRequest(b.value);
    if (!parsed.ok) { error(400, parsed.code, parsed.message); return true; }

    if (counters.size > 50_000) counters.clear();
    const key = `${account.id}:${dayKey()}`;
    const used = counters.get(key) ?? 0;
    if (used >= PLUGIN_AI_PER_DAY) {
      send(429, { error: { code: 'quota_exceeded', message: `Limite atteinte : ${PLUGIN_AI_PER_DAY} questions par jour.` } });
      return true;
    }
    if (!dailyBudget.take('ai')) { error(503, 'capacity_reached', 'Service très demandé aujourd\'hui : réessaie demain.'); return true; }
    counters.set(key, used + 1);
    try {
      const result = await provider.complete(buildConversation(parsed.value));
      send(200, { reply: result.text, truncated: result.truncated, remaining: PLUGIN_AI_PER_DAY - used - 1 });
    } catch (e) {
      counters.set(key, used); // une erreur ne consomme pas de quota
      dailyBudget.give('ai');
      log.warn?.(`plugin assistant: ${e?.code ?? e?.name}`);
      const status = e instanceof ProviderError && e.code === 'provider_not_configured' ? 503 : 502;
      error(status, e?.code ?? 'provider_error', status === 503 ? 'L\'assistant n\'est pas encore activé sur le serveur.' : 'Assistant momentanément indisponible, réessaie.');
    }
    return true;
  };
}
