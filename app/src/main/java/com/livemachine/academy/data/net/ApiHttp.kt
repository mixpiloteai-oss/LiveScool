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

    suspend fun <T> call(
        method: String,
        path: String,
        body: String?,
        serializer: KSerializer<T>,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T> = withContext(Dispatchers.IO) {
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
            headers.forEach { (k, v) -> connection.setRequestProperty(k, v) }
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
