# Live Machine Academy

App Android native et hors ligne pour apprendre la Korg electribe sampler, leçon par leçon, sur la vraie machine.
Détails du projet : [PROJECT_RULES.md](PROJECT_RULES.md).

## Installer sur un téléphone (Samsung ou autre Android 8+)
1. Sur le téléphone, ouvrir la page **Releases** du dépôt GitHub et télécharger `LiveMachineAcademy-<version>-debug.apk`
   (ou `-release.apk`, plus léger et optimisé).
2. Ouvrir le fichier téléchargé. Samsung demande d'autoriser l'installation : **Paramètres → Applications → Accès spécial →
   Installer applis inconnues → Internet Samsung / Chrome / Mes fichiers → Autoriser**.
3. Installer, puis ouvrir « Live Machine Academy ». Aucune connexion n'est nécessaire ensuite.

Depuis un ordinateur avec le téléphone en USB (débogage USB activé) : `adb install LiveMachineAcademy-<version>-debug.apk`.

## Installer sur un ordinateur (Windows ou Mac)

Dans la Release GitHub, prendre :
- **Windows 10/11** : `LiveMachineAcademy-<version>-windows.msi` → double-clic. Windows peut afficher « Windows a protégé
  votre ordinateur » (application non signée) : **Informations complémentaires → Exécuter quand même**.
- **Mac M1/M2/M3/M4** : `-mac-apple-silicon.dmg` ; **Mac Intel** : `-mac-intel.dmg` (Menu  → À propos de ce Mac → Puce/Processeur).
  Ouvrir le .dmg, glisser l'app dans Applications. Au premier lancement, macOS bloque l'app non signée :
  **Réglages Système → Confidentialité et sécurité → Ouvrir quand même** (ou clic droit sur l'app → Ouvrir).
- **Linux** : `-linux.deb`.

Mêmes cours, quiz, défis, forum, assistant et compte que sur le téléphone. Connecte-toi avec le même compte pour
retrouver ta progression. Pas d'analyse audio ni de repérage photo sur ordinateur.

## Compiler
JDK 17 + SDK Android (compileSdk 35) :
```bash
./gradlew testDebugUnitTest assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease                     # app/build/outputs/apk/release/app-release.apk
```
Sur GitHub Actions : chaque push teste et compile (`android.yml`) ; le workflow **« Publier l'APK »** (`release.yml`, lancé
à la demande) vérifie les APK et les publie dans une Release.

## Mises à jour et signature
Depuis la v1.2.0, tous les APK sont signés avec `app/debug.keystore`, une clé **partagée et non secrète** (même rôle qu'une
clé debug Android) : chaque nouvelle version s'installe par-dessus la précédente en gardant la progression.
Les versions ≤ 1.1.2 avaient une clé différente à chaque compilation : pour passer à la 1.2.0, il faut les désinstaller une fois.

## Release signée avec ta propre clé
Pour publier hors de ton téléphone (Play Store…), utilise ta propre clé secrète :
1. Créer une clé (une seule fois, à conserver précieusement) :
   ```bash
   keytool -genkeypair -v -keystore lma-release.jks -alias lma -keyalg RSA -keysize 4096 -validity 10000
   ```
2. En local :
   ```bash
   export LMA_KEYSTORE_PATH=$PWD/lma-release.jks LMA_KEYSTORE_PASSWORD=... LMA_KEY_ALIAS=lma LMA_KEY_PASSWORD=...
   ./gradlew assembleRelease
   ```
   Pour Google Play : `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
3. Sur GitHub : ajouter les secrets `LMA_KEYSTORE_BASE64` (sortie de `base64 -w0 lma-release.jks`), `LMA_KEYSTORE_PASSWORD`,
   `LMA_KEY_ALIAS`, `LMA_KEY_PASSWORD`, puis lancer « Publier l'APK ». L'AAB pour Google Play est dans l'artefact
   `live-machine-academy-aab-google-play` du workflow (pas dans la Release). Activer Play App Signing : cette clé devient
   la clé d'envoi ; incrémenter `versionCode` à chaque envoi.

Ne jamais committer le fichier `.jks` ni ses mots de passe. Une app signée avec une autre clé ne peut pas mettre à jour
celle déjà installée : il faut alors la désinstaller d'abord.
