package com.livemachine.academy.desktop

import com.livemachine.academy.domain.plural
import com.livemachine.academy.data.model.yourName
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.livemachine.academy.data.account.AccountInfo
import com.livemachine.academy.data.account.AccountState
import com.livemachine.academy.data.admin.AdminSettings
import com.livemachine.academy.data.admin.AdminStats
import com.livemachine.academy.data.admin.FlaggedItem
import com.livemachine.academy.data.assistant.ChatMessage
import com.livemachine.academy.data.content.MachineStyles
import com.livemachine.academy.data.forum.ForumPrefs
import com.livemachine.academy.data.forum.ForumReply
import com.livemachine.academy.data.forum.ForumTopic
import com.livemachine.academy.data.forum.NewReplyRequest
import com.livemachine.academy.data.forum.NewTopicRequest
import com.livemachine.academy.domain.account.AccountRules
import com.livemachine.academy.domain.assistant.AssistantContextBuilder
import com.livemachine.academy.domain.forum.ForumRules
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.Eyebrow
import com.livemachine.academy.ui.components.SectionCard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

fun errorText(e: AppError): String = when (e) {
    AppError.Offline -> "Pas de connexion à Internet. Les cours restent disponibles hors ligne."
    AppError.RateLimited -> "Trop de demandes : réessaie dans quelques minutes."
    AppError.NotAvailable -> "Fonction non configurée dans cette version (adresse du serveur absente)."
    AppError.Unauthorized -> "Session expirée : reconnecte-toi."
    AppError.RequiresPremium -> "Accès refusé."
    is AppError.QuotaExceeded -> e.message
    is AppError.Rejected -> e.message
    is AppError.Unexpected -> e.message
}

@Composable
fun signedIn(c: DesktopContainer): AccountState.SignedIn? =
    c.accounts.state.collectAsState(AccountState.Guest).value as? AccountState.SignedIn

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, secret: Boolean = false, type: KeyboardType = KeyboardType.Text, enabled: Boolean = true) =
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, enabled = enabled,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type), modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )

@Composable
private fun Feedback(error: String?, info: String?) {
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    info?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
}

// ---- Assistant IA ----

@Composable
fun AssistantScreen(c: DesktopContainer, nav: Nav, lessonId: String?) {
    val lesson = lessonId?.let(c.course::lesson)
    val machine = lesson?.let { c.course.machineOfModule(it.moduleId) } ?: currentMachine(c)
    val messages by remember(machine.id) { c.assistantHistory.history(machine.id) }.collectAsState(emptyList())
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    LaunchedEffect(messages.size, sending) { if (messages.isNotEmpty()) list.animateScrollToItem(messages.size) }
    fun send(text: String) {
        val q = text.trim()
        if (q.isEmpty() || sending) return
        input = ""; sending = true; error = null
        scope.launch {
            val previous = messages
            c.assistantHistory.append(machine.id, ChatMessage(ChatMessage.USER, q, System.currentTimeMillis()))
            val request = AssistantContextBuilder.build(machine, lesson, previous, q, c.progress.progressOf(machine.id).first())
            when (val r = c.assistant.ask(request)) {
                is AppResult.Success -> c.assistantHistory.append(machine.id, ChatMessage(ChatMessage.ASSISTANT, r.value, System.currentTimeMillis()))
                is AppResult.Failure -> error = errorText(r.error)
            }
            sending = false
        }
    }
    Column(Modifier.fillMaxSize()) {
        com.livemachine.academy.ui.components.AppTopBar(title = "Assistant · ${machine.name}", onBack = if (nav.stack.size > 1) nav::back else null)
        if (!c.online) { EmptyState("Assistant non configuré", "Cette version n'a pas l'adresse du serveur."); return@Column }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 24.dp), state = list, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    (lesson?.let { "Contexte : leçon « ${it.title} ». " } ?: "Contexte : ${machine.yourName()}. ") +
                        "Réponses générées par IA à partir des leçons et du manuel cité ; les idées créatives sont des suggestions.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(messages) { m ->
                val mine = m.role == ChatMessage.USER
                Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(
                        m.text, style = MaterialTheme.typography.bodyLarge,
                        color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.widthIn(max = 640.dp)
                            .background(if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                    )
                }
            }
            if (sending) item { Text("L'assistant réfléchit…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it.take(AssistantContextBuilder.MESSAGE_MAX_CHARS) }, Modifier.weight(1f),
                placeholder = { Text("Pose ta question…") }, maxLines = 4, enabled = !sending,
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { send(input) }, enabled = input.isNotBlank() && !sending) { Text("Envoyer") }
            if (messages.isNotEmpty()) TextButton(onClick = { scope.launch { c.assistantHistory.clear(machine.id) } }) { Text("Effacer") }
        }
    }
}

// ---- Forum ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForumScreen(c: DesktopContainer, nav: Nav) {
    val machine = currentMachine(c)
    val me = signedIn(c)
    val prefs by c.forumPrefs.prefs.collectAsState(ForumPrefs())
    var style by remember(machine.id) { mutableStateOf<String?>(null) }
    var topics by remember { mutableStateOf<List<ForumTopic>>(emptyList()) }
    var mode by remember { mutableStateOf("open") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var composing by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var draftStyle by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(machine.id, style, refreshKey) {
        loading = true; error = null
        when (val r = c.forum.topics(machine.id, style)) {
            is AppResult.Success -> { topics = r.value.topics; mode = r.value.forumMode }
            is AppResult.Failure -> error = errorText(r.error)
        }
        loading = false
    }
    val styles = MachineStyles.names(machine)
    val now = System.currentTimeMillis()
    Page("Forum · ${machine.name}", nav) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = style == null, onClick = { style = null }, label = { Text("Tous") })
                styles.forEach { s -> FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) }) }
            }
        }
        item {
            when {
                mode == "readonly" && me?.isAdmin != true -> Text("Forum en lecture seule pour le moment.", color = MaterialTheme.colorScheme.secondary)
                me == null -> SectionCard {
                    Text("Connecte-toi pour écrire", style = MaterialTheme.typography.titleMedium)
                    Text("Lire est libre ; publier, répondre et signaler demandent un compte (pseudo unique).")
                    Button(onClick = { nav.go(Screen.Account) }) { Text("Se connecter / créer un compte") }
                }
                !prefs.rulesAccepted -> SectionCard {
                    Text("Charte du forum", style = MaterialTheme.typography.titleMedium)
                    ForumRules.CHARTER.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    Button(onClick = { scope.launch { c.forumPrefs.acceptRules() } }) { Text("J'accepte la charte") }
                }
                composing -> SectionCard {
                    Eyebrow("Nouveau sujet · ${me?.displayName.orEmpty()}")
                    Field(title, { title = it.take(ForumRules.TITLE_MAX) }, "Titre")
                    OutlinedTextField(body, { body = it.take(ForumRules.BODY_MAX) }, label = { Text("Message") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = draftStyle == null, onClick = { draftStyle = null }, label = { Text("Aucun style") })
                        styles.forEach { s -> FilterChip(selected = draftStyle == s, onClick = { draftStyle = s }, label = { Text(s) }) }
                    }
                    formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Row {
                        Button(onClick = {
                            formError = ForumRules.titleError(title) ?: ForumRules.bodyError(body)
                            if (formError == null) scope.launch {
                                when (val r = c.forum.createTopic(NewTopicRequest(machine.id, draftStyle, title.trim(), body.trim(), me?.displayName.orEmpty()))) {
                                    is AppResult.Success -> { composing = false; title = ""; body = ""; refreshKey++; nav.go(Screen.Topic(r.value.id)) }
                                    is AppResult.Failure -> formError = errorText(r.error)
                                }
                            }
                        }) { Text("Publier") }
                        TextButton(onClick = { composing = false }) { Text("Annuler") }
                    }
                }
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { composing = true }) { Text("Nouveau sujet") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { refreshKey++ }) { Text("Actualiser") }
                }
            }
        }
        when {
            loading -> item { Text("Chargement…") }
            error != null -> item { Column { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error); TextButton(onClick = { refreshKey++ }) { Text("Réessayer") } } }
            topics.isEmpty() -> item { EmptyState("Aucun sujet", "Lance la première discussion sur ${machine.yourName()}.") }
            else -> items(topics, key = { it.id }) { t ->
                SectionCard(onClick = { nav.go(Screen.Topic(t.id)) }) {
                    val badges = listOfNotNull(if (t.pinned) "Épinglé" else null, if (t.locked) "Verrouillé" else null, t.style)
                    if (badges.isNotEmpty()) Eyebrow(badges.joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                    Text(t.body, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                    Text("${t.author} · ${ForumRules.ago(t.lastActivity, now)} · ${plural(t.replyCount, "réponse")}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun TopicScreen(c: DesktopContainer, nav: Nav, topicId: String) {
    val me = signedIn(c)
    val prefs by c.forumPrefs.prefs.collectAsState(ForumPrefs())
    var topic by remember { mutableStateOf<ForumTopic?>(null) }
    val replies = remember { mutableStateListOf<ForumReply>() }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var refreshKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(topicId, refreshKey) {
        when (val r = c.forum.thread(topicId)) {
            is AppResult.Success -> { topic = r.value.topic; replies.clear(); replies.addAll(r.value.replies); error = null }
            is AppResult.Failure -> error = errorText(r.error)
        }
    }
    fun moderate(kind: String, id: String, action: String) = scope.launch {
        val r = c.admin?.moderate(kind, id, action) ?: return@launch
        notice = if (r is AppResult.Failure) errorText(r.error) else "Action d'administration effectuée."
        if (action == "delete" && kind == "topic") nav.back() else refreshKey++
    }
    fun report(kind: String, id: String) = scope.launch {
        notice = when (val r = c.forum.report(kind, id)) {
            is AppResult.Success -> if (r.value) "Message masqué après plusieurs signalements." else "Signalement envoyé à la modération."
            is AppResult.Failure -> errorText(r.error)
        }
    }
    val now = System.currentTimeMillis()
    val admin = me?.isAdmin == true
    Page(topic?.title ?: "Forum", nav) {
        val t = topic
        if (t == null) { item { Text(error ?: "Chargement…") }; return@Page }
        item {
            SectionCard {
                val badges = listOfNotNull(if (t.pinned) "Épinglé" else null, if (t.locked) "Verrouillé" else null, t.style)
                if (badges.isNotEmpty()) Eyebrow(badges.joinToString(" · "), color = MaterialTheme.colorScheme.secondary)
                Text(t.body, style = MaterialTheme.typography.bodyLarge)
                Text("${t.author}${if (t.mine) " (toi)" else ""} · ${ForumRules.ago(t.createdAt, now)}", style = MaterialTheme.typography.labelMedium)
                Row {
                    if (!t.mine && me != null) TextButton(onClick = { report("topic", t.id) }) { Text("Signaler") }
                    if (admin) {
                        TextButton(onClick = { moderate("topic", t.id, if (t.pinned) "unpin" else "pin") }) { Text(if (t.pinned) "Désépingler" else "Épingler") }
                        TextButton(onClick = { moderate("topic", t.id, if (t.locked) "unlock" else "lock") }) { Text(if (t.locked) "Déverrouiller" else "Verrouiller") }
                        TextButton(onClick = { moderate("topic", t.id, "delete") }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        item { Text("${plural(replies.size, "réponse")}", style = MaterialTheme.typography.titleSmall) }
        items(replies.toList(), key = { it.id }) { r ->
            SectionCard {
                Text(r.body)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${r.author}${if (r.mine) " (toi)" else ""} · ${ForumRules.ago(r.createdAt, now)}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    if (!r.mine && me != null) TextButton(onClick = { report("reply", r.id) }) { Text("Signaler") }
                    if (admin) TextButton(onClick = { moderate("reply", r.id, "delete") }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        notice?.let { n -> item { Text(n, color = MaterialTheme.colorScheme.secondary) } }
        item {
            when {
                t.locked && !admin -> Text("Sujet verrouillé : plus de nouvelles réponses.")
                me == null -> Button(onClick = { nav.go(Screen.Account) }) { Text("Se connecter pour répondre") }
                !prefs.rulesAccepted -> Button(onClick = { scope.launch { c.forumPrefs.acceptRules() } }) { Text("J'accepte la charte du forum") }
                else -> Column {
                    OutlinedTextField(draft, { draft = it.take(ForumRules.BODY_MAX) }, label = { Text("Répondre en tant que ${me?.displayName.orEmpty()}") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(enabled = draft.isNotBlank(), onClick = {
                        val e = ForumRules.bodyError(draft)
                        if (e != null) { notice = e; return@Button }
                        scope.launch {
                            when (val r = c.forum.reply(t.id, NewReplyRequest(draft.trim(), me?.displayName.orEmpty()))) {
                                is AppResult.Success -> { replies.add(r.value); draft = "" }
                                is AppResult.Failure -> notice = errorText(r.error)
                            }
                        }
                    }) { Text("Envoyer") }
                }
            }
        }
        item { Text("Les conseils des membres ne sont pas vérifiés : le cours et le manuel font foi.", style = MaterialTheme.typography.bodySmall) }
    }
}

// ---- Compte ----

@Composable
fun AccountScreen(c: DesktopContainer, nav: Nav) {
    val me = signedIn(c)
    var mode by remember { mutableStateOf("login") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var pseudo by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run(block: suspend () -> AppResult<*>, ok: suspend () -> Unit) {
        busy = true; error = null; info = null
        scope.launch {
            when (val r = block()) {
                is AppResult.Success -> ok()
                is AppResult.Failure -> error = errorText(r.error)
            }
            busy = false
        }
    }
    val sync: suspend () -> Unit = {
        when (val r = c.syncManager.syncAll()) {
            is AppResult.Success -> info = "Progression synchronisée avec ton compte."
            is AppResult.Failure -> error = errorText(r.error)
        }
    }
    Page("Mon compte", nav) {
        if (!c.online) { item { EmptyState("Comptes non configurés", "Cette version n'a pas l'adresse du serveur.") }; return@Page }
        if (me != null) {
            item {
                SectionCard {
                    Text(me.displayName.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                    Text(me.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (me.banned) Text("Compte suspendu : tu ne peux plus écrire sur le forum.", color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Text("Ta progression est copiée sur ton compte et fusionnée avec celle de ton téléphone (rien de validé n'est perdu).", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !busy, onClick = { run({ AppResult.Success(Unit) }) { sync() } }) { Text(if (busy) "Synchronisation…" else "Synchroniser maintenant") }
                        if (me.isAdmin) OutlinedButton(onClick = { nav.go(Screen.Admin) }) { Text("Mode admin") }
                        OutlinedButton(onClick = { scope.launch { c.accounts.signOut() } }) { Text("Se déconnecter") }
                    }
                }
            }
            item {
                SectionCard {
                    if (deleting) {
                        Text("Suppression définitive : compte, e-mail, progression copiée, tes lives et ton abonnement Premium du site (résilié immédiatement). Tes messages du forum restent, signés « [compte supprimé] ».", style = MaterialTheme.typography.bodySmall)
                        Field(password, { password = it }, "Mot de passe", secret = true)
                        Row {
                            Button(enabled = !busy, onClick = { run({ c.accounts.deleteAccount(password) }) { deleting = false; password = ""; info = "Compte supprimé." } }) { Text("Supprimer mon compte") }
                            TextButton(onClick = { deleting = false }) { Text("Annuler") }
                        }
                    } else TextButton(onClick = { deleting = true }) { Text("Supprimer mon compte", color = MaterialTheme.colorScheme.error) }
                }
            }
            item { Feedback(error, info) }
            return@Page
        }
        item {
            Text("Un compte te donne un pseudo unique sur le forum et la même progression sur ton PC et ton téléphone. Les cours marchent sans compte.", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == "login", onClick = { mode = "login"; error = null }, label = { Text("Connexion") })
                FilterChip(selected = mode == "register", onClick = { mode = "register"; error = null }, label = { Text("Créer un compte") })
            }
        }
        item {
            SectionCard {
                Field(email, { email = it.take(254) }, "E-mail", type = KeyboardType.Email, enabled = !busy)
                when (mode) {
                    "login" -> {
                        Field(password, { password = it }, "Mot de passe", secret = true, enabled = !busy)
                        Row {
                            Button(enabled = !busy, onClick = {
                                error = AccountRules.emailError(email) ?: if (password.isEmpty()) "Mot de passe manquant." else null
                                if (error == null) run({ c.accounts.login(email, password) }) { password = ""; sync() }
                            }) { Text(if (busy) "Connexion…" else "Se connecter") }
                            TextButton(onClick = { mode = "forgot" }) { Text("Mot de passe oublié ?") }
                        }
                    }
                    "register" -> {
                        Field(pseudo, { pseudo = it.take(ForumRules.PSEUDO_MAX) }, "Pseudo public (unique)", enabled = !busy)
                        Field(password, { password = it }, "Mot de passe (8 caractères, lettre + chiffre)", secret = true, enabled = !busy)
                        Field(confirm, { confirm = it }, "Confirme le mot de passe", secret = true, enabled = !busy)
                        ForumRules.CHARTER.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(selected = accepted, onClick = { accepted = !accepted }, label = { Text("J'accepte la charte, les conditions et la politique de confidentialité") })
                            TextButton(onClick = { nav.go(Screen.Legal("privacy")) }) { Text("Lire") }
                        }
                        Button(enabled = !busy, onClick = {
                            error = AccountRules.emailError(email) ?: ForumRules.pseudoError(pseudo) ?: AccountRules.passwordError(password)
                                ?: (if (password != confirm) "Les deux mots de passe sont différents." else null)
                                ?: (if (!accepted) "Accepte la charte pour créer ton compte." else null)
                            if (error == null) run({ c.accounts.register(email, password, pseudo) }) { password = ""; confirm = ""; sync() }
                        }) { Text(if (busy) "Création…" else "Créer mon compte") }
                    }
                    "forgot" -> {
                        Text("Un code à 6 chiffres va être envoyé à cette adresse (pense aux spams).", style = MaterialTheme.typography.bodySmall)
                        Row {
                            Button(enabled = !busy, onClick = {
                                error = AccountRules.emailError(email)
                                if (error == null) run({ c.accounts.forgotPassword(email) }) { mode = "reset"; info = "Si un compte existe, le code a été envoyé." }
                            }) { Text("Recevoir un code") }
                            TextButton(onClick = { mode = "reset" }) { Text("J'ai déjà un code") }
                            TextButton(onClick = { mode = "login" }) { Text("Retour") }
                        }
                    }
                    else -> {
                        Field(code, { code = it.filter(Char::isDigit).take(6) }, "Code reçu par e-mail", type = KeyboardType.Number, enabled = !busy)
                        Field(password, { password = it }, "Nouveau mot de passe", secret = true, enabled = !busy)
                        Button(enabled = !busy, onClick = {
                            error = AccountRules.emailError(email) ?: AccountRules.codeError(code) ?: AccountRules.passwordError(password)
                            if (error == null) run({ c.accounts.resetPassword(email, code, password) }) { password = ""; sync() }
                        }) { Text("Changer le mot de passe") }
                    }
                }
            }
        }
        item { Feedback(error, info) }
    }
}

// ---- Administration ----

@Composable
fun AdminScreen(c: DesktopContainer, nav: Nav) {
    val me = signedIn(c)
    val client = c.admin
    var tab by remember { mutableStateOf("dashboard") }
    var stats by remember { mutableStateOf<AdminStats?>(null) }
    var settings by remember { mutableStateOf<AdminSettings?>(null) }
    val flagged = remember { mutableStateListOf<FlaggedItem>() }
    val users = remember { mutableStateListOf<AccountInfo>() }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun <T> load(block: suspend () -> AppResult<T>, ok: (T) -> Unit) = scope.launch {
        error = null
        when (val r = block()) {
            is AppResult.Success -> ok(r.value)
            is AppResult.Failure -> error = errorText(r.error)
        }
    }
    LaunchedEffect(tab, me?.isAdmin) {
        if (me?.isAdmin != true || client == null) return@LaunchedEffect
        info = null
        when (tab) {
            "dashboard" -> load({ client.stats() }) { stats = it }
            "settings" -> load({ client.settings() }) { settings = it }
            "moderation" -> load({ client.flagged() }) { flagged.clear(); flagged.addAll(it) }
        }
    }
    Page("Administration", nav) {
        if (me?.isAdmin != true || client == null) { item { EmptyState("Accès réservé", "Cet écran est réservé au compte administrateur.") }; return@Page }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("dashboard" to "Tableau de bord", "settings" to "Réglages", "moderation" to "Modération", "users" to "Utilisateurs").forEach { (k, l) ->
                    FilterChip(selected = tab == k, onClick = { tab = k }, label = { Text(l) })
                }
            }
        }
        item { Feedback(error, info) }
        when (tab) {
            "dashboard" -> stats?.let { s ->
                item {
                    SectionCard {
                        Text("Comptes : ${s.accounts ?: "?"}", style = MaterialTheme.typography.titleLarge)
                        Text("Sujets : ${s.topics ?: "?"} · Réponses : ${s.replies ?: "?"}")
                        Text("Lives : ${s.lives ?: "?"} · Commentaires de lives : ${s.comments ?: "?"}")
                        Text("À modérer : ${s.flagged} (dont ${s.hidden} masqués)", fontWeight = FontWeight.SemiBold, color = if (s.flagged > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            "settings" -> settings?.let { s -> item { AdminSettingsForm(s) { next -> load({ client.saveSettings(next) }) { settings = it; info = "Réglages enregistrés." } } } }
            "moderation" -> {
                if (flagged.isEmpty()) item { EmptyState("Rien à modérer", "Aucun message signalé ou masqué.") }
                items(flagged.toList(), key = { it.id }) { f ->
                    SectionCard {
                        val kindLabel = mapOf("topic" to "Sujet", "reply" to "Réponse", "live" to "Live", "live_comment" to "Commentaire de live")[f.kind] ?: f.kind
                        Eyebrow("$kindLabel · ${c.course.machine(f.machineId).name} · ${plural(f.reports, "signalement")}${if (f.hidden) " · masqué" else ""}", color = MaterialTheme.colorScheme.secondary)
                        if (f.kind == "reply" || f.kind == "live_comment") Text("Dans « ${f.topicTitle} »", style = MaterialTheme.typography.labelMedium)
                        f.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                        Text(f.body)
                        Text("par ${f.author}", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val act = { a: String -> load({ client.moderate(f.kind, f.id, a) }) { flagged.removeAll { it.id == f.id }; info = "Action effectuée." } }
                            OutlinedButton(onClick = { act("delete") }) { Text("Supprimer") }
                            OutlinedButton(onClick = { act(if (f.hidden) "restore" else "dismiss") }) { Text(if (f.hidden) "Rétablir" else "Garder") }
                        }
                    }
                }
            }
            else -> {
                item {
                    SectionCard {
                        Field(query, { query = it }, "E-mail exact ou pseudo")
                        Button(enabled = query.trim().length >= 2, onClick = { load({ client.findUsers(query) }) { users.clear(); users.addAll(it); if (it.isEmpty()) info = "Aucun compte trouvé." } }) { Text("Chercher") }
                    }
                }
                items(users.toList(), key = { it.id }) { u ->
                    SectionCard {
                        Text(u.pseudo + if (u.admin) " (admin)" else "", style = MaterialTheme.typography.titleMedium)
                        Text(u.email)
                        Text(if (u.banned) "Suspendu" else "Actif")
                        if (!u.admin) OutlinedButton(onClick = {
                            load({ client.setBanned(u.id, !u.banned) }) { updated -> users.replaceAll { if (it.id == updated.id) updated else it } }
                        }) { Text(if (u.banned) "Réactiver" else "Suspendre") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsForm(s: AdminSettings, onSave: (AdminSettings) -> Unit) {
    var announcement by remember(s) { mutableStateOf(s.announcement) }
    var mode by remember(s) { mutableStateOf(s.forumMode) }
    var topics by remember(s) { mutableStateOf(s.topicsPerDay.toString()) }
    var replies by remember(s) { mutableStateOf(s.repliesPerDay.toString()) }
    var reports by remember(s) { mutableStateOf(s.hideAfterReports.toString()) }
    var words by remember(s) { mutableStateOf(s.bannedWords.joinToString(", ")) }
    var livesMode by remember(s) { mutableStateOf(s.livesMode) }
    var livesPerDay by remember(s) { mutableStateOf(s.livesPerDay.toString()) }
    SectionCard {
        Eyebrow("Annonce sur l'accueil")
        OutlinedTextField(announcement, { announcement = it.take(280) }, Modifier.fillMaxWidth(), placeholder = { Text("Vide = pas d'annonce") }, minLines = 2)
        Eyebrow("Forum")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("open" to "Ouvert", "readonly" to "Lecture seule", "closed" to "Fermé").forEach { (v, l) -> FilterChip(selected = mode == v, onClick = { mode = v }, label = { Text(l) }) }
        }
        Field(topics, { topics = it.filter(Char::isDigit).take(3) }, "Sujets par jour et par membre (0–100)", type = KeyboardType.Number)
        Field(replies, { replies = it.filter(Char::isDigit).take(3) }, "Réponses par jour et par membre (0–500)", type = KeyboardType.Number)
        Field(reports, { reports = it.filter(Char::isDigit).take(2) }, "Masquer après N signalements (1–50)", type = KeyboardType.Number)
        Eyebrow("Partage de lives")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("open" to "Ouvert", "readonly" to "Lecture seule", "closed" to "Fermé").forEach { (v, l) -> FilterChip(selected = livesMode == v, onClick = { livesMode = v }, label = { Text(l) }) }
        }
        Field(livesPerDay, { livesPerDay = it.filter(Char::isDigit).take(2) }, "Lives publiés par jour et par membre (0–50)", type = KeyboardType.Number)
        OutlinedTextField(words, { words = it }, Modifier.fillMaxWidth(), label = { Text("Mots interdits en plus (séparés par des virgules)") }, minLines = 2)
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            onSave(
                AdminSettings(
                    announcement.trim(), mode,
                    topics.toIntOrNull() ?: s.topicsPerDay, replies.toIntOrNull() ?: s.repliesPerDay, reports.toIntOrNull() ?: s.hideAfterReports,
                    words.split(',', '\n').map { it.trim() }.filter { it.length >= 2 },
                    livesMode, livesPerDay.toIntOrNull() ?: s.livesPerDay,
                ),
            )
        }) { Text("Enregistrer") }
    }
}
