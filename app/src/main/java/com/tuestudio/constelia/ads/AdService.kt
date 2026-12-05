package com.tuestudio.constelia.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.tuestudio.constelia.core.AdPolicy
import java.util.concurrent.Executors

/**
 * Único punto de contacto con AdMob (GMA Next-Gen SDK) y con el aviso de
 * consentimiento (UMP). El resto del juego no sabe nada de anuncios.
 *
 * Reglas que se cumplen aquí (contrato, sección 6):
 *  - El SDK no se inicia ni se pide consentimiento hasta que el jugador
 *    termina sus primeros 5 cielos (puntos 1 y 6; ficha v2.2, punto 17).
 *  - Si un intersticial no está listo en 3 s, se omite (sección 6.1).
 *  - Sin internet simplemente no hay anuncios (punto 8).
 *  - Los callbacks del SDK pueden llegar en otro hilo: todo se pasa al hilo principal.
 */
class AdService(context: Context) {

    companion object {
        private const val TAG = "AdService"
        // ====== IDs DE PRUEBA DE GOOGLE ======
        // Antes de publicar, reemplázalos por los tuyos (y también el de
        // AndroidManifest.xml). Nunca toques tus anuncios reales en pruebas.
        const val APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
        const val BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    }

    enum class RewardResult { EARNED, CLOSED_EARLY, UNAVAILABLE }

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val background = Executors.newSingleThreadExecutor()
    private val consentInfo: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)

    @Volatile var sdkReady = false
        private set
    private var initStarted = false
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var muted = false

    /** ¿Hace falta mostrar el botón "Opciones de privacidad" en Ajustes? */
    val privacyOptionsRequired: Boolean
        get() = consentInfo.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /**
     * Prepara los anuncios. Solo se llama cuando el contrato ya los permite
     * (5 cielos terminados) y nunca justo al abrir para mostrar nada: aquí no
     * se muestra ningún anuncio, solo se cargan.
     * @param allowConsentForm si es true y la ley lo exige, aparece el aviso de
     *   consentimiento (lo llamamos al terminar un cielo, no al abrir).
     */
    fun prepare(activity: Activity, allowConsentForm: Boolean, mutedAds: Boolean) {
        muted = mutedAds
        if (sdkReady) { applyMute(); return }
        val params = ConsentRequestParameters.Builder().build()
        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (allowConsentForm) {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) Log.w(TAG, "Consentimiento: ${formError.message}")
                        if (consentInfo.canRequestAds()) initSdk()
                    }
                } else if (consentInfo.canRequestAds()) {
                    initSdk()
                }
            },
            { error ->
                Log.w(TAG, "No se pudo actualizar el consentimiento: ${error.message}")
                if (consentInfo.canRequestAds()) initSdk()
            },
        )
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }

    private fun initSdk() {
        if (initStarted) return
        initStarted = true
        // La inicialización debe ir en un hilo de fondo para evitar ANR.
        background.execute {
            runCatching {
                MobileAds.initialize(appContext, InitializationConfig.Builder(APP_ID).build()) {
                    main.post {
                        sdkReady = true
                        applyMute()
                        loadInterstitial()
                        loadRewarded()
                    }
                }
            }.onFailure { Log.w(TAG, "Fallo al iniciar AdMob", it); initStarted = false }
        }
    }

    fun setMuted(value: Boolean) { muted = value; applyMute() }

    /** "Anuncios en silencio" (ficha v2.2, punto 18). */
    private fun applyMute() {
        if (sdkReady) runCatching { MobileAds.setUserMutedApp(muted) }
    }

    // ---------------- Intersticial ----------------

    private fun loadInterstitial() {
        if (!sdkReady || interstitial != null || loadingInterstitial) return
        loadingInterstitial = true
        InterstitialAd.load(
            AdRequest.Builder(INTERSTITIAL_ID).build(),
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    main.post { interstitial = ad; loadingInterstitial = false }
                }
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    main.post { loadingInterstitial = false }
                    Log.i(TAG, "Intersticial no cargó: ${adError.message}")
                }
            },
        )
    }

    /**
     * Intenta mostrar un intersticial. El llamador ya comprobó [AdPolicy] y ya
     * guardó la partida. Si el anuncio no está listo en 3 s, se omite.
     * @param onDone se llama SIEMPRE, una sola vez, con true si hubo impresión.
     */
    fun showInterstitial(activity: Activity, onDone: (impression: Boolean) -> Unit) {
        if (!sdkReady) { onDone(false); return }
        var finished = false
        var impression = false
        fun finish() { if (!finished) { finished = true; onDone(impression); loadInterstitial() } }

        fun showNow(ad: InterstitialAd) {
            interstitial = null
            ad.adEventCallback = object : InterstitialAdEventCallback {
                override fun onAdImpression() { main.post { impression = true } }
                override fun onAdDismissedFullScreenContent() { main.post { finish() } }
                override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                    main.post { finish() }
                }
            }
            runCatching { ad.show(activity) }.onFailure { finish() }
        }

        interstitial?.let { showNow(it); return }
        loadInterstitial()
        // Vigilante de 3 segundos.
        val start = System.currentTimeMillis()
        val poll = object : Runnable {
            override fun run() {
                val ad = interstitial
                when {
                    ad != null -> showNow(ad)
                    System.currentTimeMillis() - start >= AdPolicy.LOAD_TIMEOUT_MS -> finish()
                    else -> main.postDelayed(this, 200)
                }
            }
        }
        main.postDelayed(poll, 200)
    }

    // ---------------- Vídeo con recompensa ----------------

    private fun loadRewarded() {
        if (!sdkReady || rewarded != null || loadingRewarded) return
        loadingRewarded = true
        RewardedAd.load(
            AdRequest.Builder(REWARDED_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    main.post { rewarded = ad; loadingRewarded = false }
                }
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    main.post { loadingRewarded = false }
                    Log.i(TAG, "Vídeo no cargó: ${adError.message}")
                }
            },
        )
    }

    fun rewardedReady(): Boolean = sdkReady && rewarded != null

    /**
     * Muestra un vídeo con recompensa (siempre opcional). La recompensa se
     * entrega en el callback de AdMob; si el vídeo no está o falla, se
     * devuelve UNAVAILABLE y el juego decide la recompensa garantizada.
     */
    fun showRewarded(activity: Activity, onResult: (RewardResult) -> Unit) {
        val ad = rewarded
        if (!sdkReady || ad == null) { loadRewarded(); onResult(RewardResult.UNAVAILABLE); return }
        rewarded = null
        var earned = false
        var finished = false
        fun finish(r: RewardResult) { if (!finished) { finished = true; onResult(r); loadRewarded() } }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                main.post { finish(if (earned) RewardResult.EARNED else RewardResult.CLOSED_EARLY) }
            }
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                main.post { finish(if (earned) RewardResult.EARNED else RewardResult.UNAVAILABLE) }
            }
        }
        runCatching {
            ad.show(activity) { _ -> main.post { earned = true } }
        }.onFailure { finish(RewardResult.UNAVAILABLE) }
    }
}
