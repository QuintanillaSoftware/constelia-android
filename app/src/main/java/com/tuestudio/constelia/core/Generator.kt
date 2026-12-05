package com.tuestudio.constelia.core

/**
 * Generador de cielos (sección 8.4):
 *  1. solución aleatoria válida (una estrella por fila y columna, sin tocarse);
 *  2. crecimiento de regiones alrededor de cada estrella;
 *  3. reparación hasta que la solución sea ÚNICA (solver exhaustivo);
 *  4. "Garantía de lógica": el solver humano debe terminarlo sin adivinar;
 *  5. la técnica más alta usada fija la dificultad real.
 *
 * Es determinista: el mismo código de reto produce el mismo cielo.
 */
object Generator {

    fun generate(n: Int, target: Difficulty, seed: Int, maxAttempts: Int = 400): Puzzle {
        require(n in 5..10) { "Tamaño fuera de rango: $n" }
        val code = ChallengeCode.encode(n, target, seed)
        val rng = Rng(seed.toLong() * 0x9E3779B1L + n * 1000L + target.ordinal)
        var best: Puzzle? = null
        var bestDistance = Int.MAX_VALUE
        var attempt = 0
        while (attempt < maxAttempts || best == null) {
            attempt++
            val sol = randomSolution(n, rng)
            val regions = growRegions(n, sol, rng)
            if (!makeUnique(n, sol, regions, rng)) continue
            val result = LogicSolver(n, regions).solve()
            if (!result.solved) continue
            val diff = Difficulty.fromTechnique(result.maxTechnique)
            val puzzle = Puzzle(n, regions, sol, code, diff, result.maxTechnique)
            if (diff == target) return puzzle
            // Si no se logra la dificultad exacta, nos quedamos con la más cercana
            // (preferimos quedarnos cortos antes que pasarnos).
            val distance = if (diff.ordinal < target.ordinal) (target.ordinal - diff.ordinal) * 2
            else (diff.ordinal - target.ordinal) * 2 + 1
            if (distance < bestDistance) { best = puzzle; bestDistance = distance }
            if (attempt > maxAttempts * 4) break
        }
        return best!!
    }

    /** Permutación aleatoria con estrellas que no se tocan entre filas vecinas. */
    fun randomSolution(n: Int, rng: Rng): IntArray {
        val sol = IntArray(n)
        val used = BooleanArray(n)
        fun rec(r: Int): Boolean {
            if (r == n) return true
            val order = IntArray(n) { it }; rng.shuffle(order)
            for (c in order) {
                if (used[c]) continue
                if (r > 0 && kotlin.math.abs(c - sol[r - 1]) <= 1) continue
                sol[r] = c; used[c] = true
                if (rec(r + 1)) return true
                used[c] = false
            }
            return false
        }
        check(rec(0))
        return sol
    }

    /** Hace crecer n regiones conectadas, una por cada estrella de la solución. */
    fun growRegions(n: Int, sol: IntArray, rng: Rng): IntArray {
        val regions = IntArray(n * n) { -1 }
        for (r in 0 until n) regions[r * n + sol[r]] = r
        var remaining = n * n - n
        val pairs = ArrayList<Long>()
        while (remaining > 0) {
            pairs.clear()
            for (i in 0 until n * n) {
                if (regions[i] != -1) continue
                for (j in neighbors4(n, i)) if (regions[j] != -1) pairs += (i.toLong() shl 32) or regions[j].toLong()
            }
            val p = pairs[rng.nextInt(pairs.size)]
            regions[(p ushr 32).toInt()] = (p and 0xffffffffL).toInt()
            remaining--
        }
        return regions
    }

    /**
     * Mientras exista otra solución, mueve una celda de esa otra solución a
     * una región vecina para romperla (sin tocar las estrellas de la solución
     * buscada y sin partir regiones).
     */
    private fun makeUnique(n: Int, sol: IntArray, regions: IntArray, rng: Rng): Boolean {
        repeat(80) {
            val sols = Solver.solutions(n, regions, 2)
            if (sols.size == 1) return true
            val alt = sols.first { !it.contentEquals(sol) }
            val moves = ArrayList<Pair<Int, Int>>()
            for (r in 0 until n) {
                if (alt[r] == sol[r]) continue
                val c = r * n + alt[r]
                val g = regions[c]
                if (!staysConnectedWithout(n, regions, g, c)) continue
                for (j in neighbors4(n, c)) {
                    val h = regions[j]
                    if (h != g && moves.none { it.first == c && it.second == h }) moves += c to h
                }
            }
            if (moves.isEmpty()) return false
            val (cell, newRegion) = moves[rng.nextInt(moves.size)]
            regions[cell] = newRegion
        }
        return Solver.countSolutions(n, regions, 2) == 1
    }

    private fun staysConnectedWithout(n: Int, regions: IntArray, g: Int, removed: Int): Boolean {
        val cells = regions.indices.filter { regions[it] == g && it != removed }
        if (cells.isEmpty()) return false
        val seen = HashSet<Int>()
        val stack = ArrayDeque<Int>(); stack += cells[0]; seen += cells[0]
        while (stack.isNotEmpty()) {
            val x = stack.removeLast()
            for (y in neighbors4(n, x)) if (y != removed && regions[y] == g && seen.add(y)) stack += y
        }
        return seen.size == cells.size
    }

    fun neighbors4(n: Int, i: Int): List<Int> {
        val r = i / n; val c = i % n
        val out = ArrayList<Int>(4)
        if (r > 0) out += i - n
        if (r < n - 1) out += i + n
        if (c > 0) out += i - 1
        if (c < n - 1) out += i + 1
        return out
    }
}
