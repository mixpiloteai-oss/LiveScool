package com.livemachine.academy.data.account

import com.livemachine.academy.domain.result.AppError
import com.livemachine.academy.domain.result.AppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** État du compte. Le compte reste facultatif pour les cours : il sert au forum et à la copie de la progression. */
sealed interface AccountState {
    data object Guest : AccountState
    data class SignedIn(
        val userId: String,
        val displayName: String?,
        val email: String = "",
        /** Rôle décidé par le serveur (e-mail listé dans ADMIN_EMAILS) ; revérifié à chaque appel admin. */
        val isAdmin: Boolean = false,
        val banned: Boolean = false,
    ) : AccountState
}

interface AccountRepository {
    val state: Flow<AccountState>
    /** Le serveur des comptes est configuré dans ce build. */
    val available: Boolean get() = false
    /** Jeton de session (en-tête Authorization), ou null en invité. */
    suspend fun token(): String? = null
    suspend fun register(email: String, password: String, pseudo: String): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
    suspend fun login(email: String, password: String): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
    suspend fun forgotPassword(email: String): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
    suspend fun resetPassword(email: String, code: String, password: String): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
    suspend fun changePassword(oldPassword: String, newPassword: String): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
    suspend fun deleteAccount(password: String): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
    /** Revérifie la session auprès du serveur ; une session refusée repasse en invité. */
    suspend fun refresh() {}
    suspend fun signOut(): AppResult<Unit>
}

/** Build sans serveur : invité uniquement, aucune donnée envoyée. */
class GuestAccountRepository : AccountRepository {
    override val state: Flow<AccountState> = flowOf(AccountState.Guest)
    override suspend fun signOut(): AppResult<Unit> = AppResult.Failure(AppError.NotAvailable)
}
