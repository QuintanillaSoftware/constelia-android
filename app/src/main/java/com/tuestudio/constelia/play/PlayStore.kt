package com.tuestudio.constelia.play

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Servicios de Google Play sin cuenta ni datos propios (v1.4.0):
 *
 * - **Reseña dentro del juego**: la ventanita oficial de Google para calificar
 *   sin salir de la app. Google decide si se muestra (tiene su propio límite)
 *   y nunca dice si el jugador calificó: el juego sigue igual pase lo que pase.
 * - **Actualizaciones dentro de la app**: si Google Play tiene una versión más
 *   nueva, se descarga en segundo plano (modo flexible) y la portada ofrece
 *   "Reiniciar para actualizar". Nunca bloquea el juego.
 *
 * Fuera de Google Play (APK de prueba) las dos cosas simplemente no hacen nada.
 */
object PlayStore {

    /** Hay una actualización descargada lista para instalar (la portada lo muestra). */
    var updateReady by mutableStateOf(false)
        private set

    private var manager: AppUpdateManager? = null
    private var listener: InstallStateUpdatedListener? = null
    private var checked = false

    /** Pide la reseña (una sola vez en la vida del jugador; lo controla el juego). */
    fun requestReview(activity: Activity) {
        runCatching {
            val rm = ReviewManagerFactory.create(activity)
            rm.requestReviewFlow().addOnCompleteListener { t ->
                if (t.isSuccessful) runCatching { rm.launchReviewFlow(activity, t.result) }
            }
        }
    }

    /** Revisa una vez por arranque si hay versión nueva en Google Play. */
    fun checkForUpdate(activity: ComponentActivity) {
        if (checked) return
        checked = true
        runCatching {
            val m = AppUpdateManagerFactory.create(activity.applicationContext)
            manager = m
            val l = InstallStateUpdatedListener { st -> if (st.installStatus() == InstallStatus.DOWNLOADED) updateReady = true }
            listener = l
            m.registerListener(l)
            m.appUpdateInfo.addOnSuccessListener { info ->
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> updateReady = true
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) && !activity.isFinishing ->
                        runCatching {
                            m.startUpdateFlow(info, activity, AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build())
                        }
                }
            }
        }
    }

    /** "Reiniciar para actualizar": Google Play instala y vuelve a abrir el juego. */
    fun completeUpdate() {
        runCatching { manager?.completeUpdate() }
    }
}
