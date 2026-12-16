package com.tuestudio.constelia.core

/**
 * Eventos astronómicos reales (v1.4.0): lluvias de meteoros, solsticios,
 * equinoccios y eclipses. En sus fechas la portada ofrece un cielo especial
 * (el mismo para todos ese día) que revela la constelación del evento.
 *
 * Fechas en día local AAAAMMDD. Las lluvias se repiten cada año en el pico
 * de su actividad; solsticios, equinoccios y eclipses van por año.
 */
object AstroEvents {

    class Event(
        /** Identificador estable, con el año: "geminidas-2026". */
        val id: String,
        val icon: String,
        val title: String,
        val blurb: String,
        /** Clave de la constelación que se revela (UAI). */
        val constellation: String,
        val startKey: Int,
        val endKey: Int,
    ) {
        fun isOn(dateKey: Int) = dateKey in startKey..endKey
        /** v1.5: título y explicación en el idioma del jugador. */
        val shownTitle: String get() = tr(title)
        val shownBlurb: String get() = tr(blurb)
    }

    private class Shower(val slug: String, val title: String, val cons: String, val month: Int, val day1: Int, val day2: Int, val blurb: String)

    private val showers = listOf(
        Shower("cuadrantidas", "Lluvia de Cuadrántidas", "Boo", 1, 3, 4,
            "Abren el año con hasta 100 meteoros por hora. Salen de cerca del Boyero."),
        Shower("liridas", "Lluvia de Líridas", "Lyr", 4, 21, 22,
            "Una de las lluvias más antiguas registradas: los chinos ya la anotaron hace 2700 años. Salen de la Lira."),
        Shower("eta-acuaridas", "Lluvia de Eta Acuáridas", "Aqr", 5, 5, 6,
            "Polvo del cometa Halley que cruza el cielo desde Acuario. Se ve mejor desde el sur."),
        Shower("perseidas", "Lluvia de Perseidas", "Per", 8, 12, 13,
            "Las \"lágrimas de San Lorenzo\": restos del cometa Swift-Tuttle que salen de Perseo."),
        Shower("orionidas", "Lluvia de Oriónidas", "Ori", 10, 20, 21,
            "Otra vez el cometa Halley: sus fragmentos entran rapidísimo desde Orión."),
        Shower("leonidas", "Lluvia de Leónidas", "Leo", 11, 17, 18,
            "Restos del cometa Tempel-Tuttle. En 1833 cayeron miles por hora desde Leo."),
        Shower("geminidas", "Lluvia de Gemínidas", "Gem", 12, 13, 14,
            "La lluvia más intensa del año: hasta 120 meteoros por hora, de colores, desde Géminis."),
    )

    /** Solsticios y equinoccios (fecha en América; se da un día de margen antes). */
    private val seasons = mapOf(
        2026 to intArrayOf(320, 621, 922, 1221),
        2027 to intArrayOf(320, 621, 923, 1221),
        2028 to intArrayOf(319, 620, 922, 1221),
        2029 to intArrayOf(320, 620, 922, 1221),
        2030 to intArrayOf(320, 621, 922, 1221),
    )

    private val seasonInfo = listOf(
        Triple("equinoccio-marzo", "Equinoccio de marzo", "Ari") to "El día y la noche duran casi lo mismo en todo el planeta. Empieza la primavera en el norte y el otoño en el sur.",
        Triple("solsticio-junio", "Solsticio de junio", "Cnc") to "El Sol llega a su punto más al norte: el día más largo del año en el norte y la noche más larga en el sur.",
        Triple("equinoccio-septiembre", "Equinoccio de septiembre", "Lib") to "Otra vez día y noche iguales. Empieza el otoño en el norte y la primavera en el sur.",
        Triple("solsticio-diciembre", "Solsticio de diciembre", "Cap") to "El Sol llega a su punto más al sur: la noche más larga del año en el norte y el día más largo en el sur.",
    )

    private class Eclipse(val key: Int, val slug: String, val title: String, val cons: String, val blurb: String)

    /** Eclipses de Sol totales o anulares y eclipses totales de Luna. */
    private val eclipses = listOf(
        Eclipse(20270206, "eclipse-anular-2027", "Eclipse anular de Sol", "Ori",
            "La Luna tapa el centro del Sol y deja un anillo de fuego. Se ve en Sudamérica y África."),
        Eclipse(20270802, "eclipse-total-2027", "Eclipse total de Sol", "Leo",
            "El eclipse total más largo del siglo en tierra: más de 6 minutos de noche en pleno día, de España a Egipto."),
        Eclipse(20280126, "eclipse-anular-2028", "Eclipse anular de Sol", "Cap",
            "Un anillo de fuego que cruza Sudamérica y llega hasta España y Portugal."),
        Eclipse(20280722, "eclipse-total-2028", "Eclipse total de Sol", "Cnc",
            "La sombra de la Luna atraviesa Australia y Nueva Zelanda."),
        Eclipse(20281231, "eclipse-luna-2028", "Eclipse total de Luna", "Gem",
            "La Luna se tiñe de rojo para despedir el año."),
        Eclipse(20290626, "eclipse-luna-2029", "Eclipse total de Luna", "Sgr",
            "Una Luna roja larguísima, visible en toda América."),
        Eclipse(20291220, "eclipse-luna-dic-2029", "Eclipse total de Luna", "Tau",
            "La Luna llena entra en la sombra de la Tierra y se vuelve cobriza."),
        Eclipse(20300601, "eclipse-anular-2030", "Eclipse anular de Sol", "Tau",
            "Un anillo de fuego sobre el norte de África, Europa y Asia."),
        Eclipse(20301125, "eclipse-total-2030", "Eclipse total de Sol", "Sco",
            "La noche cae en pleno día sobre el sur de África y Australia."),
    )

    private fun dayBefore(key: Int): Int {
        val c = java.util.Calendar.getInstance()
        c.clear(); c.set(key / 10000, (key / 100) % 100 - 1, key % 100)
        c.add(java.util.Calendar.DAY_OF_YEAR, -1)
        return c.get(java.util.Calendar.YEAR) * 10000 + (c.get(java.util.Calendar.MONTH) + 1) * 100 + c.get(java.util.Calendar.DAY_OF_MONTH)
    }

    /** Todos los eventos de un año. */
    fun ofYear(year: Int): List<Event> {
        val out = ArrayList<Event>()
        for (s in showers) {
            out += Event("${s.slug}-$year", "☄", s.title, s.blurb, s.cons,
                year * 10000 + s.month * 100 + s.day1, year * 10000 + s.month * 100 + s.day2)
        }
        seasons[year]?.forEachIndexed { k, md ->
            val (t, blurb) = seasonInfo[k]
            val key = year * 10000 + md
            out += Event("${t.first}-$year", if (t.first.startsWith("solsticio")) "☀" else "🌗", t.second, blurb, t.third, dayBefore(key), key)
        }
        for (e in eclipses) if (e.key / 10000 == year) {
            out += Event(e.slug, if (e.title.contains("Luna")) "🌕" else "🌑", e.title, e.blurb, e.cons, e.key, e.key)
        }
        return out.sortedBy { it.startKey }
    }

    /** Evento de hoy (el más especial si coinciden dos: eclipse > estación > lluvia). */
    fun today(dateKey: Int): Event? {
        val list = ofYear(dateKey / 10000).filter { it.isOn(dateKey) }
        return list.firstOrNull { it.id.startsWith("eclipse") }
            ?: list.firstOrNull { it.id.startsWith("solsticio") || it.id.startsWith("equinoccio") }
            ?: list.firstOrNull()
    }

    /** Próximo evento a partir de mañana (para anunciarlo en la portada). */
    fun next(dateKey: Int): Event? {
        val y = dateKey / 10000
        return (ofYear(y) + ofYear(y + 1)).firstOrNull { it.startKey > dateKey }
    }

    /** Un aviso de evento: el día en que suena y si es la víspera ("mañana") o el mismo día ("hoy"). */
    class Alert(val dayKey: Int, val event: Event, val eve: Boolean)

    /**
     * v1.8.2: próximos avisos de eventos a partir de [fromKey] (incluido): la víspera
     * de cada evento y su primer día. Solo los que caen en [fromKey] o después.
     */
    fun alertsFrom(fromKey: Int): List<Alert> {
        val y = fromKey / 10000
        return (ofYear(y) + ofYear(y + 1)).flatMap { e -> listOf(Alert(dayBefore(e.startKey), e, true), Alert(e.startKey, e, false)) }
            .filter { it.dayKey >= fromKey }
            .sortedWith(compareBy<Alert> { it.dayKey }.thenBy { if (it.eve) 1 else 0 })
            .distinctBy { it.dayKey }
    }

    fun byId(id: String): Event? {
        val year = id.takeLast(4).toIntOrNull() ?: return null
        return ofYear(year).firstOrNull { it.id == id }
    }

    /** Tamaño y semilla del cielo del evento: el mismo para todos. */
    fun params(e: Event, newbie: Boolean): Triple<Int, Difficulty, Int> {
        val seed = (e.id.hashCode() and 0x7fffffff) % ChallengeCode.SEED_MASK
        return if (newbie) Triple(6, Difficulty.FACIL, seed) else Triple(7, Difficulty.MEDIO, seed)
    }
}
