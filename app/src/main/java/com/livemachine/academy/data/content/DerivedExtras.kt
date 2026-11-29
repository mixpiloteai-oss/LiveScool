package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.CourseModule
import com.livemachine.academy.data.model.IdentifiableControl
import com.livemachine.academy.data.model.MachineProfile
import com.livemachine.academy.data.model.MusicStyle
import com.livemachine.academy.data.model.StyleChallenge

/**
 * Commandes photo et défis par style construits uniquement à partir du contenu déjà vérifié d'un cours :
 * - commandes photo = commandes de la fiche (chacune cite sa page du manuel) ;
 * - défis = exercices de leçon qui visent un style (étapes, critère et références de la leçon).
 * Rien n'est inventé : aucune nouvelle information machine n'est ajoutée.
 */
internal object DerivedExtras {
    /** Défis retenus au plus par style. */
    private const val PER_STYLE = 2

    fun photoControls(prefix: String, sections: List<MachineSection>): List<IdentifiableControl> =
        sections.flatMap { it.controls }
            .filter { it.manualRef != null }
            .distinctBy { it.name }
            .mapIndexed { i, c -> IdentifiableControl("${prefix}photo-${i + 1}", c.name, c.role, c.manualRef!!) }

    fun challenges(modules: List<CourseModule>): List<StyleChallenge> {
        val all = modules.flatMap { m -> m.lessons }.mapNotNull { lesson ->
            val ex = lesson.exercise ?: return@mapNotNull null
            val style = styleOf(ex.styleHint) ?: return@mapNotNull null
            StyleChallenge(
                id = "${lesson.id}-defi",
                style = style,
                title = ex.title,
                requiredModuleId = lesson.moduleId,
                goal = listOfNotNull(lesson.objective, ex.styleHint).joinToString(" — "),
                steps = ex.instructions,
                successCriteria = ex.successCriteria,
                manualRefs = lesson.manualRefs,
            )
        }
        return MusicStyle.entries.flatMap { s -> all.filter { it.style == s }.take(PER_STYLE) }
    }

    /** Style principal : le premier nommé dans l'indication de style de l'exercice. */
    fun styleOf(hint: String?): MusicStyle? {
        val head = hint?.substringBefore(':')?.lowercase() ?: return null
        val found = listOf(
            "hardtek" to MusicStyle.HARDTEK,
            "tribe" to MusicStyle.TRIBE,
            "acid" to MusicStyle.ACIDCORE,
            "mental" to MusicStyle.MENTALCORE,
        ).mapNotNull { (k, s) -> head.indexOf(k).takeIf { it >= 0 }?.let { it to s } }
        return found.minByOrNull { it.first }?.second
    }

    /** Ajoute commandes photo et défis à une machine qui n'en a pas encore. */
    fun complete(machine: MachineProfile): MachineProfile = machine.copy(
        identifiableControls = machine.identifiableControls.ifEmpty { photoControls(machine.progressPrefix, machine.sections) },
        challenges = machine.challenges.ifEmpty { challenges(machine.modules) },
    )
}
