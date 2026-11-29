package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule

/** Ableton Live 11 — modules 4 à 6 : mélodie et basse, sound design, effets et automation. */
internal object AbletonLive11ModulesB {

    private val DESSIN = abl11("10.2 L'éditeur de notes MIDI (mode Dessin, pré-écoute)", "205–206")
    private val WT = abl11("26.10 Wavetable", "683–684")
    private val WT_OSC = abl11("26.10.2 Oscillateurs ; 26.10.3 Sous-oscillateur", "684–687")
    private val WT_FILTRE = abl11("26.10.4 Filtres", "687–688")
    private val WT_ENV = abl11("26.10.6 Onglet Mod Sources : enveloppes", "691–692")
    private val GAMME = abl11("10.4.2 Gammes, repli et bouclage", "210–211")
    private val ARPEGE = abl11("25.1 Arpeggiator ; 25.1.1–25.1.2", "555–559")
    private val CHANCE = abl11("10.4.9 Édition des probabilités", "222–223")
    private val RACKS = abl11("20.1 Présentation des Racks", "356–357")
    private val CREER_RACK = abl11("20.2 Création de Racks", "357–358")
    private val CHAINES = abl11("20.4 Liste des chaînes", "361–362")
    private val MACROS = abl11("20.7 Emploi des macro-commandes ; 20.7.1 Mode d'affectation", "371–373")
    private val PERIPH = abl11("19.1 Emploi des périphériques de Live", "333–334")
    private val AUTO_FILTER = abl11("24.2 Auto Filter", "422–423")
    private val RETOURS = abl11("16.4 Pistes de retour et piste Master", "299–300")
    private val AUTOMATION = abl11("21.1 Enregistrement d'automation en écran Arrangement", "379–380")
    private val AUTO_SESSION = abl11("21.2 Enregistrement d'automation en écran Session", "380–382")
    private val AUTO_DESSIN = abl11("21.4 Désactiver temporairement l'automation ; 21.5 Dessin et édition de l'automation", "383–388")
    private val ENV_CLIP = abl11("22.1 L'éditeur d'enveloppes de clips", "395–396")

    // ---------------------------------------------------------------------
    // Module 4 — Mélodie, basse et idées
    // ---------------------------------------------------------------------
    private const val M4 = "abl11-m4"

    private val m4l1 = ctLesson(
        M4, 1, "Une basse avec Wavetable", listOf(WT, WT_OSC, WT_FILTRE, DESSIN), 20,
        objective = "Charger Wavetable sur une piste MIDI et dessiner une ligne de basse qui tient sous le kick.",
        explanation = "Wavetable (édition Suite de Live 11) combine deux oscillateurs à tables d'ondes, un sous-oscillateur, deux filtres " +
            "et une section de modulation. Pour chaque oscillateur, deux sélecteurs choisissent une catégorie puis une table d'ondes ; le " +
            "curseur Position de l'onde se déplace dans la table. Le sous-oscillateur renforce le grave. Les filtres proposent passe-bas, " +
            "passe-haut, passe-bande, coupe-bande et Morph, avec une pente de 12 ou 24 dB. La ligne se dessine comme un rythme : mode Dessin " +
            "et pré-écoute de l'éditeur MIDI.",
        controls = listOf(
            cmd("Sélecteurs de catégorie et de table d'ondes", "Choix du son de base de chaque oscillateur.", WT_OSC),
            cmd("Position de l'onde", "Déplacement dans la table d'ondes.", WT_OSC),
            cmd("Sous-oscillateur (Sub)", "Renfort grave, accordé sur la note jouée.", WT_OSC),
            cmd("Filtres : type, pente 12 / 24 dB", "Passe-bas pour arrondir la basse.", WT_FILTRE),
        ),
        steps = listOf(
            "Glisse Wavetable du navigateur sur une nouvelle piste MIDI.",
            "Choisis une table d'ondes simple et active le sous-oscillateur.",
            "Crée un clip et dessine une basse sur les contretemps du kick (entre les kicks).",
            "Règle le filtre en passe-bas, pente 24 dB, et ferme-le jusqu'à ce que la basse soit ronde.",
        ),
        expected = "Une basse qui joue entre les kicks sans les masquer.",
        exerciseTitle = "Rolling bass",
        exercise = listOf(
            "Dessine 3 notes par temps entre les kicks (basse roulante hardtek).",
            "Compare les pentes 12 et 24 dB du filtre et garde celle qui colle à ton kick.",
        ),
        success = "Kick et basse s'entendent tous les deux distinctement.",
        mistakes = listOf(
            "Mettre la basse sur le kick : les deux se masquent.",
            "Chercher Wavetable dans Live 11 Intro, Lite ou Standard : il n'y est pas.",
        ),
        quiz = listOf(
            qz("Dans quelles éditions de Live 11 trouve-t-on Wavetable ?", listOf("Suite", "Intro et Lite", "Toutes"), 0,
                "Wavetable n'est pas disponible dans les éditions Intro, Lite et Standard.", WT),
            qz("Combien d'oscillateurs à tables d'ondes ?", listOf("Un", "Deux", "Quatre"), 1,
                "Wavetable combine deux oscillateurs à base de tables d'ondes.", WT),
            qz("Que règle Position de l'onde ?", listOf("La position dans la table d'ondes", "Le volume", "Le tempo"), 0,
                "On change la position dans la table d'ondes avec le curseur Position de l'onde.", WT_OSC),
            qz("Quelles pentes de filtre ?", listOf("12 ou 24 dB", "6 dB seulement", "48 dB"), 0,
                "La pente de chaque filtre peut être choisie entre 12 et 24 dB.", WT_FILTRE),
        ),
        style = "Hardtek : basse roulante entre les kicks, filtre assez fermé.",
    )

    private val m4l2 = ctLesson(
        M4, 2, "Rester dans la gamme et arpéger", listOf(GAMME, ARPEGE), 20,
        objective = "Ne plus jouer de fausse note grâce au mode Scale, puis arpéger des accords.",
        explanation = "Le bouton Scale du panneau Clip active le mode Scale : les sélecteurs Tonique et Type de gamme choisissent la gamme, " +
            "et les lignes des notes de cette gamme sont surlignées dans l'éditeur (touche K pour activer/désactiver le surlignage). Le " +
            "bouton Scale à droite de Fold n'affiche que les lignes de la gamme. L'Arpeggiator joue les notes d'un accord à la suite : " +
            "Style choisit le pattern, Rate la vitesse, Gate la longueur des notes ; la section Transpose, avec Distance et Steps, transpose " +
            "le motif plusieurs fois.",
        controls = listOf(
            cmd("Bouton Scale, Tonique, Type de gamme", "Gamme du clip, notes surlignées.", GAMME),
            cmd("Fold + Scale", "N'afficher que les lignes de la gamme.", GAMME),
            cmd("Arpeggiator : Style, Rate, Gate", "Pattern, vitesse, longueur des notes.", ARPEGE),
            cmd("Arpeggiator : Transpose, Distance, Steps", "Transposer le motif.", ARPEGE),
        ),
        steps = listOf(
            "Sélectionne ton clip de basse, active Scale dans le panneau Clip et choisis une tonique et une gamme mineure.",
            "Active Fold puis Scale : seules les lignes de la gamme restent visibles.",
            "Crée une piste avec un synthé, glisse un Arpeggiator avant lui et dessine des accords tenus.",
            "Règle Rate à la double-croche et Gate à moins de 100 %, puis essaie plusieurs Styles.",
        ),
        expected = "Une basse et un arpège qui restent dans la même gamme.",
        exerciseTitle = "Arpège mental",
        exercise = listOf(
            "Fais un arpège rapide en mineur au-dessus de ton rythme.",
            "Avec Transpose, règle Distance et Steps pour faire monter le motif.",
        ),
        success = "L'arpège tourne en boucle sans fausse note.",
        mistakes = listOf(
            "Oublier que le surlignage aide à écrire mais ne corrige pas les notes déjà hors gamme.",
            "Gate trop long : les notes se chevauchent.",
        ),
        quiz = listOf(
            qz("Où active-t-on le mode Scale ?", listOf("Bouton Scale du panneau Clip", "Préférences Audio", "Navigateur"), 0,
                "Le mode Scale se commute avec le bouton Scale de l'onglet/panneau Clip.", GAMME),
            qz("Quelle touche active ou désactive le surlignage de la gamme ?", listOf("K", "B", "A"), 0,
                "Le surlignage peut être activé ou désactivé avec la touche K.", GAMME),
            qz("Que règle Gate dans l'Arpeggiator ?", listOf("La longueur des notes jouées", "Le tempo", "La gamme"), 0,
                "La commande Gate détermine la longueur des notes jouées.", ARPEGE),
            qz("Que règle Steps dans la section Transpose ?", listOf("Le nombre de transpositions de la séquence", "Le nombre de pistes", "La vélocité"), 0,
                "Steps choisit le nombre de transpositions de la séquence.", ARPEGE),
        ),
        style = "Mentalcore : arpèges rapides en mineur, Rate court.",
    )

    private val m4l3 = ctLesson(
        M4, 3, "Des variations avec les probabilités", listOf(CHANCE), 20,
        objective = "Rendre un pattern vivant : certaines notes ne jouent qu'une fois sur deux, ou rarement.",
        explanation = "L'éditeur de probabilité (ligne Chance, sous l'éditeur Velocity) fixe la probabilité qu'une note joue à chaque " +
            "lecture du clip, de 0 à 100 %. Il est masqué par défaut : on l'affiche avec son bouton à gauche. On tire le marqueur d'une note " +
            "vers le haut ou le bas, ou on tape une valeur puis Entrée. Le bouton Randomize donne des probabilités aléatoires aux notes " +
            "sélectionnées (ou à toutes), dans la plage réglée par le curseur Plage de randomisation.",
        controls = listOf(
            cmd("Ligne Chance (éditeur de probabilité)", "Probabilité de jeu de chaque note, 0 à 100 %.", CHANCE),
            cmd("Bouton d'affichage de la ligne Chance", "Elle est masquée par défaut.", CHANCE),
            cmd("Randomize + Plage de randomisation", "Probabilités aléatoires dans une plage.", CHANCE),
        ),
        steps = listOf(
            "Ouvre ton clip de percussions et affiche la ligne Chance avec son bouton.",
            "Laisse le kick à 100 % et baisse quelques charleys à 50 %.",
            "Sélectionne les ghost notes et clique sur Randomize avec une plage modérée.",
            "Écoute 8 boucles : le pattern change légèrement à chaque passage.",
        ),
        expected = "Un pattern qui varie tout seul sans perdre sa base.",
        exerciseTitle = "Machine à variations",
        exercise = listOf(
            "Crée une ligne de percussions tribe où un tiers des notes ont une probabilité entre 30 et 70 %.",
            "Garde le kick et le clap à 100 % pour tenir la transe.",
        ),
        success = "Le rythme reste dansant et ne se répète jamais tout à fait.",
        mistakes = listOf(
            "Baisser la probabilité du kick : la pulsation disparaît.",
            "Randomiser toutes les notes sans sélection : toutes sont touchées.",
        ),
        quiz = listOf(
            qz("Où règle-t-on la probabilité d'une note ?", listOf("Ligne Chance sous l'éditeur Velocity", "Préférences", "Navigateur"), 0,
                "L'éditeur de probabilité (Chance) est sous l'éditeur de dynamique.", CHANCE),
            qz("La ligne Chance est-elle visible par défaut ?", listOf("Non, on l'affiche avec son bouton", "Oui", "Seulement en Session"), 0,
                "Elle est masquée par défaut et s'affiche avec son bouton.", CHANCE),
            qz("Plage d'une probabilité ?", listOf("0 à 100 %", "1 à 16", "-100 à +100"), 0,
                "On modifie la probabilité de 0 à 100 %.", CHANCE),
            qz("Sans marqueur sélectionné, Randomize…", listOf("Randomise toutes les notes", "Ne fait rien", "Supprime le clip"), 0,
                "Si aucun marqueur n'est sélectionné, les valeurs de toutes les notes sont randomisées.", CHANCE),
        ),
        style = "Tribe : percussions qui varient, kick et clap fixes.",
    )

    // ---------------------------------------------------------------------
    // Module 5 — Sound design et Racks
    // ---------------------------------------------------------------------
    private const val M5 = "abl11-m5"

    private val m5l1 = ctLesson(
        M5, 1, "Sculpter un son dans Wavetable", listOf(WT_OSC, WT_FILTRE, WT_ENV), 25,
        objective = "Partir d'une table d'ondes et la transformer : position, filtre, enveloppe Amp.",
        explanation = "Le son de Wavetable se construit en trois étapes : oscillateurs (table d'ondes et Position de l'onde, que l'on peut " +
            "aussi changer en cliquant-tirant dans la visualisation), filtres (type, pente, et circuits comme Clean ou OSR qui changent le " +
            "caractère), puis l'enveloppe Amp de l'onglet Mod Sources : attaque A (montée), déclin D (vers le sustain), sustain S (niveau " +
            "tenu jusqu'au relâchement de la note), relâchement R. Chaque segment a une pente (Slope).",
        controls = listOf(
            cmd("Position de l'onde", "Fait évoluer le timbre.", WT_OSC),
            cmd("Type de filtre et circuit", "Clean, OSR… pour le caractère.", WT_FILTRE),
            cmd("Enveloppe Amp : A, D, S, R, Slope", "Forme du volume dans le temps.", WT_ENV),
        ),
        steps = listOf(
            "Charge Wavetable sur une nouvelle piste et joue une note tenue.",
            "Déplace Position de l'onde et écoute le timbre changer.",
            "Change le circuit du filtre et monte la résonance avec prudence.",
            "Dans Mod Sources, règle l'enveloppe Amp : A court, D court, S bas pour un stab ; puis R long pour une nappe.",
        ),
        expected = "Deux sons opposés à partir du même Wavetable : un stab percussif et une nappe.",
        exerciseTitle = "Stab industriel",
        exercise = listOf(
            "Crée un stab court et mordant.",
            "Duplique la piste et transforme la copie en nappe (A et R longs) : compare les deux.",
        ),
        success = "Le même Wavetable donne deux rôles bien différents dans ton morceau.",
        mistakes = listOf(
            "Changer dix paramètres à la fois : avance un réglage par un réglage.",
            "Oublier le sustain : un déclin court avec un sustain haut ne raccourcit pas le son.",
        ),
        quiz = listOf(
            qz("Que règle le relâchement (R) ?", listOf("Le temps pour revenir à la valeur finale après la note", "La montée", "Le niveau tenu"), 0,
                "Le relâchement détermine le temps nécessaire après la réception d'un note off.", WT_ENV),
            qz("Que fixe le sustain (S) ?", listOf("Le niveau atteint à la fin du déclin", "Le tempo", "La table d'ondes"), 0,
                "Le sustain fixe le niveau atteint à la fin de la phase de déclin.", WT_ENV),
            qz("Où sont les enveloppes de Wavetable ?", listOf("Onglet Mod Sources", "Préférences", "Navigateur"), 0,
                "Les enveloppes (Amp, Env 2, Env 3) sont dans l'onglet Mod Sources.", WT_ENV),
            qz("Que permet le circuit du filtre ?", listOf("Changer le caractère du filtre", "Changer de gamme", "Exporter"), 0,
                "Les circuits (Clean, OSR…) émulent différents filtres.", WT_FILTRE),
        ),
        style = "Industriel : stabs courts, position de l'onde qui bouge, résonance.",
    )

    private val m5l2 = ctLesson(
        M5, 2, "Grouper des périphériques dans un Rack", listOf(RACKS, CREER_RACK, CHAINES, PERIPH), 20,
        objective = "Comprendre les chaînes parallèles et regrouper ta chaîne d'effets en un seul Rack.",
        explanation = "Dans une piste, les périphériques sont en série, de gauche à droite. Un Rack ajoute des chaînes parallèles : dans les " +
            "Racks d'instruments et d'effets, chaque chaîne reçoit le même signal et les sorties sont mixées ; dans un Drum Rack, chaque chaîne " +
            "ne reçoit que sa note. Un Rack se comporte comme un seul périphérique et peut en contenir d'autres. Pour regrouper des " +
            "périphériques existants : sélectionne leurs barres de titre puis, au clic droit, Grouper. On ajoute un périphérique par double-clic " +
            "dans le navigateur (sur la piste sélectionnée) ou par glisser-déposer.",
        controls = listOf(
            cmd("Clic droit › Grouper", "Met les périphériques sélectionnés dans un Rack.", CREER_RACK),
            cmd("Liste des chaînes", "Chaînes parallèles ; on en ajoute en y glissant un périphérique.", CHAINES),
            cmd("Double-clic dans le navigateur", "Ajoute le périphérique à la piste sélectionnée.", PERIPH),
        ),
        steps = listOf(
            "Sur ta piste de basse, ajoute deux effets (par exemple un filtre et une saturation) par double-clic dans le navigateur.",
            "Sélectionne leurs barres de titre puis, au clic droit, choisis Grouper.",
            "Ouvre la liste des chaînes du Rack et glisses-y une saturation depuis le navigateur : une deuxième chaîne, parallèle, apparaît.",
            "Règle une chaîne propre et une chaîne très saturée, puis dose-les.",
        ),
        expected = "Un Rack avec deux chaînes parallèles sur la basse.",
        exerciseTitle = "Saturation parallèle",
        exercise = listOf(
            "Garde une chaîne sans effet et une chaîne saturée : le grave reste propre, le grain s'ajoute.",
            "Compare le son avec et sans la chaîne saturée en la désactivant.",
        ),
        success = "La basse gagne du grain sans perdre son grave.",
        mistakes = listOf(
            "Croire que les chaînes d'un Rack d'effets reçoivent des signaux différents : elles reçoivent le même.",
            "Regrouper deux fois le même périphérique : on crée un Rack dans un Rack.",
        ),
        quiz = listOf(
            qz("Dans un Rack d'effets, que reçoit chaque chaîne ?", listOf("Le même signal en même temps", "Une seule note", "Rien"), 0,
                "Chaque chaîne reçoit le même signal d'entrée en même temps.", RACKS),
            qz("Et dans un Drum Rack ?", listOf("Une seule note MIDI assignée", "Tout le signal", "Le métronome"), 0,
                "Chaque chaîne de Rack de batterie ne reçoit qu'une note MIDI assignée.", RACKS),
            qz("Comment regrouper des périphériques ?", listOf("Clic droit › Grouper", "Menu Fichier › Exporter", "Touche B"), 0,
                "Le menu contextuel des barres de titre propose Grouper.", CREER_RACK),
            qz("Double-cliquer sur un périphérique dans le navigateur…", listOf("L'ajoute à la piste sélectionnée", "Le supprime", "Le renomme"), 0,
                "Double-cliquer l'ajoute à la piste sélectionnée.", PERIPH),
        ),
    )

    private val m5l3 = ctLesson(
        M5, 3, "Macros : tout contrôler avec un bouton", listOf(MACROS, RACKS), 20,
        objective = "Affecter plusieurs paramètres à une macro pour jouer ton son en live d'un seul geste.",
        explanation = "Un Rack a jusqu'à 16 macro-commandes (8 affichées par défaut). Le bouton Map active le mode d'affectation : les " +
            "paramètres affectables se colorent, un bouton Map apparaît sous chaque macro et le navigateur d'affectations s'ouvre. On clique " +
            "un paramètre, puis le bouton Map de la macro ; on règle Min/Max (Min plus haut que Max inverse le sens). Une macro peut piloter " +
            "plusieurs paramètres de plusieurs périphériques en même temps.",
        controls = listOf(
            cmd("Bouton Map (mode d'affectation)", "Colore les paramètres affectables.", MACROS),
            cmd("Bouton Map d'une macro", "Affecte le paramètre cliqué à cette macro.", MACROS),
            cmd("Min / Max", "Plage de la macro ; Min > Max = sens inversé.", MACROS),
        ),
        steps = listOf(
            "Dans ton Rack de basse, clique sur le bouton Map.",
            "Clique sur la coupure du filtre, puis sur le bouton Map de la macro 1.",
            "Clique sur la quantité de saturation, puis encore sur Map de la macro 1.",
            "Désactive Map, règle Min/Max, puis tourne la macro 1 pendant la lecture.",
        ),
        expected = "Une seule macro ouvre le filtre et ajoute du grain en même temps.",
        exerciseTitle = "Montée en un geste",
        exercise = listOf(
            "Prépare une macro « Montée » (filtre + saturation) et une macro « Sombre » inversée (Min > Max).",
            "Enregistre une montée de 8 mesures en tournant la macro pendant la lecture.",
        ),
        success = "La montée se fait d'un seul bouton et reste musicale.",
        mistakes = listOf(
            "Oublier de désactiver Map avant de jouer.",
            "Laisser Min/Max sur toute la plage : la montée devient trop brutale.",
        ),
        quiz = listOf(
            qz("Combien de macros au maximum dans un Rack ?", listOf("8", "16", "32"), 1,
                "Il est possible d'utiliser jusqu'à 16 macro-commandes.", MACROS),
            qz("Combien sont affichées par défaut ?", listOf("4", "8", "16"), 1,
                "Huit boutons de macro-commande sont affichés par défaut.", MACROS),
            qz("Comment inverser une affectation ?", listOf("Min plus haut que Max", "Clic droit sur la piste", "Touche A"), 0,
                "Régler Min plus haut que Max crée une affectation inversée.", MACROS),
            qz("Une macro peut piloter…", listOf("Plusieurs paramètres de plusieurs périphériques", "Un seul paramètre", "Seulement le volume"), 0,
                "Chaque macro peut s'adresser à n'importe quel nombre de paramètres.", RACKS),
        ),
        style = "Hardtek : macro de montée filtre + saturation pour les transitions.",
    )

    // ---------------------------------------------------------------------
    // Module 6 — Effets et automation
    // ---------------------------------------------------------------------
    private const val M6 = "abl11-m6"

    private val m6l1 = ctLesson(
        M6, 1, "Filtrer avec Auto Filter", listOf(PERIPH, AUTO_FILTER), 20,
        objective = "Insérer un effet sur une piste et utiliser Auto Filter pour sculpter et faire bouger le son.",
        explanation = "Un effet audio se place sur une piste par double-clic dans le navigateur, par Entrée sur une piste sélectionnée ou par " +
            "glisser-déposer. Auto Filter émule un filtre analogique classique : passe-bas, passe-haut, passe-bande, coupe-bande et Morph, " +
            "avec une pente de 12 ou 24 dB et plusieurs circuits. Un LFO et un suiveur d'enveloppe peuvent le moduler ; le suiveur peut " +
            "suivre le signal filtré ou une source externe (sidechain).",
        controls = listOf(
            cmd("Type de filtre", "Passe-bas, passe-haut, passe-bande, coupe-bande, Morph.", AUTO_FILTER),
            cmd("Pente 12 / 24 dB", "Raideur du filtre.", AUTO_FILTER),
            cmd("LFO, suiveur d'enveloppe", "Mouvement automatique du filtre.", AUTO_FILTER),
        ),
        steps = listOf(
            "Sélectionne ta piste de charleys et double-clique sur Auto Filter dans le navigateur.",
            "Choisis le passe-haut et monte la coupure pour alléger le haut du spectre.",
            "Sur la basse, ajoute un Auto Filter en passe-bas avec une pente de 24 dB.",
            "Active le LFO de l'Auto Filter de la basse pour un mouvement lent.",
        ),
        expected = "Charleys plus légers, basse qui respire avec le LFO.",
        exerciseTitle = "Ouverture de filtre",
        exercise = listOf(
            "Fais tourner tout ton pattern à travers un passe-bas presque fermé, puis ouvre-le à la souris sur 8 mesures.",
            "Essaie le filtre Morph sur un synthé.",
        ),
        success = "L'ouverture du filtre donne une vraie montée.",
        mistakes = listOf(
            "Mettre un passe-haut sur la basse : le grave disparaît.",
            "Oublier la pente : 24 dB coupe plus fort que 12 dB.",
        ),
        quiz = listOf(
            qz("Quel filtre spécial propose Auto Filter en plus des classiques ?", listOf("Morph", "Vowel", "Comb"), 0,
                "Auto Filter offre passe-bas, passe-haut, passe-bande, coupe-bande et un filtre Morph spécial.", AUTO_FILTER),
            qz("Quelles pentes ?", listOf("12 ou 24 dB", "6 dB", "48 dB"), 0,
                "La pente peut être choisie entre 12 et 24 dB.", AUTO_FILTER),
            qz("Qu'est-ce qui peut moduler Auto Filter ?", listOf("Un LFO et un suiveur d'enveloppe", "Le métronome", "Le navigateur"), 0,
                "Il peut être modulé par un suiveur d'enveloppe et/ou un LFO.", AUTO_FILTER),
            qz("Comment insérer vite un effet sur la piste sélectionnée ?", listOf("Double-clic dans le navigateur", "Touche Tab", "Menu Aide"), 0,
                "La façon la plus simple consiste à double-cliquer dans le navigateur.", PERIPH),
        ),
        style = "Acid techno : passe-bas résonant qui s'ouvre lentement.",
    )

    private val m6l2 = ctLesson(
        M6, 2, "Réverbe et delay sur les pistes de retour", listOf(RETOURS), 15,
        objective = "Partager une réverbération et un délai entre plusieurs pistes grâce aux départs.",
        explanation = "Les pistes de retour ne jouent pas de clips : elles reçoivent le signal des autres pistes par leurs commandes de départ " +
            "(Send). Un délai sur une piste de retour peut ainsi traiter plusieurs pistes. Chaque retour a un commutateur Pre/Post (avant ou " +
            "après le volume de la piste). Les Send des pistes de retour vers elles-mêmes sont désactivés par défaut pour éviter une " +
            "réinjection incontrôlée. Les retours s'affichent à droite du mélangeur en Session, en bas en Arrangement.",
        controls = listOf(
            cmd("Piste de retour", "Héberge un effet partagé ; ne joue pas de clips.", RETOURS),
            cmd("Send", "Quantité de signal envoyée vers le retour.", RETOURS),
            cmd("Pre / Post", "Envoi avant ou après le volume de la piste.", RETOURS),
        ),
        steps = listOf(
            "Repère les pistes de retour A et B à droite du mélangeur en Session.",
            "Dépose une réverbération sur le retour A et un délai sur le retour B.",
            "Monte le Send A du clap et le Send B d'un synthé.",
            "Coupe un instant le retour B pour entendre la différence.",
        ),
        expected = "Plusieurs pistes partagent la même réverbe et le même délai.",
        exerciseTitle = "Espace commun",
        exercise = listOf(
            "Envoie un peu de chaque élément (sauf kick et basse) dans la même réverbe.",
            "Fais un écho sur la dernière note d'une phrase en montant puis en redescendant le Send B.",
        ),
        success = "Le mix sonne dans un même espace, kick et basse restent secs.",
        mistakes = listOf(
            "Mettre une réverbe sur chaque piste : le mix devient flou et lourd.",
            "Envoyer le kick dans la réverbe : le grave se brouille.",
        ),
        quiz = listOf(
            qz("Une piste de retour peut-elle jouer des clips ?", listOf("Oui", "Non", "Seulement en Arrangement"), 1,
                "Les pistes de retour ne peuvent pas lire de clips.", RETOURS),
            qz("Que règle un Send ?", listOf("La quantité de signal envoyée au retour", "Le tempo", "La gamme"), 0,
                "Le Send détermine la quantité envoyée à l'entrée de la piste de retour.", RETOURS),
            qz("Pourquoi les Send des retours sont-ils désactivés par défaut ?", listOf("Pour éviter une réinjection incontrôlée", "Pour économiser le processeur", "Par erreur"), 0,
                "Une réinjection incontrôlée peut accentuer le niveau de façon spectaculaire.", RETOURS),
            qz("Que choisit le commutateur Pre/Post ?", listOf("Envoi avant ou après le mélangeur de la piste", "Le type de filtre", "La sortie Master"), 0,
                "Il détermine si le signal est pris avant ou après le volume et le panoramique.", RETOURS),
        ),
    )

    private val m6l3 = ctLesson(
        M6, 3, "Automatiser à la souris", listOf(AUTOMATION, AUTO_SESSION, AUTO_DESSIN, ENV_CLIP), 25,
        objective = "Enregistrer ou dessiner l'automation d'un paramètre, et utiliser les enveloppes de clip.",
        explanation = "L'automation, c'est un réglage qui bouge au fil du morceau. En Arrangement, avec le bouton d'armement d'automation actif, les " +
            "gestes faits pendant l'enregistrement d'Arrangement s'enregistrent. On peut aussi dessiner : le mode d'automation (bouton " +
            "au-dessus des en-têtes de piste ou touche A) affiche l'enveloppe du paramètre cliqué ; en mode Dessin (touche B), on trace " +
            "l'enveloppe ; hors mode Dessin, un double-clic en dehors d'un segment crée un point de jonction qu'on tire ensuite. Un " +
            "paramètre touché à la main n'est plus automatisé : le bouton Réactiver l'automation le remet. Chaque clip a aussi ses " +
            "enveloppes (onglet Enveloppes de la fenêtre Clip).",
        controls = listOf(
            cmd("Armement d'automation", "Enregistre les gestes pendant l'enregistrement.", AUTOMATION),
            cmd("Mode d'automation (touche A)", "Affiche les enveloppes sur les pistes.", AUTO_DESSIN),
            cmd("Points de jonction", "Double-clic hors d'un segment pour en créer ; on les tire.", AUTO_DESSIN),
            cmd("Onglet Enveloppes de la fenêtre Clip", "Automation propre à un clip.", ENV_CLIP),
        ),
        steps = listOf(
            "En Arrangement, active le mode d'automation et clique sur la coupure de ton Auto Filter.",
            "Hors mode Dessin, double-clique pour créer deux points et tire-les pour faire une montée de 8 mesures.",
            "Active le mode Dessin (B) et trace une enveloppe sur le volume d'une piste.",
            "Dans un clip de Session, ouvre l'onglet Enveloppes et dessine une ouverture de filtre propre à ce clip.",
        ),
        expected = "Une montée de filtre dans l'Arrangement et un clip qui embarque son propre mouvement.",
        exerciseTitle = "Montée et coupure",
        exercise = listOf(
            "Automatise une montée de 16 mesures (filtre + Send de réverbe) puis une coupure nette sur le premier temps.",
            "Touche le paramètre à la main, puis utilise Réactiver l'automation.",
        ),
        success = "La montée se rejoue à l'identique à chaque lecture.",
        mistakes = listOf(
            "Toucher un paramètre automatisé et ne pas comprendre pourquoi il ne bouge plus : réactive l'automation.",
            "Dessiner en mode Dessin quand on veut des courbes précises : utilise les points de jonction.",
        ),
        quiz = listOf(
            qz("Quelle touche affiche le mode d'automation ?", listOf("A", "B", "Tab"), 0,
                "Le mode d'automation se commute avec le bouton dédié ou la touche A.", AUTO_DESSIN),
            qz("Hors mode Dessin, double-cliquer en dehors d'un segment…", listOf("Crée un point de jonction", "Supprime l'automation", "Lance la lecture"), 0,
                "Un double-clic en dehors d'un segment de ligne crée un nouveau point de jonction.", AUTO_DESSIN),
            qz("Que faire quand un paramètre automatisé a été bougé à la main ?", listOf("Réactiver l'automation", "Redémarrer Live", "Supprimer la piste"), 0,
                "Le bouton Réactiver l'automation remet les commandes dans leur état enregistré.", AUTO_DESSIN),
            qz("Où dessine-t-on l'automation propre à un clip ?", listOf("Onglet Enveloppes de la fenêtre Clip", "Navigateur", "Préférences"), 0,
                "L'onglet Enveloppes de la fenêtre Clip gère les enveloppes de clip.", ENV_CLIP),
        ),
    )

    val modules: List<CourseModule> = listOf(
        CourseModule(
            M4, 4, "Mélodie, basse et idées",
            "Wavetable, mode Scale, Arpeggiator, probabilités.",
            "Écrire basse, arpèges et rythmes sans fausse note.",
            "Basses roulantes, arpèges mentalcore, percussions tribe qui varient.",
            listOf(m4l1, m4l2, m4l3),
        ),
        CourseModule(
            M5, 5, "Sound design et Racks",
            "Synthèse avec Wavetable, Racks parallèles, macros.",
            "Créer tes propres sons et les jouer d'un geste.",
            "Stabs industriels et montées en un bouton.",
            listOf(m5l1, m5l2, m5l3),
        ),
        CourseModule(
            M6, 6, "Effets et automation",
            "Auto Filter, pistes de retour, automation et enveloppes de clip.",
            "Donner de l'espace et du mouvement à tes sons.",
            "Filtres acid, échos, montées dessinées à la souris.",
            listOf(m6l1, m6l2, m6l3),
        ),
    )
}
