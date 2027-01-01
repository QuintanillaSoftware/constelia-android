package com.tuestudio.constelia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.audio.SoundPlayer
import com.tuestudio.constelia.core.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.sin

/**
 * El despertar de una constelación (v1.10.0): sus estrellas se encienden, la
 * figura se convierte en criatura de luz y hace su gesto. Tocarla lo repite.
 */
@Composable
fun AwakeningOverlay(cons: Constellation, motion: Boolean, onClose: () -> Unit) {
    BackHandler { onClose() }
    val seconds = rememberSeconds()
    val wake = remember(cons) { Animatable(if (motion) 0f else 1f) }
    val act = remember(cons) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    suspend fun gestureOnce() {
        for (k in 0..2) SoundPlayer.chime(2 + k * 3, 0.35, k * 110)
        act.snapTo(0f); act.animateTo(1f, tween(if (motion) 1500 else 1, easing = LinearEasing)); act.snapTo(0f)
    }
    LaunchedEffect(cons) {
        if (motion) {
            SoundPlayer.activation()
            wake.animateTo(1f, tween(3000, easing = LinearEasing))
            while (true) { gestureOnce(); delay(2600) }
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xF203040F)).pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.systemBarsPadding().padding(24.dp).widthIn(max = 460.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ShimmerTitle(tr("¡{0} cobra vida!", cons.shownName), 24)
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f).pointerInput(cons) { detectTapGestures { if (!act.isRunning && wake.value >= 1f) scope.launch { gestureOnce() } } }) {
                awakening(cons, wake.value, if (motion) seconds.value else 0.6f, gesture(act.value))
            }
            Creatures.byKey[cons.key]?.let { CosmicText(tr(it.verb), Night.Gold, 20, bold = true) }
            CosmicText(tr("Encendiste todas sus estrellas. Desde ahora pasea por el cielo de tu portada."))
            GoldButton(tr("¡Bienvenida al cielo!")) { onClose() }
        }
    }
}

/** [wake]: 0–0,45 se enciende la figura de estrellas; 0,45–1 se vuelve criatura. */
private fun DrawScope.awakening(cons: Constellation, wake: Float, t: Float, act: Float) {
    val w = size.width
    val figure = (wake / 0.45f).coerceIn(0f, 1f)
    val alive = ((wake - 0.45f) / 0.45f).coerceIn(0f, 1f)
    val side = w * 0.8f
    val pts = cons.points.map { (x, y) -> Offset(w * 0.1f + x * side, w * 0.1f + y * side) }
    val fade = 1f - alive * 0.86f
    val n = cons.lines.size
    cons.lines.forEachIndexed { k, (a, b) ->
        val p = (figure * n * 1.2f - k).coerceIn(0f, 1f)
        if (p > 0f) drawLine(Night.Line.copy(alpha = 0.85f * fade), pts[a], pts[a] + (pts[b] - pts[a]) * p, 2.5.dp.toPx(), StrokeCap.Round)
    }
    pts.forEachIndexed { k, p -> glowingStar(p, 6.dp.toPx(), t * 1.5f + k, 0.5f, (figure * 1.5f - k * 0.5f / pts.size).coerceIn(0f, 1f) * fade) }
    if (alive > 0f) {
        // Aro de luz en el momento de despertar.
        if (alive < 1f) drawCircle(Color.White.copy(alpha = 0.5f * (1f - alive)), w * 0.55f * alive, center, style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx() * (1f - alive) + 1f))
        drawCreature(cons, center, w * 0.78f * (0.7f + 0.3f * alive), t, act, alive)
    }
}

/** Segundos que tarda una criatura en cruzar la portada, y pausa hasta la siguiente. */
private const val CROSS_S = 24f
private const val CYCLE_S = 28f

/**
 * Las constelaciones completas pasean, de una en una, por lo alto del cielo de
 * la portada. A mitad de camino se detienen y hacen su gesto. Con movimiento
 * reducido, una se queda quieta.
 */
internal fun DrawScope.strollingCreature(list: List<Constellation>, t: Float, still: Boolean) {
    if (list.isEmpty()) return
    val w = size.width
    // Pequeña y por encima del título, para que no cruce las letras.
    val cw = 82f * density
    val y0 = 52f * density
    if (still) { drawCreature(list.first(), Offset(w * 0.3f, y0), cw, 0.6f, 0f, 0.55f); return }
    val tt = t + 4f
    val k = floor(tt / CYCLE_S).toInt()
    val e = tt - k * CYCLE_S
    if (e > CROSS_S) return
    val cons = list[k % list.size]
    // Camina, se detiene 3 s en medio para su gesto y sigue.
    val stopAt = CROSS_S * 0.45f; val stop = 3f
    val walk = when { e < stopAt -> e; e < stopAt + stop -> stopAt; else -> e - stop } / (CROSS_S - stop)
    val act = if (e in stopAt..(stopAt + stop)) gesture((e - stopAt - 0.4f) / 2.2f) else 0f
    val dir = if (k % 2 == 0) 1 else -1
    val x = -cw + (w + 2 * cw) * (if (dir > 0) walk else 1f - walk)
    val float = when (Creatures.gaitOf(cons.key)) {
        Creatures.Gait.FLY -> sin(tt * 0.7f) * 8f - 2f
        Creatures.Gait.SWIM -> sin(tt * 0.9f) * 6f
        Creatures.Gait.FLOAT -> sin(tt * 0.6f) * 5f
        Creatures.Gait.WALK -> 0f
    } * density
    drawCreature(cons, Offset(x, y0 + float), cw, tt, act, 0.8f, dir)
}
