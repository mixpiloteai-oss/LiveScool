# Live Machine Academy — règles

## Objectif
App Android native (APK) + app de bureau Windows/macOS (`desktop/`), 100 % hors ligne : apprendre une vraie machine leçon par leçon (lire sur le téléphone, pratiquer sur la machine). Styles : hardtek, tribe, tribeCore, acidcore, mentalcore. Cours Ableton Live demandé le 29/11/2026 (catégorie Logiciel) ; pas d'import SD.

## Interdits
Simulateur, WebView, site web, secret dans l'app. Réseau : seulement l'assistant IA, l'analyse audio, le forum et le compte (facultatif) (permissions `INTERNET`, `RECORD_AUDIO` demandée au clic « Enregistrer », `BILLING` et `ACCESS_NETWORK_STATE` de Play Billing) ; tout le reste hors ligne. Toute autre permission fait échouer `release.yml`. Jamais d'enregistrement ni d'envoi audio sans action explicite.

## Machines (`data/content/MachineCatalog.kt`, 20 machines, v2.0.0)
| Machine | id | Préfixe ids | Contenu |
|---|---|---|---|
| Korg Electribe Sampler 2 (rose) | `electribe-sampler` (défaut) | aucun (`m1`, `m1-l1`) | `CourseContent`, `Module1..9Content`, `MachineContent`, `ChallengeContent` |
| Novation Circuit Tracks | `circuit-tracks` | `ct-` | `CircuitTracksContent`, `CircuitTracksModulesA..D`, `CircuitTracksWorkshops`, `CircuitTracksDsl` (`ct()`, `ctLesson()`) |
| Elektron Digitakt II | `elektron-digitakt-ii` | `dt2-` | `DigitaktIIContent`, `DigitaktIIModulesA..B` (`dt()` + `ctLesson()`), profil dans `CatalogMachines.digitaktII` |
| Arturia DrumBrute Impact | `arturia-drumbrute-impact` | `dbi-` | `DrumBruteImpactContent`, `DrumBruteImpactModulesA..B` (`dbi()` + `ctLesson()`), profil `CatalogMachines.drumBruteImpact` |
| Arturia MiniBrute 2S | `arturia-minibrute-2s` | `mb2s-` | `MiniBrute2SContent`, `MiniBrute2SModulesA..B` (`mb2s()` + `ctLesson()`), profil `CatalogMachines.miniBrute2S` |
| Elektron Octatrack MKII | `elektron-octatrack-mkii` | `ot2-` | `OctatrackMkIIContent`, `OctatrackMkIIModulesA..B` (`ot()` + `ctLesson()`), profil `CatalogMachines.octatrackMkII` |
| Moog DFAM | `moog-dfam` | `dfam-` | `DFAMContent`, `DFAMModulesA..B` (`dfam()` + `ctLesson()`), profil `CatalogMachines.dfam` |
| Sequential Take 5 | `sequential-take-5` | `tk5-` | `Take5Content`, `Take5ModulesA..B` (`tk5()` + `ctLesson()`), profil `CatalogMachines.take5` |
| Synthstrom Deluge | `synthstrom-deluge` | `dlg-` | `DelugeContent`, `DelugeModulesA..B` (`dlg()` + `ctLesson()`), profil `CatalogMachines.deluge` |
| Roland SP-404MKII | `roland-sp-404mkii` | `sp4-` | `SP404MkIIContent`, `SP404MkIIModulesA..B` (`sp4()` + `ctLesson()`), profil `CatalogMachines.sp404MkII` |
| Roland TR-8S | `roland-tr-8s` | `tr8s-` | `TR8SContent`, `TR8SModulesA..B` (`tr8s()` + `ctLesson()`), profil `CatalogMachines.tr8s` |
| Behringer TD-3 | `behringer-td-3` | `td3-` | `TD3Content`, `TD3ModulesA..B` (`td3()` + `ctLesson()`), profil `CatalogMachines.td3` |
| ASM Hydrasynth Desktop | `asm-hydrasynth-desktop` | `hyd-` | `HydrasynthContent`, `HydrasynthModulesA..B` (`hyd()` + `ctLesson()`), profil `CatalogMachines.hydrasynthDesktop` |
| Teenage Engineering OP-1 field | `teenage-engineering-op-1-field` | `op1f-` | `OP1FieldContent`, `OP1FieldModules` (`op1f()` + `ctLesson()`), profil `CatalogMachines.op1Field` |
| Ableton Live 11 (logiciel) | `ableton-live-11` | `abl11-` | `AbletonLive11Content` (`abl11()`), `AbletonLive11ModulesA..C` (générés depuis Live 12 puis adaptés : Préférences, piste Master, Wavetable, mode Scale, probabilités), profil `CatalogMachines.abletonLive11` |
| Ableton Live 12 (logiciel) | `ableton-live-12` | `abl12-` | `AbletonLive12Content` (`abl12()`), `AbletonLive12ModulesA..C`, profil `CatalogMachines.abletonLive12`, catégorie `SOFTWARE` (pas de photo) |
| 6 autres (liste `docs/MACHINES.md`) | ex. `roland-tr-8s` | ex. `tr8s-` (unique, jamais préfixe d'un autre) | `CatalogMachines` : fiche seule, « Cours en attente du manuel officiel » |

- `MachineProfile` : `category` (`MachineCategory` : groovebox, sampler, boîte à rythmes, synthé, séquenceur, hybride), `kind`, `styles`, `pedagogy`, `liveUse`, `manuals` (`ManualSpec(fileName, title)` = PDF du modèle exact dans `docs/manual/`), `courseStatusLabel`.
- UI : écran `ui/screens/catalog` (filtres par catégorie, sélection → retour), carte « Ta machine » + « Changer de machine » à l'accueil, fiche avec présentation et manuel attendu. Illustration générée `ui/components/MachineArt.kt` (dégradé + icône de catégorie, aucune image constructeur) ; vraie image = photo de l'utilisateur.
- Progression : un DataStore `progress_<id>` par machine, créé automatiquement pour chaque entrée de `MachineCatalog.all`.
- Ajouter un cours : PDF nommé selon `docs/manual/README.md` → `modules` dans le profil (ids préfixés), sections/commandes citant `ManualRef` (nouveau `ManualDoc` par manuel). Tests : `CatalogTest` (20 machines, fiches complètes, aucun cours sans manuel, README à jour).

## Sources obligatoires (`ManualRef(chapter, pages, doc)`)
- `OWNERS_MANUAL` : manuel electribe/electribe sampler (Korg 2015), FR p. 20–38.
- `PARAMETER_GUIDE` : electribe sampler Parameter Guide (Korg 2016, EN) p. 3–19.
- `CIRCUIT_TRACKS_GUIDE` : Circuit Tracks User Guide V2 (Novation, FR) p. 6–108, sans n° de firmware.
- `DIGITAKT_II_MANUAL` : Digitakt II User Manual OS 1.17 (Elektron, EN) p. 10–118 (pages imprimées = PDF).
- `DRUMBRUTE_IMPACT_MANUAL` : Manuel utilisateur DrumBrute Impact v1.0 (Arturia 2018, FR), pages imprimées 4–108 (PDF = page + 6). Réglages MIDI Control Center non enseignés.
- `MINIBRUTE_2S_MANUAL` : Manuel utilisateur MiniBrute 2S v1.0 (Arturia, FR), pages imprimées 6–170 (PDF = page + 6). Réglages MIDI Control Center non enseignés.
- `OCTATRACK_MKII_MANUAL` : Octatrack MKII User Manual OS 1.40C (Elektron, EN) p. 10–148 (pages imprimées = PDF). Pistes MIDI et éditeur audio non couverts.
- `DFAM_MANUAL` : DFAM Manual (Moog 2017, EN) p. 6–41 (pages imprimées = PDF). Montage Eurorack et réglages des presets (schémas) non recopiés.
- `TAKE5_GUIDE` : Take 5 User's Guide v2.0 (Sequential, mai 2025, EN), pages imprimées 1–76 (PDF = page + 9). Version clavier ; Take 5 Module et SysEx non enseignés.
- `DELUGE_GUIDE` : Deluge Official Guidebook OS 4.1.0 (Synthstrom, EN), pages imprimées 2–332 (PDF = page + 6). Audio/looping, Arranger, MIDI, CV non couverts.
- `SP404MKII_MANUAL` : Manuel de référence SP-404MKII (Roland, FR, logiciel 2.00+) p. 2–139 (pages imprimées = PDF ; texte non extractible : pages rendues en images avec `pdftoppm -r 80` et lues). UTILITY, import/export, USB Audio, détail MFX non couverts.
- `TR8S_MANUAL` : Mode d'emploi TR-8S (Roland 2018, FR) p. 2–24 (pages = PDF). Détails renvoyés au Manuel de référence (non fourni) non enseignés.
- `TD3_GUIDE` : TD-3 Quick Start Guide V 5.0 (Behringer, multilingue), pages imprimées 2–107 (2 pages par feuille PDF). Sections FR + EN. Poly Chain, MIDI, triolets non couverts.
- `HYDRASYNTH_MANUAL` : Hydrasynth Owner's Manual v2.0 (ASM, Keyboard/Desktop, EN) p. 2–121 (pages = PDF). Fonctions clavier seul, Mutants, Step LFO, CV/Gate non couverts.
- `ABLETON_LIVE_12_MANUAL` : Manuel de référence Live 12 (Ableton, FR) p. 1–1032 (pages imprimées = PDF), téléchargé sur cdn-resources.ableton.com (environnement « LiveScool » autorisant www.ableton.com et cdn-resources.ableton.com). Push, Max for Live, MPE, vidéo, Stem Separation non enseignés. 
- `ABLETON_LIVE_11_MANUAL` : Manuel de référence Live 11 version 11.2.10 (Ableton, FR) p. 1–931 (pages imprimées = PDF). Pas de Drift ni d'outils MIDI (Live 12) ; Wavetable = Suite seulement.
- `OP1_FIELD_GUIDE` : OP-1 field user guide fw 1.7.0 (Teenage Engineering, EN), pages du PDF 2–70 (non numérotées). Détail moteurs/effets/séquenceurs, radio, BLE, disque non couverts.
- PDF dans `docs/manual/` (et `/*.pdf`), ignorés par git, jamais committés. Upload GitHub = copier en local puis purger l'historique (avec accord ; fait le 27/11/2026 pour 17 PDF). Le conteneur est éphémère : PDF absents = les redemander avant de modifier une leçon.
- Signalés dans les leçons : sauvegarde Global (manuel p. 32 / guide p. 7), AUTO POWER OFF « Off »/« Disable », Electribe 7.1/7.2 non documentés, Circuit Tracks samples inversés (p. 22/25) sans manipulation.

## Stack
Kotlin 2.1.20, Compose + Material 3 (sombre, magenta), MVVM + StateFlow, Navigation type-safe, DataStore, DI manuelle (`di/AppContainer`). Package `com.livemachine.academy`, minSdk 26, compileSdk 35, AGP 8.9.1, Gradle 8.14.3.

## Progression séparée par machine
- Un fichier DataStore par machine : `progress` (Electribe, historique), `progress_<id>`. `ProgressRepository` route chaque id (`MachineCatalog.machineOfProgressId`) ; `migrateLegacy()` ; `reset(machineId)`.
- Ids immuables : leçon `<m>-l<n>`, exercice `-ex`, question `-q<n>`, étape `<id>#<i>`, quiz final `final-<module>`.
- Module N ouvert si N-1 validé (leçons ou quiz final ≥ 80 %) ; mode libre dans Paramètres. Règles : `domain/ProgressRules.kt`.

## Assistant IA (MVP v1.6.0)
- App : `ui/screens/assistant` (chat, historique local par machine `assistant_history`, chargement, erreurs, 500 car.), `domain/assistant/AssistantContextBuilder` (leçon ouverte + 3 leçons proches par mots-clés, extraits ≤ 650 car. avec `ManualRef`, 6 messages d'historique, niveau), `data/assistant/HttpAssistantClient` (HttpURLConnection, `AppError`). Entrées : accueil, bouton de chaque leçon.
- Backend : `backend/assistant` (Node, SDK Anthropic, `claude-opus-5-5`, effort medium, repli serveur), contrat `POST /v1/assistant`, règles « contexte uniquement, citer, ne rien inventer, idées = Suggestion », limites + 20 req./10 min/IP. Fournisseur interchangeable (`src/providers`). Tests `node --test`, CI `backend.yml`.
- URL du backend : `LMA_ASSISTANT_URL` (variable de dépôt GitHub / propriété `lmaAssistantUrl`) ; vide = « Assistant non configuré ». Clé API seulement sur le serveur.
- Gratuit pendant le MVP (`Feature.AI_ASSISTANT`, `Plan.FREE`).

## Analyse audio IA (MVP v1.7.0)
- App : `ui/screens/audio` (importer via sélecteur système, enregistrer au micro ≤ 60 s, écouter, choisir style/objectif, voir les données envoyées, case de consentement, envoyer) ; `data/audio` (`AudioDecoder` MediaCodec → mono 22 050 Hz, `AudioRecorder`, `WavCodec`, `TempAudioStore` cache supprimé après analyse/abandon/démarrage, `HttpAudioAnalysisClient`) ; règles pures `domain/audio/AudioClipRules` (5–60 s).
- Backend `POST /v1/audio-analysis` (WAV base64 ≤ 6 Mo, 5–75 s, 6 req./10 min/IP) : `src/audio/wav.mjs` (décodage en mémoire, aucun fichier), `analyze.mjs` (niveaux, bandes, tempo par autocorrélation + affinage, stabilité, kick, graves entre kicks, énergie, breaks, sections ; liste « non mesuré »), `advice.mjs` (l'IA reçoit seulement les mesures : Mesures / Ce que ça suggère / Conseils / Non mesuré). Mesures renvoyées même si l'IA échoue. `npm run analyze -- f.wav`.
- Gratuit pendant le MVP (`Feature.AUDIO_ANALYSIS`). Pas d'écoute en temps réel.

## Offres gratuite / Premium (v1.8.0)
- Serveur (`backend/assistant/src/commerce`) : `config.mjs` (limites dans `LMA_PLAN_CONFIG` : modules gratuits/machine 3, IA 5/j vs 60/j, audio 3/mois vs 40/mois, produit `lma_premium` + offres `mensuel`/`annuel`, `enforceQuotas`), `subscription.mjs` (états Google → Premium si actif, grâce ou annulé avant échéance), `googlePlay.mjs` (API subscriptionsv2 + acknowledge, compte de service ; faux client `BILLING_MODE=fake` pour tests), `entitlements.mjs` (quotas par installation, jeton de droits signé ECDSA P-256, TTL ≤ 72 h), `store.mjs` (mémoire ou `LMA_DATA_FILE`). Routes `GET /v1/entitlement`, `POST /v1/billing/verify`, `POST /v1/billing/rtdn?secret=`. En-tête `X-LMA-Install` obligatoire, 429 `quota_exceeded`. `npm run keys`.
- App : `InstallIdRepository` (UUID), `EntitlementVerifier` (clé publique `LMA_ENTITLEMENT_PUBLIC_KEY`), `RemoteEntitlementRepository` (jeton revérifié à chaque lecture), `BillingManager` (Play Billing 7.1.1 : offres, achat, restauration ; n'accorde jamais Premium lui-même), `domain/commerce` (`Feature`, `Entitlements.isPremium` = vérifié, `CommerceRules`, `PremiumTexts`), écran `ui/screens/premium` (offre, usage, comparatif, abonnement, restaurer, gérer sur Google Play). Verrous : modules, leçons, défis/ateliers avancés.
- Paiements réels OFF : `LMA_BILLING_ENABLED`/`lmaBillingEnabled` (défaut false) ; verrous appliqués seulement si ON (`commerceEnforced`). Activer uniquement pour les tests Google Play (licences de test), puis production.
- Prévu : compte, synchro (`data/account`, `data/sync`). Audit : `docs/COMMERCIAL.md`.

## Publication (v1.9.0)
- Fiche Play, icône 512, image 1024×500, formulaire sécurité des données : `docs/play/`. Textes légaux : source `scripts/legal_texts.py` → `docs/legal/*.md` (à héberger) + `LegalTexts.kt` (écrans Confidentialité et Conditions, Paramètres). Champs `[À COMPLÉTER]` : éditeur, contact, hébergeur.
- Sécurité : trafic en clair interdit, jeton de droits exclu des sauvegardes Android (`res/xml`), effacement historique IA + réinitialisation de l'identifiant (écran Confidentialité), plafond global IA/jour (`dailyBudget`, 503 `capacity_reached`), `release.yml` refuse tout secret dans APK/AAB et ne publie une Release GitHub que si `publish=true`.

## Fait (v1.9.0)
- Electribe : 9 modules × 6 leçons `VERIFIED`, 8 défis par style.
- Circuit Tracks : 12 modules × 3 leçons `VERIFIED` (12 q./module), fiche 5 sections, 24 commandes photo, 4 défis, 7 ateliers (pattern, variation, automation, macros, 2 transitions, séquence live ; étapes cochables + validation), 9 termes.
- Leçon : 8 rubriques, étapes cochables, exercice validé à la main, quiz corrigé (80 %), photo ciblée sur la leçon. Quiz final 10 q., révision des erreurs.
- Photo : l'utilisateur photographie SA machine ; aucune image constructeur.
- Tests : `CourseContentTest`, `CircuitTracksContentTest`, `MultiMachineTest`, `ProgressRepositoryTest`, `CommerceTest` (offres, jetons, verrous, droits), `AssistantTest`, `AudioAnalysisTest`, `QuizSessionTest`, `ProgressRulesTest`.
- CI : `android.yml` (tests, lint, APK debug + release) ; `screenshots.yml` (émulateur ; `variant`, `upgrade_from`, `script_mode=smoke` ; commite `docs/screenshots/`) ; `release.yml` (vérifie, refuse INTERNET, publie les APK ; AAB Play en artefact, alerte si signé avec la clé partagée). Releases publiées : v1.4.0, v2.13.1 (29/11/2026, run 46276599665), v2.14.0 (run 46282031996), v2.17.0 (run 46287457292), v2.18.0 (run 46293021333), v2.19.0 (run 46297797311), v2.21.0 (run 46310384165, + installeurs Windows/Mac/Linux), v2.22.0 (run 46314011484, idem), v2.24.0 (run 46319481196, idem, cours Ableton Live 11 et 12), v3.0.0 (run 46322149398, idem, défis uniques). v1.9.0 : APK + AAB en artefacts (run 45958441944), non publiés.
- Signature : `app/debug.keystore` partagée non secrète ; `LMA_KEYSTORE_*` prioritaire. APK ≤ 1.1.2 : désinstallation unique.

## Déploiement backend
- Cloud Run `livescool` (europe-west1), URL `https://livescool-234303726601.europe-west1.run.app`, Buildpacks, contexte `/backend/assistant`, branche `^ccr-da6a4977-k0rjt6$` : chaque push redéploie. Secret `ANTHROPIC_API_KEY` (rôle « Accesseur de secrets » accordé à `234303726601-compute@developer.gserviceaccount.com`), `PLAY_PACKAGE_NAME`. `/health` → `configured` ; clé absente = 503 `provider_not_configured`.
- Forum : Firestore natif `(default)` europe-west1 créé le 29/11/2026 (projet `machine-live-school`), rôle `roles/datastore.user` au compte compute, variables `FORUM_STORE=firestore`, `FORUM_ADMIN_KEY`, `FORUM_SALT` (révision `livescool-00046`) ; `/health` → `"forum":"firestore"`.
- Comptes : Brevo configuré le 29/11/2026 (expéditeur Gmail vérifié, alerte DMARC normale sans domaine propre : e-mails possiblement en spam), secret `BREVO_API_KEY` + `MAIL_FROM` (révision `livescool-00051`).
- Assistant validé sur téléphone. Variable de dépôt `LMA_ASSISTANT_URL` définie ; APK de test : run « Publier l'APK » 45993696327.

## Priorité actuelle : 20 machines
- Google Play EN PAUSE : ni Play Console, ni Billing, ni publication. Code abonnements/compte/paiements conservé tel quel. Reprise Premium : clés serveur via Cloud Shell (rédigé) ; `release.yml` transmet `LMA_ENTITLEMENT_PUBLIC_KEY`/`LMA_BILLING_ENABLED`.
- Fait : v2.0.0 catalogue des 20 machines ; v2.1.0 cours Digitakt II (9 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections ; pas encore de commandes photo, défis ni ateliers). Tests `DigitaktIIContentTest`.
- v2.2.0 cours DrumBrute Impact (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `DrumBruteImpactContentTest`.
- v2.3.0 cours MiniBrute 2S (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `MiniBrute2SContentTest`.
- v2.4.0 cours Octatrack MKII (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `OctatrackMkIIContentTest`.
- v2.5.0 cours Moog DFAM (6 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `DFAMContentTest`.
- v2.6.0 cours Sequential Take 5 (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `Take5ContentTest`.
- v2.7.0 cours Synthstrom Deluge (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `DelugeContentTest`.
- v2.8.0 cours Roland SP-404MKII (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `SP404MkIIContentTest`.
- 28/11/2026 : reçus TR-8S, TD-3, Hydrasynth, OP-1 field (purgés de GitHub après accord) ; Pyramid refusé (non officiel, pas MK3).
- v2.9.0 cours Roland TR-8S (6 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `TR8SContentTest`.
- v2.10.0 cours Behringer TD-3 (5 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `TD3ContentTest`.
- v2.11.0 cours ASM Hydrasynth Desktop (7 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `HydrasynthContentTest`.
- v2.12.0 cours Teenage Engineering OP-1 field (5 modules × 3 leçons `VERIFIED`, 4 q./leçon, fiche 4 sections). Tests `OP1FieldContentTest`.
- Tous les manuels reçus ont leur cours (14 machines).
- v2.13.0 `DerivedExtras` : pour les 12 cours récents, commandes photo = commandes de la fiche (avec `ManualRef`), défis par style (v2.15.0) = 1 défi par style (hardtek, tribe, acidcore, mentalcore) et par machine, ids `<préfixe>defi-<style>` : mini-morceau de 2 min enchaînant 3 exercices vérifiés de modules différents (ceux qui citent le style, puis modules conseillés par `MachineStyles`, puis fin de parcours). Rien de nouveau inventé. Tests `DerivedExtrasTest`. Script émulateur `scripts/screenshots.sh courses` (12 machines : catalogue, fiche, module 1, leçon 1, quiz, défis, photo, plantages logcat) ; workflow `screenshots.yml` `script_mode=courses` (≈ 75 min, délai 100 min, rebase avant push des captures). 29/11/2026 : run 46262141318 vert, 110 captures, aucun plantage.
- v2.13.1 : source des commandes de leçon affichée avec le nom exact du manuel (plus de minuscules forcées).
- v2.14.0 `MachineStyles` : 4 à 8 styles par machine (105 conseils pour les 14 cours + styles généraux pour les 6 machines en attente), chacun avec rôle de la machine et modules du parcours à travailler (aucune fonction nouvelle ; tempos indicatifs). Section « Styles possibles » sur la fiche, styles listés dans le catalogue. Tests `MachineStylesTest` (modules cités existants).
- v2.15.0 : défis refaits (4 par machine, un par style) pour les 12 cours récents. Les validations des anciens défis `<leçon>-defi` (v2.13–2.14) ne sont pas reprises.
- v2.16.0 : `MusicStyle` étendu à 17 styles (hardtek, tribe, acidcore, mentalcore, tribecore, techno, acid techno, industriel, house, électro, breakbeat, drum & bass, hip-hop/lo-fi, trance, ambient, expérimental, free party ; `citedIn`, `fromName`). `DerivedExtras.complete` ajoute aux 14 machines avec cours (Electribe et Circuit Tracks compris) un défi pour chaque style de `MachineStyles` + les 4 styles de base non encore couverts. Filtres de l'écran Défis limités aux styles présents.
- v2.17.0 : défis détaillés par machine — titre « <style> sur <machine> », chaque partie liste les commandes de la leçon (manuel + page), ses réglages, l'exercice et l'indication de style, puis le conseil `MachineStyles` du style ; affichage en retrait dans l'écran Défis. Toujours dérivé du contenu vérifié.
- v2.18.0 Forum communautaire : backend `src/forum` (`moderation.mjs` filtre insultes/liens/e-mails/téléphones, limites ; `store.mjs` mémoire ou Firestore REST via jeton du serveur de métadonnées, sans dépendance ; `forum.mjs` sujets par machine + style, réponses, signalement masqué à 3 appareils, empreinte salée de l'id d'installation ; `routes.mjs` `/v1/forum/topics`, `/topics/:id`, `/topics/:id/replies`, `/report`, admin `/admin/hidden` et `/admin/moderate` avec `X-LMA-Admin`). Variables Cloud Run : `FORUM_STORE=firestore`, `FORUM_ADMIN_KEY`, `FORUM_SALT` (défaut mémoire). App : `data/forum` (`HttpForumClient`, `ForumPrefsRepository` pseudo + charte), `domain/forum/ForumRules`, écrans `ui/screens/forum` (liste + filtres de style, nouveau sujet, fil, réponse, signaler), raccourci accueil. Textes légaux mis à jour. Mise en service Firestore et modération : `docs/FORUM.md`. Tests `forum.test.mjs`, `ForumRulesTest`.
- v2.19.0 Comptes : backend `src/db.mjs` (base de documents mémoire/Firestore, création atomique = unicité ; le forum l'utilise via `forumStoreOn`), `src/account` (`accounts.mjs` scrypt, pseudo unique `pseudoKey`, sessions 180 j par empreinte de jeton, blocage 8 échecs/15 min, code de réinitialisation 6 chiffres 15 min/5 essais, changement de mot de passe, suppression RGPD + forum anonymisé, progression `account_progress`) ; `mailer.mjs` Brevo (`BREVO_API_KEY` secret + `MAIL_FROM`, sinon « mot de passe oublié » 503) ; routes `/v1/account/{register,login,logout,me,password/forgot,password/reset,password/change,delete}`, `GET/PUT /v1/sync/progress` (Bearer). Forum : écrire/signaler exigent un compte, pseudo du compte imposé. App : `data/net/ApiHttp`, `RemoteAccountRepository` (DataStore `account` exclu des sauvegardes), `RemoteProgressSync` + `ProgressSyncManager` (fusion `domain/sync/ProgressMerge`, au démarrage, à la connexion, bouton), `domain/account/AccountRules`, écran `ui/screens/account` (connexion, inscription + charte, mot de passe oublié, changement, déconnexion, suppression), raccourci accueil, forum relié. Textes légaux mis à jour. Doc `docs/FORUM.md`. Tests `account.test.mjs`, `AccountSyncTest`.
- v2.20.0 Mode admin : rôle par `ADMIN_EMAILS` (serveur ; `admin`/`banned` dans le compte). Backend `src/admin/settings.mjs` (`config/app` : annonce, `forumMode` open/readonly/closed, limites, mots interdits ; cache 30 s ; `GET /v1/config` public), `src/admin/routes.mjs` (`/v1/admin/stats|settings|flagged|moderate|users|users/ban`), forum : épingler/verrouiller, file `flagged` (dès 1 signalement), actions delete/restore/dismiss/pin/unpin/lock/unlock, admin exempté des limites et du mode lecture seule, compte suspendu = 403 en écriture ; `db.count` (agrégation Firestore). App : `data/admin/AdminClient`, écran `ui/screens/admin` (tableau de bord, réglages, modération, utilisateurs), annonce sur l'accueil (`CommunityViewModel`), raccourci Administration + bouton « Mode admin », actions admin dans le fil du forum, badges Épinglé/Verrouillé. Doc `docs/FORUM.md`. Tests `admin.test.mjs`.
- v2.21.0 App de bureau Windows/macOS/Linux : build Gradle autonome `desktop/` (Compose Multiplatform 1.8.0, Kotlin 2.1.20, `./gradlew -p desktop packageDistributionForCurrentOS`) qui compile les sources Kotlin pures de `app/` (contenu, règles, dépôts, clients réseau, thème et composants) ; shim `androidx.datastore` minimal + `DesktopFileStore` (JSON atomique dans le dossier de données utilisateur : %APPDATA%, ~/Library/Application Support, ~/.local/share). UI bureau (barre latérale) : accueil + annonce, catalogue, parcours, modules, leçons (étapes cochables, exercice), quiz (leçon, final, révision), défis, glossaire, fiche + styles, paramètres, textes légaux, assistant, forum, compte + synchro, admin. Pas d'audio ni photo ni Premium. Workflow `desktop.yml` (msi, dmg Apple Silicon + Intel, deb ; vérif. secrets) ; `release.yml` le lance avec publish=true. Miroir Maven du conteneur incomplet : compiler via GitHub Actions. Installation : README.
- v2.22.0 Lives partagés + PC complet. Backend `src/lives` (`blob.mjs` mémoire ou Cloud Storage via API JSON + jeton métadonnées, `sniffAudio`, `parseRange` ; `lives.mjs` publication 25 Mo, liste récents/plus likés/par machine, like unique `live_likes`, commentaires, signalement, suppression auteur/admin, modération `live`/`live_comment`, `removeAccountContent` à la suppression du compte ; `routes.mjs` `/v1/lives…`, upload brut 6/h/IP) ; réglages `livesMode`, `livesPerDay`. Variable `LIVES_BUCKET` (doc `docs/FORUM.md`). Partagé : `data/lives/LivesClient` + `LiveRules`, `ApiHttp.upload`. Android : `ui/screens/lives` (liste, publier via sélecteur, lecteur MediaPlayer en continu, likes, commentaires, signaler, supprimer), raccourci accueil. PC : `ExtraScreens.kt` (lives avec lecture dans le lecteur du système, analyse audio WAV/AIFF + micro `DesktopAudio` Java Sound, exercices, progression, ateliers, photo + repérage + entraînement, confidentialité), Info.plist micro macOS ; admin lives. Textes légaux mis à jour. Tests `lives.test.mjs`.
- v2.23.0 Cours Ableton Live 12 (9 modules × 3 leçons `VERIFIED`, 4 q./leçon, tout à la souris : prise en main, rythmique, créer ses samples, mélodie/basse/outils MIDI, sound design et Racks, effets et automation, arrangement, mixage/sidechain/export, jeu en live) ; fiche 4 sections ; `MachineStyles` 8 styles ; catégorie `MachineCategory.SOFTWARE` (icône Computer, sans repérage photo dans `DerivedExtras`). Catalogue : 21 entrées. Tests `AbletonLive12ContentTest`, `CatalogTest`, `DerivedExtrasTest` adaptés.
- v2.24.0 Cours Ableton Live 11 (9 modules × 3 leçons `VERIFIED`, même parcours que Live 12 vérifié page par page dans le manuel Live 11 : Préférences/Look | Feel, piste Master, onglet Audio, Wavetable au lieu de Drift, mode Scale + Arpeggiator, éditeur de probabilités au lieu des outils MIDI, Auto Filter 5 types, points d'automation par double-clic, Diviser/Consolider sans raccourci). Catalogue : 22 entrées. Tests `AbletonLive11ContentTest`.
- v3.0.0 (ex-2.25.0) Défis uniques par machine : `StyleProfiles` (17 styles : tempo indicatif, mots-clés, structure, contrainte — repères musicaux, aucune fonction machine) ; `DerivedExtras.challenges` classe les leçons par pertinence (style cité 12, module conseillé 6, mots-clés 2) et interdit qu'une combinaison de leçons serve à deux styles d'une même machine (remplacement de la partie la moins pertinente, puis leçons les moins utilisées) ; objectif = rôle de la machine dans le style + tempo + contrainte ; étapes = structure puis parties. Ids inchangés (validations conservées). Test `defis uniques et personnalises par machine`.
- Manuels manquants (6) : MPC One+, 0-Coast, SEQTRAK, Tracker+, Pyramid MK3 (manuel officiel), T-1.

## Prochaine tâche
Attendre les manuels manquants (cours même format que la Digitakt II). En attendant : ateliers guidés pour les cours récents, retours Circuit Tracks, Electribe 7.1/7.2, texte Photo (« Write »).

## Règles de travail
- Aucune fonction inventée : toute info machine cite sa `ManualRef` ; `VERIFIED` seulement si vérifié.
- Compilation locale impossible : pousser et vérifier GitHub Actions.
- Branche unique `ccr-da6a4977-k0rjt6`, pas de PR.
- Incrémenter `versionCode`/`versionName` à chaque version.
- Français, concis ; mettre ce fichier à jour en fin de tâche.
