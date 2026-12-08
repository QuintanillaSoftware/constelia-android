package com.tuestudio.constelia

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.tuestudio.constelia.ads.AdService
import com.tuestudio.constelia.audio.SoundPlayer
import com.tuestudio.constelia.core.AdPolicy
import com.tuestudio.constelia.ui.AppRoot
import com.tuestudio.constelia.ui.ConsteliaTheme

/** La aplicación: guarda un único AdService para toda la vida del proceso. */
class ConsteliaApp : Application() {
    val ads: AdService by lazy { AdService(this) }
}

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ads = (application as ConsteliaApp).ads
        SoundPlayer.enabled = vm.data.settings.sound
        SoundPlayer.warmUp()
        // Nunca se muestra un anuncio al abrir (contrato, punto 6). Si el jugador
        // ya pasó sus 5 cielos gratis, solo se precargan en silencio, sin aviso
        // de consentimiento: ese aviso solo aparece al terminar un cielo.
        if (AdPolicy.adsAllowed(vm.data.totalSolved)) {
            ads.prepare(this, allowConsentForm = false, mutedAds = vm.data.settings.adsMuted)
        }
        setContent {
            ConsteliaTheme { AppRoot(vm, ads) }
        }
        // ¿Se abrió desde un enlace compartido? (solo la primera vez, no al girar la pantalla)
        if (savedInstanceState == null) handleLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLink(intent)
    }

    /** Enlaces: constelia://cielo?d=... o https://.../constelia-cielo/?d=... */
    private fun handleLink(intent: Intent?) {
        val data = intent?.data ?: return
        // Solo en versiones de prueba: abre un nivel especial directo (para las capturas automáticas).
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("especial") }.getOrNull()?.let { vm.debugOpenSpecial(it); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("galeria") }.getOrNull() != null) { vm.debugGallery = true; return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("acerca") }.getOrNull() != null) { vm.screen = Screen.ABOUT; return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("recompensas") }.getOrNull() != null) { vm.debugRewards(); return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("ficha") }.getOrNull()?.let { vm.debugFacts = it; return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("demo") }.getOrNull()?.let { vm.debugDemo(it); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("rescate") }.getOrNull() != null) { vm.debugRescue(); return }
        val d = runCatching { data.getQueryParameter("d") }.getOrNull() ?: return
        vm.openShared(d)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onPause() {
        // Guardado inmediato: la partida sobrevive a llamadas, mensajes o a que
        // Android cierre la app por memoria.
        vm.onPause()
        super.onPause()
    }
}
