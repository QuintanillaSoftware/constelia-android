package com.tuestudio.constelia.core

import kotlin.random.Random

/**
 * Reglas del cielo reactivo (v1.0.0).
 *
 * Una zona queda "cerrada" cuando tiene su única estrella, esa estrella no rompe
 * ninguna regla y TODAS las demás casillas de la zona están marcadas con X.
 * Al cerrar una zona cruza el tablero una estrella fugaz que se puede atrapar.
 * Desde la v1.10.0 también pasan solas cada pocos segundos de juego.
 * No se compara con la solución: así la estrella fugaz no delata nada.
 */
object SkyEvents {
    /** Máximo de estrellas fugaces EXTRA por cerrar zonas, en cada cielo. */
    const val MAX_SHOOTING_PER_SKY = 2

    /** v1.10.0: la primera pasa entre 5 y 8 s después de abrir el cielo. */
    fun firstPassMs(rnd: Random): Long = rnd.nextLong(5_000, 8_001)
    /** v1.10.0: después, una cada 10 a 16 s de juego (el reloj en pausa no cuenta). */
    fun nextPassMs(rnd: Random): Long = rnd.nextLong(10_000, 16_001)
    /** Pistas de estrella fugaz que se pueden guardar a la vez. */
    const val MAX_STAR_HINTS = 5 // v1.8: 5 (antes 3) para que quepan las de los cofres

    fun closedRegions(n: Int, regions: IntArray, cells: IntArray, conflicts: Set<Int>): Set<Int> {
        val stars = IntArray(n)
        val starCell = IntArray(n) { -1 }
        val open = BooleanArray(n)
        for (i in cells.indices) {
            val g = regions[i]
            when (cells[i]) {
                Cell.STAR -> { stars[g]++; starCell[g] = i }
                Cell.X -> {}
                else -> open[g] = true
            }
        }
        val out = HashSet<Int>()
        for (g in 0 until n) if (stars[g] == 1 && !open[g] && starCell[g] !in conflicts) out += g
        return out
    }

    fun closedRegions(s: GameSession): Set<Int> = closedRegions(s.n, s.puzzle.regions, s.cells, s.conflicts())
}

/**
 * v1.10.0: las estrellas fugaces despiertan «Verificar».
 *
 * Empieza dormido. Cada [STARS_PER_USE] estrellas atrapadas dan un uso. Lo
 * atrapado y los usos se guardan entre cielos: los tableros pequeños se
 * resuelven en segundos y ahí no daría tiempo de juntar cinco.
 */
object VerifyPower {
    const val STARS_PER_USE = 5
    /** Usos que se pueden guardar a la vez. */
    const val MAX_USES = 5

    /** @param gained esta estrella completó un uso. @param full ya no cabe ninguno más. */
    class State(val stars: Int, val uses: Int, val gained: Boolean = false, val full: Boolean = false)

    fun catchStar(stars: Int, uses: Int): State = when {
        uses >= MAX_USES -> State(0, MAX_USES, full = true)
        stars + 1 >= STARS_PER_USE -> State(0, uses + 1, gained = true)
        else -> State(stars + 1, uses)
    }
}
