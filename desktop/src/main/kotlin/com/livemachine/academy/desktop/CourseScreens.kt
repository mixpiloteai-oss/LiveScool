package com.livemachine.academy.desktop

import com.livemachine.academy.domain.plural
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.produceState
import com.livemachine.academy.data.model.ofName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.livemachine.academy.data.content.LegalTexts
import com.livemachine.academy.data.content.MachineStyles
import com.livemachine.academy.data.model.AppSettings
import com.livemachine.academy.data.model.MachineCategory
import com.livemachine.academy.data.model.MachineProfile
import com.livemachine.academy.data.model.QuizQuestion
import com.livemachine.academy.data.model.QuizScore
import com.livemachine.academy.data.model.TextSize
import com.livemachine.academy.data.model.UserProgress
import com.livemachine.academy.domain.ProgressRules
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.components.AppTopBar
import com.livemachine.academy.ui.components.AwaitingManualNotice
import com.livemachine.academy.ui.components.CourseStatusPill
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.Eyebrow
import com.livemachine.academy.ui.components.HeroBanner
import com.livemachine.academy.ui.components.MachineIllustration
import com.livemachine.academy.ui.components.ManualRefLine
import com.livemachine.academy.ui.components.NumberBadge
import com.livemachine.academy.ui.components.ProgressLine
import com.livemachine.academy.ui.components.SectionCard
import com.livemachine.academy.ui.components.StatusBadge
import com.livemachine.academy.ui.theme.Acid
import kotlinx.coroutines.launch

// ---- Accès communs ----

@Composable
fun currentSettings(c: DesktopContainer): AppSettings = c.settings.settings.collectAsState(AppSettings()).value

@Composable
fun currentMachine(c: DesktopContainer): MachineProfile = c.course.machine(currentSettings(c).selectedMachineId)

@Composable
fun currentProgress(c: DesktopContainer, machineId: String): UserProgress =
    remember(machineId) { c.progress.progressOf(machineId) }.collectAsState(UserProgress()).value

/** Page avec barre de titre et liste défilante. */
@Composable
fun Page(title: String, nav: Nav, content: LazyListScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = title, onBack = if (nav.stack.size > 1) nav::back else null)
        LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun Bullets(lines: List<String>) = lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 2.dp)) }

// ---- Accueil ----

@Composable
fun HomeScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val progress = currentProgress(c, machine.id)
    val next = c.course.nextLesson(machine.id, progress.completedLessons)
    var announcement by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { (c.admin?.config() as? AppResult.Success)?.let { announcement = it.value.announcement } }
    val done = machine.lessons.count { progress.isLessonDone(it.id) }
    Page("Accueil", nav) {
        if (announcement.isNotBlank()) item { SectionCard { Eyebrow("Annonce", color = MaterialTheme.colorScheme.secondary); Text(announcement, style = MaterialTheme.typography.bodyLarge) } }
        item {
            SectionCard(onClick = { nav.go(Screen.Catalog) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MachineIllustration(machine)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Eyebrow("Ta machine", color = MaterialTheme.colorScheme.secondary)
                        Text(machine.fullName, style = MaterialTheme.typography.titleLarge)
                        Text(machine.typeLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CourseStatusPill(machine)
                    }
                    Text("Changer de machine", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            HeroBanner {
                Eyebrow(machine.fullName, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("Apprends ici, joue sur ta machine.", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                if (machine.hasCourse) {
                    ProgressLine(if (machine.lessons.isEmpty()) 0f else done.toFloat() / machine.lessons.size)
                    Text("$done / ${machine.lessons.size} leçons terminées", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { if (next != null) nav.go(Screen.Lesson(next.id)) else nav.go(Screen.Path) }) {
                        Text(if (next != null) "Continuer : ${next.title}" else "Voir le parcours")
                    }
                } else {
                    Text("Le parcours ${machine.ofName()} sera rédigé à partir de son manuel officiel.")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { nav.go(Screen.Machine) }) { Text("Voir la fiche machine") }
                }
            }
        }
        val review = ProgressRules.reviewQuestions(machine.modules, progress)
        if (review.isNotEmpty()) item { SectionCard(onClick = { nav.go(Screen.Quiz("review", machine.id)) }) { Text("Réviser mes erreurs", style = MaterialTheme.typography.titleMedium); Text("${plural(review.size, "question")} à revoir") } }
        item {
            Text(
                "Sur ordinateur, ta progression est enregistrée dans ce PC. Connecte-toi (Mon compte) pour la retrouver aussi sur ton téléphone.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---- Catalogue ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogScreen(c: DesktopContainer, nav: Nav) {
    var category by remember { mutableStateOf<MachineCategory?>(null) }
    val scope = rememberCoroutineScope()
    val selected = currentSettings(c).selectedMachineId
    val machines = c.course.machines().filter { category == null || it.category == category }
    Page("Machines (${c.course.machines().size})", nav) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = category == null, onClick = { category = null }, label = { Text("Toutes") })
                MachineCategory.entries.forEach { cat -> FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) }) }
            }
        }
        items(machines, key = { it.id }) { m ->
            SectionCard(onClick = { scope.launch { c.settings.setSelectedMachine(m.id); nav.root(Screen.Home) } }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MachineIllustration(m, size = 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.fullName, style = MaterialTheme.typography.titleMedium)
                        Text(m.typeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MachineStyles.names(m).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        CourseStatusPill(m)
                    }
                    if (m.id == selected) Icon(Icons.Filled.CheckCircle, contentDescription = "Choisie", tint = Acid)
                }
            }
        }
    }
}

// ---- Parcours et modules ----

@Composable
fun PathScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val progress = currentProgress(c, machine.id)
    val unlockAll = currentSettings(c).unlockAllModules
    Page("Parcours · ${machine.name}", nav) {
        if (!machine.hasCourse) { item { AwaitingManualNotice() }; return@Page }
        itemsIndexed(machine.modules, key = { _, m -> m.id }) { i, m ->
            val open = ProgressRules.isUnlocked(machine.modules, i, progress, unlockAll)
            val done = m.lessons.count { progress.isLessonDone(it.id) }
            SectionCard(onClick = if (open) ({ nav.go(Screen.Module(m.id)) }) else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberBadge(m.number, highlighted = ProgressRules.isValidated(m, progress))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleMedium)
                        Text(m.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$done / ${m.lessons.size} leçons", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!open) Icon(Icons.Outlined.Lock, contentDescription = "Verrouillé", tint = MaterialTheme.colorScheme.outline)
                }
                if (!open) Text("Se débloque quand le module ${m.number - 1} est validé (ou mode libre dans Paramètres).", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun ModuleScreen(c: DesktopContainer, nav: Nav, moduleId: String) {
    val module = c.course.module(moduleId) ?: return EmptyState("Module introuvable", "")
    val machine = c.course.machineOfModule(moduleId) ?: return
    val progress = currentProgress(c, machine.id)
    Page("Module ${module.number} · ${module.title}", nav) {
        item {
            SectionCard {
                Eyebrow("Objectif")
                Text(module.goal, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Eyebrow("Pour tes styles", color = MaterialTheme.colorScheme.secondary)
                Text(module.styleFocus, style = MaterialTheme.typography.bodyMedium)
            }
        }
        items(module.lessons, key = { it.id }) { l ->
            SectionCard(onClick = { nav.go(Screen.Lesson(l.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberBadge(l.order, highlighted = progress.isLessonDone(l.id))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.title, style = MaterialTheme.typography.titleMedium)
                        l.durationMinutes?.let { Text("$it min", style = MaterialTheme.typography.labelSmall) }
                    }
                    StatusBadge(l.status)
                }
            }
        }
        if (module.lessons.any { it.quiz.isNotEmpty() }) {
            item {
                val best = progress.bestQuizScores[ProgressRules.finalQuizId(module.id)]
                SectionCard(onClick = { nav.go(Screen.Quiz("final", module.id)) }) {
                    Text("Quiz final du module", style = MaterialTheme.typography.titleMedium)
                    Text(best?.let { "Meilleur score : ${it.correct}/${it.total}" } ?: "${ProgressRules.FINAL_QUIZ_SIZE} questions, réussi à 80 %")
                }
            }
        }
    }
}

// ---- Leçon ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonScreen(c: DesktopContainer, nav: Nav, lessonId: String) {
    val lesson = c.course.lesson(lessonId) ?: return EmptyState("Leçon introuvable", "")
    val machine = c.course.machineOfModule(lesson.moduleId) ?: return
    val progress = currentProgress(c, machine.id)
    val scope = rememberCoroutineScope()
    Page(lesson.title, nav) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { StatusBadge(lesson.status); Spacer(Modifier.width(8.dp)); lesson.durationMinutes?.let { Text("$it min", style = MaterialTheme.typography.labelMedium) } } }
        lesson.objective?.let { item { Section("Objectif") { Text(it, style = MaterialTheme.typography.bodyLarge) } } }
        lesson.explanation?.let { item { Section("Explication") { Text(it, style = MaterialTheme.typography.bodyLarge) } } }
        if (lesson.controls.isNotEmpty()) item {
            Section("Commandes") {
                lesson.controls.forEach { ctl ->
                    Text(ctl.name, style = MaterialTheme.typography.titleSmall)
                    Text(ctl.role, style = MaterialTheme.typography.bodyMedium)
                    ctl.manualRef?.let { ManualRefLine(it) }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        if (lesson.steps.isNotEmpty()) item {
            Section("Sur ta machine") {
                lesson.steps.forEachIndexed { i, step ->
                    val stepDone = progress.isStepDone(lesson.id, i)
                    // Toute la ligne est cliquable (pas seulement la case).
                    Row(
                        Modifier.fillMaxWidth().testTag("step-$i")
                            .toggleable(stepDone, role = Role.Checkbox) { scope.launch { c.progress.setStepCompleted(lesson.id, i, it) } },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = stepDone, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                        Text("${i + 1}. $step", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        lesson.expectedResult?.let { item { Section("Résultat attendu") { Text(it, style = MaterialTheme.typography.bodyLarge) } } }
        lesson.exercise?.let { ex ->
            item {
                Section("Exercice : ${ex.title}") {
                    Bullets(ex.instructions)
                    Text("Réussi si : ${ex.successCriteria}", fontWeight = FontWeight.SemiBold)
                    ex.styleHint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) }
                    val done = ex.id in progress.completedExercises
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { scope.launch { c.progress.setExerciseCompleted(ex.id, !done) } }) { Text(if (done) "Exercice validé (annuler)" else "J'ai réussi l'exercice") }
                }
            }
        }
        if (lesson.commonMistakes.isNotEmpty()) item { Section("Erreurs fréquentes") { Bullets(lesson.commonMistakes) } }
        if (lesson.manualRefs.isNotEmpty()) item { Section("Sources") { lesson.manualRefs.forEach { ManualRefLine(it) } } }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (lesson.quiz.isNotEmpty()) Button(onClick = { nav.go(Screen.Quiz("lesson", lesson.id)) }) {
                    Text("Quiz (${lesson.quiz.size} q.)" + (progress.bestQuizScores[lesson.id]?.let { " · ${it.correct}/${it.total}" } ?: ""))
                }
                val done = progress.isLessonDone(lesson.id)
                OutlinedButton(onClick = { scope.launch { c.progress.setLessonCompleted(lesson.id, !done) } }) { Text(if (done) "Leçon terminée ✓" else "Marquer comme terminée") }
                TextButton(onClick = { nav.go(Screen.Assistant(lesson.id)) }) { Text("Demander à l'assistant") }
            }
        }
    }
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = SectionCard {
    Eyebrow(title)
    Spacer(Modifier.height(6.dp))
    Column(content = content)
}

// ---- Quiz ----

@Composable
fun QuizScreen(c: DesktopContainer, nav: Nav, kind: String, id: String) {
    val machine = when (kind) {
        "lesson" -> c.course.lesson(id)?.let { c.course.machineOfModule(it.moduleId) }
        "final" -> c.course.machineOfModule(id)
        else -> c.course.machine(id)
    } ?: return
    // Questions figées une fois la progression réellement chargée (sinon la révision partirait d'une progression vide).
    val loaded by produceState<List<QuizQuestion>?>(null, kind, id) {
        value = when (kind) {
            "lesson" -> c.course.lesson(id)?.quiz.orEmpty()
            "final" -> c.course.module(id)?.let { ProgressRules.finalQuizQuestions(it) }.orEmpty()
            else -> ProgressRules.reviewQuestions(machine.modules, c.progress.progressOf(machine.id).first())
        }
    }
    val questions: List<QuizQuestion> = loaded.orEmpty()
    val title = when (kind) { "lesson" -> "Quiz de la leçon"; "final" -> "Quiz final du module"; else -> "Révision des erreurs" }
    val answers = remember(kind, id) { mutableStateMapOf<Int, Int>() }
    var submitted by remember(kind, id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Page(title, nav) {
        if (loaded == null) { item { Text("Chargement…") }; return@Page }
        if (questions.isEmpty()) { item { EmptyState("Aucune question", "Rien à réviser pour le moment.") }; return@Page }
        itemsIndexed(questions, key = { _, q -> q.id }) { i, q ->
            SectionCard {
                Text("${i + 1}. ${q.prompt}", style = MaterialTheme.typography.titleMedium)
                q.options.forEachIndexed { o, option ->
                    val color = when {
                        !submitted -> MaterialTheme.colorScheme.onSurface
                        o == q.correctIndex -> Acid
                        answers[i] == o -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        Modifier.fillMaxWidth().testTag("q$i-o$o")
                            .selectable(answers[i] == o, enabled = !submitted, role = Role.RadioButton) { answers[i] = o },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = answers[i] == o, onClick = null, modifier = Modifier.padding(12.dp))
                        Text(option, color = color, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (submitted) {
                    Text(q.explanation, style = MaterialTheme.typography.bodyMedium)
                    q.manualRef?.let { ManualRefLine(it) }
                }
            }
        }
        item {
            if (!submitted) {
                Button(enabled = answers.size == questions.size, onClick = {
                    submitted = true
                    val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
                    scope.launch {
                        questions.forEachIndexed { i, q -> c.progress.recordAnswer(q.id, answers[i] == q.correctIndex) }
                        when (kind) {
                            "lesson" -> c.progress.recordQuizScore(id, QuizScore(correct, questions.size))
                            "final" -> c.progress.recordQuizScore(ProgressRules.finalQuizId(id), QuizScore(correct, questions.size))
                        }
                    }
                }) { Text("Corriger (${answers.size}/${questions.size})") }
            } else {
                val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
                val passed = correct.toFloat() / questions.size >= ProgressRules.PASS_RATIO
                SectionCard {
                    Text("Score : $correct / ${questions.size}", style = MaterialTheme.typography.headlineSmall)
                    Text(if (passed) "Réussi (80 % ou plus)." else "Pas encore : relis la leçon puis réessaie.", color = if (passed) Acid else MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { answers.clear(); submitted = false }) { Text("Recommencer") }
                        TextButton(onClick = nav::back) { Text("Retour") }
                    }
                }
            }
        }
    }
}

// ---- Défis ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengesScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val progress = currentProgress(c, machine.id)
    val unlockAll = currentSettings(c).unlockAllModules
    var style by remember(machine.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val styles = machine.challenges.map { it.style }.distinct()
    val shown = machine.challenges.filter { style == null || it.style.name == style }
    Page("Défis · ${machine.name}", nav) {
        if (machine.challenges.isEmpty()) { item { AwaitingManualNotice() }; return@Page }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = style == null, onClick = { style = null }, label = { Text("Tous") })
                styles.forEach { s -> FilterChip(selected = style == s.name, onClick = { style = s.name }, label = { Text(s.label) }) }
            }
        }
        items(shown, key = { it.id }) { ch ->
            val module = machine.modules.firstOrNull { it.id == ch.requiredModuleId }
            val open = unlockAll || module == null || ProgressRules.isValidated(module, progress)
            val done = ch.id in progress.completedChallenges
            SectionCard {
                Eyebrow(ch.style.label, color = MaterialTheme.colorScheme.secondary)
                Text(ch.title, style = MaterialTheme.typography.titleMedium)
                Text(ch.goal, style = MaterialTheme.typography.bodyMedium)
                if (!open) {
                    Text("Se débloque quand le module ${module?.number} (${module?.title}) est validé.", style = MaterialTheme.typography.labelMedium)
                } else {
                    var n = 0
                    ch.steps.forEach { step ->
                        if (step.startsWith(" ")) Text(step.trim(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 18.dp))
                        else { n++; Text("$n. $step", fontWeight = if (step.startsWith("Partie ")) FontWeight.SemiBold else null, modifier = Modifier.padding(top = 6.dp)) }
                    }
                    Text("Réussi si : ${ch.successCriteria}", fontWeight = FontWeight.SemiBold)
                    ch.manualRefs.forEach { ManualRefLine(it) }
                    Button(onClick = { scope.launch { c.progress.setChallengeCompleted(ch.id, !done) } }) { Text(if (done) "Défi validé (annuler)" else "J'ai réussi le défi") }
                }
            }
        }
    }
}

// ---- Glossaire, fiche machine, paramètres, textes légaux ----

@Composable
fun GlossaryScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    var query by remember { mutableStateOf("") }
    val terms = c.course.glossary(machine.id).filter { query.isBlank() || it.term.contains(query, true) || it.definition.contains(query, true) }
    Page("Glossaire", nav) {
        item { OutlinedTextField(query, { query = it }, label = { Text("Rechercher") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        items(terms, key = { it.term + it.machineId }) { t ->
            SectionCard {
                Eyebrow(t.category.label, color = MaterialTheme.colorScheme.secondary)
                Text(t.term, style = MaterialTheme.typography.titleMedium)
                Text(t.definition, style = MaterialTheme.typography.bodyMedium)
                t.manualRef?.let { ManualRefLine(it) }
            }
        }
    }
}

@Composable
fun MachineScreen(c: DesktopContainer, nav: Nav) {
    val m = currentMachine(c)
    Page(m.fullName, nav) {
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MachineIllustration(m)
                    Spacer(Modifier.width(16.dp))
                    Column { Text(m.typeLabel, style = MaterialTheme.typography.titleMedium); CourseStatusPill(m) }
                }
                Spacer(Modifier.height(8.dp))
                Text(m.shortDescription, style = MaterialTheme.typography.bodyLarge)
                if (m.pedagogy.isNotBlank()) Text(m.pedagogy, style = MaterialTheme.typography.bodyMedium)
                if (m.liveUse.isNotBlank()) Text(m.liveUse, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(m.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(m.sourcesLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val guides = MachineStyles.of(m)
        if (guides.isNotEmpty()) item {
            Section("Styles possibles (${guides.size})") {
                guides.forEach { g ->
                    Text(g.style, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(g.role, style = MaterialTheme.typography.bodyMedium)
                    Text(g.howTo, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        items(m.sections, key = { it.title }) { s ->
            Section(s.title) {
                Text(s.summary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                s.controls.forEach { ctl ->
                    Text(ctl.name, style = MaterialTheme.typography.titleSmall)
                    Text(ctl.role, style = MaterialTheme.typography.bodySmall)
                    ctl.manualRef?.let { ManualRefLine(it) }
                }
            }
        }
        if (m.manuals.isNotEmpty()) item { Section("Manuel officiel") { m.manuals.forEach { Text("• ${it.title}") } } }
    }
}

@Composable
fun SettingsScreen(c: DesktopContainer, nav: Nav) {
    val s = currentSettings(c)
    val scope = rememberCoroutineScope()
    val machine = currentMachine(c)
    var confirmReset by remember { mutableStateOf(false) }
    Page("Paramètres", nav) {
        item {
            Section("Taille du texte") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSize.entries.forEach { t -> FilterChip(selected = s.textSize == t, onClick = { scope.launch { c.settings.setTextSize(t) } }, label = { Text(t.label) }) }
                }
            }
        }
        item {
            Section("Mode libre") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tous les modules accessibles sans valider le précédent", Modifier.weight(1f))
                    Switch(checked = s.unlockAllModules, onCheckedChange = { scope.launch { c.settings.setUnlockAllModules(it) } })
                }
            }
        }
        item {
            Section("Progression ${machine.ofName()}") {
                if (confirmReset) {
                    Text("Effacer la progression de cette machine sur ce PC ?")
                    Row {
                        Button(onClick = { scope.launch { c.progress.reset(machine.id); confirmReset = false } }) { Text("Effacer") }
                        TextButton(onClick = { confirmReset = false }) { Text("Annuler") }
                    }
                } else OutlinedButton(onClick = { confirmReset = true }) { Text("Réinitialiser") }
            }
        }
        item {
            Section("Informations") {
                Text("Données enregistrées dans : ${DesktopPaths.dataDir.absolutePath}", style = MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(onClick = { nav.go(Screen.Privacy) }) { Text("Mes données") }
                    TextButton(onClick = { nav.go(Screen.Legal("privacy")) }) { Text("Confidentialité") }
                    TextButton(onClick = { nav.go(Screen.Legal("terms")) }) { Text("Conditions d'utilisation") }
                }
            }
        }
    }
}

@Composable
fun LegalScreen(nav: Nav, kind: String) {
    val sections = if (kind == "terms") LegalTexts.terms else LegalTexts.privacy
    Page(if (kind == "terms") "Conditions d'utilisation" else "Confidentialité", nav) {
        item { Text("Mise à jour : ${LegalTexts.UPDATED}", style = MaterialTheme.typography.labelMedium) }
        items(sections, key = { it.title }) { s -> Section(s.title) { Text(s.text, style = MaterialTheme.typography.bodyMedium) } }
    }
}
