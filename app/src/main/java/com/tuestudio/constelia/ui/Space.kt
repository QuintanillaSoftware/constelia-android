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
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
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

/** Grano de polvo de la Vía Láctea: posición a lo largo de la franja y de través. */
private class Grain(val along: Float, val across: Float, val r: Float, val phase: Float)

/** Ancho (en grados) de la porción de bóveda que se ve: las estrellas dan la vuelta dentro de ella. */
private const val SKY_WINDOW_DEG = 64f

private val starTints = listOf(Color(0xFFDDE4FF), Color(0xFFFFE3B0), Color(0xFFB8D8FF), Color(0xFFFFC9D6))

/** Reloj por defecto (cuando el cielo se dibuja fuera de la app, p. ej. al exportar imágenes). */
internal val DefaultSkyTime: State<Float> = androidx.compose.runtime.mutableStateOf(0f)

/**
 * Cielo en movimiento (v1.1.0, "Cosmos"): el fondo de TODAS las pantallas.
 *
 *  - Tres capas de estrellas que giran con la HORA REAL alrededor del polo celeste
 *    (15° por hora, como el cielo de verdad) y se mueven a distinta profundidad
 *    cuando inclinas el teléfono (paralaje).
 *  - Constelaciones reales que se DIBUJAN SOLAS: aparecen sus estrellas una a una,
 *    una pluma de luz traza sus líneas, se lee su nombre y luego se deshacen en polvo.
 *  - Estrellas fugaces (a veces una lluvia de cuatro), un cometa de vez en cuando,
 *    auroras que ondulan, nebulosas que respiran y la Vía Láctea con su polvo.
 *  - De día el cielo NO se vuelve celeste plano: queda un azul profundo de gran altura,
 *    con la corona del Sol girando en la esquina y las constelaciones trazadas en
 *    azul hielo, como en una carta celeste. Al amanecer y atardecer, el horizonte se tiñe.
 *  - Al tocar, las estrellas cercanas se apartan con la onda de luz; al cambiar de
 *    pantalla, el cielo da un salto a la velocidad de la luz.
 *
 * @param calm en el tablero va más tranquilo y tenue para no distraer.
 * @param alive constelaciones completas que pasean por lo alto (v1.10; solo en la portada).
 * @param realTime false = siempre de noche (ajuste "Cielo según la hora real" apagado).
 */
@Composable
fun LivingSky(modifier: Modifier = Modifier.fillMaxSize(), calm: Boolean = false, seed: Int = 11, realTime: Boolean = true, alive: List<Constellation> = emptyList()) {
    val tz = remember { java.util.TimeZone.getDefault() }
    val stars = remember(seed) {
        val rnd = Random(seed)
        List(360) {
            val layer = when { it < 210 -> 0; it < 315 -> 1; else -> 2 }
            SkyStar(
                rnd.nextFloat(), kotlin.math.sqrt(rnd.nextFloat()),
                (0.35f + rnd.nextFloat() * 0.8f) * (1f + layer * 0.9f), layer,
                0.6f + rnd.nextFloat() * 2.2f, rnd.nextFloat() * 6.28f,
                if (rnd.nextInt(4) == 0) 1 + rnd.nextInt(3) else 0,
            )
        }
    }
    val grains = remember(seed) {
        val rnd = Random(seed * 17 + 3)
        List(110) {
            Grain(rnd.nextFloat(), (rnd.nextFloat() + rnd.nextFloat() + rnd.nextFloat() - 1.5f) / 1.5f,
                0.5f + rnd.nextFloat() * 0.9f, rnd.nextFloat() * 6.28f)
        }
    }
    // Para dibujarse solas: figuras oficiales con al menos 4 líneas (se leen mejor).
    val pool = remember { Constellations.all.filter { it.culture == null && it.lines.size >= 4 } }
    val cosmos = LocalCosmos.current
    val provided = LocalSkyTime.current
    val time = if (provided === DefaultSkyTime) rememberSeconds() else provided
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    Canvas(modifier) {
        val tRaw = time.value
        cosmos.step(tRaw)
        val reduce = cosmos.reduce
        // Con movimiento reducido todo va muy despacio (sin saltos, sin fugaces).
        val t = if (reduce) tRaw * 0.12f else tRaw
        val w = size.width; val h = size.height
        val calmF = if (calm) 0.45f else 1f
        val nowMs = System.currentTimeMillis()
        val tzOff = tz.getOffset(nowMs)
        val hour = com.tuestudio.constelia.core.SkyClock.localHour(nowMs, tzOff)
        val day = if (realTime) com.tuestudio.constelia.core.SkyClock.daylight(hour) else 0f
        val dusk = if (realTime) com.tuestudio.constelia.core.SkyClock.twilight(hour) else 0f
        // De día las estrellas siguen ahí (más tenues): el espacio nunca se apaga.
        val starF = if (realTime) (1.15f - 0.55f * day) else 1f
        val tx = cosmos.tiltX * density; val ty = cosmos.tiltY * density
        fun par(depthDp: Float) = Offset(-tx * depthDp, ty * depthDp)

        // Fondo: noche profunda -> azul profundo de gran altura (nunca celeste plano).
        drawRect(Brush.verticalGradient(listOf(
            lerp(Color(0xFF03040F), Color(0xFF071534), day),
            lerp(Color(0xFF0A0F2C), Color(0xFF0D2650), day),
            lerp(Color(0xFF141B45), Color(0xFF173B6A), day),
        )))
        // Resplandor del amanecer (dorado) o del atardecer (rosa anaranjado) en el horizonte.
        if (dusk > 0.01f) {
            val warm = if (com.tuestudio.constelia.core.SkyClock.isDawn(hour)) Color(0xFFFFB46B) else Color(0xFFFF7A6B)
            val c = Offset(w * 0.5f, h * 1.05f)
            drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = 0.42f * dusk * calmF), Color.Transparent), c, h * 0.75f), h * 0.75f, c)
        }
        // Corona del Sol, de día: rayos que giran despacio desde la esquina.
        if (day > 0.05f) {
            val sc = Offset(w * 0.1f, -h * 0.03f) + par(4f)
            val sr = w * 0.85f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1D0).copy(alpha = 0.30f * day * calmF), Color(0xFF7FB8FF).copy(alpha = 0.08f * day), Color.Transparent), sc, sr), sr, sc)
            val rays = 14
            for (k in 0 until rays) {
                val ang = (k * 2f * PI.toFloat() / rays) + t * 0.02f
                val pulse = 0.5f + 0.5f * sin(t * 0.6f + k * 1.7f)
                val end = sc + Offset(kotlin.math.cos(ang), kotlin.math.sin(ang)) * (w * (0.7f + 0.25f * pulse))
                drawLine(Brush.linearGradient(listOf(Color(0xFFFFF6E0).copy(alpha = 0.10f * day * calmF * (0.5f + pulse)), Color.Transparent), sc, end),
                    sc, end, (10f + 10f * pulse) * density)
            }
        }

        // Nebulosas que respiran y se desplazan lentamente
        val b1 = 0.8f + 0.2f * sin(t * 0.21f)
        val b2 = 0.8f + 0.2f * sin(t * 0.17f + 2f)
        val b3 = 0.8f + 0.2f * sin(t * 0.13f + 4f)
        val nebF = calmF * (1f - 0.35f * day)
        val np = par(5f)
        nebula(Offset(w * (0.22f + 0.05f * sin(t * 0.03f)), h * 0.24f) + np, w * 0.75f * b1, Color(0xFF6A3FA0), 0.28f * nebF)
        nebula(Offset(w * (0.85f + 0.04f * sin(t * 0.025f + 1f)), h * 0.58f) + np, w * 0.65f * b2, Color(0xFF1E7A9C), 0.26f * nebF)
        nebula(Offset(w * 0.4f, h * (0.92f + 0.03f * sin(t * 0.02f))) + np, w * 0.55f * b3, Color(0xFF8C3B6A), 0.24f * nebF)

        // Auroras: cortinas de luz que ondulan arriba (más vivas de noche).
        if (!calm) {
            val aur = 1f - 0.45f * day
            aurora(t, w, h, h * 0.10f, Color(0xFF5CF2C0), 0.11f * aur, 0f, par(8f))
            aurora(t, w, h, h * 0.15f, Color(0xFF9B7BFF), 0.09f * aur, 2.3f, par(10f))
        }

        // Vía Láctea que ondula muy despacio, con su polvo de estrellas
        val sway = 0.05f * sin(t * 0.04f)
        val mw = par(7f)
        val a = Offset(0f, h * (0.82f + sway)) + mw; val bEnd = Offset(w, h * (0.08f - sway)) + mw
        // Franja suave: el degradado va DE TRAVÉS de la franja, así no tiene bordes duros.
        run {
            val dir = bEnd - a
            val len = dir.getDistance().coerceAtLeast(1f)
            val nrm = Offset(-dir.y / len, dir.x / len)
            val mid = (a + bEnd) / 2f
            val half = w * 0.24f
            val mwA = 0.13f * (1f - 0.5f * day)
            drawLine(
                Brush.linearGradient(listOf(Color.Transparent, Color(0xFFC8D2FF).copy(alpha = mwA), Color.Transparent), mid - nrm * half, mid + nrm * half),
                a - dir * 0.1f, bEnd + dir * 0.1f, half * 2f,
            )
        }
        run {
            val dir = bEnd - a
            val len = dir.getDistance().coerceAtLeast(1f)
            val nrm = Offset(-dir.y / len, dir.x / len)
            for (g in grains) {
                val p = a + dir * g.along + nrm * (g.across * w * 0.16f)
                val tw = 0.5f + 0.5f * sin(t * 1.3f + g.phase)
                drawCircle(Color(0xFFE6E9FF).copy(alpha = (0.10f + 0.30f * tw) * starF * calmF.coerceAtLeast(0.6f)), g.r * density * 0.6f, p)
            }
        }

        // La Luna, en su fase real, de noche y en el crepúsculo (no en el tablero).
        if (realTime && !calm && day < 0.75f) {
            drawMoon(Offset(w * 0.82f, h * 0.085f) + par(12f), 13f * density,
                com.tuestudio.constelia.core.SkyClock.moonPhase(nowMs), 1f - day / 0.75f)
        }

        // Salto a la velocidad de la luz (al cambiar de pantalla)
        val warp = cosmos.warpLevel()
        val wc = Offset(w * 0.5f, h * 0.42f)
        if (warp > 0f) {
            val wr = h * 0.6f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFCFE4FF).copy(alpha = 0.16f * warp), Color.Transparent), wc, wr), wr, wc)
        }

        // Bóveda que gira alrededor del polo celeste (arriba, fuera de la pantalla).
        val pole = Offset(w * 0.5f, -h * 0.55f)
        val rMin = h * 0.50f
        val rMax = kotlin.math.hypot(w * 0.62f, h * 1.6f)
        val base = if (realTime) com.tuestudio.constelia.core.SkyClock.skyAngleDeg(nowMs, tzOff) else 0f
        val layerDrift = floatArrayOf(0.10f, 0.22f, 0.45f) // grados por segundo
        val layerDepth = floatArrayOf(5f, 13f, 26f)          // dp de paralaje
        val toRad = (PI / 180.0).toFloat()
        val ripples = cosmos.ripples
        val band = 30f * density
        for (s in stars) {
            val deg = base + t * layerDrift[s.layer] * calmF + s.u * SKY_WINDOW_DEG
            val local = (deg % SKY_WINDOW_DEG) - SKY_WINDOW_DEG / 2f // -32..32 respecto a "abajo"
            val ang = (90f - local) * toRad
            val rad = rMin + (rMax - rMin) * s.v
            var p = Offset(pole.x + rad * kotlin.math.cos(ang), pole.y + rad * kotlin.math.sin(ang)) + par(layerDepth[s.layer])
            if (p.x < -30f || p.x > w + 30f || p.y < -30f || p.y > h + 30f) continue
            var boost = 0f
            // La onda del toque aparta y enciende las estrellas cercanas (como una lente).
            for (r in ripples) {
                val e = tRaw - r.born
                if (e < 0f || e > 0.9f) continue
                val x = e / 0.9f
                val rr = (8f + 110f * (1f - (1f - x) * (1f - x) * (1f - x))) * density
                val d = p - r.p
                val dist = d.getDistance()
                val off = kotlin.math.abs(dist - rr)
                if (off < band && dist > 0.5f) {
                    val k = (1f - off / band) * (1f - x)
                    p += d * (k * 12f * density / dist)
                    boost = kotlin.math.max(boost, k)
                }
            }
            val tw = 0.5f + 0.5f * sin(t * s.speed + s.phase)
            val alpha = (((0.2f + 0.7f * tw) * (if (s.layer == 0) 0.7f else 1f) * starF) + boost).coerceIn(0f, 1f)
            val c = starTints[s.tint]
            if (warp > 0f) {
                // Estela radial: las estrellas se estiran hacia el borde (o hacia el centro al regresar).
                val d = p - wc
                val dl = d.getDistance().coerceAtLeast(1f)
                val dirW = d / dl
                val len = warp * (s.layer + 1) * 26f * density * (0.4f + dl / h)
                val p2 = if (cosmos.warpForward) p + dirW * len else p - dirW * (len * 0.6f)
                drawLine(c.copy(alpha = (alpha * 0.9f).coerceAtMost(1f)), p, p2, s.r * density * 0.7f, StrokeCap.Round)
            }
            if (s.layer == 2 && starF > 0.35f) {
                // Estrellas cercanas: con halo y destello en cruz
                val tn = (tw * starF.coerceAtMost(1f) + boost).coerceAtMost(1.3f)
                val gr = s.r * density * (2.5f + 1.5f * tn)
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = (0.35f * tn).coerceAtMost(1f)), Color.Transparent), p, gr), gr, p)
                val l = s.r * density * (2f + 3f * tn)
                drawLine(c.copy(alpha = (0.5f * tn).coerceAtMost(1f)), p - Offset(l, 0f), p + Offset(l, 0f), 1f)
                drawLine(c.copy(alpha = (0.5f * tn).coerceAtMost(1f)), p - Offset(0f, l), p + Offset(0f, l), 1f)
            }
            drawCircle(c.copy(alpha = alpha), s.r * density * (0.75f + 0.5f * boost), p)
        }

        // Constelaciones que se dibujan solas (dos a la vez, desfasadas).
        if (!calm && pool.isNotEmpty()) {
            val ink = lerp(Night.Line, Color(0xFF9FDBFF), day)   // de día, azul hielo de carta celeste
            val cyc = 15f
            for (slot in 0 until 2) {
                val tt = t + slot * (cyc / 2f) + seed
                val k = kotlin.math.floor(tt / cyc).toInt()
                val e = tt - k * cyc
                val rnd = Random(k * 92821 + slot * 131 + seed)
                val cons = pool[rnd.nextInt(pool.size)]
                val side = w * (0.46f + rnd.nextFloat() * 0.16f)
                val ax = rnd.nextFloat() * (w - side)
                val ay = if (slot == 0) h * (0.05f + rnd.nextFloat() * 0.28f) else h * (0.50f + rnd.nextFloat() * 0.26f)
                val area = Offset(ax, ay) + par(18f)
                val center = area + Offset(side / 2f, side / 2f)
                rotate(degrees = sin(t * 0.07f + slot) * 7f, pivot = center) {
                    selfDrawingConstellation(cons, area, side, e, t, ink, 0.5f - 0.1f * day, measurer)
                }
            }
        }

        // v1.10: las constelaciones que completó el jugador pasean por su cielo.
        if (!calm) strollingCreature(alive, tRaw, reduce)

        // Cometa: cruza despacio cada ~45 s con su cola larga.
        if (!calm && !reduce) {
            val cp = 45f
            val ck = kotlin.math.floor(t / cp).toInt()
            val ce = t - ck * cp
            if (ce < 10f) {
                val rnd = Random(ck * 4421 + seed)
                val x = ce / 10f
                val fromLeft = rnd.nextBoolean()
                val y0 = h * (0.08f + rnd.nextFloat() * 0.25f)
                val sx = if (fromLeft) -w * 0.2f else w * 1.2f
                val ex = if (fromLeft) w * 1.2f else -w * 0.2f
                val head = Offset(sx + (ex - sx) * x, y0 + h * 0.10f * x + sin(x * 3f) * h * 0.02f)
                val back = Offset(if (fromLeft) -1f else 1f, -0.25f)
                val fade = sin(x * PI.toFloat())
                val tail = head + back * (w * 0.35f)
                drawLine(Brush.linearGradient(listOf(Color(0xFFBFE6FF).copy(alpha = 0.45f * fade), Color.Transparent), head, tail), head, tail, 7f * density, StrokeCap.Round)
                val tail2 = head + Offset(back.x, back.y - 0.18f) * (w * 0.28f)
                drawLine(Brush.linearGradient(listOf(Color(0xFFFFE9C2).copy(alpha = 0.35f * fade), Color.Transparent), head, tail2), head, tail2, 3f * density, StrokeCap.Round)
                val hr = 9f * density
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * fade), Color(0xFF9FDBFF).copy(alpha = 0.3f * fade), Color.Transparent), head, hr), hr, head)
            }
        }

        // Estrellas fugaces: cada pocos segundos, a veces una lluvia de cuatro.
        if (!reduce) {
            val period = if (calm) 14f else 3.4f
            val slot = kotlin.math.floor(t / period).toInt()
            val local = t - slot * period
            val rnd = Random(slot * 7919 + seed)
            val shower = !calm && rnd.nextInt(6) == 0
            val sx0 = w * (0.25f + rnd.nextFloat() * 0.75f)
            val sy0 = h * (rnd.nextFloat() * 0.45f)
            val ang = 2.45f + rnd.nextFloat() * 0.35f // hacia abajo-izquierda
            val count = if (shower) 4 else 1
            for (i in 0 until count) {
                val li = local - i * 0.22f
                if (li < 0f || li > 1.1f) continue
                val off = Offset(i * 38f * density, -i * 22f * density)
                shootingStar(Offset(sx0, sy0) + off, ang, li / 1.1f, w, calmF * (1f - 0.25f * day))
            }
        }
    }
}

/** Una estrella fugaz: cabeza brillante, cola degradada y migas que titilan. */
private fun DrawScope.shootingStar(start: Offset, ang: Float, prog: Float, w: Float, alpha: Float) {
    val dir = Offset(kotlin.math.cos(ang), kotlin.math.sin(ang))
    val head = start + dir * (w * 0.6f * prog)
    val tailLen = w * 0.22f * (1f - kotlin.math.abs(prog * 2f - 1f) * 0.6f)
    val tail = head - dir * tailLen
    val fade = (1f - prog) * alpha
    drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFCFE4FF).copy(alpha = 0.5f * fade), Color.White.copy(alpha = 0.95f * fade)), tail, head),
        tail, head, 2.4f * density, StrokeCap.Round)
    val hr = 7f * density
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = fade), Color(0xFFF2C14E).copy(alpha = 0.35f * fade), Color.Transparent), head, hr), hr, head)
    for (k in 1..5) {
        val q = head - dir * (tailLen * (0.2f + 0.17f * k)) + Offset(-dir.y, dir.x) * (sin(k * 2.3f + prog * 30f) * 3f * density)
        drawCircle(Color(0xFFFFF1C9).copy(alpha = fade * (0.7f - k * 0.11f) * (0.5f + 0.5f * sin(prog * 40f + k))), 1.1f * density, q)
    }
}

/**
 * Cortina de aurora: muchas franjas finas que se solapan y cambian de brillo y
 * largo con suavidad, así se ve como una cinta continua que ondula.
 */
private fun DrawScope.aurora(t: Float, w: Float, h: Float, y: Float, color: Color, alpha: Float, ph: Float, shift: Offset) {
    if (alpha <= 0.005f) return
    val n = 40
    val step = (w + 40f) / (n - 1)
    for (i in 0 until n) {
        val x = -20f + i * step + shift.x
        val top = y + shift.y + sin(i * 0.26f + t * 0.35f + ph) * h * 0.035f + sin(i * 0.11f - t * 0.21f + ph) * h * 0.02f
        val glow = 0.55f + 0.45f * sin(i * 0.22f - t * 0.6f + ph)
        val edge = kotlin.math.min(1f, kotlin.math.min(i, n - 1 - i) / 6f) // se desvanece en los extremos
        val len = h * (0.11f + 0.04f * sin(i * 0.18f + t * 0.4f + ph))
        drawLine(
            Brush.verticalGradient(listOf(color.copy(alpha = alpha * glow * edge), color.copy(alpha = alpha * 0.35f * glow * edge), Color.Transparent), top, top + len),
            Offset(x, top), Offset(x, top + len), step * 1.6f,
        )
    }
}

/**
 * Una constelación que se dibuja sola en [e] segundos de su ciclo de 15:
 *  0–1,4 s aparecen las estrellas · 1,2–6 s una pluma de luz traza las líneas ·
 *  se lee el nombre · 10,5–12,5 s se deshace en polvo que sube · luego, nada.
 */
private fun DrawScope.selfDrawingConstellation(
    cons: Constellation, area: Offset, side: Float, e: Float, t: Float, ink: Color, maxAlpha: Float,
    measurer: androidx.compose.ui.text.TextMeasurer,
) {
    if (e > 12.5f) return
    val fadeOut = if (e > 10.5f) 1f - (e - 10.5f) / 2f else 1f
    val alpha = maxAlpha * fadeOut
    val rise = if (e > 10.5f) (e - 10.5f) * 14f * density else 0f
    val pts = cons.points.mapIndexed { k, (x, y) ->
        Offset(area.x + x * side, area.y + y * side - rise * (0.6f + 0.4f * sin(k * 1.9f)))
    }
    val n = pts.size
    val appearStep = (1.4f / n).coerceAtMost(0.18f)
    val lineStart = 1.2f
    val lineDur = (4.8f / cons.lines.size).coerceAtMost(0.6f)
    val linesEnd = lineStart + lineDur * cons.lines.size
    // Líneas, con pluma de luz en la que se está trazando
    cons.lines.forEachIndexed { i, (ia, ib) ->
        val f = ((e - lineStart - i * lineDur) / lineDur).coerceIn(0f, 1f)
        if (f <= 0f) return@forEachIndexed
        val pa = pts[ia]; val pb = pts[ib]
        val pe = pa + (pb - pa) * f
        drawLine(ink.copy(alpha = alpha * 0.7f), pa, pe, 1.4f * density, StrokeCap.Round)
        if (f < 1f) {
            val gr = 9f * density
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = alpha * 1.3f.coerceAtMost(1f)), ink.copy(alpha = alpha * 0.6f), Color.Transparent), pe, gr), gr, pe)
        }
    }
    // Estrellas que aparecen con un pequeño rebote
    pts.forEachIndexed { k, p ->
        val x = ((e - k * appearStep) / 0.45f).coerceIn(0f, 1f)
        if (x <= 0f) return@forEachIndexed
        val back = 1f + 2.2f * (x - 1f) * (x - 1f) * (x - 1f) + 1.2f * (x - 1f) * (x - 1f) // rebote
        val tw = 0.65f + 0.35f * sin(t * 1.8f + k * 1.3f)
        val r = 3.4f * density * back * tw
        if (r < 0.5f) return@forEachIndexed
        drawCircle(Brush.radialGradient(listOf(ink.copy(alpha = (alpha * tw).coerceAtMost(1f)), Color.Transparent), p, r * 4f), r * 4f, p)
        drawCircle(Color(0xFFFFF6DF).copy(alpha = (alpha * 1.6f).coerceAtMost(1f)), r * 0.55f, p)
    }
    // Nombre, cuando la figura está completa
    val ne = e - linesEnd
    if (ne > 0f) {
        val na = (ne / 0.8f).coerceIn(0f, 1f) * alpha * 0.85f
        val layout = measurer.measure(
            cons.name.uppercase(),
            androidx.compose.ui.text.TextStyle(fontFamily = Cinzel, fontSize = 12.sp, letterSpacing = 4.sp, color = ink),
        )
        val minY = pts.maxOf { it.y }
        val cx = pts.sumOf { it.x.toDouble() }.toFloat() / n
        val tl = Offset(cx - layout.size.width / 2f, minY + 14f * density + (1f - (ne / 0.8f).coerceIn(0f, 1f)) * 6f * density)
        if (na > 0.01f) drawText(layout, topLeft = tl, alpha = na.coerceIn(0f, 1f))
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
            letterSpacing = 6.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, textAlign = TextAlign.Center,
            brush = Brush.linearGradient(
                listOf(Night.Gold, Color(0xFFFFF6D8), Night.Gold),
                start = Offset(x * 900f - 160f, 0f), end = Offset(x * 900f + 160f, 60f),
            ),
            shadow = androidx.compose.ui.graphics.Shadow(Night.Gold.copy(alpha = 0.55f + 0.25f * sin(t * 1.6f)), Offset.Zero, 18f),
        ),
    )
}
