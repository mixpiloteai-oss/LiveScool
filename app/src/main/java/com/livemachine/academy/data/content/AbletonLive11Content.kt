package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule
import com.livemachine.academy.data.model.ManualDoc
import com.livemachine.academy.data.model.ManualRef

/** Référence au manuel de référence Ableton Live 11 (version française ; pages imprimées = pages du PDF). */
internal fun abl11(chapter: String, pages: String) = ManualRef(chapter, pages, ManualDoc.ABLETON_LIVE_11_MANUAL)

/**
 * Ableton Live 11 (Suite) — cours complet à la souris : prise en main, rythmique, samples, mélodie, sound design,
 * effets, arrangement, mixage et export, jeu en live.
 *
 * Source unique : manuel de référence Live 11 (11.2.10) en français (Ableton), fichier docs/manual/ableton-live-11-fr.pdf,
 * téléchargé depuis le site d'Ableton. Identifiants préfixés « abl11- ».
 */
object AbletonLive11Content {
    const val note =
        "Parcours rédigé d'après le manuel de référence officiel d'Ableton Live 11 (version 11.2.10), en français (pages imprimées = " +
            "pages du PDF). Tout se fait à la souris ; un contrôleur ou le clavier ne sont présentés qu'au dernier module. Wavetable n'existe " +
            "que dans l'édition Suite ; certaines éditions (Intro, Lite) n'ont pas tous les périphériques. Push, Max for Live, MPE et vidéo " +
            "ne sont pas enseignés."
    const val sourcesLabel = "Ableton — Manuel de référence Live 11 (11.2.10), version française (931 p.), chapitres 2 à 29."

    val modules: List<CourseModule> = AbletonLive11ModulesA.modules + AbletonLive11ModulesB.modules + AbletonLive11ModulesC.modules

    private val BARRE = abl11("6.2 Transport ; mode Dessin de la barre de contrôle", "119, 205")
    private val NAVIGATEUR = abl11("4.1 Le navigateur", "51")
    private val ECRANS = abl11("4.3 Arrangement et Session", "52–53")
    private val CLIP = abl11("4.8 Périphériques et Mixer", "59–61")
    private val DESSIN = abl11("10.2 L'éditeur de notes MIDI (mode Dessin)", "205")
    private val DRUM_RACK = abl11("20.6.1 Panneau des pads", "369")
    private val SIMPLER = abl11("26.8 Simpler ; 26.8.1 Modes de lecture", "652–654")
    private val MACROS = abl11("20.7 Emploi des macro-commandes", "371–373")
    private val MELANGEUR = abl11("16.1 Le mélangeur de Live", "291–293")
    private val RETOURS = abl11("16.4 Pistes de retour et piste Master", "299–300")
    private val EXPORT = abl11("5.3.3 Exportation audio et vidéo", "88–90")
    private val LANCEMENT = abl11("14.2 Modes de lancement", "260")
    private val SCENES = abl11("7.2 Pistes et Scènes", "146–147")
    private val KEY = abl11("29.2.5 Télécommande par le clavier de l'ordinateur", "738")

    val sections: List<MachineSection> = listOf(
        MachineSection(
            "Fenêtre de Live",
            "Barre de contrôle en haut, navigateur à gauche, écran Session ou Arrangement au centre, fenêtres Clip et Périphériques en bas.",
            listOf(
                cmd("Barre de contrôle", "Lecture, Stop, Tempo, mode Dessin.", BARRE),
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
                cmd("Mode Dessin", "Dessiner des notes à la souris.", DESSIN),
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
                cmd("Fichier › Exporter Audio/Vidéo", "Master ou pistes séparées.", EXPORT),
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
