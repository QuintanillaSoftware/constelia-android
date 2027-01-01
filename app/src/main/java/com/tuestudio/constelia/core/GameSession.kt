package com.tuestudio.constelia.core

enum class InputMode { CYCLE, STAR, X, PENCIL }

object Cell {
    const val EMPTY = 0
    const val X = 1
    const val STAR = 2
}

/**
 * Estado de una partida: celdas, notas de lápiz, deshacer/rehacer y tiempo.
 * No depende de Android, así que se puede probar en el ordenador.
 */
class GameSession(
    val puzzle: Puzzle,
    val cells: IntArray = IntArray(puzzle.n * puzzle.n),
    val pencil: BooleanArray = BooleanArray(puzzle.n * puzzle.n),
    var elapsedMs: Long = 0L,
    var hintsUsed: Int = 0,
    var solved: Boolean = false,
    val undoStack: ArrayDeque<String> = ArrayDeque(),
    val redoStack: ArrayDeque<String> = ArrayDeque(),
) {
    val n get() = puzzle.n

    // ---------- Instantáneas para deshacer ----------
    fun snapshot(): String {
        val sb = StringBuilder(n * n * 2)
        for (v in cells) sb.append('0' + v)
        for (p in pencil) sb.append(if (p) '1' else '0')
        return sb.toString()
    }

    fun restore(s: String) {
        for (i in cells.indices) cells[i] = s[i] - '0'
        for (i in pencil.indices) pencil[i] = s[cells.size + i] == '1'
    }

    private fun pushUndo() {
        undoStack.addLast(snapshot())
        while (undoStack.size > MAX_HISTORY) undoStack.removeFirst()
        redoStack.clear()
    }

    fun canUndo() = undoStack.isNotEmpty() && !solved
    fun canRedo() = redoStack.isNotEmpty() && !solved

    fun undo(): Boolean {
        if (!canUndo()) return false
        redoStack.addLast(snapshot())
        restore(undoStack.removeLast())
        return true
    }

    fun redo(): Boolean {
        if (!canRedo()) return false
        undoStack.addLast(snapshot())
        restore(redoStack.removeLast())
        return true
    }

    // ---------- Toques ----------
    /**
     * Un toque en la celda [i]. Devuelve true si algo cambió.
     * @param longPress si es pulsación larga (coloca estrella cuando el ajuste
     *   "estrella con pulsación larga" está activo).
     */
    fun tap(i: Int, mode: InputMode, autoX: Boolean, starByLongPress: Boolean, longPress: Boolean = false): Boolean {
        if (solved) return false
        val before = snapshot()
        when (mode) {
            InputMode.CYCLE -> {
                if (starByLongPress) {
                    if (longPress) setStarToggle(i, autoX)
                    else cells[i] = when (cells[i]) { Cell.EMPTY -> Cell.X; else -> Cell.EMPTY }
                } else if (longPress) {
                    setStarToggle(i, autoX)
                } else {
                    when (cells[i]) {
                        Cell.EMPTY -> cells[i] = Cell.X
                        Cell.X -> { cells[i] = Cell.STAR; pencil[i] = false; if (autoX) autoMark(i) }
                        else -> cells[i] = Cell.EMPTY
                    }
                }
            }
            InputMode.STAR -> setStarToggle(i, autoX)
            InputMode.X -> cells[i] = if (cells[i] == Cell.X) Cell.EMPTY else Cell.X
            InputMode.PENCIL -> if (cells[i] == Cell.EMPTY) pencil[i] = !pencil[i]
        }
        return commitIfChanged(before)
    }

    /** v1.10: pone el mismo valor en varias casillas (pistas). Cuenta como un solo paso de deshacer. */
    fun setAll(where: List<Int>, value: Int): Boolean {
        if (solved) return false
        val before = snapshot()
        for (i in where) { cells[i] = value; if (value != Cell.EMPTY) pencil[i] = false }
        return commitIfChanged(before)
    }

    private fun setStarToggle(i: Int, autoX: Boolean) {
        if (cells[i] == Cell.STAR) cells[i] = Cell.EMPTY
        else { cells[i] = Cell.STAR; pencil[i] = false; if (autoX) autoMark(i) }
    }

    /** Auto-X: marca X en las celdas vacías que la estrella "ve". */
    private fun autoMark(i: Int) {
        val r = i / n; val c = i % n; val g = puzzle.regions[i]
        for (j in cells.indices) {
            if (j == i || cells[j] != Cell.EMPTY) continue
            val rj = j / n; val cj = j % n
            if (rj == r || cj == c || puzzle.regions[j] == g ||
                (kotlin.math.abs(rj - r) <= 1 && kotlin.math.abs(cj - c) <= 1)
            ) cells[j] = Cell.X
        }
    }

    private fun commitIfChanged(before: String): Boolean {
        if (before == snapshot()) return false
        undoStack.addLast(before)
        while (undoStack.size > MAX_HISTORY) undoStack.removeFirst()
        redoStack.clear()
        return true
    }

    // ---------- Arrastrar para marcar X ----------
    private var dragBefore: String? = null
    private var dragSetsX = true

    /** Empieza un arrastre en [i]: si la celda tiene X, el arrastre borra X; si no, pone X. */
    fun dragStart(i: Int) {
        if (solved) return
        dragBefore = snapshot()
        dragSetsX = cells[i] != Cell.X
        dragOver(i)
    }

    fun dragOver(i: Int) {
        if (dragBefore == null) return
        if (dragSetsX && cells[i] == Cell.EMPTY) cells[i] = Cell.X
        else if (!dragSetsX && cells[i] == Cell.X) cells[i] = Cell.EMPTY
    }

    /** Todo el arrastre cuenta como un solo paso de deshacer. */
    fun dragEnd(): Boolean {
        val b = dragBefore ?: return false
        dragBefore = null
        return commitIfChanged(b)
    }

    fun clearAllX(): Boolean {
        if (solved) return false
        val before = snapshot()
        for (i in cells.indices) if (cells[i] == Cell.X) cells[i] = Cell.EMPTY
        return commitIfChanged(before)
    }

    fun clearPencil(): Boolean {
        if (solved) return false
        val before = snapshot()
        pencil.fill(false)
        return commitIfChanged(before)
    }

    fun reset(): Boolean {
        if (solved) return false
        val before = snapshot()
        cells.fill(Cell.EMPTY); pencil.fill(false)
        return commitIfChanged(before)
    }

    // ---------- Reglas ----------
    fun stars() = BooleanArray(cells.size) { cells[it] == Cell.STAR }
    fun conflicts(): Set<Int> = Rules.conflicts(n, puzzle.regions, stars())

    /** Validación por reglas: no se compara con la solución guardada. */
    fun checkSolved(): Boolean {
        if (!solved && Rules.isSolved(n, puzzle.regions, stars())) solved = true
        return solved
    }

    companion object { const val MAX_HISTORY = 300 }
}
