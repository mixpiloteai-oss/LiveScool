package com.livemachine.academy.data.forum

import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class ForumTopic(
    val id: String,
    val machineId: String,
    val style: String? = null,
    val title: String,
    val body: String,
    val author: String,
    val createdAt: Long,
    val lastActivity: Long,
    val replyCount: Int = 0,
    /** Message écrit depuis cet appareil (calculé par le serveur ; on ne peut pas le signaler). */
    val mine: Boolean = false,
    val pinned: Boolean = false,
    val locked: Boolean = false,
)

@Serializable
data class ForumReply(
    val id: String,
    val topicId: String,
    val body: String,
    val author: String,
    val createdAt: Long,
    val mine: Boolean = false,
)

@Serializable data class ForumTopicList(val topics: List<ForumTopic> = emptyList(), val forumMode: String = "open")
@Serializable data class ForumThread(val topic: ForumTopic, val replies: List<ForumReply> = emptyList())
@Serializable internal data class ForumTopicCreated(val topic: ForumTopic)
@Serializable internal data class ForumReplyCreated(val reply: ForumReply)
@Serializable internal data class ForumReportResult(val hidden: Boolean = false)

@Serializable
data class NewTopicRequest(val machineId: String, val style: String? = null, val title: String, val body: String, val author: String)

@Serializable data class NewReplyRequest(val body: String, val author: String)
@Serializable internal data class ReportRequest(val kind: String, val id: String)

/** Accès au forum communautaire (réseau). Toutes les opérations renvoient un [AppResult]. */
interface ForumService {
    val available: Boolean
    suspend fun topics(machineId: String, style: String? = null): AppResult<ForumTopicList>
    suspend fun thread(topicId: String): AppResult<ForumThread>
    suspend fun createTopic(request: NewTopicRequest): AppResult<ForumTopic>
    suspend fun reply(topicId: String, request: NewReplyRequest): AppResult<ForumReply>
    /** [kind] : « topic » ou « reply ». Renvoie true si le message est désormais masqué. */
    suspend fun report(kind: String, id: String): AppResult<Boolean>
}

/** Build sans adresse de serveur : forum indisponible, le reste de l'app fonctionne hors ligne. */
class UnavailableForum : ForumService {
    override val available = false
    private val na = AppResult.Failure(AppError.NotAvailable)
    override suspend fun topics(machineId: String, style: String?) = na
    override suspend fun thread(topicId: String) = na
    override suspend fun createTopic(request: NewTopicRequest) = na
    override suspend fun reply(topicId: String, request: NewReplyRequest) = na
    override suspend fun report(kind: String, id: String) = na
}
