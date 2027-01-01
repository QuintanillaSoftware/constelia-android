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
        val p = SharePayload("Luna Ñandú ✦", "azt-tianquiztli", 7, Difficulty.MEDIO, 148_000, 0, 1_765_000_000_000, "CNST-06Y6-0G")
        val back = SharePayload.decode(p.encode())
        org.junit.Assert.assertEquals(p, back)
        org.junit.Assert.assertTrue(p.encode().all { it.isLetterOrDigit() || it == '-' || it == '_' })
        org.junit.Assert.assertNull(SharePayload.decode("basura!"))
        // Enlaces viejos (v1, índice en la lista de 10) siguen abriendo su constelación.
        val old = SharePayload.decode("MXxBbGRvfDJ8NXwwfDE0ODAwMHwwfDE3NjUwMDAwMDAwMDB8Q05TVC0wNlk2LTBH")
        org.junit.Assert.assertEquals("UMa", old?.constellation)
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
    }

    /** Potencia de [s] en la frecuencia [f] (Goertzel). */
    private fun power(s: FloatArray, f: Double): Double {
        val w = 2 * Math.PI * f / Synth.SR; val c = 2 * kotlin.math.cos(w)
        var a = 0.0; var b = 0.0
        for (x in s) { val y = x + c * a - b; b = a; a = y }
        return a * a + b * b - c * a * b
    }

    @org.junit.Test
    fun errorSoundsDifferentAndIsAudibleOnPhoneSpeakers() {
        val err = Synth.error()
        val bell = Synth.chime(Synth.pentatonic(3), 1.6, 0.22)
        val freqs = (100..4000 step 10).map { it.toDouble() }
        val pe = freqs.map { power(err, it) }
        val audible = freqs.indices.filter { freqs[it] >= 300 }.sumOf { pe[it] } / pe.sum()
        // Casi toda la energía del error está donde el parlante del celular sí suena.
        org.junit.Assert.assertTrue("audible=$audible", audible > 0.9)
        // Es corto (< 0,5 s) y la campana dura más de 1 s.
        org.junit.Assert.assertTrue(err.size < Synth.SR / 2 && bell.size > Synth.SR)
        // El error es áspero (muchos armónicos); la campana es casi pura.
        fun harmonicRichness(s: FloatArray, f0: Double) = (2..6).sumOf { power(s, f0 * it) } / power(s, f0)
        org.junit.Assert.assertTrue(harmonicRichness(err.copyOfRange(0, Synth.SR / 10), 493.88 * 0.98) > 0.15)
        val peak = err.maxOf { kotlin.math.abs(it) }
        org.junit.Assert.assertTrue("pico=$peak", peak in 0.3f..0.96f)
    }

    @org.junit.Test
    fun placementSoundDecision() {
        // 4x4 de prueba: dos estrellas en la misma fila rompen la regla; separadas, no.
        val regions = intArrayOf(0,0,1,1, 0,2,1,1, 2,2,3,1, 2,3,3,3)
        val stars = BooleanArray(16); stars[1] = true; stars[7] = true
        org.junit.Assert.assertFalse(Rules.placementBreaksRule(4, regions, stars, 7))
        stars[4] = true // misma fila que 7
        org.junit.Assert.assertTrue(Rules.placementBreaksRule(4, regions, stars, 4))
        org.junit.Assert.assertEquals(880.0, Synth.pentatonic(5), 0.001)
    }
}

class RegionPaletteTest {
    private val hues = floatArrayOf(224f, 32f, 142f, 292f, 187f, 83f, 262f, -1f, 36f, 345f)

    @org.junit.Test
    fun neighboursGetDistinctAndFarStyles() {
        for (n in 5..10) for (seed in 1..6) {
            val p = Generator.generate(n, Difficulty.MEDIO, seed * 1000 + n)
            val st = RegionPalette.assign(n, p.regions, hues)
            org.junit.Assert.assertEquals(n, st.toSet().size) // cada zona con su propio estilo
            // Vecinas (lado o diagonal) nunca comparten estilo y sus tonos se separan.
            var minNeighbour = 999f
            for (i in p.regions.indices) {
                val r = i / n; val c = i % n
                if (c + 1 < n && p.regions[i + 1] != p.regions[i]) minNeighbour = minOf(minNeighbour,
                    RegionPalette.hueDistance(hues[st[p.regions[i]]], hues[st[p.regions[i + 1]]]))
                if (r + 1 < n && p.regions[i + n] != p.regions[i]) minNeighbour = minOf(minNeighbour,
                    RegionPalette.hueDistance(hues[st[p.regions[i]]], hues[st[p.regions[i + n]]]))
            }
            org.junit.Assert.assertTrue("n=$n seed=$seed min=$minNeighbour", minNeighbour >= 20f)
        }
    }
}

class AncestralSkyTest {
    @org.junit.Test
    fun bonusEveryFourthFreeSky() {
        org.junit.Assert.assertNull(AncestralSky.bonusFor(0, emptySet()))
        org.junit.Assert.assertNull(AncestralSky.bonusFor(2, emptySet()))
        org.junit.Assert.assertEquals("maya", AncestralSky.bonusFor(3, emptySet()))   // el 4.º cielo
        org.junit.Assert.assertEquals("azteca", AncestralSky.bonusFor(7, setOf("maya")))
        org.junit.Assert.assertNull(AncestralSky.bonusFor(8, setOf("azteca")))
        // Quien ya tenía las 6 primeras encuentra enseguida las nuevas.
        val old = setOf("azteca", "egipcia", "arabe", "hindu", "polinesia", "nordica")
        org.junit.Assert.assertEquals("maya", AncestralSky.bonusFor(27, old))
        org.junit.Assert.assertEquals("inca", AncestralSky.bonusFor(31, old + "maya"))
        org.junit.Assert.assertEquals("china", AncestralSky.bonusFor(35, old + "maya" + "inca"))
        // Con todas desbloqueadas, se turnan sin fallar.
        val all = AncestralSky.ORDER.toSet()
        for (t in 0..60) AncestralSky.bonusFor(t, all)?.let { org.junit.Assert.assertTrue(it in all) }
    }
}

class SkyCatalogTest {
    private val C = com.tuestudio.constelia.ui.Constellations

    @org.junit.Test
    fun eightyEightOfficialAndSixCultures() {
        org.junit.Assert.assertEquals(88, C.all.size)
        org.junit.Assert.assertEquals(88, C.all.map { it.key }.toSet().size)
        org.junit.Assert.assertEquals(AncestralSky.ORDER.toSet(), C.cultural.keys)
        for (c in C.all + C.cultural.values.flatten()) {
            org.junit.Assert.assertTrue(c.key, c.points.size >= 2 && c.lines.isNotEmpty())
            for ((x, y) in c.points) org.junit.Assert.assertTrue(c.key, x in 0f..1f && y in 0f..1f)
            for ((a, b) in c.lines) org.junit.Assert.assertTrue(c.key, a in c.points.indices && b in c.points.indices)
        }
        // Las de siempre conservan su nombre (para los récords guardados).
        for (k in SharePayload.LEGACY) org.junit.Assert.assertNotNull(k, C.byKey(k))
        org.junit.Assert.assertEquals("Orión", C.byKey("Ori")?.name)
    }

    @org.junit.Test
    fun revealPicksFittingConstellation() {
        for (n in 5..10) for (k in 0 until 40) {
            val code = "CNST-$n-$k"
            val c = C.forPuzzle(code, n)
            org.junit.Assert.assertTrue(c.points.size >= n)
            org.junit.Assert.assertEquals(c.key, C.forPuzzle(code, n).key) // siempre la misma
            for (cul in AncestralSky.ORDER) org.junit.Assert.assertEquals(cul, C.forPuzzle(code, n, cul).culture)
        }
    }
}

class RescueTest {
    @Test fun ofreceCon5ToquesMalosO2Minutos() {
        assertTrue(Rescue.shouldOffer(6, 5, 5, 0, solved = false))              // 5 toques malos
        assertTrue(Rescue.shouldOffer(6, 5, 0, 120_000, solved = false))        // 2 minutos
        assertFalse(Rescue.shouldOffer(6, 5, 4, 119_999, solved = false))       // aún no
        assertFalse(Rescue.shouldOffer(6, 4, 9, 999_999, solved = false))       // faltan dos
        assertTrue(Rescue.shouldOffer(6, 6, 5, 0, solved = false))              // puso todas pero algo choca
        assertFalse(Rescue.shouldOffer(6, 6, 9, 999_999, solved = true))        // resuelto
    }

    @Test fun cuentaLosToquesEquivocados() {
        val p = Generator.generate(5, Difficulty.FACIL, 4242)
        val sol = p.idx(0, p.solution[0])
        val bad = p.idx(0, (p.solution[0] + 2) % p.n)
        val empty = IntArray(p.n * p.n)
        fun with(i: Int, v: Int) = empty.copyOf().also { it[i] = v }
        assertTrue(Rescue.isWrongMove(p, empty, with(bad, Cell.STAR)))        // estrella donde no va
        assertFalse(Rescue.isWrongMove(p, empty, with(sol, Cell.STAR)))       // estrella bien puesta
        assertTrue(Rescue.isWrongMove(p, with(sol, Cell.STAR), empty))        // quitar una buena
        assertTrue(Rescue.isWrongMove(p, empty, with(sol, Cell.X)))           // X donde va estrella
        assertFalse(Rescue.isWrongMove(p, empty, with(bad, Cell.X)))          // X correcta
        assertFalse(Rescue.isWrongMove(p, with(bad, Cell.STAR), empty))       // quitar una mala ayuda
    }

    @Test fun elFinalAutomaticoMueveLoNecesarioYResuelve() {
        for (seed in 1..30) {
            val p = Generator.generate(6, Difficulty.MEDIO, seed)
            val s = GameSession(p)
            // n-1 estrellas, una de ellas mal puesta, y una X encima de la solución.
            for (r in 0 until p.n - 1) s.cells[p.idx(r, p.solution[r])] = Cell.STAR
            val r = seed % (p.n - 1)
            s.cells[p.idx(r, p.solution[r])] = Cell.X
            s.cells[p.idx(r, (p.solution[r] + 1) % p.n)] = Cell.STAR
            val steps = Rescue.autoSteps(p, s.cells)
            assertEquals(Cell.EMPTY, steps.first().value)                     // primero quita la mala
            assertEquals(3, steps.size)
            for (st in steps) s.cells[st.cell] = st.value
            assertTrue(s.checkSolved())
        }
    }
}

class LastStarHintTest {
    @Test fun dicePorDondeVaLaUltima() {
        for (seed in 1..20) {
            val p = Generator.generate(6, Difficulty.MEDIO, seed)
            val s = GameSession(p)
            val skip = seed % p.n
            for (r in 0 until p.n) if (r != skip) s.cells[r * p.n + p.solution[r]] = Cell.STAR
            val h = HintEngine.lastStarHint(s)!!
            assertEquals(skip * p.n + p.solution[skip], h.cell)
            assertFalse(h.isError)
        }
    }

    @Test fun primeroSenalaLaEstrellaEquivocada() {
        val p = Generator.generate(6, Difficulty.MEDIO, 9)
        val s = GameSession(p)
        for (r in 0 until p.n - 2) s.cells[r * p.n + p.solution[r]] = Cell.STAR
        val r = p.n - 2
        val wrong = (0 until p.n).first { it != p.solution[r] }
        s.cells[r * p.n + wrong] = Cell.STAR
        assertTrue(HintEngine.lastStarHint(s)!!.isError)
    }
}

class RewardsTest {
    private val week = (0 until 7).map { 20261210 - it }
    @Test fun rachaSoloSeSalvaSiSePerdioAyer() {
        assertTrue(Rewards.streakAtRisk(5, 20261208, 20261210, 20261209, 20261208, 0, week))
        assertFalse(Rewards.streakAtRisk(5, 20261209, 20261210, 20261209, 20261208, 0, week))  // ayer sí jugó
        assertFalse(Rewards.streakAtRisk(5, 20261207, 20261210, 20261209, 20261208, 0, week))  // perdió 2 días
        assertFalse(Rewards.streakAtRisk(0, 20261208, 20261210, 20261209, 20261208, 0, week))  // sin racha
        assertFalse(Rewards.streakAtRisk(5, 20261208, 20261210, 20261209, 20261208, 20261205, week)) // ya la salvó esta semana
        assertTrue(Rewards.streakAtRisk(5, 20261208, 20261210, 20261209, 20261208, 20261201, week))
    }
}

/** v1.8.0: una estrella por vídeo, cielo despejado de 15 min y recompensas por nivel. */
class OneStarRescueTest {
    @Test fun corrigeUnaMalPuestaYEnciendeLaBuena() {
        for (seed in 1..30) {
            val p = Generator.generate(6, Difficulty.MEDIO, seed)
            val s = GameSession(p)
            for (r in 0 until p.n - 1) s.cells[p.idx(r, p.solution[r])] = Cell.STAR
            val r = seed % (p.n - 1)
            s.cells[p.idx(r, p.solution[r])] = Cell.X
            val bad = p.idx(r, (p.solution[r] + 1) % p.n)
            s.cells[bad] = Cell.STAR
            val steps = Rescue.oneStarSteps(p, s.cells)
            assertEquals(2, steps.size)
            assertEquals(Rescue.Step(bad, Cell.EMPTY), steps[0])
            assertEquals(Rescue.Step(p.idx(r, p.solution[r]), Cell.STAR), steps[1])
        }
    }

    @Test fun unaEstrellaPorVezHastaCompletar() {
        for (seed in 1..20) {
            val p = Generator.generate(7, Difficulty.DIFICIL, seed)
            val s = GameSession(p)
            // Dos estrellas mal puestas y nada más.
            s.cells[p.idx(0, (p.solution[0] + 3) % p.n)] = Cell.STAR
            s.cells[p.idx(2, (p.solution[2] + 2) % p.n)] = Cell.STAR
            var videos = 0
            while (!s.checkSolved()) {
                val steps = Rescue.oneStarSteps(p, s.cells)
                assertTrue(steps.isNotEmpty())
                assertEquals(1, steps.count { it.value == Cell.STAR }) // una estrella por vídeo
                for (st in steps) s.cells[st.cell] = st.value
                videos++
                assertTrue(videos <= p.n)
            }
            assertEquals(p.n, videos)
            assertTrue(Rescue.oneStarSteps(p, s.cells).isEmpty())
        }
    }

    @Test fun cieloDespejadoNuncaPasaDe15Minutos() {
        val min15 = 15 * 60 * 1000L
        val now = 1_000_000_000L
        assertEquals(now + min15, AdPolicy.clearSkyUntil(0L, now, AdPolicy.CLEAR_SKY_VIDEO_MS))
        assertEquals(now + min15, AdPolicy.clearSkyUntil(now + 10 * 60_000L, now, AdPolicy.CLEAR_SKY_VIDEO_MS))
        assertEquals(now + min15, AdPolicy.clearSkyUntil(now + 60 * 60_000L, now, AdPolicy.CLEAR_SKY_DAILY_NO_HINTS_MS))
        assertEquals(now + min15, AdPolicy.capClearSky(now + 60 * 60_000L, now))
        assertEquals(now + 5 * 60_000L, AdPolicy.capClearSky(now + 5 * 60_000L, now))
        assertTrue(AdPolicy.CLEAR_SKY_VIDEO_MS <= min15 && AdPolicy.CLEAR_SKY_DAILY_NO_HINTS_MS <= min15)
    }

    @Test fun recompensasPorDificultadYTamano() {
        assertEquals(1, SkyRewards.mapStars(5, Difficulty.FACIL))
        assertEquals(2, SkyRewards.mapStars(7, Difficulty.MEDIO))
        assertEquals(4, SkyRewards.mapStars(8, Difficulty.DIFICIL))
        assertEquals(5, SkyRewards.mapStars(10, Difficulty.EXPERTO))
        assertEquals(0, SkyRewards.hintsEarned(Difficulty.MEDIO, 0))
        assertEquals(1, SkyRewards.hintsEarned(Difficulty.DIFICIL, 0))
        assertEquals(0, SkyRewards.hintsEarned(Difficulty.EXPERTO, 2))
    }

    @Test fun desbloqueosDelCieloLibre() {
        // Al inicio: 5×5 y 6×6, solo Fácil.
        assertTrue(SkyRewards.sizeUnlocked(6, 0)); assertFalse(SkyRewards.sizeUnlocked(7, 0))
        assertTrue(SkyRewards.diffUnlocked(Difficulty.FACIL, -1)); assertFalse(SkyRewards.diffUnlocked(Difficulty.MEDIO, -1))
        // Ganar un 6×6 Fácil abre 7×7 y Medio.
        val e = SkyRewards.earned(6, Difficulty.FACIL, 1, 0, -1)
        assertEquals(7, e.newSize); assertEquals(Difficulty.MEDIO, e.newDiff)
        // Ganar algo ya ganado no abre nada nuevo.
        val again = SkyRewards.earned(5, Difficulty.FACIL, 0, 6, 0)
        assertEquals(null, again.newSize); assertEquals(null, again.newDiff)
        // 10×10 Experto: no hay nada después.
        val top = SkyRewards.earned(10, Difficulty.EXPERTO, 0, 9, 2)
        assertEquals(null, top.newSize); assertEquals(null, top.newDiff)
        assertTrue(SkyRewards.sizeUnlocked(10, 9) && SkyRewards.diffUnlocked(Difficulty.EXPERTO, 2))
    }
}

/** v1.8.0: cofres estelares y dificultad que sube sola. */
class ChestsAndAutoLevelTest {
    @Test fun unCofreCadaTresCielosSegunLaMejorDificultad() {
        var st = Chests.afterSolve(0, -1, Difficulty.FACIL)
        assertEquals(null, st.won)
        st = Chests.afterSolve(st.progress, st.bestDiff, Difficulty.DIFICIL)
        assertEquals(null, st.won)
        st = Chests.afterSolve(st.progress, st.bestDiff, Difficulty.MEDIO)
        assertEquals(Chests.Kind.SOL, st.won)
        assertEquals(0, st.progress); assertEquals(-1, st.bestDiff)
    }

    @Test fun seGuardanHastaTresLosMasValiosos() {
        var l = listOf<Chests.Kind>()
        for (k in listOf(Chests.Kind.POLVO, Chests.Kind.COMETA, Chests.Kind.LUNA, Chests.Kind.POLVO, Chests.Kind.SOL)) l = Chests.add(l, k)
        assertEquals(listOf(Chests.Kind.COMETA, Chests.Kind.SOL, Chests.Kind.LUNA), l)
    }

    @Test fun subeDeNivelConDosCielosRapidosSinPistas() {
        val par = AutoLevel.parMs(6, Difficulty.FACIL)
        assertTrue(AutoLevel.isFast(6, Difficulty.FACIL, par, 0))
        assertFalse(AutoLevel.isFast(6, Difficulty.FACIL, par + 1, 0))
        assertFalse(AutoLevel.isFast(6, Difficulty.FACIL, 1000, 1))
        var streak = AutoLevel.nextStreak(0, -1, Difficulty.FACIL, true)
        assertEquals(null, AutoLevel.promoteTo(streak, Difficulty.FACIL))
        streak = AutoLevel.nextStreak(streak, Difficulty.FACIL.ordinal, Difficulty.FACIL, true)
        assertEquals(Difficulty.MEDIO, AutoLevel.promoteTo(streak, Difficulty.FACIL))
        assertEquals(0, AutoLevel.nextStreak(streak, 0, Difficulty.FACIL, false))
        assertEquals(1, AutoLevel.nextStreak(1, 0, Difficulty.MEDIO, true))
        assertEquals(null, AutoLevel.promoteTo(5, Difficulty.EXPERTO))
    }
}

/** v1.8.0: pistas claras, con dónde mirar y qué hacer, y zonas nombradas por su color real. */
class ClearHintsTest {
    @Test fun cadaPistaDiceDondeYQueHacer() {
        for (seed in 1..20) {
            val p = Generator.generate(7, Difficulty.DIFICIL, seed)
            val s = GameSession(p)
            val h = HintEngine.hint(s)!!
            assertTrue(h.scenes.first().text.isNotBlank())
            assertTrue(h.targets.isNotEmpty())
            assertTrue(h.focus.isNotEmpty())
        }
    }

    @Test fun laZonaSeLlamaComoSuColorEnPantalla() {
        val p = Generator.generate(6, Difficulty.FACIL, 77)
        val solver = LogicSolver(p.n, p.regions)
        val styles = RegionPalette.assign(p.n, p.regions, RegionNames.HUES)
        for (g in 0 until p.n) {
            val u = LogicSolver.Unit(LogicSolver.Kind.REGION, g, IntArray(0))
            assertEquals("la zona " + RegionNames.name(styles[g]), solver.unitName(u))
        }
    }
}

/** v1.8.2: avisos de eventos del cielo (víspera y día). */
class EventAlertsTest {
    @Test fun avisaLaVisperaYElDia() {
        val a = AstroEvents.alertsFrom(20260801)
        val pers = a.filter { it.event.id == "perseidas-2026" }
        assertEquals(listOf(20260811, 20260812), pers.map { it.dayKey })
        assertTrue(pers[0].eve); assertFalse(pers[1].eve)
        assertTrue(a.zipWithNext().all { (x, y) -> x.dayKey < y.dayKey })
    }

    @Test fun cruzaElAnio() {
        val a = AstroEvents.alertsFrom(20261230)
        assertTrue(a.first().dayKey >= 20261230)
        assertTrue(a.any { it.event.id == "cuadrantidas-2027" })
    }
}
