package com.tuestudio.constelia.ui

/**
 * Mapa de viaje estelar (v1.0.0).
 *
 * Cada cielo resuelto enciende UNA estrella real del firmamento, siguiendo una
 * ruta: Cruz del Sur, Casiopea, Lira, Orión y luego siempre la constelación vecina
 * más cercana, hasta las 88 oficiales (767 estrellas). Dentro de cada figura se
 * enciende primero la estrella más brillante y después las que están unidas por
 * una línea a una ya encendida, para que la figura se vaya dibujando sola.
 *
 * Las estrellas encendidas salen de los cielos resueltos ([AppData.totalSolved]),
 * así que quien ya jugaba antes de esta versión encuentra su mapa avanzado.
 */
class MapConstellation(
    val index: Int,
    val cons: Constellation,
    /** Centro real en el cielo, en grados. */
    val ra: Float, val dec: Float,
    /** Tamaño angular aproximado (grados). */
    val sizeDeg: Float,
    /** Orden de encendido: índices de [Constellation.points]. */
    val order: IntArray,
    /** Nombre propio de cada estrella (vacío si no tiene). */
    val starNames: List<String>,
    /** Estrellas encendidas en todo el mapa antes de llegar a esta figura. */
    val startAt: Int,
) {
    val size get() = order.size
    /** Cuántas de sus estrellas están encendidas con [lit] estrellas en todo el mapa. */
    fun litOf(lit: Int): Int = (lit - startAt).coerceIn(0, size)
    /** Rango (en el orden de encendido) de cada punto: el punto p se enciende con la estrella startAt + rank[p] + 1. */
    val rank: IntArray by lazy { IntArray(size).also { r -> order.forEachIndexed { k, p -> r[p] = k } } }
    fun starLabel(k: Int): String = starNames.getOrNull(order[k]).orEmpty()
}

/** Estrella encendida por un cielo concreto. */
class LitStar(val map: MapConstellation, val k: Int) {
    val name get() = map.starLabel(k)
    val completes get() = k == map.size - 1
}

/** Estrella real de fondo: ascensión recta, declinación (grados) y magnitud. */
class BgStar(val ra: Float, val dec: Float, val mag: Float)

object StarMap {
    val list: List<MapConstellation> by lazy {
        var acc = 0
        SkyMapData.cons.mapIndexedNotNull { i, a ->
            val c = Constellations.byKey(a[0]) ?: return@mapIndexedNotNull null
            val (ra, dec, sz) = a[1].split(',').map { it.toFloat() }
            val order = a[2].split(';').map { it.toInt() }.toIntArray()
            if (order.size != c.points.size) return@mapIndexedNotNull null // datos desalineados: se omite
            MapConstellation(i, c, ra, dec, sz, order, a[3].split('|'), acc).also { acc += order.size }
        }
    }

    val total: Int by lazy { list.sumOf { it.size } }

    val background: List<BgStar> by lazy {
        SkyMapData.background.flatMap { chunk ->
            chunk.split(';').map { s -> s.split(',').let { BgStar(it[0].toFloat(), it[1].toFloat(), it[2].toFloat()) } }
        }
    }

    /** Constelación en curso (o la última, si el mapa está completo). */
    fun current(lit: Int): MapConstellation =
        list.firstOrNull { lit < it.startAt + it.size } ?: list.last()

    /** La estrella número [n] del viaje (1 = la primera). null si n está fuera del mapa. */
    fun star(n: Int): LitStar? {
        if (n < 1 || n > total) return null
        val m = list.last { it.startAt < n }
        return LitStar(m, n - 1 - m.startAt)
    }

    /** Las figuras ya completas, de la más reciente a la más antigua: son las que cobraron vida. */
    fun awake(lit: Int): List<Constellation> = list.filter { it.litOf(lit) == it.size }.asReversed().map { it.cons }

    /** Figuras que se completaron entre la estrella [from] (ya vista) y la [to]. */
    fun completedBetween(from: Int, to: Int): List<Constellation> = list.filter { it.startAt + it.size in (from + 1)..to }.map { it.cons }

    fun completed(lit: Int): Int = list.count { it.litOf(lit) == it.size }
}
