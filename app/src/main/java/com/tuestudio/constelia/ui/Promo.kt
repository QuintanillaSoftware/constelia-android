package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.R
import com.tuestudio.constelia.audio.SoundPlayer
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.Generator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Reloj de la animación, en segundos. Solo avanza mientras [running] (se
 * detiene si la app pasa a segundo plano, para seguir en sincronía con la música).
 */
@Composable
private fun rememberClock(running: Boolean): State<Float> {
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            clock.floatValue += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
            last = now
        }
    }
    return clock
}

/** Música de una pantalla (res/raw). Respeta el ajuste de sonido y se pausa con la app. */
@Composable
private fun ScreenMusic(resId: Int, playing: Boolean, position: () -> Float) {
    val ctx = LocalContext.current
    val player = remember { if (SoundPlayer.enabled) runCatching { MediaPlayer.create(ctx, resId) }.getOrNull() else null }
    DisposableEffect(player) { onDispose { runCatching { player?.stop(); player?.release() } } }
    val pos by rememberUpdatedState(position)
    LaunchedEffect(player, playing) {
        val p = player ?: return@LaunchedEffect
        runCatching {
            if (playing) {
                val ms = (pos() * 1000).toInt()
                if (abs(p.currentPosition - ms) > 150) p.seekTo(ms)
                p.start()
            } else if (p.isPlaying) p.pause()
        }
    }
}

private fun f01(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun ease(x: Float) = x * x * (3 - 2 * x)
private fun easeOut(x: Float) = 1 - (1 - x) * (1 - x) * (1 - x)

// =====================================================================
// Opening de marca (2,75 s) cada vez que se abre la app
// =====================================================================

private const val OPENING_END = 2.75f

/**
 * Intro de marca: estrellas dispersas que se juntan en el centro y forman la
 * estrella de Constelia, un destello con golpe de tambor y metales, y el
 * nombre que se enciende letra por letra. Se salta con un toque.
 */
@Composable
fun OpeningSplash(active: Boolean = true, onDone: () -> Unit) {
    val t by rememberClock(active)
    val dots = remember { val r = Random(5); List(36) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat() * 6.28f) } }
    ScreenMusic(R.raw.opening_sting, active) { t }
    val done = t >= OPENING_END
    LaunchedEffect(done) { if (done) onDone() }
    val fadeOut = 1f - f01(t, 2.35f, OPENING_END)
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
                // espiral: las estrellas giran mientras caen al centro
                val ang = (1f - gather) * 1.4f
                val d = from - c
                val rot = Offset(d.x * cos(ang) - d.y * sin(ang), d.x * sin(ang) + d.y * cos(ang))
                val p = c + rot * (1f - gather)
                val tw = 0.6f + 0.4f * sin(t * 6f + ph)
                drawCircle(Color(0xFFFFE9B0).copy(alpha = (1f - gather * 0.9f) * tw), 2.4f * density, p)
                if (gather in 0.05f..0.95f) drawLine(Color(0x55FFE08A), p, c + rot * (1f - gather * 0.9f), 1.2f * density, StrokeCap.Round)
            }
            val flash = f01(t, 1.15f, 1.3f) * (1f - f01(t, 1.3f, 2.0f))
            val logo = easeOut(f01(t, 1.15f, 1.45f))
            if (flash > 0f) {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f * flash), Color.Transparent), c, size.width * 0.7f), size.width * 0.7f, c)
                for (k in 0 until 12) { // rayos del destello
                    val a = k * PI.toFloat() / 6 + t * 0.3f
                    val len = size.width * (0.15f + 0.45f * f01(t, 1.15f, 1.8f))
                    drawLine(Color(0xFFFFE9B0).copy(alpha = 0.6f * flash), c, c + Offset(cos(a), sin(a)) * len, 2f * density, StrokeCap.Round)
                }
            }
            if (logo > 0f) glowingStar(c, size.width * 0.09f * logo, t * 2f, 0.6f, logo)
        }
        Column(Modifier.fillMaxWidth().padding(top = 160.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                "CONSTELIA".forEachIndexed { i, ch ->
                    val a = f01(t, 1.3f + i * 0.06f, 1.5f + i * 0.06f)
                    Text(ch.toString(), fontFamily = Cinzel, fontSize = 40.sp, color = Night.Gold.copy(alpha = a),
                        fontWeight = FontWeight.Bold, modifier = Modifier.graphicsLayer { translationY = (1f - a) * 18f }.padding(horizontal = 2.dp))
                }
            }
            Text(tr("Puzle de estrellas"), color = Night.Text.copy(alpha = f01(t, 1.8f, 2.1f)), fontSize = 18.sp, letterSpacing = 3.sp)
        }
    }
}

// =====================================================================
// Video de introducción (animado dentro de la app, ~30 s, se puede saltar)
// Sincronizado con res/raw/promo_theme.ogg (tools/soundtrack.py), 120 BPM.
// =====================================================================

private const val S1 = 3f     // las estrellas guiaron a los navegantes (Orión)
private const val S2 = 7f     // tablero que se resuelve → constelación
private const val S3 = 16f    // culturas (6 × 1 s)
private const val S4 = 22f    // el reto: el tiempo (crescendo)
private const val S5 = 25f    // final triunfal
private const val END = 30.5f
private const val XF = 0.35f  // fundido entre escenas
private val STARTS = floatArrayOf(0f, S1, S2, S3, S4, S5)

/**
 * Pequeña "publicidad interna" del juego, animada con código (no es un archivo
 * de video: pesa casi nada y se ve nítida en cualquier pantalla), con banda
 * sonora épica propia. Movimiento continuo: fondo de estrellas que viaja,
 * zoom lento en cada escena y transiciones cruzadas con acercamiento.
 */
@Composable
fun PromoScreen(vm: GameViewModel, active: Boolean = true) {
    BackHandler { vm.finishPromo() }
    val running = active && vm.foreground
    val t by rememberClock(running)
    val puzzle = remember { Generator.generate(5, Difficulty.FACIL, 77) }
    val cons = remember { Constellations.forPuzzle(puzzle.code, 5) }
    val orion = remember { Constellations.byKey("Ori")!! }
    // El video dura lo que su música: desfilan seis, con las tres nuevas.
    val cultures = remember { listOf("maya", "azteca", "inca", "egipcia", "china", "polinesia").mapNotNull { Cultures.byId(it) } }
    val field = remember { val r = Random(11); List(90) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.3f + r.nextFloat() * 0.7f, r.nextFloat() * 6.28f) } }

    ScreenMusic(R.raw.promo_theme, running) { t }
    val ended = t >= END
    LaunchedEffect(ended) { if (ended) vm.finishPromo() }

    Box(Modifier.fillMaxSize()) {
        // Fondo de estrellas en movimiento (se acelera en el crescendo).
        Canvas(Modifier.fillMaxSize()) { drawStarField(t, field) }
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(4.dp).background(Night.Surface, RoundedCornerShape(2.dp))) {
                    Box(Modifier.fillMaxWidth((t / END).coerceIn(0f, 1f)).height(4.dp).background(Night.Gold, RoundedCornerShape(2.dp)))
                }
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = { vm.finishPromo() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Saltar ›"), color = Night.Text, fontSize = 17.sp) }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                for (i in STARTS.indices) {
                    val start = STARTS[i]
                    val end = if (i + 1 < STARTS.size) STARTS[i + 1] else Float.MAX_VALUE
                    val fin = if (i == 0) 1f else ease(f01(t, start, start + XF))
                    val fout = f01(t, end, end + XF)
                    val vis = fin * (1f - fout)
                    if (vis <= 0f) continue
                    val local = t - start
                    val drift = 1f + 0.05f * f01(local, 0f, (end - start).coerceAtMost(12f))
                    val zoom = (1.14f - 0.14f * fin) * (1f - 0.12f * fout) * drift
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer { alpha = vis; scaleX = zoom; scaleY = zoom }) {
                        when (i) {
                            0 -> sceneLogo(local)
                            1 -> sceneSky(local, orion)
                            2 -> sceneBoard(local, puzzle.n, puzzle.regions, puzzle.solution, cons)
                            3 -> sceneCultures(local, cultures)
                            4 -> sceneTime(local)
                            else -> sceneFinale(local)
                        }
                    }
                }
            }
            // Textos de cada escena (entran deslizándose)
            val (capStart, title, body) = when {
                t < S1 -> Triple(0f, "CONSTELIA", tr("Puzle de estrellas"))
                t < S2 -> Triple(S1, tr("Las estrellas guiaron a los navegantes"), tr("Hoy, cada cielo esconde una de las 88 constelaciones oficiales."))
                t < S2 + 4f -> Triple(S2, tr("Coloca las estrellas con lógica"), tr("Una por fila, una por columna y una por zona de color, sin que se toquen."))
                t < S3 -> Triple(S2 + 4f, cons.shownName, "${cons.shownPopular}\n${cons.shownNote}")
                t < S4 -> {
                    val k = (t - S3).toInt().coerceIn(0, cultures.size - 1)
                    Triple(S3 + k, tr("Cielos ancestrales"), tr("{0}\nDesbloquea los cielos de 9 culturas.", cultures[k].shownTitle))
                }
                t < S5 -> Triple(S4, tr("Tu reto: el menor tiempo"), tr("El reloj corre. Supera tus récords y compártelos."))
                else -> Triple(S5, tr("¿Listo para encender el cielo?"), tr("Primero, aprende cómo se juega."))
            }
            val ca = easeOut(f01(t, capStart, capStart + 0.3f))
            Column(Modifier.graphicsLayer { alpha = ca; translationY = (1f - ca) * 40f }) {
                Text(title, fontFamily = Cinzel, fontSize = if (t < S1) 34.sp else 23.sp, color = Night.Gold,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text(body, color = Night.Text, fontSize = 18.sp, lineHeight = 25.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp))
            }
            if (t >= S5 + 0.5f) {
                val ba = easeOut(f01(t, S5 + 0.5f, S5 + 0.9f))
                Button(
                    onClick = { vm.finishPromo() }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).graphicsLayer { alpha = ba; scaleX = 0.9f + 0.1f * ba; scaleY = 0.9f + 0.1f * ba },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
                ) { Text(tr("Ver cómo se juega ›"), fontWeight = FontWeight.SemiBold, fontSize = 18.sp) }
            } else Spacer(Modifier.height(54.dp))
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Velocidad del viaje entre estrellas: suave, se dispara en el crescendo y frena en el final. */
private fun warp(t: Float) = 0.035f + 0.9f * ease(f01(t, S4, S5)) * (1f - f01(t, S5, S5 + 0.8f)) + 0.08f * f01(t, S2 + 3f, S2 + 4f) * (1f - f01(t, S2 + 4f, S2 + 5f))

private fun DrawScope.drawStarField(t: Float, field: List<FloatArray>) {
    // distancia recorrida = integral de la velocidad (suma de 48 pasos)
    var dist = 0f
    val steps = 48
    val dt = t / steps
    for (k in 0 until steps) dist += warp((k + 0.5f) * dt) * dt
    val speed = warp(t)
    val c = Offset(size.width / 2, size.height * 0.42f)
    val maxR = size.height * 0.75f
    for (s in field) {
        // las estrellas salen del centro hacia afuera (como viajar hacia ellas)
        val z = ((s[1] + dist * s[2]) % 1f)
        val ang = s[0] * 6.2832f
        val r = maxR * z * z
        val p = c + Offset(cos(ang), sin(ang)) * r
        val a = (0.25f + 0.55f * z) * (0.7f + 0.3f * sin(t * 3f + s[3]))
        val rad = (0.6f + 1.6f * z * s[2]) * density
        if (speed > 0.15f) {
            val tail = Offset(cos(ang), sin(ang)) * (r * speed * 0.35f * s[2])
            drawLine(Color(0xFFDCE4FF).copy(alpha = a * 0.8f), p, p - tail, rad, StrokeCap.Round)
        }
        drawCircle(Color(0xFFDCE4FF).copy(alpha = a), rad, p)
    }
}

private fun DrawScope.sceneLogo(t: Float) {
    val w = size.width; val c = Offset(w / 2, w / 2)
    val a = easeOut(f01(t, 0f, 0.6f))
    val beat = 1f + 0.12f * (1f - f01(t, 2f, 2.4f)) * f01(t, 1.95f, 2f) // golpe de tambor a los 2 s
    for (k in 0 until 12) { // anillo de estrellas que gira y se cierra
        val ang = k * 2 * PI.toFloat() / 12 + t * 0.9f
        val rr = w * (0.46f - 0.08f * ease(f01(t, 0f, 3f)))
        glowingStar(c + Offset(cos(ang), sin(ang)) * rr, w * 0.018f, t * 3 + k, 0.5f, a * 0.85f)
    }
    rotate(t * 25f, c) {
        for (k in 0 until 4) { // cruz de luz detrás del logo
            val ang = k * PI.toFloat() / 2
            drawLine(Color(0x55FFE08A), c, c + Offset(cos(ang), sin(ang)) * (w * 0.3f * a), 2f * density, StrokeCap.Round)
        }
    }
    glowingStar(c, w * 0.14f * a * beat, t * 2f, 0.7f, a)
}

private fun DrawScope.sceneSky(t: Float, cons: Constellation) {
    val w = size.width
    // Orión se dibuja arriba; abajo, un barco navega guiándose por ella.
    drawConstellation(cons, Offset(w * 0.17f, w * 0.0f), w * 0.66f, t * 2f, pulse = 0.5f,
        linesProgress = f01(t, 0.3f, 2.4f), starAlpha = ease(f01(t, 0f, 0.4f)))
    val sea = w * 0.82f
    for (k in 0 until 3) { // olas
        val path = Path()
        val y0 = sea + k * w * 0.05f
        var x = 0f
        path.moveTo(0f, y0)
        while (x <= w) {
            path.lineTo(x, y0 + sin(x / w * 12f + t * (2.2f - k * 0.4f) + k) * w * 0.012f)
            x += w / 40f
        }
        drawPath(path, Night.Mist.copy(alpha = 0.55f - k * 0.15f), style = Stroke(2f * density, cap = StrokeCap.Round))
    }
    // barco (silueta) que avanza y se mece
    val sx = w * (0.12f + 0.2f * t / 4f)
    val sy = sea - w * 0.01f + sin(t * 2.2f) * w * 0.008f
    rotate(sin(t * 2.2f + 0.8f) * 4f, Offset(sx, sy)) {
        val u = w * 0.07f
        val hull = Path().apply { moveTo(sx - u, sy - u * 0.25f); lineTo(sx + u, sy - u * 0.25f); lineTo(sx + u * 0.7f, sy + u * 0.15f); lineTo(sx - u * 0.7f, sy + u * 0.15f); close() }
        drawPath(hull, Night.Gold.copy(alpha = 0.9f))
        drawLine(Night.Gold, Offset(sx, sy - u * 0.25f), Offset(sx, sy - u * 1.5f), 2f * density)
        val sail = Path().apply { moveTo(sx + u * 0.05f, sy - u * 1.45f); lineTo(sx + u * 0.75f, sy - u * 0.4f); lineTo(sx + u * 0.05f, sy - u * 0.4f); close() }
        drawPath(sail, Night.Text.copy(alpha = 0.85f))
        val sail2 = Path().apply { moveTo(sx - u * 0.05f, sy - u * 1.2f); lineTo(sx - u * 0.6f, sy - u * 0.4f); lineTo(sx - u * 0.05f, sy - u * 0.4f); close() }
        drawPath(sail2, Night.Text.copy(alpha = 0.6f))
    }
}

private fun DrawScope.sceneBoard(t: Float, n: Int, regions: IntArray, solution: IntArray, cons: Constellation) {
    val w = size.width
    val styles = regionStyles(n, regions)
    val m = w * 0.1f; val cs = (w - 2 * m) / n
    val boardIn = easeOut(f01(t, 0f, 0.35f))
    val boardFade = boardIn * (1f - f01(t, 3f, 3.7f))
    val stars = (0 until n).map { r -> r * n + solution[r] }
    val pts = cons.points.map { (x, y) -> Offset(w * 0.06f + x * w * 0.88f, w * 0.06f + y * w * 0.88f) }
    if (boardFade > 0f) {
        for (i in 0 until n * n) {
            // las casillas caen en cascada
            val d = (i % n + i / n) * 0.03f
            val k = easeOut(f01(t, d, d + 0.3f))
            val tl = Offset(m + (i % n) * cs + 2, m + (i / n) * cs + 2 - (1f - k) * cs * 0.5f)
            drawRoundRect(Night.regionColors[styles[regions[i]]].copy(alpha = 0.6f * boardFade * k), tl, Size(cs - 4, cs - 4), CornerRadius(8f))
        }
        // La fila de cada estrella se ilumina en el momento en que aparece
        val row = ((t - 0.5f) / 0.5f).toInt()
        if (t in 0.5f..3f && row in 0 until n) drawRoundRect(Color.White.copy(alpha = 0.14f * boardFade), Offset(m, m + row * cs), Size(cs * n, cs), CornerRadius(8f))
        for (i in 0 until n * n) { // bordes de zona
            val r = i / n; val c = i % n
            val x0 = m + c * cs; val y0 = m + r * cs
            if (c == n - 1 || regions[i + 1] != regions[i]) drawLine(Night.Line.copy(alpha = boardFade), Offset(x0 + cs, y0), Offset(x0 + cs, y0 + cs), 3f * density)
            if (r == n - 1 || regions[i + n] != regions[i]) drawLine(Night.Line.copy(alpha = boardFade), Offset(x0, y0 + cs), Offset(x0 + cs, y0 + cs), 3f * density)
        }
    }
    // Una estrella por tiempo musical (7,5 s, 8 s, ...), luego vuelan (10 s → 11 s)
    val fly = ease(f01(t, 3f, 4f))
    stars.forEachIndexed { k, i ->
        val at = 0.5f + k * 0.5f
        val appear = easeOut(f01(t, at, at + 0.15f))
        if (appear <= 0f) return@forEachIndexed
        val pop = 1f + 0.5f * (1f - f01(t, at, at + 0.3f))
        val from = Offset(m + (i % n) * cs + cs / 2, m + (i / n) * cs + cs / 2)
        val to = if (k < pts.size) pts[k] else from
        // trayectoria curva
        val mid = (from + to) * 0.5f + Offset(0f, -w * 0.15f)
        val p = from * ((1 - fly) * (1 - fly)) + mid * (2 * fly * (1 - fly)) + to * (fly * fly)
        val pulse = if (t in 2.5f..3f) 1f else 0.4f
        glowingStar(p, (cs * 0.3f * (1 - fly) + w * 0.022f * fly) * pop, t * 3 + k, pulse, appear)
    }
    if (fly >= 1f) {
        val lp = f01(t, 4f, 5.4f)
        val c = Offset(w / 2, w / 2)
        rotate((t - 4f) * 2.2f, c) {
            drawConstellation(cons, Offset(w * 0.06f, w * 0.06f), w * 0.88f, t * 2f, pulse = 0.45f, linesProgress = lp, starAlpha = 1f)
        }
        // onda de luz cuando se completa la constelación
        val ring = f01(t, 4f, 5f)
        if (ring in 0.01f..0.99f) drawCircle(Night.Gold.copy(alpha = 0.5f * (1f - ring)), w * 0.6f * ring, c, style = Stroke(3f * density))
    }
}

private fun DrawScope.sceneCultures(t: Float, cultures: List<CultureTheme>) {
    val w = size.width
    val idx = t.toInt().coerceIn(0, cultures.size - 1)
    val local = t - idx
    val c = cultures[idx]
    val a = easeOut(f01(local, 0f, 0.15f)) * (1f - f01(local, 0.85f, 1f))
    val pop = 0.8f + 0.2f * easeOut(f01(local, 0f, 0.25f))
    val side = w * 0.5f * pop
    val o = Offset((w - side) / 2, w * 0.04f + (1f - pop) * w * 0.1f)
    drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.4f * a), Color.Transparent), Offset(w / 2, w * 0.3f), w * 0.5f), w * 0.5f, Offset(w / 2, w * 0.3f))
    // destello en cada golpe de tambor
    val hit = 1f - f01(local, 0f, 0.3f)
    if (hit > 0f) drawCircle(Color.White.copy(alpha = 0.18f * hit), w * 0.5f, Offset(w / 2, w / 2))
    rotate((local - 0.5f) * 8f, Offset(w / 2, o.y + side / 2)) {
        translate(o.x, o.y) { scale(side / w, side / w, pivot = Offset.Zero) { c.drawEmblem(this, w) } }
    }
    // Una de sus constelaciones, con estrellas de su cultura, que se traza rápido
    val cons = Constellations.cultural[c.id]?.firstOrNull() ?: return
    val area = Offset(w * 0.2f, w * 0.56f); val s = w * 0.6f
    val pts = cons.points.map { (x, y) -> Offset(area.x + x * s, area.y + y * s * 0.7f) }
    val lp = f01(local, 0.1f, 0.6f)
    val shown = (cons.lines.size * lp).toInt()
    cons.lines.take(shown).forEach { (p, q) -> drawLine(c.accent.copy(alpha = 0.85f * a), pts[p], pts[q], 2f * density, StrokeCap.Round) }
    pts.forEach { c.drawStar(this, it, w * 0.025f, c.star.copy(alpha = a)) }
}

private fun DrawScope.sceneTime(t: Float) {
    val w = size.width; val c = Offset(w / 2, w / 2)
    // el reloj late con cada tiempo y se acelera con el redoble
    val beatPhase = (t % 0.5f) / 0.5f
    val r = w * 0.32f * (1f + 0.05f * (1f - beatPhase) * f01(t, 0f, 0.2f))
    drawCircle(Night.Surface, r, c)
    drawCircle(Night.Gold, r, c, style = Stroke(4f * density))
    for (k in 0 until 12) {
        val a = k * PI.toFloat() / 6
        drawLine(Night.Mist, c + Offset(cos(a), sin(a)) * (r * 0.85f), c + Offset(cos(a), sin(a)) * (r * 0.95f), 2f * density)
    }
    val turns = t * 0.5f + t * t * 0.35f
    val hand = -PI.toFloat() / 2 + turns * 2 * PI.toFloat()
    val handEnd = c + Offset(cos(hand), sin(hand)) * (r * 0.8f)
    // estela de la aguja
    for (k in 1..6) {
        val h = hand - k * 0.12f * (0.3f + t)
        drawLine(Night.Gold.copy(alpha = 0.12f * (7 - k) / 6f), c, c + Offset(cos(h), sin(h)) * (r * 0.8f), 3f * density, StrokeCap.Round)
    }
    drawLine(Night.Gold, c, handEnd, 4f * density, StrokeCap.Round)
    glowingStar(handEnd, w * 0.02f, t * 4, 0.6f)
    glowingStar(c, w * 0.03f, t * 3, 0.6f)
}

private fun DrawScope.sceneFinale(t: Float) {
    val w = size.width; val c = Offset(w / 2, w / 2)
    val burst = f01(t, 0f, 1.2f)
    if (burst < 1f) {
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.7f * (1f - burst)), Color.Transparent), c, w * 0.6f), w * 0.6f, c)
        drawCircle(Night.Gold.copy(alpha = 0.7f * (1f - burst)), w * 0.55f * easeOut(burst), c, style = Stroke(4f * density))
    }
    rotate(t * 12f, c) {
        for (k in 0 until 16) { // rayos
            val a = k * PI.toFloat() / 8
            val len = w * (0.22f + 0.2f * easeOut(burst)) * (if (k % 2 == 0) 1f else 0.6f)
            drawLine(Color(0xFFFFE9B0).copy(alpha = 0.35f), c, c + Offset(cos(a), sin(a)) * len, 2f * density, StrokeCap.Round)
        }
    }
    for (k in 0 until 12) { // anillo de estrellas que se abre y gira
        val ang = k * 2 * PI.toFloat() / 12 - t * 0.5f
        val rr = w * (0.1f + 0.3f * easeOut(f01(t, 0f, 1f)))
        glowingStar(c + Offset(cos(ang), sin(ang)) * rr, w * 0.02f, t * 3 + k, 0.5f, easeOut(f01(t, 0f, 0.4f)))
    }
    glowingStar(c, w * 0.13f * easeOut(f01(t, 0f, 0.5f)), t * 2f, 0.7f)
}
