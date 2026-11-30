package com.livemachine.academy.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.model.TextSize
import com.livemachine.academy.ui.theme.LiveMachineTheme
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Collections

/**
 * Autotest de l'appli empaquetée (`… --self-test <dossier>`) : chaque écran est affiché hors écran
 * dans plusieurs tailles de fenêtre, une capture PNG est enregistrée et toute exception est relevée.
 * Les données sont écrites dans un dossier temporaire, jamais dans celui de l'utilisateur.
 * Retourne 0 si tout s'affiche sans erreur.
 */
object SelfTest {
    private val sizes = listOf(1280 to 820, 1024 to 700, 860 to 600)

    /** [quick] : un seul écran et une seule taille (vérification d'une installation). */
    fun run(out: File, quick: Boolean = false): Int {
        out.mkdirs()
        val data = File(out, "data").apply { deleteRecursively(); mkdirs() }
        System.setProperty("lma.dataDir", data.absolutePath)
        val errors = Collections.synchronizedList(mutableListOf<String>())
        Thread.setDefaultUncaughtExceptionHandler { t, e -> errors += "exception non gérée (${t.name}) : $e" }
        val report = StringBuilder()
        report.appendLine("Live Machine Academy ${DesktopConfig.VERSION} · ${System.getProperty("os.name")} ${System.getProperty("os.arch")} · Java ${System.getProperty("java.version")}")
        report.appendLine("Serveur : ${DesktopConfig.ASSISTANT_URL.ifBlank { "non configuré" }}")
        // Modules Java indispensables dans l'appli empaquetée : HTTPS (courbes elliptiques) et dates en français.
        report.appendLine("Mois en français : " + java.text.SimpleDateFormat("MMMM", java.util.Locale.FRANCE).format(java.util.Date(0)))
        if (DesktopConfig.ASSISTANT_URL.isNotBlank()) {
            val https = runCatching {
                (java.net.URI(DesktopConfig.ASSISTANT_URL.trimEnd('/') + "/health").toURL().openConnection() as java.net.HttpURLConnection)
                    .apply { connectTimeout = 15_000; readTimeout = 15_000 }.let { it.responseCode }
            }
            report.appendLine("HTTPS /health : " + https.fold({ "HTTP $it" }, { "ÉCHEC $it" }))
            if (https.isFailure) errors += "HTTPS impossible : ${https.exceptionOrNull()}"
        }
        if (java.text.SimpleDateFormat("MMMM", java.util.Locale.FRANCE).format(java.util.Date(0)) != "janvier") errors += "Données de langue française absentes (jdk.localedata)"

        val c = DesktopContainer()
        val machines = (if (quick) listOf(MachineCatalog.ELECTRIBE_ID) else listOf(MachineCatalog.ELECTRIBE_ID, "elektron-digitakt-ii", "ableton-live-12", "akai-mpc-one-plus"))
            .filter { id -> MachineCatalog.all.any { it.id == id } }
        for ((w, h) in if (quick) sizes.take(1) else sizes) {
            for (machineId in machines) {
                runBlocking { c.settings.setSelectedMachine(machineId) }
                val m = c.course.machine(machineId)
                val module = m.modules.firstOrNull()
                val lesson = module?.lessons?.firstOrNull()
                val screens = buildList {
                    add("accueil" to Screen.Home)
                    if (quick) return@buildList
                    add("catalogue" to Screen.Catalog); add("parcours" to Screen.Path)
                    if (module != null) { add("module" to Screen.Module(module.id)); add("quiz-final" to Screen.Quiz("final", module.id)) }
                    if (lesson != null) { add("lecon" to Screen.Lesson(lesson.id)); add("quiz" to Screen.Quiz("lesson", lesson.id)) }
                    add("revision" to Screen.Quiz("review", machineId))
                    add("defis" to Screen.Challenges); add("fiche" to Screen.Machine); add("exercices" to Screen.Exercises)
                    add("ateliers" to Screen.Workshops); add("progression" to Screen.Progress); add("glossaire" to Screen.Glossary)
                    add("photo" to Screen.Photo)
                    if (machineId == MachineCatalog.ELECTRIBE_ID) {
                        add("assistant" to Screen.Assistant()); add("analyse-audio" to Screen.Audio); add("lives" to Screen.Lives)
                        add("publier-live" to Screen.PublishLive); add("forum" to Screen.Forum); add("compte" to Screen.Account)
                        add("parametres" to Screen.Settings); add("confidentialite" to Screen.Privacy); add("administration" to Screen.Admin)
                        add("conditions" to Screen.Legal("terms")); add("politique" to Screen.Legal("privacy"))
                    }
                }
                for ((name, screen) in screens) {
                    val file = "${w}x$h-${machineId.substringBefore('-')}-$name.png"
                    val before = errors.size
                    try {
                        render(c, screen, w, h, File(out, file), TextSize.NORMAL)
                        report.appendLine("OK      $file")
                    } catch (e: Throwable) {
                        errors += "$file : $e"
                        report.appendLine("ÉCHEC   $file : $e")
                    }
                    if (errors.size > before && !report.endsWith("\n")) report.appendLine()
                }
            }
        }
        if (quick) return finish(out, report, errors)
        // Texte « Très grand » sur la plus petite fenêtre.
        runBlocking { c.settings.setSelectedMachine(MachineCatalog.ELECTRIBE_ID); c.settings.setTextSize(TextSize.entries.last()) }
        val lesson = c.course.machine(MachineCatalog.ELECTRIBE_ID).modules.first().lessons.first()
        for ((name, screen) in listOf("accueil" to Screen.Home, "lecon" to Screen.Lesson(lesson.id), "parametres" to Screen.Settings)) {
            val file = "860x600-texte-tres-grand-$name.png"
            try { render(c, screen, 860, 600, File(out, file), TextSize.entries.last()); report.appendLine("OK      $file") } catch (e: Throwable) {
                errors += "$file : $e"; report.appendLine("ÉCHEC   $file : $e")
            }
        }
        runBlocking { c.settings.setTextSize(TextSize.NORMAL) }
        return finish(out, report, errors)
    }

    private fun finish(out: File, report: StringBuilder, errors: List<String>): Int {
        report.appendLine()
        // Rappel des vérifications d'environnement en fin de rapport (lisible dans la fin du journal de CI).
        report.lines().take(4).forEach { report.appendLine("RÉSUMÉ  $it") }
        report.appendLine("RÉSUMÉ  Captures : ${out.listFiles { f -> f.name.endsWith(".png") }?.size ?: 0}")
        report.appendLine(if (errors.isEmpty()) "RÉSULTAT : OK" else "RÉSULTAT : ${errors.size} erreur(s)\n" + errors.joinToString("\n"))
        File(out, "rapport.txt").writeText(report.toString())
        println(report)
        return if (errors.isEmpty()) 0 else 1
    }

    private fun render(c: DesktopContainer, screen: Screen, w: Int, h: Int, file: File, textSize: TextSize) {
        val nav = Nav().apply { root(screen) }
        val scene = ImageComposeScene(w, h, Density(1f)) {
            LiveMachineTheme(textScale = textSize.scale) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { App(c, nav) }
            }
        }
        try {
            // Plusieurs images, avec de courtes pauses : chargements (fichiers, réseau) et effets ont le temps d'aboutir.
            var t = 0L
            repeat(25) {
                scene.render(t)
                t += 100_000_000L
                Thread.sleep(if (it < 5) 20 else 120)
            }
            val image = scene.render(t)
            val png = image.encodeToData(EncodedImageFormat.PNG) ?: error("encodage PNG impossible")
            file.writeBytes(png.bytes)
        } finally {
            scene.close()
        }
    }
}
