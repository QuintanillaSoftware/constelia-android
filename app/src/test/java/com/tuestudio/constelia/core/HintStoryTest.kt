package com.tuestudio.constelia.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.10: las pistas son escenas cortas y siempre llevan a una jugada correcta. */
class HintStoryTest {
    private fun apply(s: GameSession, h: HintEngine.Hint) = s.setAll(h.targets, when (h.act) {
        HintEngine.Act.STAR -> Cell.STAR
        HintEngine.Act.CROSS -> Cell.X
        HintEngine.Act.REMOVE -> Cell.EMPTY
    })

    @Test fun siguiendoSoloPistasSeResuelveCualquierCielo() {
        for (d in Difficulty.entries) for (seed in 1..6) {
            val n = 5 + seed % 4
            val s = GameSession(Generator.generate(n, d, seed))
            var guard = 0
            while (!s.checkSolved()) {
                val h = HintEngine.hint(s)
                assertNotNull("sin pista en $d $seed", h)
                assertFalse(h!!.isError)
                assertTrue("escenas", h.scenes.size in 1..3)
                assertTrue("avanza", apply(s, h))
                assertTrue("la pista se equivocó", Verifier.check(s).ok)
                assertTrue("no termina", ++guard < 200)
            }
        }
    }

    @Test fun lasFrasesSonCortasYSoloLaUltimaPideTocar() {
        for (seed in 1..40) {
            val s = GameSession(Generator.generate(5 + seed % 5, Difficulty.entries[seed % 4], seed))
            repeat(6) {
                val h = HintEngine.hint(s) ?: return@repeat
                for (e in h.scenes) { assertTrue(e.text, e.text.length <= 105); assertTrue(e.lit.isNotEmpty()) }
                assertTrue(h.scenes.dropLast(1).all { it.targets.isEmpty() })
                assertTrue(h.cell in h.targets)
                apply(s, h)
            }
        }
    }

    @Test fun enUnChoqueSenalaLaEstrellaMalaNoLaBuena() {
        for (seed in 1..30) {
            val p = Generator.generate(6, Difficulty.MEDIO, seed)
            val s = GameSession(p)
            s.cells[p.solution[0]] = Cell.STAR                       // buena
            val bad = (p.solution[0] + 2) % 6
            s.cells[bad] = Cell.STAR                                 // misma fila: mala
            val h = HintEngine.hint(s)!!
            assertEquals(HintEngine.Act.REMOVE, h.act)
            assertEquals(bad, h.cell)
        }
    }

    @Test fun marcarAlrededorEsUnSoloPasoDeDeshacer() {
        val s = GameSession(Generator.generate(7, Difficulty.MEDIO, 3))
        assertTrue(s.setAll(listOf(1, 2, 3), Cell.X))
        assertTrue(s.undo())
        assertTrue(s.cells.all { it == Cell.EMPTY })
    }
}
