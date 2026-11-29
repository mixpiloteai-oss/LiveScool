package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.MusicStyle

/**
 * Profil musical d'un style pour construire des défis différents : mots-clés qui orientent le choix des leçons
 * (cherchés dans le texte des leçons vérifiées), tempo indicatif, structure du morceau et contrainte créative.
 * Ce sont des repères musicaux, jamais des fonctions de machine : les gestes viennent toujours des leçons citées.
 */
data class StyleProfile(
    val tempo: String,
    val keywords: List<String>,
    val structure: List<String>,
    val constraint: String,
)

object StyleProfiles {
    private val profiles: Map<MusicStyle, StyleProfile> = mapOf(
        MusicStyle.HARDTEK to StyleProfile(
            "environ 150 à 165 BPM",
            listOf("kick", "grosse caisse", "saturation", "distorsion", "drive", "basse", "accent", "volume"),
            listOf("Intro : 16 mesures de kick seul.", "Montée : 8 mesures où tu ouvres le son petit à petit.",
                "Drop : 32 mesures, kick + basse à fond.", "Break : 8 mesures sans kick, puis retour du drop."),
            "Le kick ne s'arrête jamais plus de 8 mesures.",
        ),
        MusicStyle.TRIBE to StyleProfile(
            "environ 170 à 180 BPM",
            listOf("percussion", "tom", "charley", "hi-hat", "pas", "step", "pattern", "variation", "swing", "accent"),
            listOf("Boucle de base : 1 mesure de percussions qui tourne.", "Variations : change un seul élément toutes les 8 mesures.",
                "Roulement : 4 mesures de percussions serrées.", "Retour à la boucle de base."),
            "Tout le morceau repose sur la même boucle d'une mesure : seules les variations changent.",
        ),
        MusicStyle.ACIDCORE to StyleProfile(
            "environ 170 à 190 BPM",
            listOf("acid", "résonance", "filtre", "cutoff", "coupure", "slide", "glide", "accent", "env"),
            listOf("Kick rapide seul : 8 mesures.", "Entrée de la ligne acide, filtre fermé : 16 mesures.",
                "Ouverture du filtre et de la résonance : 16 mesures.", "Coupure nette puis reprise."),
            "La ligne acide ne change jamais de notes : tout passe par le filtre et les accents.",
        ),
        MusicStyle.MENTALCORE to StyleProfile(
            "environ 180 à 200 BPM",
            listOf("rapide", "vitesse", "distorsion", "saturation", "arpège", "arpeggiator", "tempo", "kick"),
            listOf("Kick très rapide : 8 mesures.", "Montée de tension : 16 mesures qui se densifient.",
                "Explosion : 16 mesures au maximum.", "Fin abrupte sur un temps fort."),
            "Pas de répit : aucune pause de plus de 2 mesures.",
        ),
        MusicStyle.TRIBECORE to StyleProfile(
            "environ 180 à 200 BPM",
            listOf("tom", "percussion", "distorsion", "saturation", "pattern", "kick", "accent"),
            listOf("Toms et percussions seuls : 8 mesures.", "Entrée du kick saturé : 16 mesures.",
                "Section la plus dense : 16 mesures.", "Retour aux percussions seules."),
            "Les percussions mènent : le kick arrive après elles.",
        ),
        MusicStyle.TECHNO to StyleProfile(
            "environ 125 à 140 BPM",
            listOf("boucle", "loop", "mute", "filtre", "automation", "scène", "pattern", "motion", "chaîn"),
            listOf("Boucle minimale : 16 mesures.", "Ajout d'un élément toutes les 16 mesures.",
                "Retrait d'éléments un par un.", "Retour au minimum."),
            "Une seule boucle de base : le morceau avance par ajouts et retraits.",
        ),
        MusicStyle.ACID_TECHNO to StyleProfile(
            "environ 135 à 145 BPM",
            listOf("acid", "résonance", "filtre", "slide", "accent", "boucle", "mute"),
            listOf("Kick et charleys : 16 mesures.", "Ligne acide filtrée : 32 mesures qui évoluent lentement.",
                "Pic de résonance : 8 mesures.", "Redescente du filtre."),
            "Le filtre bouge en continu, jamais par à-coups.",
        ),
        MusicStyle.INDUSTRIAL to StyleProfile(
            "environ 130 à 150 BPM",
            listOf("bruit", "noise", "métal", "distorsion", "saturation", "bitcrush", "texture", "sample"),
            listOf("Texture bruitiste seule : 8 mesures.", "Rythme lourd et froid : 16 mesures.",
                "Saturation maximale : 16 mesures.", "Retour à la texture."),
            "Au moins un son doit être volontairement abîmé (bruit, saturation ou réduction).",
        ),
        MusicStyle.HOUSE to StyleProfile(
            "environ 120 à 128 BPM",
            listOf("swing", "groove", "accord", "charley", "hi-hat", "clap", "basse"),
            listOf("Kick, clap et charleys : 16 mesures.", "Entrée de la basse et des accords : 32 mesures.",
                "Break avec accords seuls : 8 mesures.", "Retour du groove complet."),
            "Le groove doit balancer : utilise le swing ou décale légèrement les charleys.",
        ),
        MusicStyle.ELECTRO to StyleProfile(
            "environ 125 à 135 BPM",
            listOf("synth", "oscillat", "lfo", "modulation", "arpège", "basse", "pattern"),
            listOf("Rythme sec : 8 mesures.", "Ligne de synthé qui se module : 16 mesures.",
                "Variation rythmique : 8 mesures.", "Reprise complète."),
            "Un son doit bouger tout le temps grâce à une modulation.",
        ),
        MusicStyle.BREAKBEAT to StyleProfile(
            "environ 125 à 140 BPM",
            listOf("découp", "slice", "sample", "break", "groove", "swing", "pad"),
            listOf("Break de batterie : 8 mesures.", "Break recoupé et réorganisé : 16 mesures.",
                "Basse par-dessus : 16 mesures.", "Fin sur le break d'origine."),
            "Le rythme ne suit pas un kick régulier : il vient d'un break découpé ou recomposé.",
        ),
        MusicStyle.DRUM_AND_BASS to StyleProfile(
            "environ 170 à 175 BPM",
            listOf("break", "découp", "slice", "basse", "rapide", "sample"),
            listOf("Intro atmosphérique : 16 mesures.", "Break rapide et basse : 32 mesures.",
                "Coupure de 4 mesures.", "Reprise plus chargée."),
            "La basse joue sur un rythme deux fois plus lent que la batterie.",
        ),
        MusicStyle.HIPHOP_LOFI to StyleProfile(
            "environ 80 à 95 BPM",
            listOf("sample", "découp", "swing", "groove", "pad", "vinyl", "filtre"),
            listOf("Boucle de sample : 8 mesures.", "Batterie swinguée : 16 mesures.",
                "Variation : 8 mesures.", "Fin en filtrant la boucle."),
            "Tout part d'un sample que tu as enregistré ou découpé toi-même.",
        ),
        MusicStyle.TRANCE to StyleProfile(
            "environ 135 à 145 BPM",
            listOf("arpège", "arpeggiator", "accord", "delay", "reverb", "montée", "filtre"),
            listOf("Intro : 16 mesures.", "Arpège qui s'ouvre : 16 mesures.",
                "Break sans kick : 16 mesures.", "Drop avec l'arpège plein."),
            "La montée dure au moins 16 mesures avant le drop.",
        ),
        MusicStyle.AMBIENT to StyleProfile(
            "tempo libre ou lent",
            listOf("reverb", "delay", "texture", "enveloppe", "release", "nappe", "long", "lfo"),
            listOf("Nappe seule : 1 minute.", "Évolution lente d'un paramètre : 1 minute.",
                "Disparition progressive."),
            "Aucun kick : tout passe par les textures et leur évolution.",
        ),
        MusicStyle.EXPERIMENTAL to StyleProfile(
            "tempo libre",
            listOf("aléatoire", "random", "probabilit", "modulation", "lfo", "patch", "bruit"),
            listOf("Un son trouvé par hasard : 30 secondes.", "Tu le transformes en direct : 1 minute.",
                "Fin inattendue."),
            "Au moins un paramètre bouge seul (aléatoire, probabilité ou modulation).",
        ),
        MusicStyle.FREE_PARTY to StyleProfile(
            "le tempo de ton set",
            listOf("scène", "transition", "enchaîn", "live", "mute", "pattern", "chaîn", "performance"),
            listOf("Entrée en douceur : 16 mesures.", "Montée vers le pic : 32 mesures.",
                "Transition vers une autre partie sans arrêter le son.", "Pic final."),
            "Le son ne s'arrête jamais : chaque transition se fait en jouant.",
        ),
    )

    fun of(style: MusicStyle): StyleProfile = profiles.getValue(style)
}
