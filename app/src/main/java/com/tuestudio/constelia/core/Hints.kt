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
 * Pistas que se ven (v1.10.0). Nunca se muestran solas.
 *
 * Cada pista es un cuento corto de 2 o 3 escenas que se dibuja sobre el tablero:
 * Lucero, la estrella guía, vuela hasta donde hay que mirar, el resto se
 * oscurece, y al final es el jugador quien toca la casilla. Una idea por escena,
 * frases cortas y sin coordenadas ni nombres de técnicas: lo que hay que mirar
 * está iluminado, así lo entiende igual un niño que un adulto.
 */
object HintEngine {
    /** Lo que se hace en la última escena. */
    enum class Act { STAR, CROSS, REMOVE }

    /** Una escena: qué se dice y qué se ve en el tablero. */
    class Scene(
        val text: String,
        /** Casillas iluminadas; las demás se oscurecen. */
        val lit: List<Int>,
        /** Estrellas que lanzan luz. */
        val sources: List<Int> = emptyList(),
        /** Casillas a las que llega esa luz: ahí aparece una ✕ fantasma. */
        val crossed: List<Int> = emptyList(),
        /** Casillas donde todavía cabe la estrella: una estrella fantasma que late. */
        val maybe: List<Int> = emptyList(),
        /** Casillas que hay que tocar (solo en la última escena). */
        val targets: List<Int> = emptyList(),
    )

    class Hint(
        val focus: List<Int>,
        val cell: Int,
        val act: Act,
        val scenes: List<Scene>,
        /** Lo que se aprende: se dice al terminar, para la próxima vez. */
        val lesson: String,
        /** Dónde está la casilla, en palabras (para el lector de pantalla). */
        val spoken: String,
        /** Solo ordena el tablero: al terminar sigue otra pista sin costo. */
        val warmUp: Boolean = false,
    ) {
        val isError get() = act == Act.REMOVE
        val targets get() = scenes.last().targets
    }

    private fun cellText(n: Int, i: Int) = tr("fila {0}, columna {1}", i / n + 1, i % n + 1)
    private fun around(n: Int, i: Int) = (0 until n * n).filter { kotlin.math.abs(it / n - i / n) <= 1 && kotlin.math.abs(it % n - i % n) <= 1 }

    /** La frase que toca según sea fila, columna o zona (cada una completa: se traduce bien). */
    private fun pick(k: LogicSolver.Kind, row: String, col: String, zone: String) = when (k) {
        LogicSolver.Kind.ROW -> row
        LogicSolver.Kind.COL -> col
        LogicSolver.Kind.REGION -> zone
    }

    /**
     * Pista de la última estrella: si hay una marca equivocada la señala primero
     * (suele ser la razón de que la última "no quepa").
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
        val cross = (0 until n * n).filter { it / n == r || it % n == c }
        return Hint(
            cross, cell, Act.STAR,
            listOf(
                Scene(tr("¡Solo falta una estrella! Esta fila y esta columna siguen vacías."), cross),
                Scene(tr("Va justo donde se cruzan. Toca la casilla y enciende el cielo."), cross, targets = listOf(cell)),
            ),
            tr("Truco: la última va donde se cruzan la fila y la columna que faltan."), cellText(n, cell),
        )
    }

    fun hint(session: GameSession): Hint? {
        val p = session.puzzle
        val n = p.n
        // Si hay un error, la pista lo señala primero (sin castigo).
        val wrong = Verifier.check(session).errors.filter { (session.cells[it] == Cell.STAR) != p.isSolutionCell(it) }
        if (wrong.isNotEmpty()) return errorHint(session, wrong.firstOrNull { session.cells[it] == Cell.STAR } ?: wrong.first())
        if (session.cells.count { it == Cell.STAR } == n - 1) lastOne(session)?.let { return it }
        val solver = LogicSolver(n, p.regions)
        val stars = session.stars()
        val cand = BooleanArray(n * n) { session.cells[it] != Cell.X }
        // Las casillas que ya tapan las estrellas puestas, aunque el jugador no las haya marcado.
        val placed = (0 until n * n).filter { stars[it] }
        val shaded = placed.flatMap { solver.seen[it].toList() }.distinct().filter { cand[it] && !stars[it] }
        val eased = cand.copyOf().also { c -> shaded.forEach { c[it] = false } }
        val easy = solver.nextStep(eased, stars)
        if (easy != null && easy.technique == 2) return onlyPlace(n, solver, easy, cand, placed)
        if (shaded.isNotEmpty()) return starLight(n, solver, placed, shaded)
        val step = solver.nextStep(cand, stars)
        if (step != null) return when (step.technique) {
            2 -> onlyPlace(n, solver, step, cand, placed)
            5 -> blocker(n, solver, step, cand)
            else -> group(n, step, cand)
        }
        // Respaldo (no debería ocurrir en cielos generados): señalar una estrella que falta.
        val r = (0 until n).firstOrNull { row -> (0 until n).none { session.cells[row * n + it] == Cell.STAR } } ?: return null
        val cell = r * n + p.solution[r]
        return Hint(listOf(cell), cell, Act.STAR, listOf(Scene(tr("Aquí va una estrella. ¡Toca la casilla!"), around(n, cell), targets = listOf(cell))),
            tr("¡Bien! ✦"), cellText(n, cell))
    }

    private fun lastOne(s: GameSession): Hint? = if (Verifier.check(s).ok) lastStarHint(s) else null

    /** Una marca que no encaja: se señala con cariño y se quita con un toque. */
    private fun errorHint(s: GameSession, e: Int): Hint {
        val n = s.n
        val near = around(n, e)
        if (s.cells[e] != Cell.STAR) return Hint(near, e, Act.REMOVE,
            listOf(
                Scene(tr("Por aquí hay una ✕ que no encaja."), near),
                Scene(tr("Es esta. ¡Aquí sí cabe una estrella! Toca la ✕ para quitarla."), near, targets = listOf(e)),
            ), tr("Listo, esa casilla vuelve a estar libre."), cellText(n, e))
        // ¿Choca a la vista con otra estrella? Entonces se enseña el choque.
        val seen = LogicSolver(n, s.puzzle.regions).seen[e]
        val rivals = seen.filter { s.cells[it] == Cell.STAR }
        val first = if (rivals.isNotEmpty()) Scene(tr("¡Uy! Estas estrellas se estorban: no pueden compartir fila, columna ni zona, ni tocarse."), rivals + e, sources = rivals)
            else Scene(tr("Por aquí hay una estrella que no está en su lugar."), near)
        return Hint(near, e, Act.REMOVE, listOf(first, Scene(tr("Es esta. Tócala y la movemos después."), (rivals + e + near).distinct(), targets = listOf(e))),
            tr("Listo. Cuando algo no cuadra, quitar también es avanzar."), cellText(n, e))
    }

    /** Las estrellas puestas iluminan y dejan ✕ a su alrededor. */
    private fun starLight(n: Int, solver: LogicSolver, placed: List<Int>, shaded: List<Int>): Hint {
        val src = placed.filter { st -> solver.seen[st].any { it in shaded } }
        val lit = (src + shaded).distinct()
        return Hint(lit, shaded.first(), Act.CROSS,
            listOf(
                Scene(if (src.size == 1) tr("Mira esta estrella. Brilla tanto que no deja sitio a otras.") else tr("Mira tus estrellas. Brillan tanto que no dejan sitio a otras."), src),
                Scene(tr("Su luz llena su fila, su columna, su zona y las casillas que toca."), lit, sources = src, crossed = shaded),
                Scene(tr("Ahí no va ninguna más. Toca una y se marcan todas con ✕."), lit, sources = src, crossed = shaded, targets = shaded),
            ),
            tr("Truco: cada estrella apaga su fila, su columna, su zona y sus vecinas."),
            tr("{0} casillas alrededor de tus estrellas", shaded.size), warmUp = true)
    }

    /** En una fila, columna o zona solo queda una casilla. */
    private fun onlyPlace(n: Int, solver: LogicSolver, step: LogicSolver.Step, cand: BooleanArray, placed: List<Int>): Hint {
        val u = step.from.first()
        val cells = u.cells.toList()
        val cell = step.placeStars.first()
        // Una zona de una sola casilla no necesita cuento.
        if (cells.size == 1) return Hint(cells, cell, Act.STAR, listOf(
            Scene(tr("Esta zona es tan chiquita que tiene una sola casilla."), cells),
            Scene(tr("¡Su estrella va ahí! Toca la casilla y ponla."), cells, targets = cells),
        ), tr("Truco: busca primero las zonas más pequeñas."), cellText(n, cell))
        val others = cells - cell
        val src = placed.filter { st -> others.any { cand[it] && it in solver.seen[st] } }
        return Hint(cells, cell, Act.STAR,
            listOf(
                Scene(pick(u.kind, tr("Mira esta fila. Le falta su estrella."), tr("Mira esta columna. Le falta su estrella."), tr("Mira esta zona. Le falta su estrella.")), cells),
                Scene(if (src.isEmpty()) tr("Aquí no, aquí tampoco… Las ✕ ya están descartadas.") else tr("Aquí no, aquí tampoco… La luz de otras estrellas ya llega."),
                    (cells + src).distinct(), sources = src, crossed = others),
                Scene(tr("¡Solo queda un lugar! Tócalo y pon la estrella."), (cells + src).distinct(), sources = src, crossed = others, targets = listOf(cell)),
            ),
            pick(u.kind, tr("Truco: si a una fila le queda un solo lugar, ahí va la estrella."), tr("Truco: si a una columna le queda un solo lugar, ahí va la estrella."), tr("Truco: si a una zona le queda un solo lugar, ahí va la estrella.")),
            cellText(n, cell))
    }

    /** Unas zonas (o filas, o columnas) se quedan con todo un sitio: nadie más cabe. */
    private fun group(n: Int, step: LogicSolver.Step, cand: BooleanArray): Hint {
        val k = step.from.size
        val own = step.from.flatMap { it.cells.toList() }.distinct()
        val maybe = own.filter { cand[it] }
        val dest = step.into.flatMap { it.cells.toList() }.distinct()
        val a = step.from.first().kind; val b = step.into.first().kind
        val last = Scene(if (step.eliminate.size == 1) tr("Entonces aquí no cabe ninguna otra. Toca la casilla y márcala con ✕.") else tr("Entonces aquí no cabe ninguna otra. Toca una y se marcan todas con ✕."), (dest + maybe).distinct(), crossed = step.eliminate, maybe = maybe, targets = step.eliminate)
        val scenes = if (k == 1) listOf(
            Scene(pick(a, tr("Mira esta fila. Su estrella solo cabe donde brilla."), tr("Mira esta columna. Su estrella solo cabe donde brilla."), tr("Mira esta zona. Su estrella solo cabe donde brilla.")), own, maybe = maybe),
            Scene(pick(b, tr("¡Todo está en la misma fila! Esa fila ya tiene dueña."), tr("¡Todo está en la misma columna! Esa columna ya tiene dueña."), tr("¡Todo está en la misma zona! Esa zona ya tiene dueña.")), (dest + maybe).distinct(), maybe = maybe),
            last,
        ) else listOf(
            Scene(pick(a, tr("Mira estas {0} filas juntas. Sus estrellas solo caben donde brilla.", k), tr("Mira estas {0} columnas juntas. Sus estrellas solo caben donde brilla.", k), tr("Mira estas {0} zonas juntas. Sus estrellas solo caben donde brilla.", k)), own, maybe = maybe),
            Scene(pick(b, tr("Son {0} estrellas para {0} filas: se las reparten entre ellas.", k), tr("Son {0} estrellas para {0} columnas: se las reparten entre ellas.", k), tr("Son {0} estrellas para {0} zonas: se las reparten entre ellas.", k)), (dest + maybe).distinct(), maybe = maybe),
            last,
        )
        return Hint(step.focus, step.eliminate.first(), Act.CROSS, scenes,
            if (k == 1) tr("Truco: si todo cabe en un mismo lugar, ese lugar ya está ocupado.") else tr("Truco: si varias se reparten los mismos lugares, nadie más cabe ahí."),
            cellText(n, step.eliminate.first()))
    }

    /** ¿Y si la pusiéramos aquí? Dejaría a otra sin lugar. */
    private fun blocker(n: Int, solver: LogicSolver, step: LogicSolver.Step, cand: BooleanArray): Hint {
        val cell = step.eliminate.first()
        val u = step.from.first()
        val cells = u.cells.toList()
        val hit = cells.filter { cand[it] && it in solver.seen[cell] }
        return Hint(step.focus, cell, Act.CROSS,
            listOf(
                Scene(tr("Juguemos a probar: ¿y si ponemos una estrella aquí?"), around(n, cell), maybe = listOf(cell)),
                Scene(pick(u.kind, tr("¡Uy! Su luz taparía toda esta fila, y se quedaría sin estrella."), tr("¡Uy! Su luz taparía toda esta columna, y se quedaría sin estrella."), tr("¡Uy! Su luz taparía toda esta zona, y se quedaría sin estrella.")),
                    (cells + cell).distinct(), sources = listOf(cell), crossed = hit, maybe = listOf(cell)),
                Scene(tr("Entonces aquí no va. Tócala y márcala con ✕."), (cells + cell).distinct(), targets = listOf(cell)),
            ),
            tr("Truco: si una estrella deja a otra sin lugar, ahí no va."), cellText(n, cell))
    }
}
