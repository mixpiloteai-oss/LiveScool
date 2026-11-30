package com.livemachine.academy.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.livemachine.academy.data.ads.AdsManager
import com.livemachine.academy.data.commerce.EntitlementRepository
import com.livemachine.academy.ui.appViewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class AdsViewModel(val ads: AdsManager, entitlements: EntitlementRepository) : ViewModel() {
    /** Pub visible seulement : pubs activées dans ce build, offre gratuite, consentement recueilli. */
    val show: StateFlow<Boolean> = combine(entitlements.entitlements, ads.canRequestAds) { e, can -> ads.enabled && !e.isPremium && can }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    companion object {
        val Factory = appViewModelFactory { c, _ -> AdsViewModel(c.adsManager, c.entitlementRepository) }
    }
}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** Bannière adaptative AdMob (offre gratuite) ; rien pour Premium ou si les pubs sont coupées. */
@Composable
fun AdBanner(modifier: Modifier = Modifier, viewModel: AdsViewModel = viewModel(factory = AdsViewModel.Factory)) {
    val ads = viewModel.ads
    if (!ads.enabled) return
    val context = LocalContext.current
    LaunchedEffect(Unit) { context.activity()?.let(ads::gatherConsent) }
    val show by viewModel.show.collectAsStateWithLifecycle()
    val privacy by ads.privacyOptionsRequired.collectAsStateWithLifecycle()
    if (!show) return
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Publicité · aucune pub avec Premium",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (privacy) TextButton(onClick = { context.activity()?.let(ads::showPrivacyOptions) }) {
                Text("Choix pub", style = MaterialTheme.typography.labelSmall)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxWidth.value.toInt().coerceAtLeast(320)
            val adView = remember(width) {
                AdView(context).apply {
                    adUnitId = ads.bannerId
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width))
                    loadAd(AdRequest.Builder().build())
                }
            }
            DisposableEffect(adView) { onDispose { adView.destroy() } }
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth())
        }
    }
}
