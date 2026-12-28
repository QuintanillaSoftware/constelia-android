package com.tuestudio.constelia.notify

import com.tuestudio.constelia.core.AstroEvents
import com.tuestudio.constelia.core.I18n
import com.tuestudio.constelia.core.SkyClock
import com.tuestudio.constelia.core.tr
import com.tuestudio.constelia.ui.Constellations
import com.tuestudio.constelia.ui.SkyFacts
import com.tuestudio.constelia.ui.StarMap
import com.tuestudio.constelia.ui.starLine
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Avisos temáticos (v1.9.0): a qué hora suenan. Lógica pura, sin Android.
 *
 * Cada día hay hasta tres, a una hora al azar dentro de su franja y con al menos
 * 4 horas entre uno y otro: mañana (6 a 11), tarde (12 a 18) y noche (18 a 21).
 */
object NoticeClock {
    const val MIN_GAP_MIN = 4 * 60
    /** Android puede retrasar un poco la alarma: ese margen ya va descontado de cada franja. */
    const val WINDOW_MIN = 10
    /** El margen termina 5 minutos antes que la franja: Android suele entregar la alarma justo al final. */
    const val TAIL_MIN = 5
    const val SLOTS = 3
    val START = intArrayOf(6 * 60, 12 * 60, 18 * 60)
    val END = intArrayOf(11 * 60, 18 * 60, 21 * 60)

    /** Minutos del día en que toca cada aviso. El mismo día y la misma semilla dan siempre lo mismo. */
    fun plan(dayKey: Int, seed: Long): IntArray {
        val r = Random(seed * 1_000_003L + dayKey)
        val gap = MIN_GAP_MIN + WINDOW_MIN
        val lastNight = END[2] - WINDOW_MIN - TAIL_MIN
        val m = r.nextInt(START[0], END[0] - WINDOW_MIN - TAIL_MIN + 1)
        // La tarde no puede pasarse tanto que la noche se quede sin sus 4 horas.
        val a = r.nextInt(maxOf(START[1], m + gap), lastNight - gap + 1)
        val n = r.nextInt(maxOf(START[2], a + gap), lastNight + 1)
        return intArrayOf(m, a, n)
    }

    /** Franja a la que pertenece un minuto del día, o -1. */
    fun slotAt(minute: Int): Int = (0 until SLOTS).firstOrNull { minute >= START[it] && minute < END[it] } ?: -1

    fun dayKey(c: Calendar): Int = c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
    fun minuteOf(c: Calendar): Int = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)

    /** Identifica un aviso concreto: día y franja. */
    fun token(dayKey: Int, slot: Int): Int = dayKey * 10 + slot

    /**
     * Momento del próximo aviso después de [now]. Si el anterior ([lastShown]) llegó tarde,
     * este se corre para guardar las 4 horas; si ya no cabe en su franja, se salta.
     */
    fun next(now: Long, seed: Long, lastShown: Long, lastToken: Int, zone: TimeZone): Long {
        val shown = if (lastShown > now) 0L else lastShown // alguien atrasó el reloj
        for (d in 0..2) {
            val day = Calendar.getInstance(zone).apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, d) }
            val key = dayKey(day)
            val plan = plan(key, seed)
            for (s in 0 until SLOTS) {
                if (token(key, s) == lastToken) continue
                val at = maxOf(atMinute(day, plan[s]), shown + MIN_GAP_MIN * 60_000L)
                if (at > now && at <= atMinute(day, END[s] - WINDOW_MIN - TAIL_MIN)) return at
            }
        }
        return 0L
    }

    private fun atMinute(day: Calendar, minute: Int): Long = (day.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, minute / 60); set(Calendar.MINUTE, minute % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

/** Un aviso listo para mostrar. [id] es único por texto: sirve para no repetir. */
class Notice(
    val id: String,
    val title: String,
    val text: String,
    /** Constelación que se dibuja en el icono grande (null = la Luna o una al azar). */
    val constellation: String? = null,
    val moon: Boolean = false,
)

/** Lo que el aviso necesita saber del momento y del jugador. */
class NoticeContext(
    val now: Long,
    val zone: TimeZone,
    val slot: Int,
    val playerName: String = "",
    val totalSolved: Int = 0,
    /** Racha viva (0 si ya se rompió). */
    val streak: Int = 0,
    val dailySolved: Boolean = false,
    val mapLit: Int = 0,
    /** Último cielo resuelto (0 = ninguno). */
    val lastPlayedAt: Long = 0L,
    val eventsSolved: Set<String> = emptySet(),
    /** Hora en punto con el formato del teléfono ("23:00", "11:00 p. m."). */
    val hourText: (Long, TimeZone) -> String,
)

/**
 * Qué dice cada aviso. Reúne los textos que encajan con la fecha, la hora, la Luna, el cielo
 * de la temporada, las ciudades donde ya es de noche y el progreso del jugador, y elige uno
 * al azar que no haya salido antes.
 */
object Notices {
    private class Line(val key: List<String>, val texts: List<String>)
    private class Candidate(val group: String, val notice: Notice)

    /** Peso de cada grupo en el sorteo. "date" y "event" no entran: siempre van primero. */
    private val weights = mapOf(
        "slot" to 26, "city" to 20, "tonight" to 14, "story" to 12, "note" to 8, "star" to 6,
        "when" to 5, "tip" to 6, "riddle" to 7, "week" to 8, "moon" to 14, "streak" to 12, "daily" to 5, "map" to 8, "away" to 12, "name" to 4,
    )

    private val langIndex get() = I18n.supported.indexOf(I18n.lang).coerceAtLeast(0) // es, en, pt, fr

    private fun parse(block: String, keys: Int, texts: Int = 8): List<Line> = block.trim().lines().map { row ->
        val f = row.split('|')
        require(f.size == keys + texts) { "Aviso mal escrito: $row" }
        Line(f.take(keys), f.drop(keys))
    }

    private val slotLines by lazy { listOf(NoticeTexts.MORNING, NoticeTexts.AFTERNOON, NoticeTexts.NIGHT).map { parse(it, 1) } }
    private val weekLines by lazy { parse(NoticeTexts.WEEKDAY, 1) }
    private val moonLines by lazy { parse(NoticeTexts.MOON, 1) }
    private val dateLines by lazy { parse(NoticeTexts.DATES_1, 3) + parse(NoticeTexts.DATES_2, 3) }
    private val cities by lazy { parse(NoticePlaces.CITIES, 4) }
    private val cityLines by lazy { parse(NoticePlaces.CITY_NOTICES, 1) }
    private val tonightLines by lazy { parse(NoticePlaces.TONIGHT, 1) }
    private val laterLines by lazy { parse(NoticePlaces.LATER, 1) }
    private val noteLines by lazy { parse(NoticePlaces.NOTE, 1) }
    private val storyLines by lazy { parse(NoticePlaces.STORY, 1) }
    private val starLines by lazy { parse(NoticePlaces.STAR, 1) }
    private val starMoreLines by lazy { parse(NoticePlaces.STAR_MORE, 1) }
    private val whenLines by lazy { parse(NoticePlaces.WHEN, 1) }
    private val riddleLines by lazy { parse(NoticePlaces.RIDDLE, 1) }
    private val tipLines by lazy { parse(NoticePlaces.TIPS, 1) }
    private val eventLines by lazy { parse(NoticePlaces.EVENT, 1) }
    private val streakLines by lazy { parse(NoticePlaces.STREAK, 1) }
    private val dailyLines by lazy { parse(NoticePlaces.DAILY, 1) }
    private val mapLines by lazy { parse(NoticePlaces.MAP, 1) }
    private val awayLines by lazy { parse(NoticePlaces.AWAY, 1) }
    private val nameLines by lazy { parse(NoticePlaces.NAME, 1) }

    /** Mitos con escenas demasiado crudas para un aviso. Siguen en su ficha dentro del juego. */
    private val tooDark = setOf("azt-mamalhuaztli", "Per", "Sge", "Aql")

    private val months = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
        "agosto", "septiembre", "octubre", "noviembre", "diciembre")

    private fun fill(s: String, vars: Map<String, Any>): String {
        // Una sola pasada: lo que se inserta (un nombre de jugador, por ejemplo) no se vuelve a leer.
        return Regex("""\{(\w+)\}""").replace(s) { m -> vars[m.groupValues[1]]?.toString() ?: m.value }
    }

    private fun Line.notice(id: String, vars: Map<String, Any> = emptyMap(), constellation: String? = null, moon: Boolean = false): Notice {
        val k = langIndex * 2
        return Notice(id, fill(texts[k], vars), fill(texts[k + 1], vars).trim(), constellation, moon)
    }

    /**
     * Elige el aviso. [history] son los ids ya usados, del más viejo al más nuevo.
     * Nunca repite mientras quede alguno sin usar, y evita dos seguidos del mismo tipo.
     */
    fun pick(c: NoticeContext, history: List<String>, random: Random): Notice {
        val used = history.toHashSet()
        val special = special(c).filter { it.notice.id !in used }
        if (special.isNotEmpty()) return special.first().notice

        val all = everyday(c)
        val lastGroup = history.lastOrNull()?.substringBefore(':')
        val fresh = all.filter { it.notice.id !in used }
        if (fresh.isEmpty()) { // todos usados: el que lleva más tiempo sin salir
            return all.minBy { cand -> history.lastIndexOf(cand.notice.id) }.notice
        }
        val groups = fresh.groupBy { it.group }.let { g -> if (g.size > 1) g - setOfNotNull(lastGroup) else g }.toList()
        var ticket = random.nextInt(groups.sumOf { weights[it.first] ?: 1 })
        for ((name, list) in groups) {
            ticket -= weights[name] ?: 1
            if (ticket < 0) return list[random.nextInt(list.size)].notice
        }
        return fresh.first().notice
    }

    /** Lo que solo pasa hoy: fechas señaladas y eventos reales del cielo (y su víspera). */
    private fun special(c: NoticeContext): List<Candidate> {
        val cal = Calendar.getInstance(c.zone).apply { timeInMillis = c.now }
        val key = NoticeClock.dayKey(cal)
        val year = key / 10000
        val out = ArrayList<Candidate>()
        val slotLetter = "man"[c.slot].toString()
        val dates = dateLines.filter { it.key[0].toInt() == key % 10000 }
        // Primero lo que pide esta franja, luego lo que vale a cualquier hora.
        for (want in listOf(slotLetter, "-")) for (l in dates) if (l.key[1] == want) {
            val since = l.key[2].toInt()
            val n = dateLines.indexOf(l)
            out += Candidate("date", l.notice("date:$n:$year", mapOf("y" to year, "n" to year - since)))
        }
        AstroEvents.alertsFrom(key).filter { it.dayKey == key }.forEach { a ->
            if (!a.eve && a.event.id in c.eventsSolved) return@forEach
            val e = a.event
            out += Candidate("event", eventLines[if (a.eve) 0 else 1].notice(
                "event:${e.id}:${if (a.eve) "eve" else "day"}",
                mapOf("i" to e.icon, "c" to e.shownTitle, "k" to e.shownBlurb), e.constellation))
        }
        return out
    }

    private fun everyday(c: NoticeContext): List<Candidate> {
        val cal = Calendar.getInstance(c.zone).apply { timeInMillis = c.now }
        val month = cal.get(Calendar.MONTH)
        val dow = cal.get(Calendar.DAY_OF_WEEK).let { if (it == Calendar.SUNDAY) 7 else it - 1 }
        val out = ArrayList<Candidate>()
        fun add(group: String, id: String, line: Line, vars: Map<String, Any> = emptyMap(), cons: String? = null, moon: Boolean = false) {
            out += Candidate(group, line.notice("$group:$id", vars, cons, moon))
        }

        for (l in slotLines[c.slot]) add("slot", l.key[0], l)
        weekLines.first { it.key[0] == "$dow${"man"[c.slot]}" }.let { add("week", it.key[0], it) }
        for (l in tipLines) add("tip", l.key[0], l)
        moonKey(c)?.let { k -> for (l in moonLines) if (l.key[0].startsWith(k)) add("moon", l.key[0], l, moon = true) }

        for (city in cities) if (isNightIn(city, c)) {
            val zone = TimeZone.getTimeZone(city.key[1])
            val vars = mapOf("c" to city.texts[langIndex], "l" to city.texts[4 + langIndex], "h" to c.hourText(c.now, zone))
            for (l in cityLines) add("city", "${city.key[0]}:${l.key[0]}", l, vars)
        }

        for (cons in Constellations.all + Constellations.cultural.values.flatten()) {
            val facts = SkyFacts.of(cons.key)
            val vars = mapOf("c" to cons.shownName, "k" to cons.shownNote, "m" to tr(months[month]))
            for (l in noteLines) add("note", "${cons.key}:${l.key[0]}", l, vars, cons.key)
            // "Andromeda · la princesa encadenada": la segunda parte sirve de adivinanza.
            cons.shownPopular.substringAfter(" · ", "").takeIf { it.isNotBlank() }?.let { p ->
                for (l in riddleLines) add("riddle", "${cons.key}:${l.key[0]}", l, vars + mapOf("p" to p, "f" to cons.shownName.take(1)), cons.key)
            }
            if (facts == null) continue
            if (cons.key !in tooDark) for (l in storyLines) add("story", "${cons.key}:${l.key[0]}", l, mapOf("c" to cons.shownName, "k" to tr(facts.story)), cons.key)
            // Solo estrellas con nombre propio: "Rigel (Beta Orionis) · magnitud 0,1".
            if (cons.culture == null) facts.stars.forEachIndexed { k, s ->
                if (!s.contains(" (")) return@forEachIndexed
                val starVars = mapOf("s" to starLine(s).substringBefore(" ("), "c" to cons.shownName)
                for (l in if (k == 0) starLines else starMoreLines) add("star", "${cons.key}:$k:${l.key[0]}", l, starVars, cons.key)
            }
            for (l in whenLines) add("when", "${cons.key}:${l.key[0]}", l, mapOf("c" to cons.shownName, "k" to tr(facts.whenToSee), "w" to tr(facts.where)), cons.key)
            // De temporada y visible desde casi cualquier lugar: no sabemos dónde vive el jugador.
            val season = facts.whenToSee.contains("noches de ${months[month]},") && facts.where.contains("todo el mundo")
            if (season && c.slot == 2) for (l in tonightLines) add("tonight", "${cons.key}:${l.key[0]}", l, vars, cons.key)
            if (season && c.slot == 1) for (l in laterLines) add("tonight", "${cons.key}:${l.key[0]}", l, vars, cons.key)
        }

        if (!c.dailySolved) {
            for (l in dailyLines) add("daily", l.key[0], l)
            if (c.streak >= 2) for (l in streakLines) add("streak", "${l.key[0]}:${c.streak}", l, mapOf("n" to c.streak, "n1" to c.streak + 1))
        }
        if (c.mapLit in 1 until StarMap.total) {
            val m = StarMap.current(c.mapLit)
            val left = m.startAt + m.size - c.mapLit
            if (left >= 2) for (l in mapLines) add("map", "${l.key[0]}:${m.cons.key}:$left", l, mapOf("n" to left, "c" to m.cons.shownName), m.cons.key)
        }
        if (c.lastPlayedAt > 0) {
            val days = ((c.now - c.lastPlayedAt) / 86_400_000L).toInt()
            if (days >= 3) for (l in awayLines) add("away", "${l.key[0]}:$days", l, mapOf("n" to days))
        }
        if (c.playerName.isNotBlank()) for (l in nameLines) add("name", l.key[0], l, mapOf("u" to c.playerName.trim()))
        return out
    }

    /** Fase señalada de hoy: llena, nueva y creciente se cuentan de noche; la menguante, de mañana. */
    private fun moonKey(c: NoticeContext): String? {
        val p = SkyClock.moonPhase(c.now)
        val half = 0.5f / 29.53f // medio día a cada lado
        return when {
            c.slot == 2 && (p < half || p > 1 - half) -> "new"
            c.slot == 2 && p in 0.25f - half..0.25f + half -> "first"
            c.slot == 2 && p in 0.5f - half..0.5f + half -> "full"
            c.slot == 0 && p in 0.75f - half..0.75f + half -> "last"
            else -> null
        }
    }

    /** ¿Es de noche de verdad en esa ciudad, y a otra hora que aquí? */
    private fun isNightIn(city: Line, c: NoticeContext): Boolean {
        val zone = TimeZone.getTimeZone(city.key[1])
        if (zone.id != city.key[1]) return false // el teléfono no conoce esa zona
        val away = Math.floorMod(zone.getOffset(c.now) - c.zone.getOffset(c.now), 86_400_000)
        if (minOf(away, 86_400_000 - away) < 3 * 3_600_000) return false
        return sunAltitude(c.now, city.key[2].toDouble(), city.key[3].toDouble()) < -10.0
    }

    /** Altura aproximada del Sol en grados (basta con un grado de error para saber si es de noche). */
    fun sunAltitude(epochMs: Long, latDeg: Double, lonDeg: Double): Double {
        val rad = PI / 180
        val day = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = epochMs }.get(Calendar.DAY_OF_YEAR)
        val decl = -23.44 * cos(2 * PI * (day + 10) / 365.25) * rad
        val solarHour = Math.floorMod(epochMs, 86_400_000L) / 3_600_000.0 + lonDeg / 15
        val hourAngle = (solarHour - 12) * 15 * rad
        val lat = latDeg * rad
        return asin(sin(lat) * sin(decl) + cos(lat) * cos(decl) * cos(hourAngle)) / rad
    }
}
