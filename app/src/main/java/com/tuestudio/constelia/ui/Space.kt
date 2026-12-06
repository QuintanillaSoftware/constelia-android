package com.tuestudio.constelia.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Reloj que avanza sin parar (0 .. 2π cada [periodMs]) para titileos y palpitaciones. */
@Composable
fun rememberSpaceClock(periodMs: Int = 6000): State<Float> {
    val t = rememberInfiniteTransition(label = "reloj")
    return t.animateFloat(
        initialValue = 0f, targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
}

private class FarStar(val x: Float, val y: Float, val r: Float, val speed: Int, val phase: Float, val warm: Boolean)

/**
 * Fondo de espacio exterior: negro azulado profundo, nebulosas tenues y
 * cientos de estrellas lejanas que titilan suavemente.
 */
@Composable
fun SpaceBackground(modifier: Modifier = Modifier.fillMaxSize(), seed: Int = 7) {
    val stars = remember(seed) {
        val rnd = Random(seed)
        List(220) {
            FarStar(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat() * rnd.nextFloat() * 2.2f,
                1 + rnd.nextInt(3), rnd.nextFloat() * 6.28f, rnd.nextInt(5) == 0)
        }
    }
    val clock = rememberSpaceClock()
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF02030B), Color(0xFF070B22), Color(0xFF0D1333))))
        // Nebulosas
        nebula(Offset(size.width * 0.2f, size.height * 0.25f), size.width * 0.7f, Color(0xFF5B3A8C))
        nebula(Offset(size.width * 0.85f, size.height * 0.6f), size.width * 0.6f, Color(0xFF1E6F8C))
        nebula(Offset(size.width * 0.4f, size.height * 0.9f), size.width * 0.5f, Color(0xFF7A3B5E))
        // Vía Láctea: una franja diagonal muy tenue
        drawLine(
            Brush.linearGradient(listOf(Color.Transparent, Color(0x22B8C4FF), Color.Transparent),
                Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.1f)),
            Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.1f), size.width * 0.35f,
        )
        val t = clock.value
        for (s in stars) {
            val tw = 0.55f + 0.45f * sin(t * s.speed + s.phase)
            val c = if (s.warm) Color(0xFFFFE3B0) else Color(0xFFDDE4FF)
            drawCircle(c.copy(alpha = 0.25f + 0.6f * tw), s.r * density * 0.8f, Offset(s.x * size.width, s.y * size.height))
        }
    }
}

private fun DrawScope.nebula(center: Offset, radius: Float, color: Color) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), center, radius), radius, center)
}

/**
 * Dibuja una constelación con estrellas que palpitan con su brillo.
 * @param pulse 0..1 intensidad de la palpitación.
 * @param linesProgress 0..1 cuántas líneas se han dibujado.
 */
fun DrawScope.drawConstellation(
    cons: Constellation, area: Offset, side: Float, clock: Float, pulse: Float, linesProgress: Float = 1f,
    starAlpha: Float = 1f,
) {
    val pts = cons.points.map { (x, y) -> Offset(area.x + x * side, area.y + y * side) }
    val total = cons.lines.size
    val drawn = linesProgress * total
    cons.lines.forEachIndexed { k, (a, b) ->
        val f = (drawn - k).coerceIn(0f, 1f)
        if (f > 0f) drawLine(Night.Line.copy(alpha = 0.75f), pts[a], pts[a] + (pts[b] - pts[a]) * f, 2.dp.toPx(), StrokeCap.Round)
    }
    pts.forEachIndexed { k, p -> glowingStar(p, 10.dp.toPx(), clock + k * 0.9f, pulse, starAlpha) }
}

/** Estrella con halo que palpita. */
fun DrawScope.glowingStar(center: Offset, radius: Float, phase: Float, pulse: Float, alpha: Float = 1f) {
    val beat = 1f + pulse * 0.25f * sin(phase * 2f)
    val glow = radius * (2.2f + pulse * 0.8f * (0.5f + 0.5f * sin(phase * 2f)))
    drawCircle(
        Brush.radialGradient(listOf(Night.Gold.copy(alpha = 0.55f * alpha), Night.Gold.copy(alpha = 0.12f * alpha), Color.Transparent), center, glow),
        glow, center,
    )
    drawStar(center, radius * beat, Color(0xFFFFE08A).copy(alpha = alpha), glow = false)
    drawCircle(Color.White.copy(alpha = 0.85f * alpha), radius * 0.18f, center)
}
