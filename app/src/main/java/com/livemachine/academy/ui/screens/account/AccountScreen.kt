package com.livemachine.academy.ui.screens.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.account.AccountState
import com.livemachine.academy.data.sync.ProgressSyncManager
import com.livemachine.academy.domain.account.AccountRules
import com.livemachine.academy.domain.forum.ForumRules
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.ui.appViewModelFactory
import com.livemachine.academy.ui.components.AppTopBar
import com.livemachine.academy.ui.components.EmptyState
import com.livemachine.academy.ui.components.SectionCard
import com.livemachine.academy.ui.navigation.LegalRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AccountMode { LOGIN, REGISTER, FORGOT, RESET }

data class AccountUiState(
    val mode: AccountMode = AccountMode.LOGIN,
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
)

internal fun accountMessage(error: AppError): String = when (error) {
    AppError.Offline -> "Pas de connexion : le compte a besoin d'Internet. Les cours restent disponibles hors ligne."
    AppError.RateLimited -> "Trop de demandes : réessaie dans quelques minutes."
    AppError.NotAvailable -> "Comptes non configurés dans cette version."
    AppError.Unauthorized -> "Session expirée : reconnecte-toi."
    is AppError.Rejected -> error.message
    is AppError.QuotaExceeded -> error.message
    AppError.RequiresPremium -> "Accès refusé."
    is AppError.Unexpected -> error.message
}

class AccountViewModel(
    private val accounts: AccountRepository,
    private val syncManager: ProgressSyncManager,
) : ViewModel() {
    val available = accounts.available
    val account: StateFlow<AccountState> = accounts.state.stateIn(viewModelScope, SharingStarted.Eagerly, AccountState.Guest)
    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    fun mode(m: AccountMode) = _state.update { it.copy(mode = m, error = null, info = if (m == AccountMode.RESET) it.info else null) }

    private fun run(block: suspend () -> AppResult<*>, onSuccess: suspend () -> Unit = {}) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null, info = null) }
        viewModelScope.launch {
            when (val r = block()) {
                is AppResult.Success -> { _state.update { it.copy(busy = false) }; onSuccess() }
                is AppResult.Failure -> _state.update { it.copy(busy = false, error = accountMessage(r.error)) }
            }
        }
    }

    private fun invalid(message: String?): Boolean {
        if (message != null) _state.update { it.copy(error = message) }
        return message != null
    }

    fun login(email: String, password: String) {
        if (invalid(AccountRules.emailError(email) ?: if (password.isEmpty()) "Mot de passe manquant." else null)) return
        run({ accounts.login(email, password) }) { sync() }
    }

    fun register(email: String, password: String, confirm: String, pseudo: String, rulesAccepted: Boolean) {
        val error = AccountRules.emailError(email) ?: ForumRules.pseudoError(pseudo) ?: AccountRules.passwordError(password)
            ?: (if (password != confirm) "Les deux mots de passe sont différents." else null)
            ?: (if (!rulesAccepted) "Accepte la charte et la politique de confidentialité pour créer ton compte." else null)
        if (invalid(error)) return
        run({ accounts.register(email, password, pseudo) }) { sync() }
    }

    fun forgot(email: String) {
        if (invalid(AccountRules.emailError(email))) return
        run({ accounts.forgotPassword(email) }) {
            _state.update { it.copy(mode = AccountMode.RESET, info = "Si un compte existe pour cette adresse, un code à 6 chiffres vient d'y être envoyé (pense aux spams).") }
        }
    }

    fun reset(email: String, code: String, password: String) {
        if (invalid(AccountRules.emailError(email) ?: AccountRules.codeError(code) ?: AccountRules.passwordError(password))) return
        run({ accounts.resetPassword(email, code, password) }) { sync() }
    }

    fun changePassword(old: String, new: String, onDone: () -> Unit) {
        if (invalid(AccountRules.passwordError(new))) return
        run({ accounts.changePassword(old, new) }) {
            _state.update { it.copy(info = "Mot de passe modifié. Tes autres téléphones devront se reconnecter.") }
            onDone()
        }
    }

    fun sync() = run({ syncManager.syncAll() }) {
        _state.update { it.copy(info = "Progression synchronisée avec ton compte.") }
    }

    fun signOut() {
        viewModelScope.launch { accounts.signOut(); _state.update { AccountUiState() } }
    }

    fun delete(password: String) {
        if (invalid(if (password.isEmpty()) "Entre ton mot de passe pour confirmer." else null)) return
        run({ accounts.deleteAccount(password) }) {
            _state.update { AccountUiState(info = "Compte supprimé. Ta progression reste sur ce téléphone.") }
        }
    }

    companion object {
        val Factory = appViewModelFactory { c, _ -> AccountViewModel(c.accountRepository, c.progressSyncManager) }
    }
}

@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onOpenLegal: (String) -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    viewModel: AccountViewModel = viewModel(factory = AccountViewModel.Factory),
) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().imePadding()) {
        AppTopBar(title = "Mon compte", onBack = onBack)
        if (!viewModel.available) {
            EmptyState("Comptes non configurés", "Cette version de l'app n'a pas l'adresse du serveur. Les cours fonctionnent hors ligne sans compte.")
            return@Column
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val a = account) {
                is AccountState.SignedIn -> SignedIn(a, state, viewModel, onOpenAdmin)
                AccountState.Guest -> Guest(state, viewModel, onOpenLegal)
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            state.info?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun Guest(state: AccountUiState, vm: AccountViewModel, onOpenLegal: (String) -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var pseudo by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var accepted by rememberSaveable { mutableStateOf(false) }

    Text(
        "Un compte te donne un pseudo unique sur le forum et garde une copie de ta progression pour la retrouver sur un autre téléphone. " +
            "Les cours restent utilisables sans compte, hors ligne.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = state.mode == AccountMode.LOGIN, onClick = { vm.mode(AccountMode.LOGIN) }, label = { Text("Connexion") })
        FilterChip(selected = state.mode == AccountMode.REGISTER, onClick = { vm.mode(AccountMode.REGISTER) }, label = { Text("Créer un compte") })
    }
    SectionCard {
        Field(email, { email = it.take(254) }, "E-mail", KeyboardType.Email, enabled = !state.busy)
        when (state.mode) {
            AccountMode.LOGIN -> {
                Field(password, { password = it.take(AccountRules.PASSWORD_MAX) }, "Mot de passe", KeyboardType.Password, secret = true, enabled = !state.busy)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.login(email, password) }, enabled = !state.busy) { Text(if (state.busy) "Connexion…" else "Se connecter") }
                TextButton(onClick = { vm.mode(AccountMode.FORGOT) }) { Text("Mot de passe oublié ?") }
            }
            AccountMode.REGISTER -> {
                Field(pseudo, { pseudo = it.take(ForumRules.PSEUDO_MAX) }, "Pseudo public (unique)", KeyboardType.Text, enabled = !state.busy)
                Field(password, { password = it.take(AccountRules.PASSWORD_MAX) }, "Mot de passe (8 caractères, lettre + chiffre)", KeyboardType.Password, secret = true, enabled = !state.busy)
                Field(confirm, { confirm = it.take(AccountRules.PASSWORD_MAX) }, "Confirme le mot de passe", KeyboardType.Password, secret = true, enabled = !state.busy)
                Spacer(Modifier.height(6.dp))
                Text("Charte du forum", style = MaterialTheme.typography.labelLarge)
                ForumRules.CHARTER.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Row {
                    TextButton(onClick = { onOpenLegal(LegalRoute.PRIVACY) }) { Text("Confidentialité") }
                    TextButton(onClick = { onOpenLegal(LegalRoute.TERMS) }) { Text("Conditions") }
                }
                FilterChip(selected = accepted, onClick = { accepted = !accepted }, label = { Text("J'accepte la charte, les conditions et la politique de confidentialité") })
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.register(email, password, confirm, pseudo, accepted) }, enabled = !state.busy) {
                    Text(if (state.busy) "Création…" else "Créer mon compte")
                }
            }
            AccountMode.FORGOT -> {
                Text("Entre l'e-mail de ton compte : tu vas recevoir un code à 6 chiffres.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.forgot(email) }, enabled = !state.busy) { Text(if (state.busy) "Envoi…" else "Recevoir un code") }
                TextButton(onClick = { vm.mode(AccountMode.RESET) }) { Text("J'ai déjà un code") }
                TextButton(onClick = { vm.mode(AccountMode.LOGIN) }) { Text("Retour à la connexion") }
            }
            AccountMode.RESET -> {
                Field(code, { code = it.filter(Char::isDigit).take(6) }, "Code reçu par e-mail", KeyboardType.Number, enabled = !state.busy)
                Field(password, { password = it.take(AccountRules.PASSWORD_MAX) }, "Nouveau mot de passe", KeyboardType.Password, secret = true, enabled = !state.busy)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.reset(email, code, password) }, enabled = !state.busy) { Text(if (state.busy) "Validation…" else "Changer le mot de passe") }
                TextButton(onClick = { vm.mode(AccountMode.FORGOT) }) { Text("Renvoyer un code") }
            }
        }
    }
}

@Composable
private fun SignedIn(a: AccountState.SignedIn, state: AccountUiState, vm: AccountViewModel, onOpenAdmin: () -> Unit) {
    var changing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var old by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    SectionCard {
        Text(a.displayName ?: "", style = MaterialTheme.typography.titleLarge)
        Text(a.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (a.banned) {
            Text("Compte suspendu : tu ne peux plus écrire sur le forum.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        if (a.isAdmin) {
            Spacer(Modifier.height(6.dp))
            Button(onClick = onOpenAdmin) { Text("Mode admin") }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Ta progression (leçons, quiz, exercices, défis) est copiée sur ton compte et fusionnée avec celle de tes autres téléphones : " +
                "rien de validé n'est perdu. Elle se synchronise à la connexion et au démarrage de l'app.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::sync, enabled = !state.busy) { Text(if (state.busy) "Synchronisation…" else "Synchroniser maintenant") }
    }
    SectionCard {
        if (changing) {
            Field(old, { old = it }, "Mot de passe actuel", KeyboardType.Password, secret = true, enabled = !state.busy)
            Field(new, { new = it.take(AccountRules.PASSWORD_MAX) }, "Nouveau mot de passe", KeyboardType.Password, secret = true, enabled = !state.busy)
            Row {
                Button(onClick = { vm.changePassword(old, new) { changing = false; old = ""; new = "" } }, enabled = !state.busy) { Text("Valider") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { changing = false }) { Text("Annuler") }
            }
        } else {
            OutlinedButton(onClick = { changing = true }) { Text("Changer le mot de passe") }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = vm::signOut) { Text("Se déconnecter") }
    }
    SectionCard {
        if (deleting) {
            Text(
                "Suppression définitive : compte, e-mail, copie de la progression, tes lives, et ton abonnement Premium du site (résilié immédiatement). " +
                    "Tes messages du forum restent, signés « [compte supprimé] ». " +
                    "La progression de ce téléphone n'est pas effacée.",
                style = MaterialTheme.typography.bodySmall,
            )
            Field(confirmPassword, { confirmPassword = it }, "Mot de passe", KeyboardType.Password, secret = true, enabled = !state.busy)
            Row {
                Button(onClick = { vm.delete(confirmPassword) }, enabled = !state.busy) { Text("Supprimer mon compte") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { deleting = false }) { Text("Annuler") }
            }
        } else {
            TextButton(onClick = { deleting = true }) { Text("Supprimer mon compte", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, type: KeyboardType, secret: Boolean = false, enabled: Boolean = true) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}
