package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule
import com.livemachine.academy.data.model.ManualDoc
import com.livemachine.academy.data.model.ManualRef

/** Référence au manuel de référence Ableton Live 12 (version française ; pages imprimées = pages du PDF). */
internal fun abl12(chapter: String, pages: String) = ManualRef(chapter, pages, ManualDoc.ABLETON_LIVE_12_MANUAL)

/**
 * Ableton Live 12 (Suite) — cours complet à la souris : prise en main, rythmique, samples, mélodie, sound design,
 * effets, arrangement, mixage et export, jeu en live.
 *
 * Source unique : manuel de référence Live 12 en français (Ableton), fichier docs/manual/ableton-live-12-fr.pdf,
 * téléchargé depuis le site d'Ableton. Identifiants préfixés « abl12- ».
 */
object AbletonLive12Content {
    const val note =
        "Parcours rédigé d'après le manuel de référence officiel d'Ableton Live 12, en français (pages imprimées = pages du PDF). " +
            "Tout se fait à la souris ; un contrôleur ou le clavier ne sont présentés qu'au dernier module. Les instruments utilisés " +
            "(Drum Rack, Simpler, Drift) et les effets cités sont fournis avec Live 12 ; certaines éditions (Intro, Lite) n'ont pas tous " +
            "les périphériques. Push, Max for Live, MPE, vidéo et Stem Separation ne sont pas enseignés."
    const val sourcesLabel = "Ableton — Manuel de référence Live 12, version française (1032 p.), chapitres 2 à 33."

    val modules: List<CourseModule> = AbletonLive12ModulesA.modules + AbletonLive12ModulesB.modules + AbletonLive12ModulesC.modules

    private val BARRE = abl12("3.1 La barre de contrôle", "28–29")
    private val NAVIGATEUR = abl12("3.3 Le navigateur", "30–31")
    private val ECRANS = abl12("3.6 Arrangement et Session", "33–35")
    private val CLIP = abl12("3.12 Fenêtre Clip et Périphériques", "43–44")
    private val DESSIN = abl12("10.4.1 Mode Dessin", "247–248")
    private val DRUM_RACK = abl12("24.6.1 Panneau des pads", "486")
    private val SIMPLER = abl12("30.11 Simpler", "779–781")
    private val MACROS = abl12("24.7 Emploi des macro-commandes", "488–489")
    private val MELANGEUR = abl12("18.1 Le mélangeur de Live", "393–396")
    private val RETOURS = abl12("18.4 Pistes de retour et piste Main", "401–402")
    private val EXPORT = abl12("5.1.3 Exportation audio et vidéo", "121–123")
    private val LANCEMENT = abl12("16.2 Modes de lancement", "359")
    private val SCENES = abl12("7.2 Pistes et Scènes", "175–177")
    private val KEY = abl12("33.2.5 Télécommande par le clavier de l'ordinateur", "859")

    val sections: List<MachineSection> = listOf(
        MachineSection(
            "Fenêtre de Live",
            "Barre de contrôle en haut, navigateur à gauche, écran Session ou Arrangement au centre, fenêtres Clip et Périphériques en bas.",
            listOf(
                cmd("Barre de contrôle", "Transport, tempo, métronome, boucle, mode Dessin, sélecteur d'écran.", BARRE),
                cmd("Navigateur", "Sons, instruments, effets, presets et dossiers.", NAVIGATEUR),
                cmd("Sélecteurs Session / Arrangement", "Grille de clips ou timeline.", ECRANS),
                cmd("Fenêtres Clip et Périphériques", "Réglages du clip et chaîne de la piste.", CLIP),
            ),
            ECRANS,
        ),
        MachineSection(
            "Créer à la souris",
            "Mode Dessin pour les notes, Drum Rack pour la batterie, Simpler pour jouer un sample, Racks et macros pour le son.",
            listOf(
                cmd("Mode Dessin (B)", "Dessiner des notes et de l'automation.", DESSIN),
                cmd("Drum Rack › pads", "Un pad = une note ; on y glisse des sons.", DRUM_RACK),
                cmd("Simpler", "Classic, 1-Shot, Slice.", SIMPLER),
                cmd("Macros", "Plusieurs paramètres sur un bouton.", MACROS),
            ),
            DESSIN,
        ),
        MachineSection(
            "Mixer et exporter",
            "Mélangeur par piste, pistes de retour pour les effets partagés, export WAV.",
            listOf(
                cmd("Volume, panoramique, Solo, activateur", "Commandes de chaque piste.", MELANGEUR),
                cmd("Send / pistes de retour", "Réverbe et délai partagés.", RETOURS),
                cmd("Fichier › Exporter Audio/Vidéo", "Main ou pistes séparées.", EXPORT),
            ),
            MELANGEUR,
        ),
        MachineSection(
            "Jouer en live",
            "Scènes lancées de haut en bas, modes de lancement des clips, affectations au clavier.",
            listOf(
                cmd("Lancement de scène", "Lance toute une rangée de clips.", SCENES),
                cmd("Modes Trigger / Gate / Toggle / Repeat", "Réaction du clip au lancement.", LANCEMENT),
                cmd("Bouton KEY", "Affecter des touches de l'ordinateur.", KEY),
            ),
            SCENES,
        ),
    )
}
