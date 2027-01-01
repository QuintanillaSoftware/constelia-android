package com.tuestudio.constelia.core

/**
 * Tamaño y dificultad del Cielo libre (v1.10.2). Los elige el jugador y no
 * cambian hasta que él los cambie: valen para los cielos libres, para el nivel
 * especial que toca cada cuatro cielos y para volver a jugar un Cielo ancestral.
 */
object FreeChoice {
    /**
     * @param size, diff lo que eligió el jugador (0 y null si aún no ha elegido nada).
     * @param lastSize, lastDiff su último cielo libre, para quien viene de una versión anterior.
     */
    fun of(size: Int, diff: Difficulty?, lastSize: Int?, lastDiff: Difficulty?, newbie: Boolean, maxSizeWon: Int, maxDiffWon: Int): Pair<Int, Difficulty> {
        val sizes = SkyRewards.MIN_SIZE..SkyRewards.MAX_SIZE
        val n = size.takeIf { it in sizes } ?: lastSize?.takeIf { it in sizes } ?: if (newbie) 5 else 7
        val d = diff ?: lastDiff ?: if (newbie) Difficulty.FACIL else Difficulty.MEDIO
        // Nunca por encima de lo desbloqueado.
        return (n downTo SkyRewards.MIN_SIZE).first { SkyRewards.sizeUnlocked(it, maxSizeWon) } to
            Difficulty.entries.take(d.ordinal + 1).last { SkyRewards.diffUnlocked(it, maxDiffWon) }
    }
}
