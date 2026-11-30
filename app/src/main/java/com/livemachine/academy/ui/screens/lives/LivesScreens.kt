package com.livemachine.academy.ui.screens.lives

import com.livemachine.academy.data.model.myName
import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.toRoute
import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.account.AccountState
import com.livemachine.academy.data.content.MachineStyles
import com.livemachine.academy.data.lives.LiveComment
import com.livemachine.academy.data.lives.LiveItem
import com.livemachine.academy.data.lives.ContestTexts
import com.livemachine.academy.data.lives.ContestView
import com.livemachine.academy.ui.components.AdBanner
import com.livemachine.academy.data.lives.LiveRules
import com.livemachine.academy.data.lives.LivesClient
import com.livemachine.academy.data.model.MachineProfile
import com.livemachine.academy.data.repository.CourseRepository
import com.livemachine.academy.data.repository.SettingsRepository
import com.livemachine.academy.domain.forum.ForumRules
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.appViewModelFactory
import com.livemachine.academy.ui.components.AppTopBar
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.Eyebrow
import com.livemachine.academy.ui.components.SectionCard
import com.livemachine.academy.ui.navigation.LiveRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun livesMessage(e: AppError): String = when (e) {
    AppError.Offline -> "Pas de connexion : les lives ont besoin d'Internet."
    AppError.RateLimited -> "Trop de demandes : réessaie dans quelques minutes."
    AppError.NotAvailable -> "Partage de lives non configuré dans cette version."
    AppError.Unauthorized -> "Connecte-toi à ton compte pour publier, liker ou commenter."
    AppError.RequiresPremium -> "Accès refusé."
    is AppError.QuotaExceeded -> e.message
    is AppError.Rejected -> e.message
    is AppError.Unexpected -> e.message
}

private fun ago(t: Long) = ForumRules.ago(t, System.currentTimeMillis())

// ---- Liste ----

data class LivesState(
    val sort: String = "recent",
    val onlyMyMachine: Boolean = false,
    val loading: Boolean = true,
    val lives: List<LiveItem> = emptyList(),
    val mode: String = "open",
    val error: String? = null,
    val contest: ContestView? = null,
)

class LivesViewModel(
    private val client: LivesClient?,
    private val course: CourseRepository,
    settings: SettingsRepository,
    accounts: AccountRepository,
) : ViewModel() {
    val available = client != null
    val machine: StateFlow<MachineProfile> = settings.settings.map { course.machine(it.selectedMachineId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, course.machine(null))
    val signedIn: StateFlow<AccountState.SignedIn?> = accounts.state.map { it as? AccountState.SignedIn }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _state = MutableStateFlow(LivesState())
    val state: StateFlow<LivesState> = _state.asStateFlow()

    init { refresh() }

    fun machineName(id: String) = course.machine(id).let { if (it.id == id) it.name else id }

    fun refresh() {
        val c = client ?: run { _state.update { it.copy(loading = false, error = livesMessage(AppError.NotAvailable)) }; return }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val s = _state.value
            if (s.sort == "contest") {
                when (val r = c.contest()) {
                    is AppResult.Success -> _state.update { it.copy(loading = false, contest = r.value) }
                    is AppResult.Failure -> _state.update { it.copy(loading = false, error = livesMessage(r.error)) }
                }
                return@launch
            }
            when (val r = c.list(s.sort, if (s.onlyMyMachine) machine.value.id else null)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, lives = r.value.lives, mode = r.value.livesMode) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, error = livesMessage(r.error)) }
            }
        }
    }

    fun sort(s: String) { _state.update { it.copy(sort = s) }; refresh() }
    fun onlyMyMachine(v: Boolean) { _state.update { it.copy(onlyMyMachine = v) }; refresh() }

    fun like(item: LiveItem) {
        val c = client ?: return
        viewModelScope.launch {
            when (val r = c.toggleLike(item.id)) {
                is AppResult.Success -> _state.update { s ->
                    s.copy(
                        lives = s.lives.map { if (it.id == item.id) it.copy(liked = r.value.liked, likeCount = r.value.likeCount) else it },
                        contest = s.contest?.let { ct -> ct.copy(standings = ct.standings.map { st -> if (st.live.id == item.id) st.copy(live = st.live.copy(liked = r.value.liked, likeCount = r.value.likeCount)) else st }) },
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(error = livesMessage(r.error)) }
            }
        }
    }

    companion object {
        val Factory = appViewModelFactory { c, _ -> LivesViewModel(c.livesClient, c.courseRepository, c.settingsRepository, c.accountRepository) }
    }
}

@Composable
fun LivesScreen(
    onBack: () -> Unit,
    onOpenLive: (String) -> Unit,
    onPublish: () -> Unit,
    onOpenAccount: () -> Unit,
    viewModel: LivesViewModel = viewModel(factory = LivesViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val me by viewModel.signedIn.collectAsStateWithLifecycle()
    val machine by viewModel.machine.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "Lives de la communauté", onBack = onBack)
        if (!viewModel.available) { EmptyState("Lives non configurés", "Cette version n'a pas l'adresse du serveur."); return@Column }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Écoute les lives des autres musiciens, partage le tien, like et commente.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = state.sort == "recent", onClick = { viewModel.sort("recent") }, label = { Text("Récents") }) }
                    item { FilterChip(selected = state.sort == "top", onClick = { viewModel.sort("top") }, label = { Text("Les plus likés") }) }
                    item { FilterChip(selected = state.sort == "contest", onClick = { viewModel.sort("contest") }, label = { Text("Concours du mois") }) }
                    item { FilterChip(selected = state.onlyMyMachine, onClick = { viewModel.onlyMyMachine(!state.onlyMyMachine) }, label = { Text(machine.myName(cap = true)) }) }
                }
            }
            item {
                when {
                    state.mode == "readonly" && me?.isAdmin != true -> Text("Publication en pause : lecture seule.", color = MaterialTheme.colorScheme.secondary)
                    me == null -> OutlinedButton(onClick = onOpenAccount) { Text("Se connecter pour publier, liker, commenter") }
                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onPublish) { Text("Publier mon live") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = viewModel::refresh) { Text("Actualiser") }
                    }
                }
            }
            when {
                state.loading -> item { Text("Chargement…") }
                state.error != null -> item {
                    SectionCard {
                        Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = viewModel::refresh) { Text("Réessayer") }
                    }
                }
                state.sort == "contest" -> state.contest?.let { ct ->
                    item { ContestHeader(ct) }
                    if (ct.standings.isEmpty()) item { EmptyState("Aucun live ce mois-ci", "Publie le tien : le concours est ouvert à tous les comptes.") }
                    items(ct.standings, key = { "c-" + it.live.id }) { st ->
                        Column {
                            Text(
                                "${ContestTexts.rank(st.rank)} · ${st.likes} like(s) comptés",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (st.rank <= ct.prizes.size && st.likes > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            LiveCard(st.live, viewModel.machineName(st.live.machineId), onClick = { onOpenLive(st.live.id) }, onLike = if (me != null) ({ viewModel.like(st.live) }) else null)
                        }
                    }
                    item { ContestFooter(ct) }
                }
                state.lives.isEmpty() -> item { EmptyState("Aucun live pour l'instant", "Sois la première personne à partager le sien !") }
                else -> items(state.lives, key = { it.id }) { l ->
                    LiveCard(l, viewModel.machineName(l.machineId), onClick = { onOpenLive(l.id) }, onLike = if (me != null) ({ viewModel.like(l) }) else null)
                }
            }
        }
        AdBanner()
    }
}

@Composable
private fun ContestHeader(ct: ContestView) {
    SectionCard {
        Eyebrow("Concours de ${ct.label} · ${ContestTexts.remaining(ct.endsAt, System.currentTimeMillis())}", color = MaterialTheme.colorScheme.secondary)
        Text("Les 3 lives les plus likés du mois gagnent du Premium", style = MaterialTheme.typography.titleMedium)
        Text(ContestTexts.prizes(ct.prizes), style = MaterialTheme.typography.bodyMedium)
        Text("Classement provisoire, mis à jour toutes les minutes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ContestFooter(ct: ContestView) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ct.previous.forEach { m ->
            SectionCard {
                Eyebrow("Gagnants de ${m.label}", color = MaterialTheme.colorScheme.secondary)
                if (m.winners.isEmpty()) Text("Aucun gagnant (aucun like compté).", style = MaterialTheme.typography.bodySmall)
                m.winners.forEach { w -> Text("${ContestTexts.rank(w.rank)} ${w.title} par ${w.author} · ${w.likes} like(s) · ${w.prizeMonths} mois de Premium", style = MaterialTheme.typography.bodyMedium) }
            }
        }
        SectionCard {
            Eyebrow("Règlement")
            ct.rules.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun LiveCard(l: LiveItem, machineName: String, onClick: () -> Unit, onLike: (() -> Unit)?) {
    SectionCard(onClick = onClick) {
        Eyebrow(listOfNotNull(machineName, l.style).joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
        l.award?.let { Text("Trophée : ${ContestTexts.awardLabel(it)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
        Text(l.title, style = MaterialTheme.typography.titleMedium)
        if (l.description.isNotBlank()) Text(l.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${l.author} · ${ago(l.createdAt)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            IconButton(onClick = { onLike?.invoke() }, enabled = onLike != null) {
                Icon(if (l.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "J'aime", tint = MaterialTheme.colorScheme.primary)
            }
            Text("${l.likeCount}")
            Spacer(Modifier.width(12.dp))
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Commentaires")
            Spacer(Modifier.width(4.dp))
            Text("${l.commentCount}")
        }
    }
}

// ---- Publication ----

data class PublishState(
    val uri: Uri? = null,
    val fileName: String = "",
    val size: Long = 0,
    val mime: String = "",
    val title: String = "",
    val description: String = "",
    val style: String? = null,
    val sending: Boolean = false,
    val error: String? = null,
)

class PublishLiveViewModel(
    private val app: Application,
    private val client: LivesClient?,
    private val course: CourseRepository,
    settings: SettingsRepository,
) : ViewModel() {
    val machine: StateFlow<MachineProfile> = settings.settings.map { course.machine(it.selectedMachineId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, course.machine(null))
    private val _state = MutableStateFlow(PublishState())
    val state: StateFlow<PublishState> = _state.asStateFlow()

    fun pick(uri: Uri) {
        val resolver = app.contentResolver
        var name = "audio"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                name = c.getString(0) ?: name
                if (!c.isNull(1)) size = c.getLong(1)
            }
        }
        _state.update { it.copy(uri = uri, fileName = name, size = size, mime = resolver.getType(uri).orEmpty(), error = size.takeIf { s -> s >= 0 }?.let(LiveRules::sizeError)) }
    }

    fun title(v: String) = _state.update { it.copy(title = v.take(LiveRules.TITLE_MAX), error = null) }
    fun description(v: String) = _state.update { it.copy(description = v.take(LiveRules.DESCRIPTION_MAX)) }
    fun style(v: String?) = _state.update { it.copy(style = v) }

    fun publish(onDone: (String) -> Unit) {
        val c = client ?: return
        val s = _state.value
        val uri = s.uri ?: run { _state.update { it.copy(error = "Choisis d'abord le fichier audio de ton live.") }; return }
        LiveRules.titleError(s.title)?.let { e -> _state.update { it.copy(error = e) }; return }
        _state.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { app.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null) { _state.update { it.copy(sending = false, error = "Lecture du fichier impossible.") }; return@launch }
            LiveRules.sizeError(bytes.size.toLong())?.let { e -> _state.update { it.copy(sending = false, error = e) }; return@launch }
            when (val r = c.publish(s.title, s.description, machine.value.id, s.style, bytes, s.mime)) {
                is AppResult.Success -> { _state.update { PublishState() }; onDone(r.value.id) }
                is AppResult.Failure -> _state.update { it.copy(sending = false, error = livesMessage(r.error)) }
            }
        }
    }

    companion object {
        val Factory = appViewModelFactory { c, _ -> PublishLiveViewModel(c.application, c.livesClient, c.courseRepository, c.settingsRepository) }
    }
}

@Composable
fun PublishLiveScreen(onBack: () -> Unit, onPublished: (String) -> Unit, viewModel: PublishLiveViewModel = viewModel(factory = PublishLiveViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val machine by viewModel.machine.collectAsStateWithLifecycle()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) viewModel.pick(uri) }
    Column(Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = "Publier mon live", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SectionCard {
                    Eyebrow("1. Fichier audio")
                    Text("MP3, M4A/AAC, WAV, OGG, FLAC ou AIFF, 25 Mo maximum (≈ 20 min en MP3 160 kbit/s).", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { pick.launch(arrayOf("audio/*")) }, enabled = !state.sending) { Text(if (state.uri == null) "Choisir le fichier" else "Changer de fichier") }
                    if (state.uri != null) Text("${state.fileName}${if (state.size >= 0) " · " + LiveRules.formatSize(state.size) else ""}", style = MaterialTheme.typography.labelLarge)
                }
            }
            item {
                SectionCard {
                    Eyebrow("2. Présentation")
                    OutlinedTextField(state.title, viewModel::title, label = { Text("Titre") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !state.sending)
                    OutlinedTextField(
                        state.description, viewModel::description, label = { Text("Description (facultatif)") }, minLines = 3, modifier = Modifier.fillMaxWidth(), enabled = !state.sending,
                        supportingText = { Text("${state.description.length} / ${LiveRules.DESCRIPTION_MAX}") },
                    )
                    Text("Machine : ${machine.fullName}", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = state.style == null, onClick = { viewModel.style(null) }, label = { Text("Sans style") }) }
                        items(MachineStyles.names(machine)) { s -> FilterChip(selected = state.style == s, onClick = { viewModel.style(s) }, label = { Text(s) }) }
                    }
                }
            }
            item {
                Text(
                    "Ton live sera public : tout le monde pourra l'écouter, le liker et le commenter, avec ton pseudo. " +
                        "Publie seulement ta propre musique (pas de morceaux d'autres artistes sans leur accord). Tu peux le supprimer à tout moment.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.error?.let { e -> item { Text(e, color = MaterialTheme.colorScheme.error) } }
            item { Button(onClick = { viewModel.publish(onPublished) }, enabled = !state.sending) { Text(if (state.sending) "Envoi en cours…" else "Publier") } }
        }
    }
}

// ---- Fiche d'un live : lecteur, likes, commentaires ----

data class LiveDetailState(
    val loading: Boolean = true,
    val live: LiveItem? = null,
    val comments: List<LiveComment> = emptyList(),
    val error: String? = null,
    val notice: String? = null,
    val draft: String = "",
    val sending: Boolean = false,
    val playing: Boolean = false,
    val preparing: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val deleted: Boolean = false,
)

class LiveDetailViewModel(
    handle: SavedStateHandle,
    private val client: LivesClient?,
    private val course: CourseRepository,
    accounts: AccountRepository,
) : ViewModel() {
    private val id = handle.toRoute<LiveRoute>().liveId
    val signedIn: StateFlow<AccountState.SignedIn?> = accounts.state.map { it as? AccountState.SignedIn }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _state = MutableStateFlow(LiveDetailState())
    val state: StateFlow<LiveDetailState> = _state.asStateFlow()
    private var player: MediaPlayer? = null
    private var ticker: Job? = null

    init { refresh() }

    fun machineName(machineId: String) = course.machine(machineId).let { if (it.id == machineId) it.fullName else machineId }

    fun refresh() {
        val c = client ?: return
        viewModelScope.launch {
            when (val r = c.detail(id)) {
                is AppResult.Success -> _state.update { it.copy(loading = false, live = r.value.live, comments = r.value.comments, error = null) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, error = livesMessage(r.error)) }
            }
        }
    }

    /** Lecture en continu depuis le serveur (MediaPlayer, aucun fichier gardé sur le téléphone). */
    fun togglePlay() {
        val c = client ?: return
        val p = player
        if (p != null && !_state.value.preparing) {
            if (p.isPlaying) { p.pause(); _state.update { it.copy(playing = false) } } else { p.start(); _state.update { it.copy(playing = true) }; tick() }
            return
        }
        if (p != null) return
        _state.update { it.copy(preparing = true, notice = null) }
        player = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).setUsage(AudioAttributes.USAGE_MEDIA).build())
            setOnPreparedListener { mp ->
                _state.update { it.copy(preparing = false, playing = true, durationMs = mp.duration.coerceAtLeast(0)) }
                mp.start()
                tick()
            }
            setOnCompletionListener { _state.update { it.copy(playing = false, positionMs = 0) } }
            setOnErrorListener { mp, _, _ ->
                _state.update { it.copy(preparing = false, playing = false, notice = "Lecture impossible (connexion ou format).") }
                mp.reset(); player = null; true
            }
            runCatching { setDataSource(c.audioUrl(id)); prepareAsync() }.onFailure {
                _state.update { it.copy(preparing = false, notice = "Lecture impossible.") }
                player = null
            }
        }
    }

    fun seek(fraction: Float) {
        val p = player ?: return
        val d = _state.value.durationMs
        if (d > 0) { p.seekTo((fraction * d).toInt()); _state.update { it.copy(positionMs = (fraction * d).toInt()) } }
    }

    private fun tick() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                val p = player ?: break
                runCatching { _state.update { it.copy(positionMs = p.currentPosition) } }
                if (!_state.value.playing) break
                delay(500)
            }
        }
    }

    fun like() {
        val c = client ?: return
        viewModelScope.launch {
            when (val r = c.toggleLike(id)) {
                is AppResult.Success -> _state.update { s -> s.copy(live = s.live?.copy(liked = r.value.liked, likeCount = r.value.likeCount)) }
                is AppResult.Failure -> _state.update { it.copy(notice = livesMessage(r.error)) }
            }
        }
    }

    fun draft(v: String) = _state.update { it.copy(draft = v.take(ForumRules.BODY_MAX)) }

    fun sendComment() {
        val c = client ?: return
        val text = _state.value.draft
        ForumRules.bodyError(text)?.let { e -> _state.update { it.copy(notice = e) }; return }
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            when (val r = c.comment(id, text)) {
                is AppResult.Success -> _state.update { s ->
                    s.copy(sending = false, draft = "", comments = s.comments + r.value, live = s.live?.copy(commentCount = s.live.commentCount + 1))
                }
                is AppResult.Failure -> _state.update { it.copy(sending = false, notice = livesMessage(r.error)) }
            }
        }
    }

    fun report(kind: String, itemId: String) {
        val c = client ?: return
        viewModelScope.launch {
            val r = c.report(kind, itemId)
            _state.update { it.copy(notice = if (r is AppResult.Failure) livesMessage(r.error) else "Merci, signalement envoyé à la modération.") }
        }
    }

    fun delete(kind: String, itemId: String) {
        val c = client ?: return
        viewModelScope.launch {
            when (val r = c.delete(kind, itemId)) {
                is AppResult.Success -> if (kind == "live") { release(); _state.update { it.copy(deleted = true) } } else {
                    _state.update { s -> s.copy(comments = s.comments.filterNot { it.id == itemId }, live = s.live?.copy(commentCount = (s.live.commentCount - 1).coerceAtLeast(0))) }
                }
                is AppResult.Failure -> _state.update { it.copy(notice = livesMessage(r.error)) }
            }
        }
    }

    private fun release() {
        ticker?.cancel()
        player?.release()
        player = null
    }

    override fun onCleared() = release()

    companion object {
        val Factory = appViewModelFactory { c, handle -> LiveDetailViewModel(handle, c.livesClient, c.courseRepository, c.accountRepository) }
    }
}

private fun time(ms: Int): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }

@Composable
fun LiveDetailScreen(onBack: () -> Unit, onOpenAccount: () -> Unit, viewModel: LiveDetailViewModel = viewModel(factory = LiveDetailViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val me by viewModel.signedIn.collectAsStateWithLifecycle()
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    Column(Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = state.live?.title ?: "Live", onBack = onBack)
        val live = state.live
        if (live == null) {
            Text(state.error ?: "Chargement…", modifier = Modifier.padding(16.dp))
            return@Column
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SectionCard {
                    Eyebrow(listOfNotNull(viewModel.machineName(live.machineId), live.style).joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
                    live.award?.let { Text("Trophée : ${ContestTexts.awardLabel(it)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                    Text(live.title, style = MaterialTheme.typography.titleLarge)
                    Text("par ${live.author}${if (live.mine) " (toi)" else ""} · ${ago(live.createdAt)}", style = MaterialTheme.typography.labelMedium)
                    if (live.description.isNotBlank()) { Spacer(Modifier.height(6.dp)); Text(live.description) }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledIconButton(onClick = viewModel::togglePlay, enabled = !state.preparing) {
                            Icon(if (state.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (state.playing) "Pause" else "Écouter")
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Slider(
                                value = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f,
                                onValueChange = viewModel::seek, enabled = state.durationMs > 0,
                            )
                            Text(if (state.preparing) "Chargement…" else "${time(state.positionMs)} / ${time(state.durationMs)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (me != null) viewModel.like() else onOpenAccount() }) {
                            Icon(if (live.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "J'aime", tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("${live.likeCount} j'aime · ${live.commentCount} commentaire(s)", modifier = Modifier.weight(1f))
                        if (live.mine || me?.isAdmin == true) TextButton(onClick = { viewModel.delete("live", live.id) }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                        else if (me != null) TextButton(onClick = { viewModel.report("live", live.id) }) { Text("Signaler") }
                    }
                }
            }
            state.notice?.let { n -> item { Text(n, color = MaterialTheme.colorScheme.secondary) } }
            items(state.comments, key = { it.id }) { com ->
                SectionCard {
                    Text(com.body)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${com.author}${if (com.mine) " (toi)" else ""} · ${ago(com.createdAt)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        if (com.mine || me?.isAdmin == true) TextButton(onClick = { viewModel.delete("comment", com.id) }) { Text("Supprimer") }
                        else if (me != null) TextButton(onClick = { viewModel.report("comment", com.id) }) { Text("Signaler") }
                    }
                }
            }
        }
        AdBanner()
        if (me == null) {
            OutlinedButton(onClick = onOpenAccount, modifier = Modifier.padding(12.dp)) { Text("Se connecter pour liker et commenter") }
        } else {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(state.draft, viewModel::draft, Modifier.weight(1f), placeholder = { Text("Ton commentaire…") }, maxLines = 4, enabled = !state.sending)
                Spacer(Modifier.width(8.dp))
                Button(onClick = viewModel::sendComment, enabled = state.draft.isNotBlank() && !state.sending) { Text("Envoyer") }
            }
        }
    }
}
