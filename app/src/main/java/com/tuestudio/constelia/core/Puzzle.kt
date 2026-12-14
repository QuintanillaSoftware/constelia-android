package com.tuestudio.constelia.core

/** Dificultad del cielo, definida por la técnica lógica más alta que exige (sección 5.4). */
enum class Difficulty(val label: String, val maxTechnique: Int) {
    FACIL("Fácil", 2),
    MEDIO("Medio", 3),
    DIFICIL("Difícil", 4),
    EXPERTO("Experto", 5);

    /** v1.5: nombre en el idioma del jugador (label sigue en español: se guarda en los récords). */
    val shown: String get() = tr(label)

    companion object {
        fun fromTechnique(t: Int): Difficulty = entries.first { t <= it.maxTechnique }
    }
}

/**
 * Un cielo (tablero) ya generado.
 *
 * @param n tamaño (n x n), con n regiones.
 * @param regions región de cada celda, índice = fila * n + columna.
 * @param solution columna de la estrella en cada fila (solución única).
 * @param code código de reto con el que se puede volver a generar el mismo cielo.
 * @param difficulty dificultad real medida por el solver lógico.
 */
class Puzzle(
    val n: Int,
    val regions: IntArray,
    val solution: IntArray,
    val code: String,
    val difficulty: Difficulty,
    val maxTechnique: Int,
) {
    fun idx(r: Int, c: Int) = r * n + c
    fun row(i: Int) = i / n
    fun col(i: Int) = i % n
    fun isSolutionCell(i: Int) = solution[row(i)] == col(i)
}
