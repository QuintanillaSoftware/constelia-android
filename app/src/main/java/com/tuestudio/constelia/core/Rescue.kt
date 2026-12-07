package com.tuestudio.constelia.core

/**
 * "Rescate de la última estrella": cuando al jugador solo le falta una estrella
 * y lleva un buen rato sin avanzar, se le ofrece (una sola vez por cielo, sin
 * ventanas emergentes) ver un vídeo opcional para que le mostremos paso a paso
 * cómo resolverla. Respeta el contrato de anuncios: es voluntario, nunca
 * interrumpe, y si el vídeo falla la ayuda va por nuestra cuenta.
 */
object Rescue {
    /**
     * Cuánto tiempo (de juego) con solo una estrella por poner se considera
     * "atascado": crece con el tamaño del tablero y con la dificultad.
     *   5×5 Fácil 40 s · 6×6 Medio 75 s · 8×8 Difícil 2:20 · 10×10 Experto 3:45
     */
    fun stuckThresholdMs(n: Int, difficulty: Difficulty): Long {
        val base = 40 + 10 * (n - 5).coerceAtLeast(0)          // segundos
        val factor = when (difficulty) {
            Difficulty.FACIL -> 1.0
            Difficulty.MEDIO -> 1.5
            Difficulty.DIFICIL -> 2.0
            Difficulty.EXPERTO -> 2.5
        }
        return (base * factor * 1000).toLong()
    }

    /**
     * ¿Ofrecer el rescate ahora?
     * @param starsPlaced estrellas puestas; @param stuckMs tiempo de juego desde
     * que el número de estrellas dejó de cambiar.
     */
    fun shouldOffer(n: Int, difficulty: Difficulty, starsPlaced: Int, stuckMs: Long, alreadyOffered: Boolean, solved: Boolean): Boolean =
        !solved && !alreadyOffered && starsPlaced == n - 1 && stuckMs >= stuckThresholdMs(n, difficulty)
}
