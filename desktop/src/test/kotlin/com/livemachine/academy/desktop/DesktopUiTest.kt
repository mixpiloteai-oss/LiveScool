package com.livemachine.academy.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.ui.theme.LiveMachineTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests d'interface de l'app de bureau, exécutés sur chaque système (Windows, macOS ARM et Intel, Linux) :
 * vrais clics sur les écrans Compose, vérification que la progression est bien enregistrée sur disque.
 */
@OptIn(ExperimentalTestApi::class)
class DesktopUiTest {
    companion object {
        init {
            // Données de test dans un dossier temporaire (jamais celui de l'utilisateur).
            System.setProperty("lma.dataDir", Files.createTempDirectory("lma-ui-test").toFile().absolutePath)
        }
        val c by lazy { DesktopContainer() }
    }

    private val electribe = MachineCatalog.ELECTRIBE_ID

    @BeforeTest
    fun reset() = runBlocking {
        c.progress.reset(electribe)
        c.settings.setSelectedMachine(electribe)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.show(screen: Screen): Nav {
        val nav = Nav().apply { root(screen) }
        setContent {
            LiveMachineTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { App(c, nav) }
            }
        }
        return nav
    }

    private fun androidx.compose.ui.test.ComposeUiTest.scrollTo(matcher: androidx.compose.ui.test.SemanticsMatcher) {
        onAllNodes(hasScrollAction()).fetchSemanticsNodes().let { nodes ->
            // La liste de la page est la dernière zone défilante (la barre latérale est la première).
            onAllNodes(hasScrollAction())[nodes.lastIndex].performScrollToNode(matcher)
        }
    }

    private fun progress() = runBlocking { c.progress.progressOf(electribe).first() }

    @Test
    fun `lecon - etape cochee, exercice valide, lecon terminee, enregistres sur disque`() = runComposeUiTest {
        val lesson = c.course.machine(electribe).modules.first().lessons.first()
        show(Screen.Lesson(lesson.id))
        waitForIdle()
        onNodeWithText(lesson.title).assertExists()
        if (lesson.steps.isNotEmpty()) {
            scrollTo(hasTestTag("step-0")); onNodeWithTag("step-0").performClick(); waitForIdle()
            waitUntil(timeoutMillis = 5_000) { progress().isStepDone(lesson.id, 0) }
        }
        lesson.exercise?.let { ex ->
            scrollTo(hasText("J'ai réussi l'exercice")); onNodeWithText("J'ai réussi l'exercice").performClick()
            waitUntil(timeoutMillis = 5_000) { ex.id in progress().completedExercises }
            waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Exercice validé (annuler)").fetchSemanticsNodes().isNotEmpty() }
        }
        scrollTo(hasText("Marquer comme terminée")); onNodeWithText("Marquer comme terminée").performClick()
        waitUntil(timeoutMillis = 5_000) { progress().isLessonDone(lesson.id) }
        // Relecture depuis le disque par un nouveau dépôt : rien n'est perdu.
        val reread = runBlocking { DesktopContainer().progress.progressOf(electribe).first() }
        assertTrue(reread.isLessonDone(lesson.id))
    }

    @Test
    fun `quiz - reponses, correction, score, puis revision de l'erreur`() = runComposeUiTest {
        val lesson = c.course.machine(electribe).modules.first().lessons.first { it.quiz.size >= 2 }
        val nav = show(Screen.Quiz("lesson", lesson.id))
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("q0-o0")).fetchSemanticsNodes().isNotEmpty() }
        lesson.quiz.forEachIndexed { i, q ->
            // Première question volontairement fausse, les autres justes.
            val option = if (i == 0) (q.correctIndex + 1) % q.options.size else q.correctIndex
            scrollTo(hasTestTag("q$i-o$option")); onNodeWithTag("q$i-o$option").performClick()
        }
        scrollTo(hasText("Corriger", substring = true)); onNodeWithText("Corriger", substring = true).performClick()
        waitForIdle()
        scrollTo(hasText("Score", substring = true))
        onNodeWithText("Score : ${lesson.quiz.size - 1} / ${lesson.quiz.size}").assertExists()
        waitUntil(timeoutMillis = 5_000) { lesson.quiz.first().id in progress().wrongQuestions }
        assertEquals(lesson.quiz.size - 1, progress().bestQuizScores[lesson.id]?.correct)
        // La révision montre bien la question ratée (bug corrigé : elle partait d'une progression vide).
        nav.root(Screen.Quiz("review", electribe))
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("1. ${lesson.quiz.first().prompt}").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `catalogue - changer de machine puis revenir`() = runComposeUiTest {
        show(Screen.Catalog)
        val target = MachineCatalog.byId("elektron-digitakt-ii")
        scrollTo(hasText(target.name)); onAllNodesWithText(target.name)[0].performClick()
        waitUntil(timeoutMillis = 5_000) { runBlocking { c.settings.settings.first().selectedMachineId } == target.id }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Changer de machine").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `glossaire - recherche`() = runComposeUiTest {
        show(Screen.Glossary)
        val term = c.course.glossary(electribe).first()
        onNodeWithText("Rechercher").performTextInput(term.term)
        waitForIdle()
        assertTrue(onAllNodesWithText(term.term).fetchSemanticsNodes().size >= 2) // champ + résultat
    }

    @Test
    fun `barre laterale - chaque entree ouvre son ecran sans erreur`() = runComposeUiTest {
        show(Screen.Home)
        val entries = listOf(
            "Machines", "Parcours", "Exercices", "Défis", "Ateliers", "Progression", "Fiche machine", "Photo de ma machine",
            "Glossaire", "Assistant IA", "Analyse audio", "Lives", "Forum", "Mon compte", "Paramètres", "Accueil",
        )
        for (label in entries) {
            onAllNodesWithText(label)[0].performClick()
            waitForIdle()
        }
        onNodeWithText("Changer de machine").assertExists()
    }
}
