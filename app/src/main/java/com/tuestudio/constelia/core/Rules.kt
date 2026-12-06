package com.tuestudio.constelia.core

/**
 * Reglas del juego (1 estrella): una estrella por fila, columna y región, y
 * las estrellas no pueden tocarse, ni en diagonal.
 *
 * IMPORTANTE (ficha v2.2, punto 12): el cielo se da por resuelto cuando
 * cumple las reglas. Nunca se compara contra una "respuesta guardada" y el
 * orden en que se colocaron las estrellas no importa.
 */
object Rules {

    /** Celdas con estrella que rompen una regla visible (se dibujan en coral). */
    fun conflicts(n: Int, regions: IntArray, stars: BooleanArray): Set<Int> {
        val bad = HashSet<Int>()
        val starCells = stars.indices.filter { stars[it] }
        for (a in starCells.indices) {
            for (b in a + 1 until starCells.size) {
                val i = starCells[a]; val j = starCells[b]
                val ri = i / n; val ci = i % n; val rj = j / n; val cj = j % n
                val sameRow = ri == rj
                val sameCol = ci == cj
                val sameRegion = regions[i] == regions[j]
                val touching = kotlin.math.abs(ri - rj) <= 1 && kotlin.math.abs(ci - cj) <= 1
                if (sameRow || sameCol || sameRegion || touching) {
                    bad += i; bad += j
                }
            }
        }
        return bad
    }

    /** ¿Poner una estrella en [cell] rompe una regla? (decide si suena error o campana) */
    fun placementBreaksRule(n: Int, regions: IntArray, stars: BooleanArray, cell: Int): Boolean =
        stars[cell] && cell in conflicts(n, regions, stars)

    /** ¿El tablero cumple todas las reglas? (validación por reglas) */
    fun isSolved(n: Int, regions: IntArray, stars: BooleanArray): Boolean {
        if (stars.count { it } != n) return false
        val rows = BooleanArray(n); val cols = BooleanArray(n); val regs = BooleanArray(n)
        for (i in stars.indices) {
            if (!stars[i]) continue
            val r = i / n; val c = i % n; val g = regions[i]
            if (rows[r] || cols[c] || regs[g]) return false
            rows[r] = true; cols[c] = true; regs[g] = true
        }
        return conflicts(n, regions, stars).isEmpty()
    }
}
