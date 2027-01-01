package com.tuestudio.constelia.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.10: misiones de la noche y racha con cualquier cielo. */
class MissionsTest {
    @Test fun tresDistintasYSiemprePosibles() {
        for (day in 20270101..20270131) for (size in 6..10) for (diff in 0..3) {
            val list = Missions.forDay(day, size, diff)
            assertEquals(3, list.size)
            assertEquals(3, list.map { it.text }.toSet().size)
            for (m in list) when (m.kind) {
                Missions.Kind.SIZE, Missions.Kind.SIZE_NO_HINT -> assertTrue(m.arg <= size)
                Missions.Kind.LEVEL -> assertTrue(m.arg <= diff)
                else -> {}
            }
            assertEquals(list.map { it.encode() }, Missions.forDay(day, size, diff).map { it.encode() }) // no cambian al reabrir
        }
        assertTrue((20270101..20270110).map { d -> Missions.forDay(d, 8, 2).joinToString { it.text } }.toSet().size > 4)
    }

    @Test fun avanzanSoloConLoQuePiden() {
        val m = Missions.Mission(Missions.Kind.SIZE_NO_HINT, 1, 7)
        assertTrue(Missions.onSolved(listOf(m), 6, Difficulty.FACIL, 0, 1000, false).isEmpty())
        assertTrue(Missions.onSolved(listOf(m), 7, Difficulty.FACIL, 1, 1000, false).isEmpty())
        assertEquals(1, Missions.onSolved(listOf(m), 8, Difficulty.FACIL, 0, 1000, false).size)
        assertTrue(Missions.onSolved(listOf(m), 8, Difficulty.FACIL, 0, 1000, false).isEmpty()) // solo se celebra una vez
        val c = Missions.Mission(Missions.Kind.CATCH, 3)
        assertEquals(listOf(0, 0, 1), (1..3).map { Missions.onCatch(listOf(c)).size })
    }

    @Test fun seGuardanYSeLeen() {
        for (m in Missions.forDay(20270101, 9, 3)) { m.add(); assertEquals(m.encode(), Missions.Mission.decode(m.encode())!!.encode()) }
        assertEquals(null, Missions.Mission.decode("NADA,1,1"))
    }

    @Test fun laRachaCreceUnaVezPorDia() {
        assertEquals(1, Rewards.nextStreak(0, 0, 20270101, 20261231))
        assertEquals(6, Rewards.nextStreak(5, 20261231, 20270101, 20261231)) // ayer jugó: sigue aunque cambie el año
        assertEquals(6, Rewards.nextStreak(6, 20270101, 20270101, 20261231)) // segundo cielo de hoy: no suma
        assertEquals(1, Rewards.nextStreak(9, 20261229, 20270101, 20261231)) // se perdió
        assertFalse(Rewards.streakAtRisk(6, 20270101, 20270101, 20261231, 20261230, 0, emptyList()))
    }
}
