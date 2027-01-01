package com.tuestudio.constelia.core

/**
 * Recompensas por vídeo opcional (v0.8.0). Ninguna quita nada a quien no ve
 * vídeos: todas añaden algo extra (contrato de anuncios, puntos 4 y 9).
 *  - Salvar la racha diaria si ayer no se jugó (una vez por semana).
 *  - Ampliar el Archivo de cielos pasados de 30 en 30 días (hasta un año).
 *  - Estilo de tablero de una cultura desbloqueada durante 24 horas.
 *  - Ficha ampliada de una constelación (historia, estrellas, cuándo verla), para siempre.
 */
object Rewards {
    const val STREAK_SAVE_EVERY_DAYS = 7
    const val ARCHIVE_STEP_DAYS = 30
    const val ARCHIVE_MAX_DAYS = 365
    const val DAY_STYLE_MS = 24 * 60 * 60 * 1000L

    /**
     * v1.10.0: la racha cuenta los días seguidos con al menos un cielo resuelto,
     * sea cual sea (del día, libre, reto, evento, ancestral o del Archivo).
     * @param last último día que contó. Las fechas son claves AAAAMMDD locales.
     */
    fun nextStreak(streak: Int, last: Int, today: Int, yesterday: Int): Int = when (last) {
        today -> streak.coerceAtLeast(1)
        yesterday -> streak + 1
        else -> 1
    }

    /**
     * La racha está en riesgo (y se puede salvar) si había racha, el último cielo
     * del día resuelto fue anteayer (solo se perdió ayer) y no se usó un rescate
     * en los últimos 7 días. Las fechas son claves AAAAMMDD locales.
     */
    fun streakAtRisk(
        streak: Int, lastDailySolved: Int, today: Int, yesterday: Int, dayBefore: Int,
        lastSaveKey: Int, lastWeekKeys: List<Int>,
    ): Boolean {
        if (streak <= 0) return false
        if (lastDailySolved == today || lastDailySolved == yesterday) return false
        if (lastDailySolved != dayBefore) return false
        return lastSaveKey !in lastWeekKeys
    }
}
