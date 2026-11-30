'use strict';
(() => {
  const KEY = 'lma_session';
  const $ = (id) => document.getElementById(id);
  const store = {
    get() { try { return sessionStorage.getItem(KEY); } catch { return null; } },
    set(v) { try { v ? sessionStorage.setItem(KEY, v) : sessionStorage.removeItem(KEY); } catch { /* navigation privée */ } },
  };
  let token = store.get();

  async function api(method, path, body) {
    const headers = { accept: 'application/json' };
    if (body) headers['content-type'] = 'application/json';
    if (token) headers.authorization = `Bearer ${token}`;
    let r;
    try { r = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : undefined }); } catch {
      throw new Error('Connexion impossible. Vérifie ta connexion Internet puis réessaie.');
    }
    const json = await r.json().catch(() => ({}));
    if (r.status === 401) { token = null; store.set(null); }
    if (!r.ok) throw new Error(json?.error?.message || 'Erreur, réessaie dans un instant.');
    return json;
  }

  function say(text, isError = false) {
    const m = $('msg');
    m.textContent = text;
    m.className = isError ? 'msg err' : 'msg';
    m.hidden = !text;
  }

  function show(view) {
    for (const v of ['login', 'register', 'account']) $(`view-${v}`).hidden = v !== view;
  }

  const fmtDate = (ms) => new Date(ms).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });

  async function refreshAccount() {
    if (!token) { show('login'); return; }
    try {
      const { account } = await api('GET', '/v1/account/me');
      $('acc-pseudo').textContent = account.pseudo;
      show('account');
    } catch (e) { show('login'); if (token) say(e.message, true); return; }
    try {
      const { subscription: s, configured } = await api('GET', '/v1/web/subscription');
      const active = s?.active;
      $('buy').hidden = Boolean(active) || !configured;
      $('portal').hidden = !s;
      if (!configured) $('acc-status').textContent = 'Le paiement en ligne ouvre bientôt. Ton compte est prêt.';
      else if (active) {
        const plan = s.plan === 'yearly' ? 'annuel' : 'mensuel';
        $('acc-status').textContent = s.cancelAtPeriodEnd
          ? `Premium ${plan} résilié : actif jusqu'au ${fmtDate(s.periodEndMs)}.`
          : `Premium ${plan} actif. Prochain renouvellement le ${fmtDate(s.periodEndMs)}.${s.test ? ' (mode test)' : ''}`;
      } else if (s) $('acc-status').textContent = `Abonnement ${s.status}. Tu peux te réabonner ci-dessous.`;
      else $('acc-status').textContent = 'Offre gratuite. Choisis une formule pour passer Premium.';
      return active;
    } catch (e) { $('acc-status').textContent = e.message; return false; }
  }

  async function busy(button, fn) {
    button.disabled = true;
    try { await fn(); } catch (e) { say(e.message, true); } finally { button.disabled = false; }
  }

  $('to-register').addEventListener('click', () => { say(''); show('register'); });
  $('to-login').addEventListener('click', () => { say(''); show('login'); });

  $('login-form').addEventListener('submit', (ev) => {
    ev.preventDefault();
    busy(ev.submitter ?? ev.target.querySelector('button'), async () => {
      const r = await api('POST', '/v1/account/login', { email: $('login-email').value, password: $('login-password').value });
      token = r.token; store.set(token); $('login-password').value = '';
      say('Connecté.'); await refreshAccount();
    });
  });

  $('register-form').addEventListener('submit', (ev) => {
    ev.preventDefault();
    busy(ev.submitter ?? ev.target.querySelector('button'), async () => {
      const r = await api('POST', '/v1/account/register', { email: $('reg-email').value, pseudo: $('reg-pseudo').value, password: $('reg-password').value });
      token = r.token; store.set(token); $('reg-password').value = '';
      say('Compte créé. Utilise le même e-mail et mot de passe dans l\'appli.'); await refreshAccount();
    });
  });

  $('logout').addEventListener('click', (ev) => busy(ev.currentTarget, async () => {
    try { await api('POST', '/v1/account/logout'); } catch { /* déjà expirée */ }
    token = null; store.set(null); say('Déconnecté.'); show('login');
  }));

  $('portal').addEventListener('click', (ev) => busy(ev.currentTarget, async () => {
    const { url } = await api('POST', '/v1/web/portal');
    location.href = url;
  }));

  document.querySelectorAll('[data-plan]').forEach((b) => b.addEventListener('click', () => {
    const plan = b.dataset.plan;
    if (!token || $('view-account').hidden) {
      say('Connecte-toi ou crée ton compte, puis choisis ta formule.');
      $('compte').scrollIntoView({ behavior: 'smooth', block: 'start' });
      return;
    }
    if (!b.closest('#buy')) { $('buy').scrollIntoView({ behavior: 'smooth', block: 'center' }); $('waiver').focus(); return; }
    if (!$('waiver').checked) { say('Coche la case sur l\'accès immédiat pour continuer.', true); $('waiver').focus(); return; }
    busy(b, async () => {
      const { url } = await api('POST', '/v1/web/checkout', { plan, waiver: true });
      location.href = url;
    });
  }));

  const paid = new URLSearchParams(location.search).get('paiement');
  if (paid === 'annule') say('Paiement annulé. Aucun montant n\'a été prélevé.');
  refreshAccount().then(async (active) => {
    if (paid !== 'ok') return;
    say('Paiement reçu. Activation de Premium…');
    for (let i = 0; i < 5 && !active; i++) {
      await new Promise((r) => setTimeout(r, 2500));
      active = await refreshAccount();
    }
    say(active ? 'Premium est actif. Dans l\'appli, connecte-toi avec ce compte puis touche « Actualiser » sur l\'écran Premium.'
      : 'Paiement reçu. L\'activation prend parfois une minute : recharge la page.');
    if (paid) history.replaceState(null, '', '/abonnement#compte');
  });
})();
