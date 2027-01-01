package com.tuestudio.constelia.core

import com.tuestudio.constelia.ui.StarMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la v1.0.0: cielo con la hora real, mapa de viaje y cielo reactivo. */
class SkyTest {

    @Test
    fun daylightFollowsTheClock() {
        assertEquals(0f, SkyClock.daylight(2f), 0f)
        assertEquals(0f, SkyClock.daylight(23f), 0f)
        assertEquals(1f, SkyClock.daylight(12f), 0f)
        val dawn = SkyClock.daylight(6.25f)
        assertTrue(dawn > 0f && dawn < 1f)
        assertTrue(SkyClock.twilight(6.25f) > 0.9f)
        assertEquals(0f, SkyClock.twilight(12f), 0f)
    }

    @Test
    fun localHourUsesTimeZone() {
        // 2026-12-11 00:00 UTC -> 18:00 del 10 de diciembre en El Salvador (UTC-6).
        val ms = 1_796_947_200_000L
        assertEquals(0f, SkyClock.localHour(ms, 0), 0.001f)
        assertEquals(18f, SkyClock.localHour(ms, -6 * 3_600_000), 0.001f)
    }

    @Test
    fun skyTurns15DegreesPerHour() {
        val ms = 1_796_947_200_000L
        val a = SkyClock.skyAngleDeg(ms, 0)
        val b = SkyClock.skyAngleDeg(ms + 3_600_000L, 0)
        assertEquals(15f, ((b - a) + 360f) % 360f, 0.01f)
    }

    @Test
    fun moonPhaseMatchesRealFullMoon() {
        // Luna llena: 25 de enero de 2024, 17:54 UTC.
        val p = SkyClock.moonPhase(1_706_205_240_000L)
        assertEquals(0.5f, p, 0.02f)
        assertEquals("luna llena", SkyClock.moonName(p))
        assertTrue(SkyClock.moonIllumination(p) > 0.98f)
        // Luna nueva: 11 de enero de 2024, 11:57 UTC.
        assertTrue(SkyClock.moonIllumination(SkyClock.moonPhase(1_704_974_220_000L)) < 0.02f)
    }

    @Test
    fun regionClosesOnlyWhenStarAndAllX() {
        val p = Generator.generate(5, Difficulty.FACIL, 4242)
        val s = GameSession(p)
        val n = p.n
        // Una estrella de la solución cuya zona tenga más de una casilla
        // (en una zona de una sola casilla la estrella la cierra sola).
        // (solution guarda la COLUMNA de la estrella de cada fila: la casilla es fila * n + columna).
        val star = (0 until n).map { r -> r * n + p.solution[r] }
            .first { st -> (0 until n * n).count { p.regions[it] == p.regions[st] } > 1 }
        val g = p.regions[star]
        s.cells[star] = Cell.STAR
        assertTrue(g !in SkyEvents.closedRegions(s))
        for (i in 0 until n * n) if (p.regions[i] == g && i != star) s.cells[i] = Cell.X
        assertTrue(g in SkyEvents.closedRegions(s))
        // Una segunda estrella en la zona la vuelve a abrir.
        val other = (0 until n * n).firstOrNull { p.regions[it] == g && it != star }
        if (other != null) {
            s.cells[other] = Cell.STAR
            assertTrue(g !in SkyEvents.closedRegions(s))
        }
    }

    @Test
    fun travelMapCoversAll88Constellations() {
        assertEquals(88, StarMap.list.size)
        assertEquals(767, StarMap.total)
        // La primera estrella del viaje es de la Cruz del Sur y la ruta sigue con Casiopea.
        assertEquals("Cru", StarMap.star(1)!!.map.cons.key)
        assertEquals("Cas", StarMap.star(5)!!.map.cons.key)
        assertTrue(StarMap.star(4)!!.completes)
        assertEquals(null, StarMap.star(0))
        assertEquals(null, StarMap.star(StarMap.total + 1))
        for (m in StarMap.list) {
            // El orden de encendido es una permutación de las estrellas de la figura.
            assertEquals(m.cons.points.indices.toSet(), m.order.toSet())
        }
        assertEquals(1, StarMap.completed(4))
        assertTrue(StarMap.background.size > 800)
    }

    /** v1.10: Verificar empieza dormido y cada 5 estrellas fugaces dan un uso, hasta el tope. */
    @Test
    fun fiveShootingStarsWakeVerify() {
        var stars = 0; var uses = 0
        repeat(4) { val r = VerifyPower.catchStar(stars, uses); stars = r.stars; uses = r.uses; assertTrue(!r.gained) }
        assertEquals(4, stars); assertEquals(0, uses)
        val fifth = VerifyPower.catchStar(stars, uses)
        assertTrue(fifth.gained); assertEquals(0, fifth.stars); assertEquals(1, fifth.uses)
        stars = 0; uses = 0
        repeat(100) { val r = VerifyPower.catchStar(stars, uses); stars = r.stars; uses = r.uses }
        assertEquals(VerifyPower.MAX_USES, uses)
        assertTrue(VerifyPower.catchStar(0, VerifyPower.MAX_USES).full)
    }

    /** v1.10: en un minuto y medio de juego pasan al menos 5 estrellas fugaces. */
    @Test
    fun enoughStarsPassInOneSky() {
        val rnd = kotlin.random.Random(7)
        repeat(200) {
            var t = SkyEvents.firstPassMs(rnd); var n = 0
            while (t <= 90_000) { n++; t += SkyEvents.nextPassMs(rnd) }
            assertTrue("$n", n in 5..9)
        }
    }
}
