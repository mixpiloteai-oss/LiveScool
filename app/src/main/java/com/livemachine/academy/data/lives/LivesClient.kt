package com.livemachine.academy.data.lives

import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.net.ApiHttp
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import kotlinx.serialization.Serializable
import java.net.URLEncoder

@Serializable
data class LiveItem(
    val id: String,
    val machineId: String,
    val style: String? = null,
    val title: String,
    val description: String = "",
    val author: String,
    val createdAt: Long,
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val sizeBytes: Long = 0,
    val mime: String = "",
    val liked: Boolean = false,
    val mine: Boolean = false,
)

@Serializable data class LiveComment(val id: String, val liveId: String, val body: String, val author: String, val createdAt: Long, val mine: Boolean = false)
@Serializable data class LiveList(val lives: List<LiveItem> = emptyList(), val livesMode: String = "open")
@Serializable data class LiveDetail(val live: LiveItem, val comments: List<LiveComment> = emptyList())
@Serializable data class LikeResult(val liked: Boolean, val likeCount: Int)
@Serializable internal data class LiveCreated(val live: LiveItem)
@Serializable internal data class CommentCreated(val comment: LiveComment)
@Serializable internal data class CommentBody(val body: String)
@Serializable internal data class KindId(val kind: String, val id: String)
@Serializable internal data class Hidden(val hidden: Boolean = false)
@Serializable internal data class Done(val id: String = "", val action: String = "")

/** Règles du partage de lives côté app (le serveur revalide tout, y compris le format réel du fichier). */
object LiveRules {
    const val MAX_BYTES = 25L * 1024 * 1024
    const val TITLE_MIN = 3
    const val TITLE_MAX = 80
    const val DESCRIPTION_MAX = 500
    val EXTENSIONS = listOf("mp3", "m4a", "aac", "mp4", "wav", "ogg", "flac", "aif", "aiff")

    fun titleError(t: String): String? = if (t.trim().length !in TITLE_MIN..TITLE_MAX) "Titre de $TITLE_MIN à $TITLE_MAX caractères." else null
    fun sizeError(bytes: Long): String? = when {
        bytes <= 0 -> "Fichier vide."
        bytes > MAX_BYTES -> "Fichier trop lourd : 25 Mo maximum (exporte en MP3 128–192 kbit/s, environ 15–25 min)."
        else -> null
    }
    fun formatSize(bytes: Long): String = if (bytes >= 1_048_576) "%.1f Mo".format(bytes / 1_048_576.0) else "${bytes / 1024} Ko"
}

/** Partage de lives : liste, écoute, publication, likes, commentaires, signalements. */
class LivesClient(private val http: ApiHttp, private val accounts: AccountRepository) {
    private suspend fun auth(): Map<String, String> = accounts.token()?.let { mapOf("Authorization" to "Bearer $it") } ?: emptyMap()
    private suspend fun requireAuth(): Map<String, String>? = accounts.token()?.let { mapOf("Authorization" to "Bearer $it") }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** [sort] : recent ou top ; [machineId] null = toutes les machines. */
    suspend fun list(sort: String = "recent", machineId: String? = null): AppResult<LiveList> =
        http.call("GET", "/v1/lives?sort=$sort" + (machineId?.let { "&machineId=" + enc(it) } ?: ""), null, LiveList.serializer(), auth())

    suspend fun detail(id: String): AppResult<LiveDetail> = http.call("GET", "/v1/lives/${enc(id)}", null, LiveDetail.serializer(), auth())

    /** Adresse de lecture du fichier audio (publique, plages d'octets acceptées). */
    fun audioUrl(id: String): String = http.url("/v1/lives/${enc(id)}/audio")

    suspend fun publish(title: String, description: String, machineId: String, style: String?, bytes: ByteArray, contentType: String): AppResult<LiveItem> {
        val headers = requireAuth() ?: return AppResult.Failure(AppError.Unauthorized)
        val q = "title=${enc(title.trim())}&description=${enc(description.trim())}&machineId=${enc(machineId)}" + (style?.let { "&style=" + enc(it) } ?: "")
        return when (val r = http.upload("/v1/lives?$q", bytes, contentType.ifBlank { "application/octet-stream" }, LiveCreated.serializer(), headers)) {
            is AppResult.Success -> AppResult.Success(r.value.live)
            is AppResult.Failure -> r
        }
    }

    suspend fun toggleLike(id: String): AppResult<LikeResult> {
        val headers = requireAuth() ?: return AppResult.Failure(AppError.Unauthorized)
        return http.call("POST", "/v1/lives/${enc(id)}/like", "{}", LikeResult.serializer(), headers)
    }

    suspend fun comment(id: String, body: String): AppResult<LiveComment> {
        val headers = requireAuth() ?: return AppResult.Failure(AppError.Unauthorized)
        return when (val r = http.call("POST", "/v1/lives/${enc(id)}/comments", http.json.encodeToString(CommentBody.serializer(), CommentBody(body.trim())), CommentCreated.serializer(), headers)) {
            is AppResult.Success -> AppResult.Success(r.value.comment)
            is AppResult.Failure -> r
        }
    }

    /** [kind] : live ou comment. Renvoie true si l'élément est désormais masqué. */
    suspend fun report(kind: String, id: String): AppResult<Boolean> {
        val headers = requireAuth() ?: return AppResult.Failure(AppError.Unauthorized)
        return when (val r = http.call("POST", "/v1/lives/report", http.json.encodeToString(KindId.serializer(), KindId(kind, id)), Hidden.serializer(), headers)) {
            is AppResult.Success -> AppResult.Success(r.value.hidden)
            is AppResult.Failure -> r
        }
    }

    /** Supprimer sa propre publication (ou n'importe laquelle pour un admin). */
    suspend fun delete(kind: String, id: String): AppResult<Unit> {
        val headers = requireAuth() ?: return AppResult.Failure(AppError.Unauthorized)
        return when (val r = http.call("POST", "/v1/lives/delete", http.json.encodeToString(KindId.serializer(), KindId(kind, id)), Done.serializer(), headers)) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> r
        }
    }
}
