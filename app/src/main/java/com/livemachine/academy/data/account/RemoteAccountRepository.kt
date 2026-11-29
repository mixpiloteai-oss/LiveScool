package com.livemachine.academy.data.account

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.livemachine.academy.data.net.ApiHttp
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable data class AccountInfo(
    val id: String,
    val email: String,
    val pseudo: String,
    val createdAt: Long = 0,
    val admin: Boolean = false,
    val banned: Boolean = false,
)
@Serializable internal data class SessionReply(val token: String, val account: AccountInfo)
@Serializable internal data class MeReply(val account: AccountInfo)
@Serializable internal data class Ack(val ok: Boolean = true, val sent: Boolean = true, val deleted: Boolean = true)
@Serializable internal data class RegisterBody(val email: String, val password: String, val pseudo: String)
@Serializable internal data class LoginBody(val email: String, val password: String)
@Serializable internal data class EmailBody(val email: String)
@Serializable internal data class ResetBody(val email: String, val code: String, val password: String)
@Serializable internal data class ChangeBody(val oldPassword: String, val newPassword: String)
@Serializable internal data class PasswordBody(val password: String)

/**
 * Compte e-mail + mot de passe sur le backend. Seuls le jeton de session, l'e-mail et le pseudo sont gardés
 * sur le téléphone (fichier « account », exclu des sauvegardes Android) ; jamais le mot de passe.
 */
class RemoteAccountRepository(
    private val dataStore: DataStore<Preferences>,
    private val http: ApiHttp,
) : AccountRepository {
    override val available = true

    override val state: Flow<AccountState> = dataStore.data.map { p ->
        val token = p[TOKEN]
        val id = p[ID]
        if (token.isNullOrBlank() || id.isNullOrBlank()) AccountState.Guest
        else AccountState.SignedIn(id, p[PSEUDO], p[EMAIL].orEmpty(), p[ADMIN] ?: false, p[BANNED] ?: false)
    }

    override suspend fun token(): String? = dataStore.data.first()[TOKEN]

    private fun auth(token: String) = mapOf("Authorization" to "Bearer $token")

    private suspend fun save(reply: SessionReply) = dataStore.edit {
        it[TOKEN] = reply.token
        it[ID] = reply.account.id
        it[EMAIL] = reply.account.email
        it[PSEUDO] = reply.account.pseudo
        it[ADMIN] = reply.account.admin
        it[BANNED] = reply.account.banned
    }

    private suspend fun clear() = dataStore.edit { it.remove(TOKEN); it.remove(ID); it.remove(EMAIL); it.remove(PSEUDO); it.remove(ADMIN); it.remove(BANNED) }

    private suspend fun session(path: String, body: String): AppResult<Unit> =
        when (val r = http.call("POST", path, body, SessionReply.serializer())) {
            is AppResult.Success -> { save(r.value); AppResult.Success(Unit) }
            is AppResult.Failure -> r
        }

    override suspend fun register(email: String, password: String, pseudo: String) =
        session("/v1/account/register", http.json.encodeToString(RegisterBody.serializer(), RegisterBody(email.trim(), password, pseudo.trim())))

    override suspend fun login(email: String, password: String) =
        session("/v1/account/login", http.json.encodeToString(LoginBody.serializer(), LoginBody(email.trim(), password)))

    override suspend fun forgotPassword(email: String): AppResult<Unit> =
        when (val r = http.call("POST", "/v1/account/password/forgot", http.json.encodeToString(EmailBody.serializer(), EmailBody(email.trim())), Ack.serializer())) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> r
        }

    override suspend fun resetPassword(email: String, code: String, password: String) =
        session("/v1/account/password/reset", http.json.encodeToString(ResetBody.serializer(), ResetBody(email.trim(), code.trim(), password)))

    override suspend fun changePassword(oldPassword: String, newPassword: String): AppResult<Unit> {
        val token = token() ?: return AppResult.Failure(AppError.Unauthorized)
        return when (val r = http.call("POST", "/v1/account/password/change", http.json.encodeToString(ChangeBody.serializer(), ChangeBody(oldPassword, newPassword)), SessionReply.serializer(), auth(token))) {
            is AppResult.Success -> { save(r.value); AppResult.Success(Unit) }
            is AppResult.Failure -> r
        }
    }

    override suspend fun deleteAccount(password: String): AppResult<Unit> {
        val token = token() ?: return AppResult.Failure(AppError.Unauthorized)
        return when (val r = http.call("POST", "/v1/account/delete", http.json.encodeToString(PasswordBody.serializer(), PasswordBody(password)), Ack.serializer(), auth(token))) {
            is AppResult.Success -> { clear(); AppResult.Success(Unit) }
            is AppResult.Failure -> r
        }
    }

    override suspend fun refresh() {
        val token = token() ?: return
        when (val r = http.call("GET", "/v1/account/me", null, MeReply.serializer(), auth(token))) {
            is AppResult.Success -> dataStore.edit {
                it[EMAIL] = r.value.account.email
                it[PSEUDO] = r.value.account.pseudo
                it[ADMIN] = r.value.account.admin
                it[BANNED] = r.value.account.banned
            }
            is AppResult.Failure -> if (r.error == AppError.Unauthorized) clear()
        }
    }

    /** Déconnexion locale immédiate, même sans réseau ; la session est aussi fermée côté serveur si possible. */
    override suspend fun signOut(): AppResult<Unit> {
        val token = token()
        clear()
        if (token != null) http.call("POST", "/v1/account/logout", "{}", Ack.serializer(), auth(token))
        return AppResult.Success(Unit)
    }

    private companion object {
        val TOKEN = stringPreferencesKey("session_token")
        val ID = stringPreferencesKey("account_id")
        val EMAIL = stringPreferencesKey("account_email")
        val PSEUDO = stringPreferencesKey("account_pseudo")
        val ADMIN = booleanPreferencesKey("account_admin")
        val BANNED = booleanPreferencesKey("account_banned")
    }
}
