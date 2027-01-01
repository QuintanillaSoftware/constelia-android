package com.tuestudio.constelia

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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

    override fun onCreate() {
        super.onCreate()
        // v1.5: idioma (el elegido en Ajustes o el del teléfono), antes de cualquier texto.
        com.tuestudio.constelia.i18n.Language.apply(this)
        // Firebase (si el APK trae google-services.json): estadísticas y cierres inesperados.
        com.tuestudio.constelia.data.Telemetry.init(this)
        runCatching { com.tuestudio.constelia.data.Telemetry.setLanguage(resources.configuration.locales[0].language) }
        com.tuestudio.constelia.play.PlayGames.init(this) // v1.9.1: inicio de sesión automático
    }
}

class MainActivity : ComponentActivity() {
    companion object {
        /** Extra del widget y del recordatorio: qué abrir al entrar. */
        const val EXTRA_OPEN = "constelia.open"
        const val OPEN_DAILY = "daily"
        /** El juego está en pantalla (los avisos temáticos no suenan entonces). */
        @Volatile var visible = false
            private set
    }

    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // v1.4: pantalla de arranque nativa (Android 12+ y anteriores), con el
        // mismo fondo Noche y la estrella del ícono; luego sigue el opening de marca.
        installSplashScreen()
        // v1.5: el idioma pudo cambiar en Ajustes de Android (Android 13+) mientras la app dormía.
        com.tuestudio.constelia.i18n.Language.apply(this)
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
        // v1.4: ¿hay versión nueva en Google Play? Se descarga sin molestar.
        com.tuestudio.constelia.play.PlayStore.checkForUpdate(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLink(intent)
    }

    /** Enlaces: constelia://cielo?d=... o https://.../constelia-cielo/?d=... */
    private fun handleLink(intent: Intent?) {
        // v1.4: desde el widget o el recordatorio se abre directo el Cielo del día.
        if (intent?.getStringExtra(EXTRA_OPEN) == OPEN_DAILY) {
            intent?.removeExtra(EXTRA_OPEN)
            if (vm.data.tutorialDone && vm.data.playerName.isNotBlank()) vm.openDaily()
            return
        }
        val data = intent?.data ?: return
        // Solo en versiones de prueba: abre un nivel especial directo (para las capturas automáticas).
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("especial") }.getOrNull()?.let { vm.debugOpenSpecial(it.substringBefore(","), it.endsWith(",jugar")); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("galeria") }.getOrNull() != null) { vm.debugGallery = true; return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("acerca") }.getOrNull() != null) { vm.screen = Screen.ABOUT; return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("recompensas") }.getOrNull() != null) { vm.debugRewards(); return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("ficha") }.getOrNull()?.let { vm.debugFacts = it; return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("demo") }.getOrNull()?.let { vm.debugDemo(it); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("rescate") }.getOrNull() != null) { vm.debugRescue(); return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("fugaces") }.getOrNull()?.let { vm.debugStars(it.toIntOrNull() ?: 0); return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("despierta") }.getOrNull()?.let { vm.debugAwake(it.substringBefore(","), it.endsWith(",portada")); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("misiones") }.getOrNull() != null) { vm.debugMissions(); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("resuelto") }.getOrNull() != null) { vm.debugSolved(); return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("pistaextra") }.getOrNull()?.let { vm.debugHint(it.toIntOrNull() ?: 0); return }
        if (BuildConfig.DEBUG && runCatching { data.getQueryParameter("progreso") }.getOrNull() != null) { vm.debugProgress(); return }
        // v1.9: muestra ya un aviso temático (0 = mañana, 1 = tarde, 2 = noche).
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("aviso") }.getOrNull()?.toIntOrNull()?.let {
            com.tuestudio.constelia.notify.SkyNotices.show(this, it.coerceIn(0, 2)); return
        }
        // v1.5: cambia el idioma (para las capturas en inglés y portugués).
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("idioma") }.getOrNull()?.let {
            vm.changeLanguage(this, if (it == "auto") "" else it)
            return
        }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("eleccion") }.getOrNull()?.let { vm.debugChoice(it); return }
        if (BuildConfig.DEBUG) runCatching { data.getQueryParameter("pantalla") }.getOrNull()?.let {
            vm.screen = when (it) { "logros" -> Screen.ACHIEVEMENTS; "estadisticas" -> Screen.STATS; "ajustes" -> Screen.SETTINGS; "archivo" -> Screen.ARCHIVE; "tiempos" -> Screen.RECORDS; "culturas" -> Screen.CULTURES; "mapa" -> Screen.MAP; "comojugar" -> Screen.HOWTO; "creditos" -> Screen.CREDITS; "privacidad" -> Screen.PRIVACY; else -> Screen.HOME }
            return
        }
        val d = runCatching { data.getQueryParameter("d") }.getOrNull() ?: return
        vm.openShared(d)
    }

    override fun onResume() {
        super.onResume()
        visible = true
        vm.onResume()
        com.tuestudio.constelia.play.PlayGames.attach(this) // v1.5: solo si está configurado
    }

    override fun onPause() {
        // Guardado inmediato: la partida sobrevive a llamadas, mensajes o a que
        // Android cierre la app por memoria.
        visible = false
        vm.onPause()
        super.onPause()
    }
}
