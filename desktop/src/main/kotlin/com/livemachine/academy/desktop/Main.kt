package com.livemachine.academy.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.livemachine.academy.data.account.AccountState
import com.livemachine.academy.data.model.AppSettings
import com.livemachine.academy.ui.theme.LiveMachineTheme
import kotlinx.coroutines.flow.map

/** Écrans de l'app de bureau. */
sealed interface Screen {
    data object Home : Screen
    data object Catalog : Screen
    data object Path : Screen
    data class Module(val id: String) : Screen
    data class Lesson(val id: String) : Screen
    /** [kind] : lesson (id = leçon), final (id = module), review. */
    data class Quiz(val kind: String, val id: String) : Screen
    data object Challenges : Screen
    data object Glossary : Screen
    data object Machine : Screen
    data class Assistant(val lessonId: String? = null) : Screen
    data object Forum : Screen
    data class Topic(val id: String) : Screen
    data object Account : Screen
    data object Admin : Screen
    data object Settings : Screen
    data class Legal(val kind: String) : Screen
    data object Lives : Screen
    data object PublishLive : Screen
    data class Live(val id: String) : Screen
    data object Audio : Screen
    data object Exercises : Screen
    data object Progress : Screen
    data object Workshops : Screen
    data object Photo : Screen
    data object Privacy : Screen
}

/** Historique de navigation (retour : Alt + ←). */
class Nav {
    val stack = mutableStateListOf<Screen>(Screen.Home)
    val current: Screen get() = stack.last()
    fun go(s: Screen) { if (current != s) stack.add(s) }
    fun root(s: Screen) { stack.clear(); stack.add(s) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
}

fun main(args: Array<String>) {
    // Autotest de l'application empaquetée : affiche chaque écran et enregistre une capture (voir SelfTest.kt).
    if (args.firstOrNull() == "--self-test") {
        kotlin.system.exitProcess(SelfTest.run(java.io.File(args.getOrNull(1) ?: "self-test"), quick = args.getOrNull(2) == "quick"))
    }
    runApp()
}

private fun runApp() = application {
    val container = remember { DesktopContainer() }
    val nav = remember { Nav() }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Live Machine Academy",
        state = rememberWindowState(size = DpSize(1280.dp, 820.dp)),
        onPreviewKeyEvent = { e ->
            if (e.type == KeyEventType.KeyDown && e.isAltPressed && e.key == Key.DirectionLeft) { nav.back(); true } else false
        },
    ) {
        val settings by container.settings.settings.collectAsState(AppSettings())
        LiveMachineTheme(textScale = settings.textSize.scale) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                App(container, nav)
            }
        }
    }
}

@Composable
fun App(c: DesktopContainer, nav: Nav) {
    val isAdmin by remember { c.accounts.state.map { (it as? AccountState.SignedIn)?.isAdmin == true } }.collectAsState(false)
    Row(Modifier.fillMaxSize()) {
        Sidebar(nav, isAdmin)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 980.dp).fillMaxHeight()) {
                when (val s = nav.current) {
                    Screen.Home -> HomeScreen(c, nav)
                    Screen.Catalog -> CatalogScreen(c, nav)
                    Screen.Path -> PathScreen(c, nav)
                    is Screen.Module -> ModuleScreen(c, nav, s.id)
                    is Screen.Lesson -> LessonScreen(c, nav, s.id)
                    is Screen.Quiz -> QuizScreen(c, nav, s.kind, s.id)
                    Screen.Challenges -> ChallengesScreen(c, nav)
                    Screen.Glossary -> GlossaryScreen(c, nav)
                    Screen.Machine -> MachineScreen(c, nav)
                    is Screen.Assistant -> AssistantScreen(c, nav, s.lessonId)
                    Screen.Forum -> ForumScreen(c, nav)
                    is Screen.Topic -> TopicScreen(c, nav, s.id)
                    Screen.Account -> AccountScreen(c, nav)
                    Screen.Admin -> AdminScreen(c, nav)
                    Screen.Settings -> SettingsScreen(c, nav)
                    is Screen.Legal -> LegalScreen(nav, s.kind)
                    Screen.Lives -> LivesScreen(c, nav)
                    Screen.PublishLive -> PublishLiveScreen(c, nav)
                    is Screen.Live -> LiveScreen(c, nav, s.id)
                    Screen.Audio -> AudioScreen(c, nav)
                    Screen.Exercises -> ExercisesScreen(c, nav)
                    Screen.Progress -> ProgressScreen(c, nav)
                    Screen.Workshops -> WorkshopsScreen(c, nav)
                    Screen.Photo -> PhotoScreen(c, nav)
                    Screen.Privacy -> PrivacyScreen(c, nav)
                }
            }
        }
    }
}

private data class NavItem(val label: String, val icon: ImageVector, val screen: Screen)

@Composable
private fun Sidebar(nav: Nav, isAdmin: Boolean) {
    val items = listOfNotNull(
        NavItem("Accueil", Icons.Outlined.Home, Screen.Home),
        NavItem("Machines", Icons.Outlined.ViewModule, Screen.Catalog),
        NavItem("Parcours", Icons.Outlined.Route, Screen.Path),
        NavItem("Exercices", Icons.Outlined.FitnessCenter, Screen.Exercises),
        NavItem("Défis", Icons.Outlined.EmojiEvents, Screen.Challenges),
        NavItem("Ateliers", Icons.Outlined.Build, Screen.Workshops),
        NavItem("Progression", Icons.Outlined.Insights, Screen.Progress),
        NavItem("Fiche machine", Icons.Outlined.Tune, Screen.Machine),
        NavItem("Photo de ma machine", Icons.Outlined.PhotoCamera, Screen.Photo),
        NavItem("Glossaire", Icons.Outlined.LibraryBooks, Screen.Glossary),
        NavItem("Assistant IA", Icons.Outlined.AutoAwesome, Screen.Assistant()),
        NavItem("Analyse audio", Icons.Outlined.GraphicEq, Screen.Audio),
        NavItem("Lives", Icons.Outlined.LibraryMusic, Screen.Lives),
        NavItem("Forum", Icons.Outlined.Forum, Screen.Forum),
        NavItem("Mon compte", Icons.Outlined.AccountCircle, Screen.Account),
        if (isAdmin) NavItem("Administration", Icons.Outlined.AdminPanelSettings, Screen.Admin) else null,
        NavItem("Paramètres", Icons.Outlined.Settings, Screen.Settings),
    )
    Column(
        Modifier.width(230.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLow)
            .verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Live Machine", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text("Academy", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        val root = nav.stack.first()
        items.forEach { item ->
            val selected = root::class == item.screen::class
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable { nav.root(item.screen) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(item.icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(item.label, style = MaterialTheme.typography.bodyLarge, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Version ${DesktopConfig.VERSION}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
