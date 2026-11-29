package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule

/** Ableton Live 12 — modules 7 à 9 : arrangement, mixage et export, jouer en live. */
internal object AbletonLive12ModulesC {

    private val SESSION_ARR = abl12("7.5 Enregistrement de Sessions dans l'Arrangement", "183–184")
    private val CAPTURER_SCENE = abl12("7.4.3 Édition des scènes (Capturer et insérer Scène)", "183")
    private val DEPLACER = abl12("6.7 Déplacement et changement de taille des clips", "160")
    private val FONDUS = abl12("6.8 Fondus et fondus-enchaînés de clips audio", "161–162")
    private val ZONE = abl12("6.11 Emploi des commandes …Zone temporelle", "165–166")
    private val DIVISER = abl12("6.12 Division de clips", "166")
    private val CONSOLIDER = abl12("6.13 Consolidation de clips", "167")
    private val REPERES = abl12("6.4 Lancement de l'Arrangement avec les repères", "155–156")
    private val MELANGEUR = abl12("18.1 Le mélangeur de Live", "393–396")
    private val GROUPES = abl12("18.3 Pistes de groupe", "399–400")
    private val COMPRESSOR = abl12("28.9 Compressor", "558–559")
    private val SIDECHAIN = abl12("28.9.1 Paramètres de circuit de déclenchement (Sidechain)", "562–563")
    private val EXPORT = abl12("5.1.3 Exportation audio et vidéo", "121–123")
    private val EXPORT_OPTIONS = abl12("5.1.3.2 Options de conversion", "123–124")
    private val REUNIR = abl12("5.7 Réunion des fichiers externes", "144–145")
    private val LANCEMENT = abl12("16.1 Les commandes de lancement ; 16.2 Modes de lancement", "357–359")
    private val LEGATO = abl12("16.3 Mode Legato", "360")
    private val QUANTIF_LANCEMENT = abl12("16.4 Quantification de lancement de clip", "361")
    private val SCENES = abl12("7.2 Pistes et Scènes ; 7.2.1 Tempo et mesure de scène", "175–177")
    private val ACTIONS = abl12("16.7 Actions suivantes", "364–367")
    private val TELECOMMANDE = abl12("33. Télécommande par MIDI et par touche ; 33.1 Télécommande par MIDI", "850–851")
    private val MAP_MIDI = abl12("33.2.1 Affectation de télécommande MIDI", "855–856")
    private val MAP_TOUCHES = abl12("33.2.5 Télécommande par le clavier de l'ordinateur", "859")
    private val CROSSFADER = abl12("18.5 Emploi du crossfader de Live", "403–404")

    // ---------------------------------------------------------------------
    // Module 7 — Arranger un morceau
    // ---------------------------------------------------------------------
    private const val M7 = "abl12-m7"

    private val m7l1 = ctLesson(
        M7, 1, "Improviser en Session, enregistrer dans l'Arrangement", listOf(SESSION_ARR, CAPTURER_SCENE), 20,
        objective = "Passer de la boucle au morceau : jouer tes clips et laisser Live écrire l'Arrangement.",
        explanation = "Avec le bouton d'enregistrement d'Arrangement de la barre de contrôle actif, Live enregistre dans l'Arrangement tout ce " +
            "que tu fais en Session : clips lancés, changements de leurs propriétés, mouvements de mixage et de périphériques (automation), " +
            "changements de tempo et de mesure inclus dans le nom des scènes. On arrête en recliquant sur le bouton ou en arrêtant la lecture. " +
            "Aucun audio n'est créé : ce sont des copies de clips, placées au bon moment. Pendant que tu cherches, « Capturer et insérer Scène » " +
            "copie les clips qui tournent dans une nouvelle scène sans coupure.",
        controls = listOf(
            cmd("Bouton d'enregistrement d'Arrangement", "Enregistre ton jeu de Session dans l'Arrangement.", SESSION_ARR),
            cmd("Capturer et insérer Scène", "Fige les clips en cours dans une nouvelle scène.", CAPTURER_SCENE),
            cmd("Retour à l'Arrangement", "Rend la main à l'Arrangement après un clip de Session.", SESSION_ARR),
        ),
        steps = listOf(
            "Prépare en Session 4 scènes : intro, montée, drop, break.",
            "Active le bouton d'enregistrement d'Arrangement et lance la lecture.",
            "Lance tes scènes et tes clips pendant 3 à 5 minutes, en bougeant filtres et volumes.",
            "Arrête, puis passe à l'écran Arrangement pour voir ton morceau.",
        ),
        expected = "Un premier jet de morceau complet dans l'Arrangement.",
        exerciseTitle = "Jam enregistrée",
        exercise = listOf(
            "Enregistre une jam de 5 minutes sans t'arrêter.",
            "Pendant la jam, utilise Capturer et insérer Scène sur un moment réussi.",
        ),
        success = "L'Arrangement contient ta jam, automation comprise.",
        mistakes = listOf(
            "Croire que l'enregistrement crée de l'audio : ce sont des clips.",
            "Oublier que lancer un clip de Session arrête l'Arrangement sur cette piste.",
        ),
        quiz = listOf(
            qz("Que n'enregistre PAS l'enregistrement Session → Arrangement ?", listOf("Les clips lancés", "Les mouvements de mixage", "De nouvelles données audio"), 2,
                "L'enregistrement n'a pas créé de nouvelles données audio, uniquement des clips.", SESSION_ARR),
            qz("Comment terminer l'enregistrement ?", listOf("Recliquer sur le bouton ou arrêter la lecture", "Fermer Live", "Touche A"), 0,
                "Appuyez à nouveau sur le bouton d'enregistrement d'Arrangement, ou arrêtez la lecture.", SESSION_ARR),
            qz("Que fait Capturer et insérer Scène ?", listOf("Copie les clips en cours dans une nouvelle scène", "Exporte en WAV", "Supprime la scène"), 0,
                "Elle place des copies des clips en train de tourner dans une nouvelle scène.", CAPTURER_SCENE),
            qz("Les changements de tempo inclus dans le nom des scènes sont-ils enregistrés ?", listOf("Oui", "Non", "Seulement en MIDI"), 0,
                "Les changements de tempo et de mesure inclus dans le nom des scènes sont enregistrés.", SESSION_ARR),
        ),
    )

    private val m7l2 = ctLesson(
        M7, 2, "Éditer l'Arrangement à la souris", listOf(DEPLACER, FONDUS, ZONE, DIVISER, CONSOLIDER), 25,
        objective = "Couper, déplacer, rallonger, fondre et consolider des clips pour structurer le morceau.",
        explanation = "Tirer un clip le déplace ; tirer son bord droit ou gauche change sa longueur. Les clips audio ont des poignées de fondu " +
            "sur leurs bords (piste assez déployée) : on règle la durée et la courbe ; tirer une poignée au-delà du clip voisin crée un fondu " +
            "enchaîné. Diviser (Ctrl E / Cmd E, ou clic droit) coupe un clip à l'endroit cliqué ou isole la sélection. Consolider (Ctrl J / " +
            "Cmd J) réunit des clips adjacents en un seul nouveau clip. Les commandes « Zone temporelle » (Dupliquer, Supprimer, Insérer " +
            "Silence…) agissent sur toutes les pistes : idéal pour allonger un drop ou insérer un break.",
        controls = listOf(
            cmd("Bords d'un clip", "Tirer pour raccourcir ou rallonger.", DEPLACER),
            cmd("Poignées de fondu", "Fondu entrant/sortant et fondu enchaîné.", FONDUS),
            cmd("Diviser (Ctrl E / Cmd E)", "Coupe le clip au point cliqué.", DIVISER),
            cmd("Consolider (Ctrl J / Cmd J)", "Réunit des clips en un seul.", CONSOLIDER),
            cmd("Dupliquer / Supprimer Zone temporelle, Insérer Silence", "Allonger ou raccourcir tout le morceau.", ZONE),
        ),
        steps = listOf(
            "Dans l'Arrangement, déplace un clip mal placé en le tirant.",
            "Clique au milieu d'un long clip et divise-le (clic droit › Diviser), puis supprime un morceau pour créer un trou.",
            "Sélectionne 8 mesures de drop sur toutes les pistes et choisis Dupliquer Zone temporelle.",
            "Ajoute un fondu sortant sur la fin d'un clip audio avec sa poignée de fondu.",
        ),
        expected = "Un morceau structuré, sans clic aux coupures, avec un drop rallongé.",
        exerciseTitle = "Structure free party",
        exercise = listOf(
            "Construis : intro 16 mesures, montée 16, drop 32, break 16, drop 32, outro 16.",
            "Consolide les clips de batterie du premier drop en une seule boucle.",
        ),
        success = "La structure se lit d'un coup d'œil dans l'Arrangement.",
        mistakes = listOf(
            "Utiliser Supprimer Zone temporelle en croyant ne toucher qu'une piste : toutes sont raccourcies.",
            "Couper un clip audio sans fondu : un clic peut s'entendre.",
        ),
        quiz = listOf(
            qz("Raccourci de Diviser sous Windows ?", listOf("Ctrl E", "Ctrl J", "Ctrl U"), 0,
                "Ctrl E (Win) / Cmd E (Mac) divise le clip.", DIVISER),
            qz("Que fait Consolider ?", listOf("Réunit des clips adjacents en un seul", "Exporte le morceau", "Supprime les clips"), 0,
                "La commande Consolider réunit plusieurs clips adjacents en un seul nouveau clip.", CONSOLIDER),
            qz("Comment créer un fondu enchaîné ?", listOf("Tirer une poignée de fondu au-delà du clip adjacent", "Double-clic sur la piste", "Touche F seule"), 0,
                "Tirez une poignée de fondu au-delà du bord du clip adjacent.", FONDUS),
            qz("Dupliquer Zone temporelle…", listOf("Allonge l'Arrangement de la durée de la sélection", "Ne touche qu'une piste", "Exporte la zone"), 0,
                "L'Arrangement est allongé de la durée de la sélection.", ZONE),
        ),
    )

    private val m7l3 = ctLesson(
        M7, 3, "Repères et boucle de travail", listOf(REPERES), 15,
        objective = "Poser des repères sur les parties du morceau pour naviguer et lancer la lecture où tu veux.",
        explanation = "Le bouton Set ajoute un repère dans la zone de scrub, en temps réel pendant la lecture (quantifié selon la quantification " +
            "globale) ou, à l'arrêt, au marqueur d'insertion. On peut aussi faire clic droit › Ajouter Repère ou passer par le menu Créer. " +
            "Cliquer sur un repère y saute ; les boutons Repère précédent / suivant naviguent. Quand un repère est sélectionné, Set devient " +
            "Del pour le supprimer.",
        controls = listOf(
            cmd("Bouton Set / Del", "Ajoute un repère ou supprime le repère sélectionné.", REPERES),
            cmd("Repère précédent / suivant", "Navigation dans le morceau.", REPERES),
            cmd("Clic sur un repère", "Lance la lecture à cet endroit.", REPERES),
        ),
        steps = listOf(
            "Place le marqueur d'insertion au début du drop et clique sur Set.",
            "Fais de même pour l'intro, la montée, le break et l'outro.",
            "Utilise les boutons Repère précédent / suivant pour vérifier l'ordre des parties.",
            "Pendant la lecture, clique sur les repères pour sauter d'une partie à l'autre.",
        ),
        expected = "Un repère par partie, cliquable.",
        exerciseTitle = "Navigation express",
        exercise = listOf(
            "Pose 6 repères, un par partie de ton morceau.",
            "Retravaille uniquement le break en lançant la lecture depuis son repère.",
        ),
        success = "Tu sautes à n'importe quelle partie en un clic.",
        mistakes = listOf(
            "Oublier que, en lecture, le repère est quantifié selon la quantification globale.",
            "Chercher à supprimer un repère sans le sélectionner : Set ne devient Del qu'avec un repère sélectionné.",
        ),
        quiz = listOf(
            qz("Quel bouton ajoute un repère ?", listOf("Set", "Map", "KEY"), 0,
                "Le bouton Set permet d'ajouter des repères.", REPERES),
            qz("Pendant la lecture, un repère ajouté est…", listOf("Quantifié selon la quantification globale", "Toujours sur le premier temps", "Supprimé"), 0,
                "Les repères sont quantifiés selon la quantification globale de lancement.", REPERES),
            qz("Que devient Set quand un repère est sélectionné ?", listOf("Del", "Rec", "Loop"), 0,
                "Le bouton Set se transforme en bouton Del.", REPERES),
            qz("Comment sauter à un repère ?", listOf("Cliquer dessus", "Double-clic sur le tempo", "Touche B"), 0,
                "Vous pouvez sauter à un repère en cliquant dessus.", REPERES),
        ),
    )

    // ---------------------------------------------------------------------
    // Module 8 — Mixer et exporter
    // ---------------------------------------------------------------------
    private const val M8 = "abl12-m8"

    private val m8l1 = ctLesson(
        M8, 1, "Le mélangeur et les groupes", listOf(MELANGEUR, GROUPES), 20,
        objective = "Équilibrer les niveaux et regrouper les pistes pour mixer plus simplement.",
        explanation = "Le mélangeur apparaît sous les clips en Session (commutateur de fenêtre Mélangeur en bas à droite) et dans les " +
            "commandes de piste en Arrangement. Pour chaque piste : indicateur de niveau (crête et RMS), volume, panoramique (clic sur son " +
            "triangle pour le recentrer), activateur (coupe la piste), Solo, armement. Plusieurs pistes sélectionnées se règlent ensemble. " +
            "Grouper Pistes (menu Édition) crée une piste de groupe : elle ne joue pas de clips mais a son mélangeur et ses effets, et les " +
            "pistes du groupe y sont routées automatiquement.",
        controls = listOf(
            cmd("Volume, panoramique, activateur, Solo", "Commandes de chaque piste.", MELANGEUR),
            cmd("Indicateur de niveau", "Crête (changements brusques) et RMS (sonie).", MELANGEUR),
            cmd("Édition › Grouper Pistes", "Crée une piste de groupe.", GROUPES),
        ),
        steps = listOf(
            "Affiche le mélangeur en Session avec son commutateur en bas à droite.",
            "Monte le kick seul, puis ajoute la basse, puis le reste, en surveillant l'indicateur de niveau.",
            "Sélectionne toutes les pistes de percussions et choisis Grouper Pistes.",
            "Baisse le groupe d'un seul geste et compare avec le kick.",
        ),
        expected = "Un mix équilibré et un groupe Percussions qui se règle d'un seul fader.",
        exerciseTitle = "Mix kick d'abord",
        exercise = listOf(
            "Fais un mix complet en partant du kick seul, sans dépasser le rouge sur la piste Main.",
            "Crée deux groupes : Batterie et Synthés.",
        ),
        success = "Le kick domine, rien ne sature et deux faders suffisent à équilibrer le morceau.",
        mistakes = listOf(
            "Tout monter pour entendre plus fort : on finit par saturer la sortie.",
            "Oublier qu'une piste en Solo coupe toutes les autres.",
        ),
        quiz = listOf(
            qz("Que montre l'indicateur RMS ?", listOf("Une meilleure idée de l'intensité perçue", "Les changements brusques", "Le tempo"), 0,
                "Les indicateurs RMS donnent une meilleure impression de l'intensité du son.", MELANGEUR),
            qz("Comment recentrer le panoramique ?", listOf("Clic sur son triangle", "Double-clic sur le clip", "Touche S"), 0,
                "Cliquez sur le triangle associé pour ramener la commande au centre.", MELANGEUR),
            qz("Une piste de groupe peut-elle contenir des clips ?", listOf("Oui", "Non", "Seulement MIDI"), 1,
                "Les pistes de groupe ne peuvent pas directement contenir de clips.", GROUPES),
            qz("Où trouve-t-on Grouper Pistes ?", listOf("Menu Édition", "Menu Aide", "Navigateur"), 0,
                "Exécutez la commande Grouper Pistes du menu Édition.", GROUPES),
        ),
    )

    private val m8l2 = ctLesson(
        M8, 2, "Compresser et sidechain : faire de la place au kick", listOf(COMPRESSOR, SIDECHAIN), 25,
        objective = "Comprendre Threshold et Ratio, puis faire « pomper » la basse au rythme du kick.",
        explanation = "Un compresseur baisse le gain au-dessus d'un seuil (Threshold) selon un taux (Ratio) : à 3:1, 3 dB de plus en entrée " +
            "donnent 1 dB en sortie ; Ratio 1 = pas de compression. Plus de 6 dB de réduction environ change fortement le son. Output ou " +
            "Makeup compensent le niveau. En sidechain (section déployée avec le bouton de la barre de titre), le compresseur est déclenché " +
            "par un autre signal : on choisit la piste du kick dans les sélecteurs, Dry/Wet à 100 % ; le kick ne s'entend pas par ce chemin, " +
            "il ne fait que déclencher. Makeup n'est pas disponible avec une sidechain externe.",
        controls = listOf(
            cmd("Threshold, Ratio", "Seuil et taux de compression.", COMPRESSOR),
            cmd("Output, Makeup", "Compensation de niveau.", COMPRESSOR),
            cmd("Sidechain : bouton, sélecteurs, Gain, Dry/Wet", "Déclenchement par une autre piste.", SIDECHAIN),
        ),
        steps = listOf(
            "Glisse un Compressor sur la piste de basse et déploie-le avec le bouton de sa barre de titre.",
            "Active Sidechain et choisis la piste du kick dans les sélecteurs, Dry/Wet à 100 %.",
            "Baisse Threshold jusqu'à voir la réduction de gain à chaque kick, monte Ratio.",
            "Ajuste Output pour retrouver le niveau, en écoutant kick et basse ensemble.",
        ),
        expected = "La basse se baisse brièvement à chaque kick : le kick ressort.",
        exerciseTitle = "Pompe hardtek",
        exercise = listOf(
            "Fais pomper la basse et une nappe sur le kick, plus fort sur la nappe.",
            "Compare avec et sans en désactivant le Compressor.",
        ),
        success = "Le kick est plus net sans monter son volume.",
        mistakes = listOf(
            "Compresser trop (plus de 6 dB) sur la piste Main : la dynamique est détruite.",
            "Chercher Makeup avec une sidechain externe : il n'est pas disponible.",
        ),
        quiz = listOf(
            qz("Avec un Ratio de 3, +6 dB au-dessus du seuil donnent en sortie…", listOf("+2 dB", "+6 dB", "+3 dB"), 0,
                "Si le signal au-dessus du seuil augmente de 6 dB, la sortie n'augmente que de 2 dB.", COMPRESSOR),
            qz("Un Ratio de 1 signifie…", listOf("Aucune compression", "Compression maximale", "Sidechain active"), 0,
                "Un taux de 1 équivaut à une absence de compression.", COMPRESSOR),
            qz("Le signal de sidechain s'entend-il dans le mix ?", listOf("Non, il ne fait que déclencher", "Oui, plus fort", "Seulement en mono"), 0,
                "L'audio de la sidechain n'est qu'un déclencheur et n'est jamais entendu.", SIDECHAIN),
            qz("Makeup est-il disponible avec une sidechain externe ?", listOf("Non", "Oui", "Seulement à 100 %"), 0,
                "La compensation automatique n'est pas disponible avec une sidechain externe.", SIDECHAIN),
        ),
        style = "Hardtek : basse et nappes qui pompent sur le kick.",
    )

    private val m8l3 = ctLesson(
        M8, 3, "Exporter ton morceau et sauvegarder tout", listOf(EXPORT, EXPORT_OPTIONS, REUNIR), 20,
        objective = "Créer un fichier WAV de ton morceau ou de tes pistes séparées, et un Projet complet.",
        explanation = "Fichier › Exporter Audio/Vidéo convertit ce que tu entends. Le sélecteur de piste propose Main (exactement ce que tu " +
            "écoutes), Toutes les pistes individuelles (un fichier par piste, même longueur, pour un autre logiciel), les pistes sélectionnées " +
            "ou une seule piste. Sélectionner une zone dans l'Arrangement avant d'exporter règle début et longueur. Options : Normaliser, " +
            "Convertir en mono, fréquence, Encoder en PCM (WAV, AIFF ou FLAC, sans perte), résolution et dithering. Fichier › Réunir et " +
            "sauvegarder copie dans le Projet tous les fichiers utilisés, pour ne rien perdre en changeant d'ordinateur.",
        controls = listOf(
            cmd("Fichier › Exporter Audio/Vidéo", "Fenêtre d'export.", EXPORT),
            cmd("Piste à convertir", "Main, toutes les pistes, pistes sélectionnées, une piste.", EXPORT),
            cmd("Normaliser, PCM (WAV/AIFF/FLAC), résolution", "Options de conversion.", EXPORT_OPTIONS),
            cmd("Fichier › Réunir et sauvegarder", "Copie tous les fichiers dans le Projet.", REUNIR),
        ),
        steps = listOf(
            "Dans l'Arrangement, sélectionne tout le morceau du début à la fin.",
            "Ouvre Fichier › Exporter Audio/Vidéo, choisis Main et le format WAV.",
            "Exporte une deuxième fois avec « Toutes les pistes individuelles » dans un autre dossier.",
            "Fais Fichier › Réunir et sauvegarder.",
        ),
        expected = "Un WAV du morceau, un WAV par piste et un Projet autonome.",
        exerciseTitle = "Prêt à partager",
        exercise = listOf(
            "Exporte ton morceau en WAV et écoute-le en dehors de Live.",
            "Publie un extrait dans les Lives de l'app (fichier de 25 Mo max).",
        ),
        success = "Le WAV contient exactement ce que tu entendais dans Live.",
        mistakes = listOf(
            "Exporter un clip de Session coupé : le fichier ne contient que ce que tu entendais.",
            "Oublier Réunir et sauvegarder avant de copier le Projet sur un autre ordinateur.",
        ),
        quiz = listOf(
            qz("Quelle option exporte un fichier par piste ?", listOf("Toutes les pistes individuelles", "Main", "Convertir en mono"), 0,
                "Live crée un échantillon séparé pour chaque piste, tous de même longueur.", EXPORT),
            qz("Comment régler vite début et longueur de l'export ?", listOf("Sélectionner une zone dans l'Arrangement avant", "Changer le tempo", "Touche Tab"), 0,
                "Sélectionnez une zone de temps dans l'Arrangement avant d'exporter.", EXPORT),
            qz("Quels formats sans perte (PCM) ?", listOf("WAV, AIFF, FLAC", "MP3 uniquement", "MIDI"), 0,
                "Les formats WAV, AIFF et FLAC sont disponibles pour l'exportation en PCM.", EXPORT_OPTIONS),
            qz("Que fait Réunir et sauvegarder ?", listOf("Copie dans le Projet les fichiers externes utilisés", "Efface les clips", "Exporte en MP3"), 0,
                "Elle réunit et sauvegarde tous les fichiers externes auxquels le Set fait référence.", REUNIR),
        ),
    )

    // ---------------------------------------------------------------------
    // Module 9 — Jouer en live
    // ---------------------------------------------------------------------
    private const val M9 = "abl12-m9"

    private val m9l1 = ctLesson(
        M9, 1, "Lancer les clips : modes, quantification, Legato", listOf(LANCEMENT, LEGATO, QUANTIF_LANCEMENT), 20,
        objective = "Régler comment chaque clip réagit au lancement pour jouer sans décrochage.",
        explanation = "Les réglages de lancement sont dans le panneau de lancement de la fenêtre Clip (clips de Session seulement). Modes : " +
            "Trigger (on lance, le relâchement est ignoré), Gate (joue tant que c'est enfoncé), Toggle (un clic lance, le suivant arrête), " +
            "Repeat (relance en boucle à la vitesse de quantification tant qu'on maintient). La quantification de clip recale le départ : None, " +
            "Global (celle de la barre de contrôle) ou une valeur. Le mode Legato reprend la position de lecture du clip qui jouait sur la piste : " +
            "parfait pour un break et retour sans perdre la synchro.",
        controls = listOf(
            cmd("Mode de lancement", "Trigger, Gate, Toggle, Repeat.", LANCEMENT),
            cmd("Quantification de clip", "None, Global ou une valeur.", QUANTIF_LANCEMENT),
            cmd("Legato", "Reprend la position de lecture de la piste.", LEGATO),
        ),
        steps = listOf(
            "Double-clique sur un clip de Session et ouvre son panneau de lancement.",
            "Mets un clip de roulement de caisse en Gate : il ne joue que tant que tu maintiens le clic.",
            "Mets un clip de stab en Repeat pour un effet de répétition.",
            "Active Legato sur les variations d'une même piste et passe de l'une à l'autre.",
        ),
        expected = "Des clips qui réagissent chacun à leur façon, toujours en place.",
        exerciseTitle = "Jeu à la souris",
        exercise = listOf(
            "Prépare un roulement en Gate et un stab en Repeat, et joue-les sur ton drop.",
            "Fais un break de 2 mesures en Legato et reviens sur la boucle principale.",
        ),
        success = "Aucun décrochage de rythme pendant le jeu.",
        mistakes = listOf(
            "Laisser la quantification sur None : les clips partent hors temps.",
            "Utiliser Legato avec des échantillons différents sans RAM : des décrochages peuvent s'entendre.",
        ),
        quiz = listOf(
            qz("Quel mode joue le clip tant qu'on maintient le clic ?", listOf("Gate", "Trigger", "Toggle"), 0,
                "Gate : l'enfoncement lance le clip, le relâchement l'arrête.", LANCEMENT),
            qz("Que fait le mode Repeat ?", listOf("Relance le clip à la vitesse de quantification tant qu'on maintient", "Arrête le clip", "Inverse le clip"), 0,
                "Tant que le bouton est enfoncé, le clip est déclenché en boucle à la vitesse de quantification.", LANCEMENT),
            qz("Que fait Legato ?", listOf("Reprend la position de lecture du clip précédent de la piste", "Ralentit le clip", "Coupe la piste"), 0,
                "Un clip en Legato reprend la position de lecture de l'autre clip de la piste.", LEGATO),
            qz("Pour utiliser la quantification de la barre de contrôle, on choisit…", listOf("Global", "None", "1 Bar"), 0,
                "Choisissez « Global » pour utiliser la quantification globale.", QUANTIF_LANCEMENT),
        ),
    )

    private val m9l2 = ctLesson(
        M9, 2, "Scènes et Actions suivantes", listOf(SCENES, ACTIONS), 25,
        objective = "Organiser le live en scènes et laisser les clips s'enchaîner tout seuls avec les Actions suivantes.",
        explanation = "Les rangées de la Session sont des scènes : le bouton de lancement de scène (colonne de la piste Main) lance tous les " +
            "clips de la rangée, et la scène suivante est sélectionnée automatiquement. Une scène peut avoir son propre tempo et sa mesure " +
            "(en tirant le bord gauche de l'en-tête de la piste Main). Les Actions suivantes (bouton Follow Action, désactivé par défaut) " +
            "définissent ce qui se passe après un clip dans son groupe (clips en slots successifs) : deux actions A et B avec Chance A/B, par " +
            "exemple Next (suivant), Play Again, Any, No Action ; l'instant d'action vaut une mesure par défaut. Des actions existent aussi pour " +
            "les scènes.",
        controls = listOf(
            cmd("Bouton de lancement de scène", "Lance toute la rangée.", SCENES),
            cmd("Tempo et mesure de scène", "Changer de tempo en lançant une scène.", SCENES),
            cmd("Follow Action, A/B, Chance A/B", "Enchaînement automatique des clips.", ACTIONS),
            cmd("Instant d'Action Suivante", "Quand l'action se produit (1 mesure par défaut).", ACTIONS),
        ),
        steps = listOf(
            "Range ton morceau en scènes : intro, montée, drop, break, drop 2. Renomme-les.",
            "Donne un tempo différent à une scène de transition (ex. 145 puis 175).",
            "Sur 4 variations de charleys placées l'une sous l'autre, active Follow Action, A = Next à 100 %.",
            "Sur une autre piste, essaie A = Any avec une Chance plus faible pour un jeu aléatoire.",
        ),
        expected = "Un live qui avance scène par scène et des variations qui tournent toutes seules.",
        exerciseTitle = "Live autonome",
        exercise = listOf(
            "Construis un set de 6 scènes et joue-le de haut en bas sans toucher aux clips.",
            "Ajoute des Actions suivantes sur une piste de percussions pour qu'elle change toutes les 4 mesures.",
        ),
        success = "Tu n'as plus qu'à lancer les scènes et tourner tes macros.",
        mistakes = listOf(
            "Laisser des slots vides entre les clips d'un groupe : ils forment deux groupes séparés.",
            "Oublier d'activer le bouton Follow Action (désactivé par défaut).",
        ),
        quiz = listOf(
            qz("Où sont les boutons de lancement de scène ?", listOf("Dans la colonne de la piste Main", "Dans le navigateur", "Dans la fenêtre Clip"), 0,
                "Les boutons de lancement de scène se trouvent dans la colonne de la piste Main.", SCENES),
            qz("Qu'est-ce qu'un groupe pour les Actions suivantes ?", listOf("Des clips en slots successifs sur la même piste", "Une piste de groupe", "Une scène"), 0,
                "Un groupe est défini par des clips placés dans des slots successifs sur la même piste.", ACTIONS),
            qz("Le bouton Follow Action est-il actif par défaut ?", listOf("Non", "Oui", "Seulement pour les scènes"), 0,
                "Ce bouton est désactivé par défaut.", ACTIONS),
            qz("Que se passe-t-il avec Chance A = 100 % et B = 0 % ?", listOf("L'action A se produit à chaque fois", "Jamais d'action", "Au hasard"), 0,
                "L'Action Suivante A se produira à chaque lancement.", ACTIONS),
        ),
        style = "Tribe : enchaînements de percussions automatiques, scènes à 175.",
    )

    private val m9l3 = ctLesson(
        M9, 3, "Clavier, contrôleur et crossfader", listOf(TELECOMMANDE, MAP_MIDI, MAP_TOUCHES, CROSSFADER), 20,
        objective = "Libérer la souris sur scène : affecter des touches ou un contrôleur MIDI, et utiliser le crossfader.",
        explanation = "Presque toutes les commandes se télécommandent. Mode d'affectation aux touches : bouton KEY en haut à droite ; les " +
            "éléments affectables passent en rouge ; on clique sur une commande, on presse une touche, on ressort par KEY. Mode MIDI : bouton " +
            "MIDI (éléments en bleu), on clique puis on touche le contrôleur ; le contrôleur doit d'abord être configuré dans l'onglet Link, " +
            "Tempo & MIDI des Réglages. Une note MIDI affectée ne joue plus l'instrument. Le crossfader (menu Affichage › Commandes du " +
            "mélangeur) fond entre les pistes affectées à A et à B, avec sept courbes au clic droit.",
        controls = listOf(
            cmd("Bouton KEY", "Affecter des touches de l'ordinateur (rouge).", MAP_TOUCHES),
            cmd("Bouton MIDI", "Affecter un contrôleur MIDI (bleu).", MAP_MIDI),
            cmd("Réglages › Link, Tempo & MIDI", "Déclarer ses surfaces de contrôle.", TELECOMMANDE),
            cmd("Crossfader et affectation A/B", "Transition entre groupes de pistes ; 7 courbes.", CROSSFADER),
        ),
        steps = listOf(
            "Clique sur KEY, clique sur le bouton de lancement de ta première scène, presse la touche 1. Fais de même pour les autres scènes.",
            "Affecte une touche au bouton d'activation de la piste de basse pour la couper en live.",
            "Ressors du mode KEY et teste tes touches pendant la lecture.",
            "Affiche le crossfader, affecte la batterie à A et les synthés à B, puis glisse de l'un à l'autre.",
        ),
        expected = "Ton live se joue au clavier, avec un crossfader pour les transitions.",
        exerciseTitle = "Set prêt pour la scène",
        exercise = listOf(
            "Affecte 6 scènes, 4 coupures de pistes et 2 macros à des touches ou à ton contrôleur.",
            "Joue ton set de 15 minutes sans toucher la souris.",
        ),
        success = "Tout le set se joue sans la souris.",
        mistakes = listOf(
            "Affecter une note MIDI de ton clavier à un clip : elle ne joue plus l'instrument.",
            "Oublier de sortir du mode KEY ou MIDI avant de jouer.",
        ),
        quiz = listOf(
            qz("En mode KEY, les éléments affectables sont…", listOf("En rouge", "En bleu", "En violet"), 0,
                "Ils sont surlignés en rouge en mode d'affectation aux touches.", MAP_TOUCHES),
            qz("En mode MIDI, ils sont…", listOf("En bleu", "En rouge", "En vert"), 0,
                "Les éléments télécommandables sont surlignés en bleu.", MAP_MIDI),
            qz("Que devient une note MIDI affectée à un clip ?", listOf("Elle ne joue plus l'instrument", "Elle joue deux fois", "Rien ne change"), 0,
                "Les notes affectées à la télécommande ne peuvent plus servir d'entrée aux pistes MIDI.", TELECOMMANDE),
            qz("Combien de courbes de crossfader ?", listOf("Sept", "Deux", "Une"), 0,
                "Sept courbes de crossfade sont disponibles au clic droit.", CROSSFADER),
        ),
    )

    val modules: List<CourseModule> = listOf(
        CourseModule(
            M7, 7, "Arranger un morceau",
            "Session vers Arrangement, édition des clips, repères.",
            "Transformer tes boucles en morceau structuré.",
            "Structures free party : intro, montées, drops, breaks.",
            listOf(m7l1, m7l2, m7l3),
        ),
        CourseModule(
            M8, 8, "Mixer et exporter",
            "Mélangeur, groupes, compression et sidechain, export WAV, Réunir et sauvegarder.",
            "Un mix propre et un fichier prêt à partager.",
            "Kick devant, basse qui pompe, export pour le partage.",
            listOf(m8l1, m8l2, m8l3),
        ),
        CourseModule(
            M9, 9, "Jouer en live",
            "Modes de lancement, Legato, scènes, Actions suivantes, télécommande, crossfader.",
            "Préparer et jouer un set complet.",
            "Un live hardtek/tribe joué en scènes, sans la souris.",
            listOf(m9l1, m9l2, m9l3),
        ),
    )
}
