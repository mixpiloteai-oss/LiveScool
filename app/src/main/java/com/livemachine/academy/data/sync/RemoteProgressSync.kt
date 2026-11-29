package com.livemachine.academy.data.sync

import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.model.UserProgress
import com.livemachine.academy.data.net.ApiHttp
import com.livemachine.academy.data.repository.ProgressRepository
import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import com.livemachine.academy.domain.sync.ProgressMerge
import com.livemachine.academy.domain.sync.ProgressSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import java.net.URLEncoder

@Serializable internal data class ProgressReply(val machineId: String, val data: ProgressSnapshot? = null, val updatedAt: Long? = null)
@Serializable internal data class ProgressPut(val machineId: String, val data: ProgressSnapshot)
@Serializable internal data class ProgressPutReply(val machineId: String, val updatedAt: Long = 0)

/** Copie de la progression sur le compte, machine par machine. */
class RemoteProgressSync(private val http: ApiHttp, private val accounts: AccountRepository) : ProgressSync {
    private suspend fun auth(): Map<String, String>? = accounts.token()?.let { mapOf("Authorization" to "Bearer $it") }

    override suspend fun push(machineId: String, progress: UserProgress): AppResult<Unit> {
        val headers = auth() ?: return AppResult.Failure(AppError.Unauthorized)
        val body = http.json.encodeToString(ProgressPut.serializer(), ProgressPut(machineId, ProgressMerge.toSnapshot(progress)))
        return when (val r = http.call("PUT", "/v1/sync/progress", body, ProgressPutReply.serializer(), headers)) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> r
        }
    }

    override suspend fun pull(machineId: String): AppResult<UserProgress?> {
        val headers = auth() ?: return AppResult.Failure(AppError.Unauthorized)
        return when (val r = http.call("GET", "/v1/sync/progress?machineId=" + URLEncoder.encode(machineId, "UTF-8"), null, ProgressReply.serializer(), headers)) {
            is AppResult.Success -> AppResult.Success(r.value.data?.let(ProgressMerge::fromSnapshot))
            is AppResult.Failure -> r
        }
    }
}

/**
 * Synchronisation de toutes les machines : copie du compte fusionnée avec le téléphone (rien de validé n'est perdu),
 * puis envoi du résultat. Seules les machines avec une progression (locale ou sur le compte) sont envoyées.
 */
class ProgressSyncManager(
    private val sync: ProgressSync,
    private val progress: ProgressRepository,
    private val machineIds: List<String>,
) {
    /** Nombre de machines synchronisées, ou la première erreur. */
    suspend fun syncAll(): AppResult<Int> {
        var count = 0
        for (id in machineIds) {
            val local = progress.progressOf(id).first()
            val remote = when (val r = sync.pull(id)) {
                is AppResult.Success -> r.value
                is AppResult.Failure -> return r
            }
            if (remote == null && local == UserProgress()) continue
            val merged = ProgressMerge.merge(local, remote ?: UserProgress())
            if (merged != local) progress.importProgress(id, merged)
            if (merged != remote) {
                val pushed = sync.push(id, merged)
                if (pushed is AppResult.Failure) return pushed
            }
            count++
        }
        return AppResult.Success(count)
    }
}
