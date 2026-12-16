package com.tuestudio.constelia.core

/**
 * Recompensas por dificultad y tamaño de cuadrícula (v1.8.0). Todo puro y
 * comprobable en el ordenador.
 *
 * Qué se gana al resolver un cielo (cualquier modo):
 *  - Estrellas en el Mapa estelar (y con ellas, rango): Fácil 1, Medio 2,
 *    Difícil 3, Experto 4; +1 si la cuadrícula es de 8×8 o más.
 *  - Una pista guardada ☄ (máximo 5) al resolver Difícil o Experto sin pistas.
 *  - Desbloqueos del Cielo libre: la dificultad siguiente se abre al ganar un
 *    cielo de la anterior, y el tamaño siguiente al ganar uno del anterior.
 *
 *  | Tamaño       | Fácil | Medio | Difícil   | Experto   |
 *  |--------------|-------|-------|-----------|-----------|
 *  | 5×5 a 7×7    | ✦1    | ✦2    | ✦3 (+☄)   | ✦4 (+☄)   |
 *  | 8×8 a 10×10  | ✦2    | ✦3    | ✦4 (+☄)   | ✦5 (+☄)   |
 *  (☄ = solo si se resuelve sin pistas)
 */
object SkyRewards {
    const val MIN_SIZE = 5
    const val MAX_SIZE = 10
    /** Tamaños abiertos desde el principio. */
    const val OPEN_SIZE = 6
    /** Desde este tamaño se gana una estrella extra. */
    const val BIG_SIZE = 8

    /** Estrellas del mapa que enciende un cielo de este tamaño y dificultad. */
    fun mapStars(n: Int, d: Difficulty): Int = d.ordinal + 1 + if (n >= BIG_SIZE) 1 else 0

    /** ¿Este nivel da una pista guardada ☄ si se resuelve sin pistas? */
    fun givesHint(d: Difficulty): Boolean = d.ordinal >= Difficulty.DIFICIL.ordinal

    /** Pistas ☄ que se ganan con este cielo. */
    fun hintsEarned(d: Difficulty, hintsUsed: Int): Int = if (givesHint(d) && hintsUsed == 0) 1 else 0

    /** ¿Está abierto este tamaño en el Cielo libre? [maxSizeWon] = mayor tamaño ganado (0 si ninguno). */
    fun sizeUnlocked(n: Int, maxSizeWon: Int): Boolean = n <= maxOf(OPEN_SIZE, maxSizeWon + 1)

    /** ¿Está abierta esta dificultad? [maxDiffWon] = ordinal de la mayor ganada (-1 si ninguna). */
    fun diffUnlocked(d: Difficulty, maxDiffWon: Int): Boolean = d.ordinal <= maxDiffWon + 1

    /** Tamaño que hay que ganar para abrir [n] (null si ya está abierto desde el inicio). */
    fun sizeNeeded(n: Int): Int? = if (n <= OPEN_SIZE) null else n - 1

    /** Dificultad que hay que ganar para abrir [d] (null si está abierta desde el inicio). */
    fun diffNeeded(d: Difficulty): Difficulty? = if (d.ordinal == 0) null else Difficulty.entries[d.ordinal - 1]

    /** Lo que dejó un cielo resuelto, para la revelación. */
    class Earned(
        val stars: Int,
        val hints: Int,
        /** Tamaño recién abierto en el Cielo libre (null si ninguno). */
        val newSize: Int?,
        /** Dificultad recién abierta (null si ninguna). */
        val newDiff: Difficulty?,
    )

    /**
     * Calcula lo ganado y los desbloqueos nuevos.
     * @param maxSizeWon / [maxDiffWon] valores ANTES de este cielo.
     */
    fun earned(n: Int, d: Difficulty, hintsUsed: Int, maxSizeWon: Int, maxDiffWon: Int): Earned {
        val newMaxSize = maxOf(maxSizeWon, n)
        val newMaxDiff = maxOf(maxDiffWon, d.ordinal)
        val newSize = (n + 1).takeIf { it <= MAX_SIZE && !sizeUnlocked(it, maxSizeWon) && sizeUnlocked(it, newMaxSize) }
        val newDiff = Difficulty.entries.getOrNull(d.ordinal + 1)
            ?.takeIf { !diffUnlocked(it, maxDiffWon) && diffUnlocked(it, newMaxDiff) }
        return Earned(mapStars(n, d), hintsEarned(d, hintsUsed), newSize, newDiff)
    }
}
