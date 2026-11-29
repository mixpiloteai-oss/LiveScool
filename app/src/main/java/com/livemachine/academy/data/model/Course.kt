package com.livemachine.academy.data.model

/**
 * Niveau de fiabilité d'un contenu pédagogique.
 *
 * Règle du projet : un contenu ne passe en [VERIFIED] que s'il a été vérifié
 * dans le manuel officiel de l'Electribe Sampler et qu'il cite ses pages.
 */
enum class ContentStatus {
    /** Le manuel officiel n'a pas encore été fourni : rien n'est rédigé. */
    AWAITING_MANUAL,

    /** Rédigé, mais les références au manuel ne sont pas encore vérifiées. */
    DRAFT,

    /** Vérifié dans le manuel officiel, avec ses pages. */
    VERIFIED,
}

/** Documents officiels (Korg, Novation) utilisés comme sources, avec leurs pages valides. */
enum class ManualDoc(val label: String, val validPages: IntRange) {
    /** Manuel d'utilisation electribe/electribe sampler (2015), partie française. */
    OWNERS_MANUAL("Manuel", 20..38),

    /** electribe sampler Parameter Guide (2016), en anglais. */
    PARAMETER_GUIDE("Guide des paramètres", 3..19),

    /** Novation Circuit Tracks — Guide d'utilisation, Version 2, en français. */
    CIRCUIT_TRACKS_GUIDE("Guide Circuit Tracks", 6..108),

    /** Elektron Digitakt II — User Manual, OS 1.17 (en anglais). */
    DIGITAKT_II_MANUAL("Manuel Digitakt II", 10..118),

    /** Arturia DrumBrute Impact — Manuel utilisateur v1.0 (FR, 2018) ; pages imprimées (PDF = page + 6). */
    DRUMBRUTE_IMPACT_MANUAL("Manuel DrumBrute Impact", 4..108),

    /** Arturia MiniBrute 2S — Manuel utilisateur v1.0 (FR) ; pages imprimées (PDF = page + 6). */
    MINIBRUTE_2S_MANUAL("Manuel MiniBrute 2S", 6..170),

    /** Elektron Octatrack MKII — User Manual, OS 1.40C (en anglais) ; pages imprimées = PDF. */
    OCTATRACK_MKII_MANUAL("Manuel Octatrack MKII", 10..148),

    /** Moog DFAM — Manual (Moog 2017, en anglais) ; pages imprimées = PDF. */
    DFAM_MANUAL("Manuel DFAM", 6..41),

    /** Sequential Take 5 — User's Guide v2.0 (mai 2025, en anglais) ; pages imprimées (PDF = page + 9). */
    TAKE5_GUIDE("Guide Take 5", 1..76),

    /** Synthstrom Deluge — Official Guidebook OS 4.1.0 (en anglais) ; pages imprimées (PDF = page + 6). */
    DELUGE_GUIDE("Guide Deluge", 2..332),

    /** Roland SP-404MKII — Manuel de référence (FR, version logicielle 2.00 ou ultérieure) ; pages imprimées = PDF. */
    SP404MKII_MANUAL("Manuel de référence SP-404MKII", 2..139),

    /** Roland TR-8S — Mode d'emploi (FR, 2018) ; pages imprimées = PDF. */
    TR8S_MANUAL("Mode d'emploi TR-8S", 2..24),

    /** Behringer TD-3 — Quick Start Guide V 5.0 (multilingue) ; pages imprimées (le PDF montre 2 pages par feuille). */
    TD3_GUIDE("Quick Start Guide TD-3", 2..107),

    /** ASM Hydrasynth — Owner's Manual Version 2.0 (Keyboard / Desktop, EN) ; pages imprimées = PDF. */
    HYDRASYNTH_MANUAL("Manuel Hydrasynth", 2..121),

    /** Teenage Engineering OP-1 field — User guide, firmware 1.7.0 (REV 10, EN) ; pages du PDF (non numérotées). */
    OP1_FIELD_GUIDE("Guide OP-1 field", 2..70),

    /** Manuel de référence Ableton Live 12, version française (pages imprimées = PDF). */
    ABLETON_LIVE_12_MANUAL("Manuel Ableton Live 12", 1..1032),

    /** Manuel de référence Ableton Live 11 (version 11.2.10), version française (pages imprimées = PDF). */
    ABLETON_LIVE_11_MANUAL("Manuel Ableton Live 11", 1..931),
}

/** Référence vers un document officiel (chapitre + pages). */
data class ManualRef(
    val chapter: String,
    val pages: String,
    val doc: ManualDoc = ManualDoc.OWNERS_MANUAL,
)

/** Une commande physique de la machine (bouton, potentiomètre, combinaison). */
data class MachineControl(
    val name: String,
    val role: String,
    val manualRef: ManualRef? = null,
)

data class Exercise(
    val id: String,
    val lessonId: String,
    val title: String,
    val instructions: List<String>,
    val successCriteria: String,
    /** Lien éventuel avec un style visé (mentalcore, tribe, hardtek…). */
    val styleHint: String? = null,
)

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val manualRef: ManualRef? = null,
) {
    init {
        require(options.size >= 2) { "Une question doit proposer au moins deux réponses." }
        require(correctIndex in options.indices) { "Index de bonne réponse invalide." }
    }
}

/**
 * Une leçon suit toujours la même structure :
 * objectif, explication simple, commandes, étapes sur la vraie machine,
 * résultat attendu, exercice, erreurs fréquentes, quiz.
 */
data class Lesson(
    val id: String,
    val moduleId: String,
    val order: Int,
    val title: String,
    val status: ContentStatus = ContentStatus.AWAITING_MANUAL,
    val manualRefs: List<ManualRef> = emptyList(),
    val durationMinutes: Int? = null,
    val objective: String? = null,
    val explanation: String? = null,
    val controls: List<MachineControl> = emptyList(),
    val steps: List<String> = emptyList(),
    val expectedResult: String? = null,
    val exercise: Exercise? = null,
    val commonMistakes: List<String> = emptyList(),
    val quiz: List<QuizQuestion> = emptyList(),
    /** Commandes de la fiche photo (ids de [IdentifiableControl]) à repérer pour cette leçon. */
    val photoControls: List<String> = emptyList(),
)

data class CourseModule(
    val id: String,
    val number: Int,
    val title: String,
    val summary: String,
    /** Ce que l'utilisateur saura faire sur sa machine à la fin du module. */
    val goal: String,
    /** En quoi le module sert les styles visés. */
    val styleFocus: String,
    val lessons: List<Lesson>,
)

data class GlossaryTerm(
    val term: String,
    val definition: String,
    val category: GlossaryCategory,
    val manualRef: ManualRef? = null,
    /** Machine concernée ; null = notion générale, affichée pour toutes les machines. */
    val machineId: String? = null,
)

enum class GlossaryCategory(val label: String) {
    MACHINE("Machine"),
    SOUND("Son & synthèse"),
    SEQUENCING("Séquence"),
    LIVE("Live"),
    STYLE("Styles"),
}
