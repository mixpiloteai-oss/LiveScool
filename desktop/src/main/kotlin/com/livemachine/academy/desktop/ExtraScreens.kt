package com.livemachine.academy.desktop

import com.livemachine.academy.domain.plural
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.livemachine.academy.data.model.ofName
import com.livemachine.academy.data.model.yourName
import com.livemachine.academy.data.model.myName
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.livemachine.academy.data.assistant.MachineInfo
import com.livemachine.academy.data.audio.AudioAnalysisRequest
import com.livemachine.academy.data.audio.AudioAnalysisResult
import com.livemachine.academy.data.audio.AudioClip
import com.livemachine.academy.data.audio.AudioPayload
import com.livemachine.academy.data.audio.UnsupportedAudioException
import com.livemachine.academy.data.audio.WavCodec
import com.livemachine.academy.data.content.MachineStyles
import com.livemachine.academy.data.lives.LiveComment
import com.livemachine.academy.data.lives.LiveItem
import com.livemachine.academy.data.lives.ContestTexts
import com.livemachine.academy.data.lives.LiveRules
import com.livemachine.academy.data.model.IdentifiableControl
import com.livemachine.academy.domain.PhotoRules
import com.livemachine.academy.domain.ProgressRules
import com.livemachine.academy.domain.assistant.AssistantContextBuilder
import com.livemachine.academy.domain.audio.AudioClipRules
import com.livemachine.academy.domain.forum.ForumRules
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.Eyebrow
import com.livemachine.academy.ui.components.ManualRefLine
import com.livemachine.academy.ui.components.ProgressLine
import com.livemachine.academy.ui.components.SectionCard
import com.livemachine.academy.ui.theme.Acid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.util.Base64
import javax.imageio.ImageIO

/** Sélecteur de fichier natif du système (Windows, macOS, Linux). */
fun chooseFile(title: String, extensions: List<String>): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.setFilenameFilter { _, name -> extensions.any { name.lowercase().endsWith(".$it") } }
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name)
}

private fun ago(t: Long) = ForumRules.ago(t, System.currentTimeMillis())

// ---- Lives ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivesScreen(c: DesktopContainer, nav: Nav) {
    val client = c.lives
    val machine = currentMachine(c)
    val me = signedIn(c)
    var sort by remember { mutableStateOf("recent") }
    var mine by remember { mutableStateOf(false) }
    var key by remember { mutableStateOf(0) }
    val lives = remember { mutableStateListOf<LiveItem>() }
    var mode by remember { mutableStateOf("open") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var contest by remember { mutableStateOf<com.livemachine.academy.data.lives.ContestView?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(sort, mine, key, machine.id) {
        if (client == null) return@LaunchedEffect
        loading = true
        if (sort == "contest") {
            when (val r = client.contest()) {
                is AppResult.Success -> {
                    contest = r.value; error = null
                    lives.clear(); lives.addAll(r.value.standings.map { it.live })
                }
                is AppResult.Failure -> error = errorText(r.error)
            }
            loading = false
            return@LaunchedEffect
        }
        contest = null
        when (val r = client.list(sort, if (mine) machine.id else null)) {
            is AppResult.Success -> { lives.clear(); lives.addAll(r.value.lives); mode = r.value.livesMode; error = null }
            is AppResult.Failure -> error = errorText(r.error)
        }
        loading = false
    }
    Page("Lives de la communauté", nav) {
        if (client == null) { item { EmptyState("Lives non configurés", "Cette version n'a pas l'adresse du serveur.") }; return@Page }
        item { Text("Écoute les lives des autres musiciens, partage le tien, like et commente.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sort == "recent", onClick = { sort = "recent" }, label = { Text("Récents") })
                FilterChip(selected = sort == "top", onClick = { sort = "top" }, label = { Text("Les plus likés") })
                FilterChip(selected = sort == "contest", onClick = { sort = "contest" }, label = { Text("Concours du mois") })
                FilterChip(selected = mine, onClick = { mine = !mine }, label = { Text(machine.myName(cap = true)) })
            }
        }
        item {
            when {
                mode == "readonly" && me?.isAdmin != true -> Text("Publication en pause : lecture seule.", color = MaterialTheme.colorScheme.secondary)
                me == null -> OutlinedButton(onClick = { nav.go(Screen.Account) }) { Text("Se connecter pour publier, liker, commenter") }
                else -> Row {
                    Button(onClick = { nav.go(Screen.PublishLive) }) { Text("Publier mon live") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { key++ }) { Text("Actualiser") }
                }
            }
        }
        val ct = contest
        if (sort == "contest" && ct != null && !loading) item {
            SectionCard {
                Eyebrow("Concours de ${ct.label} · ${ContestTexts.remaining(ct.endsAt, System.currentTimeMillis())}", color = MaterialTheme.colorScheme.secondary)
                Text("Les 3 lives les plus likés du mois gagnent du Premium", style = MaterialTheme.typography.titleMedium)
                Text(ContestTexts.prizes(ct.prizes))
            }
        }
        when {
            loading -> item { Text("Chargement…") }
            error != null -> item { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error) }
            lives.isEmpty() -> item { EmptyState("Aucun live pour l'instant", "Sois la première personne à partager le sien !") }
            else -> items(lives.toList(), key = { it.id }) { l ->
                SectionCard(onClick = { nav.go(Screen.Live(l.id)) }) {
                    ct?.standings?.firstOrNull { it.live.id == l.id }?.let { st ->
                        Text(ContestTexts.standingLine(st.rank, st.likes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Eyebrow(listOfNotNull(c.course.machine(l.machineId).name, l.style).joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
                    l.award?.let { Text("Trophée : ${ContestTexts.awardLabel(it)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                    Text(l.title, style = MaterialTheme.typography.titleMedium)
                    if (l.description.isNotBlank()) Text(l.description, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("${l.author} · ${ago(l.createdAt)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        IconButton(enabled = me != null, onClick = {
                            scope.launch {
                                (client.toggleLike(l.id) as? AppResult.Success)?.value?.let { r ->
                                    val i = lives.indexOfFirst { it.id == l.id }
                                    if (i >= 0) lives[i] = lives[i].copy(liked = r.liked, likeCount = r.likeCount)
                                }
                            }
                        }) { Icon(if (l.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "J'aime", tint = MaterialTheme.colorScheme.primary) }
                        Text("${l.likeCount} · ${plural(l.commentCount, "commentaire")}")
                    }
                }
            }
        }
        if (sort == "contest" && ct != null && !loading) {
            ct.previous.filter { it.winners.isNotEmpty() }.forEach { m ->
                item {
                    SectionCard {
                        Eyebrow("Gagnants de ${m.label}", color = MaterialTheme.colorScheme.secondary)
                        m.winners.forEach { w -> Text("${ContestTexts.rank(w.rank)} ${w.title} par ${w.author} · ${if (w.likes > 1) "${w.likes} likes" else "${w.likes} like"} · ${w.prizeMonths} mois de Premium") }
                    }
                }
            }
            item {
                SectionCard {
                    Eyebrow("Règlement")
                    ct.rules.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishLiveScreen(c: DesktopContainer, nav: Nav) {
    val client = c.lives ?: return EmptyState("Lives non configurés", "")
    val machine = currentMachine(c)
    var file by remember { mutableStateOf<File?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var style by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Page("Publier mon live", nav) {
        item {
            Section("1. Fichier audio") {
                Text("MP3, M4A/AAC, WAV, OGG, FLAC ou AIFF, 25 Mo maximum (≈ 20 min en MP3 160 kbit/s).", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(enabled = !sending, onClick = {
                    chooseFile("Fichier audio de ton live", LiveRules.EXTENSIONS)?.let { f -> file = f; error = LiveRules.sizeError(f.length()) }
                }) { Text(if (file == null) "Choisir le fichier" else "Changer de fichier") }
                file?.let { Text("${it.name} · ${LiveRules.formatSize(it.length())}") }
            }
        }
        item {
            Section("2. Présentation") {
                OutlinedTextField(title, { title = it.take(LiveRules.TITLE_MAX) }, label = { Text("Titre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it.take(LiveRules.DESCRIPTION_MAX) }, label = { Text("Description (facultatif)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Text("Machine : ${machine.fullName}")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = style == null, onClick = { style = null }, label = { Text("Sans style") })
                    MachineStyles.names(machine).forEach { s -> FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) }) }
                }
            }
        }
        item {
            Text(
                "Ton live sera public : tout le monde pourra l'écouter, le liker et le commenter, avec ton pseudo. Publie seulement ta propre musique. Tu peux le supprimer à tout moment.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        error?.let { e -> item { Text(e, color = MaterialTheme.colorScheme.error) } }
        item {
            Button(enabled = !sending, onClick = {
                val f = file
                error = when {
                    f == null -> "Choisis d'abord le fichier audio de ton live."
                    else -> LiveRules.sizeError(f.length()) ?: LiveRules.titleError(title)
                }
                if (error != null || f == null) return@Button
                sending = true
                scope.launch {
                    val bytes = withContext(Dispatchers.IO) { f.readBytes() }
                    when (val r = client.publish(title, description, machine.id, style, bytes, "application/octet-stream")) {
                        is AppResult.Success -> nav.go(Screen.Live(r.value.id))
                        is AppResult.Failure -> error = errorText(r.error)
                    }
                    sending = false
                }
            }) { Text(if (sending) "Envoi en cours…" else "Publier") }
        }
    }
}

@Composable
fun LiveScreen(c: DesktopContainer, nav: Nav, id: String) {
    val client = c.lives ?: return EmptyState("Lives non configurés", "")
    val me = signedIn(c)
    var live by remember { mutableStateOf<LiveItem?>(null) }
    val comments = remember { mutableStateListOf<LiveComment>() }
    var notice by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(id) {
        when (val r = client.detail(id)) {
            is AppResult.Success -> { live = r.value.live; comments.clear(); comments.addAll(r.value.comments) }
            is AppResult.Failure -> notice = errorText(r.error)
        }
    }
    fun delete(kind: String, itemId: String) = scope.launch {
        when (val r = client.delete(kind, itemId)) {
            is AppResult.Success -> if (kind == "live") nav.back() else { comments.removeAll { it.id == itemId }; live = live?.let { it.copy(commentCount = (it.commentCount - 1).coerceAtLeast(0)) } }
            is AppResult.Failure -> notice = errorText(r.error)
        }
    }
    fun report(kind: String, itemId: String) = scope.launch {
        val r = client.report(kind, itemId)
        notice = if (r is AppResult.Failure) errorText(r.error) else "Merci, signalement envoyé à la modération."
    }
    val l = live
    Page(l?.title ?: "Live", nav) {
        if (l == null) { item { Text(notice ?: "Chargement…") }; return@Page }
        item {
            SectionCard {
                Eyebrow(listOfNotNull(c.course.machine(l.machineId).fullName, l.style).joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
                Text("par ${l.author}${if (l.mine) " (toi)" else ""} · ${ago(l.createdAt)} · ${LiveRules.formatSize(l.sizeBytes)}", style = MaterialTheme.typography.labelMedium)
                if (l.description.isNotBlank()) Text(l.description)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Button(enabled = !opening, onClick = {
                        opening = true
                        scope.launch {
                            // Téléchargé dans un fichier temporaire puis ouvert dans le lecteur audio du système.
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    val ext = when { l.mime.contains("mpeg") -> "mp3"; l.mime.contains("mp4") -> "m4a"; l.mime.contains("wav") -> "wav"; l.mime.contains("ogg") -> "ogg"; l.mime.contains("flac") -> "flac"; else -> "aiff" }
                                    val f = File.createTempFile("live-", ".$ext").apply { deleteOnExit() }
                                    (URI(client.audioUrl(l.id)).toURL().openConnection() as HttpURLConnection).inputStream.use { input -> f.outputStream().use { input.copyTo(it) } }
                                    Desktop.getDesktop().open(f)
                                }
                            }
                            notice = result.exceptionOrNull()?.let { if (it is java.io.IOException) "Téléchargement impossible : vérifie ta connexion." else "Lecture impossible : aucun lecteur audio trouvé sur cet ordinateur." }
                            opening = false
                        }
                    }) { Text(if (opening) "Téléchargement…" else "▶ Écouter") }
                    IconButton(onClick = {
                        if (me == null) nav.go(Screen.Account) else scope.launch {
                            when (val r = client.toggleLike(l.id)) {
                                is AppResult.Success -> live = l.copy(liked = r.value.liked, likeCount = r.value.likeCount)
                                is AppResult.Failure -> notice = errorText(r.error)
                            }
                        }
                    }) { Icon(if (l.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "J'aime", tint = MaterialTheme.colorScheme.primary) }
                    Text("${l.likeCount} j'aime · ${plural(l.commentCount, "commentaire")}")
                    Spacer(Modifier.weight(1f))
                    if (l.mine || me?.isAdmin == true) TextButton(onClick = { delete("live", l.id) }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                    else if (me != null) TextButton(onClick = { report("live", l.id) }) { Text("Signaler") }
                }
                Text("Le live s'ouvre dans le lecteur audio de ton ordinateur.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        notice?.let { n -> item { Text(n, color = MaterialTheme.colorScheme.secondary) } }
        items(comments.toList(), key = { it.id }) { com ->
            SectionCard {
                Text(com.body)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("${com.author}${if (com.mine) " (toi)" else ""} · ${ago(com.createdAt)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    if (com.mine || me?.isAdmin == true) TextButton(onClick = { delete("comment", com.id) }) { Text("Supprimer") }
                    else if (me != null) TextButton(onClick = { report("comment", com.id) }) { Text("Signaler") }
                }
            }
        }
        item {
            if (me == null) OutlinedButton(onClick = { nav.go(Screen.Account) }) { Text("Se connecter pour liker et commenter") }
            else Column {
                OutlinedTextField(draft, { draft = it.take(ForumRules.BODY_MAX) }, label = { Text("Ton commentaire") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(enabled = draft.isNotBlank(), onClick = {
                    ForumRules.bodyError(draft)?.let { notice = it; return@Button }
                    scope.launch {
                        when (val r = client.comment(l.id, draft)) {
                            is AppResult.Success -> { comments.add(r.value); draft = ""; live = l.copy(commentCount = l.commentCount + 1) }
                            is AppResult.Failure -> notice = errorText(r.error)
                        }
                    }
                }) { Text("Envoyer") }
            }
        }
    }
}

// ---- Analyse audio ----

private val AUDIO_STYLES = listOf("hardtek", "tribe", "tribecore", "acidcore", "mentalcore", "autre")
private val AUDIO_GOALS = listOf("live", "création", "entraînement")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    var clip by remember { mutableStateOf<AudioClip?>(null) }
    var style by remember { mutableStateOf("hardtek") }
    var goal by remember { mutableStateOf("live") }
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var seconds by remember { mutableStateOf(0) }
    var stop by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<AudioAnalysisResult?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val samples = clip?.samples?.size
    Page("Analyse audio · ${machine.name}", nav) {
        if (!c.online) { item { EmptyState("Analyse non configurée", "Cette version n'a pas l'adresse du serveur.") }; return@Page }
        item {
            Text(
                "Importe un extrait WAV/AIFF ou enregistre ${machine.yourName()} au micro (${AudioClipRules.MIN_SECONDS} à ${AudioClipRules.MAX_SECONDS} s). " +
                    "Le serveur mesure tempo, kick, graves, énergie et breaks, puis l'IA donne des conseils à partir des seules mesures.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Section("1. L'extrait") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !busy && !recording, onClick = {
                        val f = chooseFile("Extrait audio (WAV ou AIFF)", listOf("wav", "aif", "aiff", "au")) ?: return@OutlinedButton
                        error = null; result = null
                        scope.launch {
                            runCatching { DesktopAudio.decode(f) }.onSuccess {
                                clip = it; info = if (it.truncated) "Seules les ${AudioClipRules.MAX_SECONDS} premières secondes sont gardées." else null
                            }.onFailure { error = (it as? UnsupportedAudioException)?.message ?: "Lecture du fichier impossible." }
                        }
                    }) { Text("Importer un fichier") }
                    if (!recording) OutlinedButton(enabled = !busy, onClick = {
                        error = null; result = null; recording = true; stop = false; seconds = 0
                        job = scope.launch {
                            runCatching { DesktopAudio.record({ stop }) { seconds = it } }
                                .onSuccess { clip = it }
                                .onFailure { error = (it as? UnsupportedAudioException)?.message ?: "Micro indisponible." }
                            recording = false
                        }
                    }) { Text("Enregistrer au micro") }
                    else Button(onClick = { stop = true }) { Text("Arrêter ($seconds s / ${AudioClipRules.MAX_SECONDS} s)") }
                }
                clip?.let { cl ->
                    Text("${cl.source} · ${"%.1f".format(AudioClipRules.durationSeconds(cl.samples.size))} s · ${AudioClipRules.formatSize(AudioClipRules.wavBytes(cl.samples.size))}")
                    AudioClipRules.validate(cl.samples.size)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { clip = null; result = null }) { Text("Abandonner l'extrait") }
                }
                info?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        item {
            Section("2. Style et objectif") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { AUDIO_STYLES.forEach { s -> FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) }) } }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { AUDIO_GOALS.forEach { g -> FilterChip(selected = goal == g, onClick = { goal = g }, label = { Text(g) }) } }
            }
        }
        if (samples != null) item {
            Section("3. Données envoyées") {
                val progress = currentProgress(c, machine.id)
                AudioClipRules.payloadDescription(samples, machine.fullName, style, goal, AssistantContextBuilder.level(machine, progress), 3).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Row(Modifier.fillMaxWidth().toggleable(consent, role = Role.Checkbox) { consent = it }, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                    Text("J'accepte l'envoi de cet extrait pour analyse (il n'est pas conservé par le serveur).")
                }
                Button(enabled = AudioClipRules.canSend(samples, consent, busy), onClick = {
                    val cl = clip ?: return@Button
                    busy = true; error = null
                    scope.launch {
                        val progressNow = c.progress.progressOf(machine.id).first()
                        val request = AudioAnalysisRequest(
                            machine = MachineInfo(machine.id, machine.fullName), style = style, goal = goal,
                            level = AssistantContextBuilder.level(machine, progressNow),
                            context = AssistantContextBuilder.relevantLessons(machine, "break transition kick basse filtre mute pattern scène tempo swing sidechain macro").take(3).map(AssistantContextBuilder::snippet),
                            audio = AudioPayload("wav", Base64.getEncoder().encodeToString(WavCodec.encodePcm16Mono(cl.samples, cl.sampleRate))),
                        )
                        when (val r = c.audioAnalyzer.analyze(request)) {
                            is AppResult.Success -> { result = r.value; clip = null; consent = false }
                            is AppResult.Failure -> error = errorText(r.error)
                        }
                        busy = false
                    }
                }) { Text(if (busy) "Analyse en cours…" else "Envoyer pour analyse") }
            }
        }
        error?.let { e -> item { Text(e, color = MaterialTheme.colorScheme.error) } }
        result?.let { r ->
            item {
                Section("Résultats") {
                    r.summary.forEach { m -> Text("${m.label} : ${m.value}${if (m.kind != "mesure") " (estimation)" else ""}") }
                    Spacer(Modifier.height(8.dp))
                    r.advice?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    r.adviceError?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                }
            }
        }
    }
}

// ---- Exercices et progression ----

@Composable
fun ExercisesScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val progress = currentProgress(c, machine.id)
    val scope = rememberCoroutineScope()
    Page("Exercices · ${machine.name}", nav) {
        val lessons = machine.lessons.filter { it.exercise != null }
        if (lessons.isEmpty()) { item { EmptyState("Pas encore d'exercices", "Le cours de cette machine attend son manuel officiel.") }; return@Page }
        items(lessons, key = { it.id }) { l ->
            val ex = l.exercise!!
            val done = ex.id in progress.completedExercises
            SectionCard(onClick = { nav.go(Screen.Lesson(l.id)) }) {
                Eyebrow(l.title, color = MaterialTheme.colorScheme.secondary)
                Text(ex.title, style = MaterialTheme.typography.titleMedium)
                Text("Réussi si : ${ex.successCriteria}", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { scope.launch { c.progress.setExerciseCompleted(ex.id, !done) } }) { Text(if (done) "Validé ✓ (annuler)" else "J'ai réussi") }
            }
        }
    }
}

@Composable
fun ProgressScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val p = currentProgress(c, machine.id)
    Page("Progression · ${machine.name}", nav) {
        val lessons = machine.lessons
        item {
            SectionCard {
                val done = lessons.count { p.isLessonDone(it.id) }
                Text("$done / ${lessons.size} leçons", style = MaterialTheme.typography.headlineSmall)
                ProgressLine(if (lessons.isEmpty()) 0f else done.toFloat() / lessons.size)
                Text("${plural(p.completedExercises.size, "exercice")} · ${plural(p.completedChallenges.size, "défi ou atelier", "défis ou ateliers")} · ${plural(p.wrongQuestions.size, "question")} à revoir")
            }
        }
        items(machine.modules, key = { it.id }) { m ->
            val best = p.bestQuizScores[ProgressRules.finalQuizId(m.id)]
            SectionCard(onClick = { nav.go(Screen.Module(m.id)) }) {
                Text("Module ${m.number} · ${m.title}", style = MaterialTheme.typography.titleMedium)
                val d = m.lessons.count { p.isLessonDone(it.id) }
                ProgressLine(if (m.lessons.isEmpty()) 0f else d.toFloat() / m.lessons.size)
                Text(
                    "$d / ${m.lessons.size} leçons · quiz final : ${best?.let { "${it.correct}/${it.total}" } ?: "—"}" +
                        if (ProgressRules.competenceAcquired(m, p)) " · compétence acquise" else if (ProgressRules.isValidated(m, p)) " · validé" else "",
                    color = if (ProgressRules.competenceAcquired(m, p)) Acid else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

// ---- Ateliers guidés ----

@Composable
fun WorkshopsScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val progress = currentProgress(c, machine.id)
    val unlockAll = currentSettings(c).unlockAllModules
    val scope = rememberCoroutineScope()
    Page("Ateliers · ${machine.name}", nav) {
        if (machine.workshops.isEmpty()) { item { EmptyState("Pas d'atelier pour cette machine", "Les ateliers guidés existent pour la Circuit Tracks ; les défis par style existent pour toutes les machines avec cours.") }; return@Page }
        items(machine.workshops, key = { it.id }) { w ->
            val module = machine.modules.firstOrNull { it.id == w.requiredModuleId }
            val open = unlockAll || module == null || ProgressRules.isValidated(module, progress)
            val done = w.id in progress.completedChallenges
            SectionCard {
                Eyebrow(w.kind.label, color = MaterialTheme.colorScheme.secondary)
                Text(w.title, style = MaterialTheme.typography.titleMedium)
                Text(w.goal)
                if (!open) Text("Se débloque quand le module ${module?.number} est validé.", style = MaterialTheme.typography.labelMedium)
                else {
                    w.steps.forEachIndexed { i, step ->
                        Row(
                            Modifier.fillMaxWidth().toggleable(progress.isStepDone(w.id, i), role = Role.Checkbox) { v -> scope.launch { c.progress.setStepCompleted(w.id, i, v) } },
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = progress.isStepDone(w.id, i), onCheckedChange = null, modifier = Modifier.padding(12.dp))
                            Text("${i + 1}. $step")
                        }
                    }
                    Text("Réussi si : ${w.successCriteria}", fontWeight = FontWeight.SemiBold)
                    w.manualRefs.forEach { ManualRefLine(it) }
                    Button(onClick = { scope.launch { c.progress.setChallengeCompleted(w.id, !done) } }) { Text(if (done) "Atelier validé (annuler)" else "Valider l'atelier") }
                }
            }
        }
    }
}

// ---- Repérage des commandes sur la photo de SA machine ----

private fun markKey(machineId: String, controlId: String) = stringPreferencesKey("mark_${machineId}_$controlId")
private fun photoFile(machineId: String): File = File(DesktopPaths.dataDir, "photo_$machineId.img")

@Composable
fun PhotoScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val controls = machine.identifiableControls
    var version by remember { mutableStateOf(0) }
    val image: ImageBitmap? = remember(machine.id, version) {
        photoFile(machine.id).takeIf { it.exists() }?.let { f -> runCatching { ImageIO.read(f)?.toComposeImageBitmap() }.getOrNull() }
    }
    val marks by remember(machine.id) {
        c.photoStore.data.map { prefs -> controls.mapNotNull { ctl -> prefs[markKey(machine.id, ctl.id)]?.split(",")?.let { (x, y) -> ctl.id to Offset(x.toFloat(), y.toFloat()) } }.toMap() }
    }.collectAsState(emptyMap())
    var quiz by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf<IdentifiableControl?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableStateOf(0 to 0) }
    var skipped by remember(machine.id) { mutableStateOf(setOf<String>()) }
    val scope = rememberCoroutineScope()
    val toMark = controls.firstOrNull { it.id !in marks && it.id !in skipped }
    fun nextQuestion() { target = controls.filter { it.id in marks }.randomOrNull(); feedback = null }
    Page("Photo · ${machine.name}", nav) {
        item {
            Text(
                "Choisis une photo de TA ${machine.name} vue de dessus. Repère chaque commande en cliquant dessus, puis entraîne-toi : « Où est … ? ». La photo reste sur cet ordinateur.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (controls.isEmpty()) { item { EmptyState("Pas de commandes à repérer", "Cette machine n'a pas encore sa fiche de commandes.") }; return@Page }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val f = chooseFile("Photo de ta machine", listOf("jpg", "jpeg", "png", "bmp")) ?: return@OutlinedButton
                    scope.launch(Dispatchers.IO) { f.copyTo(photoFile(machine.id), overwrite = true); version++ }
                }) { Text(if (image == null) "Choisir la photo" else "Changer de photo") }
                if (image != null) {
                    OutlinedButton(onClick = { quiz = false; skipped = emptySet(); scope.launch { c.photoStore.edit { p -> controls.forEach { p.remove(markKey(machine.id, it.id)) } } } }) { Text("Refaire les repères") }
                    if (marks.size >= minOf(4, controls.size)) Button(onClick = { quiz = true; score = 0 to 0; nextQuestion() }) { Text("M'entraîner") }
                }
            }
        }
        if (image == null) return@Page
        item {
            SectionCard {
                when {
                    quiz -> {
                        Eyebrow("Entraînement · ${score.first} / ${score.second}")
                        Text("Où est « ${target?.name} » ?", style = MaterialTheme.typography.titleLarge)
                        target?.let { ManualRefLine(it.manualRef) }
                        feedback?.let { Text(it, color = if (it.startsWith("Oui")) Acid else MaterialTheme.colorScheme.error) }
                        if (feedback != null) TextButton(onClick = ::nextQuestion) { Text("Question suivante") }
                        TextButton(onClick = { quiz = false }) { Text("Retour au repérage") }
                    }
                    toMark != null -> {
                        Eyebrow("Repérage · ${marks.size} / ${controls.size}")
                        Text("Clique sur « ${toMark.name} »", style = MaterialTheme.typography.titleLarge)
                        Text(toMark.hint, style = MaterialTheme.typography.bodySmall)
                        ManualRefLine(toMark.manualRef)
                        TextButton(onClick = { skipped = skipped + toMark.id }) { Text("Passer (absent de ma photo)") }
                    }
                    else -> Text("Toutes les commandes sont repérées : lance l'entraînement.")
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().aspectRatio(image.width.toFloat() / image.height)) {
                Image(image, contentDescription = "Photo de ta machine", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize().pointerInput(quiz, toMark?.id, target?.id, feedback) {
                    detectTapGestures { pos ->
                        val x = pos.x / size.width
                        val y = pos.y / size.height
                        if (quiz) {
                            val t = target ?: return@detectTapGestures
                            if (feedback != null) return@detectTapGestures
                            val m = marks[t.id] ?: return@detectTapGestures
                            val hit = PhotoRules.isHit(x, y, m.x, m.y)
                            score = (score.first + if (hit) 1 else 0) to (score.second + 1)
                            feedback = if (hit) "Oui, c'est bien « ${t.name} »." else "Non : le repère vert montre « ${t.name} »."
                        } else if (toMark != null) {
                            scope.launch { c.photoStore.edit { it[markKey(machine.id, toMark.id)] = "$x,$y" } }
                        }
                    }
                }) {
                    fun at(o: Offset) = Offset(o.x * size.width, o.y * size.height)
                    if (!quiz) marks.values.forEach { drawCircle(Color(0xFFFF2E93), 10f, at(it), style = Stroke(3f)) }
                    else if (feedback != null) target?.let { t -> marks[t.id]?.let { drawCircle(Color(0xFFC6FF4D), 16f, at(it), style = Stroke(4f)) } }
                }
            }
        }
    }
}

// ---- Confidentialité ----

@Composable
fun PrivacyScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<String?>(null) }
    Page("Confidentialité", nav) {
        item {
            Section("Mes données sur cet ordinateur") {
                Text("Dossier : ${DesktopPaths.dataDir.absolutePath}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { scope.launch { c.assistantHistory.clearAll(); info = "Historique de l'assistant effacé." } }) { Text("Effacer l'historique de l'assistant") }
                    OutlinedButton(onClick = {
                        scope.launch {
                            photoFile(machine.id).delete()
                            c.photoStore.edit { p -> machine.identifiableControls.forEach { p.remove(markKey(machine.id, it.id)) } }
                            info = "Photo et repères ${machine.ofName()} supprimés."
                        }
                    }) { Text("Supprimer la photo") }
                    OutlinedButton(onClick = { scope.launch { c.installId.reset(); info = "Identifiant d'installation réinitialisé." } }) { Text("Réinitialiser l'identifiant") }
                }
                info?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
            }
        }
        item {
            Row {
                TextButton(onClick = { nav.go(Screen.Legal("privacy")) }) { Text("Politique de confidentialité") }
                TextButton(onClick = { nav.go(Screen.Legal("terms")) }) { Text("Conditions d'utilisation") }
            }
        }
    }
}
