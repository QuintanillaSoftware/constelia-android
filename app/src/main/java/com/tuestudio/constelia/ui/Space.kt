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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    if (radius < 0.5f || alpha <= 0f) return // un degradado de radio 0 cierra la app
    val beat = 1f + pulse * 0.25f * sin(phase * 2f)
    val glow = radius * (2.2f + pulse * 0.8f * (0.5f + 0.5f * sin(phase * 2f)))
    drawCircle(
        Brush.radialGradient(listOf(Night.Gold.copy(alpha = 0.55f * alpha), Night.Gold.copy(alpha = 0.12f * alpha), Color.Transparent), center, glow),
        glow, center,
    )
    drawStar(center, radius * beat, Color(0xFFFFE08A).copy(alpha = alpha), glow = false)
    drawCircle(Color.White.copy(alpha = 0.85f * alpha), radius * 0.18f, center)
}

// =====================================================================
// Cielo vivo (v0.4.0): fondo animado de TODAS las pantallas
// =====================================================================

/** Segundos que pasan sin parar, cuadro a cuadro (para movimientos continuos). */
@Composable
fun rememberSeconds(): State<Float> = produceState(0f) {
    val start = withFrameNanos { it }
    while (true) {
        withFrameNanos { now -> value = (now - start) / 1_000_000_000f }
    }
}

/** Estrella de la bóveda: ángulo (0..1 dentro de la ventana visible) y distancia al polo (0..1). */
private class SkyStar(
    val u: Float, val v: Float, val r: Float, val layer: Int,
    val speed: Float, val phase: Float, val tint: Int,
)

/** Ancho (en grados) de la porción de bóveda que se ve: las estrellas dan la vuelta dentro de ella. */
private const val SKY_WINDOW_DEG = 64f

private class Drifter(val cons: Constellation, val y: Float, val size: Float, val speed: Float, val offset: Float, val spin: Float)

private val starTints = listOf(Color(0xFFDDE4FF), Color(0xFFFFE3B0), Color(0xFFB8D8FF), Color(0xFFFFC9D6))

/**
 * Cielo en movimiento: tres capas de estrellas, nebulosas que respiran,
 * constelaciones tenues que cruzan el cielo girando despacio y estrellas fugaces.
 *
 * v1.0.0, "el cielo gira contigo": las estrellas giran alrededor del polo celeste
 * (arriba, fuera de la pantalla) según la HORA REAL del teléfono, 15° por hora como
 * el cielo de verdad. De día el cielo se aclara y las estrellas se apagan; al amanecer
 * y al atardecer el horizonte se tiñe; de noche brillan más y sale la Luna en su fase real.
 *
 * @param calm en el tablero va más tranquilo y tenue para no distraer.
 * @param realTime false = siempre de noche (ajuste "Cielo según la hora real" apagado).
 */
@Composable
fun LivingSky(modifier: Modifier = Modifier.fillMaxSize(), calm: Boolean = false, seed: Int = 11, realTime: Boolean = true) {
    val tz = remember { java.util.TimeZone.getDefault() }
    val stars = remember(seed) {
        val rnd = Random(seed)
        List(340) {
            val layer = when { it < 200 -> 0; it < 300 -> 1; else -> 2 }
            SkyStar(
                rnd.nextFloat(), kotlin.math.sqrt(rnd.nextFloat()),
                (0.35f + rnd.nextFloat() * 0.8f) * (1f + layer * 0.9f), layer,
                0.6f + rnd.nextFloat() * 2.2f, rnd.nextFloat() * 6.28f,
                if (rnd.nextInt(4) == 0) 1 + rnd.nextInt(3) else 0,
            )
        }
    }
    val drifters = remember(seed) {
        val rnd = Random(seed * 31 + 5)
        val pool = Constellations.all.shuffled(rnd)
        List(3) { k ->
            Drifter(pool[k], 0.12f + 0.3f * k + rnd.nextFloat() * 0.08f, 0.38f + rnd.nextFloat() * 0.14f,
                0.010f + rnd.nextFloat() * 0.008f, rnd.nextFloat(), (rnd.nextFloat() - 0.5f) * 0.05f)
        }
    }
    val seconds = rememberSeconds()
    Canvas(modifier) {
        val t = seconds.value
        val w = size.width; val h = size.height
        val calmF = if (calm) 0.45f else 1f
        val nowMs = System.currentTimeMillis()
        val tzOff = tz.getOffset(nowMs)
        val hour = com.tuestudio.constelia.core.SkyClock.localHour(nowMs, tzOff)
        val day = if (realTime) com.tuestudio.constelia.core.SkyClock.daylight(hour) else 0f
        val dusk = if (realTime) com.tuestudio.constelia.core.SkyClock.twilight(hour) else 0f
        // De noche las estrellas brillan un poco más; de día casi desaparecen.
        val starF = if (realTime) (1.15f - 0.85f * day) else 1f
        // Fondo: noche profunda -> azul de día apagado (oscuro a propósito: el texto debe leerse siempre).
        drawRect(Brush.verticalGradient(listOf(
            lerp(Color(0xFF03040F), Color(0xFF14244E), day),
            lerp(Color(0xFF0A0F2C), Color(0xFF223A6E), day),
            lerp(Color(0xFF141B45), Color(0xFF34507F), day),
        )))
        // Resplandor del amanecer (dorado) o del atardecer (rosa anaranjado) en el horizonte.
        if (dusk > 0.01f) {
            val warm = if (com.tuestudio.constelia.core.SkyClock.isDawn(hour)) Color(0xFFFFB46B) else Color(0xFFFF7A6B)
            val c = Offset(w * 0.5f, h * 1.05f)
            drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = 0.42f * dusk * calmF), Color.Transparent), c, h * 0.75f), h * 0.75f, c)
        }

        // Nebulosas que respiran y se desplazan lentamente
        val b1 = 0.8f + 0.2f * sin(t * 0.21f)
        val b2 = 0.8f + 0.2f * sin(t * 0.17f + 2f)
        val b3 = 0.8f + 0.2f * sin(t * 0.13f + 4f)
        val nebF = calmF * (1f - 0.55f * day)
        nebula(Offset(w * (0.22f + 0.05f * sin(t * 0.03f)), h * 0.24f), w * 0.75f * b1, Color(0xFF6A3FA0), 0.26f * nebF)
        nebula(Offset(w * (0.85f + 0.04f * sin(t * 0.025f + 1f)), h * 0.58f), w * 0.65f * b2, Color(0xFF1E7A9C), 0.24f * nebF)
        nebula(Offset(w * 0.4f, h * (0.92f + 0.03f * sin(t * 0.02f))), w * 0.55f * b3, Color(0xFF8C3B6A), 0.22f * nebF)

        // Vía Láctea que ondula muy despacio
        val sway = 0.05f * sin(t * 0.04f)
        val a = Offset(0f, h * (0.82f + sway)); val bEnd = Offset(w, h * (0.08f - sway))
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0x26C8D2FF).copy(alpha = 0.15f * (1f - 0.8f * day)), Color.Transparent), a, bEnd),
            a, bEnd, w * 0.38f)

        // La Luna, en su fase real, de noche y en el crepúsculo (no en el tablero).
        if (realTime && !calm && day < 0.75f) {
            drawMoon(Offset(w * 0.82f, h * 0.085f), 13f * density,
                com.tuestudio.constelia.core.SkyClock.moonPhase(nowMs), 1f - day / 0.75f)
        }

        // Bóveda que gira alrededor del polo celeste (arriba, fuera de la pantalla).
        // Ángulo = hora real (15° por hora) + una deriva lenta por capa que da profundidad.
        val pole = Offset(w * 0.5f, -h * 0.55f)
        val rMin = h * 0.50f
        val rMax = kotlin.math.hypot(w * 0.62f, h * 1.6f)
        val base = if (realTime) com.tuestudio.constelia.core.SkyClock.skyAngleDeg(nowMs, tzOff) else 0f
        val layerDrift = floatArrayOf(0.10f, 0.22f, 0.45f) // grados por segundo
        val toRad = (PI / 180.0).toFloat()
        for (s in stars) {
            val deg = base + t * layerDrift[s.layer] * calmF + s.u * SKY_WINDOW_DEG
            val local = (deg % SKY_WINDOW_DEG) - SKY_WINDOW_DEG / 2f // -32..32 respecto a "abajo"
            val ang = (90f - local) * toRad
            val rad = rMin + (rMax - rMin) * s.v
            val p = Offset(pole.x + rad * kotlin.math.cos(ang), pole.y + rad * kotlin.math.sin(ang))
            if (p.x < -20f || p.x > w + 20f || p.y < -20f || p.y > h + 20f) continue
            val tw = 0.5f + 0.5f * sin(t * s.speed + s.phase)
            val alpha = ((0.2f + 0.7f * tw) * (if (s.layer == 0) 0.7f else 1f) * starF).coerceIn(0f, 1f)
            val c = starTints[s.tint]
            if (s.layer == 2 && starF > 0.35f) {
                // Estrellas cercanas: con halo y destello en cruz (de día no se ven)
                val tn = tw * starF.coerceAtMost(1f)
                val gr = s.r * density * (2.5f + 1.5f * tn)
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.35f * tn), Color.Transparent), p, gr), gr, p)
                val l = s.r * density * (2f + 3f * tn)
                drawLine(c.copy(alpha = 0.5f * tn), p - Offset(l, 0f), p + Offset(l, 0f), 1f)
                drawLine(c.copy(alpha = 0.5f * tn), p - Offset(0f, l), p + Offset(0f, l), 1f)
            }
            drawCircle(c.copy(alpha = alpha), s.r * density * 0.75f, p)
        }

        // Constelaciones tenues que cruzan el cielo, girando poquito
        if (!calm && day < 0.85f) {
            drifters.forEachIndexed { k, d ->
                val side = w * d.size
                val travel = w + side * 2f
                val x = ((d.offset + t * d.speed) % 1f) * travel - side
                val area = Offset(x, h * d.y - side / 2)
                val center = area + Offset(side / 2, side / 2)
                val life = 0.5f + 0.5f * sin(t * 0.35f + k * 2.1f) // aparecen y se desvanecen
                rotate(degrees = t * d.spin * 57f + k * 20f, pivot = center) {
                    faintConstellation(d.cons, area, side, t + k, (0.18f + 0.30f * life) * (1f - day))
                }
            }
        }

        // Estrella fugaz cada pocos segundos (en el tablero, muy de vez en cuando)
        val period = if (calm) 14f else 5.5f
        val slot = kotlin.math.floor(t / period).toInt()
        val local = t - slot * period
        if (local < 1.1f && day < 0.5f) {
            val rnd = Random(slot * 7919 + seed)
            val sx = w * (0.25f + rnd.nextFloat() * 0.75f)
            val sy = h * (rnd.nextFloat() * 0.45f)
            val ang = 2.45f + rnd.nextFloat() * 0.35f // hacia abajo-izquierda
            val dir = Offset(kotlin.math.cos(ang), kotlin.math.sin(ang))
            val prog = local / 1.1f
            val head = Offset(sx, sy) + dir * (w * 0.55f * prog)
            val tailLen = w * 0.18f * (1f - kotlin.math.abs(prog * 2f - 1f) * 0.6f)
            val tail = head - dir * tailLen
            val fade = (1f - prog) * calmF
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.9f * fade)), tail, head),
                tail, head, 2.2f * density, StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = fade), 1.8f * density, head)
        }
    }
}

/**
 * Luna con su fase: disco iluminado y una sombra desplazada que deja la parte
 * oscura (creciente: iluminada a la derecha, como se ve desde el hemisferio norte y el trópico).
 */
private fun DrawScope.drawMoon(c: Offset, r: Float, phase: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    val lit = com.tuestudio.constelia.core.SkyClock.moonIllumination(phase)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF4D6).copy(alpha = 0.28f * alpha * (0.3f + lit)), Color.Transparent), c, r * 4f), r * 4f, c)
    val disk = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    clipPath(disk) {
        drawCircle(Color(0xFF2A3050).copy(alpha = 0.9f * alpha), r, c) // parte oscura (se adivina)
        if (lit > 0.02f) {
            drawCircle(Color(0xFFF6EFD8).copy(alpha = alpha), r, c)
            // Sombra: se aleja del disco a medida que la Luna se llena.
            val waxing = phase < 0.5f
            val d = 2f * r * lit
            val sc = c + Offset(if (waxing) -d else d, 0f)
            drawCircle(Color(0xFF1A2040).copy(alpha = 0.96f * alpha), r * 1.02f, sc)
        }
    }
}

private fun DrawScope.nebula(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center, radius), radius, center)
}

/** Constelación tenue para el fondo (líneas finas, estrellas pequeñas que titilan). */
private fun DrawScope.faintConstellation(cons: Constellation, area: Offset, side: Float, t: Float, alpha: Float) {
    val pts = cons.points.map { (x, y) -> Offset(area.x + x * side, area.y + y * side) }
    cons.lines.forEach { (a, b) ->
        drawLine(Night.Line.copy(alpha = alpha * 0.55f), pts[a], pts[b], 1.2f * density, StrokeCap.Round)
    }
    pts.forEachIndexed { k, p ->
        val tw = 0.6f + 0.4f * sin(t * 1.7f + k * 1.3f)
        val r = 3.2f * density * tw
        drawCircle(Brush.radialGradient(listOf(Night.Gold.copy(alpha = alpha * tw), Color.Transparent), p, r * 4f), r * 4f, p)
        drawCircle(Color(0xFFFFF1C9).copy(alpha = (alpha * 2f).coerceAtMost(1f)), r * 0.55f, p)
    }
}

/** Título con brillo que recorre las letras, como luz de estrella. */
@Composable
fun ShimmerTitle(text: String, fontSizeSp: Int = 34, modifier: Modifier = Modifier) {
    val seconds = rememberSeconds()
    val t = seconds.value
    val x = ((t * 0.35f) % 1.6f) - 0.3f
    androidx.compose.material3.Text(
        text, modifier = modifier,
        style = androidx.compose.ui.text.TextStyle(
            fontSize = fontSizeSp.sp, fontFamily = Cinzel,
            letterSpacing = 6.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            brush = Brush.linearGradient(
                listOf(Night.Gold, Color(0xFFFFF6D8), Night.Gold),
                start = Offset(x * 900f - 160f, 0f), end = Offset(x * 900f + 160f, 60f),
            ),
            shadow = androidx.compose.ui.graphics.Shadow(Night.Gold.copy(alpha = 0.55f + 0.25f * sin(t * 1.6f)), Offset.Zero, 18f),
        ),
    )
}
