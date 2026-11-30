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
      const { subscription: s, configured, gift } = await api('GET', '/v1/web/subscription');
      const active = s?.active;
      $('buy').hidden = Boolean(active) || !configured;
      $('portal').hidden = !s;
      const giftText = gift ? `Premium offert (concours des lives) jusqu'au ${fmtDate(gift.until)}.` : '';
      if (active) {
        const plan = s.plan === 'yearly' ? 'annuel' : 'mensuel';
        $('acc-status').textContent = (s.cancelAtPeriodEnd
          ? `Premium ${plan} résilié : actif jusqu'au ${fmtDate(s.periodEndMs)}.`
          : `Premium ${plan} actif. Prochain renouvellement le ${fmtDate(s.periodEndMs)}.${s.test ? ' (mode test)' : ''}`) + (giftText ? ` ${giftText}` : '');
      } else if (giftText) $('acc-status').textContent = giftText;
      else if (!configured) $('acc-status').textContent = 'Le paiement en ligne ouvre bientôt. Ton compte est prêt.';
      else if (s) $('acc-status').textContent = `Abonnement ${s.status}. Tu peux te réabonner ci-dessous.`;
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

  // Concours du mois (données publiques du serveur)
  (async () => {
    let ct;
    try { const r = await fetch('/v1/lives/contest'); if (!r.ok) return; ct = await r.json(); } catch { return; }
    const rank = (n) => (n === 1 ? '1er' : `${n}e`);
    const days = Math.max(0, Math.ceil((ct.endsAt - Date.now()) / 86400000));
    $('contest-eyebrow').textContent = `Concours de ${ct.label}`;
    $('contest-when').textContent = `Classement provisoire · fin dans ${days} jour${days > 1 ? 's' : ''}`;
    const list = $('contest-standings');
    const top = (ct.standings || []).filter((s) => s.likes > 0).slice(0, 5);
    if (top.length) {
      list.replaceChildren(...top.map((s) => {
        const li = document.createElement('li');
        const r = document.createElement('span'); r.className = 'r'; r.textContent = rank(s.rank);
        const t = document.createElement('span'); t.className = 't'; t.textContent = s.live.title;
        const by = document.createElement('small'); by.textContent = `par ${s.live.author}`; t.append(by);
        const n = document.createElement('span'); n.className = 'n'; n.textContent = `${s.likes} like${s.likes > 1 ? 's' : ''}`;
        li.append(r, t, n);
        return li;
      }));
    }
    const prev = $('contest-previous');
    for (const m of (ct.previous || []).filter((x) => x.winners.length).slice(0, 2)) {
      const h = document.createElement('h4'); h.textContent = `Gagnants de ${m.label}`;
      prev.append(h);
      for (const w of m.winners) {
        const p = document.createElement('p');
        p.textContent = `${rank(w.rank)} ${w.title} par ${w.author} · ${w.likes} likes · ${w.prizeMonths} mois de Premium`;
        prev.append(p);
      }
    }
  })();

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
