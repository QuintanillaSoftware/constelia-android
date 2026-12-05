package com.tuestudio.constelia.core

/**
 * Solver exhaustivo (backtracking por filas). Solo se usa para comprobar que
 * un cielo tiene solución única durante la generación.
 */
object Solver {

    /**
     * Devuelve hasta [limit] soluciones. Cada solución es la columna de la
     * estrella en cada fila.
     */
    fun solutions(n: Int, regions: IntArray, limit: Int = 2): List<IntArray> {
        val out = ArrayList<IntArray>()
        val cur = IntArray(n)
        fun rec(r: Int, colMask: Int, regMask: Int, prevCol: Int) {
            if (out.size >= limit) return
            if (r == n) { out += cur.copyOf(); return }
            for (c in 0 until n) {
                if (colMask and (1 shl c) != 0) continue
                if (prevCol >= 0 && kotlin.math.abs(c - prevCol) <= 1) continue
                val g = regions[r * n + c]
                if (regMask and (1 shl g) != 0) continue
                cur[r] = c
                rec(r + 1, colMask or (1 shl c), regMask or (1 shl g), c)
                if (out.size >= limit) return
            }
        }
        rec(0, 0, 0, -1)
        return out
    }

    fun countSolutions(n: Int, regions: IntArray, limit: Int = 2): Int = solutions(n, regions, limit).size
}
