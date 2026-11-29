package com.livemachine.academy.data.forum

import com.livemachine.academy.data.assistant.ApiErrorBody
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Client HTTP du forum (backend Live Machine Academy, routes /v1/forum). Aucun secret : seulement l'adresse publique. */
class HttpForumClient(
    private val baseUrl: String,
    private val installId: suspend () -> String?,
    /** Jeton de session du compte : obligatoire côté serveur pour écrire et signaler. */
    private val sessionToken: suspend () -> String? = { null },
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
) : ForumService {
    override val available = true
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

    override suspend fun topics(machineId: String, style: String?): AppResult<List<ForumTopic>> {
        val query = "machineId=" + enc(machineId) + (style?.let { "&style=" + enc(it) } ?: "")
        return when (val r = call("GET", "/v1/forum/topics?$query", null, ForumTopicList.serializer())) {
            is AppResult.Success -> AppResult.Success(r.value.topics)
            is AppResult.Failure -> r
        }
    }

    override suspend fun thread(topicId: String) = call("GET", "/v1/forum/topics/${enc(topicId)}", null, ForumThread.serializer())

    override suspend fun createTopic(request: NewTopicRequest): AppResult<ForumTopic> =
        when (val r = call("POST", "/v1/forum/topics", json.encodeToString(NewTopicRequest.serializer(), request), ForumTopicCreated.serializer())) {
            is AppResult.Success -> AppResult.Success(r.value.topic)
            is AppResult.Failure -> r
        }

    override suspend fun reply(topicId: String, request: NewReplyRequest): AppResult<ForumReply> =
        when (val r = call("POST", "/v1/forum/topics/${enc(topicId)}/replies", json.encodeToString(NewReplyRequest.serializer(), request), ForumReplyCreated.serializer())) {
            is AppResult.Success -> AppResult.Success(r.value.reply)
            is AppResult.Failure -> r
        }

    override suspend fun report(kind: String, id: String): AppResult<Boolean> =
        when (val r = call("POST", "/v1/forum/report", json.encodeToString(ReportRequest.serializer(), ReportRequest(kind, id)), ForumReportResult.serializer())) {
            is AppResult.Success -> AppResult.Success(r.value.hidden)
            is AppResult.Failure -> r
        }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private suspend fun <T> call(method: String, path: String, body: String?, serializer: KSerializer<T>): AppResult<T> =
        withContext(Dispatchers.IO) {
            val id = installId() ?: return@withContext AppResult.Failure(AppError.Unexpected("Identifiant d'installation indisponible."))
            val connection = try {
                URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
            } catch (e: IOException) {
                return@withContext AppResult.Failure(AppError.Offline)
            }
            try {
                connection.requestMethod = method
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("X-LMA-Install", id)
                sessionToken()?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body.toByteArray()) }
                }
                val code = connection.responseCode
                val text = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code in 200..299) {
                    runCatching { json.decodeFromString(serializer, text) }.fold(
                        { AppResult.Success(it) },
                        { AppResult.Failure(AppError.Unexpected("Réponse illisible du serveur.")) },
                    )
                } else {
                    val message = runCatching { json.decodeFromString(ApiErrorBody.serializer(), text).error?.message }.getOrNull().orEmpty()
                    AppResult.Failure(
                        when {
                            code == 429 && message.isNotBlank() -> AppError.Rejected(message)
                            code == 429 -> AppError.RateLimited
                            code in 400..499 -> AppError.Rejected(message.ifBlank { "Demande refusée." })
                            else -> AppError.Unexpected(message.ifBlank { "Forum momentanément indisponible." })
                        },
                    )
                }
            } catch (e: IOException) {
                AppResult.Failure(AppError.Offline)
            } finally {
                connection.disconnect()
            }
        }
}
