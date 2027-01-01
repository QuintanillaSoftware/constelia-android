package com.tuestudio.constelia.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.HintState
import com.tuestudio.constelia.core.HintEngine
import com.tuestudio.constelia.core.LogicSolver
import com.tuestudio.constelia.core.Puzzle
import com.tuestudio.constelia.core.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lucero, la estrella guía (v1.10.0): una estrellita con cara que vuela por el
 * tablero y cuenta cada pista en 2 o 3 escenas. Todo se dibuja con código.
 *
 * @param look hacia dónde mira (vector corto, de -1 a 1).
 * @param t segundos, para parpadear y flotar.
 */
fun DrawScope.drawLucero(c: Offset, r: Float, t: Float, look: Offset = Offset.Zero, happy: Boolean = false, still: Boolean = false) {
    if (r <= 0.1f) return
    val bob = if (still) 0f else sin(t * 2.6f) * r * 0.06f
    val o = c + Offset(0f, bob)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.55f), Color.Transparent), o, r * 1.9f), r * 1.9f, o)
    fun body(k: Float) = Path().apply {
        for (i in 0 until 10) {
            val rr = if (i % 2 == 0) r * k else r * k * 0.62f
            val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5
            val p = o + Offset(cos(a) * rr, sin(a) * rr)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    val sway = if (still) 0f else sin(t * 1.7f) * 6f
    rotate(sway, o) {
        // Puntas redondeadas: el borde grueso con esquinas redondas suaviza la estrella.
        val round = Stroke(r * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(body(0.80f), Color(0xFF5A3A00), style = Stroke(r * 0.58f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(body(0.80f), Color(0xFFFFC93C), style = round)
        drawPath(body(0.80f), Color(0xFFFFC93C))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B8), Color(0x00FFF3B8)), o - Offset(r * 0.2f, r * 0.3f), r * 0.75f), r * 0.75f, o - Offset(r * 0.2f, r * 0.3f))
        // Ojos: parpadean cada pocos segundos y miran hacia donde hay que mirar.
        val blink = !still && (t % 3.4f) < 0.13f
        for (side in intArrayOf(-1, 1)) {
            val e = o + Offset(side * r * 0.27f, -r * 0.02f)
            if (blink) drawLine(Color(0xFF3B2500), e - Offset(r * 0.12f, 0f), e + Offset(r * 0.12f, 0f), r * 0.07f, StrokeCap.Round)
            else {
                drawOval(Color.White, e - Offset(r * 0.16f, r * 0.21f), Size(r * 0.32f, r * 0.42f))
                drawCircle(Color(0xFF241500), r * 0.115f, e + Offset(look.x * r * 0.05f, look.y * r * 0.09f))
                drawCircle(Color.White, r * 0.038f, e + Offset(look.x * r * 0.05f - r * 0.04f, look.y * r * 0.09f - r * 0.05f))
            }
            drawCircle(Color(0xFFFF8A65).copy(alpha = 0.55f), r * 0.1f, o + Offset(side * r * 0.5f, r * 0.22f))
        }
        val m = if (happy) r * 0.24f else r * 0.16f
        drawArc(Color(0xFF7A2E00), 15f, 150f, happy, o + Offset(-m, r * 0.12f - m * 0.35f), Size(2 * m, m * 1.5f),
            style = if (happy) androidx.compose.ui.graphics.drawscope.Fill else Stroke(r * 0.07f, cap = StrokeCap.Round))
    }
}

private val GhostX = Color(0xFFFFFFFF)
private val Ray = Color(0xFFFFE38A)

/**
 * Lo que se ve en el tablero mientras Lucero cuenta la pista: se oscurece todo
 * menos lo importante, la luz de las estrellas avanza y deja ✕ a su paso, las
 * casillas posibles laten y, en la última escena, un anillo marca dónde tocar.
 * Con movimiento reducido se ve el final de cada escena, sin animación.
 */
@Composable
fun HintGuideLayer(state: HintState, puzzle: Puzzle, insetFrac: Float, motion: Boolean, miss: Int, modifier: Modifier = Modifier) {
    val n = puzzle.n
    val scene = state.scene
    val seconds = rememberSeconds()
    val grow = remember(state.hint, state.step) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(state.hint, state.step) {
        if (motion) grow.animateTo(1f, tween(if (scene.crossed.isNotEmpty() && scene.targets.isEmpty()) 1700 else 600, easing = LinearEasing))
    }
    // La misma luz ya se vio en la escena anterior: no se repite el barrido.
    val before = state.hint.scenes.getOrNull(state.step - 1)
    val raysDone = before != null && before.crossed == scene.crossed
    val solver = remember(puzzle) { LogicSolver(n, puzzle.regions) }

    // Dónde se para Lucero: junto a la casilla que hay que tocar o sobre lo iluminado.
    val anchor = remember(state.hint, state.step) { guideSpot(scene, n) }
    val fly = remember(state.hint) { Animatable(Offset(0.5f, 1.15f), Offset.VectorConverter) }
    LaunchedEffect(state.hint, state.step) { if (motion) fly.animateTo(anchor.first, tween(650, easing = FastOutSlowInEasing)) else fly.snapTo(anchor.first) }
    val hop = remember { Animatable(0f) }
    LaunchedEffect(miss) { if (miss > 0 && motion) { hop.snapTo(1f); hop.animateTo(0f, tween(700)) } }

    Canvas(modifier) {
        val t = if (motion) seconds.value else 0f
        val inset = size.width * insetFrac
        translate(inset, inset) {
            val side = size.width - 2 * inset
            val cs = side / n
            fun tl(i: Int) = Offset((i % n) * cs, (i / n) * cs)
            fun mid(i: Int) = tl(i) + Offset(cs / 2, cs / 2)
            val g = grow.value
            val lit = (scene.lit + scene.targets).toHashSet()
            val dim = if (state.step == 0) 0.74f * (g * 2f).coerceAtMost(1f) else 0.74f
            for (i in 0 until n * n) if (i !in lit) drawRect(Color(0xFF03040F).copy(alpha = dim), tl(i), Size(cs + 1f, cs + 1f))

            // Borde dorado alrededor de lo iluminado (brilla despacio, no parpadea).
            val glow = 0.75f + 0.25f * sin(t * 2.4f)
            val w = 4.dp.toPx()
            for (pass in 0..1) for (i in lit) {
                val a = tl(i); val r = i / n; val c = i % n
                val col = if (pass == 0) Color.Black.copy(alpha = 0.7f) else Color(0xFFFFE14D).copy(alpha = glow)
                val ww = if (pass == 0) w * 1.7f else w
                if (r == 0 || (i - n) !in lit) drawLine(col, a, a + Offset(cs, 0f), ww, StrokeCap.Round)
                if (r == n - 1 || (i + n) !in lit) drawLine(col, a + Offset(0f, cs), a + Offset(cs, cs), ww, StrokeCap.Round)
                if (c == 0 || (i - 1) !in lit) drawLine(col, a, a + Offset(0f, cs), ww, StrokeCap.Round)
                if (c == n - 1 || (i + 1) !in lit) drawLine(col, a + Offset(cs, 0f), a + Offset(cs, cs), ww, StrokeCap.Round)
            }

            // La luz sale de cada estrella y, al llegar, apaga la casilla con una ✕.
            val reach = if (raysDone) 99f else g * (n * 1.25f)
            for (x in scene.crossed.withIndex()) {
                val i = x.value
                val from = scene.sources.filter { i in solver.seen[it] }.minByOrNull { (mid(it) - mid(i)).getDistance() }
                val dist = if (from != null) (mid(from) - mid(i)).getDistance() / cs else x.index.toFloat() * n / scene.crossed.size
                if (from != null && reach > 0f) {
                    val k = (reach / dist).coerceAtMost(1f)
                    val end = mid(from) + (mid(i) - mid(from)) * k
                    val alpha = if (raysDone) 0.28f else 0.75f
                    drawLine(Brush.linearGradient(listOf(Ray.copy(alpha = alpha), Ray.copy(alpha = alpha * 0.35f)), mid(from), end), mid(from), end, cs * 0.09f, StrokeCap.Round)
                }
                val pop = ((reach - dist) / 0.8f).coerceIn(0f, 1f)
                if (pop > 0f) {
                    val isTarget = i in scene.targets
                    drawRoundRect(Color(0xFF10142E).copy(alpha = 0.62f * pop), tl(i) + Offset(2f, 2f), Size(cs - 4f, cs - 4f), CornerRadius(6.dp.toPx()))
                    val beat = if (isTarget) 1f + 0.16f * sin(t * 4f - (i % n + i / n) * 0.6f) else 1f
                    val d = cs * 0.22f * (1.6f - 0.6f * pop) * beat
                    for (pass in 0..1) {
                        val col = if (pass == 0) Color.Black.copy(alpha = 0.6f * pop) else (if (isTarget) Color(0xFFFFE14D) else GhostX).copy(alpha = 0.95f * pop)
                        val ww = (if (pass == 0) 6.5f else 3.6f) * density
                        drawLine(col, mid(i) + Offset(-d, -d), mid(i) + Offset(d, d), ww, StrokeCap.Round)
                        drawLine(col, mid(i) + Offset(-d, d), mid(i) + Offset(d, -d), ww, StrokeCap.Round)
                    }
                }
            }
            // Las estrellas que iluminan se destacan.
            for (i in scene.sources) drawCircle(Ray.copy(alpha = 0.5f + 0.3f * sin(t * 3f)), cs * 0.47f, mid(i), style = Stroke(2.5f * density))

            // Estrellas fantasma: «aquí podría ir».
            for (i in scene.maybe) {
                val b = 0.9f + 0.14f * sin(t * 3.2f + i)
                drawCircle(Color(0xFF0B1026).copy(alpha = 0.55f), cs * 0.40f, mid(i))
                drawStar(mid(i), cs * 0.33f * b * g, Color(0xFFFFF1B8).copy(alpha = 0.9f))
                drawCircle(Color(0xFFFFF1B8).copy(alpha = 0.8f), cs * 0.40f, mid(i), style = Stroke(1.8f * density))
            }

            // Dónde tocar: una estrella fantasma (si va estrella) y anillos que se cierran sobre la casilla.
            if (scene.targets.isNotEmpty()) {
                val main = if (state.hint.cell in scene.targets) state.hint.cell else scene.targets.first()
                if (state.hint.act == HintEngine.Act.STAR) drawStar(mid(main), cs * (0.30f + 0.04f * sin(t * 4f)), Color(0xFFFFF1B8))
                val one = scene.targets.size == 1
                for (k in 0..1) {
                    val q = if (motion) (t * 0.75f + k * 0.5f) % 1f else k * 0.45f
                    val half = cs * (0.95f - 0.45f * q)
                    val col = (if (state.hint.act == HintEngine.Act.REMOVE) Color(0xFFFF5C7A) else Color(0xFFFFE14D)).copy(alpha = if (one) 0.35f + 0.65f * q else 0.7f * q)
                    drawRoundRect(col, mid(main) - Offset(half, half), Size(2 * half, 2 * half), CornerRadius(10.dp.toPx()), style = Stroke(4.dp.toPx()))
                }
            }
        }
        // Lucero va encima de todo, del tamaño de media casilla o algo más.
        val side = size.width - 2 * inset
        val cs = side / n
        val at = Offset(inset + fly.value.x * side, inset + fly.value.y * side) - Offset(0f, abs(sin(hop.value * 3f * PI.toFloat())) * cs * 0.5f)
        drawLucero(at, cs * 0.36f, t, anchor.second, happy = scene.targets.isNotEmpty(), still = !motion)
    }
}

/** Punto (0..1 del tablero) donde se para Lucero y hacia dónde mira. Nunca tapa la casilla que hay que tocar. */
private fun guideSpot(scene: HintEngine.Scene, n: Int): Pair<Offset, Offset> {
    val focus = scene.targets.ifEmpty { scene.maybe }.ifEmpty { scene.lit }
    // Se busca, entre las casillas oscuras (o las menos importantes), la más cercana a lo que se señala.
    val cx = focus.map { it % n }.average().toFloat(); val cy = focus.map { it / n }.average().toFloat()
    val key = if (focus.size == 1) focus.first() else focus.minByOrNull { abs(it % n - cx) + abs(it / n - cy) } ?: 0
    val kx = key % n; val ky = key / n
    val busy = (scene.targets + scene.maybe + scene.sources + scene.crossed).toHashSet()
    var best = Offset(kx.toFloat(), ky - 1f); var score = Float.MAX_VALUE
    for (i in 0 until n * n) {
        if (i == key) continue
        val dx = i % n - kx; val dy = i / n - ky
        val d = kotlin.math.sqrt((dx * dx + dy * dy).toFloat())
        val s = d + (if (i in busy) 4f else 0f) + (if (i in scene.lit) 0.8f else 0f) + (if (dy > 0) 0.2f else 0f)
        if (s < score) { score = s; best = Offset((i % n).toFloat(), (i / n).toFloat()) }
    }
    val v = Offset(kx - best.x, ky - best.y)
    val len = v.getDistance().coerceAtLeast(0.01f)
    return Offset((best.x + 0.5f) / n, (best.y + 0.5f) / n) to v / len
}

/** El globo de Lucero: una frase, los puntitos de avance y un botón grande. */
@Composable
fun HintBubble(state: HintState, motion: Boolean, onNext: () -> Unit, onApply: () -> Unit, onReplay: () -> Unit, onClose: () -> Unit) {
    val seconds = rememberSeconds()
    val scene = state.scene
    Surface(
        color = Night.Surface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.5.dp, Night.Gold.copy(alpha = 0.8f)),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(62.dp)) {
                    drawLucero(center, size.minDimension * 0.36f, if (motion) seconds.value else 0f, Offset(0.3f, -0.9f), happy = state.isLast, still = !motion)
                }
                Spacer(Modifier.width(10.dp))
                val spoken = if (state.isLast) scene.text + " " + state.hint.spoken else scene.text
                Text(scene.text, color = Night.Text, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = spoken })
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Cerrar"), color = Night.Mist, fontSize = 16.sp) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        state.hint.scenes.indices.forEach { k ->
                            Canvas(Modifier.size(11.dp)) {
                                if (k <= state.step) drawStar(center, size.minDimension * 0.62f, Night.Gold, glow = false)
                                else drawCircle(Night.Mist.copy(alpha = 0.6f), size.minDimension * 0.22f)
                            }
                        }
                    }
                }
                if (!state.isLast) GoldButton(tr("Siguiente ›"), Modifier.width(150.dp)) { onNext() }
                else {
                    TextButton(onClick = onReplay, modifier = Modifier.heightIn(min = 48.dp)) { Text("↺", color = Night.Gold, fontSize = 22.sp, modifier = Modifier.semantics { contentDescription = tr("Ver la pista otra vez") }) }
                    OutlinedButton(onClick = onApply, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Hazlo tú"), color = Night.Gold, fontSize = 16.sp, maxLines = 1) }
                }
            }
        }
    }
}
