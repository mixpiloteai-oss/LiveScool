package com.livemachine.academy.data.content

import com.livemachine.academy.data.model.yourName
import com.livemachine.academy.data.model.IdentifiableControl
import com.livemachine.academy.data.model.Lesson
import com.livemachine.academy.data.model.MachineProfile
import com.livemachine.academy.data.model.MusicStyle
import com.livemachine.academy.data.model.StyleChallenge

/**
 * Commandes photo et défis par style construits uniquement à partir du contenu déjà vérifié d'un cours :
 * - commandes photo = commandes de la fiche (chacune cite sa page du manuel) ;
 * - défis = un par style, enchaînant 3 leçons vérifiées : commandes (avec page), réglages, exercice et critères de chaque leçon.
 * Rien n'est inventé : aucune nouvelle information machine n'est ajoutée.
 */
internal object DerivedExtras {
    fun photoControls(prefix: String, sections: List<MachineSection>): List<IdentifiableControl> =
        sections.flatMap { it.controls }
            .filter { it.manualRef != null }
            .distinctBy { it.name }
            .mapIndexed { i, c -> IdentifiableControl("${prefix}photo-${i + 1}", c.name, c.role, c.manualRef!!) }

    private const val PARTS = 3

    /** Texte d'une leçon dans lequel on cherche les mots-clés d'un style. */
    private fun lessonText(l: Lesson): String = listOfNotNull(
        l.title, l.objective, l.explanation, l.expectedResult, l.exercise?.title, l.exercise?.styleHint,
    ).plus(l.steps).plus(l.controls.map { it.name + " " + it.role }).plus(l.exercise?.instructions.orEmpty())
        .joinToString(" ").lowercase()

    /** Pertinence d'une leçon pour un style : style cité, module conseillé, mots-clés présents. */
    private fun score(l: Lesson, style: MusicStyle, advisedModules: Set<String>, keywords: List<String>): Int {
        val text = lessonText(l)
        return (if (style.citedIn(l.exercise?.styleHint)) 12 else 0) +
            (if (l.moduleId in advisedModules) 6 else 0) +
            keywords.count { text.contains(it) } * 2
    }

    /**
     * Un défi par style, propre à chaque machine : on choisit [PARTS] leçons de modules différents, les plus pertinentes
     * pour le style (style cité, modules conseillés par [MachineStyles], mots-clés du [StyleProfile] trouvés dans la
     * leçon), en évitant de reprendre une combinaison déjà utilisée par un autre style de la même machine.
     * S'y ajoutent le rôle de la machine dans le style, une structure de morceau, un tempo indicatif et une contrainte.
     */
    fun challenges(machine: MachineProfile): List<StyleChallenge> {
        val lessons = machine.modules.flatMap { it.lessons }.filter { it.exercise != null }
        if (lessons.isEmpty()) return emptyList()
        val moduleNumber = machine.modules.associate { it.id to it.number }
        val moduleTitle = machine.modules.associate { it.id to it.title }
        val guides = MachineStyles.of(machine)
        val core = listOf(MusicStyle.HARDTEK, MusicStyle.TRIBE, MusicStyle.ACIDCORE, MusicStyle.MENTALCORE)
        val covered = machine.challenges.map { it.style }.toSet()
        val targets = (core + guides.mapNotNull { MusicStyle.fromName(it.style) }).distinct().filter { it !in covered }
        val usedCombos = mutableSetOf<Set<String>>()
        val usedCount = mutableMapOf<String, Int>()
        return targets.map { style ->
            val profile = StyleProfiles.of(style)
            val guide = guides.firstOrNull { MusicStyle.fromName(it.style) == style }
            val advised = machine.modules.filter { m -> guide?.howTo?.lowercase()?.contains(m.title.lowercase()) == true }.map { it.id }.toSet()
            // Classement : pertinence, puis leçons encore peu utilisées par les autres défis de la machine.
            val ranked = lessons.sortedWith(
                compareByDescending<Lesson> { score(it, style, advised, profile.keywords) }
                    .thenBy { usedCount[it.id] ?: 0 }
                    .thenByDescending { moduleNumber[it.moduleId] ?: 0 },
            )
            fun pick(skip: Set<String>): List<Lesson> {
                val chosen = mutableListOf<Lesson>()
                ranked.forEach { l -> if (chosen.size < PARTS && l.id !in skip && chosen.none { it.moduleId == l.moduleId }) chosen += l }
                return chosen
            }
            var chosen = pick(emptySet())
            // Combinaison déjà prise par un autre style : on remplace la partie la moins pertinente.
            var skip = emptySet<String>()
            while (chosen.map { it.id }.toSet() in usedCombos && skip.size < lessons.size) {
                skip = skip + chosen.minBy { score(it, style, advised, profile.keywords) }.id
                val next = pick(skip)
                if (next.size < chosen.size) break
                chosen = next
            }
            usedCombos += chosen.map { it.id }.toSet()
            chosen.forEach { usedCount[it.id] = (usedCount[it.id] ?: 0) + 1 }
            chosen = chosen.sortedBy { moduleNumber[it.moduleId] ?: 0 }
            val last = chosen.last()
            val label = style.label.lowercase()
            StyleChallenge(
                id = "${machine.progressPrefix}defi-${style.name.lowercase()}",
                style = style,
                title = "${style.label} sur ${machine.name} : ${chosen.joinToString(" + ") { it.exercise!!.title }}",
                requiredModuleId = last.moduleId,
                goal = "${machine.yourName(cap = true)} (${machine.typeLabel.lowercase()}) en $label : " +
                    (guide?.role ?: machine.liveUse) + " Morceau ${profile.tempo}, d'au moins 2 minutes, joué d'une traite. " +
                    "Contrainte : ${profile.constraint}",
                steps = listOf("Structure du morceau (${profile.tempo}) :") +
                    profile.structure.map { "$INDENT $it" } +
                    chosen.flatMapIndexed { i, l -> partSteps(i + 1, l, moduleNumber, moduleTitle) } +
                    listOfNotNull(
                        guide?.howTo?.let { "Pour aller plus loin en $label sur ${machine.name} : $it" },
                        "Joue la structure d'une traite en utilisant les ${chosen.size} parties, en respectant la contrainte.",
                    ),
                successCriteria = chosen.joinToString(" ") { it.exercise!!.successCriteria } +
                    " La structure est respectée, la contrainte aussi, et le morceau tient 2 minutes sans coupure.",
                manualRefs = chosen.flatMap { l -> l.manualRefs + l.controls.mapNotNull { it.manualRef } }.distinct(),
            )
        }
    }

    /** Lignes d'une partie : en-tête, commandes de la leçon (avec page), réglages, exercice, indication de style. */
    private fun partSteps(
        n: Int,
        l: Lesson,
        moduleNumber: Map<String, Int>,
        moduleTitle: Map<String, String>,
    ): List<String> {
        val ex = l.exercise!!
        val controls = l.controls.joinToString(" ; ") { c ->
            c.name + (c.manualRef?.let { " (${it.doc.label} p. ${it.pages})" } ?: "")
        }
        return listOf("Partie $n — ${ex.title} · module ${moduleNumber[l.moduleId]} « ${moduleTitle[l.moduleId]} », leçon « ${l.title} »") +
            listOfNotNull(controls.takeIf { it.isNotBlank() }?.let { "$INDENT Commandes : $it" }) +
            l.steps.map { "$INDENT Réglage : $it" } +
            ex.instructions.map { "$INDENT À faire : $it" } +
            listOfNotNull(ex.styleHint?.let { "$INDENT Style : $it" })
    }

    /** Préfixe des lignes de détail d'une partie (affichées en retrait, sans numéro). */
    const val INDENT = "   •"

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

    /** Ajoute commandes photo (si absentes) et un défi pour chaque style de la machine qui n'en a pas encore. */
    fun complete(machine: MachineProfile): MachineProfile = machine.copy(
        // Un logiciel ne se prend pas en photo : pas de repérage photo pour la catégorie Logiciel.
        identifiableControls = if (machine.category == com.livemachine.academy.data.model.MachineCategory.SOFTWARE) machine.identifiableControls
        else machine.identifiableControls.ifEmpty { photoControls(machine.progressPrefix, machine.sections) },
        challenges = machine.challenges + challenges(machine),
    )
}
