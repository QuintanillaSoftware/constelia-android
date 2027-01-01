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
        Missions.sync(listOf(m), listOf(Missions.Solve(6, 0, 0, 1000), Missions.Solve(7, 0, 1, 1000)), true)
        assertFalse(m.done)
        Missions.sync(listOf(m), listOf(Missions.Solve(8, 0, 0, 1000)), false)
        assertTrue(m.done)
        val c = Missions.Mission(Missions.Kind.CATCH, 3)
        assertEquals(listOf(0, 0, 1), (1..3).map { Missions.onCatch(listOf(c)).size })
    }

    /** El caso que enviaron los testers: lo ya resuelto hoy cuenta aunque la lista se cree después. */
    @Test fun cuentaLoYaResueltoHoy() {
        val daily = Missions.Mission(Missions.Kind.DAILY, 1)
        val fast = Missions.Mission(Missions.Kind.FAST, 1, 3)
        val three = Missions.Mission(Missions.Kind.SOLVE, 3)
        val list = listOf(daily, fast, three)
        val today = listOf(Missions.Solve(7, 1, 0, 179_999), Missions.Solve(6, 0, 2, 200_000))
        Missions.sync(list, today, dailyDone = true)
        assertTrue(daily.done); assertTrue(fast.done); assertEquals(2, three.progress)
        repeat(3) { Missions.sync(list, today, true) } // revisar otra vez no suma de más
        assertEquals(2, three.progress)
        Missions.sync(list, emptyList(), false) // y nunca resta
        assertEquals(2, three.progress)
        val slow = Missions.Mission(Missions.Kind.FAST, 1, 3)
        Missions.sync(listOf(slow), listOf(Missions.Solve(5, 0, 0, 180_000)), false)
        assertFalse(slow.done)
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
