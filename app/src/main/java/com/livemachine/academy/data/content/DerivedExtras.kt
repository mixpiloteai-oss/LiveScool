package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.IdentifiableControl
import com.livemachine.academy.data.model.MachineProfile
import com.livemachine.academy.data.model.MusicStyle
import com.livemachine.academy.data.model.StyleChallenge

/**
 * Commandes photo et défis par style construits uniquement à partir du contenu déjà vérifié d'un cours :
 * - commandes photo = commandes de la fiche (chacune cite sa page du manuel) ;
 * - défis = un par style, enchaînant 3 exercices de leçon vérifiés (étapes, critères et références des leçons).
 * Rien n'est inventé : aucune nouvelle information machine n'est ajoutée.
 */
internal object DerivedExtras {
    fun photoControls(prefix: String, sections: List<MachineSection>): List<IdentifiableControl> =
        sections.flatMap { it.controls }
            .filter { it.manualRef != null }
            .distinctBy { it.name }
            .mapIndexed { i, c -> IdentifiableControl("${prefix}photo-${i + 1}", c.name, c.role, c.manualRef!!) }

    /** Mots qui désignent chaque style dans les indications d'exercice et les conseils de style. */
    private val keywords = mapOf(
        MusicStyle.HARDTEK to "hardtek",
        MusicStyle.TRIBE to "tribe",
        MusicStyle.ACIDCORE to "acid",
        MusicStyle.MENTALCORE to "mental",
    )

    private const val PARTS = 3

    /**
     * Un défi par style : un mini-morceau qui enchaîne [PARTS] exercices vérifiés pris dans des modules différents.
     * Choix des exercices, dans l'ordre : ceux qui citent le style, puis ceux des modules conseillés pour ce style
     * ([MachineStyles]), puis les derniers modules du parcours.
     */
    fun challenges(machine: MachineProfile): List<StyleChallenge> {
        val lessons = machine.modules.flatMap { it.lessons }.filter { it.exercise != null }
        if (lessons.isEmpty()) return emptyList()
        val moduleNumber = machine.modules.associate { it.id to it.number }
        val guides = MachineStyles.of(machine)
        return MusicStyle.entries.map { style ->
            val key = keywords.getValue(style)
            val citing = lessons.filter { it.exercise?.styleHint?.lowercase()?.contains(key) == true }
            val guide = guides.firstOrNull { it.style.lowercase().contains(key) }
            val advised = machine.modules.filter { m -> guide?.howTo?.lowercase()?.contains(m.title.lowercase()) == true }
                .flatMap { m -> lessons.filter { it.moduleId == m.id } }
            val chosen = mutableListOf<com.livemachine.academy.data.model.Lesson>()
            (citing + advised + lessons.reversed()).forEach { l ->
                if (chosen.size < PARTS && chosen.none { it.moduleId == l.moduleId }) chosen += l
            }
            chosen.sortBy { moduleNumber[it.moduleId] ?: 0 }
            val last = chosen.last()
            StyleChallenge(
                id = "${machine.progressPrefix}defi-${style.name.lowercase()}",
                style = style,
                title = "Défi ${style.label} : ${chosen.joinToString(" + ") { it.exercise!!.title }}",
                requiredModuleId = last.moduleId,
                goal = (guide?.role?.let { "$it " } ?: "") +
                    "Enchaîne ces exercices dans un même morceau d'au moins 2 minutes, joué d'une traite.",
                steps = chosen.flatMapIndexed { i, l ->
                    val ex = l.exercise!!
                    listOf("Partie ${i + 1} — ${ex.title} (module ${moduleNumber[l.moduleId]}, leçon « ${l.title} »)") +
                        ex.instructions.map { "   $it" }
                } + "Joue l'ensemble sans t'arrêter, en ${style.label.lowercase()}.",
                successCriteria = chosen.joinToString(" ") { it.exercise!!.successCriteria } +
                    " Le morceau tient 2 minutes sans coupure.",
                manualRefs = chosen.flatMap { it.manualRefs }.distinct(),
            )
        }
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
        challenges = machine.challenges.ifEmpty { challenges(machine) },
    )
}
