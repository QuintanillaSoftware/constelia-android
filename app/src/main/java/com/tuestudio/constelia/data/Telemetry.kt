package com.tuestudio.constelia.data

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Único punto de contacto con Firebase (Analytics + Crashlytics).
 *
 *  - Solo se envían datos de juego anónimos: qué tipo de cielo se abre, si se
 *    terminó, en cuánto tiempo y con cuántas pistas, y si los anuncios se vieron.
 *    Nunca el nombre del jugador ni nada escrito por él.
 *  - Si el APK se compiló sin app/google-services.json, Firebase no arranca y
 *    todo esto no hace nada (el juego funciona igual).
 *  - Nada aquí puede cerrar el juego: cada llamada va dentro de runCatching.
 */
object Telemetry {
    private const val TAG = "Telemetry"
    private var analytics: FirebaseAnalytics? = null
    private var crashlytics: FirebaseCrashlytics? = null

    fun init(context: Context) {
        if (analytics != null) return
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                Log.i(TAG, "Firebase sin configurar (falta google-services.json): sin estadísticas")
                return
            }
            analytics = FirebaseAnalytics.getInstance(context)
            crashlytics = FirebaseCrashlytics.getInstance()
        }.onFailure { Log.w(TAG, "Firebase no arrancó", it) }
    }

    private fun log(name: String, vararg params: Pair<String, Any>) {
        val a = analytics ?: return
        runCatching {
            val b = Bundle()
            for ((k, v) in params) when (v) {
                is Int -> b.putLong(k, v.toLong())
                is Long -> b.putLong(k, v)
                is Boolean -> b.putLong(k, if (v) 1 else 0)
                else -> b.putString(k, v.toString().take(100))
            }
            a.logEvent(name, b)
        }
    }

    /** Idioma del juego, para ver de dónde juegan. */
    fun setLanguage(tag: String) {
        runCatching { analytics?.setUserProperty("idioma", tag.take(36)) }
    }

    /** Se abre un cielo. modo = dia | libre | reto | cultura | evento; tamano = n×n. */
    fun skyStart(modo: String, n: Int, dificultad: String) {
        log(FirebaseAnalytics.Event.LEVEL_START, FirebaseAnalytics.Param.LEVEL_NAME to "${modo}_${n}x$n", "dificultad" to dificultad)
        runCatching { crashlytics?.setCustomKey("cielo", "${modo}_${n}x${n}_$dificultad") }
    }

    /** Se terminó un cielo. */
    fun skyEnd(modo: String, n: Int, dificultad: String, segundos: Long, pistas: Int, totalResueltos: Int) {
        log(
            FirebaseAnalytics.Event.LEVEL_END,
            FirebaseAnalytics.Param.LEVEL_NAME to "${modo}_${n}x$n",
            FirebaseAnalytics.Param.SUCCESS to "si",
            "dificultad" to dificultad, "segundos" to segundos, "pistas" to pistas, "cielos_resueltos" to totalResueltos,
        )
    }

    /** Se pidió una pista nueva. origen = gratis | estrella_fugaz | video. */
    fun hint(origen: String) { log("pista", "origen" to origen) }

    /** Resultado de un video con recompensa. resultado = completo | cerrado | sin_video. */
    fun rewarded(lugar: String, resultado: String) { log("video_recompensa", "lugar" to lugar, "resultado" to resultado) }

    /** Intersticial: impresion = se llegó a ver. */
    fun interstitial(lugar: String, impresion: Boolean) { log("anuncio_entre_cielos", "lugar" to lugar, "visto" to impresion) }

    /** Modo de juego a partir de la clave de la partida. */
    fun modeOf(key: String, culture: Boolean, event: Boolean): String = when {
        key.startsWith("daily:") -> "dia"
        key == "challenge" -> "reto"
        culture -> "cultura"
        event -> "evento"
        else -> "libre"
    }
}
