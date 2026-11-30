package com.livemachine.academy.ui.screens.admin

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.livemachine.academy.data.account.AccountInfo
import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.account.AccountState
import com.livemachine.academy.data.admin.AdminClient
import com.livemachine.academy.data.admin.AdminSettings
import com.livemachine.academy.data.admin.AdminStats
import com.livemachine.academy.data.admin.FlaggedItem
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.appViewModelFactory
import com.livemachine.academy.ui.components.AppTopBar
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.Eyebrow
import com.livemachine.academy.ui.components.SectionCard
import com.livemachine.academy.ui.screens.account.accountMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminTab(val label: String) { DASHBOARD("Tableau de bord"), SETTINGS("Réglages"), MODERATION("Modération"), USERS("Utilisateurs") }

/** Types d'éléments modérés (valeurs du serveur). */
val KIND_LABELS = mapOf("topic" to "Sujet", "reply" to "Réponse", "live" to "Live", "live_comment" to "Commentaire de live").withDefault { it }

/** Libellés des modes du forum (valeurs du serveur). */
val FORUM_MODES = listOf("open" to "Ouvert", "readonly" to "Lecture seule", "closed" to "Fermé")

data class AdminUiState(
    val tab: AdminTab = AdminTab.DASHBOARD,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val stats: AdminStats? = null,
    val settings: AdminSettings? = null,
    val flagged: List<FlaggedItem> = emptyList(),
    val users: List<AccountInfo> = emptyList(),
    val searched: Boolean = false,
)

class AdminViewModel(private val client: AdminClient?, accounts: AccountRepository) : ViewModel() {
    val isAdmin: StateFlow<Boolean> = accounts.state.map { (it as? AccountState.SignedIn)?.isAdmin == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    private fun <T> load(block: suspend (AdminClient) -> AppResult<T>, onSuccess: (T) -> Unit) {
        val c = client ?: return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val r = block(c)) {
                is AppResult.Success -> { _state.update { it.copy(loading = false) }; onSuccess(r.value) }
                is AppResult.Failure -> _state.update { it.copy(loading = false, error = accountMessage(r.error)) }
            }
        }
    }

    fun open(tab: AdminTab) {
        _state.update { it.copy(tab = tab, error = null, info = null) }
        when (tab) {
            AdminTab.DASHBOARD -> load({ it.stats() }) { s -> _state.update { it.copy(stats = s) } }
            AdminTab.SETTINGS -> load({ it.settings() }) { s -> _state.update { it.copy(settings = s) } }
            AdminTab.MODERATION -> load({ it.flagged() }) { f -> _state.update { it.copy(flagged = f) } }
            AdminTab.USERS -> Unit
        }
    }

    fun saveSettings(s: AdminSettings) = load({ it.saveSettings(s) }) { saved ->
        _state.update { it.copy(settings = saved, info = "Réglages enregistrés (visibles dans l'app sous 30 secondes).") }
    }

    fun moderate(item: FlaggedItem, action: String) = load({ it.moderate(item.kind, item.id, action) }) {
        _state.update { s -> s.copy(flagged = s.flagged.filterNot { it.id == item.id }, info = "Action effectuée.") }
    }

    fun search(query: String) = load({ it.findUsers(query) }) { users -> _state.update { it.copy(users = users, searched = true) } }

    fun setBanned(user: AccountInfo, banned: Boolean) = load({ it.setBanned(user.id, banned) }) { updated ->
        _state.update { s -> s.copy(users = s.users.map { if (it.id == updated.id) updated else it }, info = if (banned) "Compte suspendu." else "Compte réactivé.") }
    }

    companion object {
        val Factory = appViewModelFactory { c, _ -> AdminViewModel(c.adminClient, c.accountRepository) }
    }
}

@Composable
fun AdminScreen(onBack: () -> Unit, viewModel: AdminViewModel = viewModel(factory = AdminViewModel.Factory)) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(isAdmin) { if (isAdmin) viewModel.open(state.tab) }

    Column(Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = "Administration", onBack = onBack)
        if (!isAdmin) {
            EmptyState("Accès réservé", "Cet écran est réservé au compte administrateur.")
            return@Column
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdminTab.entries) { t -> FilterChip(selected = state.tab == t, onClick = { viewModel.open(t) }, label = { Text(t.label) }) }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.error?.let { e -> item { Text(e, color = MaterialTheme.colorScheme.error) } }
            state.info?.let { i -> item { Text(i, color = MaterialTheme.colorScheme.secondary) } }
            if (state.loading) item { Text("Chargement…", style = MaterialTheme.typography.bodyMedium) }
            when (state.tab) {
                AdminTab.DASHBOARD -> state.stats?.let { s -> item { Dashboard(s) { viewModel.open(AdminTab.MODERATION) } } }
                AdminTab.SETTINGS -> state.settings?.let { s -> item { SettingsForm(s, enabled = !state.loading, onSave = viewModel::saveSettings) } }
                AdminTab.MODERATION -> {
                    if (!state.loading && state.flagged.isEmpty()) item { EmptyState("Rien à modérer", "Aucun message signalé ou masqué.") }
                    items(state.flagged, key = { it.id }) { f -> FlaggedCard(f, enabled = !state.loading) { action -> viewModel.moderate(f, action) } }
                }
                AdminTab.USERS -> {
                    item { UserSearch(enabled = !state.loading, onSearch = viewModel::search) }
                    if (state.searched && state.users.isEmpty() && !state.loading) item { Text("Aucun compte avec cet e-mail ou ce pseudo.") }
                    items(state.users, key = { it.id }) { u -> UserCard(u, enabled = !state.loading) { viewModel.setBanned(u, it) } }
                }
            }
        }
    }
}

@Composable
private fun Dashboard(s: AdminStats, onOpenModeration: () -> Unit) {
    SectionCard {
        Eyebrow("Communauté")
        Spacer(Modifier.height(6.dp))
        Text("Comptes : ${s.accounts ?: "?"}", style = MaterialTheme.typography.titleMedium)
        Text("Sujets du forum : ${s.topics ?: "?"}", style = MaterialTheme.typography.bodyLarge)
        Text("Réponses : ${s.replies ?: "?"}", style = MaterialTheme.typography.bodyLarge)
        Text("Lives partagés : ${s.lives ?: "?"} · commentaires : ${s.comments ?: "?"}", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(10.dp))
        Text(
            "À modérer : ${s.flagged} (dont ${s.hidden} masqué${if (s.hidden > 1) "s" else ""} automatiquement)",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (s.flagged > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        if (s.flagged > 0) TextButton(onClick = onOpenModeration) { Text("Ouvrir la modération") }
        Spacer(Modifier.height(6.dp))
        Text("Base : ${s.store}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsForm(s: AdminSettings, enabled: Boolean, onSave: (AdminSettings) -> Unit) {
    var announcement by rememberSaveable(s) { mutableStateOf(s.announcement) }
    var mode by rememberSaveable(s) { mutableStateOf(s.forumMode) }
    var topics by rememberSaveable(s) { mutableStateOf(s.topicsPerDay.toString()) }
    var replies by rememberSaveable(s) { mutableStateOf(s.repliesPerDay.toString()) }
    var reports by rememberSaveable(s) { mutableStateOf(s.hideAfterReports.toString()) }
    var words by rememberSaveable(s) { mutableStateOf(s.bannedWords.joinToString(", ")) }
    var livesMode by rememberSaveable(s) { mutableStateOf(s.livesMode) }
    var livesPerDay by rememberSaveable(s) { mutableStateOf(s.livesPerDay.toString()) }
    SectionCard {
        Eyebrow("Annonce sur l'accueil")
        OutlinedTextField(
            value = announcement, onValueChange = { announcement = it.take(280) }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Vide = pas d'annonce") }, minLines = 2, maxLines = 4, enabled = enabled,
            supportingText = { Text("${announcement.length} / 280") },
        )
        Spacer(Modifier.height(8.dp))
        Eyebrow("Forum")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FORUM_MODES.forEach { (value, label) -> FilterChip(selected = mode == value, onClick = { mode = value }, label = { Text(label) }) }
        }
        Text(
            when (mode) {
                "readonly" -> "Tout le monde peut lire ; seuls les admins peuvent écrire."
                "closed" -> "Forum invisible pour les membres."
                else -> "Fonctionnement normal."
            },
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
        NumberField("Sujets par jour et par membre (0–100)", topics, enabled) { topics = it }
        NumberField("Réponses par jour et par membre (0–500)", replies, enabled) { replies = it }
        NumberField("Masquer après N signalements (1–50)", reports, enabled) { reports = it }
        Spacer(Modifier.height(8.dp))
        Eyebrow("Partage de lives")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FORUM_MODES.forEach { (value, label) -> FilterChip(selected = livesMode == value, onClick = { livesMode = value }, label = { Text(label) }) }
        }
        NumberField("Lives publiés par jour et par membre (0–50)", livesPerDay, enabled) { livesPerDay = it }
        OutlinedTextField(
            value = words, onValueChange = { words = it }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            label = { Text("Mots interdits en plus du filtre (séparés par des virgules)") }, minLines = 2, enabled = enabled,
        )
        Spacer(Modifier.height(10.dp))
        Button(
            enabled = enabled,
            onClick = {
                onSave(
                    AdminSettings(
                        announcement = announcement.trim(),
                        forumMode = mode,
                        topicsPerDay = topics.toIntOrNull() ?: s.topicsPerDay,
                        repliesPerDay = replies.toIntOrNull() ?: s.repliesPerDay,
                        hideAfterReports = reports.toIntOrNull() ?: s.hideAfterReports,
                        bannedWords = words.split(',', '\n').map { it.trim() }.filter { it.length >= 2 },
                        livesMode = livesMode,
                        livesPerDay = livesPerDay.toIntOrNull() ?: s.livesPerDay,
                    ),
                )
            },
        ) { Text("Enregistrer") }
    }
}

@Composable
private fun NumberField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.filter(Char::isDigit).take(3)) }, label = { Text(label) },
        singleLine = true, enabled = enabled, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

@Composable
private fun FlaggedCard(f: FlaggedItem, enabled: Boolean, onAction: (String) -> Unit) {
    var confirmDelete by rememberSaveable(f.id) { mutableStateOf(false) }
    SectionCard {
        Eyebrow(
            KIND_LABELS.getValue(f.kind) + " · ${com.livemachine.academy.data.content.MachineCatalog.byId(f.machineId).name} · ${f.reports} signalement${if (f.reports > 1) "s" else ""}" +
                if (f.hidden) " · masqué" else "",
            color = if (f.hidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
        )
        if (f.kind == "reply" || f.kind == "live_comment") Text("Dans « ${f.topicTitle} »", style = MaterialTheme.typography.labelMedium)
        f.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        Text(f.body, style = MaterialTheme.typography.bodyMedium)
        Text("par ${f.author}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        if (confirmDelete) {
            Row {
                Button(onClick = { confirmDelete = false; onAction("delete") }, enabled = enabled) { Text("Confirmer la suppression") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { confirmDelete = false }) { Text("Annuler") }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { confirmDelete = true }, enabled = enabled) { Text("Supprimer") }
                OutlinedButton(onClick = { onAction(if (f.hidden) "restore" else "dismiss") }, enabled = enabled) {
                    Text(if (f.hidden) "Rétablir" else "Garder")
                }
            }
        }
    }
}

@Composable
private fun UserSearch(enabled: Boolean, onSearch: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    SectionCard {
        Text("Chercher un compte par e-mail exact ou par pseudo.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = query, onValueChange = { query = it.take(254) }, singleLine = true, enabled = enabled,
            label = { Text("E-mail ou pseudo") }, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Button(onClick = { onSearch(query) }, enabled = enabled && query.trim().length >= 2) { Text("Chercher") }
    }
}

@Composable
private fun UserCard(u: AccountInfo, enabled: Boolean, onBan: (Boolean) -> Unit) {
    SectionCard {
        Text(u.pseudo + if (u.admin) " (admin)" else "", style = MaterialTheme.typography.titleMedium)
        Text(u.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(if (u.banned) "Suspendu : ne peut plus écrire sur le forum." else "Actif", style = MaterialTheme.typography.labelMedium)
        if (!u.admin) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { onBan(!u.banned) }, enabled = enabled) { Text(if (u.banned) "Réactiver" else "Suspendre") }
        }
    }
}
