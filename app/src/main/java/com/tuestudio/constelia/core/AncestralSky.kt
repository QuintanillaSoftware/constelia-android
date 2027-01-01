package com.tuestudio.constelia.core

/**
 * "Cielo ancestral": nivel especial de BONO.
 *
 * Por qué un bono (y no un premio de tienda ni un nivel aparte): el corazón del
 * juego es resolver cielos con las 88 constelaciones reales. Cada 4.º cielo
 * libre, ese cielo se convierte en una sorpresa: se juega bajo el cielo de una
 * cultura antigua, con su tablero y sus estrellas. Al resolverlo, la cultura
 * queda DESBLOQUEADA en tu colección. Desde la colección puedes volver a
 * jugarla cuando quieras viendo un vídeo opcional (contrato de anuncios, punto 4).
 *
 * El Cielo del día y los Retos nunca se convierten en bono: así todos juegan el
 * mismo cielo y los tiempos se pueden comparar.
 */
object AncestralSky {
    /** Orden en que se van presentando las culturas. */
    val ORDER = listOf("maya", "azteca", "inca", "egipcia", "china", "arabe", "hindu", "polinesia", "nordica")

    /** Cada cuántos cielos libres aparece un bono. */
    const val EVERY = 4

    /**
     * ¿El próximo cielo libre es un Cielo ancestral? Devuelve la cultura o null.
     * @param totalSolved cielos resueltos hasta ahora (el próximo sería el número totalSolved + 1).
     */
    fun bonusFor(totalSolved: Int, unlocked: Set<String>): String? {
        if ((totalSolved + 1) % EVERY != 0) return null
        // Primero las que faltan por desbloquear; con todas, se van turnando.
        return ORDER.firstOrNull { it !in unlocked } ?: ORDER[((totalSolved + 1) / EVERY - 1) % ORDER.size]
    }
}
