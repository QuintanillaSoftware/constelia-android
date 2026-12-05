package com.tuestudio.constelia.core

/**
 * Solver "humano": resuelve solo con deducciones, sin adivinar.
 *
 * Técnicas (la más alta usada define la dificultad, sección 5.4):
 *  T1 Alrededor de una estrella: una estrella elimina su fila, columna,
 *     región y las 8 celdas vecinas.
 *  T2 Único lugar: una fila, columna o región con una sola celda posible.
 *  T3 Encierro simple: los candidatos de una región caen en una sola
 *     fila/columna (o al revés).
 *  T4 Grupos: k regiones cuyos candidatos caen en k filas/columnas (o al revés).
 *  T5 Celda que bloquea: una estrella en esa celda dejaría a otra fila,
 *     columna o región sin lugar.
 *
 * Un cielo se publica solo si este solver lo termina ("Garantía de lógica").
 * Las mismas deducciones alimentan las pistas graduales.
 */
class LogicSolver(val n: Int, val regions: IntArray) {

    enum class Kind { ROW, COL, REGION }

    class Unit(val kind: Kind, val index: Int, val cells: IntArray)

    class Step(
        val technique: Int,
        val techniqueName: String,
        val placeStars: List<Int>,
        val eliminate: List<Int>,
        /** Celdas de la zona en la que hay que mirar (pista nivel 1). */
        val focus: List<Int>,
        val explanation: String,
    )

    class Result(val solved: Boolean, val maxTechnique: Int, val steps: Int)

    val rows: List<Unit> = (0 until n).map { r -> Unit(Kind.ROW, r, IntArray(n) { r * n + it }) }
    val cols: List<Unit> = (0 until n).map { c -> Unit(Kind.COL, c, IntArray(n) { it * n + c }) }
    val regs: List<Unit> = (0 until n).map { g -> Unit(Kind.REGION, g, regions.indices.filter { regions[it] == g }.toIntArray()) }
    private val allUnits = rows + cols + regs

    /** Celdas que "ve" la celda i: misma fila, columna, región o vecina. */
    private val seen: Array<IntArray> = Array(n * n) { i ->
        val r = i / n; val c = i % n
        (0 until n * n).filter { j ->
            j != i && (j / n == r || j % n == c || regions[j] == regions[i] ||
                (kotlin.math.abs(j / n - r) <= 1 && kotlin.math.abs(j % n - c) <= 1))
        }.toIntArray()
    }

    fun unitName(u: Unit): String = when (u.kind) {
        Kind.ROW -> "la fila ${u.index + 1}"
        Kind.COL -> "la columna ${u.index + 1}"
        Kind.REGION -> "la zona ${RegionNames.name(u.index)}"
    }

    private fun hasStar(u: Unit, stars: BooleanArray) = u.cells.any { stars[it] }
    private fun cands(u: Unit, cand: BooleanArray, stars: BooleanArray) =
        u.cells.filter { cand[it] && !stars[it] }

    /** Resuelve desde cero. */
    fun solve(): Result {
        val cand = BooleanArray(n * n) { true }
        val stars = BooleanArray(n * n)
        var maxT = 0
        var steps = 0
        while (stars.count { it } < n) {
            val s = nextStep(cand, stars) ?: return Result(false, maxT, steps)
            apply(s, cand, stars)
            if (s.technique > maxT) maxT = s.technique
            steps++
            if (steps > 10_000) return Result(false, maxT, steps)
        }
        return Result(Rules.isSolved(n, regions, stars), maxT, steps)
    }

    fun apply(s: Step, cand: BooleanArray, stars: BooleanArray) {
        for (i in s.placeStars) { stars[i] = true; cand[i] = true }
        for (i in s.eliminate) cand[i] = false
    }

    /**
     * Siguiente deducción, de la técnica más sencilla a la más avanzada.
     * @param cand celdas donde todavía podría ir una estrella.
     * @param stars estrellas ya colocadas (se asumen correctas).
     * @return null si no se puede deducir nada (o el estado es contradictorio).
     */
    fun nextStep(cand: BooleanArray, stars: BooleanArray): Step? {
        // Estado contradictorio: una unidad sin estrella y sin candidatos.
        for (u in allUnits) if (!hasStar(u, stars) && cands(u, cand, stars).isEmpty()) return null

        // T1: alrededor de una estrella.
        for (i in 0 until n * n) {
            if (!stars[i]) continue
            val elim = seen[i].filter { cand[it] && !stars[it] }
            if (elim.isNotEmpty()) {
                return Step(
                    1, "Alrededor de una estrella", emptyList(), elim, seen[i].toList() + i,
                    "Ya hay una estrella en la fila ${i / n + 1}, columna ${i % n + 1}. " +
                        "Su fila, su columna y su zona ya tienen estrella, y ninguna estrella puede tocarla: " +
                        "en esas celdas no puede ir otra estrella (llevan X)."
                )
            }
        }

        // T2: único lugar.
        for (u in allUnits) {
            if (hasStar(u, stars)) continue
            val c = cands(u, cand, stars)
            if (c.size == 1) {
                return Step(
                    2, "Único lugar", c, emptyList(), u.cells.toList(),
                    "En ${unitName(u)} solo queda una celda posible: ahí va la estrella."
                )
            }
        }

        // T3 (k = 1) y T4 (k >= 2): encierros y grupos.
        val unsolvedRegs = regs.filter { !hasStar(it, stars) }
        val unsolvedRows = rows.filter { !hasStar(it, stars) }
        val unsolvedCols = cols.filter { !hasStar(it, stars) }
        val maxK = maxOf(1, unsolvedRegs.size - 1)
        for (k in 1..maxK) {
            confinement(unsolvedRegs, Kind.ROW, k, cand, stars)?.let { return it }
            confinement(unsolvedRegs, Kind.COL, k, cand, stars)?.let { return it }
            confinement(unsolvedRows, Kind.REGION, k, cand, stars)?.let { return it }
            confinement(unsolvedCols, Kind.REGION, k, cand, stars)?.let { return it }
        }

        // T5: celda que bloquea.
        for (i in 0 until n * n) {
            if (!cand[i] || stars[i]) continue
            val blocked = HashSet<Int>(); seen[i].forEach { blocked += it }
            for (u in allUnits) {
                if (hasStar(u, stars) || u.cells.contains(i)) continue
                val c = cands(u, cand, stars)
                if (c.isNotEmpty() && c.all { it in blocked }) {
                    return Step(
                        5, "Celda que bloquea", emptyList(), listOf(i), u.cells.toList() + i,
                        "Si pusieras una estrella en la fila ${i / n + 1}, columna ${i % n + 1}, " +
                            "${unitName(u)} se quedaría sin ningún lugar para su estrella. Esa celda lleva X."
                    )
                }
            }
        }
        return null
    }

    private fun targetIndex(kind: Kind, cell: Int) = when (kind) {
        Kind.ROW -> cell / n
        Kind.COL -> cell % n
        Kind.REGION -> regions[cell]
    }

    private fun targetUnit(kind: Kind, idx: Int) = when (kind) {
        Kind.ROW -> rows[idx]
        Kind.COL -> cols[idx]
        Kind.REGION -> regs[idx]
    }

    /**
     * Si k unidades del grupo A tienen todos sus candidatos dentro de k
     * unidades de tipo [target], esas k unidades de destino quedan
     * "reservadas": el resto de sus celdas lleva X.
     */
    private fun confinement(group: List<Unit>, target: Kind, k: Int, cand: BooleanArray, stars: BooleanArray): Step? {
        if (group.size <= k) return null
        val masks = group.map { u ->
            var m = 0
            for (c in cands(u, cand, stars)) m = m or (1 shl targetIndex(target, c))
            m
        }
        val chosen = IntArray(k)
        fun rec(start: Int, depth: Int, mask: Int): Step? {
            if (Integer.bitCount(mask) > k) return null
            if (depth == k) {
                if (Integer.bitCount(mask) != k) return null
                val inGroup = HashSet<Int>()
                for (d in 0 until k) group[chosen[d]].cells.forEach { inGroup += it }
                val elim = ArrayList<Int>()
                val focus = ArrayList<Int>()
                for (t in 0 until n) {
                    if (mask and (1 shl t) == 0) continue
                    val tu = targetUnit(target, t)
                    focus += tu.cells.toList()
                    for (c in tu.cells) if (cand[c] && !stars[c] && c !in inGroup) elim += c
                }
                if (elim.isEmpty()) return null
                focus += inGroup
                val srcNames = (0 until k).map { unitName(group[chosen[it]]) }
                val tgtNames = (0 until n).filter { mask and (1 shl it) != 0 }.map { unitName(targetUnit(target, it)) }
                val tech = if (k == 1) 3 else 4
                val name = if (k == 1) "Encierro" else "Grupo de $k"
                val expl = if (k == 1) {
                    "Todas las celdas posibles de ${srcNames[0]} están en ${tgtNames[0]}. " +
                        "Esa estrella saldrá de ahí, así que el resto de ${tgtNames[0]} lleva X."
                } else {
                    "Las celdas posibles de ${srcNames.joinToString(", ")} caen todas dentro de " +
                        "${tgtNames.joinToString(", ")}. Son $k estrellas para $k líneas o zonas, " +
                        "así que las demás celdas de esa zona llevan X."
                }
                return Step(tech, name, emptyList(), elim.distinct(), focus.distinct(), expl)
            }
            for (i in start until group.size) {
                chosen[depth] = i
                rec(i + 1, depth + 1, mask or masks[i])?.let { return it }
            }
            return null
        }
        return rec(0, 0, 0)
    }
}

/** Nombres de las regiones según su color (paleta Okabe-Ito, sección 7.2). */
object RegionNames {
    private val names = listOf(
        "dorada", "celeste", "verde", "naranja", "azul",
        "bermellón", "rosa", "gris", "violeta", "turquesa",
    )
    fun name(i: Int) = names.getOrElse(i) { "${i + 1}" }
}
