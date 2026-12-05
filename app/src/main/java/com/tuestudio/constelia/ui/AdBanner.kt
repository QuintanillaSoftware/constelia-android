package com.tuestudio.constelia.ui

import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.tuestudio.constelia.ads.AdService

/**
 * Banner adaptativo. SOLO se usa en menús secundarios (archivo y ajustes),
 * nunca en la pantalla de juego ni en la portada al abrir (contrato, puntos 2 y 6).
 */
@Composable
fun AdBanner(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    val adView = remember {
        AdView(context).also { view ->
            val size = AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, widthDp)
            view.loadAd(
                BannerAdRequest.Builder(AdService.BANNER_ID, size).build(),
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) {}
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.i("AdBanner", "Banner no cargó: ${adError.message}")
                    }
                },
            )
        }
    }
    DisposableEffect(Unit) { onDispose { adView.destroy() } }
    AndroidView(factory = { adView }, modifier = modifier.fillMaxWidth())
}
