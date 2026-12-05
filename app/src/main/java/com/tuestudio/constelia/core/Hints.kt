package com.tuestudio.constelia.core

/**
 * "Verificar" sin gastar pista (sección 5.2): cuenta los errores y, con un
 * segundo toque, señala la celda. Como cada cielo tiene solución única
 * comprobada por el solver, una estrella fuera de la solución o una X sobre
 * ella son errores seguros.
 */
object Verifier {
    class Report(val errors: List<Int>) {
        val ok get() = errors.isEmpty()
    }

    fun check(session: GameSession): Report {
        val p = session.puzzle
        val errs = ArrayList<Int>()
        // Primero lo que rompe una regla visible.
        errs += session.conflicts()
        for (i in session.cells.indices) {
            val sol = p.isSolutionCell(i)
            if (session.cells[i] == Cell.STAR && !sol && i !in errs) errs += i
            if (session.cells[i] == Cell.X && sol) errs += i
        }
        return Report(errs)
    }
}

/**
 * Pistas graduales (ficha v2.2, punto 13). Nunca se muestran solas:
 *  nivel 1: "mira esta zona"; nivel 2: nombre de la técnica;
 *  nivel 3: la celda y la explicación completa.
 */
object HintEngine {
    class Hint(
        val focus: List<Int>,
        val cell: Int,
        val techniqueName: String,
        val explanation: String,
        val isError: Boolean,
    )

    fun hint(session: GameSession): Hint? {
        val p = session.puzzle
        val n = p.n
        // Si hay un error, la pista lo señala primero (sin castigo).
        val report = Verifier.check(session)
        if (!report.ok) {
            val e = report.errors.first()
            val r = e / n; val c = e % n
            val zone = (0 until n * n).filter { it / n == r || it % n == c }
            return Hint(
                zone, e, "Revisa una marca",
                "La marca de la fila ${r + 1}, columna ${c + 1} no encaja con el resto del cielo. Quítala y sigue.",
                isError = true,
            )
        }
        val solver = LogicSolver(n, p.regions)
        val stars = session.stars()
        val cand = BooleanArray(n * n) { session.cells[it] != Cell.X }
        val step = solver.nextStep(cand, stars)
        if (step != null) {
            val cell = step.placeStars.firstOrNull() ?: step.eliminate.first()
            return Hint(step.focus, cell, step.techniqueName, step.explanation, isError = false)
        }
        // Respaldo (no debería ocurrir en cielos generados): señalar una estrella que falta.
        val r = (0 until n).firstOrNull { row -> (0 until n).none { session.cells[row * n + it] == Cell.STAR } }
            ?: return null
        val cell = r * n + p.solution[r]
        return Hint(listOf(cell), cell, "Paso a paso", "Prueba con una estrella aquí.", isError = false)
    }
}
