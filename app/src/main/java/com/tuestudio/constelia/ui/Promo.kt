package com.tuestudio.constelia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.audio.SoundPlayer
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.Generator
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Segundos desde que la pantalla apareció (se reinicia con [key]). */
@Composable
private fun rememberTimeline(key: Any): State<Float> = produceState(0f, key) {
    val start = withFrameNanos { it }
    while (true) withFrameNanos { now -> value = (now - start) / 1_000_000_000f }
}

private fun f01(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun ease(x: Float) = x * x * (3 - 2 * x)

// =====================================================================
// Opening de marca (2,6 s) cada vez que se abre la app
// =====================================================================

/**
 * Intro de marca: estrellas dispersas que se juntan en el centro y forman la
 * estrella de Constelia, un destello, y el nombre que se enciende letra por
 * letra, con un arpegio de campanas. Se salta con un toque.
 */
@Composable
fun OpeningSplash(onDone: () -> Unit) {
    val t by rememberTimeline(Unit)
    val dots = remember { val r = Random(5); List(28) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat() * 6.28f) } }
    LaunchedEffect(Unit) {
        // Arpegio que sube mientras las estrellas se juntan, y una nota alta en el destello.
        for ((k, step) in listOf(0, 2, 4, 5, 7).withIndex()) { SoundPlayer.chime(step, 0.30); delay(if (k < 4) 200 else 0) }
        delay(350); SoundPlayer.chime(10, 0.36); SoundPlayer.chime(12, 0.22, delayMs = 120)
        delay(1300); onDone()
    }
    val fadeOut = 1f - f01(t, 2.35f, 2.75f)
    Box(
        Modifier.fillMaxSize().background(Color(0xFF02030B)).graphicsLayer { alpha = fadeOut }
            .clickable(remember { MutableInteractionSource() }, indication = null) { onDone() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.42f)
            val gather = ease(f01(t, 0.1f, 1.2f))
            for ((x, y, ph) in dots) {
                val from = Offset(x * size.width, y * size.height)
                val p = from + (c - from) * gather
                val tw = 0.6f + 0.4f * sin(t * 6f + ph)
                drawCircle(Color(0xFFFFE9B0).copy(alpha = (1f - gather * 0.9f) * tw), 2.4f * density, p)
                if (gather in 0.05f..0.95f) drawLine(Color(0x55FFE08A), p, p - (c - from) * 0.06f, 1.2f * density, StrokeCap.Round)
            }
            val flash = f01(t, 1.15f, 1.35f) * (1f - f01(t, 1.35f, 2.0f))
            val logo = ease(f01(t, 1.1f, 1.5f))
            if (flash > 0f) drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f * flash), Color.Transparent), c, size.width * 0.6f), size.width * 0.6f, c)
            if (logo > 0f) glowingStar(c, size.width * 0.09f * logo, t * 2f, 0.6f, logo)
        }
        Column(Modifier.fillMaxWidth().padding(top = 160.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val name = "CONSTELIA"
            Row {
                name.forEachIndexed { i, ch ->
                    val a = f01(t, 1.35f + i * 0.07f, 1.6f + i * 0.07f)
                    Text(ch.toString(), fontFamily = Cinzel, fontSize = 40.sp, color = Night.Gold.copy(alpha = a),
                        fontWeight = FontWeight.Bold, modifier = Modifier.graphicsLayer { translationY = (1f - a) * 18f }.padding(horizontal = 2.dp))
                }
            }
            Text("Puzle de estrellas", color = Night.Text.copy(alpha = f01(t, 1.9f, 2.2f)), fontSize = 18.sp, letterSpacing = 3.sp)
        }
    }
}

// =====================================================================
// Video de introducción (animado dentro de la app, ~40 s, se puede saltar)
// =====================================================================

private const val S2 = 4.5f   // "cada cielo esconde una constelación"
private const val S3 = 10f    // tablero que se resuelve
private const val S4 = 23f    // culturas
private const val S5 = 33f    // el reto: el tiempo
private const val S6 = 37f    // final: ¡a jugar!
private const val END = 44f

/**
 * Pequeña "publicidad interna" del juego, animada con código (no es un archivo
 * de video: pesa casi nada y se ve nítida en cualquier pantalla):
 *  1) logo y nombre  2) cada cielo esconde una constelación (Orión)
 *  3) un tablero se resuelve y sus estrellas forman una constelación con su información
 *  4) los cielos de 6 culturas  5) el reto: el menor tiempo  6) ¡a jugar! → cómo se juega.
 */
@Composable
fun PromoScreen(vm: GameViewModel) {
    BackHandler { vm.finishPromo() }
    val t by rememberTimeline(Unit)
    val puzzle = remember { Generator.generate(5, Difficulty.FACIL, 77) }
    val cons = remember { Constellations.forPuzzle(puzzle.code, 5) }
    val orion = remember { Constellations.byKey("Ori")!! }
    val cultures = Cultures.all

    // Sonidos sincronizados con las escenas.
    LaunchedEffect(Unit) {
        SoundPlayer.chime(0, 0.3); SoundPlayer.chime(4, 0.3, 180); SoundPlayer.chime(7, 0.3, 360)
        delay((S2 * 1000).toLong()); SoundPlayer.startAmbient(11)
        delay(((S3 - S2 + 0.6f) * 1000).toLong())
        for (k in 0 until 5) { SoundPlayer.chime(k * 2, 0.34); delay(900) }
        delay(300); SoundPlayer.activation()
        delay(((S4 - S3 - 5.1f) * 1000).toLong())
        for (k in cultures.indices) { SoundPlayer.chime(3 + k, 0.26); delay(1650) }
        delay(((S5 - S4 - 6 * 1.65f) * 1000).toLong().coerceAtLeast(0)); SoundPlayer.chime(9, 0.3)
        delay(((S6 - S5) * 1000).toLong()); SoundPlayer.chime(5, 0.32); SoundPlayer.chime(9, 0.32, 160); SoundPlayer.chime(12, 0.32, 320)
        delay(((END - S6) * 1000).toLong()); vm.finishPromo()
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
        // Barra de progreso + Saltar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(4.dp).background(Night.Surface, androidx.compose.foundation.shape.RoundedCornerShape(2.dp))) {
                Box(Modifier.fillMaxWidth((t / END).coerceIn(0f, 1f)).height(4.dp).background(Night.Gold, androidx.compose.foundation.shape.RoundedCornerShape(2.dp)))
            }
            Spacer(Modifier.width(10.dp))
            TextButton(onClick = { vm.finishPromo() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Saltar ›", color = Night.Text, fontSize = 17.sp) }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val w = size.width
                when {
                    t < S2 -> sceneLogo(t)
                    t < S3 -> sceneSky(t - S2, orion)
                    t < S4 -> sceneBoard(t - S3, puzzle.n, puzzle.regions, puzzle.solution, cons)
                    t < S5 -> sceneCultures(t - S4, cultures)
                    t < S6 -> sceneTime(t - S5)
                    else -> glowingStar(Offset(w / 2, w / 2), w * 0.12f, t * 2f, 0.6f, ease(f01(t, S6, S6 + 0.6f)))
                }
            }
        }
        // Textos de cada escena
        val (title, body) = when {
            t < S2 -> "CONSTELIA" to "Puzle de estrellas"
            t < S3 -> "Cada cielo esconde una constelación" to "Las 88 constelaciones oficiales, dibujadas con la posición real de sus estrellas."
            t < S3 + 6f -> "Coloca las estrellas con lógica" to "Una por fila, una por columna y una por zona de color, sin que se toquen."
            t < S4 -> cons.name to "${cons.popular}\n${cons.note}"
            t < S5 -> cultures[((t - S4) / 1.65f).toInt().coerceIn(0, cultures.size - 1)].let { c ->
                "Cielos ancestrales" to "${c.title}: desbloquea los cielos de 6 culturas en niveles especiales."
            }
            t < S6 -> "Tu reto: el menor tiempo posible" to "El reloj corre. Supera tus récords y compártelos con tus amigos."
            else -> "¿Listo para encender el cielo?" to "Primero, aprende cómo se juega."
        }
        val fade = if (t < S6) 1f else 1f
        Text(title, fontFamily = Cinzel, fontSize = if (t < S2) 34.sp else 24.sp, color = Night.Gold.copy(alpha = fade),
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Text(body, color = Night.Text, fontSize = 18.sp, lineHeight = 25.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp))
        if (t >= S6) {
            Button(
                onClick = { vm.finishPromo() }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
            ) { Text("Ver cómo se juega ›", fontWeight = FontWeight.SemiBold, fontSize = 18.sp) }
        } else Spacer(Modifier.height(54.dp))
        Spacer(Modifier.height(8.dp))
    }
}

private fun DrawScope.sceneLogo(t: Float) {
    val w = size.width; val c = Offset(w / 2, w / 2)
    val a = ease(f01(t, 0f, 1f))
    for (k in 0 until 12) { // anillo de estrellas que gira
        val ang = k * 2 * PI.toFloat() / 12 + t * 0.4f
        glowingStar(c + Offset(cos(ang), sin(ang)) * (w * 0.36f), w * 0.018f, t * 3 + k, 0.5f, a * 0.8f)
    }
    glowingStar(c, w * 0.14f * a, t * 2f, 0.7f, a)
}

private fun DrawScope.sceneSky(t: Float, cons: Constellation) {
    val w = size.width
    drawConstellation(cons, Offset(w * 0.06f, w * 0.06f), w * 0.88f, t * 2f, pulse = 0.5f,
        linesProgress = f01(t, 0.8f, 3.8f), starAlpha = ease(f01(t, 0f, 0.8f)))
}

private fun DrawScope.sceneBoard(t: Float, n: Int, regions: IntArray, solution: IntArray, cons: Constellation) {
    val w = size.width
    val styles = regionStyles(n, regions)
    val m = w * 0.1f; val cs = (w - 2 * m) / n
    val boardFade = 1f - f01(t, 7f, 8.2f)
    val stars = (0 until n).map { r -> r * n + solution[r] }
    val pts = cons.points.map { (x, y) -> Offset(w * 0.06f + x * w * 0.88f, w * 0.06f + y * w * 0.88f) }
    if (boardFade > 0f) {
        for (i in 0 until n * n) {
            val tl = Offset(m + (i % n) * cs + 2, m + (i / n) * cs + 2)
            drawRoundRect(Night.regionColors[styles[regions[i]]].copy(alpha = 0.6f * boardFade), tl, Size(cs - 4, cs - 4), CornerRadius(8f))
        }
        // Una fila que se ilumina para recordar la regla
        val row = (f01(t, 0.6f, 5.6f) * n).toInt().coerceIn(0, n - 1)
        if (t < 5.6f) drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(m, m + row * cs), Size(cs * n, cs), CornerRadius(8f))
        for (i in 0 until n * n) { // bordes de zona
            val r = i / n; val c = i % n
            val x0 = m + c * cs; val y0 = m + r * cs
            if (c == n - 1 || regions[i + 1] != regions[i]) drawLine(Night.Line.copy(alpha = boardFade), Offset(x0 + cs, y0), Offset(x0 + cs, y0 + cs), 3f * density)
            if (r == n - 1 || regions[i + n] != regions[i]) drawLine(Night.Line.copy(alpha = boardFade), Offset(x0, y0 + cs), Offset(x0 + cs, y0 + cs), 3f * density)
        }
    }
    val fly = ease(f01(t, 7f, 8.6f))
    stars.forEachIndexed { k, i ->
        val appear = f01(t, 0.6f + k * 0.9f, 0.9f + k * 0.9f)
        if (appear <= 0f) return@forEachIndexed
        val from = Offset(m + (i % n) * cs + cs / 2, m + (i / n) * cs + cs / 2)
        val to = if (k < pts.size) pts[k] else from
        val pulse = if (t in 5.4f..7f) 1f else 0.4f
        glowingStar(from + (to - from) * fly, cs * 0.3f * (1 - fly) + w * 0.022f * fly, t * 3 + k, pulse, appear)
    }
    if (fly >= 1f) {
        val lp = f01(t, 8.6f, 10.6f)
        drawConstellation(cons, Offset(w * 0.06f, w * 0.06f), w * 0.88f, t * 2f, pulse = 0.45f, linesProgress = lp, starAlpha = 1f)
    }
}

private fun DrawScope.sceneCultures(t: Float, cultures: List<CultureTheme>) {
    val w = size.width
    val idx = (t / 1.65f).toInt().coerceIn(0, cultures.size - 1)
    val local = t - idx * 1.65f
    val c = cultures[idx]
    val a = f01(local, 0f, 0.3f) * (1f - f01(local, 1.4f, 1.65f))
    val side = w * 0.5f
    val o = Offset((w - side) / 2, w * 0.04f)
    drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.35f * a), Color.Transparent), Offset(w / 2, w * 0.3f), w * 0.5f), w * 0.5f, Offset(w / 2, w * 0.3f))
    translate(o.x, o.y) { scale(side / w, side / w, pivot = Offset.Zero) { c.drawEmblem(this, w) } }
    // Una de sus constelaciones, con estrellas de su cultura
    val cons = Constellations.cultural[c.id]?.firstOrNull() ?: return
    val area = Offset(w * 0.2f, w * 0.56f); val s = w * 0.6f
    val pts = cons.points.map { (x, y) -> Offset(area.x + x * s, area.y + y * s * 0.7f) }
    cons.lines.forEach { (p, q) -> drawLine(c.accent.copy(alpha = 0.8f * a), pts[p], pts[q], 2f * density, StrokeCap.Round) }
    pts.forEach { c.drawStar(this, it, w * 0.025f, c.star.copy(alpha = a)) }
}

private fun DrawScope.sceneTime(t: Float) {
    val w = size.width; val c = Offset(w / 2, w / 2); val r = w * 0.32f
    drawCircle(Night.Surface, r, c)
    drawCircle(Night.Gold, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(4f * density))
    for (k in 0 until 12) {
        val a = k * PI.toFloat() / 6
        drawLine(Night.Mist, c + Offset(cos(a), sin(a)) * (r * 0.85f), c + Offset(cos(a), sin(a)) * (r * 0.95f), 2f * density)
    }
    val hand = -PI.toFloat() / 2 + t * 2.4f
    drawLine(Night.Gold, c, c + Offset(cos(hand), sin(hand)) * (r * 0.8f), 4f * density, StrokeCap.Round)
    glowingStar(c, w * 0.03f, t * 3, 0.6f)
}

