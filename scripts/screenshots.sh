#!/usr/bin/env bash
# Parcourt les écrans de l'app dans l'émulateur et enregistre une capture de chacun.
# Utilisé par .github/workflows/screenshots.yml (émulateur déjà démarré, APK déjà installé).
set -u
OUT="docs/screenshots"
PKG="com.livemachine.academy"
mkdir -p "$OUT"
FAILED=0

shot() {
  sleep 2
  adb exec-out screencap -p > "$OUT/$1.png"
  echo "capture : $1"
}

# Affiche les coordonnées du centre du premier élément dont le texte contient $1 (vide sinon).
coords_of() {
  # La lecture de l'écran échoue parfois (« could not get idle state ») : on réessaie.
  local out
  for _ in 1 2 3; do
    adb shell rm -f /sdcard/ui.xml >/dev/null 2>&1
    out=$(adb shell uiautomator dump /sdcard/ui.xml 2>&1)
    echo "$out" | grep -q "dumped" && break
    echo "$(date +%T) dump : $out" >> "$OUT/diagnostic.txt"
    sleep 2
  done
  rm -f /tmp/ui.xml
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  python3 - "$1" "${2:-}" <<'PY2'
import re, sys, xml.etree.ElementTree as ET
target = sys.argv[1]
exact = sys.argv[2] == "exact"
try:
    root = ET.parse('/tmp/ui.xml').getroot()
except Exception:
    sys.exit(0)
for n in root.iter('node'):
    text, desc = n.get('text') or '', n.get('content-desc') or ''
    if (text == target or desc == target) if exact else (target in text or target in desc):
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY2
}

# Ferme les dialogues système « … isn't responding » (fréquents juste après le démarrage de l'émulateur).
dismiss_system_dialogs() {
  if [ -n "$(coords_of "isn't responding")" ]; then
    grep -o 'text="[^"]*responding[^"]*"' /tmp/ui.xml | head -1 >> "$OUT/diagnostic.txt"
    local wait; wait=$(coords_of "Wait")
    [ -n "$wait" ] && adb shell input tap $wait && echo "Dialogue système fermé" && sleep 2
  fi
}

# Touche l'élément dont le texte est exactement $1 (onglets de la barre du bas).
tap_tab() {
  local coords=""
  for _ in 1 2 3 4 5; do
    dismiss_system_dialogs
    coords=$(coords_of "$1" exact)
    if [ -n "$coords" ]; then adb shell input tap $coords; sleep 2; return 0; fi
    sleep 2
  done
  echo "ONGLET INTROUVABLE : $1"; adb exec-out screencap -p > "$OUT/echec-$(date +%H%M%S).png"; { echo "$(date +%T) introuvable"; grep -o 'text="[^"]*"' /tmp/ui.xml | head -15; } >> "$OUT/diagnostic.txt"; FAILED=1; return 1
}

# Touche le premier élément dont le texte (ou la description) contient $1.
tap_text() {
  local text="$1" coords=""
  for _ in 1 2 3 4 5; do
    dismiss_system_dialogs
    coords=$(coords_of "$text")
    if [ -n "$coords" ]; then
      adb shell input tap $coords
      sleep 2
      return 0
    fi
    sleep 2
  done
  echo "ÉLÉMENT INTROUVABLE : $text"; adb exec-out screencap -p > "$OUT/echec-$(date +%H%M%S).png"
  FAILED=1
  return 1
}

# Fait défiler jusqu'à voir $1, puis le touche.
scroll_to_and_tap() {
  scroll_to "$1" && tap_text "$1"
}

swipe_up() {
  local size w h
  size=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1)
  w=${size%x*}; h=${size#*x}
  adb shell input swipe $((w / 2)) $((h * 3 / 4)) $((w / 2)) $((h / 4)) 400
  sleep 1
}

back() { adb shell input keyevent KEYCODE_BACK; sleep 2; }

# Relance l'app depuis l'accueil (la progression, stockée sur l'appareil, est conservée)
# et attend qu'elle soit au premier plan.
restart() {
  adb shell am start -S -W -n "$PKG/.MainActivity" >/dev/null
  for _ in $(seq 1 20); do
    adb shell dumpsys activity activities | grep -q "mResumedActivity.*$PKG" && break
    sleep 1
  done
  sleep 4
  dismiss_system_dialogs
}

# Diagnostic : activité au premier plan et plantages éventuels.
diagnose() {
  mkdir -p "$OUT"
  { echo "== $1"; adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity"; adb logcat -d -b crash | tail -40; } >> "$OUT/diagnostic.txt"
}

scroll_to() {
  for _ in $(seq 1 12); do
    dismiss_system_dialogs
    [ -n "$(coords_of "$1")" ] && return 0
    swipe_up
  done
  echo "ÉLÉMENT INTROUVABLE APRÈS DÉFILEMENT : $1"; adb exec-out screencap -p > "$OUT/echec-$(date +%H%M%S).png"; { echo "$(date +%T) introuvable"; grep -o 'text="[^"]*"' /tmp/ui.xml | head -15; } >> "$OUT/diagnostic.txt"; FAILED=1; return 1
}

# --- Test des cours de toutes les machines : catalogue, fiche, module 1, leçon 1, quiz ---
# Les plantages sont lus dans le tampon « crash » de logcat après chaque machine.
check_crash() {
  # Seuls les plantages de NOTRE appli comptent (les applis système de l'émulateur plantent parfois).
  local c; c=$(adb logcat -d -b crash | grep -A40 "Process: $PKG\|>>> $PKG <<<" || true)
  if [ -n "$c" ]; then echo "PLANTAGE : $1"; { echo "== plantage : $1"; echo "$c" | tail -40; } >> "$OUT/diagnostic.txt"; FAILED=1; fi
  adb logcat -b crash -c
}
test_course() {
  local name="$1" slug="$2" module="$3" lesson="$4"
  restart
  tap_text "Changer de machine" && scroll_to_and_tap "$name" || return 1
  shot "m-$slug-1-accueil"
  tap_tab "Machine" && shot "m-$slug-2-fiche"
  swipe_up; shot "m-$slug-3-fiche-suite"
  restart
  tap_tab "Parcours" && shot "m-$slug-4-parcours"
  tap_text "$module" && shot "m-$slug-5-module"
  tap_text "$lesson" && shot "m-$slug-6-lecon"
  scroll_to_and_tap "Lancer le quiz" && shot "m-$slug-7-quiz"
  restart
  scroll_to_and_tap "Défis par style" && shot "m-$slug-8-defis"
  restart
  scroll_to_and_tap "La machine" && scroll_to_and_tap "Identifier les commandes" && shot "m-$slug-9-photo"
  check_crash "$name"
}
run_courses() {
  adb logcat -b crash -c
  test_course "Digitakt II" digitakt "Prise en main" "La façade et les connexions"
  test_course "DrumBrute Impact" drumbrute "Prise en main" "Façade, sorties et alimentation"
  test_course "MiniBrute 2S" minibrute "Prise en main" "Brancher, préchauffer, accorder"
  test_course "Octatrack MKII" octatrack "Prise en main" "Façade, prises et carte Compact Flash"
  test_course "DFAM" dfam "Prise en main" "Brancher et laisser chauffer"
  test_course "Take 5" take5 "Prise en main" "Brancher, allumer, calibrer"
  test_course "Deluge" deluge "Prise en main" "Alimentation, carte SD et sorties"
  test_course "SP-404MKII" sp404 "Prise en main" "Brancher, alimenter, allumer"
  test_course "TR-8S" tr8s "Prise en main" "Brancher et allumer"
  test_course "TD-3" td3 "Prise en main" "Brancher, allumer, laisser chauffer"
  test_course "Hydrasynth Desktop" hydrasynth "Prise en main" "Brancher l'Hydrasynth"
  test_course "OP-1 field" op1field "Prise en main" "Façade, charge et mise en marche"
  restart
  tap_text "Changer de machine" && scroll_to_and_tap "MPC One+" && shot m-zz-machine-en-attente
  tap_tab "Machine" && shot m-zz-fiche-en-attente
  restart
  tap_text "Changer de machine" && tap_text "Electribe Sampler 2"
  check_crash "retour Electribe"
}
# --- Parcours communauté contre le serveur de RECETTE local (aucune donnée créée en production) ---
# Le serveur tourne sur la machine hôte (10.0.2.2 vu de l'émulateur, localhost vu du script).
API="http://localhost:8080"
expect_text() {
  if scroll_to "$1"; then echo "OK : « $1 » affiché"; else echo "ÉCHEC : « $1 » absent"; FAILED=1; fi
}
hide_keyboard() { adb shell dumpsys input_method | grep -q "mInputShown=true" && adb shell input keyevent KEYCODE_BACK; sleep 1; }
type_into() { tap_text "$1" && adb shell input text "$(printf '%s' "$2" | sed 's/ /%s/g')" && sleep 1; hide_keyboard; }
api_json() { curl -s -X "$1" "$API$2" -H 'content-type: application/json' -H 'x-lma-install: 22222222-2222-4222-8222-222222222222' ${3:+-H "authorization: Bearer $3"} ${4:+--data "$4"}; }
run_community() {
  adb logcat -b crash -c
  curl -sf "$API/health" || { echo "SERVEUR DE RECETTE INJOIGNABLE"; exit 1; }
  # Une deuxième personne (créée par l'API) publie un sujet et un live : servira aux likes, réponses et signalements.
  B=$(api_json POST /v1/account/register "" '{"email":"bea@recette.test","password":"recette123","pseudo":"Bea"}' | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')
  api_json POST /v1/forum/topics "$B" '{"machineId":"electribe-sampler","title":"Sujet de Bea","body":"Quel tempo pour un premier live ?","pseudo":"Bea"}' >/dev/null
  # Vrai fichier audio (WAV, 3 s de La 440 Hz) pour tester l'écoute.
  python3 -c "
import math, struct, wave
w = wave.open('/tmp/live.wav', 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(22050)
w.writeframes(b''.join(struct.pack('<h', int(8000 * math.sin(2 * math.pi * 440 * i / 22050))) for i in range(22050 * 3)))
w.close()"
  curl -s -X POST "$API/v1/lives?title=Live%20de%20Bea&machineId=electribe-sampler" -H "authorization: Bearer $B" -H 'content-type: application/octet-stream' --data-binary @/tmp/live.wav >/dev/null

  # 1. Inscription
  restart
  scroll_to_and_tap "Mon compte" && shot c01-compte
  tap_text "Créer un compte"
  type_into "E-mail" "ana@recette.test"
  type_into "Pseudo public" "Ana"
  type_into "Mot de passe (8" "recette123"
  type_into "Confirme le mot de passe" "recette123"
  scroll_to_and_tap "J'accepte la charte" && scroll_to_and_tap "Créer mon compte"
  sleep 3; shot c02-inscrit
  expect_text "Se déconnecter"
  scroll_to_and_tap "Synchroniser maintenant"; sleep 3; shot c03-synchro
  check_crash "compte"

  # 2. Forum : nouveau sujet, réponse, signalement
  restart
  scroll_to_and_tap "Forum" && shot c04-forum
  [ -n "$(coords_of "J'accepte la charte" exact)" ] && tap_text "J'accepte la charte"
  tap_text "Nouveau sujet"
  type_into "Titre" "Premier pattern hardtek"
  type_into "Message" "Je cherche des conseils pour mon kick."
  tap_text "Publier"; sleep 3; shot c05-sujet-publie
  expect_text "Premier pattern hardtek"
  tap_text "Répondre en tant que"; adb shell input text "Merci%sa%stous"; sleep 1; hide_keyboard; tap_text "Envoyer"; sleep 3; shot c06-reponse
  expect_text "Merci a tous"
  back
  expect_text "Sujet de Bea"
  scroll_to_and_tap "Sujet de Bea" && shot c07-sujet-autre
  tap_text "Signaler" && tap_text "Confirmer le signalement"; sleep 2; shot c08-signalement
  reports=$(api_json GET /v1/forum/topics?machineId=electribe-sampler "" | python3 -c 'import json,sys; t=[x for x in json.load(sys.stdin).get("topics",[]) if x["title"]=="Sujet de Bea"]; print(t[0].get("reportCount", t[0].get("reports","?")) if t else "absent")')
  echo "INFO : sujet de Bea après signalement : $reports"
  check_crash "forum"

  # 3. Lives : liste, écoute, like, commentaire, concours
  restart
  scroll_to_and_tap "Lives de la communauté" && shot c09-lives
  tap_text "Live de Bea" && sleep 2 && shot c10-live
  tap_text "J'aime"; sleep 2
  tap_text "Écouter"; sleep 4; shot c11-ecoute
  tap_text "Ton commentaire"; adb shell input text "Bravo%spour%sle%sgroove"; sleep 1; hide_keyboard; tap_text "Envoyer"; sleep 3; shot c12-commentaire
  expect_text "Bravo pour le groove"
  likes=$(api_json GET /v1/lives "" | python3 -c 'import json,sys; print([l["likeCount"] for l in json.load(sys.stdin)["lives"] if l["title"]=="Live de Bea"][0])')
  [ "$likes" = "1" ] && echo "OK : like enregistré côté serveur" || { echo "ÉCHEC : like non enregistré ($likes)"; FAILED=1; }
  back
  tap_text "Concours du mois" && sleep 3 && shot c13-concours
  expect_text "Lots : 12 mois de Premium"
  check_crash "lives"

  # 4. Assistant IA (fournisseur de recette)
  restart
  scroll_to_and_tap "Assistant IA" && shot c14-assistant
  tap_text "Pose ta question"; adb shell input text "Comment%sregler%sle%stempo"; sleep 1; hide_keyboard; tap_text "Envoyer"; sleep 5; shot c15-assistant-reponse
  expect_text "Réponse de recette"
  check_crash "assistant"

  # 5. Analyse audio : micro refusé, puis accepté
  restart
  scroll_to_and_tap "Analyse audio IA" && shot c16-audio
  tap_text "Enregistrer"; sleep 2; shot c17-permission-micro
  for t in "Don’t allow" "Don't allow" "Ne pas autoriser"; do [ -n "$(coords_of "$t")" ] && tap_text "$t" && break; done
  sleep 2; shot c18-micro-refuse
  expect_text "Micro refusé"
  adb shell pm grant "$PKG" android.permission.RECORD_AUDIO
  tap_text "Enregistrer"; sleep 7; tap_text "Arrêter"; sleep 2; shot c19-extrait
  if scroll_to "J'accepte d'envoyer"; then
    tap_text "J'accepte d'envoyer"; scroll_to_and_tap "Envoyer pour analyse"; sleep 10; shot c20-analyse
  else echo "INFO : pas d'extrait (micro de l'émulateur muet ou absent)"; shot c20-analyse-sans-extrait; fi
  check_crash "audio"

  # 6. Hors ligne : les cours restent disponibles, le forum affiche une erreur claire
  adb shell cmd connectivity airplane-mode enable; sleep 3
  restart
  tap_tab "Parcours" && shot c21-hors-ligne-parcours
  restart
  scroll_to_and_tap "Forum"; sleep 4; shot c22-hors-ligne-forum
  adb shell cmd connectivity airplane-mode disable; sleep 5
  check_crash "hors ligne"

  # 7. Déconnexion, reconnexion, suppression du compte
  restart
  scroll_to_and_tap "Mon compte"
  scroll_to_and_tap "Se déconnecter"; sleep 2; shot c23-deconnecte
  type_into "E-mail" "ana@recette.test"; type_into "Mot de passe" "recette123"
  tap_text "Se connecter"; sleep 3; shot c24-reconnecte
  expect_text "Se déconnecter"
  code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/v1/account/login" -H 'content-type: application/json' --data '{"email":"ana@recette.test","password":"recette123"}')
  [ "$code" = "200" ] && echo "OK : le compte existe avant suppression" || { echo "ÉCHEC : compte introuvable avant suppression ($code)"; FAILED=1; }
  scroll_to_and_tap "Supprimer mon compte"
  type_into "Mot de passe" "recette123"
  scroll_to_and_tap "Supprimer mon compte"; sleep 3; shot c25-supprime
  code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/v1/account/login" -H 'content-type: application/json' --data '{"email":"ana@recette.test","password":"recette123"}')
  [ "$code" = "401" ] && echo "OK : compte bien supprimé côté serveur" || { echo "ÉCHEC : connexion encore possible ($code)"; FAILED=1; }
  check_crash "suppression"

  # 8. Petit et grand écran, grande police système
  for conf in "720x1280 320 compact" "1440x3120 560 grand"; do
    set -- $conf
    adb shell wm size "$1"; adb shell wm density "$2"; sleep 3
    restart; shot "c26-$3-accueil"
    tap_tab "Parcours" && shot "c27-$3-parcours"
    tap_text "Interface et navigation" && tap_text "Vue d'ensemble de la façade" && shot "c28-$3-lecon"
    scroll_to_and_tap "Lancer le quiz" && shot "c29-$3-quiz"
    check_crash "écran $3"
  done
  adb shell settings put system font_scale 1.3; restart; shot c30-police-systeme-130
  adb shell settings put system font_scale 1.0; adb shell wm size reset; adb shell wm density reset
  check_crash "fin"
}
if [ "${1:-}" = "community" ]; then
  run_community
  ls -1 "$OUT"
  exit $FAILED
fi

if [ "${1:-}" = "courses" ]; then
  run_courses
  ls -1 "$OUT"
  exit $FAILED
fi

# --- Diagnostic rapide : contenu complet de l'écran Parcours ---
if [ "${1:-}" = "smoke" ]; then
  restart
  shot s1-accueil
  tap_tab "Parcours"
  shot s2-parcours
  coords_of "rien" >/dev/null
  { echo "== smoke : écran Parcours, tous les noeuds"; grep -o '<node [^>]*>' /tmp/ui.xml | grep -o 'text="[^"]*"\|content-desc="[^"]*"\|clickable="true"\|bounds="[^"]*"' | paste -sd' ' | sed 's/bounds=/\n/g'; } >> "$OUT/diagnostic.txt"
  tap_text "Interface et navigation" && shot s3-module-1
  exit 0
fi

# --- Test de mise à jour : progression créée dans l'ancienne version ---
if [ "${1:-}" = "seed" ]; then
  restart
  shot 00-ancienne-version-demarrage
  diagnose "ancienne version au démarrage"
  tap_tab "Parcours" && tap_text "Interface et navigation" && tap_text "Vue d'ensemble de la façade"
  scroll_to_and_tap "Machine éteinte devant toi"
  scroll_to_and_tap "J'ai réussi l'exercice"
  scroll_to_and_tap "J'ai fait la leçon sur ma machine"
  scroll_to_and_tap "Lancer le quiz"
  tap_text "Régler le volume du casque" && tap_text "Valider"
  restart
  tap_tab "Progrès" && shot 00a-progression-avant-mise-a-jour
  exit $FAILED
fi
if [ "${1:-}" = "verify-upgrade" ]; then
  restart
  diagnose "nouvelle version après mise à jour"
  tap_tab "Progrès" && shot 00b-progression-apres-mise-a-jour
  for attendu in "1/54" "Réviser mes erreurs (1)"; do
    if [ -z "$(coords_of "$attendu")" ]; then echo "PROGRESSION PERDUE : « $attendu » absent"; FAILED=1; else echo "OK après mise à jour : $attendu"; fi
  done
  exit $FAILED
fi

restart
shot 01-accueil
tap_tab "Parcours" && shot 02-parcours-verrous

# Leçon : étape cochée, exercice validé, quiz avec une erreur volontaire
tap_text "Interface et navigation" && shot 03-module-1
tap_text "Vue d'ensemble de la façade" && shot 04-lecon
scroll_to_and_tap "Machine éteinte devant toi" && shot 05-etape-cochee
scroll_to_and_tap "J'ai réussi l'exercice" && shot 06-exercice-valide
scroll_to_and_tap "Lancer le quiz" && shot 07-quiz
tap_text "Régler le volume du casque" && tap_text "Valider" && shot 08-quiz-erreur

# Quiz final du module 1
restart
tap_tab "Parcours" && tap_text "Interface et navigation"
scroll_to "Lancer le quiz final" && shot 09-module-quiz-final
tap_text "Lancer le quiz final" && shot 10-quiz-final

# Révision des erreurs (la question ratée doit y être)
restart
shot 11-accueil-revision
tap_text "Réviser mes erreurs" && shot 12-revision

# Défis par style
restart
scroll_to_and_tap "Défis par style" && shot 13-defis

# Photo de la machine
restart
scroll_to_and_tap "Fiche de ton Electribe" && scroll_to_and_tap "Identifier les commandes" && shot 14-photo

# Progression
restart
tap_tab "Progrès" && shot 15-progression
swipe_up; shot 16-progression-suite
tap_text "Paramètres" && shot 17-parametres

# Autres écrans : glossaire (avec recherche), exercices, catalogue des modules
restart
tap_tab "Glossaire" && tap_text "Rechercher un terme" && adb shell input text "filtre" && sleep 2 && shot 18-glossaire-recherche
restart
scroll_to_and_tap "À faire sur la vraie machine" && shot 19-exercices
restart
tap_text "Accès direct à chaque module" && shot 20-modules

# Deuxième machine : Novation Circuit Tracks, puis retour à l'Electribe
restart
tap_text "Changer de machine" && shot 35-catalogue
tap_text "Circuit Tracks" && shot 23-accueil-circuit-tracks
tap_tab "Machine" && shot 24-fiche-circuit-tracks
tap_text "Commencer l'apprentissage" && shot 25-parcours-circuit-tracks
tap_text "Interface et navigation" && shot 27-module-circuit-tracks
tap_text "La façade et le principe des vues" && shot 28-lecon-circuit-tracks
scroll_to_and_tap "Repérer sur ma photo" && shot 29-photo-lecon-circuit-tracks
restart
scroll_to_and_tap "Ateliers et défis" && shot 30-ateliers-circuit-tracks
restart
scroll_to_and_tap "Assistant IA" && shot 31-assistant
restart
scroll_to_and_tap "Analyse audio IA" && shot 32-analyse-audio
restart
tap_tab "Progrès" && tap_text "Paramètres" && scroll_to_and_tap "Gratuit ou Premium, abonnement" && shot 33-premium
restart
tap_tab "Progrès" && tap_text "Paramètres" && scroll_to_and_tap "Confidentialité et mes données" && shot 34-confidentialite
restart
tap_text "Changer de machine" && scroll_to_and_tap "MPC One+" && shot 36-accueil-machine-en-attente
tap_tab "Machine" && shot 37-fiche-machine-en-attente
restart
tap_text "Changer de machine" && tap_text "Electribe Sampler 2" && shot 26-retour-electribe

# Taille de texte « Très grande »
restart
tap_tab "Progrès" && tap_text "Paramètres" && tap_text "Très grande"
restart
shot 21-texte-xl-accueil
tap_text "Continuer" && shot 22-texte-xl-lecon

ls -1 "$OUT"
exit $FAILED
