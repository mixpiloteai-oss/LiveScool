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
