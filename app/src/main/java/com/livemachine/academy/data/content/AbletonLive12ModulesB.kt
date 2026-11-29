package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule

/** Ableton Live 12 — modules 4 à 6 : mélodie et basse, sound design, effets et automation. */
internal object AbletonLive12ModulesB {

    private val DESSIN = abl12("10.4.1 Mode Dessin ; 10.4.2 Pré-écoute", "247–248")
    private val DRIFT = abl12("30.3 Drift ; 30.3.1 Synthèse soustractive", "705")
    private val DRIFT_OSC = abl12("30.3.2 Section Oscillateurs", "705–707")
    private val DRIFT_FILTRE = abl12("30.3.3 Champ et écran Filtre", "708")
    private val DRIFT_ENV = abl12("30.3.4 Section Envelopes", "709–710")
    private val GAMME = abl12("3.13 Sensibilisation à la gamme", "44–46")
    private val ARPEGE = abl12("29.1 Arpeggiator", "671–673")
    private val EFFETS_MIDI = abl12("29. Référence des effets MIDI de Live", "671")
    private val OUTILS = abl12("11. Outils MIDI ; 11.1 Utilisation des outils MIDI", "285–287")
    private val RHYTHM = abl12("11.3.1 Rythme", "314–316")
    private val RACKS = abl12("24.1 Présentation des Racks", "474–475")
    private val CREER_RACK = abl12("24.2 Création de Racks", "476")
    private val CHAINES = abl12("24.4 Liste des chaînes", "478")
    private val MACROS = abl12("24.7 Emploi des macro-commandes ; 24.7.1 Mode d'affectation", "488–489")
    private val PERIPH = abl12("23.2 Emploi des périphériques", "445–446")
    private val AUTO_FILTER = abl12("28.2 Auto Filter ; 28.2.1 Types de filtres", "529–530")
    private val RETOURS = abl12("18.4 Pistes de retour et piste Main", "401–402")
    private val AUTOMATION = abl12("25.1 Enregistrement d'automation en écran Arrangement", "495–496")
    private val AUTO_SESSION = abl12("25.2 Enregistrement d'automation en écran Session", "496–497")
    private val AUTO_DESSIN = abl12("25.5 Dessin et édition de l'automation", "499–502")
    private val ENV_CLIP = abl12("26.1 L'éditeur d'enveloppes de clips", "508")

    // ---------------------------------------------------------------------
    // Module 4 — Mélodie, basse et idées
    // ---------------------------------------------------------------------
    private const val M4 = "abl12-m4"

    private val m4l1 = ctLesson(
        M4, 1, "Une basse avec Drift", listOf(DRIFT, DRIFT_OSC, DRIFT_FILTRE, DESSIN), 20,
        objective = "Charger Drift sur une piste MIDI et dessiner une ligne de basse qui tient sous le kick.",
        explanation = "Drift est un synthé soustractif léger : deux oscillateurs, un filtre, des enveloppes, un LFO et une section Mod. " +
            "L'oscillateur 1 propose sinusoïdale, triangulaire, dent de requin, saturée (qui marche bien pour les basses), scie, impulsion " +
            "et rectangulaire ; Oct transpose par octaves et Shape change le contenu harmonique. Le filtre passe-bas a deux types (Type I " +
            "12 dB/octave, Type II 24 dB/octave), une résonance Res et un passe-haut HP. La ligne se dessine comme un rythme : mode Dessin, " +
            "pré-écoute activée.",
        controls = listOf(
            cmd("Osc 1 (forme d'onde)", "Dont la forme « saturée », adaptée aux basses.", DRIFT_OSC),
            cmd("Oct, Shape", "Octave de l'oscillateur ; contenu harmonique.", DRIFT_OSC),
            cmd("Freq, Res, Type I / Type II", "Coupure, résonance et pente du passe-bas.", DRIFT_FILTRE),
            cmd("Mode Dessin + Pré-écoute", "Dessiner et entendre les notes.", DESSIN),
        ),
        steps = listOf(
            "Glisse Drift du navigateur sur une nouvelle piste MIDI.",
            "Choisis la forme saturée sur Osc 1 et descends Oct pour une basse grave.",
            "Crée un clip et dessine une basse sur les contretemps du kick (entre les kicks).",
            "Baisse Freq puis monte Res pour un son plus rond ou plus acide.",
        ),
        expected = "Une basse qui joue entre les kicks sans les masquer.",
        exerciseTitle = "Rolling bass",
        exercise = listOf(
            "Dessine 3 notes par temps entre les kicks (basse roulante hardtek).",
            "Compare Type I et Type II du filtre et garde celui qui colle à ton kick.",
        ),
        success = "Kick et basse s'entendent tous les deux distinctement.",
        mistakes = listOf(
            "Mettre la basse sur le kick : les deux se masquent.",
            "Monter Res à fond sans baisser le volume : les nouveaux sons peuvent surprendre.",
        ),
        quiz = listOf(
            qz("Quel type de synthèse utilise Drift ?", listOf("Soustractive", "FM", "Granulaire"), 0,
                "Drift repose sur une synthèse soustractive.", DRIFT),
            qz("Quelle forme d'onde de Drift convient aux basses ?", listOf("Saturée", "Sinusoïdale uniquement", "Bruit"), 0,
                "La forme d'onde saturée fonctionne bien pour les sons de basse.", DRIFT_OSC),
            qz("Quelle pente pour le Type II du filtre ?", listOf("12 dB/octave", "24 dB/octave", "6 dB/octave"), 1,
                "Type I = 12 dB/octave, Type II = 24 dB/octave.", DRIFT_FILTRE),
            qz("Que règle Res ?", listOf("La résonance du passe-bas", "Le volume", "Le tempo"), 0,
                "Res règle la résonance du filtre passe-bas.", DRIFT_FILTRE),
        ),
        style = "Hardtek : basse roulante entre les kicks, filtre assez fermé.",
    )

    private val m4l2 = ctLesson(
        M4, 2, "Rester dans la gamme et arpéger", listOf(GAMME, ARPEGE, EFFETS_MIDI), 20,
        objective = "Ne plus jouer de fausse note : gamme du clip, notes en violet et arpégiateur dans la gamme.",
        explanation = "Le commutateur Mode Gamme (barre de contrôle ou fenêtre Clip) rend un clip sensible à une gamme : on choisit une " +
            "tonique et un type de gamme. Dans l'éditeur, Fold n'affiche que les notes de la gamme et Highlight Scale les surligne en violet. " +
            "Les effets MIDI Arpeggiator, Chord, Pitch, Random et Scale ont un commutateur « Utiliser la gamme actuelle ». L'Arpeggiator " +
            "joue les notes d'un accord à la suite : Style choisit le pattern (Up, Down, Converge…), Rate la vitesse (synchronisée ou libre), " +
            "Gate la longueur des notes, Distance et Steps transposent le motif.",
        controls = listOf(
            cmd("Mode Gamme, Tonique, Type de gamme", "Gamme du clip sélectionné.", GAMME),
            cmd("Fold / Highlight Scale", "N'afficher que la gamme / la surligner en violet.", GAMME),
            cmd("Arpeggiator : Style, Rate, Gate", "Pattern, vitesse, longueur des notes.", ARPEGE),
            cmd("Utiliser la gamme actuelle", "Les effets MIDI restent dans la gamme.", EFFETS_MIDI),
        ),
        steps = listOf(
            "Sélectionne ton clip de basse, active Mode Gamme et choisis une tonique et une gamme mineure.",
            "Active Fold dans l'éditeur : seules les notes de la gamme restent visibles.",
            "Crée une piste avec un synthé, glisse un Arpeggiator avant lui et dessine des accords tenus.",
            "Active « Utiliser la gamme actuelle », règle Rate à la double-croche et Gate à moins de 100 %.",
        ),
        expected = "Une basse et un arpège qui restent dans la même gamme.",
        exerciseTitle = "Arpège mental",
        exercise = listOf(
            "Fais un arpège rapide (Rate court, Style Up/Down) en mineur au-dessus de ton rythme.",
            "Change Distance et Steps pour faire monter le motif d'une octave toutes les 2 mesures.",
        ),
        success = "L'arpège ne sort jamais de la gamme choisie.",
        mistakes = listOf(
            "Activer la gamme sur un clip mais pas sur les autres : choisis la même gamme pour les clips sélectionnés.",
            "Gate au-delà de 100 % : les notes se chevauchent.",
        ),
        quiz = listOf(
            qz("Que fait Fold quand la gamme est active ?", listOf("Affiche seulement les notes de la gamme", "Supprime les notes", "Change le tempo"), 0,
                "Avec Fold, seules les lignes des notes de la gamme sont affichées.", GAMME),
            qz("De quelle couleur Highlight Scale surligne-t-il la gamme ?", listOf("Violet", "Rouge", "Vert"), 0,
                "Les lignes de la gamme sont surlignées en violet.", GAMME),
            qz("Que règle Gate dans l'Arpeggiator ?", listOf("La longueur des notes en % de Rate", "Le volume", "La gamme"), 0,
                "Gate détermine la longueur des notes en pourcentage de Rate.", ARPEGE),
            qz("Quel commutateur garde un effet MIDI dans la gamme ?", listOf("Utiliser la gamme actuelle", "Hold", "Warp"), 0,
                "Le commutateur Utiliser la gamme actuelle règle la hauteur en degrés de gamme.", EFFETS_MIDI),
        ),
        style = "Mentalcore : arpèges rapides en mineur, Rate court.",
    )

    private val m4l3 = ctLesson(
        M4, 3, "Générer des idées avec les outils MIDI", listOf(OUTILS, RHYTHM), 20,
        objective = "Faire générer un rythme par l'outil Rhythm, puis le retoucher à la main.",
        explanation = "Les outils MIDI sont dans la fenêtre Clip : transformations (sur des notes sélectionnées) et générateurs (qui ajoutent " +
            "des notes dans la boucle ou la sélection, en remplaçant celles qui y sont). Le bouton Auto, activé par défaut, applique les " +
            "réglages tout de suite ; désactivé, on règle puis on clique sur le bouton d'application. Le générateur Rhythm répète un pattern : " +
            "Pitch choisit la note ou le pad du Drum Rack, Steps (jusqu'à 16), Pattern, Density, Step Duration, Split (probabilité de diviser " +
            "un pas), Shift, vélocité et Accent avec Freq.",
        controls = listOf(
            cmd("Panneau Outils générateurs MIDI", "Choix du générateur dans la fenêtre Clip.", OUTILS),
            cmd("Bouton Auto / bouton d'application", "Appliquer tout de suite ou après réglage.", OUTILS),
            cmd("Rhythm : Pitch, Steps, Density", "Pad visé, nombre de pas, nombre de notes.", RHYTHM),
            cmd("Rhythm : Split, Shift, Accent, Freq", "Divisions, décalage, accents.", RHYTHM),
        ),
        steps = listOf(
            "Ouvre un clip vide de ta piste Drum Rack et le panneau des outils générateurs.",
            "Choisis Rhythm, règle Pitch sur le pad des charleys, Steps à 16, monte Density.",
            "Monte un peu Split et règle Accent + Freq pour accentuer certains pas.",
            "Recommence pour un autre pad, puis corrige à la souris les notes qui ne te plaisent pas.",
        ),
        expected = "Un pattern généré, retouché, qui sert de base de travail.",
        exerciseTitle = "Machine à idées",
        exercise = listOf(
            "Génère trois patterns de percussions différents en ne changeant que Density et Shift.",
            "Garde le meilleur et ajoute un kick dessiné à la main sur chaque temps.",
        ),
        success = "Le pattern final mélange génération et choix personnels.",
        mistakes = listOf(
            "Oublier que le générateur remplace les notes déjà présentes dans la sélection.",
            "Garder Auto quand on veut comparer des réglages avant d'appliquer.",
        ),
        quiz = listOf(
            qz("Que font les générateurs aux notes déjà présentes dans la sélection ?", listOf("Ils les remplacent", "Ils les gardent", "Ils les doublent"), 0,
                "S'il existe déjà des notes, les notes générées les remplaceront.", OUTILS),
            qz("Que fait le bouton Auto ?", listOf("Applique immédiatement les réglages", "Enregistre l'audio", "Active la gamme"), 0,
                "Avec Auto, les notes sont transformées ou générées immédiatement.", OUTILS),
            qz("Combien de pas au maximum dans Rhythm ?", listOf("8", "16", "64"), 1,
                "La commande Steps définit jusqu'à 16 pas.", RHYTHM),
            qz("À quoi sert Split ?", listOf("Probabilité de diviser un pas en deux", "Changer de gamme", "Couper le son"), 0,
                "Split définit une probabilité pour qu'un pas soit divisé en deux.", RHYTHM),
        ),
        style = "Tribe : percussions générées avec Split, accents réguliers.",
    )

    // ---------------------------------------------------------------------
    // Module 5 — Sound design et Racks
    // ---------------------------------------------------------------------
    private const val M5 = "abl12-m5"

    private val m5l1 = ctLesson(
        M5, 1, "Sculpter un son dans Drift", listOf(DRIFT_OSC, DRIFT_FILTRE, DRIFT_ENV), 25,
        objective = "Partir d'un son simple et le transformer : forme d'onde, Shape, filtre, enveloppe.",
        explanation = "Le son de Drift se construit de gauche à droite : oscillateurs (forme, Oct, Shape, que l'on voit changer dans l'affichage " +
            "de la forme d'onde ; Shape peut être modulé par Env 1, Env 2, le LFO, la hauteur ou la vélocité), filtre (passe-bas Type I ou II, " +
            "Res, HP), puis l'enveloppe 1 qui façonne l'amplitude : Attack (montée), Decay (descente vers le Sustain), Sustain (niveau tenu), " +
            "Release (retour à zéro après la note). Une attaque courte et un decay court donnent un son percussif ; un long release, une nappe.",
        controls = listOf(
            cmd("Shape + source de modulation", "Faire évoluer la forme d'onde (Env, LFO, vélocité…).", DRIFT_OSC),
            cmd("Filtre passe-bas et HP", "Retirer les aigus / les graves.", DRIFT_FILTRE),
            cmd("Enveloppe 1 : Attack, Decay, Sustain, Release", "Forme du volume dans le temps.", DRIFT_ENV),
        ),
        steps = listOf(
            "Sur une nouvelle piste, charge Drift et joue une note tenue avec le clavier de l'ordinateur ou un clip.",
            "Change la forme d'onde, puis tourne Shape en regardant l'affichage de la forme d'onde.",
            "Choisis Env 1 ou le LFO comme source de modulation de Shape.",
            "Règle l'enveloppe 1 : Attack 0, Decay court, Sustain bas pour un stab ; puis Release long pour une nappe.",
        ),
        expected = "Deux sons opposés à partir du même Drift : un stab percussif et une nappe.",
        exerciseTitle = "Stab industriel",
        exercise = listOf(
            "Crée un stab court et mordant (Shape modulé, filtre résonant).",
            "Duplique la piste et transforme la copie en nappe (Attack et Release longs) : compare les deux.",
        ),
        success = "Le même Drift donne deux rôles bien différents dans ton morceau.",
        mistakes = listOf(
            "Changer dix paramètres à la fois : avance un réglage par un réglage.",
            "Oublier le Sustain : un Decay court avec Sustain haut ne raccourcit pas le son.",
        ),
        quiz = listOf(
            qz("Que règle le Release ?", listOf("Le temps de retour à zéro après la note", "La montée du son", "Le niveau tenu"), 0,
                "Le Release détermine le temps de retour à zéro après le relâchement de la note.", DRIFT_ENV),
            qz("Que règle le Sustain ?", listOf("Le niveau tenu après le Decay", "Le tempo", "L'octave"), 0,
                "Sustain définit le niveau atteint à la fin du Decay.", DRIFT_ENV),
            qz("Que modifie Shape ?", listOf("Le contenu harmonique de la forme d'onde", "La gamme", "La quantification"), 0,
                "Shape modifie le contenu harmonique de la forme d'onde.", DRIFT_OSC),
            qz("Quelle commande retire les graves dans le filtre de Drift ?", listOf("HP", "Res", "Oct"), 0,
                "HP règle la coupure du filtre passe-haut.", DRIFT_FILTRE),
        ),
        style = "Industriel : stabs courts, Shape modulé, résonance haute.",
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
    private const val M6 = "abl12-m6"

    private val m6l1 = ctLesson(
        M6, 1, "Filtrer avec Auto Filter", listOf(PERIPH, AUTO_FILTER), 20,
        objective = "Insérer un effet sur une piste et utiliser Auto Filter pour sculpter et faire bouger le son.",
        explanation = "Un effet audio se place sur une piste par double-clic dans le navigateur, par Entrée sur une piste sélectionnée ou par " +
            "glisser-déposer. Auto Filter propose dix types : passe-bas (retire la brillance), passe-haut (retire les graves), passe-bande, " +
            "coupe-bande, Morph (du passe-bas au passe-haut), DJ, Comb, Resampling, Notch + LP et Vowel ; plusieurs ont une pente de 12 ou " +
            "24 dB. Son LFO et son suiveur d'enveloppe animent le filtre ; le suiveur peut réagir à un signal externe (sidechain).",
        controls = listOf(
            cmd("Type de filtre", "Low-pass, High-pass, Band-pass, Notch, Morph, DJ…", AUTO_FILTER),
            cmd("Pente 12 / 24 dB", "Raideur du filtre.", AUTO_FILTER),
            cmd("LFO, suiveur d'enveloppe", "Mouvement automatique du filtre.", AUTO_FILTER),
        ),
        steps = listOf(
            "Sélectionne ta piste de charleys et double-clique sur Auto Filter dans le navigateur.",
            "Choisis High-pass et monte la coupure pour alléger le haut du spectre.",
            "Sur la basse, ajoute un Auto Filter en Low-pass avec une pente de 24 dB.",
            "Active le LFO de l'Auto Filter de la basse pour un mouvement lent.",
        ),
        expected = "Charleys plus légers, basse qui respire avec le LFO.",
        exerciseTitle = "Ouverture de filtre",
        exercise = listOf(
            "Fais tourner tout ton pattern à travers un passe-bas presque fermé, puis ouvre-le à la souris sur 8 mesures.",
            "Essaie le type Vowel sur un synthé pour un effet acid.",
        ),
        success = "L'ouverture du filtre donne une vraie montée.",
        mistakes = listOf(
            "Mettre un passe-haut sur la basse : le grave disparaît.",
            "Oublier la pente : 24 dB coupe plus fort que 12 dB.",
        ),
        quiz = listOf(
            qz("Combien de types de filtre dans Auto Filter ?", listOf("Quatre", "Dix", "Deux"), 1,
                "Le sélecteur Type de filtre propose dix types.", AUTO_FILTER),
            qz("Que fait un filtre passe-haut ?", listOf("Atténue les fréquences sous la coupure", "Atténue les aigus", "Ajoute du delay"), 0,
                "Le High-pass laisse passer les fréquences supérieures et atténue les inférieures.", AUTO_FILTER),
            qz("Que fait le filtre Morph ?", listOf("Passe continûment du passe-bas au passe-haut", "Inverse le son", "Ralentit"), 0,
                "Morph permet une transition continue du passe-bas au passe-haut.", AUTO_FILTER),
            qz("Comment insérer vite un effet sur la piste sélectionnée ?", listOf("Double-clic dans le navigateur", "Touche Tab", "Menu Aide"), 0,
                "Double-cliquer dans le navigateur ajoute le périphérique à la piste sélectionnée.", PERIPH),
        ),
        style = "Acid techno : passe-bas résonant qui s'ouvre lentement.",
    )

    private val m6l2 = ctLesson(
        M6, 2, "Réverbe et delay sur les pistes de retour", listOf(RETOURS), 15,
        objective = "Partager une réverbération et un délai entre plusieurs pistes grâce aux départs.",
        explanation = "Les pistes de retour ne jouent pas de clips : elles reçoivent le signal des autres pistes par leurs commandes de départ " +
            "(Send). Un délai sur une piste de retour peut ainsi traiter plusieurs pistes. Chaque retour a un commutateur Pre/Post (avant ou " +
            "après le volume de la piste). Les Send des pistes de retour vers elles-mêmes sont désactivés par défaut pour éviter une " +
            "réinjection incontrôlée. Les retours s'affichent à droite du mélangeur en Session, en bas en Arrangement (menu Affichage).",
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
            qz("Que choisit le commutateur Pre/Post ?", listOf("Envoi avant ou après le mélangeur de la piste", "Le type de filtre", "La sortie Main"), 0,
                "Il détermine si le signal est pris avant ou après le volume et le panoramique.", RETOURS),
        ),
    )

    private val m6l3 = ctLesson(
        M6, 3, "Automatiser à la souris", listOf(AUTOMATION, AUTO_SESSION, AUTO_DESSIN, ENV_CLIP), 25,
        objective = "Enregistrer ou dessiner l'automation d'un paramètre, et utiliser les enveloppes de clip.",
        explanation = "L'automation, c'est un réglage qui bouge au fil du morceau. En Arrangement, avec le bouton d'armement d'automation actif, " +
            "les gestes faits pendant l'enregistrement d'Arrangement s'enregistrent. On peut aussi dessiner : le mode d'automation (bouton au-" +
            "dessus des en-têtes de piste ou touche A) affiche l'enveloppe du paramètre cliqué ; en mode Dessin, on trace des paliers à la " +
            "largeur de la grille ; hors mode Dessin, cliquer sur un segment crée un point de jonction qu'on tire ensuite. Un paramètre touché " +
            "à la main n'est plus automatisé : le bouton Réactiver l'automation le remet. Chaque clip a aussi ses enveloppes (onglet " +
            "Enveloppes de la fenêtre Clip) qui voyagent avec lui.",
        controls = listOf(
            cmd("Armement d'automation", "Enregistre les gestes pendant l'enregistrement.", AUTOMATION),
            cmd("Mode d'automation (touche A)", "Affiche les enveloppes sur les pistes.", AUTO_DESSIN),
            cmd("Points de jonction", "Clic sur un segment pour en créer ; on les tire.", AUTO_DESSIN),
            cmd("Onglet Enveloppes de la fenêtre Clip", "Automation propre à un clip.", ENV_CLIP),
        ),
        steps = listOf(
            "En Arrangement, active le mode d'automation et clique sur la coupure de ton Auto Filter.",
            "Hors mode Dessin, clique sur la ligne pour créer deux points et tire-les pour faire une montée de 8 mesures.",
            "Active le mode Dessin et trace des paliers rythmiques sur le volume d'une piste.",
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
            "Dessiner en mode Dessin quand on veut des courbes douces : utilise les points de jonction.",
        ),
        quiz = listOf(
            qz("Quelle touche affiche le mode d'automation ?", listOf("A", "B", "Tab"), 0,
                "Le mode d'automation se commute avec le bouton dédié ou la touche A.", AUTO_DESSIN),
            qz("Hors mode Dessin, cliquer sur un segment d'enveloppe…", listOf("Crée un point de jonction", "Supprime l'automation", "Lance la lecture"), 0,
                "Cliquez sur un segment de ligne pour créer un nouveau point de jonction.", AUTO_DESSIN),
            qz("Que faire quand un paramètre automatisé a été bougé à la main ?", listOf("Réactiver l'automation", "Redémarrer Live", "Supprimer la piste"), 0,
                "Le bouton Réactiver l'automation remet les commandes dans leur état enregistré.", AUTO_DESSIN),
            qz("Où dessine-t-on l'automation propre à un clip ?", listOf("Onglet Enveloppes de la fenêtre Clip", "Navigateur", "Réglages"), 0,
                "L'onglet Enveloppes de la fenêtre Clip gère les enveloppes de clip.", ENV_CLIP),
        ),
    )

    val modules: List<CourseModule> = listOf(
        CourseModule(
            M4, 4, "Mélodie, basse et idées",
            "Drift, gamme, Arpeggiator, outils MIDI générateurs.",
            "Écrire basse, arpèges et rythmes sans fausse note.",
            "Basses roulantes, arpèges mentalcore, percussions tribe.",
            listOf(m4l1, m4l2, m4l3),
        ),
        CourseModule(
            M5, 5, "Sound design et Racks",
            "Synthèse avec Drift, Racks parallèles, macros.",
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
