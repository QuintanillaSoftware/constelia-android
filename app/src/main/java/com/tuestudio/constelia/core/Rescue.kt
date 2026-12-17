package com.tuestudio.constelia.core

/**
 * "Rescate de la última estrella" (v1.2.0, rehecho en v1.8.0): cuando al
 * jugador solo le falta una estrella y ya lleva al menos [WRONG_MOVES] toques
 * equivocados o [STUCK_MS] (2 minutos de juego) sin poder ponerla, se le
 * ofrece ayuda a cambio de un vídeo.
 *
 * v1.8.0: ya no se resuelve el cielo entero. Como las pistas de Añil, cada
 * vídeo arregla UNA estrella ([oneStarSteps]): si hay una mal puesta, la quita
 * y enciende la correcta de su fila; si no hay errores, enciende una de las
 * que faltan. Si aún no le sale, otro vídeo da otra estrella, y así hasta
 * completar el cielo.
 *
 * Todo aquí es puro y comprobable en el ordenador.
 */
object Rescue {
    /** Toques equivocados con solo una estrella por poner antes de ofrecer ayuda. */
    const val WRONG_MOVES = 5
    /** Tiempo de juego atascado en la última estrella antes de ofrecer ayuda. */
    const val STUCK_MS = 2 * 60 * 1000L

    /** ¿Estamos "en la última estrella"? (le falta una, o puso todas pero algo choca). */
    fun inLastStarPhase(n: Int, starsPlaced: Int, solved: Boolean): Boolean =
        !solved && starsPlaced >= n - 1

    /**
     * ¿Ofrecer terminar el cielo con un vídeo ahora?
     * @param wrongMoves toques equivocados desde que se llegó a la última estrella.
     * @param phaseMs tiempo de juego desde que se llegó a la última estrella.
     */
    fun shouldOffer(n: Int, starsPlaced: Int, wrongMoves: Int, phaseMs: Long, solved: Boolean): Boolean =
        inLastStarPhase(n, starsPlaced, solved) && (wrongMoves >= WRONG_MOVES || phaseMs >= STUCK_MS)

    /**
     * ¿Este toque alejó el tablero de la solución? Cuenta como equivocado si
     * puso una estrella donde no va, quitó una estrella bien puesta o tachó
     * con X la casilla donde sí va una estrella.
     */
    fun isWrongMove(p: Puzzle, before: IntArray, after: IntArray): Boolean {
        for (i in after.indices) {
            if (before[i] == after[i]) continue
            val sol = p.isSolutionCell(i)
            if (after[i] == Cell.STAR && !sol) return true
            if (before[i] == Cell.STAR && sol) return true
            if (after[i] == Cell.X && sol) return true
        }
        return false
    }

    /** Un movimiento del final automático: la casilla y lo que queda en ella. */
    data class Step(val cell: Int, val value: Int)

    /**
     * Movimientos para terminar el cielo como debió ser: primero se quitan las
     * estrellas mal puestas y luego se ponen las que faltan (la última, al final).
     */
    fun autoSteps(p: Puzzle, cells: IntArray): List<Step> {
        val out = ArrayList<Step>()
        for (i in cells.indices) if (cells[i] == Cell.STAR && !p.isSolutionCell(i)) out += Step(i, Cell.EMPTY)
        for (r in 0 until p.n) {
            val i = p.idx(r, p.solution[r])
            if (cells[i] != Cell.STAR) out += Step(i, Cell.STAR)
        }
        return out
    }

    /**
     * Movimientos para arreglar UNA estrella (v1.8.0):
     *  - Si hay alguna estrella mal puesta, se quita la primera y se enciende la
     *    estrella correcta de esa misma fila (si aún no está).
     *  - Si no hay errores, se enciende la estrella de la primera fila que no la tiene.
     * Devuelve una lista vacía si el cielo ya está completo.
     */
    fun oneStarSteps(p: Puzzle, cells: IntArray): List<Step> {
        val wrong = cells.indices.firstOrNull { cells[it] == Cell.STAR && !p.isSolutionCell(it) }
        val row = if (wrong != null) p.row(wrong)
            else (0 until p.n).firstOrNull { cells[p.idx(it, p.solution[it])] != Cell.STAR } ?: return emptyList()
        val out = ArrayList<Step>()
        if (wrong != null) out += Step(wrong, Cell.EMPTY)
        val good = p.idx(row, p.solution[row])
        if (cells[good] != Cell.STAR) out += Step(good, Cell.STAR)
        return out
    }
}
