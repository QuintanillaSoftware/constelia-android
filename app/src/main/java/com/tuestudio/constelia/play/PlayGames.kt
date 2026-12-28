package com.tuestudio.constelia.play

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import com.tuestudio.constelia.R
import java.lang.ref.WeakReference

/**
 * Google Play Juegos (v1.5.0): guardado en la nube y clasificaciones. Es opcional.
 *
 * Los identificadores de Play Console van en res/values/games-ids.xml. Con el ID
 * del proyecto (v1.9.1) el inicio de sesión es automático; las clasificaciones y
 * la nube no se muestran hasta que existan sus identificadores.
 *
 * - **Clasificaciones**: mejor tiempo por tamaño de tablero (5×5 a 10×10) y
 *   total de cielos resueltos.
 * - **Guardado en la nube**: una copia del progreso en la cuenta de Google
 *   Play Juegos del jugador, para recuperarlo en otro teléfono. Solo cuando el
 *   jugador toca "Guardar" o "Recuperar": nunca se pisa nada sin preguntar.
 */
object PlayGames {
    private const val SAVE_NAME = "constelia-progreso"

    private var activityRef: WeakReference<Activity>? = null
    private var started = false

    /** ¿Hay sesión de Play Juegos? (la UI lo observa) */
    var signedIn by mutableStateOf(false)
        private set
    /** Mensaje para el jugador del último guardado/recuperación. */
    var status by mutableStateOf("")

    /** ¿El proyecto trae su identificador de Play Juegos? */
    fun configured(context: Context): Boolean =
        context.getString(R.string.game_services_project_id).isNotBlank()

    private fun leaderboardFor(context: Context, n: Int): String = context.getString(
        when (n) {
            5 -> R.string.leaderboard_time_5
            6 -> R.string.leaderboard_time_6
            7 -> R.string.leaderboard_time_7
            8 -> R.string.leaderboard_time_8
            9 -> R.string.leaderboard_time_9
            else -> R.string.leaderboard_time_10
        }
    )

    /** ¿Ya existen las clasificaciones en Play Console? Sin ellas no se muestra la sección en Progreso. */
    fun featuresReady(context: Context): Boolean =
        configured(context) && context.getString(R.string.leaderboard_solved).isNotBlank()

    /** Llamar en Application.onCreate: Google conecta solo a quien ya tiene perfil de Play Juegos. */
    fun init(context: Context) {
        if (started || !configured(context)) return
        runCatching { PlayGamesSdk.initialize(context.applicationContext); started = true }
    }

    /** Llamar en onResume de la actividad: actualiza si hay sesión. */
    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
        init(activity)
        if (!started) return
        runCatching {
            PlayGames.getGamesSignInClient(activity).isAuthenticated.addOnCompleteListener { t ->
                signedIn = t.isSuccessful && t.result?.isAuthenticated == true
            }
        }
    }

    fun signIn(activity: Activity) {
        if (!configured(activity)) return
        runCatching {
            PlayGames.getGamesSignInClient(activity).signIn().addOnCompleteListener { t ->
                signedIn = t.isSuccessful && t.result?.isAuthenticated == true
            }
        }
    }

    private fun ready(): Activity? {
        val a = activityRef?.get() ?: return null
        return if (started && signedIn && !a.isFinishing) a else null
    }

    /** Al resolver un cielo: sube el tiempo y el total. Sin sesión no hace nada. */
    fun submitSolve(n: Int, ms: Long, totalSolved: Int) {
        val a = ready() ?: return
        runCatching {
            val lb = PlayGames.getLeaderboardsClient(a)
            leaderboardFor(a, n).takeIf { it.isNotBlank() }?.let { lb.submitScore(it, ms) }
            a.getString(R.string.leaderboard_solved).takeIf { it.isNotBlank() }?.let { lb.submitScore(it, totalSolved.toLong()) }
        }
    }

    /** Abre las clasificaciones de Google Play Juegos. */
    fun showLeaderboards(activity: Activity) {
        if (!signedIn) { signIn(activity); return }
        runCatching {
            PlayGames.getLeaderboardsClient(activity).allLeaderboardsIntent
                .addOnSuccessListener { activity.startActivityForResult(it, 9101) }
        }
    }

    /** Sube una copia del progreso (JSON) a la nube del jugador. */
    fun saveToCloud(activity: Activity, json: String, description: String, done: (Boolean) -> Unit) {
        if (!signedIn) { signIn(activity); done(false); return }
        runCatching {
            val client = PlayGames.getSnapshotsClient(activity)
            client.open(SAVE_NAME, true, SnapshotsClient.RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED)
                .addOnCompleteListener { t ->
                    val snap = if (t.isSuccessful) t.result?.data else null
                    if (snap == null) { done(false); return@addOnCompleteListener }
                    snap.snapshotContents.writeBytes(json.toByteArray(Charsets.UTF_8))
                    val meta = SnapshotMetadataChange.Builder().setDescription(description).build()
                    client.commitAndClose(snap, meta).addOnCompleteListener { c -> done(c.isSuccessful) }
                }
        }.onFailure { done(false) }
    }

    /** Descarga la copia de la nube (null si no hay o falló). */
    fun loadFromCloud(activity: Activity, done: (String?) -> Unit) {
        if (!signedIn) { signIn(activity); done(null); return }
        runCatching {
            val client = PlayGames.getSnapshotsClient(activity)
            client.open(SAVE_NAME, false, SnapshotsClient.RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED)
                .addOnCompleteListener { t ->
                    val snap = if (t.isSuccessful) t.result?.data else null
                    val text = snap?.let { s -> runCatching { String(s.snapshotContents.readFully(), Charsets.UTF_8) }.getOrNull() }
                    if (snap != null) client.discardAndClose(snap)
                    done(text?.takeIf { it.isNotBlank() })
                }
        }.onFailure { done(null) }
    }
}
