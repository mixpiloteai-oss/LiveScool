package com.livemachine.academy.data.net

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

/** Appel JSON au backend (HttpURLConnection) avec erreurs typées. Aucun secret : adresse publique + jeton de session. */
class ApiHttp(
    private val baseUrl: String,
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
) {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

    /** Adresse complète d'une ressource du serveur (ex. lecture d'un fichier audio). */
    fun url(path: String): String = baseUrl.trimEnd('/') + path

    suspend fun <T> call(
        method: String,
        path: String,
        body: String?,
        serializer: KSerializer<T>,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T> = send(method, path, body?.toByteArray(), "application/json; charset=utf-8", serializer, headers)

    /** Envoi d'un fichier brut (ex. audio d'un live), réponse JSON. */
    suspend fun <T> upload(
        path: String,
        bytes: ByteArray,
        contentType: String,
        serializer: KSerializer<T>,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T> = send("POST", path, bytes, contentType, serializer, headers, readTimeout = 180_000)

    private suspend fun <T> send(
        method: String,
        path: String,
        body: ByteArray?,
        contentType: String,
        serializer: KSerializer<T>,
        headers: Map<String, String>,
        readTimeout: Int = readTimeoutMs,
    ): AppResult<T> = withContext(Dispatchers.IO) {
        val connection = try {
            URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        } catch (e: IOException) {
            return@withContext AppResult.Failure(AppError.Offline)
        }
        try {
            connection.requestMethod = method
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeout
            connection.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> connection.setRequestProperty(k, v) }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType)
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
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
                val apiError = runCatching { json.decodeFromString(ApiErrorBody.serializer(), text).error }.getOrNull()
                val message = apiError?.message.orEmpty()
                AppResult.Failure(
                    when {
                        // Session absente ou expirée (le serveur répond « unauthorized ») ; les autres 401 ont un message à afficher.
                        code == 401 && (apiError?.code == "unauthorized" || message.isBlank()) -> AppError.Unauthorized
                        code == 429 && message.isNotBlank() -> AppError.Rejected(message)
                        code == 429 -> AppError.RateLimited
                        code in 400..499 -> AppError.Rejected(message.ifBlank { "Demande refusée." })
                        else -> AppError.Unexpected(message.ifBlank { "Serveur momentanément indisponible." })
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
