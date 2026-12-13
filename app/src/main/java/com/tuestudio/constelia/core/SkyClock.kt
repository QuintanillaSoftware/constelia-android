package com.tuestudio.constelia.core

import kotlin.math.PI
import kotlin.math.cos

/**
 * Cielo que sigue la hora real (v1.0.0).
 *
 * Todo sale del reloj del teléfono, sin ubicación ni permisos:
 * - [daylight]: cuánto "día" hay (0 = noche cerrada, 1 = pleno día). Amanece
 *   entre las 5:30 y las 7:00 y anochece entre las 17:30 y las 19:00, que es lo
 *   habitual cerca del trópico (Centroamérica, Caribe, norte de Sudamérica).
 * - [skyAngleDeg]: ángulo de la bóveda. Gira 15° por hora, como el cielo de verdad,
 *   y un poco más cada día del año (las estrellas salen 4 minutos antes cada noche).
 * - [moonPhase]: fase real de la Luna (0 = nueva, 0,5 = llena).
 */
object SkyClock {
    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 24 * HOUR_MS
    /** Luna nueva de referencia: 6 de enero de 2000, 18:14 UTC. */
    private const val NEW_MOON_MS = 947_182_440_000L
    private const val SYNODIC_DAYS = 29.530588853

    /** Hora local decimal (0 ..< 24). */
    fun localHour(epochMs: Long, tzOffsetMs: Int): Float {
        val local = epochMs + tzOffsetMs
        val inDay = ((local % DAY_MS) + DAY_MS) % DAY_MS
        return inDay / HOUR_MS.toFloat()
    }

    private fun smooth(x: Float): Float { val t = x.coerceIn(0f, 1f); return t * t * (3f - 2f * t) }

    /** 0 = noche, 1 = día, con amanecer y atardecer suaves. */
    fun daylight(hour: Float): Float = when {
        hour < 5.5f -> 0f
        hour < 7.0f -> smooth((hour - 5.5f) / 1.5f)
        hour < 17.5f -> 1f
        hour < 19.0f -> 1f - smooth((hour - 17.5f) / 1.5f)
        else -> 0f
    }

    /** Intensidad del resplandor del amanecer o del atardecer (0..1, máximo a la mitad). */
    fun twilight(hour: Float): Float { val d = daylight(hour); return 4f * d * (1f - d) }

    /** El sol está saliendo (true) o poniéndose (false). Solo tiene sentido si [twilight] > 0. */
    fun isDawn(hour: Float): Boolean = hour < 12f

    /** Ángulo de la bóveda en grados (0..360): 15° por hora + ~1° por día del año. */
    fun skyAngleDeg(epochMs: Long, tzOffsetMs: Int): Float {
        val local = epochMs + tzOffsetMs
        val days = Math.floorDiv(local, DAY_MS)
        val hour = localHour(epochMs, tzOffsetMs)
        val deg = hour * 15.0 + (days % 366) * 0.9856
        return (((deg % 360.0) + 360.0) % 360.0).toFloat()
    }

    /** Fase de la Luna: 0 = nueva, 0,25 = cuarto creciente, 0,5 = llena, 0,75 = cuarto menguante. */
    fun moonPhase(epochMs: Long): Float {
        val days = (epochMs - NEW_MOON_MS) / 86_400_000.0
        val p = (days / SYNODIC_DAYS) % 1.0
        return (if (p < 0) p + 1.0 else p).toFloat()
    }

    /** Parte iluminada de la Luna (0..1). */
    fun moonIllumination(phase: Float): Float = ((1 - cos(2 * PI * phase)) / 2).toFloat()

    fun moonName(phase: Float): String = when {
        phase < 0.03f || phase >= 0.97f -> tr("luna nueva")
        phase < 0.22f -> tr("luna creciente")
        phase < 0.28f -> tr("cuarto creciente")
        phase < 0.47f -> tr("luna gibosa creciente")
        phase < 0.53f -> tr("luna llena")
        phase < 0.72f -> tr("luna gibosa menguante")
        phase < 0.78f -> tr("cuarto menguante")
        else -> tr("luna menguante")
    }

    /** Frase corta para la portada: en qué momento del cielo estamos. */
    fun status(epochMs: Long, tzOffsetMs: Int): String {
        val h = localHour(epochMs, tzOffsetMs)
        val d = daylight(h)
        val moon = moonName(moonPhase(epochMs))
        return when {
            d <= 0f -> tr("🌙 Noche · {0}: las estrellas brillan más", moon)
            d >= 1f -> tr("☀ De día: el Sol brilla y las constelaciones se trazan en azul")
            isDawn(h) -> tr("🌅 Amanecer: las últimas estrellas se apagan")
            else -> tr("🌇 Atardecer: ya asoman las primeras estrellas")
        }
    }
}
