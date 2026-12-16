package com.tuestudio.constelia.core

/**
 * Contrato de anuncios (sección 6), en código puro y comprobable:
 *  1. Ningún anuncio en los primeros 5 cielos.
 *  2. Nunca durante el juego, al equivocarse, en pistas ni en la verificación
 *     (la pantalla de juego nunca llama a este código para intersticiales).
 *  3. Como máximo 1 intersticial cada 3 cielos y nunca dos en menos de 3 minutos.
 *  4. Los vídeos con recompensa son siempre opcionales.
 *  5. Se gana tiempo sin anuncios jugando ("Cielo despejado").
 *  6. Nunca un anuncio al abrir ni al salir (no hay App Open).
 *  7. Si un anuncio falla, no se pierde nada (guardado previo + recompensa garantizada).
 *  8. Sin internet no hay anuncios y el juego funciona igual.
 *  9. Estas reglas nunca se endurecen: las constantes de abajo solo pueden
 *     relajarse en futuras versiones, nunca endurecerse.
 *     Excepción pedida por el estudio (v1.8.0): el "Cielo despejado" se acortó
 *     a 15 minutos por vez y nunca acumula más de 15 minutos ([CLEAR_SKY_MAX_MS]).
 */
object AdPolicy {
    const val FREE_SKIES = 5
    const val SKIES_BETWEEN_INTERSTITIALS = 3
    const val MIN_MS_BETWEEN_INTERSTITIALS = 3 * 60 * 1000L
    const val LOAD_TIMEOUT_MS = 3000L
    const val DELAY_AFTER_SOLVE_MS = 700L
    const val CLEAR_SKY_DAILY_NO_HINTS_MS = 15 * 60 * 1000L
    const val CLEAR_SKY_VIDEO_MS = 15 * 60 * 1000L
    /** Tope de tiempo sin anuncios acumulado (v1.8.0): nunca más de 15 minutos por delante. */
    const val CLEAR_SKY_MAX_MS = 15 * 60 * 1000L

    /**
     * Nuevo fin del "Cielo despejado" al ganar [grantMs]: suma al tiempo que quede,
     * pero nunca deja más de [CLEAR_SKY_MAX_MS] por delante. También recorta un
     * tiempo guardado de versiones anteriores (que daban 1 hora y se acumulaba).
     */
    fun clearSkyUntil(currentUntilMs: Long, nowMs: Long, grantMs: Long): Long =
        minOf(maxOf(currentUntilMs, nowMs) + grantMs, nowMs + CLEAR_SKY_MAX_MS)

    /** Recorta un "Cielo despejado" guardado que pase del tope (partidas de versiones viejas). */
    fun capClearSky(currentUntilMs: Long, nowMs: Long): Long = minOf(currentUntilMs, nowMs + CLEAR_SKY_MAX_MS)

    /** ¿Se permite cualquier anuncio (incluido el banner de menús)? */
    fun adsAllowed(totalSolved: Int): Boolean = totalSolved >= FREE_SKIES

    /**
     * ¿Se puede mostrar un intersticial al terminar este cielo?
     * @param totalSolved cielos resueltos contando el que se acaba de resolver.
     * @param solvedSinceLastAd cielos resueltos desde el último intersticial visto (incluido este).
     */
    fun canShowInterstitial(
        totalSolved: Int,
        solvedSinceLastAd: Int,
        lastInterstitialAtMs: Long,
        nowMs: Long,
        clearSkyUntilMs: Long,
    ): Boolean {
        if (totalSolved <= FREE_SKIES) return false
        if (solvedSinceLastAd < SKIES_BETWEEN_INTERSTITIALS) return false
        if (nowMs - lastInterstitialAtMs < MIN_MS_BETWEEN_INTERSTITIALS) return false
        if (nowMs < clearSkyUntilMs) return false
        return true
    }
}
