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
 * Pistas graduales (ficha v2.2, punto 13). Nunca se muestran solas.
 * v1.8.0, en palabras sencillas (sin nombres de técnicas):
 *  nivel 1: la zona parpadea y se dice dónde mirar ([Hint.where]);
 *  nivel 2: por qué, explicado fácil ([Hint.explanation]);
 *  nivel 3: la casilla exacta late y se dice qué hacer ([Hint.action]).
 */
object HintEngine {
    class Hint(
        val focus: List<Int>,
        val cell: Int,
        val techniqueName: String,
        val explanation: String,
        val isError: Boolean,
        /** v1.8: dónde mirar, en palabras sencillas. */
        val where: String = "",
        /** v1.8: qué hacer exactamente en la casilla señalada. */
        val action: String = "",
    )

    private fun cellText(n: Int, i: Int) = tr("fila {0}, columna {1}", i / n + 1, i % n + 1)

    /**
     * Pista del rescate de la última estrella: si hay una marca equivocada la
     * señala primero (suele ser la razón de que la última "no quepa"); si las
     * demás estrellas están bien, dice exactamente dónde va la última y por qué.
     */
    fun lastStarHint(session: GameSession): Hint? {
        val p = session.puzzle
        val n = p.n
        val stars = (0 until n * n).filter { session.cells[it] == Cell.STAR }
        if (stars.size != n - 1 || !Verifier.check(session).ok) return hint(session)
        val r = (0 until n).firstOrNull { row -> stars.none { it / n == row } } ?: return hint(session)
        val c = (0 until n).firstOrNull { col -> stars.none { it % n == col } } ?: return hint(session)
        val cell = r * n + c
        if (!p.isSolutionCell(cell)) return hint(session)
        val focus = (0 until n * n).filter { it / n == r || it % n == c }
        return Hint(
            focus, cell, tr("La última estrella"),
            tr("Solo la fila {0} y la columna {1} siguen sin estrella, así que la última tiene que ir donde se cruzan: fila {2}, columna {3}. Además es la única zona de color que falta y no toca a ninguna otra estrella. ¡Ponla y enciende el cielo!", r + 1, c + 1, r + 1, c + 1),
            isError = false,
            where = tr("la fila {0} y la columna {1}", r + 1, c + 1),
            action = tr("⭐ Pon una estrella en la casilla que late ({0}).", cellText(n, cell)),
        )
    }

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
                zone, e, tr("Revisa una marca"),
                tr("La marca de la fila {0}, columna {1} no encaja con el resto del cielo. Quítala y sigue.", r + 1, c + 1),
                isError = true,
                where = tr("la fila {0} y la columna {1}", r + 1, c + 1),
                action = if (session.cells[e] == Cell.STAR) tr("✋ Quita la estrella de la casilla que late ({0}).", cellText(n, e))
                    else tr("✋ Quita la X de la casilla que late ({0}): ahí sí va una estrella.", cellText(n, e)),
            )
        }
        val solver = LogicSolver(n, p.regions)
        val stars = session.stars()
        val cand = BooleanArray(n * n) { session.cells[it] != Cell.X }
        val step = solver.nextStep(cand, stars)
        if (step != null) {
            val cell = step.placeStars.firstOrNull() ?: step.eliminate.first()
            val action = if (step.placeStars.isNotEmpty()) tr("⭐ Pon una estrella en la casilla que late ({0}).", cellText(n, cell))
                else if (step.eliminate.size > 1) tr("✖ Marca con X la casilla que late ({0}) y las demás que parpadean.", cellText(n, cell))
                else tr("✖ Marca con X la casilla que late ({0}): ahí no va estrella.", cellText(n, cell))
            return Hint(step.focus, cell, step.techniqueName, step.explanation, isError = false, where = step.where, action = action)
        }
        // Respaldo (no debería ocurrir en cielos generados): señalar una estrella que falta.
        val r = (0 until n).firstOrNull { row -> (0 until n).none { session.cells[row * n + it] == Cell.STAR } }
            ?: return null
        val cell = r * n + p.solution[r]
        return Hint(listOf(cell), cell, tr("Paso a paso"), tr("Prueba con una estrella aquí."), isError = false,
            where = cellText(n, cell), action = tr("⭐ Pon una estrella en la casilla que late ({0}).", cellText(n, cell)))
    }
}
