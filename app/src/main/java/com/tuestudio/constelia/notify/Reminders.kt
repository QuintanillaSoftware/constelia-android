package com.tuestudio.constelia.notify

import com.tuestudio.constelia.core.tr
import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.tuestudio.constelia.MainActivity
import com.tuestudio.constelia.R
import com.tuestudio.constelia.data.SaveStore
import java.util.Calendar

/**
 * Recordatorio diario opcional (v1.4.0).
 *
 * - Viene APAGADO: solo se activa desde Ajustes, y en Android 13+ pide permiso.
 * - Una sola notificación al día, a la hora que elige el jugador, y solo si
 *   ese día aún no resolvió el Cielo del día. Si ya jugó, no suena nada.
 * - Alarma inexacta (no gasta batería ni pide permisos especiales); se vuelve
 *   a programar sola cada día y después de reiniciar el teléfono.
 */
object Reminders {
    const val CHANNEL = "daily_sky"
    private const val REQ = 4207
    private const val NOTIF_ID = 4207

    private fun pending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQ, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Programa (o cancela) el próximo recordatorio. */
    fun schedule(context: Context, on: Boolean, hour: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context)
        am.cancel(pi)
        if (!on) return
        val c = Calendar.getInstance()
        val now = c.timeInMillis
        c.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23)); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= now + 60_000) c.add(Calendar.DAY_OF_YEAR, 1)
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.timeInMillis, pi) }
    }

    /** Vuelve a programar según lo guardado (al reiniciar o al actualizar la app). */
    fun reschedule(context: Context) {
        val s = SaveStore(context).load().settings
        schedule(context, s.reminder, s.reminderHour)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Cielo del día"), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = tr("Un aviso al día si aún no resolviste el Cielo del día.")
            },
        )
    }

    private fun todayKey(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
    }

    /** Muestra el aviso si hoy aún no se resolvió el Cielo del día. */
    fun fire(context: Context) {
        val data = SaveStore(context).load()
        if (!data.settings.reminder) return
        schedule(context, true, data.settings.reminderHour) // el de mañana
        if (todayKey() in data.dailySolved || !canNotify(context)) return
        ensureChannel(context)
        val ev = com.tuestudio.constelia.core.AstroEvents.today(todayKey())
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.let {
            it.get(Calendar.YEAR) * 10000 + (it.get(Calendar.MONTH) + 1) * 100 + it.get(Calendar.DAY_OF_MONTH)
        }
        val streak = if (data.lastDailySolved == yesterday) data.streak else 0
        val title = when {
            streak >= 2 -> tr("Tu racha de {0} días te espera ✦", streak)
            ev != null -> tr("{0} Hoy: {1}", ev.icon, ev.shownTitle)
            else -> tr("El Cielo del día ya está listo ✦")
        }
        val text = when {
            streak >= 2 -> tr("Resuelve el Cielo del día para que siga creciendo.")
            ev != null -> tr("Hay un cielo especial por el evento. ¿Lo encendemos?")
            else -> tr("Una constelación nueva te espera hoy.")
        }
        val open = PendingIntent.getActivity(
            context, REQ, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_DAILY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(context, CHANNEL) else android.app.Notification.Builder(context)
        val n = b.setSmallIcon(R.drawable.ic_stat_star)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setColor(0xFFF5C451.toInt())
            .build()
        runCatching { context.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, n) }
    }
}

/** Suena la alarma del recordatorio. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pr = goAsync()
        Thread {
            runCatching { Reminders.fire(context) }
            pr.finish()
        }.start()
    }
}

/** Al reiniciar el teléfono o actualizar la app, se vuelve a programar el recordatorio. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pr = goAsync()
        Thread {
            runCatching { Reminders.reschedule(context) }
            runCatching { com.tuestudio.constelia.widget.DailyWidget.refresh(context) }
            pr.finish()
        }.start()
    }
}
