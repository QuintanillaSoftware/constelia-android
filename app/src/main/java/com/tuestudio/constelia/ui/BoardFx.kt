package com.tuestudio.constelia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cielo reactivo (v1.0.0): efectos que viven ENCIMA del tablero.
 *
 * - Estrella bien puesta: un anillo de luz sale de la casilla y sus 8 vecinas titilan.
 * - Estrella que rompe una regla: una nube pasa sobre las estrellas en conflicto.
 * - Estrella fugaz: pasa cada pocos segundos y al cerrar una zona; cada 5 atrapadas activan «Verificar».
 *
 * Las posiciones van de 0 a 1 sobre la cuadrícula (sin el marco de las culturas).
 * Solo se anima mientras hay algún efecto: sin efectos, no gasta batería.
 */
class BoardFx {
    private class Effect(val kind: Int, val cell: Int, val cells: IntArray, val start: Float, val dur: Float,
                         val x: Float = 0f, val y: Float = 0f, val seed: Int = 0)

    class Shooting(val from: Offset, val to: Offset, val start: Float, val dur: Float)

    private val t0 = System.nanoTime()
    private val effects = mutableStateListOf<Effect>()
    var shooting by mutableStateOf<Shooting?>(null)
        private set
    /** Cambia cada vez que llega un efecto nuevo (despierta la animación). */
    var version by mutableIntStateOf(0)
        private set
    /** Se llama si la estrella fugaz se va sin que nadie la atrape. */
    var onMissed: (() -> Unit)? = null

    fun now(): Float = (System.nanoTime() - t0) / 1_000_000_000f

    fun clear() { effects.clear(); shooting = null; version++ }

    fun twinkle(cell: Int) { effects += Effect(KIND_TWINKLE, cell, IntArray(0), now(), 1.1f); version++ }

    fun cloud(cells: Collection<Int>) {
        if (cells.isEmpty()) return
        effects += Effect(KIND_CLOUD, -1, cells.toIntArray(), now(), 1.9f, seed = cells.sum()); version++
    }

    fun launchShooting(seed: Int) {
        val r = Random(seed)
        val leftToRight = r.nextBoolean()
        val y0 = -0.08f + r.nextFloat() * 0.35f
        val y1 = 0.65f + r.nextFloat() * 0.4f
        val from = Offset(if (leftToRight) -0.12f else 1.12f, y0)
        val to = Offset(if (leftToRight) 1.12f else -0.12f, y1)
        shooting = Shooting(from, to, now(), SHOOTING_S)
        version++
    }

    private fun headOf(s: Shooting, at: Float): Pair<Offset, Float> {
        val p = ((at - s.start) / s.dur).coerceIn(0f, 1f)
        return (s.from + (s.to - s.from) * p) to p
    }

    /** ¿El toque (0..1 sobre la cuadrícula) atrapó la estrella fugaz? */
    fun tryCatch(x: Float, y: Float): Boolean {
        val s = shooting ?: return false
        val (head, p) = headOf(s, now())
        if (p >= 1f) return false
        // Se perdona un poco: también vale tocar justo detrás de la cabeza.
        val dir = (s.to - s.from).let { it / it.getDistance() }
        val near = (0..3).any { k -> ((head - dir * (k * 0.05f)) - Offset(x, y)).getDistance() < CATCH_RADIUS }
        if (!near) return false
        burstAt(head)
        return true
    }

    /** Atrapa la que esté pasando, sin importar dónde se toque (TalkBack). */
    fun catchNow(): Boolean {
        val s = shooting ?: return false
        burstAt(headOf(s, now()).first)
        return true
    }

    private fun burstAt(head: Offset) {
        shooting = null
        effects += Effect(KIND_BURST, -1, IntArray(0), now(), 1.2f, head.x, head.y, seed = (head.x * 1000).toInt())
        version++
    }

    /** Limpia lo que ya terminó. Devuelve true si aún hay algo que animar. */
    fun step(at: Float): Boolean {
        effects.removeAll { at - it.start > it.dur }
        shooting?.let { s ->
            if (at - s.start > s.dur) { shooting = null; onMissed?.invoke() }
        }
        return effects.isNotEmpty() || shooting != null
    }

    fun draw(scope: DrawScope, n: Int, insetFrac: Float, at: Float) = with(scope) {
        val inset = size.width * insetFrac
        val side = size.width - 2 * inset
        val cs = side / n
        translate(inset, inset) {
            for (e in effects) {
                val p = ((at - e.start) / e.dur).coerceIn(0f, 1f)
                when (e.kind) {
                    KIND_TWINKLE -> drawTwinkle(e.cell, n, cs, p)
                    KIND_CLOUD -> for (c in e.cells) drawCloud(c, n, cs, p, e.seed + c)
                    KIND_BURST -> drawBurst(Offset(e.x * side, e.y * side), cs, p, e.seed)
                }
            }
            shooting?.let { s ->
                val (head, p) = headOf(s, at)
                val dir = (s.to - s.from).let { it / it.getDistance() }
                val h = head * side
                val tail = h - dir * (side * 0.28f)
                val fade = if (p > 0.85f) (1f - p) / 0.15f else 1f
                drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFFFF1C9).copy(alpha = 0.95f * fade)), tail, h),
                    tail, h, 3.5f * density, StrokeCap.Round)
                val pulse = 0.8f + 0.2f * sin(at * 14f)
                drawCircle(Brush.radialGradient(listOf(Night.Gold.copy(alpha = 0.6f * fade), Color.Transparent), h, cs * 0.75f), cs * 0.75f, h)
                drawStar(h, cs * 0.22f * pulse, Color.White.copy(alpha = fade), glow = false)
            }
        }
    }

    private fun DrawScope.drawTwinkle(cell: Int, n: Int, cs: Float, p: Float) {
        val r = cell / n; val c = cell % n
        val center = Offset(c * cs + cs / 2, r * cs + cs / 2)
        // Anillo que se expande desde la estrella.
        drawCircle(Night.Gold.copy(alpha = 0.7f * (1f - p)), cs * (0.35f + 1.4f * p), center, style = Stroke(2.5f * density * (1f - p) + 0.5f))
        // Las vecinas titilan, una tras otra en ronda.
        var k = 0
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val rr = r + dr; val cc = c + dc
            k++
            if (rr !in 0 until n || cc !in 0 until n) continue
            val local = ((p - k * 0.04f) / 0.6f).coerceIn(0f, 1f)
            if (local <= 0f || local >= 1f) continue
            val a = sin(local * PI).toFloat()
            val o = Offset(cc * cs + cs / 2, rr * cs + cs / 2)
            drawStar(o, cs * 0.16f * a, Color(0xFFFFF1C9).copy(alpha = 0.9f * a), glow = false)
            drawCircle(Night.Gold.copy(alpha = 0.18f * a), cs * 0.32f, o)
        }
    }

    private fun DrawScope.drawCloud(cell: Int, n: Int, cs: Float, p: Float, seed: Int) {
        val r = cell / n; val c = cell % n
        val env = when { p < 0.15f -> p / 0.15f; p > 0.7f -> (1f - p) / 0.3f; else -> 1f }
        val drift = cs * 0.25f * p
        val base = Offset(c * cs + cs / 2 + drift - cs * 0.12f, r * cs + cs / 2)
        val rnd = Random(seed)
        repeat(4) {
            val o = base + Offset((rnd.nextFloat() - 0.5f) * cs * 0.6f, (rnd.nextFloat() - 0.5f) * cs * 0.35f)
            val rad = cs * (0.26f + rnd.nextFloat() * 0.14f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF9AA3C2).copy(alpha = 0.75f * env), Color(0xFF6B7396).copy(alpha = 0f)), o, rad), rad, o)
        }
    }

    private fun DrawScope.drawBurst(c: Offset, cs: Float, p: Float, seed: Int) {
        val rnd = Random(seed)
        val a = 1f - p
        drawCircle(Night.Gold.copy(alpha = 0.8f * a), cs * (0.3f + 1.8f * p), c, style = Stroke(3f * density * a + 0.5f))
        repeat(12) { k ->
            val ang = (k / 12f) * 2f * PI.toFloat() + rnd.nextFloat() * 0.3f
            val d = cs * (0.4f + 1.6f * p) * (0.8f + rnd.nextFloat() * 0.4f)
            val o = c + Offset(cos(ang) * d, sin(ang) * d)
            drawStar(o, cs * 0.12f * a, Color(0xFFFFF1C9).copy(alpha = a), glow = false)
        }
    }

    companion object {
        private const val KIND_TWINKLE = 0
        private const val KIND_CLOUD = 1
        private const val KIND_BURST = 2
        const val SHOOTING_S = 3.6f
        const val CATCH_RADIUS = 0.13f
    }
}

/** Capa de efectos encima del tablero. No recibe toques: el tablero se los pasa con [BoardFx.tryCatch]. */
@Composable
fun BoardFxLayer(fx: BoardFx, n: Int, insetFrac: Float, modifier: Modifier = Modifier) {
    var frame by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(fx, fx.version) {
        while (true) {
            val at = withFrameNanos { fx.now() }
            frame = at
            if (!fx.step(at)) break
        }
    }
    Canvas(modifier) { fx.draw(this, n, insetFrac, frame) }
}
