/**
 * Envoi des e-mails de réinitialisation via l'API HTTP de Brevo (aucune dépendance).
 * Variables serveur : BREVO_API_KEY (secret), MAIL_FROM (expéditeur vérifié chez Brevo), MAIL_FROM_NAME.
 */
export function createBrevoMailer({ apiKey, from, fromName = 'Live Machine Academy', fetchImpl = fetch }) {
  return {
    name: 'brevo',
    async send({ to, subject, text }) {
      const r = await fetchImpl('https://api.brevo.com/v3/smtp/email', {
        method: 'POST',
        headers: { 'api-key': apiKey, 'content-type': 'application/json', accept: 'application/json' },
        body: JSON.stringify({ sender: { email: from, name: fromName }, to: [{ email: to }], subject, textContent: text }),
      });
      if (!r.ok) throw new Error(`brevo ${r.status}`);
    },
  };
}

/** Pour les tests : garde les e-mails en mémoire. */
export function createMemoryMailer() {
  const sent = [];
  return { name: 'memory', sent, send: async (m) => { sent.push(m); } };
}
