# Plugin Ableton Live (VST3 / AU)

Plugin JUCE 8 (C++17) qui guide l'utilisateur dans les cours Ableton Live 11 et 12 de l'appli, directement dans Live.

- **Contenu** : exporté depuis le contenu VÉRIFIÉ de l'appli (`tools/course-export` → `plugin/generated/course.json`,
  embarqué à la compilation). Mêmes identifiants que l'appli (leçons, étapes `<leçon>#<i>`, exercices, questions,
  `final-<module>`) : la progression est échangée telle quelle avec `GET/PUT /v1/sync/progress` et fusionnée comme dans
  `ProgressMerge.kt` (union, meilleur score).
- **Compte** : `POST /v1/account/login`, session gardée dans le dossier utilisateur (`Live Machine Academy/Plugin`).
- **Premium** : décidé par le serveur (`GET /v1/account/premium` : abonnement du site ou mois gagnés au concours).
  Assistant : `POST /v1/plugin/assistant` (refusé sans Premium, 60 questions/jour). Contexte : leçon ouverte + leçons
  proches de la question, extraits ≤ 650 caractères avec la page du manuel.
- **Audio** : passe sans modification ; le plugin lit seulement tempo, mesure et lecture de l'hôte.
- **Hors ligne** : cours, quiz et progression locale fonctionnent sans réseau.

## Construire
```bash
./gradlew -p tools/course-export run
cmake -S plugin -B build -DCMAKE_BUILD_TYPE=Release -DLMA_SERVER_URL=https://…   # -DJUCE_DIR=… pour un JUCE local
cmake --build build --config Release --target LiveMachineAcademy_VST3 LmaPluginTests
```

## Tester
```bash
PORT=8099 node backend/assistant/test/recette-server.mjs &   # serveur de recette (comptes gratuit et Premium)
LMA_PLUGIN_SERVER=http://127.0.0.1:8099 LMA_TEST_PREMIUM_EMAIL=premium@recette.test build/…/LmaPluginTests captures
```
CI : `.github/workflows/plugin.yml` (Windows, macOS universel, Linux) : tests, pluginval niveau 10, auval (macOS).

Licence JUCE : AGPLv3 ou licence commerciale JUCE (offre gratuite « Starter » sous un plafond de revenus annuel ;
vérifier les conditions sur juce.com avant de vendre).
