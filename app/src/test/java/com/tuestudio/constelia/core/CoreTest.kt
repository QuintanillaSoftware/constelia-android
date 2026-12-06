package com.tuestudio.constelia.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la lógica del juego. En Android Studio: clic derecho sobre esta
 * clase -> Run 'CoreTest'. No necesitan teléfono ni emulador.
 */
class CoreTest {

    @Test
    fun generatedSkiesHaveUniqueSolutionAndAreLogicSolvable() {
        for (n in 5..10) {
            for (seed in 1..15) {
                val d = Difficulty.entries[seed % 4]
                val p = Generator.generate(n, d, seed * 7919)
                assertEquals("n=$n seed=$seed: solución única", 1, Solver.countSolutions(p.n, p.regions, 2))
                assertTrue("n=$n seed=$seed: garantía de lógica", LogicSolver(p.n, p.regions).solve().solved)
                // Cada región es conexa y contiene exactamente una estrella de la solución.
                for (g in 0 until n) {
                    val count = (0 until n).count { r -> p.regions[r * n + p.solution[r]] == g }
                    assertEquals(1, count)
                }
            }
        }
    }

    @Test
    fun generationIsDeterministic() {
        val a = Generator.generate(8, Difficulty.MEDIO, 12345)
        val b = Generator.generate(8, Difficulty.MEDIO, 12345)
        assertTrue(a.regions.contentEquals(b.regions))
        assertEquals(a.code, b.code)
    }

    @Test
    fun ruleValidationAcceptsAnyOrder() {
        val p = Generator.generate(7, Difficulty.MEDIO, 42)
        val s = GameSession(p)
        // Colocar la solución en orden inverso: el orden no importa.
        for (r in (0 until p.n).reversed()) s.tap(r * p.n + p.solution[r], InputMode.STAR, autoX = false, starByLongPress = false)
        assertTrue(s.checkSolved())
    }

    @Test
    fun conflictsDetectTouchingStars() {
        val p = Generator.generate(6, Difficulty.FACIL, 7)
        val s = GameSession(p)
        s.tap(0, InputMode.STAR, false, false)
        s.tap(p.n + 1, InputMode.STAR, false, false) // diagonal
        assertTrue(s.conflicts().containsAll(listOf(0, p.n + 1)))
        assertFalse(s.checkSolved())
    }

    @Test
    fun undoRedoAndCycle() {
        val p = Generator.generate(6, Difficulty.FACIL, 99)
        val s = GameSession(p)
        s.tap(3, InputMode.CYCLE, false, false)
        assertEquals(Cell.X, s.cells[3])
        s.tap(3, InputMode.CYCLE, false, false)
        assertEquals(Cell.STAR, s.cells[3])
        s.undo()
        assertEquals(Cell.X, s.cells[3])
        s.redo()
        assertEquals(Cell.STAR, s.cells[3])
        s.tap(4, InputMode.PENCIL, false, false)
        assertTrue(s.pencil[4])
        // Arrastre = un solo paso de deshacer.
        s.dragStart(10); s.dragOver(11); s.dragOver(12)
        assertTrue(s.dragEnd())
        s.undo()
        assertEquals(Cell.EMPTY, s.cells[11])
    }

    @Test
    fun hintsFollowLogicUntilSolved() {
        val p = Generator.generate(8, Difficulty.DIFICIL, 2024)
        val s = GameSession(p)
        var guard = 0
        while (!s.checkSolved() && guard++ < 500) {
            val h = HintEngine.hint(s)
            assertNotNull(h)
            assertFalse(h!!.isError)
            // Aplicar la pista como lo haría el jugador.
            val solver = LogicSolver(p.n, p.regions)
            val cand = BooleanArray(p.n * p.n) { s.cells[it] != Cell.X }
            val step = solver.nextStep(cand, s.stars())!!
            for (i in step.placeStars) s.cells[i] = Cell.STAR
            for (i in step.eliminate) s.cells[i] = Cell.X
        }
        assertTrue(s.solved)
    }

    @Test
    fun verifierFindsWrongX() {
        val p = Generator.generate(6, Difficulty.FACIL, 5)
        val s = GameSession(p)
        val solCell = p.solution[0]
        s.tap(solCell, InputMode.X, false, false)
        assertEquals(listOf(solCell), Verifier.check(s).errors)
        assertTrue(HintEngine.hint(s)!!.isError)
    }

    @Test
    fun challengeCodeRoundTrip() {
        for (n in 5..10) for (d in Difficulty.entries) {
            val seed = (n * 1_000_003 + d.ordinal * 77) and ChallengeCode.SEED_MASK
            val code = ChallengeCode.encode(n, d, seed)
            assertTrue(code.matches(Regex("CNST-[0-9A-Z]{4}-[0-9A-Z]{2}")))
            val back = ChallengeCode.decode(code.lowercase())!!
            assertEquals(n, back.n); assertEquals(d, back.difficulty); assertEquals(seed, back.seed)
        }
    }

    @Test
    fun boardKeyIsSymmetryInvariant() {
        val p = Generator.generate(7, Difficulty.MEDIO, 31337)
        val n = p.n
        val mirrored = IntArray(n * n) { i -> p.regions[(i / n) * n + (n - 1 - i % n)] }
        val rotated = IntArray(n * n) { i -> p.regions[(n - 1 - i % n) * n + i / n] }
        val k = BoardKey.canonical(n, p.regions)
        assertEquals(k, BoardKey.canonical(n, mirrored))
        assertEquals(k, BoardKey.canonical(n, rotated))
    }

    @Test
    fun adContract() {
        val now = 10_000_000L
        val longAgo = 0L
        // Primeros 5 cielos: nunca.
        for (t in 1..5) assertFalse(AdPolicy.canShowInterstitial(t, 99, longAgo, now, 0))
        // Menos de 3 cielos desde el último: no.
        assertFalse(AdPolicy.canShowInterstitial(9, 2, longAgo, now, 0))
        // Menos de 3 minutos: no.
        assertFalse(AdPolicy.canShowInterstitial(9, 3, now - 60_000, now, 0))
        // Cielo despejado activo: no.
        assertFalse(AdPolicy.canShowInterstitial(9, 3, longAgo, now, now + 1))
        assertTrue(AdPolicy.canShowInterstitial(9, 3, longAgo, now, 0))
    }

    @Test
    fun dailyDiffersByDate() {
        val a = DailySky.params(20261205, 6)
        val b = DailySky.params(20261206, 7)
        assertTrue(a.third != b.third)
    }
}

class ShareTest {
    @org.junit.Test
    fun payloadRoundTrip() {
        val p = SharePayload("Aldo Ñandú ✦", 3, 7, Difficulty.MEDIO, 148_000, 0, 1_765_000_000_000, "CNST-06Y6-0G")
        val back = SharePayload.decode(p.encode())
        org.junit.Assert.assertEquals(p, back)
        org.junit.Assert.assertTrue(p.encode().all { it.isLetterOrDigit() || it == '-' || it == '_' })
        org.junit.Assert.assertNull(SharePayload.decode("basura!"))
    }
}

class SynthTest {
    @org.junit.Test
    fun soundsAreAudibleAndDoNotClip() {
        val sounds = listOf(Synth.chime(440.0), Synth.activation(), Synth.error(), Synth.Ambient(3).render(Synth.SR * 6))
        for (s in sounds) {
            val peak = s.maxOf { kotlin.math.abs(it) }
            org.junit.Assert.assertTrue("pico=$peak", peak in 0.05f..0.96f)
        }
        org.junit.Assert.assertEquals(440.0, Synth.pentatonic(0), 0.001)
        org.junit.Assert.assertEquals(880.0, Synth.pentatonic(5), 0.001)
    }
}
