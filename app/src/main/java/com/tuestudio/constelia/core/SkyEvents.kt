package com.tuestudio.constelia.core

/**
 * Reglas del cielo reactivo (v1.0.0).
 *
 * Una zona queda "cerrada" cuando tiene su única estrella, esa estrella no rompe
 * ninguna regla y TODAS las demás casillas de la zona están marcadas con X.
 * Al cerrar una zona cruza el tablero una estrella fugaz que se puede atrapar.
 * No se compara con la solución: así la estrella fugaz no delata nada.
 */
object SkyEvents {
    /** Máximo de estrellas fugaces por cielo. */
    const val MAX_SHOOTING_PER_SKY = 2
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
