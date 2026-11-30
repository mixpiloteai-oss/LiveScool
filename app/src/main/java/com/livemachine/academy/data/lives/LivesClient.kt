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
    /** Place obtenue au concours mensuel (mois AAAA-MM, rang 1 à 3). */
    val award: LiveAward? = null,
)

@Serializable data class LiveAward(val month: String, val rank: Int)
@Serializable data class ContestStanding(val rank: Int, val likes: Int, val live: LiveItem)
@Serializable data class ContestWinner(val rank: Int, val liveId: String, val title: String, val author: String, val machineId: String = "", val likes: Int, val prizeMonths: Int)
@Serializable data class ContestMonth(val month: String, val label: String, val winners: List<ContestWinner> = emptyList())
@Serializable
data class ContestView(
    val month: String,
    val label: String,
    val endsAt: Long,
    val prizes: List<Int> = emptyList(),
    val standings: List<ContestStanding> = emptyList(),
    val previous: List<ContestMonth> = emptyList(),
    val rules: List<String> = emptyList(),
)

/** Textes du concours mensuel (purs, partagés avec l'app de bureau). */
object ContestTexts {
    private val MONTHS = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")
    fun monthLabel(key: String): String = key.split("-").let { p -> "${MONTHS.getOrNull((p.getOrNull(1)?.toIntOrNull() ?: 1) - 1) ?: ""} ${p.getOrNull(0) ?: ""}".trim() }
    fun awardLabel(a: LiveAward): String = "${if (a.rank == 1) "1er" else "${a.rank}e"} du concours de ${monthLabel(a.month)}"
    fun rank(r: Int): String = if (r == 1) "1er" else "${r}e"
    /** « 0 like compté », « 2 likes comptés ». */
    fun countedLikes(n: Int): String = if (n > 1) "$n likes comptés" else "$n like compté"
    /** Ligne de classement : pas de rang tant qu'aucun like n'est compté. */
    fun standingLine(rank: Int, likes: Int): String = if (likes > 0) "${rank(rank)} · ${countedLikes(likes)}" else "Pas encore classé · ${countedLikes(0)}"
    fun remaining(endsAt: Long, now: Long): String {
        val ms = (endsAt - now).coerceAtLeast(0)
        val days = ms / 86_400_000
        val hours = (ms % 86_400_000) / 3_600_000
        return when {
            ms == 0L -> "clôture en cours"
            days >= 1 -> "fin dans $days j ${hours} h"
            else -> "fin dans $hours h"
        }
    }
    fun prizes(p: List<Int>): String = p.mapIndexed { i, m -> "${rank(i + 1)} : $m mois de Premium" }.joinToString(" · ")
}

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

    /** Concours du mois : classement provisoire, lots, règles et derniers gagnants. */
    suspend fun contest(): AppResult<ContestView> = http.call("GET", "/v1/lives/contest", null, ContestView.serializer(), auth())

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
