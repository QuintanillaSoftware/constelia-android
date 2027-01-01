package com.tuestudio.constelia.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** v1.10.2: el tamaño y la dificultad los decide el jugador. */
class FreeChoiceTest {
    private val all = 10 to Difficulty.EXPERTO.ordinal

    @Test fun loElegidoMandaSobreElUltimoCielo() {
        assertEquals(8 to Difficulty.EXPERTO, FreeChoice.of(8, Difficulty.EXPERTO, 7, Difficulty.MEDIO, false, all.first, all.second))
    }

    @Test fun sinElegirSigueElUltimoCieloLibre() {
        assertEquals(9 to Difficulty.DIFICIL, FreeChoice.of(0, null, 9, Difficulty.DIFICIL, false, all.first, all.second))
        assertEquals(7 to Difficulty.MEDIO, FreeChoice.of(0, null, null, null, false, all.first, all.second))
        assertEquals(5 to Difficulty.FACIL, FreeChoice.of(0, null, null, null, true, 0, -1))
    }

    @Test fun nuncaPasaDeLoDesbloqueado() {
        for (won in 0..10) for (dw in -1..3) for (n in 5..10) for (d in Difficulty.entries) {
            val (a, b) = FreeChoice.of(n, d, null, null, false, won, dw)
            assert(SkyRewards.sizeUnlocked(a, won) && SkyRewards.diffUnlocked(b, dw) && a <= n && b <= d)
            if (SkyRewards.sizeUnlocked(n, won) && SkyRewards.diffUnlocked(d, dw)) assertEquals(n to d, a to b)
        }
    }
}
