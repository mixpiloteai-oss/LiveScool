package com.livemachine.academy.data.model

import com.livemachine.academy.data.content.MachineSection

/**
 * Une machine enseignée : son parcours, sa fiche, ses défis et ses commandes à repérer.
 * Les identifiants de modules/leçons doivent être uniques entre machines
 * (la progression est stockée par identifiant).
 */
data class MachineProfile(
    val id: String,
    val name: String,
    val manufacturer: String,
    val shortDescription: String,
    /** Précisions sur le modèle et les sources (affichées sur la fiche). */
    val note: String,
    /** Documents officiels utilisés, ou message demandant le manuel. */
    val sourcesLabel: String,
    val modules: List<CourseModule>,
    val sections: List<MachineSection> = emptyList(),
    val identifiableControls: List<IdentifiableControl> = emptyList(),
    val challenges: List<StyleChallenge> = emptyList(),
    /** Ateliers de création musicale guidés, propres à la machine. */
    val workshops: List<CreativeWorkshop> = emptyList(),
    /** Préfixe des identifiants de progression de la machine ("" = machine historique, l'Electribe). */
    val progressPrefix: String = "",
    val category: MachineCategory = MachineCategory.GROOVEBOX,
    /** Type précis affiché sur la fiche (ex. « Sampler de performance »). */
    val kind: String = category.label,
    /** Styles musicaux travaillés avec cette machine. */
    val styles: List<String> = emptyList(),
    /** Intérêt pédagogique (fiche de présentation générale, pas une leçon). */
    val pedagogy: String = "",
    /** Usage en live (présentation générale). */
    val liveUse: String = "",
    /** Manuels officiels du modèle exact, à déposer dans docs/manual/ (jamais versionnés). */
    val manuals: List<ManualSpec> = emptyList(),
) {
    val fullName: String get() = "$manufacturer $name"
    val lessons: List<Lesson> get() = modules.flatMap { it.lessons }
    val hasCourse: Boolean get() = lessons.isNotEmpty()
    /** « Type · catégorie », sans répéter la catégorie quand le type la contient déjà. */
    val typeLabel: String get() = if (kind.contains(category.label, ignoreCase = true)) kind else "$kind · ${category.label}"
    val courseStatusLabel: String get() = if (hasCourse) "Cours disponible" else PENDING_COURSE_LABEL

    companion object {
        const val PENDING_COURSE_LABEL = "Cours en attente du manuel officiel"
    }
}

/** Catégories du catalogue. */
enum class MachineCategory(val label: String) {
    GROOVEBOX("Groovebox"),
    SAMPLER("Sampler"),
    DRUM_MACHINE("Boîte à rythmes"),
    SYNTH("Synthétiseur"),
    SEQUENCER("Séquenceur"),
    HYBRID("Machine hybride"),
    SOFTWARE("Logiciel"),
}

/**
 * Manuel officiel attendu pour UN modèle exact.
 * [fileName] : nom du PDF à déposer dans docs/manual/ ; [title] : document du fabricant à fournir.
 */
data class ManualSpec(val fileName: String, val title: String)

// ---- Articles devant le nom d'une machine (élision française) ----
// « l'Electribe », « de l'OP-1 field », « ton Hydrasynth Desktop », « la Digitakt II » ; logiciel sans article :
// « Live 12 », « de Live 12 », « ton Live 12 ».
private fun MachineProfile.startsWithVowel(): Boolean =
    name.firstOrNull()?.lowercaseChar()?.let { it in "aeiouyhàâäéèêëîïôöùûü" } == true

private fun String.cap(cap: Boolean) = if (cap) replaceFirstChar { it.uppercaseChar() } else this

/** « la Digitakt II », « l'Electribe Sampler 2 », « Ableton Live 12 ». */
fun MachineProfile.theName(cap: Boolean = false): String = when {
    category == MachineCategory.SOFTWARE -> name
    startsWithVowel() -> "l'$name".cap(cap)
    else -> "la $name".cap(cap)
}

/** « de la Digitakt II », « de l'Electribe Sampler 2 », « d'Ableton Live 12 ». */
fun MachineProfile.ofName(cap: Boolean = false): String = when {
    category == MachineCategory.SOFTWARE -> (if (startsWithVowel()) "d'$name" else "de $name").cap(cap)
    startsWithVowel() -> "de l'$name".cap(cap)
    else -> "de la $name".cap(cap)
}

/** « ta Digitakt II », « ton Electribe Sampler 2 », « ton Live 12 » (logiciel : masculin). */
fun MachineProfile.yourName(cap: Boolean = false): String =
    (if (startsWithVowel() || category == MachineCategory.SOFTWARE) "ton $name" else "ta $name").cap(cap)

/** « ma Digitakt II », « mon Electribe Sampler 2 », « mon Live 12 ». */
fun MachineProfile.myName(cap: Boolean = false): String =
    (if (startsWithVowel() || category == MachineCategory.SOFTWARE) "mon $name" else "ma $name").cap(cap)
