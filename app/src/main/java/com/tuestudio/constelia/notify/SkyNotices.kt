package com.tuestudio.constelia.notify

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Build
import android.text.format.DateFormat
import android.util.Log
import com.tuestudio.constelia.BuildConfig
import com.tuestudio.constelia.MainActivity
import com.tuestudio.constelia.R
import com.tuestudio.constelia.core.SkyClock
import com.tuestudio.constelia.core.tr
import com.tuestudio.constelia.data.SaveStore
import com.tuestudio.constelia.data.Settings
import com.tuestudio.constelia.ui.Constellations
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Programa todos los avisos según los ajustes. Con los temáticos encendidos, los otros dos callan. */
object Alerts {
    fun schedule(context: Context, s: Settings) {
        // Los temáticos ya hablan del Cielo del día y de los eventos: juntos pasarían de 3 al día.
        Reminders.schedule(context, s.reminder && !s.notices, s.reminderHour)
        EventAlerts.schedule(context, s.eventAlerts && !s.notices, s.reminderHour)
        SkyNotices.schedule(context, s.notices)
    }

    fun reschedule(context: Context) = schedule(context, SaveStore(context).load().settings)

    fun cancelAll(context: Context) {
        schedule(context, Settings(notices = false))
        SkyNotices.forget(context)
    }
}

/**
 * Avisos temáticos (v1.9.0): hasta tres al día, a una hora sorpresa de la mañana, la tarde y la
 * noche. Las horas salen de [NoticeClock] y los textos de [Notices]; aquí solo se habla con Android.
 *
 * Sin servidores ni internet. Lo que hay que recordar (semilla de este teléfono, último aviso y
 * textos ya usados) va en sus propias preferencias, para no tocar el archivo de la partida
 * mientras el juego está abierto.
 */
object SkyNotices {
    private const val CHANNEL = "sky_notices"
    private const val PREFS = "constelia_notices"
    private const val REQ = 4412
    private const val REQ_IDLE = 4413
    private const val REQ_OPEN = 4414
    private const val NOTIF_ID = 4412
    private const val HISTORY_MAX = 1100 // un año de avisos

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun pending(context: Context, req: Int): PendingIntent = PendingIntent.getBroadcast(
        context, req, Intent(context, NoticeReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Cada teléfono tiene su semilla: así no suenan todos a la misma hora. */
    private fun seed(context: Context): Long {
        val p = prefs(context)
        if (!p.contains("seed")) p.edit().putLong("seed", Random.nextInt().toLong()).commit()
        return p.getLong("seed", 0L)
    }

    /** Programa (o cancela) el próximo aviso. */
    @Synchronized
    fun schedule(context: Context, on: Boolean) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val main = pending(context, REQ); val idle = pending(context, REQ_IDLE)
        am.cancel(main); am.cancel(idle)
        if (!on) return
        val p = prefs(context)
        val at = NoticeClock.next(System.currentTimeMillis(), seed(context), p.getLong("lastShown", 0L), p.getInt("lastToken", 0), TimeZone.getDefault())
        if (at == 0L) return
        if (BuildConfig.DEBUG) Log.i("ConsteliaAvisos", "proximo=$at")
        val window = NoticeClock.WINDOW_MIN * 60_000L
        runCatching { am.setWindow(AlarmManager.RTC_WAKEUP, at, window, main) }
        // Con el teléfono dormido la anterior puede esperar horas; esta sí lo despierta. La que llegue segunda no hace nada.
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + window, idle) }
    }

    /** Suena la alarma: muestra el aviso si toca y programa el siguiente. */
    @Synchronized
    fun fire(context: Context) {
        val data = SaveStore(context).load()
        if (!data.settings.notices) return
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val c = Calendar.getInstance()
        val slot = NoticeClock.slotAt(NoticeClock.minuteOf(c))
        val token = NoticeClock.token(NoticeClock.dayKey(c), slot)
        val since = now - p.getLong("lastShown", 0L)
        val tooSoon = since in 0 until NoticeClock.MIN_GAP_MIN * 60_000L
        if (slot >= 0 && token != p.getInt("lastToken", 0) && !tooSoon) {
            // Con el juego en pantalla no hace falta invitar a jugar: ese aviso se salta.
            if (!MainActivity.visible && Reminders.canNotify(context)) {
                show(context, slot)
                p.edit().putLong("lastShown", now).commit()
            }
            p.edit().putInt("lastToken", token).commit()
        }
        schedule(context, true)
    }

    /** Elige el texto para esta franja y lo muestra. */
    fun show(context: Context, slot: Int) {
        val data = SaveStore(context).load()
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val today = NoticeClock.dayKey(Calendar.getInstance())
        val yesterday = NoticeClock.dayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) })
        val dailySolved = today in data.dailySolved
        val history = p.getString("history", "").orEmpty().split('\n').filter { it.isNotEmpty() }
        val notice = Notices.pick(
            NoticeContext(
                now = now, zone = TimeZone.getDefault(), slot = slot,
                playerName = data.playerName, totalSolved = data.totalSolved,
                streak = if (data.lastDailySolved == yesterday) data.streak else 0, // si hoy ya contó, no hay nada que recordar
                dailySolved = dailySolved, mapLit = data.mapStars,
                lastPlayedAt = data.records.maxOfOrNull { it.atMs } ?: 0L,
                eventsSolved = data.eventsSolved,
                hourText = { t, z -> hourText(context, t, z) },
            ),
            history, Random.Default,
        )
        p.edit().putString("history", (history + notice.id).takeLast(HISTORY_MAX).joinToString("\n")).commit()

        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // Lleva directo al Cielo del día; si ya está resuelto o hay evento (su cielo está en la portada), a la portada.
        if (!dailySolved && !notice.id.startsWith("event:")) intent.putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_DAILY)
        val open = PendingIntent.getActivity(context, REQ_OPEN, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        val n = b.setSmallIcon(R.drawable.ic_stat_star)
            .setLargeIcon(runCatching { NoticeArt.draw(notice, now) }.getOrNull())
            .setContentTitle(notice.title)
            .setContentText(notice.text)
            .setStyle(Notification.BigTextStyle().bigText(notice.text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setColor(0xFFF5C451.toInt())
            .build()
        runCatching { context.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, n) }
        if (BuildConfig.DEBUG) Log.i("ConsteliaAvisos", "mostrado=$now id=${notice.id}")
    }

    /** "Borrar mi progreso" también olvida los avisos usados. */
    fun forget(context: Context) { prefs(context).edit().clear().commit() }

    /** Hora en punto ("23:00" u "11:00 p. m."), como la muestra el teléfono. */
    private fun hourText(context: Context, epochMs: Long, zone: TimeZone): String {
        val c = Calendar.getInstance(zone).apply { timeInMillis = epochMs; set(Calendar.MINUTE, 0) }
        return DateFormat.getTimeFormat(context).apply { timeZone = zone }.format(c.time)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Avisos del cielo"), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = tr("Hasta 3 al día, a horas sorpresa: mañana, tarde y noche.")
            },
        )
    }
}

/** Suena la alarma de un aviso temático. */
class NoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pr = goAsync()
        Thread {
            runCatching { SkyNotices.fire(context) }
                .onFailure { runCatching { SkyNotices.schedule(context, true) } } // que un fallo no corte la cadena
            pr.finish()
        }.start()
    }
}

/** Icono grande del aviso: la constelación de la que habla, o la Luna con su fase real. */
private object NoticeArt {
    private const val SIDE = 256

    fun draw(notice: Notice, now: Long): Bitmap {
        val s = SIDE.toFloat()
        val bmp = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, s, 0xFF2A3674.toInt(), 0xFF0B1026.toInt(), Shader.TileMode.CLAMP)
        cv.drawRoundRect(0f, 0f, s, s, s * 0.2f, s * 0.2f, p)
        p.shader = null
        val r = Random(notice.id.hashCode())
        repeat(26) {
            p.color = 0xFFF3EEDF.toInt(); p.alpha = r.nextInt(50, 150)
            cv.drawCircle(r.nextFloat() * s, r.nextFloat() * s, 0.8f + r.nextFloat() * 1.6f, p)
        }
        if (notice.moon) { moon(cv, p, s, SkyClock.moonPhase(now)); return bmp }
        val cons = notice.constellation?.let { Constellations.byKey(it) }
            ?: Constellations.all.filter { it.points.size in 5..10 }.random(r)
        fun x(k: Int) = s * (0.17f + 0.66f * cons.points[k].first)
        fun y(k: Int) = s * (0.17f + 0.66f * cons.points[k].second)
        p.color = 0xFFE9C46A.toInt(); p.alpha = 190; p.strokeWidth = s * 0.014f; p.strokeCap = Paint.Cap.ROUND
        for ((a, b) in cons.lines) cv.drawLine(x(a), y(a), x(b), y(b), p)
        val big = if (cons.points.size > 12) 0.036f else 0.05f
        for (k in cons.points.indices) {
            p.color = 0xFFF2C14E.toInt(); p.alpha = 60
            cv.drawCircle(x(k), y(k), s * big * 1.5f, p)
            p.alpha = 255
            star(cv, p, x(k), y(k), s * big * 1.25f)
        }
        return bmp
    }

    private fun star(cv: Canvas, p: Paint, cx: Float, cy: Float, r: Float) {
        val path = Path()
        for (k in 0 until 10) {
            val a = -Math.PI / 2 + k * Math.PI / 5
            val d = if (k % 2 == 0) r else r * 0.45f
            val px = cx + (d * cos(a)).toFloat(); val py = cy + (d * sin(a)).toFloat()
            if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        cv.drawPath(path, p)
    }

    /** Luna iluminada por la derecha al crecer y por la izquierda al menguar (como se ve desde el norte). */
    private fun moon(cv: Canvas, p: Paint, s: Float, phase: Float) {
        val c = s / 2; val r = s * 0.31f
        p.color = 0xFF3A4478.toInt(); p.alpha = 255
        cv.drawCircle(c, c, r, p)
        val waxing = phase < 0.5f
        val k = cos(2 * Math.PI * phase).toFloat() // 1 = nueva, -1 = llena
        val path = Path()
        for (i in 0..60) { // borde iluminado
            val a = -Math.PI / 2 + Math.PI * i / 60
            val px = (r * cos(a)).toFloat() * if (waxing) 1f else -1f
            val py = c + (r * sin(a)).toFloat()
            if (i == 0) path.moveTo(c + px, py) else path.lineTo(c + px, py)
        }
        for (i in 60 downTo 0) { // línea entre luz y sombra
            val a = -Math.PI / 2 + Math.PI * i / 60
            val px = (r * cos(a)).toFloat() * k * if (waxing) 1f else -1f
            path.lineTo(c + px, c + (r * sin(a)).toFloat())
        }
        path.close()
        p.color = 0xFFF3EEDF.toInt()
        cv.drawPath(path, p)
    }
}
