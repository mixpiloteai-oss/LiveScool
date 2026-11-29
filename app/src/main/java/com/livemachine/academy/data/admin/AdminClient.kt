package com.livemachine.academy.data.admin

import com.livemachine.academy.data.account.AccountInfo
import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.net.ApiHttp
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import kotlinx.serialization.Serializable
import java.net.URLEncoder

/** Réglages publics lus par toute l'app : bandeau d'annonce et état du forum. */
@Serializable data class PublicConfig(val announcement: String = "", val forumMode: String = "open", val livesMode: String = "open")

@Serializable
data class AdminSettings(
    val announcement: String = "",
    val forumMode: String = "open",
    val topicsPerDay: Int = 5,
    val repliesPerDay: Int = 40,
    val hideAfterReports: Int = 3,
    val bannedWords: List<String> = emptyList(),
    val livesMode: String = "open",
    val livesPerDay: Int = 3,
)

@Serializable
data class AdminStats(
    val accounts: Int? = null,
    val topics: Int? = null,
    val replies: Int? = null,
    val lives: Int? = null,
    val comments: Int? = null,
    val flagged: Int = 0,
    val hidden: Int = 0,
    val store: String = "",
)

@Serializable
data class FlaggedItem(
    val kind: String,
    val id: String,
    val topicId: String = "",
    val topicTitle: String = "",
    val machineId: String = "",
    val title: String? = null,
    val body: String = "",
    val author: String = "",
    val reports: Int = 0,
    val hidden: Boolean = false,
    val createdAt: Long = 0,
)

@Serializable internal data class SettingsReply(val settings: AdminSettings)
@Serializable internal data class FlaggedReply(val items: List<FlaggedItem> = emptyList())
@Serializable internal data class UsersReply(val users: List<AccountInfo> = emptyList())
@Serializable internal data class UserReply(val account: AccountInfo)
@Serializable internal data class ModerateBody(val kind: String, val id: String, val action: String)
@Serializable internal data class ModerateReply(val id: String = "", val action: String = "")
@Serializable internal data class BanBody(val accountId: String, val banned: Boolean)

/**
 * Appels d'administration. Le serveur vérifie le rôle admin à chaque appel (jeton de session + ADMIN_EMAILS) :
 * l'app ne fait qu'afficher l'écran ; elle ne contient aucune clé ni aucun droit.
 */
class AdminClient(private val http: ApiHttp, private val accounts: AccountRepository) {
    private suspend fun auth(): Map<String, String>? = accounts.token()?.let { mapOf("Authorization" to "Bearer $it") }

    private suspend fun <T> withAuth(block: suspend (Map<String, String>) -> AppResult<T>): AppResult<T> =
        auth()?.let { block(it) } ?: AppResult.Failure(AppError.Unauthorized)

    suspend fun config(): AppResult<PublicConfig> = http.call("GET", "/v1/config", null, PublicConfig.serializer())

    suspend fun stats() = withAuth { http.call("GET", "/v1/admin/stats", null, AdminStats.serializer(), it) }

    suspend fun settings(): AppResult<AdminSettings> = withAuth {
        when (val r = http.call("GET", "/v1/admin/settings", null, SettingsReply.serializer(), it)) {
            is AppResult.Success -> AppResult.Success(r.value.settings)
            is AppResult.Failure -> r
        }
    }

    suspend fun saveSettings(s: AdminSettings): AppResult<AdminSettings> = withAuth {
        when (val r = http.call("PUT", "/v1/admin/settings", http.json.encodeToString(AdminSettings.serializer(), s), SettingsReply.serializer(), it)) {
            is AppResult.Success -> AppResult.Success(r.value.settings)
            is AppResult.Failure -> r
        }
    }

    suspend fun flagged(): AppResult<List<FlaggedItem>> = withAuth {
        when (val r = http.call("GET", "/v1/admin/flagged", null, FlaggedReply.serializer(), it)) {
            is AppResult.Success -> AppResult.Success(r.value.items)
            is AppResult.Failure -> r
        }
    }

    /** [kind] : topic, reply, live, live_comment ; [action] : delete, restore, dismiss, pin, unpin, lock, unlock. */
    suspend fun moderate(kind: String, id: String, action: String): AppResult<Unit> = withAuth {
        when (val r = http.call("POST", "/v1/admin/moderate", http.json.encodeToString(ModerateBody.serializer(), ModerateBody(kind, id, action)), ModerateReply.serializer(), it)) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> r
        }
    }

    suspend fun findUsers(query: String): AppResult<List<AccountInfo>> = withAuth {
        when (val r = http.call("GET", "/v1/admin/users?q=" + URLEncoder.encode(query.trim(), "UTF-8"), null, UsersReply.serializer(), it)) {
            is AppResult.Success -> AppResult.Success(r.value.users)
            is AppResult.Failure -> r
        }
    }

    suspend fun setBanned(accountId: String, banned: Boolean): AppResult<AccountInfo> = withAuth {
        when (val r = http.call("POST", "/v1/admin/users/ban", http.json.encodeToString(BanBody.serializer(), BanBody(accountId, banned)), UserReply.serializer(), it)) {
            is AppResult.Success -> AppResult.Success(r.value.account)
            is AppResult.Failure -> r
        }
    }
}
