package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule

/** Ableton Live 11 — modules 1 à 3 : prise en main, rythmique à la souris, créer ses samples. */
internal object AbletonLive11ModulesA {

    // Références du manuel de référence Live 11 (FR) — pages imprimées = pages du PDF
    private val INSTALL = abl11("2.1 Apprentissage de Live ; 3.1.3 Puis-je autoriser plusieurs fois Live ?", "39, 48")
    private val INFO = abl11("2.1.1 Emploi de la fenêtre Info et de l'index", "39–40")
    private val REGLAGES = abl11("2.2 Réglage des Préférences ; 2.2.1 Look | Feel", "40–41")
    private val AUDIO = abl11("2.2.2 Audio", "41")
    private val BARRE = abl11("4.6 Champ Tempo ; 6.2 Transport ; mode Dessin de la barre de contrôle", "57, 119, 205")
    private val NAVIGATEUR = abl11("4.1 Le navigateur", "51")
    private val SETS = abl11("4.2 Sets Live", "52")
    private val ECRANS = abl11("4.3 Arrangement et Session", "52–53")
    private val PISTES = abl11("4.4 Pistes", "53–55")
    private val AUDIO_MIDI = abl11("4.5 Audio et MIDI", "56")
    private val CLIPS_AUDIO = abl11("4.6 Clips audio et échantillons", "56–57")
    private val CLIPS_MIDI = abl11("4.7 Clips MIDI et fichiers MIDI", "58")
    private val PERIPH_A = abl11("4.8 Périphériques et Mixer", "59–61")
    private val DRUM_RACK = abl11("20.6 Racks de batterie (Drum Racks)", "367–368")
    private val PADS = abl11("20.6.1 Panneau des pads", "369")
    private val CLIP_MIDI = abl11("10.1 Création d'un clip MIDI vide", "203")
    private val DESSIN = abl11("10.2 L'éditeur de notes MIDI (mode Dessin, pré-écoute)", "205–206")
    private val EDITION = abl11("10.4.1 Édition non destructive ; 10.4.4 Édition des notes", "209, 213–214")
    private val QUANTIF = abl11("10.4.7 Quantification des notes", "216")
    private val DYNAMIQUE = abl11("10.4.8 Édition des dynamiques", "217–218")
    private val GROOVES = abl11("13. Emploi des grooves", "253")
    private val POOL = abl11("13.1 Pool de grooves ; 13.1.1 Réglage des paramètres de groove", "254–256")
    private val ENREG = abl11("17.1 Choix d'une entrée ; 17.2 Armement", "307–308")
    private val ENREG_SESSION = abl11("17.3.2 Enregistrement dans les slots de Session", "311–312")
    private val WARP = abl11("9.2 Déformation temporelle (« Warp »)", "187–188")
    private val IMPORT = abl11("9.2.2 Marqueurs Warp", "189–190")
    private val MODES_WARP = abl11("9.3.1 Mode Beats", "198–199")
    private val DECOUPE = abl11("12.1 Découper en nouvelle piste MIDI", "245–246")
    private val SIMPLER = abl11("26.8 Simpler ; 26.8.1 Modes de lecture", "652–654")
    private val SLICE = abl11("26.8.1 Modes de lecture : mode Slice", "658")
    private val RESAMPLING = abl11("15.4 Ré-échantillonnage ou Resampling", "277")

    // ---------------------------------------------------------------------
    // Module 1 — Prise en main
    // ---------------------------------------------------------------------
    private const val M1 = "abl11-m1"

    private val m1l1 = ctLesson(
        M1, 1, "Installer, régler le son, se faire aider", listOf(INSTALL, INFO, REGLAGES, AUDIO), 15,
        objective = "Avoir Live 11 autorisé, entendre le son par la bonne sortie et savoir se faire expliquer chaque bouton.",
        explanation = "Live s'autorise à la première ouverture, guidé pas à pas ; le serveur Ableton fournit deux autorisations, pour n'utiliser " +
            "Live que sur une machine à la fois. Le manuel conseille les leçons intégrées (menu Aide) et le chapitre Concepts. Le meilleur " +
            "réflexe à la souris : la fenêtre Info affiche le nom et la fonction de ce qui se trouve sous le pointeur. Les Préférences " +
            "(menu Options sous Windows, menu Live sous macOS) regroupent la langue et l'apparence (onglet Look | Feel) et la connexion à " +
            "ton interface audio (onglet Audio : entrées/sorties, fréquence d'échantillonnage, latence). Sous macOS, « Utiliser interface " +
            "du système » reprend les interfaces choisies dans les préférences de son du système.",
        controls = listOf(
            cmd("Fenêtre Info", "Nom et rôle de l'élément survolé ; bouton Afficher/Masquer.", INFO),
            cmd("Préférences › Look | Feel", "Langue et apparence de l'interface.", REGLAGES),
            cmd("Préférences › Audio", "Interface audio, entrées/sorties, fréquence, latence.", AUDIO),
            cmd("Menu Aide", "Leçons intégrées, dont « Réglage des E/S audio ».", INSTALL),
        ),
        steps = listOf(
            "Installe Live depuis ton compte et autorise-le.",
            "Ouvre les Préférences (menu Options sous Windows, menu Live sous macOS) et choisis le français dans Look | Feel.",
            "Dans l'onglet Audio, choisis ton interface audio (ou « Utiliser interface du système » sous macOS).",
            "Affiche la fenêtre Info avec son bouton Afficher/Masquer, puis survole quelques boutons pour lire leur rôle.",
        ),
        expected = "Live est en français, le son sort par la bonne interface et la fenêtre Info explique ce que tu survoles.",
        exerciseTitle = "Ton poste prêt",
        exercise = listOf(
            "Règle la sortie audio et vérifie que la pré-écoute d'un son du navigateur s'entend.",
            "Lance depuis le menu Aide la leçon intégrée sur les réglages audio.",
        ),
        success = "Tu entends le son par ton casque ou tes enceintes et la fenêtre Info reste affichée.",
        mistakes = listOf(
            "Chercher les Préférences dans le mauvais menu : Options sous Windows, Live sous macOS.",
            "Masquer la fenêtre Info : c'est l'aide la plus rapide quand on travaille à la souris.",
        ),
        quiz = listOf(
            qz("Sur combien d'ordinateurs une licence peut-elle être autorisée ?", listOf("Un seul", "Deux, un seul à la fois", "Illimité"), 1,
                "Le serveur Ableton fournit deux autorisations, pour n'utiliser Live que sur une machine à la fois.", INSTALL),
            qz("Que montre la fenêtre Info ?", listOf("Le tempo", "Le nom et la fonction de l'élément sous la souris", "La liste des pistes"), 1,
                "Elle affiche le nom et la fonction de ce qui se trouve sous le pointeur.", INFO),
            qz("Où choisir l'interface audio ?", listOf("Préférences › Audio", "Menu Créer", "Navigateur"), 0,
                "Les Préférences Audio configurent les entrées/sorties, la fréquence et la latence.", AUDIO),
            qz("Où se trouvent les Préférences sous macOS ?", listOf("Menu Options", "Menu Live", "Menu Aide"), 1,
                "Menu Options sous Windows, menu Live sous macOS.", REGLAGES),
        ),
    )

    private val m1l2 = ctLesson(
        M1, 2, "Barre de contrôle, navigateur, Session et Arrangement", listOf(BARRE, NAVIGATEUR, SETS, ECRANS), 20,
        objective = "Se repérer dans la fenêtre de Live et passer d'un écran à l'autre à la souris.",
        explanation = "La barre de contrôle, en haut, contient notamment les boutons Lecture et Stop, le champ Tempo et le bouton de mode Dessin. Le " +
            "navigateur donne accès aux sons, instruments, effets, presets et à tes dossiers ; il s'ouvre avec son sélecteur. Ton travail " +
            "est un Set Live, rangé dans un dossier Projet. Les clips (mélodie, pattern, basse, morceau entier) se manipulent dans deux " +
            "écrans : l'Arrangement, une timeline de gauche à droite, et la Session, une grille de clips que l'on lance à tout moment. On " +
            "passe de l'un à l'autre avec leurs sélecteurs ou la touche Tab.",
        controls = listOf(
            cmd("Barre de contrôle", "Lecture, Stop, Tempo, mode Dessin.", BARRE),
            cmd("Sélecteur du navigateur", "Ouvre la bibliothèque de sons et de périphériques.", NAVIGATEUR),
            cmd("Sélecteurs d'écran Session / Arrangement", "Aussi la touche Tab.", ECRANS),
            cmd("Menu Fichier › Ouvrir / Enregistrer", "Ouvrir et sauvegarder un Set Live dans son Projet.", SETS),
        ),
        steps = listOf(
            "Repère dans la barre de contrôle les boutons Lecture et Stop, le champ Tempo et le bouton de mode Dessin.",
            "Ouvre le navigateur avec son sélecteur et choisis une catégorie de sons.",
            "Clique sur les sélecteurs d'écran (ou la touche Tab) pour passer de la Session à l'Arrangement et inversement.",
            "Enregistre ton Set (menu Fichier) sous un nom clair : Live crée le dossier Projet.",
        ),
        expected = "Tu sais où sont le transport, le tempo, le navigateur et les deux écrans.",
        exerciseTitle = "Visite guidée",
        exercise = listOf(
            "Change le tempo dans la barre de contrôle, lance et arrête la lecture.",
            "Passe trois fois de la Session à l'Arrangement avec les sélecteurs, puis sauvegarde ton Set.",
        ),
        success = "Un Set sauvegardé existe dans son dossier Projet et tu passes d'un écran à l'autre sans chercher.",
        mistakes = listOf(
            "Croire que changer d'écran arrête la lecture : seule l'interface change.",
            "Sauvegarder n'importe où : le Set vit dans un dossier Projet avec ses fichiers.",
        ),
        quiz = listOf(
            qz("Quel écran est une timeline de gauche à droite ?", listOf("Session", "Arrangement", "Navigateur"), 1,
                "L'Arrangement est une disposition chronologique des clips le long d'une timeline.", ECRANS),
            qz("Que se passe-t-il pour la lecture quand on change d'écran ?", listOf("Elle s'arrête", "Rien : seule l'interface change", "Elle redémarre"), 1,
                "Seule l'interface est affectée, pas les clips en cours de lecture.", ECRANS),
            qz("Où se trouve le commutateur du mode Dessin ?", listOf("Dans le navigateur", "Dans la barre de contrôle", "Dans le mélangeur"), 1,
                "Le sélecteur de mode Dessin est dans la barre de contrôle.", BARRE),
            qz("Comment s'appelle le document que l'on crée dans Live ?", listOf("Un Set Live", "Un Pack", "Un Rack"), 0,
                "Le document est un Set Live, rangé dans un projet Live.", SETS),
        ),
    )

    private val m1l3 = ctLesson(
        M1, 3, "Pistes, clips audio et MIDI, périphériques", listOf(PISTES, AUDIO_MIDI, CLIPS_AUDIO, CLIPS_MIDI, PERIPH_A), 20,
        objective = "Comprendre ce que contient une piste et où régler un clip ou un instrument.",
        explanation = "Les deux écrans partagent les mêmes pistes : colonnes en Session, lignes en Arrangement. Une piste ne joue qu'un clip à la " +
            "fois ; en Session, une rangée de clips s'appelle une scène. Les pistes audio jouent des clips audio (qui renvoient à un " +
            "échantillon), les pistes MIDI des clips MIDI (des notes) qui ont besoin d'un instrument pour faire du son. Glisser un " +
            "échantillon du navigateur crée un clip ; le bouton casque du navigateur active la pré-écoute. Double-cliquer sur un clip " +
            "ouvre la fenêtre Clip ; double-cliquer sur le nom d'une piste ouvre la fenêtre Périphériques (sa chaîne d'instruments et " +
            "d'effets). On ajoute un périphérique en le faisant glisser du navigateur.",
        controls = listOf(
            cmd("Piste audio / piste MIDI", "Clips audio ou clips MIDI ; on ne peut pas les mélanger.", AUDIO_MIDI),
            cmd("Pré-écoute (casque) du navigateur", "Écoute un échantillon avant de le glisser.", CLIPS_AUDIO),
            cmd("Double-clic sur un clip", "Ouvre la fenêtre Clip.", CLIPS_AUDIO),
            cmd("Double-clic sur le nom d'une piste", "Ouvre la fenêtre Périphériques.", PERIPH_A),
        ),
        steps = listOf(
            "Active la pré-écoute (casque) du navigateur et clique sur quelques échantillons pour les entendre.",
            "Glisse un échantillon sur une piste audio : un clip apparaît.",
            "Double-clique sur le clip pour ouvrir la fenêtre Clip.",
            "Glisse un instrument du navigateur sur une piste MIDI, puis double-clique sur le nom de la piste pour voir sa chaîne.",
        ),
        expected = "Une piste audio avec un clip et une piste MIDI avec un instrument, fenêtres Clip et Périphériques ouvertes.",
        exerciseTitle = "Deux pistes, deux mondes",
        exercise = listOf(
            "Crée une piste audio avec une boucle et une piste MIDI avec un instrument.",
            "Ouvre tour à tour la fenêtre Clip et la fenêtre Périphériques de chaque piste.",
        ),
        success = "Tu sais dire pourquoi un clip MIDI ne sonne pas sans instrument.",
        mistakes = listOf(
            "Glisser un clip MIDI sur une piste audio : les types ne se mélangent pas.",
            "Attendre du son d'une piste MIDI sans instrument.",
        ),
        quiz = listOf(
            qz("Combien de clips une piste peut-elle jouer en même temps ?", listOf("Un seul", "Deux", "Autant que de scènes"), 0,
                "Une piste ne peut reproduire qu'un clip à la fois.", PISTES),
            qz("Que faut-il pour entendre un clip MIDI ?", listOf("Un effet audio", "Un instrument", "Un fichier MP3"), 1,
                "Il faut un instrument pour convertir les signaux MIDI en audio.", AUDIO_MIDI),
            qz("Comment ouvrir la fenêtre Clip ?", listOf("Double-clic sur le clip", "Clic droit sur le tempo", "Touche Tab"), 0,
                "La fenêtre Clip s'ouvre lorsqu'on double-clique sur un clip.", CLIPS_AUDIO),
            qz("Comment ajouter un effet à une piste ?", listOf("Le glisser depuis le navigateur", "Menu Fichier", "Le dessiner"), 0,
                "Les périphériques s'ajoutent aux pistes en les faisant glisser du navigateur.", PERIPH_A),
        ),
    )

    // ---------------------------------------------------------------------
    // Module 2 — Rythmique à la souris
    // ---------------------------------------------------------------------
    private const val M2 = "abl11-m2"

    private val m2l1 = ctLesson(
        M2, 1, "Charger un kit dans un Drum Rack", listOf(DRUM_RACK, PADS), 15,
        objective = "Construire un kit de batterie personnel en glissant des sons sur les pads d'un Drum Rack.",
        explanation = "Un Drum Rack (Rack de batterie) affiche un panneau de pads : chaque pad correspond à une note MIDI. Glisser un échantillon " +
            "sur un pad vide crée une chaîne avec un Simpler qui joue ce son depuis la note du pad ; glisser un effet audio sur le même pad le " +
            "place après le Simpler ; reglisser un autre échantillon remplace seulement le Simpler et le son. Le petit bouton de pré-écoute " +
            "envoie une note dans la chaîne pour l'entendre sans contrôleur. Les groupes d'exclusion (Choke) coupent un son quand un autre du " +
            "même groupe joue : la charleston fermée coupe la charleston ouverte.",
        controls = listOf(
            cmd("Panneau des pads", "Un pad = une note MIDI ; on y dépose sons et effets.", PADS),
            cmd("Bouton de pré-écoute d'une chaîne", "Fait sonner le pad sans contrôleur.", DRUM_RACK),
            cmd("Choke", "Groupe d'exclusion : un son coupe les autres du groupe.", DRUM_RACK),
            cmd("Sends du Drum Rack", "Envoi de chaque pad vers des chaînes de retour internes.", DRUM_RACK),
        ),
        steps = listOf(
            "Glisse un Drum Rack vide du navigateur sur une piste MIDI.",
            "Pré-écoute des kicks, snares et charleys dans le navigateur, puis glisse-les chacun sur un pad.",
            "Clique sur la pré-écoute de chaque pad pour vérifier le son.",
            "Mets la charleston ouverte et la fermée dans le même groupe Choke.",
        ),
        expected = "Un kit d'au moins quatre sons qui sonne pad par pad.",
        exerciseTitle = "Ton kit hardtek",
        exercise = listOf(
            "Choisis un kick sec et puissant, une snare ou un clap, une charleston fermée et une ouverte.",
            "Glisse un effet audio sur le pad du clap et vérifie qu'il ne touche que ce son.",
        ),
        success = "Chaque pad sonne, l'effet n'agit que sur son pad et la charley fermée coupe l'ouverte.",
        mistakes = listOf(
            "Glisser un nouvel échantillon pour remplacer un son en croyant perdre l'effet : seuls le Simpler et le son changent.",
            "Oublier le Choke : les deux charleys se superposent.",
        ),
        quiz = listOf(
            qz("Que crée un échantillon déposé sur un pad vide ?", listOf("Une piste audio", "Une chaîne avec un Simpler", "Un clip MIDI"), 1,
                "Déposer un échantillon sur un pad vide crée une chaîne contenant un Simpler.", PADS),
            qz("À quoi sert le groupe Choke ?", listOf("À couper un son quand un autre du groupe joue", "À compresser", "À transposer"), 0,
                "Une chaîne réduit au silence les autres chaînes du même groupe d'exclusion.", DRUM_RACK),
            qz("Que représente chaque pad ?", listOf("Une piste", "Une note MIDI", "Une scène"), 1,
                "Chaque pad représente une des 128 notes MIDI.", PADS),
            qz("Comment entendre un pad sans contrôleur ?", listOf("Avec le bouton de pré-écoute de la chaîne", "Avec le métronome", "Impossible"), 0,
                "Le petit bouton Pré-écoute envoie une note dans la chaîne.", DRUM_RACK),
        ),
        style = "Hardtek : un kick sec au premier plan, clap et charleys bien séparés.",
    )

    private val m2l2 = ctLesson(
        M2, 2, "Dessiner un pattern au mode Dessin", listOf(CLIP_MIDI, DESSIN, EDITION), 20,
        objective = "Créer un clip MIDI vide et dessiner un rythme note par note à la souris.",
        explanation = "Un clip MIDI se crée en double-cliquant sur un slot vide d'une piste MIDI en Session (ou sur l'affichage de la piste en " +
            "Arrangement). Avec le mode Dessin (bouton de la barre de contrôle), on dessine les notes à la souris ; mode Dessin désactivé, " +
            "on sélectionne les notes et on les déplace, et les notes s'ajoutent et se suppriment par double-clic. Le commutateur " +
            "Pré-écoute de l'éditeur MIDI fait entendre les notes quand on les sélectionne et les déplace. Tout est réversible avec " +
            "Annuler.",
        controls = listOf(
            cmd("Double-clic sur un slot vide", "Crée un clip MIDI vide.", CLIP_MIDI),
            cmd("Mode Dessin", "Dessiner des notes à la souris.", DESSIN),
            cmd("Pré-écoute de l'éditeur MIDI", "Entendre les notes sélectionnées ou déplacées.", DESSIN),
            cmd("Édition › Annuler", "Revenir en arrière : l'édition MIDI est non destructive.", EDITION),
        ),
        steps = listOf(
            "Double-clique sur un slot vide de la piste du Drum Rack : un clip MIDI vide s'ouvre.",
            "Active la pré-écoute de l'éditeur, puis le mode Dessin dans la barre de contrôle.",
            "Dessine un kick sur chaque temps, un clap sur les temps 2 et 4, des charleys sur les contretemps.",
            "Désactive le mode Dessin, tire une note pour la déplacer, double-clique sur une autre pour la supprimer.",
        ),
        expected = "Un pattern d'une mesure qui tourne en boucle quand on lance le clip.",
        exerciseTitle = "Quatre patterns",
        exercise = listOf(
            "Crée quatre clips dans la même piste : base, variation, break (sans kick), montée.",
            "Lance-les l'un après l'autre en cliquant sur leurs boutons de lecture.",
        ),
        success = "Les quatre clips sonnent et s'enchaînent proprement.",
        mistakes = listOf(
            "Rester en mode Dessin pour déplacer des notes : désactive-le pour sélectionner et déplacer.",
            "Oublier la pré-écoute et dessiner à l'aveugle.",
        ),
        quiz = listOf(
            qz("Comment créer un clip MIDI vide en Session ?", listOf("Double-clic sur un slot vide d'une piste MIDI", "Glisser un MP3", "Menu Fichier"), 0,
                "Un double-clic sur un slot vide d'une piste MIDI crée un clip.", CLIP_MIDI),
            qz("Que permet la pré-écoute de l'éditeur MIDI ?", listOf("Entendre les notes sélectionnées ou déplacées", "Changer le tempo", "Exporter"), 0,
                "Le commutateur Pré-écoute permet d'entendre les notes quand on les sélectionne et les déplace.", DESSIN),
            qz("Mode Dessin désactivé, comment supprimer une note ?", listOf("Double-clic dessus", "Clic simple", "Touche Tab"), 0,
                "Les notes MIDI peuvent être ajoutées et supprimées par double-clic.", DESSIN),
            qz("Comment créer un clip MIDI en Arrangement ?", listOf("Double-clic sur l'affichage de la piste MIDI", "Touche Tab", "Menu Aide"), 0,
                "On peut double-cliquer sur l'affichage de piste d'une piste MIDI en écran Arrangement.", CLIP_MIDI),
        ),
        style = "Tribe : charleys serrés sur toutes les doubles-croches, accents à la vélocité dans la leçon suivante.",
    )

    private val m2l3 = ctLesson(
        M2, 3, "Quantifier, nuancer, faire groover", listOf(QUANTIF, DYNAMIQUE, GROOVES, POOL), 20,
        objective = "Rendre un pattern carré quand il le faut, puis vivant avec la vélocité et un groove.",
        explanation = "Sélectionner des notes puis Quantifier (Ctrl U / Cmd U) les cale sur la grille. Dans l'éditeur de dynamique (ligne Velocity), " +
            "on clique sur le marqueur d'une note et on le tire vers le haut ou le bas. Un groove (.agr) glissé du navigateur sur un clip " +
            "change son timing ; le pool de grooves règle Base, Quantif., Timing, Aléatoire et Dynamique, et Ampleur globale dose tous les " +
            "grooves.",
        controls = listOf(
            cmd("Quantifier", "Cale les notes sélectionnées (Ctrl U / Cmd U).", QUANTIF),
            cmd("Éditeur de dynamique (Velocity)", "Tirer les marqueurs pour changer la dynamique.", DYNAMIQUE),
            cmd("Fichiers de groove (.agr)", "À glisser du navigateur sur un clip.", GROOVES),
            cmd("Pool de grooves", "Base, Quantif., Timing, Aléatoire, Dynamique, Ampleur globale.", POOL),
        ),
        steps = listOf(
            "Sélectionne toutes les notes de ton pattern et quantifie-les (Ctrl U / Cmd U).",
            "Ouvre l'éditeur Velocity et baisse les charleys des contretemps, monte les accents.",
            "Glisse un groove du navigateur sur le clip pendant la lecture.",
            "Ouvre le pool de grooves et monte Timing, puis un peu d'Aléatoire.",
        ),
        expected = "Le même pattern sonne plus humain sans perdre la pulsation.",
        exerciseTitle = "Avant / après",
        exercise = listOf(
            "Duplique ton clip : garde une version sans groove et une avec groove + vélocités travaillées.",
            "Compare-les en les lançant tour à tour.",
        ),
        success = "La différence s'entend et le kick reste parfaitement calé.",
        mistakes = listOf(
            "Mettre l'Aléatoire très haut : le kick se décale et la transe se perd.",
            "Quantifier à 100 % un jeu volontairement décalé.",
        ),
        quiz = listOf(
            qz("Raccourci pour quantifier sous Windows ?", listOf("Ctrl U", "Ctrl Q", "Ctrl G"), 0,
                "Quantifier : Ctrl U (Win) / Cmd U (Mac).", QUANTIF),
            qz("Comment changer la dynamique d'une note ?", listOf("Tirer son marqueur dans l'éditeur Velocity", "Changer le tempo", "Touche Tab"), 0,
                "On clique sur le marqueur de la note dans la ligne Velocity et on le tire.", DYNAMIQUE),
            qz("Comment appliquer un groove ?", listOf("Le glisser du navigateur sur le clip", "Menu Fichier", "Le dessiner"), 0,
                "La façon la plus simple : glisser le groove sur le clip.", GROOVES),
            qz("Quel paramètre ajoute une fluctuation de timing ?", listOf("Aléatoire", "Base", "Ampleur globale"), 0,
                "Aléatoire règle l'ampleur de la fluctuation aléatoire de timing.", POOL),
        ),
    )

    // ---------------------------------------------------------------------
    // Module 3 — Créer ses samples
    // ---------------------------------------------------------------------
    private const val M3 = "abl11-m3"

    private val m3l1 = ctLesson(
        M3, 1, "Enregistrer un son et rééchantillonner", listOf(ENREG, ENREG_SESSION, RESAMPLING), 20,
        objective = "Enregistrer ta machine ou un micro dans un clip, puis rééchantillonner ce que joue Live.",
        explanation = "Une piste enregistre la source choisie dans sa section Entrées/Sorties (menu Affichage). On l'arme avec son bouton d'armement " +
            "; par défaut, l'entrée s'entend pendant l'enregistrement. En Session, règle la quantification globale sur autre chose que " +
            "None, puis clique sur le bouton d'enregistrement d'un slot vide de la piste armée ; un clic sur le bouton de lecture du clip " +
            "passe directement en boucle. Micro, guitare ou platine ont besoin d'un préampli. Le rééchantillonnage : choisir « Resampling " +
            "» comme entrée d'une piste audio y envoie la sortie Master de Live ; on enregistre ainsi un nouveau sample de ce qui joue, " +
            "sans écrêtage.",
        controls = listOf(
            cmd("Section Entrées/Sorties", "Choix de l'entrée de la piste (menu Affichage).", ENREG),
            cmd("Bouton d'armement", "Prépare la piste à l'enregistrement.", ENREG),
            cmd("Bouton d'enregistrement de slot", "Enregistre dans ce slot ; le bouton de lecture passe en boucle.", ENREG_SESSION),
            cmd("Entrée « Resampling »", "Enregistre la sortie Master de Live sur une piste audio.", RESAMPLING),
        ),
        steps = listOf(
            "Relie ta machine à l'entrée de ton interface, crée une piste audio et choisis cette entrée.",
            "Arme la piste et vérifie le niveau sans rouge.",
            "Clique sur le bouton d'enregistrement d'un slot vide, joue 4 ou 8 mesures, puis clique sur le bouton de lecture du clip.",
            "Crée une autre piste audio avec l'entrée Resampling, arme-la et enregistre quelques mesures de ton Set.",
        ),
        expected = "Deux nouveaux samples : un de ta machine, un rééchantillonné depuis Live.",
        exerciseTitle = "Ta banque de sons",
        exercise = listOf(
            "Enregistre trois sons de ta machine : un kick, une texture, une boucle.",
            "Rééchantillonne une boucle avec un effet puis supprime l'effet : le son reste gravé.",
        ),
        success = "Les samples apparaissent dans le Projet et rejouent sans ta machine.",
        mistakes = listOf(
            "Laisser la quantification globale sur None : les clips sont mal coupés.",
            "Enregistrer trop fort : le rouge de l'indicateur signale l'écrêtage.",
        ),
        quiz = listOf(
            qz("Que faut-il pour enregistrer un micro ?", listOf("Rien", "Une interface avec préampli ou un préampli externe", "Un Drum Rack"), 1,
                "Micros, guitares et platines ne sont pas au niveau ligne : il faut un préampli.", ENREG),
            qz("Que fait l'entrée Resampling ?", listOf("Elle enregistre la sortie Master de Live", "Elle importe un MP3", "Elle coupe la piste"), 0,
                "Resampling dirige la sortie Master vers la piste audio.", RESAMPLING),
            qz("D'où vient le signal enregistré en Resampling ?", listOf("De la sortie Master de Live", "Du micro", "Du métronome"), 0,
                "La sortie Master de Live peut être dirigée vers une piste audio et y être enregistrée.", RESAMPLING),
            qz("Quel réglage pour des clips bien coupés en Session ?", listOf("Quantification globale autre que None", "Tempo à 120", "Warp désactivé"), 0,
                "Réglez la quantification globale sur toute autre valeur que None.", ENREG_SESSION),
        ),
    )

    private val m3l2 = ctLesson(
        M3, 2, "Caler un sample au tempo avec le Warp", listOf(WARP, IMPORT, MODES_WARP), 20,
        objective = "Faire jouer n'importe quelle boucle au tempo du Set et choisir le bon mode de Warp.",
        explanation = "Le Warp change la vitesse de lecture sans changer la hauteur pour suivre le tempo. Son bouton est dans l'onglet Audio de la " +
            "fenêtre Clip : désactivé, l'échantillon joue à son tempo d'origine (utile pour un one-shot ou une voix). Les marqueurs Warp " +
            "verrouillent un point (un transitoire) sur la timeline : un double-clic dans l'échantillon en crée un, que l'on tire ensuite. " +
            "Le mode Beats préserve les transitoires : idéal pour les boucles de batterie et la musique électronique. Preserve garde les " +
            "divisions de l'échantillon comme limites.",
        controls = listOf(
            cmd("Commutateur Warp", "Synchronise le clip au tempo ou le laisse à son tempo.", WARP),
            cmd("Marqueurs Warp", "Double-clic dans l'échantillon pour en créer un.", IMPORT),
            cmd("Mode Beats", "Préserve les transitoires des boucles rythmiques.", MODES_WARP),
            cmd("Preserve, mode de bouclage", "Divisions préservées et bouclage entre transitoires.", MODES_WARP),
        ),
        steps = listOf(
            "Glisse une boucle dans une piste audio et double-clique dessus.",
            "Dans l'onglet Audio, vérifie que Warp est activé et que le mode est Beats.",
            "Change le tempo du Set : la boucle suit sans changer de hauteur.",
            "Ajoute un marqueur Warp sur un transitoire décalé et tire-le sur la grille.",
        ),
        expected = "La boucle joue au tempo du Set, sans décalage.",
        exerciseTitle = "Du 140 au 175",
        exercise = listOf(
            "Prends une boucle et fais-la jouer à 145 BPM (hardtek) puis 175 BPM (tribe).",
            "Essaie Preserve sur une grande division avec une transposition et garde le résultat qui te plaît.",
        ),
        success = "La boucle reste calée aux deux tempos et tu as un sample « abîmé » utilisable.",
        mistakes = listOf(
            "Laisser le Warp sur un one-shot de kick : sa queue s'étire inutilement.",
            "Choisir un mode inadapté pour une boucle de batterie au lieu de Beats.",
        ),
        quiz = listOf(
            qz("Que fait le Warp ?", listOf("Change la vitesse sans changer la hauteur", "Ajoute de la réverbération", "Coupe le son"), 0,
                "Le Warp change la vitesse de lecture sans changement de hauteur.", WARP),
            qz("Warp désactivé, le clip…", listOf("Suit le tempo du Set", "Joue à son tempo d'origine", "Ne joue plus"), 1,
                "L'échantillon est lu à son tempo d'origine.", WARP),
            qz("Quel mode pour une boucle de batterie ?", listOf("Beats", "Aucun", "Tous pareils"), 0,
                "Le mode Beats préserve les transitoires des boucles rythmiques.", MODES_WARP),
            qz("Comment ajouter un marqueur Warp ?", listOf("Double-clic dans l'échantillon", "Touche B", "Menu Aide"), 0,
                "Un double-clic dans l'échantillon crée un marqueur Warp.", IMPORT),
        ),
    )

    private val m3l3 = ctLesson(
        M3, 3, "Découper un sample : Simpler et Drum Rack", listOf(SIMPLER, SLICE, DECOUPE), 25,
        objective = "Transformer une boucle en sons jouables : tranches dans Simpler ou dans un Drum Rack.",
        explanation = "Simpler joue une région d'échantillon avec enveloppe, filtre, LFO et peut utiliser le Warp. On y glisse un échantillon du " +
            "navigateur ou un clip. Trois modes : Classic (mélodique, polyphonique par défaut), 1-Shot (une seule frappe, monophonique) et " +
            "Slice, qui découpe sans abîmer le fichier : par transitoires (jusqu'à 64 tranches), par temps, en régions égales ou à la " +
            "main. Autre méthode : clic droit sur un clip audio › « Découper en nouvelle piste MIDI » ; Live crée une piste MIDI avec un " +
            "Drum Rack qui contient les tranches et un clip qui les rejoue. Un Rack contient au plus 128 chaînes.",
        controls = listOf(
            cmd("Simpler › sélecteur de mode", "Classic, 1-Shot, Slice.", SIMPLER),
            cmd("Slice By", "Transient, Beat, Region, Manual.", SLICE),
            cmd("Menu contextuel du clip › Découper en nouvelle piste MIDI", "Crée Drum Rack + clip MIDI des tranches.", DECOUPE),
                    ),
        steps = listOf(
            "Glisse un Simpler sur une piste MIDI, puis dépose ta boucle enregistrée dans sa forme d'onde.",
            "Passe en mode Slice avec Slice By sur Transient, puis dessine des notes qui jouent les tranches dans un désordre rythmique.",
            "Sur un autre clip audio, clic droit › Découper en nouvelle piste MIDI, division à la double-croche.",
            "Dans le Drum Rack créé, remplace ou supprime des tranches et réécris le clip MIDI.",
        ),
        expected = "Deux instruments jouables fabriqués à partir de tes propres boucles.",
        exerciseTitle = "Remix de ta machine",
        exercise = listOf(
            "Découpe la boucle de ta machine et recompose un nouveau rythme sur 2 mesures.",
            "Ajoute une tranche jouée à l'envers ou transposée pour une variation acidcore.",
        ),
        success = "Le nouveau rythme ne ressemble plus à la boucle d'origine mais garde son grain.",
        mistakes = listOf(
            "Découper trop fin : au-delà de 128 tranches, Live refuse.",
            "Oublier le mode Slice et jouer toute la boucle sur chaque note.",
        ),
        quiz = listOf(
            qz("Quels sont les trois modes de Simpler ?", listOf("Classic, 1-Shot, Slice", "Beats, Tones, Texture", "Mono, Poly, Legato"), 0,
                "Simpler a trois modes de lecture : Classic, 1-Shot et Slice.", SIMPLER),
            qz("Combien de tranches maximum par transitoires dans Simpler ?", listOf("16", "64", "128"), 1,
                "En mode Transient, jusqu'à un maximum de 64 tranches.", SLICE),
            qz("Que crée « Découper en nouvelle piste MIDI » ?", listOf("Une piste MIDI avec Drum Rack et clip", "Un fichier MP3", "Une piste de retour"), 0,
                "Les tranches sont placées dans un Rack de batterie sur une nouvelle piste MIDI.", DECOUPE),
            qz("Combien de chaînes au plus dans un Rack ?", listOf("64", "128", "256"), 1,
                "Un Rack peut contenir un maximum de 128 chaînes.", DECOUPE),
        ),
        style = "Acidcore : tranches de ta propre machine, rejouées de travers et transposées.",
    )

    val modules: List<CourseModule> = listOf(
        CourseModule(
            M1, 1, "Prise en main",
            "Installation, son, fenêtre Info, barre de contrôle, navigateur, Session et Arrangement, pistes et clips.",
            "Se repérer dans Live et préparer un Set propre.",
            "La base de tout : un Set bien rangé se retrouve sur scène.",
            listOf(m1l1, m1l2, m1l3),
        ),
        CourseModule(
            M2, 2, "Rythmique à la souris",
            "Drum Rack, dessin de patterns, quantification, vélocité, grooves.",
            "Construire et faire vivre un rythme sans contrôleur.",
            "Kicks hardtek, charleys tribe : tout se dessine à la souris.",
            listOf(m2l1, m2l2, m2l3),
        ),
        CourseModule(
            M3, 3, "Créer ses samples",
            "Enregistrement, rééchantillonnage, Warp, Simpler et découpe.",
            "Fabriquer tes propres sons à partir de ta machine ou de Live.",
            "Des samples à toi, abîmés et recomposés, pour un son personnel.",
            listOf(m3l1, m3l2, m3l3),
        ),
    )
}
