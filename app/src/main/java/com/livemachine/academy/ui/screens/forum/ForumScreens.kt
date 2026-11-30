package com.livemachine.academy.ui.screens.forum

import com.livemachine.academy.data.model.ofName
import com.livemachine.academy.data.model.yourName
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.livemachine.academy.domain.forum.ForumRules
import com.livemachine.academy.ui.components.AppTopBar
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.Eyebrow
import com.livemachine.academy.ui.components.SectionCard

private const val TOPIC = "topic"
private const val REPLY = "reply"

@Composable
fun ForumScreen(
    onBack: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenAccount: () -> Unit = {},
    viewModel: ForumViewModel = viewModel(factory = ForumViewModel.Factory),
) {
    val machine by viewModel.machine.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val pseudo by viewModel.pseudo.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val now = remember(state.topics) { System.currentTimeMillis() }

    Column(Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = "Forum · ${machine.name}", onBack = onBack)
        if (!viewModel.available) {
            EmptyState("Forum non configuré", "Cette version de l'app n'a pas l'adresse du serveur. Le reste de l'application fonctionne hors ligne.")
            return@Column
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Échange avec les autres utilisateurs ${machine.ofName()} : questions, patterns, idées de live.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = state.style == null, onClick = { viewModel.filter(null) }, label = { Text("Tous") }) }
                    items(viewModel.styles) { s ->
                        FilterChip(selected = state.style == s, onClick = { viewModel.filter(s) }, label = { Text(s) })
                    }
                }
            }
            if (state.forumMode == "readonly") {
                item {
                    Text(
                        "Forum en lecture seule pour le moment" + if (isAdmin) " (tu peux écrire : admin)." else ".",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            item {
                if (state.forumMode == "readonly" && !isAdmin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = viewModel::refresh) { Icon(Icons.Outlined.Refresh, contentDescription = "Actualiser") }
                    }
                } else if (pseudo == null) {
                    LoginCard(onOpenAccount)
                } else if (!prefs.rulesAccepted) {
                    CharterCard(viewModel::acceptRules)
                } else if (state.composing) {
                    SectionCard {
                        Eyebrow("Nouveau sujet · $pseudo")
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.draftTitle, onValueChange = viewModel::onTitle, label = { Text("Titre") },
                            singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !state.posting,
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.draftBody, onValueChange = viewModel::onBody, label = { Text("Message") },
                            minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth(), enabled = !state.posting,
                            supportingText = { Text("${state.draftBody.length} / ${ForumRules.BODY_MAX}") },
                        )
                        Text("Style (facultatif)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { FilterChip(selected = state.draftStyle == null, onClick = { viewModel.onDraftStyle(null) }, label = { Text("Aucun") }) }
                            items(viewModel.styles) { s ->
                                FilterChip(selected = state.draftStyle == s, onClick = { viewModel.onDraftStyle(s) }, label = { Text(s) })
                            }
                        }
                        state.formError?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = { viewModel.post(onOpenTopic) }, enabled = !state.posting) { Text(if (state.posting) "Publication…" else "Publier") }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { viewModel.compose(false) }, enabled = !state.posting) { Text("Annuler") }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { viewModel.compose(true) }) { Text("Nouveau sujet") }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = viewModel::refresh) { Icon(Icons.Outlined.Refresh, contentDescription = "Actualiser") }
                    }
                }
            }
            when {
                state.loading -> item { Loading("Chargement des sujets…") }
                state.error != null -> item {
                    SectionCard {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = viewModel::refresh) { Text("Réessayer") }
                    }
                }
                state.topics.isEmpty() -> item {
                    EmptyState("Aucun sujet", "Lance la première discussion sur ${machine.yourName()}${state.style?.let { " en $it" } ?: ""}.")
                }
                else -> items(state.topics, key = { it.id }) { t ->
                    SectionCard(onClick = { onOpenTopic(t.id) }) {
                        Badges(t.pinned, t.locked, t.style)
                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(t.body, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${t.author} · ${ForumRules.ago(t.lastActivity, now)} · ${t.replyCount} réponse${if (t.replyCount > 1) "s" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ForumTopicScreen(
    onBack: () -> Unit,
    onOpenAccount: () -> Unit = {},
    viewModel: ForumTopicViewModel = viewModel(factory = ForumTopicViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val pseudo by viewModel.pseudo.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val now = remember(state.replies, state.topic) { System.currentTimeMillis() }

    Column(Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = "Forum", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val topic = state.topic
            when {
                state.loading && topic == null -> item { Loading("Chargement…") }
                topic == null -> item {
                    SectionCard {
                        Text(state.error ?: "Sujet introuvable.", color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = viewModel::refresh) { Text("Réessayer") }
                    }
                }
                else -> {
                    item {
                        SectionCard {
                            Badges(topic.pinned, topic.locked, topic.style)
                            Text(topic.title, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Text(topic.body, style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(8.dp))
                            Meta(topic.author, ForumRules.ago(topic.createdAt, now), mine = topic.mine) { viewModel.report(TOPIC, topic.id) }
                            if (isAdmin) {
                                AdminActions(
                                    listOf(
                                        (if (topic.pinned) "unpin" else "pin") to (if (topic.pinned) "Désépingler" else "Épingler"),
                                        (if (topic.locked) "unlock" else "lock") to (if (topic.locked) "Déverrouiller" else "Verrouiller"),
                                        "delete" to "Supprimer",
                                    ),
                                ) { viewModel.moderate(TOPIC, topic.id, it) }
                            }
                        }
                    }
                    item {
                        Text(
                            "${state.replies.size} réponse${if (state.replies.size > 1) "s" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    items(state.replies, key = { it.id }) { r ->
                        SectionCard {
                            Text(r.body, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(6.dp))
                            Meta(r.author, ForumRules.ago(r.createdAt, now), mine = r.mine) { viewModel.report(REPLY, r.id) }
                            if (isAdmin) AdminActions(listOf("delete" to "Supprimer")) { viewModel.moderate(REPLY, r.id, it) }
                        }
                    }
                    state.notice?.let { n ->
                        item {
                            SectionCard {
                                Text(n, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = viewModel::dismissNotice) { Text("OK") }
                            }
                        }
                    }
                    item {
                        Text(
                            "Les conseils des membres ne sont pas vérifiés : le cours et le manuel font foi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        val locked = state.topic?.locked == true && !isAdmin
        if (locked) {
            Text(
                "Sujet verrouillé : plus de nouvelles réponses.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        } else if (state.topic != null) {
            if (pseudo == null) {
                Column(Modifier.padding(12.dp)) { LoginCard(onOpenAccount) }
            } else if (!prefs.rulesAccepted) {
                Column(Modifier.padding(12.dp)) { CharterCard(viewModel::acceptRules) }
            } else {
                state.formError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp))
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.draft,
                        onValueChange = viewModel::onDraft,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Répondre en tant que $pseudo…") },
                        maxLines = 5,
                        enabled = !state.sending,
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(onClick = viewModel::send, enabled = state.draft.isNotBlank() && !state.sending) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Envoyer")
                    }
                }
            }
        }
    }
}

@Composable
private fun Badges(pinned: Boolean, locked: Boolean, style: String?) {
    val parts = listOfNotNull(if (pinned) "Épinglé" else null, if (locked) "Verrouillé" else null, style)
    if (parts.isNotEmpty()) Eyebrow(parts.joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
}

/** Boutons d'administration ; la suppression demande une confirmation. */
@Composable
private fun AdminActions(actions: List<Pair<String, String>>, onAction: (String) -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Admin :", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        actions.forEach { (action, label) ->
            if (action == "delete" && confirmDelete) {
                TextButton(onClick = { confirmDelete = false; onAction("delete") }) { Text("Confirmer", color = MaterialTheme.colorScheme.error) }
            } else {
                TextButton(onClick = { if (action == "delete") confirmDelete = true else onAction(action) }) { Text(label) }
            }
        }
    }
}

@Composable
private fun Meta(author: String, ago: String, mine: Boolean, onReport: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$author${if (mine) " (toi)" else ""} · $ago",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (!mine) {
            if (confirm) {
                TextButton(onClick = { confirm = false; onReport() }) { Text("Confirmer le signalement") }
            } else {
                IconButton(onClick = { confirm = true }) { Icon(Icons.Outlined.Flag, contentDescription = "Signaler") }
            }
        }
    }
}

/** Il faut un compte (pseudo unique) pour écrire ; la lecture est libre. */
@Composable
private fun LoginCard(onOpenAccount: () -> Unit) {
    SectionCard {
        Text("Connecte-toi pour écrire", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Lire le forum est libre. Pour publier, répondre ou signaler, il faut un compte : ton pseudo est unique et personne ne peut l'utiliser à ta place.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = onOpenAccount) { Text("Se connecter / créer un compte") }
    }
}

/** Charte acceptée une fois sur ce téléphone avant de publier. */
@Composable
private fun CharterCard(onAccept: () -> Unit) {
    SectionCard {
        Text("Charte du forum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        ForumRules.CHARTER.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAccept) { Text("J'accepte la charte") }
    }
}

@Composable
private fun Loading(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
