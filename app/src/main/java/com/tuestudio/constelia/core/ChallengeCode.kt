package com.tuestudio.constelia.core

/**
 * Código de reto "CNST-XXXX-XX" (sección 4, punto 5), sin servidor.
 * Empaqueta 30 bits: tamaño (3) + dificultad (2) + semilla (25), en base 32
 * de Crockford (sin letras confusas como O, I, L, U).
 */
object ChallengeCode {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    const val SEED_BITS = 25
    const val SEED_MASK = (1 shl SEED_BITS) - 1

    data class Decoded(val n: Int, val difficulty: Difficulty, val seed: Int)

    fun encode(n: Int, d: Difficulty, seed: Int): String {
        val v = ((n - 5).toLong() shl 27) or (d.ordinal.toLong() shl 25) or (seed and SEED_MASK).toLong()
        val sb = StringBuilder()
        for (i in 5 downTo 0) sb.append(ALPHABET[((v shr (i * 5)) and 31).toInt()])
        return "CNST-${sb.substring(0, 4)}-${sb.substring(4, 6)}"
    }

    fun decode(text: String): Decoded? {
        var t = text.trim().uppercase().replace("-", "").replace(" ", "")
        if (t.startsWith("CNST")) t = t.substring(4)
        if (t.length != 6) return null
        var v = 0L
        for (ch0 in t) {
            val ch = when (ch0) { 'O' -> '0'; 'I', 'L' -> '1'; else -> ch0 }
            val k = ALPHABET.indexOf(ch)
            if (k < 0) return null
            v = (v shl 5) or k.toLong()
        }
        val n = ((v shr 27) and 7).toInt() + 5
        val d = ((v shr 25) and 3).toInt()
        val seed = (v and SEED_MASK.toLong()).toInt()
        if (n !in 5..10) return null
        return Decoded(n, Difficulty.entries[d], seed)
    }
}

/** Parámetros del cielo del día a partir de la FECHA LOCAL del teléfono (ficha v2.2, punto 15). */
object DailySky {
    /** @param dateKey AAAAMMDD local. @param dayOfWeek 1 = lunes ... 7 = domingo. */
    fun params(dateKey: Int, dayOfWeek: Int): Triple<Int, Difficulty, Int> {
        var h = dateKey.toLong() * 0x9E3779B97F4A7C15uL.toLong()
        h = h xor (h ushr 29)
        val seed = (h and ChallengeCode.SEED_MASK.toLong()).toInt()
        val (n, d) = when (dayOfWeek) {
            1 -> 6 to Difficulty.FACIL
            2 -> 7 to Difficulty.MEDIO
            3 -> 7 to Difficulty.MEDIO
            4 -> 8 to Difficulty.MEDIO
            5 -> 8 to Difficulty.DIFICIL
            6 -> 9 to Difficulty.DIFICIL
            else -> 9 to Difficulty.EXPERTO
        }
        return Triple(n, d, seed)
    }
}

/**
 * Clave canónica de un tablero: la misma para el tablero girado o en espejo
 * (8 simetrías). Sirve para que ningún cielo se repita (ficha v2.2, punto 14).
 */
object BoardKey {
    fun canonical(n: Int, regions: IntArray): String {
        var best: String? = null
        for (t in 0 until 8) {
            val map = HashMap<Int, Int>()
            val sb = StringBuilder(n * n)
            for (r in 0 until n) for (c in 0 until n) {
                val (sr, sc) = transform(t, r, c, n)
                val g = regions[sr * n + sc]
                val label = map.getOrPut(g) { map.size }
                sb.append('a' + label)
            }
            val s = sb.toString()
            if (best == null || s < best) best = s
        }
        return "$n:$best"
    }

    private fun transform(t: Int, r: Int, c: Int, n: Int): Pair<Int, Int> {
        val m = n - 1
        return when (t) {
            0 -> r to c
            1 -> c to m - r
            2 -> m - r to m - c
            3 -> m - c to r
            4 -> r to m - c
            5 -> m - r to c
            6 -> c to r
            else -> m - c to m - r
        }
    }
}
