package com.tuestudio.constelia.widget

import com.tuestudio.constelia.core.tr
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tuestudio.constelia.MainActivity
import com.tuestudio.constelia.R
import com.tuestudio.constelia.core.AstroEvents
import com.tuestudio.constelia.core.DailySky
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.data.AppData
import com.tuestudio.constelia.data.SaveStore
import java.util.Calendar

/**
 * Widget "Cielo del día" para la pantalla de inicio (v1.4.0): fecha, tamaño,
 * si ya se resolvió, la racha y el evento astronómico del día. Tocarlo abre
 * directamente el Cielo del día. Sin internet y sin permisos.
 */
class DailyWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pr = goAsync()
        Thread {
            runCatching { refresh(context) }
            pr.finish()
        }.start()
    }

    companion object {
        private val months = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

        private fun key(c: Calendar) = c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)

        /** Redibuja todos los widgets puestos (si no hay ninguno, no hace nada). */
        fun refresh(context: Context, known: AppData? = null) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyWidget::class.java))
            if (ids.isEmpty()) return
            val data = known ?: SaveStore(context).load()
            val views = build(context, data)
            for (id in ids) manager.updateAppWidget(id, views)
        }

        private fun build(context: Context, d: AppData): RemoteViews {
            val c = Calendar.getInstance()
            val today = key(c)
            val dow = c.get(Calendar.DAY_OF_WEEK).let { if (it == Calendar.SUNDAY) 7 else it - 1 }
            val params = DailySky.params(today, dow)
            var n = params.first
            var diff = params.second
            val session = d.sessions["daily:$today"]
            if (session != null) { n = session.n; diff = session.puzzle.difficulty }
            else if (d.totalSolved < 3) { n = 6; diff = Difficulty.FACIL }
            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.let { key(it) }
            val done = today in d.dailySolved
            val streak = if (d.lastDailySolved == today || d.lastDailySolved == yesterday) d.streak else 0
            val inProgress = session != null && !session.solved

            val v = RemoteViews(context.packageName, R.layout.widget_daily)
            v.setTextViewText(R.id.widget_title, tr("✦ CIELO DEL DÍA"))
            v.setTextViewText(R.id.widget_date, "${c.get(Calendar.DAY_OF_MONTH)} ${tr(months[c.get(Calendar.MONTH)])} · ${n}×${n} ${diff.shown}")
            v.setTextViewText(
                R.id.widget_status,
                when {
                    done -> tr("✓ Resuelto · racha {0} ✦", streak)
                    inProgress -> tr("▶ Continuar")
                    streak > 0 -> tr("▶ Jugar · racha {0} ✦", streak)
                    else -> tr("▶ Jugar")
                },
            )
            val ev = AstroEvents.today(today)
            v.setTextViewText(
                R.id.widget_extra,
                ev?.let { "${it.icon} ${it.shownTitle}" } ?: if (done) tr("Vuelve mañana por otro cielo") else tr("Una constelación nueva te espera"),
            )
            val open = PendingIntent.getActivity(
                context, 7311,
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_DAILY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.widget_root, open)
            return v
        }
    }
}
