# Forum communautaire — mise en service et modération

Le forum utilise le même serveur Cloud Run que l'assistant (`livescool`, europe-west1).
Sans réglage, il tourne **en mémoire** : les messages sont perdus à chaque redémarrage. Pour les garder, activer Firestore.

## 1. Créer la base Firestore (une fois)
1. Console Google Cloud › **Firestore** › « Créer une base de données ».
2. Mode **Natif**, ID `(default)`, emplacement **europe-west1** (ou multirégion `eur3`).
3. Règles de sécurité : laisser « mode production » (tout refusé aux clients) : seul le serveur y accède.

## 2. Autoriser le serveur
Console › **IAM** › compte `234303726601-compute@developer.gserviceaccount.com` › ajouter le rôle
**Utilisateur Cloud Datastore** (`roles/datastore.user`). Inutile s'il a déjà le rôle « Éditeur ».

## 3. Variables du service Cloud Run
Cloud Run › `livescool` › « Modifier et déployer une nouvelle révision » › Variables :

| Variable | Valeur |
|---|---|
| `FORUM_STORE` | `firestore` |
| `FORUM_ADMIN_KEY` | une longue phrase secrète choisie par toi (clé de modération) |
| `FORUM_SALT` | une autre chaîne aléatoire (ne plus la changer ensuite) |

`FORUM_ADMIN_KEY` peut aussi être mise dans Secret Manager comme `ANTHROPIC_API_KEY`.
Vérifier : `https://livescool-234303726601.europe-west1.run.app/health` doit afficher `"forum":"firestore"`.

## 4. Modérer (depuis Cloud Shell)
```bash
URL=https://livescool-234303726601.europe-west1.run.app
KEY='ta clé admin'
# Messages masqués (3 signalements ou plus)
curl -s -H "X-LMA-Admin: $KEY" $URL/v1/forum/admin/hidden
# Supprimer définitivement (kind = topic ou reply)
curl -s -X POST -H "X-LMA-Admin: $KEY" -d '{"kind":"topic","id":"ID","action":"delete"}' $URL/v1/forum/admin/moderate
# Rétablir un message signalé à tort
curl -s -X POST -H "X-LMA-Admin: $KEY" -d '{"kind":"reply","id":"ID","action":"restore"}' $URL/v1/forum/admin/moderate
```
Les messages sont aussi visibles dans la console Firestore (collections `forum_topics`, `forum_replies`) ;
`authorHash` est une empreinte, jamais l'identifiant réel.

## Règles automatiques
- Filtre : insultes et propos haineux (fr/en), liens, e-mails, numéros de téléphone refusés.
- Masqué au 3e signalement d'appareils différents ; on ne peut pas signaler son propre message.
- Par appareil et par jour : 5 sujets, 40 réponses, 30 signalements ; 120 requêtes / 10 min / IP.
- Titre 4–100 caractères, message 2–2000, pseudo 2–24.

# Comptes (v2.19.0)

Même base Firestore que le forum (collections `accounts`, `account_emails`, `account_pseudos`, `account_sessions`,
`account_resets`, `account_progress`). Rien à créer : actif dès que `FORUM_STORE=firestore` (couper avec `ACCOUNTS=off`).

- Inscription : e-mail + mot de passe (8 caractères, une lettre et un chiffre) + pseudo **unique** (sans tenir compte
  des majuscules, accents, espaces et ponctuation : « Zoé_B » = « zoe b »). Mot de passe haché scrypt, jamais stocké.
- Session : jeton aléatoire de 180 jours (seule son empreinte est en base), exclu des sauvegardes Android.
- Forum : lire est libre ; écrire, répondre et signaler exigent un compte ; le pseudo affiché est celui du compte.
- Progression : copie par machine, fusionnée (union, meilleur score) à la connexion, au démarrage et sur demande.
- Suppression du compte dans l'app (mot de passe demandé) : compte, sessions, progression copiée effacés ; messages du forum signés « [compte supprimé] ».

## E-mails « mot de passe oublié » (Brevo, gratuit jusqu'à 300 e-mails/jour)
1. Créer un compte sur brevo.com, puis **Expéditeurs** › ajouter et vérifier l'adresse d'envoi (ex. ton Gmail).
2. **SMTP & API** › **Clés API** › créer une clé.
3. Cloud Shell :
```bash
printf '%s' 'LA_CLE_BREVO' | gcloud secrets create BREVO_API_KEY --data-file=-
gcloud run services update livescool --region=europe-west1 \
  --update-secrets=BREVO_API_KEY=BREVO_API_KEY:latest \
  --update-env-vars=MAIL_FROM=adresse.verifiee@exemple.com
```
Sans ces réglages, tout marche sauf « Mot de passe oublié » (message « pas encore disponible »).

## Débloquer quelqu'un sans Brevo (mot de passe perdu)
Console › Firestore : dans `accounts`, trouver le document dont le champ `email` est le sien (noter son id), puis supprimer
ce document, le document de `account_emails` et celui de `account_pseudos` dont `accountId` vaut cet id.
La personne peut alors se réinscrire avec le même e-mail et le même pseudo (sa progression locale n'est pas touchée).

# Mode admin (v2.20.0)

Le rôle admin est décidé **par le serveur** : un compte est admin si son e-mail est listé dans `ADMIN_EMAILS`
(variable Cloud Run, plusieurs e-mails séparés par des virgules). Aucune clé dans l'app. Activer :
```bash
gcloud run services update livescool --region=europe-west1 --update-env-vars=ADMIN_EMAILS=ton.email@gmail.com
```
Puis dans l'app : Mon compte → se déconnecter / se reconnecter (ou redémarrer l'app) → bouton « Mode admin » et raccourci
« Administration » sur l'accueil.

- **Tableau de bord** : nombre de comptes, sujets, réponses, messages à modérer.
- **Réglages** (document Firestore `config/app`, pris en compte sous 30 s) : annonce affichée sur l'accueil de tous,
  mode du forum (ouvert / lecture seule / fermé), sujets et réponses par jour et par membre, seuil de masquage
  automatique, mots interdits ajoutés au filtre.
- **Modération** : messages signalés (même une seule fois) et masqués ; Supprimer, Garder (retire de la file), Rétablir.
- **Utilisateurs** : recherche par e-mail exact ou pseudo ; Suspendre (ne peut plus écrire) / Réactiver. Un admin ne peut pas être suspendu.
- **Dans le forum** : l'admin voit sur chaque sujet Épingler / Verrouiller / Supprimer et sur chaque réponse Supprimer ;
  il peut écrire même en lecture seule et répondre dans un sujet verrouillé.

API : `GET /v1/config` (public), `/v1/admin/{stats,settings,flagged,moderate,users,users/ban}` (Bearer d'un compte admin).
Les anciennes routes `/v1/forum/admin/*` avec `X-LMA-Admin` restent utilisables depuis Cloud Shell.

# Lives partagés (v2.22.0)

Les membres connectés publient l'enregistrement audio de leur live (MP3, M4A/AAC, WAV, OGG, FLAC, AIFF ; 25 Mo max ;
format vérifié par les premiers octets), les autres écoutent (lecture continue, plages d'octets), likent (un like par
compte) et commentent. Signalements, masquage au seuil, file de modération et suppression comme le forum (types `live`
et `live_comment` dans l'écran Admin). Réglages admin : `livesMode` (ouvert / lecture seule / fermé), `livesPerDay`.

Fichiers : bucket Cloud Storage. **Sans bucket, les fichiers sont gardés en mémoire et perdus au redémarrage.** Cloud Shell :
```bash
gcloud storage buckets create gs://machine-live-school-lives --location=europe-west1 --uniform-bucket-level-access
gcloud storage buckets add-iam-policy-binding gs://machine-live-school-lives \
  --member=serviceAccount:234303726601-compute@developer.gserviceaccount.com --role=roles/storage.objectAdmin
gcloud run services update livescool --region=europe-west1 --update-env-vars=LIVES_BUCKET=machine-live-school-lives
```
Le bucket reste privé : l'audio est servi par le serveur (`GET /v1/lives/:id/audio`). Fiches : collections Firestore
`lives`, `live_likes`, `live_comments`.
