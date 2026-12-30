package com.tuestudio.constelia.core

import com.tuestudio.constelia.notify.Notice
import com.tuestudio.constelia.notify.NoticeClock
import com.tuestudio.constelia.notify.NoticeContext
import com.tuestudio.constelia.notify.Notices
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

/** v1.9.0: horarios y textos de los avisos temáticos. */
class NoticesTest {
    private val sv = TimeZone.getTimeZone("America/El_Salvador")
    private val hour = 3_600_000L

    @After fun reset() { I18n.lang = I18n.ES }

    private fun at(key: Int, minute: Int, zone: TimeZone = sv): Long = Calendar.getInstance(zone).apply {
        clear(); set(key / 10000, key / 100 % 100 - 1, key % 100, minute / 60, minute % 60)
    }.timeInMillis

    private fun ctx(now: Long, slot: Int, daily: Boolean = true) = NoticeContext(
        now = now, zone = sv, slot = slot, playerName = "Luna", totalSolved = 30, mapLit = 30, dailySolved = daily,
        hourText = { t, z -> "%02d:00".format(Calendar.getInstance(z).apply { timeInMillis = t }.get(Calendar.HOUR_OF_DAY)) },
    )

    /** Android puede entregar la alarma justo al final de su margen: aun así debe caer dentro de la franja. */
    @Test fun lateAlarmStillFitsItsSlot() {
        for (seed in 0L until 300L) for (day in 20270101..20270131) {
            val p = NoticeClock.plan(day, seed)
            for (s in 0..2) assertEquals(s, NoticeClock.slotAt(p[s] + NoticeClock.WINDOW_MIN))
        }
    }

    /** Las tres franjas y las 4 horas, para muchos teléfonos y días, incluso si la alarma se retrasa. */
    @Test fun planRespectsWindowsAndGaps() {
        val seen = Array(3) { HashSet<Int>() }
        for (seed in 0L until 300L) for (day in 20270101..20270131) {
            val p = NoticeClock.plan(day, seed)
            for (s in 0..2) {
                assertTrue(p[s] >= NoticeClock.START[s])
                assertTrue(p[s] + NoticeClock.WINDOW_MIN <= NoticeClock.END[s])
                seen[s] += p[s]
            }
            assertTrue(p[1] - (p[0] + NoticeClock.WINDOW_MIN) >= 240)
            assertTrue(p[2] - (p[1] + NoticeClock.WINDOW_MIN) >= 240)
        }
        for (s in 0..2) assertTrue("franja $s poco aleatoria: ${seen[s].size}", seen[s].size > 120)
    }

    /** Un año encadenando alarmas con retrasos al azar: 4 h entre avisos, en su franja y máximo 3 al día. */
    @Test fun chainOfAlarmsForAYear() {
        for (zoneId in listOf("America/El_Salvador", "Europe/Madrid", "Australia/Sydney")) {
            val zone = TimeZone.getTimeZone(zoneId)
            val r = Random(5)
            var now = at(20270101, 0, zone); var shown = 0L; var token = 0
            val perDay = HashMap<Int, Int>()
            val end = now + 365 * 24 * hour
            while (true) {
                val next = NoticeClock.next(now, 77L, shown, token, zone)
                assertTrue(next > now)
                if (next > end) break
                now = next + r.nextLong(NoticeClock.WINDOW_MIN * 60_000L)
                val c = Calendar.getInstance(zone).apply { timeInMillis = now }
                val slot = NoticeClock.slotAt(NoticeClock.minuteOf(c))
                assertTrue("fuera de franja", slot >= 0)
                assertTrue("menos de 4 h", shown == 0L || now - shown >= 4 * hour)
                shown = now; token = NoticeClock.token(NoticeClock.dayKey(c), slot)
                perDay.merge(NoticeClock.dayKey(c), 1, Int::plus)
            }
            assertTrue(perDay.values.all { it <= 3 })
            assertTrue(zoneId, perDay.values.count { it == 3 } >= 363)
        }
    }

    @Test fun lateNoticePushesTheNextOne() {
        val day = 20270310
        val seed = (0L..5000L).first { NoticeClock.plan(day, it)[1] < 13 * 60 }
        val late = at(day, 10 * 60 + 55)
        val next = NoticeClock.next(late, seed, late, NoticeClock.token(day, 0), sv)
        assertEquals(late + 4 * hour, next)
    }

    /** 1095 avisos de un año: ningún texto se repite y ninguno queda con huecos, en los 4 idiomas. */
    @Test fun aYearWithoutRepeats() {
        for (lang in I18n.supported) {
            I18n.lang = lang
            val r = Random(11)
            val history = ArrayList<String>(); val texts = HashSet<String>()
            val c = Calendar.getInstance(sv).apply { timeInMillis = at(20270101, 0) }
            for (d in 0 until 365) {
                val key = NoticeClock.dayKey(c)
                for ((slot, minute) in NoticeClock.plan(key, 3L).withIndex()) {
                    val n: Notice = Notices.pick(ctx(at(key, minute), slot), history, r)
                    val where = "$lang $key/$slot ${n.id}: ${n.title} / ${n.text}"
                    assertTrue("repetido: $where", texts.add(n.title + n.text))
                    assertFalse("hueco: $where", (n.title + n.text).contains(Regex("[{}|]")))
                    assertTrue(where, n.title.isNotBlank() && n.text.length in 10..330)
                    history += n.id
                }
                c.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
    }

    @Test fun specialDaysComeFirst() {
        fun id(key: Int, slot: Int) = Notices.pick(ctx(at(key, NoticeClock.START[slot] + 30), slot), emptyList(), Random(1)).title
        assertTrue(id(20271224, 2).contains("árbol"))
        assertTrue(id(20270101, 0).contains("2027"))
        assertTrue(id(20270811, 1).startsWith("☄ Mañana"))
        assertTrue(id(20270812, 1).startsWith("☄ Hoy"))
    }

    /** Las ciudades solo salen cuando allá es de noche de verdad. */
    @Test fun citiesAreReallyDark() {
        val june = at(20270621, 14 * 60) // en Madrid son las 22:00 y en Tokio las 5 de la mañana
        assertTrue(Notices.sunAltitude(june, 40.4, -3.7) > -10)
        assertTrue(Notices.sunAltitude(at(20271221, 14 * 60), 40.4, -3.7) < -30)
        assertTrue(Notices.sunAltitude(at(20270320, 6 * 60), 13.7, -89.2) in -4.0..4.0) // amanecer en San Salvador
    }

    /** No se habla del Cielo del día a quien ya lo resolvió, ni de rachas que no existen. */
    @Test fun respectsPlayerProgress() {
        val r = Random(2)
        repeat(400) {
            val g = Notices.pick(ctx(at(20270303, 19 * 60), 2, daily = true), emptyList(), r).id.substringBefore(':')
            assertTrue(g, g !in setOf("daily", "streak", "away"))
        }
    }
}
