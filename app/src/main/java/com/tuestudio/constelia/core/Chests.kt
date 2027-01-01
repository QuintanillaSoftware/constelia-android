package com.tuestudio.constelia.core

/**
 * Cofres estelares (v1.8.0). Puro y comprobable.
 *
 * Cada [SKIES_PER_CHEST] cielos resueltos se gana un cofre cerrado. Su tipo lo
 * da la dificultad más alta de esos cielos, y su contenido es fijo y se ve
 * ANTES de abrirlo (sin sorpresas ni azar). Se abre con un vídeo opcional
 * (gratis en los primeros 5 cielos); se guardan hasta [MAX_CHESTS] y nunca
 * caducan, así nadie se siente presionado a verlos ya.
 *
 *  | Cofre            | Se gana con…    | Contiene                               |
 *  |------------------|-----------------|----------------------------------------|
 *  | Cofre de polvo   | Fácil           | ☄1 pista                               |
 *  | Cofre de luna    | Medio           | ☄1 pista · ✦2 estrellas                |
 *  | Cofre de sol     | Difícil         | ☄2 pistas · ✦3 estrellas               |
 *  | Cofre de cometa  | Experto         | ☄2 pistas · ✦5 estrellas · 15 min sin anuncios |
 */
object Chests {
    const val SKIES_PER_CHEST = 3
    const val MAX_CHESTS = 3

    enum class Kind(val icon: String, val title: String, val hints: Int, val stars: Int, val clearSkyMin: Int) {
        POLVO("🧰", "Cofre de polvo de estrellas", 1, 0, 0),
        LUNA("🌙", "Cofre de luna", 1, 2, 0),
        SOL("☀", "Cofre de sol", 2, 3, 0),
        COMETA("☄", "Cofre de cometa", 2, 5, 15);

        val shownTitle: String get() = tr(title)

        companion object {
            fun of(d: Difficulty): Kind = entries[d.ordinal]
        }
    }

    /**
     * Avance hacia el próximo cofre tras resolver un cielo.
     * @param progress cielos ya contados para el próximo cofre (0..2).
     * @param bestDiff mejor dificultad (ordinal) de esos cielos (-1 si ninguno).
     * @return nuevo avance, nueva mejor dificultad y el cofre ganado (o null).
     */
    data class Step(val progress: Int, val bestDiff: Int, val won: Kind?)

    fun afterSolve(progress: Int, bestDiff: Int, d: Difficulty): Step {
        val best = maxOf(bestDiff, d.ordinal)
        val p = progress + 1
        return if (p >= SKIES_PER_CHEST) Step(0, -1, Kind.entries[best]) else Step(p, best, null)
    }

    /** Añade un cofre a los guardados (los más valiosos se quedan si ya hay [MAX_CHESTS]). */
    fun add(chests: List<Kind>, k: Kind): List<Kind> =
        (chests + k).sortedByDescending { it.ordinal }.take(MAX_CHESTS)
}

/**
 * Propuesta de subir de dificultad (v1.8.0). Si el jugador resuelve [FAST_IN_A_ROW]
 * cielos libres seguidos de la misma dificultad, sin pistas y por debajo del
 * tiempo de referencia, se le ofrece la dificultad de arriba (y se desbloquea al
 * aceptarla). Desde la v1.10.2 nunca cambia sola: lo decide el jugador.
 */
object AutoLevel {
    const val FAST_IN_A_ROW = 2

    /** Tiempo de referencia: 2,4 s por casilla, y 60 % más por cada nivel de dificultad. */
    fun parMs(n: Int, d: Difficulty): Long = (n * n * 2400L * (1.0 + 0.6 * d.ordinal)).toLong()

    fun isFast(n: Int, d: Difficulty, timeMs: Long, hints: Int): Boolean = hints == 0 && timeMs <= parMs(n, d)

    /**
     * Nueva racha rápida tras un cielo libre. Se reinicia si no fue rápido o si
     * cambió la dificultad.
     */
    fun nextStreak(streak: Int, streakDiff: Int, d: Difficulty, fast: Boolean): Int = when {
        !fast -> 0
        streakDiff == d.ordinal -> streak + 1
        else -> 1
    }

    /** Dificultad a la que se sube (null si aún no toca o ya es Experto). */
    fun promoteTo(streak: Int, d: Difficulty): Difficulty? =
        if (streak >= FAST_IN_A_ROW) Difficulty.entries.getOrNull(d.ordinal + 1) else null
}
