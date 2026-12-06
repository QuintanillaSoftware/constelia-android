package com.tuestudio.constelia.core

/**
 * Reparte los 10 estilos (color + dibujo) entre las zonas del tablero para
 * que dos zonas VECINAS queden lo más distintas posible: primero las zonas con
 * más vecinos, y a cada una el estilo libre cuyo tono esté más lejos del de
 * sus vecinas ya pintadas.
 */
object RegionPalette {
    /** @param hues tono de cada estilo (0..360); negativo = gris, distinto de todos. */
    fun assign(n: Int, regions: IntArray, hues: FloatArray): IntArray {
        val count = (regions.maxOrNull() ?: -1) + 1
        val adj = Array(count) { HashSet<Int>() }
        for (i in regions.indices) {
            val r = i / n; val c = i % n
            for ((dr, dc) in listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
                val rr = r + dr; val cc = c + dc
                if (rr !in 0 until n || cc !in 0 until n) continue
                val a = regions[i]; val b = regions[rr * n + cc]
                if (a != b) { adj[a] += b; adj[b] += a }
            }
        }
        val style = IntArray(count) { -1 }
        val used = BooleanArray(hues.size)
        val order = (0 until count).sortedWith(compareByDescending<Int> { adj[it].size }.thenBy { it })
        for (g in order) {
            var best = -1; var bestScore = -1f
            for (k in hues.indices) {
                if (used[k] && count <= hues.size) continue
                val neigh = adj[g].filter { style[it] >= 0 }.map { style[it] }
                val score = if (neigh.isEmpty()) 180f else neigh.minOf { hueDistance(hues[k], hues[it]) }
                if (score > bestScore) { bestScore = score; best = k }
            }
            style[g] = best
            used[best] = true
        }
        return style
    }

    fun hueDistance(a: Float, b: Float): Float {
        if (a < 0 && b < 0) return 0f
        if (a < 0 || b < 0) return 120f // gris contra color: se distinguen bien
        val d = kotlin.math.abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }
}
