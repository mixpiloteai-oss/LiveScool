package com.livemachine.academy.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import com.livemachine.academy.BuildConfig
import com.livemachine.academy.data.account.AccountRepository
import com.livemachine.academy.data.admin.AdminClient
import com.livemachine.academy.data.lives.LivesClient
import com.livemachine.academy.data.account.RemoteAccountRepository
import com.livemachine.academy.data.net.ApiHttp
import com.livemachine.academy.data.sync.ProgressSyncManager
import com.livemachine.academy.data.sync.RemoteProgressSync
import com.livemachine.academy.data.assistant.AssistantHistoryRepository
import com.livemachine.academy.data.assistant.HttpAssistantClient
import com.livemachine.academy.data.audio.AudioDecoder
import com.livemachine.academy.data.audio.AudioRecorder
import com.livemachine.academy.data.audio.HttpAudioAnalysisClient
import com.livemachine.academy.data.audio.TempAudioStore
import com.livemachine.academy.data.account.GuestAccountRepository
import com.livemachine.academy.data.commerce.EntitlementRepository
import com.livemachine.academy.data.commerce.BillingManager
import com.livemachine.academy.data.commerce.FreeEntitlementRepository
import com.livemachine.academy.data.commerce.InstallIdRepository
import com.livemachine.academy.data.commerce.RemoteEntitlementRepository
import com.livemachine.academy.data.content.MachineCatalog
import com.livemachine.academy.data.forum.ForumPrefsRepository
import com.livemachine.academy.data.forum.ForumService
import com.livemachine.academy.data.forum.HttpForumClient
import com.livemachine.academy.data.forum.UnavailableForum
import com.livemachine.academy.data.services.AudioAnalyzer
import com.livemachine.academy.data.services.MusicAssistant
import com.livemachine.academy.data.services.UnavailableAudioAnalyzer
import com.livemachine.academy.data.services.UnavailableMusicAssistant
import com.livemachine.academy.data.sync.LocalOnlyProgressSync
import com.livemachine.academy.data.sync.ProgressSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.livemachine.academy.data.repository.CourseRepository
import com.livemachine.academy.data.repository.MachinePhotoRepository
import com.livemachine.academy.data.repository.ProgressRepository
import com.livemachine.academy.data.repository.SettingsRepository

private val Context.progressStore: DataStore<Preferences> by preferencesDataStore(name = "progress")
private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
private val Context.assistantStore: DataStore<Preferences> by preferencesDataStore(name = "assistant_history")
private val Context.entitlementStore: DataStore<Preferences> by preferencesDataStore(name = "entitlement")
private val Context.photoStore: DataStore<Preferences> by preferencesDataStore(name = "machine_photo")
private val Context.accountStore: DataStore<Preferences> by preferencesDataStore(name = "account")

/** Injection de dépendances manuelle : suffisante pour une app de cette taille. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val application: android.app.Application = appContext as android.app.Application

    val courseRepository = CourseRepository()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Un fichier de progression par machine : « progress » (historique) pour l'Electribe,
     * « progress_<id> » pour les autres. Créés une seule fois, le conteneur étant unique.
     */
    val progressRepository = ProgressRepository(
        MachineCatalog.all.associate { m ->
            m.id to if (m.id == MachineCatalog.ELECTRIBE_ID) appContext.progressStore
            else PreferenceDataStoreFactory.create(scope = scope) { appContext.preferencesDataStoreFile("progress_${m.id}") }
        },
    )

    init {
        scope.launch { progressRepository.migrateLegacy() }
    }

    /** Adresse publique du backend (aucun secret) ; vide = assistant, analyse et offres non configurés. */
    val assistantConfigured: Boolean = BuildConfig.ASSISTANT_URL.isNotBlank()
    val installIdRepository = InstallIdRepository(appContext.settingsStore)
    private val installId: suspend () -> String? = { installIdRepository.get() }

    /** Droits : uniquement d'après un jeton signé par le serveur et vérifié avec la clé publique de l'app. */
    val entitlementRepository: EntitlementRepository =
        if (assistantConfigured && BuildConfig.ENTITLEMENT_PUBLIC_KEY.isNotBlank()) {
            RemoteEntitlementRepository(
                appContext.entitlementStore, installIdRepository, BuildConfig.ASSISTANT_URL, BuildConfig.ENTITLEMENT_PUBLIC_KEY,
                sessionToken = { accountRepository.token() },
            )
        } else {
            FreeEntitlementRepository()
        }

    /** Offre appliquée (modules et défis Premium) seulement quand les paiements sont activés dans ce build. */
    val commerceEnforced: Boolean =
        (BuildConfig.BILLING_ENABLED || BuildConfig.WEB_BILLING_ENABLED) && entitlementRepository is RemoteEntitlementRepository
    val billingManager = BillingManager(
        appContext, entitlementRepository, installIdRepository,
        enabled = BuildConfig.BILLING_ENABLED && entitlementRepository is RemoteEntitlementRepository,
    )
    private val api = ApiHttp(BuildConfig.ASSISTANT_URL)

    /** Compte (e-mail + mot de passe) : forum et copie de la progression. Les cours restent hors ligne sans compte. */
    val accountRepository: AccountRepository =
        if (assistantConfigured) RemoteAccountRepository(appContext.accountStore, api) else GuestAccountRepository()
    val progressSync: ProgressSync =
        if (assistantConfigured) RemoteProgressSync(api, accountRepository) else LocalOnlyProgressSync()
    val progressSyncManager = ProgressSyncManager(progressSync, progressRepository, MachineCatalog.all.map { it.id })

    /** Administration (écran visible seulement pour un compte admin ; droits vérifiés par le serveur). */
    val adminClient: AdminClient? = if (assistantConfigured) AdminClient(api, accountRepository) else null

    /** Publicités de l'offre gratuite (lives) ; jamais pour Premium. */
    val adsManager = com.livemachine.academy.data.ads.AdsManager(appContext, BuildConfig.ADS_ENABLED, BuildConfig.ADMOB_BANNER_ID)

    /** Partage de lives (écoute libre ; publier, liker, commenter avec un compte). */
    val livesClient: LivesClient? = if (assistantConfigured) LivesClient(api, accountRepository) else null
    val audioAnalyzer: AudioAnalyzer =
        if (assistantConfigured) HttpAudioAnalysisClient(BuildConfig.ASSISTANT_URL, installId = installId) else UnavailableAudioAnalyzer()
    val audioDecoder = AudioDecoder(appContext)
    val audioRecorder = AudioRecorder(appContext)
    val tempAudioStore = TempAudioStore(appContext.cacheDir)

    init {
        // Aucun audio ne survit à un redémarrage de l'app (fichiers temporaires d'une session interrompue).
        tempAudioStore.clear()
        // Droits rafraîchis au démarrage (sans réseau : le dernier jeton signé reste valable jusqu'à son expiration).
        scope.launch { entitlementRepository.refresh() }
        // Compte : session revérifiée puis progression synchronisée au démarrage (sans réseau : rien ne change).
        scope.launch {
            accountRepository.refresh()
            if (accountRepository.token() != null) progressSyncManager.syncAll()
        }
    }
    val musicAssistant: MusicAssistant =
        if (assistantConfigured) HttpAssistantClient(BuildConfig.ASSISTANT_URL, installId = installId) else UnavailableMusicAssistant()
    val assistantHistoryRepository = AssistantHistoryRepository(appContext.assistantStore)
    val settingsRepository = SettingsRepository(appContext.settingsStore)
    val photoRepository = MachinePhotoRepository(appContext, appContext.photoStore)

    /** Forum communautaire : même serveur que l'assistant ; sans adresse, indisponible. */
    val forumService: ForumService =
        if (assistantConfigured) HttpForumClient(BuildConfig.ASSISTANT_URL, installId = installId, sessionToken = { accountRepository.token() }) else UnavailableForum()
    val forumPrefsRepository = ForumPrefsRepository(appContext.settingsStore)
}
