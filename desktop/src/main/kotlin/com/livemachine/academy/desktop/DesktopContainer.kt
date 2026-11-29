package com.livemachine.academy.desktop

import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.account.GuestAccountRepository
import com.livemachine.academy.data.account.RemoteAccountRepository
import com.livemachine.academy.data.admin.AdminClient
import com.livemachine.academy.data.assistant.AssistantHistoryRepository
import com.livemachine.academy.data.assistant.HttpAssistantClient
import com.livemachine.academy.data.commerce.InstallIdRepository
import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.forum.ForumPrefsRepository
import com.livemachine.academy.data.forum.ForumService
import com.livemachine.academy.data.forum.HttpForumClient
import com.livemachine.academy.data.forum.UnavailableForum
import com.livemachine.academy.data.net.ApiHttp
import com.livemachine.academy.data.repository.CourseRepository
import com.livemachine.academy.data.repository.ProgressRepository
import com.livemachine.academy.data.repository.SettingsRepository
import com.livemachine.academy.data.services.MusicAssistant
import com.livemachine.academy.data.services.AudioAnalyzer
import com.livemachine.academy.data.services.UnavailableAudioAnalyzer
import com.livemachine.academy.data.audio.HttpAudioAnalysisClient
import com.livemachine.academy.data.lives.LivesClient
import com.livemachine.academy.data.services.UnavailableMusicAssistant
import com.livemachine.academy.data.sync.LocalOnlyProgressSync
import com.livemachine.academy.data.sync.ProgressSync
import com.livemachine.academy.data.sync.ProgressSyncManager
import com.livemachine.academy.data.sync.RemoteProgressSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Dépendances de l'app de bureau : mêmes dépôts et clients que l'app Android, fichiers JSON dans le dossier
 * de données de l'utilisateur. Cours, quiz et progression marchent hors ligne ; compte, forum et assistant
 * utilisent le même serveur que le téléphone (un compte = la même progression partout).
 */
class DesktopContainer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val course = CourseRepository()
    val progress = ProgressRepository(
        MachineCatalog.all.associate { m -> m.id to DesktopPaths.store(if (m.id == MachineCatalog.ELECTRIBE_ID) "progress" else "progress_${m.id}") },
    )
    private val settingsStore = DesktopPaths.store("settings")
    val settings = SettingsRepository(settingsStore)
    val installId = InstallIdRepository(settingsStore)

    val online: Boolean = DesktopConfig.ASSISTANT_URL.isNotBlank()
    private val api = ApiHttp(DesktopConfig.ASSISTANT_URL)
    val accounts: AccountRepository = if (online) RemoteAccountRepository(DesktopPaths.store("account"), api) else GuestAccountRepository()
    private val sync: ProgressSync = if (online) RemoteProgressSync(api, accounts) else LocalOnlyProgressSync()
    val syncManager = ProgressSyncManager(sync, progress, MachineCatalog.all.map { it.id })
    val forum: ForumService = if (online) HttpForumClient(DesktopConfig.ASSISTANT_URL, installId = { installId.get() }, sessionToken = { accounts.token() }) else UnavailableForum()
    val forumPrefs = ForumPrefsRepository(settingsStore)
    val admin: AdminClient? = if (online) AdminClient(api, accounts) else null
    val assistant: MusicAssistant = if (online) HttpAssistantClient(DesktopConfig.ASSISTANT_URL, installId = { installId.get() }) else UnavailableMusicAssistant()
    val assistantHistory = AssistantHistoryRepository(DesktopPaths.store("assistant_history"))
    val audioAnalyzer: AudioAnalyzer = if (online) HttpAudioAnalysisClient(DesktopConfig.ASSISTANT_URL, installId = { installId.get() }) else UnavailableAudioAnalyzer()
    val lives: LivesClient? = if (online) LivesClient(api, accounts) else null
    val photoStore = DesktopPaths.store("machine_photo")

    init {
        scope.launch {
            accounts.refresh()
            if (accounts.token() != null) syncManager.syncAll()
        }
    }
}
