package com.livemachine.academy.data.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Publicités AdMob de l'offre gratuite (lives uniquement). Le consentement RGPD est demandé avec le
 * formulaire de Google (UMP) avant toute requête ; AdMob n'est initialisé qu'ensuite. Premium = aucune pub.
 */
class AdsManager(private val context: Context, val enabled: Boolean, val bannerId: String) {
    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()
    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()
    private val initialized = AtomicBoolean(false)
    private val asked = AtomicBoolean(false)

    /** Demande (une fois par lancement) le consentement si nécessaire, puis autorise les pubs. */
    fun gatherConsent(activity: Activity) {
        if (!enabled || !asked.compareAndSet(false, true)) return
        val info = UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { update(info) } },
            { update(info) },
        )
        update(info) // consentement déjà donné lors d'un lancement précédent
    }

    /** Rouvre le formulaire de choix (obligatoire dans l'EEE). */
    fun showPrivacyOptions(activity: Activity) {
        if (!enabled) return
        val info = UserMessagingPlatform.getConsentInformation(activity)
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { update(info) }
    }

    private fun update(info: ConsentInformation) {
        _privacyOptionsRequired.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (info.canRequestAds()) {
            if (initialized.compareAndSet(false, true)) MobileAds.initialize(context) {}
            _canRequestAds.value = true
        }
    }
}
