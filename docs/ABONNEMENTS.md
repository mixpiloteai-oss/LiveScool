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
