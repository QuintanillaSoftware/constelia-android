package com.tuestudio.constelia.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la v1.4.0: logros, rangos y eventos astronómicos. */
class ProgressTest {

    private fun input(
        total: Int = 0, solves: List<Achievements.Solve> = emptyList(), bestStreak: Int = 0,
        cultures: Int = 0, mapLit: Int = 0, shooting: Int = 0, events: Int = 0,
    ) = Achievements.Input(total, solves, bestStreak, 0, cultures, 6, 0, mapLit, 767, shooting, 0, events, 0)

    @Test fun ids_unicos() {
        val ids = Achievements.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(Achievements.all.size >= 30)
    }

    @Test fun jugador_nuevo_sin_logros() {
        assertTrue(Achievements.newlyDone(input(), emptySet()).isEmpty())
    }

    @Test fun primer_cielo_sin_pistas_y_rapido() {
        val s = Achievements.Solve(5, Difficulty.FACIL, 45_000, 0, "Cielo libre", 14)
        val got = Achievements.newlyDone(input(total = 1, solves = listOf(s)), emptySet()).map { it.id }
        assertTrue("first" in got); assertTrue("nohint1" in got); assertTrue("fast5" in got)
        assertFalse("size8" in got); assertFalse("night" in got)
        // Ya ganados no se repiten.
        assertTrue(Achievements.newlyDone(input(total = 1, solves = listOf(s)), got.toSet()).isEmpty())
    }

    @Test fun experto_perfecto_y_noctambulo() {
        val s = Achievements.Solve(10, Difficulty.EXPERTO, 900_000, 0, "Reto", 2)
        val got = Achievements.newlyDone(input(total = 1, solves = listOf(s)), emptySet()).map { it.id }
        for (id in listOf("size8", "size10", "hard", "expert", "expertClean", "night", "challenge")) assertTrue(id, id in got)
        assertFalse("fast10" in got)
    }

    @Test fun progreso_con_meta() {
        val a = Achievements.byId("streak7")!!
        assertEquals(4 to 7, a.progress(input(bestStreak = 4)))
        assertEquals(7 to 7, a.progress(input(bestStreak = 12)))
    }

    @Test fun rangos() {
        assertEquals("Observador", Ranks.of(0).title)
        assertEquals("Navegante", Ranks.of(15).title)
        assertEquals("Cartógrafo del cielo", Ranks.next(15)!!.title)
        assertNull(Ranks.next(10_000))
    }

    @Test fun geminidas_hoy() {
        val e = AstroEvents.today(20261213)
        assertNotNull(e)
        assertEquals("geminidas-2026", e!!.id)
        assertEquals("Gem", e.constellation)
        assertNotNull(AstroEvents.byId("geminidas-2026"))
        assertNull(AstroEvents.today(20261215))
    }

    @Test fun eclipse_gana_a_lluvia_y_proximo() {
        assertEquals("eclipse-total-2027", AstroEvents.today(20270802)!!.id)
        assertEquals("solsticio-diciembre-2026", AstroEvents.today(20261221)!!.id)
        assertEquals("solsticio-diciembre-2026", AstroEvents.next(20261214)!!.id)
        assertEquals("cuadrantidas-2027", AstroEvents.next(20261221)!!.id)
        // Margen del día anterior en solsticios (cruce de año incluido en el cálculo).
        assertNotNull(AstroEvents.today(20261220))
    }

    @Test fun cielo_del_evento_es_el_mismo_para_todos() {
        val e = AstroEvents.byId("perseidas-2027")!!
        assertEquals(AstroEvents.params(e, false), AstroEvents.params(e, false))
        assertEquals(7, AstroEvents.params(e, false).first)
        assertEquals(6, AstroEvents.params(e, true).first)
    }
}
