package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr

/**
 * Catálogo de constelaciones (v0.6.0).
 *
 * - Las 88 constelaciones oficiales de la Unión Astronómica Internacional, con
 *   figuras dibujadas a partir de las posiciones REALES de sus estrellas
 *   (ver [SkyData], generado por tools/gen.py).
 * - Constelaciones de 9 culturas (azteca, egipcia, árabe, hindú, polinesia y
 *   nórdica) para los niveles especiales "Cielo ancestral". Cada una usa las
 *   estrellas reales con las que esa cultura las identificó.
 *
 * Coordenadas de 0 a 1, con el norte arriba y el este a la izquierda (como se
 * ve el cielo al mirarlo).
 */
class Constellation(
    val key: String,
    val name: String,
    val popular: String,
    val note: String,
    val points: List<Pair<Float, Float>>,
    val lines: List<Pair<Int, Int>>,
    /** null = constelación oficial (UAI); si no, id de la cultura. */
    val culture: String? = null,
) {
    /** v1.5: nombre, apodo y nota en el idioma del jugador (name sigue en español: se guarda en los récords). */
    val shownName: String get() = tr(name)
    val shownPopular: String get() = tr(popular)
    val shownNote: String get() = tr(note)
}

object Constellations {
    private fun pts(s: String) = s.split(';').map { p -> p.split(',').let { it[0].toFloat() to it[1].toFloat() } }
    private fun lns(s: String) = if (s.isEmpty()) emptyList() else s.split(';').map { p -> p.split(',').let { it[0].toInt() to it[1].toInt() } }

    /** Las 88 constelaciones oficiales. */
    val all: List<Constellation> by lazy {
        SkyData.iau.map { Constellation(it[0], it[1], it[2], it[3], pts(it[4]), lns(it[5])) }
    }

    /** Constelaciones de las culturas, por id de cultura. */
    val cultural: Map<String, List<Constellation>> by lazy {
        SkyData.cultures.map { Constellation(it[1], it[2], it[3], it[4], pts(it[5]), lns(it[6]), culture = it[0]) }
            .groupBy { it.culture!! }
    }

    private val byKeyMap: Map<String, Constellation> by lazy {
        (all + cultural.values.flatten()).associateBy { it.key }
    }

    fun byKey(key: String): Constellation? = byKeyMap[key]

    private fun hash(code: String) = code.hashCode() and 0x7fffffff

    /**
     * Constelación que se revela al resolver un cielo de [n] estrellas.
     * Se prefieren las que tienen al menos n estrellas (y no demasiadas más),
     * para que cada estrella del tablero vuele a una estrella de la figura.
     * Siempre la misma para el mismo código.
     */
    fun forPuzzle(code: String, n: Int, culture: String? = null): Constellation {
        // v1.10: de una cultura salen todas sus figuras, también las de dos o tres estrellas
        // (las que sobran del tablero se apagan al volar).
        cultural[culture]?.let { return it[hash(code) % it.size] }
        val pool = all
        val good = pool.filter { it.points.size in n..(n + 9) }
        val list = if (good.isNotEmpty()) good else pool.sortedByDescending { it.points.size }.take(3)
        return list[hash(code) % list.size]
    }
}
