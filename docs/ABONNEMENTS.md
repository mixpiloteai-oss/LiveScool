# Site et abonnements (Stripe) — mise en service

Le site est servi par le serveur Cloud Run lui-même :
- présentation : `https://livescool-234303726601.europe-west1.run.app/`
- abonnement : `https://livescool-234303726601.europe-west1.run.app/abonnement`

On s'y connecte avec le même compte que dans l'appli. Le paiement se fait sur la page sécurisée de Stripe : ni le site
ni le serveur ne voient la carte. Premium n'est accordé que d'après l'abonnement relu chez Stripe (webhook signé).
Sans réglage Stripe, le site s'affiche mais le paiement reste fermé (« Le paiement en ligne ouvre bientôt »).

Offres : **Premium mensuel 7,99 €** et **Premium annuel 59,99 €** (TTC).

## 1. Stripe (commencer en mode Test)
1. Créer un compte sur stripe.com, rester en **mode Test** (interrupteur en haut à droite).
2. **Catalogue de produits** › Ajouter un produit « Live Machine Academy Premium » avec 2 prix récurrents :
   7,99 EUR par mois et 59,99 EUR par an. Noter les deux identifiants `price_…`.
3. **Paramètres › Facturation › Portail client** : activer (résiliation, changement de carte, factures).
4. **Développeurs › Webhooks** › Ajouter une destination :
   - URL : `https://livescool-234303726601.europe-west1.run.app/v1/web/stripe/webhook`
   - événements : `checkout.session.completed`, `customer.subscription.created`, `customer.subscription.updated`,
     `customer.subscription.deleted`, `invoice.paid`, `invoice.payment_failed`
   - noter le **secret de signature** `whsec_…`.
5. **Développeurs › Clés API** : copier la **clé secrète** `sk_test_…`.

## 2. Serveur (Cloud Shell)
```bash
printf '%s' 'sk_test_…' | gcloud secrets create STRIPE_SECRET_KEY --data-file=-
printf '%s' 'whsec_…'   | gcloud secrets create STRIPE_WEBHOOK_SECRET --data-file=-
gcloud run services update livescool --region=europe-west1 \
  --update-secrets=STRIPE_SECRET_KEY=STRIPE_SECRET_KEY:latest,STRIPE_WEBHOOK_SECRET=STRIPE_WEBHOOK_SECRET:latest \
  --update-env-vars=STRIPE_PRICE_MONTHLY=price_…,STRIPE_PRICE_YEARLY=price_…,WEB_BASE_URL=https://livescool-234303726601.europe-west1.run.app
```
Vérifier : `/health` affiche `"web":"stripe"`. Tester un paiement avec la carte `4242 4242 4242 4242` (date future, CVC au choix).

## 3. Premium dans l'appli (jetons de droits)
L'appli ne croit que des jetons signés par le serveur. Une fois pour toutes :
```bash
cd ~/LiveScool/backend/assistant && npm run keys   # affiche une clé privée PEM et une clé publique
```
- clé **privée** → secret `LMA_ENTITLEMENT_PRIVATE_KEY` sur Cloud Run (`--update-secrets=LMA_ENTITLEMENT_PRIVATE_KEY=LMA_ENTITLEMENT_PRIVATE_KEY:latest`) ;
- clé **publique** → variable de dépôt GitHub `LMA_ENTITLEMENT_PUBLIC_KEY` ;
- variable de dépôt GitHub `LMA_WEB_BILLING_ENABLED` = `true` (verrous Premium appliqués, Google Play reste fermé) ;
- republier l'APK (release).

Ensuite, dans l'appli : Mon compte (même e-mail que sur le site) › Premium › « Actualiser ».

## 4. Passer en vrais paiements
1. Compléter les champs `[À COMPLÉTER]` du site (`backend/assistant/src/web/public/index.html`, section Conditions de vente :
   identité du vendeur, SIRET, contact) et des textes légaux (`scripts/legal_texts.py`). Obligatoire pour vendre.
2. Activer le compte Stripe (identité, IBAN), passer en mode **Live**, recréer le produit, les 2 prix et le webhook.
3. Remplacer les secrets par les versions live : `printf '%s' 'sk_live_…' | gcloud secrets versions add STRIPE_SECRET_KEY --data-file=-`
   (idem `STRIPE_WEBHOOK_SECRET`), mettre à jour `STRIPE_PRICE_*`, redéployer.

## Fonctionnement
- `POST /v1/web/checkout` (compte connecté, case « accès immédiat » obligatoire) → page Stripe Checkout.
- `POST /v1/web/stripe/webhook` : signature HMAC vérifiée, puis l'abonnement est **relu chez Stripe** et rangé dans
  Firestore `web_subscriptions/<id du compte>` (statut, échéance, client Stripe).
- Premium si statut `active`, `trialing` ou `past_due` et échéance non dépassée. Résilié = actif jusqu'à l'échéance.
- `GET /v1/entitlement` avec la session du compte : l'appli reçoit Premium (quotas IA 60/jour, audio 40/mois, tous les modules).
- `POST /v1/web/portal` : portail Stripe (résilier, changer de carte, factures).

# Publicités (offre gratuite) — AdMob

Une bannière AdMob s'affiche en bas des écrans des lives (liste, concours, écoute), **jamais pour Premium**, jamais dans
les cours. Le formulaire de consentement RGPD de Google (UMP) s'affiche avant la première pub ; « Choix pub » permet de
changer d'avis. Pas de pub dans l'app PC (AdMob n'existe que sur mobile).

Par défaut les pubs sont **coupées** et, une fois activées sans identifiants, ce sont les pubs de **test** de Google (aucun revenu).
1. Créer un compte sur admob.google.com, ajouter l'application Android « Live Machine Academy » (non publiée sur un store
   pour l'instant), puis un bloc d'annonces **Bannière**.
2. **Confidentialité et messages** › créer un message **RGPD** (obligatoire en Europe) et le publier.
3. Variables de dépôt GitHub (Settings › Secrets and variables › Actions › Variables) :
   `LMA_ADS_ENABLED` = `true`, `LMA_ADMOB_APP_ID` = `ca-app-pub-…~…`, `LMA_ADMOB_BANNER_ID` = `ca-app-pub-…/…`
   (identifiants publics, pas des secrets). Republier l'APK.
4. Ne jamais cliquer sur ses propres pubs (compte AdMob suspendu) : pour tester, garder `LMA_ADS_ENABLED=true` sans les
   deux identifiants (pubs de test).

Limite : tant que l'appli n'est pas publiée sur un store (Google Play en pause), AdMob peut limiter le nombre de pubs servies.
Premium sans pub suppose que l'appli reconnaisse Premium : étape 3 de la section abonnements (clés de droits).

# Concours mensuel des lives

Chaque mois (heure de Paris), les 3 lives publiés dans le mois qui ont reçu le plus de likes pendant ce mois gagnent
12, 6 et 3 mois de Premium, accordés automatiquement au compte de l'auteur à la clôture (première consultation du
concours après la fin du mois). Anti-triche : un like par compte, like de l'auteur exclu, likes de comptes de moins de
3 jours exclus, lives masqués/supprimés et comptes suspendus exclus. Firestore : `contest_results/<AAAA-MM>`,
`premium_grants/<compte>`. Route publique `GET /v1/lives/contest`. Pour exclure un tricheur avant la clôture : supprimer
son live ou suspendre son compte (écran Admin).
