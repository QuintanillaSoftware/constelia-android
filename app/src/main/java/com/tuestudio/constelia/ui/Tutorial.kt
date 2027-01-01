package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.audio.SoundPlayer
import kotlinx.coroutines.delay
import kotlin.math.sin

/** Una página de reglas con un mini tablero de ejemplo (4×4). */
private class RulePage(
    val title: String,
    val text: String,
    val stars: List<Int> = emptyList(),
    val badStars: List<Int> = emptyList(),
    val xs: List<Int> = emptyList(),
    val pencil: List<Int> = emptyList(),
    val highlight: List<Int> = emptyList(),
    val colored: Boolean = true,
    /** Estrella mal puesta que se desliza a su lugar correcto (animación "así no → así sí"). */
    val move: Pair<Int, Int>? = null,
    /** Las estrellas se encienden una a una y corre el reloj (página del objetivo). */
    val timer: Boolean = false,
    /** Las X aparecen una a una (página del truco). */
    val xsAppear: Boolean = false,
    /** v1.10: pasan estrellas fugaces, se atrapan y se enciende «Verificar». */
    val shooting: Boolean = false,
)

/** Ciclo de la página de las estrellas fugaces: 5 estrellas de 1,3 s y 2,5 s con Verificar encendido. */
private const val STAR_S = 1.3f
private const val STARS_CYCLE_S = STAR_S * 5 + 2.5f
/** En qué parte de su vuelo se atrapa cada estrella. */
private const val CATCH_AT = 0.55f

/** Estrellas atrapadas hasta ahora en la animación (0 a 5). */
private fun caughtAt(t: Float): Int = (((t % STARS_CYCLE_S) / STAR_S) + 1f - CATCH_AT).toInt().coerceIn(0, 5)

/** Ciclo de la animación "así no → así sí": 1,8 s mal, 1 s moviéndose, 2,2 s bien. */
private const val WRONG_S = 1.8f
private const val MOVE_S = 1.0f
private const val CYCLE_S = 5.0f

// Ejemplo válido de 4×4: estrellas en (0,1), (1,3), (2,0), (3,2).
private val MINI_REGIONS = intArrayOf(
    0, 0, 1, 1,
    0, 2, 1, 1,
    2, 2, 3, 1,
    2, 3, 3, 3,
)
private val MINI_SOLUTION = listOf(1, 7, 8, 14)

private fun rulePages() = listOf(
    RulePage(
        tr("El objetivo"),
        tr("Coloca estrellas en el tablero. Este tablero tiene 4 filas, 4 columnas y 4 zonas de color, así que necesita 4 estrellas. Las zonas también se distinguen por su dibujo y por el borde dorado.\n\n⏱ El reto: resolver cada cielo en el MENOR TIEMPO POSIBLE. El reloj corre mientras juegas y tus mejores tiempos quedan guardados para que intentes superarlos."),
        stars = MINI_SOLUTION, timer = true,
    ),
    RulePage(
        tr("Regla 1 · Una estrella por fila"),
        tr("Cada fila (de izquierda a derecha) lleva exactamente una estrella. Mira: en la fila resaltada hay dos estrellas (en rojo, así no vale). La estrella sobrante se mueve a otra fila y todo queda bien."),
        stars = listOf(7), move = 4 to 8, highlight = listOf(4, 5, 6, 7),
    ),
    RulePage(
        tr("Regla 2 · Una estrella por columna"),
        tr("Cada columna (de arriba abajo) lleva exactamente una estrella. Dos estrellas en la misma columna se marcan en rojo; al mover una a otra columna, se arregla."),
        stars = listOf(1), move = 13 to 14, highlight = listOf(1, 5, 9, 13),
    ),
    RulePage(
        tr("Regla 3 · Una estrella por zona de color"),
        tr("Cada zona de color lleva exactamente una estrella. La zona resaltada empieza con dos estrellas: no vale. Una se muda a otra zona y queda correcto."),
        stars = listOf(2), move = 11 to 8, highlight = listOf(2, 3, 6, 7, 11),
    ),
    RulePage(
        tr("Regla 4 · Las estrellas no se tocan"),
        tr("Dos estrellas nunca pueden estar juntas, ni siquiera en diagonal. Mira cómo se separan: siempre debe haber al menos una celda de espacio."),
        stars = listOf(5), move = 10 to 15,
    ),
    RulePage(
        tr("Tus herramientas"),
        tr("✦ Estrella: pon o quita una estrella.\n✕ Marca X: anota \"aquí seguro NO va estrella\". Ayuda a ver dónde quedan lugares libres.\n✎ Nota: un puntito de \"quizá aquí\". No cuenta para la solución.\n\nPista llama a Lucero: te muestra dónde mirar, te explica por qué y tú haces el movimiento. No hay vidas: equivocarte no cuesta nada, pero el reloj sigue corriendo ⏱."),
        stars = listOf(1), xs = listOf(0, 2, 3, 4, 5, 6), pencil = listOf(8, 15),
    ),
    RulePage(
        tr("Estrellas fugaces y Verificar"),
        tr("Mientras juegas, cruzan estrellas fugaces por el tablero. Tócalas antes de que se vayan: también pasa una al cerrar una zona (su estrella puesta y todo lo demás con X).\n\n✓ Verificar te dice si algo está mal, sin darte la respuesta. Empieza dormido: cada 5 estrellas fugaces que atrapes te dan un uso. Lo que juntes se guarda para el próximo cielo."),
        stars = listOf(1), xs = listOf(0, 4), shooting = true,
    ),
    RulePage(
        tr("El truco para empezar"),
        tr("Cuando pones una estrella, toda su fila, su columna, su zona y las 8 celdas que la rodean quedan prohibidas. Márcalas con X. Luego busca una fila, columna o zona donde quede UN solo lugar libre: ahí va la siguiente estrella. Con este truco irás mucho más rápido."),
        stars = listOf(1), xs = listOf(0, 2, 3, 4, 5, 6, 9, 13), xsAppear = true,
    ),
)

/** Reglas paso a paso. Se usa en el tutorial y en "¿Cómo se juega?". */
@Composable
fun RulesPager(onFinish: () -> Unit, finishLabel: String, onSkip: (() -> Unit)? = null) {
    var page by remember { mutableIntStateOf(0) }
    val pages = remember(com.tuestudio.constelia.core.I18n.lang) { rulePages() }
    val p = pages[page]
    val seconds = rememberSeconds()
    val t0 = remember(page) { seconds.value }
    val local = seconds.value - t0
    // Sonidos del mini tablero: campanita cuando la estrella llega a su lugar
    // o cuando se enciende cada estrella del objetivo.
    LaunchedEffect(page) {
        when {
            p.move != null -> while (true) {
                delay(150); SoundPlayer.error() // "así no": suena el error
                delay(((WRONG_S + MOVE_S) * 1000).toLong() - 150); SoundPlayer.chime(7, 0.28) // "así sí"
                delay(((CYCLE_S - WRONG_S - MOVE_S) * 1000).toLong())
            }
            p.timer -> while (true) {
                for (k in 0 until 4) { delay(600); SoundPlayer.chime(k * 2, 0.22) }
                delay(5600 - 2400)
            }
            p.shooting -> while (true) {
                delay((STAR_S * CATCH_AT * 1000).toLong())
                for (k in 0 until 5) { SoundPlayer.chime(if (k < 4) k * 2 else 9, 0.24); if (k < 4) delay((STAR_S * 1000).toLong()) }
                delay(((STARS_CYCLE_S - STAR_S * (4 + CATCH_AT)) * 1000).toLong())
            }
        }
    }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("¿CÓMO SE JUEGA?"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.weight(1f))
            Text("${page + 1} / ${pages.size}", color = Night.Mist)
        }
        Spacer(Modifier.height(12.dp))
        Text(p.title, fontFamily = Cinzel, fontSize = 22.sp, color = Night.Text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        MiniBoard(p, local, Modifier.fillMaxWidth(0.7f))
        Spacer(Modifier.height(8.dp))
        val m = p.move
        when {
            m != null -> {
                val ph = local % CYCLE_S
                when {
                    ph < WRONG_S -> Text(tr("✗  Así no"), color = Night.Alert, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    ph < WRONG_S + MOVE_S -> Text(tr("…moviendo la estrella…"), color = Night.Mist, fontSize = 20.sp)
                    else -> Text(tr("✓  Así sí"), color = Color(0xFF6FE3A1), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            p.shooting -> {
                val k = caughtAt(local)
                if (k < 5) Text("🌠  $k / 5", color = Night.Gold, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                else Text(tr("✓  ¡Verificar activado!"), color = Color(0xFF6FE3A1), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            p.timer -> {
                val ph = local % 5.6f
                val secs = (3 + ph * 4).toInt()
                Text(tr("⏱ 00:{0}  ·  ¡lo más rápido posible!", secs.toString().padStart(2, '0')), color = Night.Gold, fontSize = 19.sp)
            }
            else -> Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(p.text, color = Night.Text, fontSize = 18.sp, lineHeight = 26.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) TextButton(onClick = { page-- }) { Text(tr("‹ Atrás"), color = Night.Mist) }
            else if (onSkip != null) TextButton(onClick = onSkip) { Text(tr("Ya sé jugar"), color = Night.Mist) }
            else Spacer(Modifier.width(8.dp))
            Button(
                onClick = { if (page < pages.size - 1) page++ else onFinish() },
                colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
            ) { Text(if (page < pages.size - 1) tr("Siguiente ›") else finishLabel, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun MiniBoard(p: RulePage, t: Float, modifier: Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val n = 4
        val cs = size.width / n
        val gap = 2.dp.toPx()
        val m = p.move
        val ph = t % CYCLE_S
        val wrong = m != null && ph < WRONG_S
        for (i in 0 until n * n) {
            val r = i / n; val c = i % n
            val tl = Offset(c * cs + gap / 2, r * cs + gap / 2)
            val sz = Size(cs - gap, cs - gap)
            val col = Night.regionColors[MINI_REGIONS[i]]
            drawRoundRect(col.copy(alpha = if (p.colored) 0.45f else 0.15f), tl, sz, CornerRadius(5.dp.toPx()))
            if (i in p.highlight) {
                // La zona en conflicto late en rojo mientras está mal; en dorado cuando ya está bien.
                val hl = if (wrong) Night.Alert.copy(alpha = 0.18f + 0.14f * sin(t * 6f)) else Night.Gold.copy(alpha = 0.22f)
                drawRoundRect(hl, tl, sz, CornerRadius(5.dp.toPx()))
            }
        }
        val thick = 2.5.dp.toPx()
        for (i in 0 until n * n) {
            val r = i / n; val c = i % n
            val x0 = c * cs; val y0 = r * cs; val x1 = x0 + cs; val y1 = y0 + cs
            val g = MINI_REGIONS[i]
            if (c == n - 1 || MINI_REGIONS[i + 1] != g) drawLine(Night.Line, Offset(x1, y0), Offset(x1, y1), thick, StrokeCap.Round)
            if (r == n - 1 || MINI_REGIONS[i + n] != g) drawLine(Night.Line, Offset(x0, y1), Offset(x1, y1), thick, StrokeCap.Round)
            if (c == 0) drawLine(Night.Line, Offset(x0, y0), Offset(x0, y1), thick, StrokeCap.Round)
            if (r == 0) drawLine(Night.Line, Offset(x0, y0), Offset(x1, y0), thick, StrokeCap.Round)
        }
        fun center(i: Int) = Offset((i % n) * cs + cs / 2, (i / n) * cs + cs / 2)
        // X (en el truco aparecen una a una) y notas de lápiz
        val xsShown = if (p.xsAppear) ((t % 6f - 0.8f) / 0.35f).toInt().coerceIn(0, p.xs.size) else p.xs.size
        p.xs.take(xsShown).forEach { i ->
            // Igual que en el juego: casilla negra con X blanca.
            val ctr = center(i); val d = cs * 0.19f; val w = 2.6.dp.toPx()
            drawRoundRect(Color.Black.copy(alpha = 0.92f), Offset((i % n) * cs + gap / 2, (i / n) * cs + gap / 2),
                Size(cs - gap, cs - gap), CornerRadius(5.dp.toPx()))
            drawLine(Color.White, ctr + Offset(-d, -d), ctr + Offset(d, d), w, StrokeCap.Round)
            drawLine(Color.White, ctr + Offset(-d, d), ctr + Offset(d, -d), w, StrokeCap.Round)
        }
        p.pencil.forEach { i -> drawCircle(Night.Gold, cs * 0.09f, center(i), style = Stroke(2.dp.toPx())) }

        // Estrellas fijas: SIEMPRE titilan. En el objetivo se encienden una a una.
        p.stars.forEachIndexed { k, i ->
            val shown = if (p.timer) ((t % 5.6f) / 0.6f - k).coerceIn(0f, 1f) else 1f
            if (shown <= 0f) return@forEachIndexed
            val red = wrong && (m != null && conflicts(i, m.first))
            pulsingStar(center(i), cs, t + k * 1.1f, if (red) Night.Alert else Night.Gold, shown)
        }
        // v1.10: la estrella fugaz cruza, se toca (destello) y suma.
        if (p.shooting) {
            val c = t % STARS_CYCLE_S
            val k = (c / STAR_S).toInt()
            if (k < 5) {
                val q = (c - k * STAR_S) / STAR_S
                val ltr = k % 2 == 0
                val from = Offset(size.width * (if (ltr) -0.1f else 1.1f), size.height * (0.10f + 0.09f * k))
                val to = Offset(size.width * (if (ltr) 1.1f else -0.1f), size.height * (0.55f + 0.09f * k))
                val dir = (to - from) / (to - from).getDistance()
                val head = from + (to - from) * minOf(q, CATCH_AT)
                if (q < CATCH_AT) {
                    val tail = head - dir * (size.width * 0.3f)
                    drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(0xFFFFF1C9)), tail, head), tail, head, 3.5.dp.toPx(), StrokeCap.Round)
                    drawStar(head, cs * 0.24f, Color.White)
                } else {
                    val f = (q - CATCH_AT) / (1f - CATCH_AT)
                    drawCircle(Night.Gold.copy(alpha = 0.8f * (1f - f)), cs * (0.25f + 0.7f * f), head, style = Stroke(3.dp.toPx()))
                    drawStar(head, cs * 0.26f * (1f - f), Color.White.copy(alpha = 1f - f))
                }
            }
        }
        // La estrella que se mueve: roja en el lugar equivocado, se desliza y se vuelve dorada.
        if (m != null) {
            val f = ((ph - WRONG_S) / MOVE_S).coerceIn(0f, 1f)
            val e = f * f * (3 - 2 * f) // movimiento suave
            val pos = center(m.first) + (center(m.second) - center(m.first)) * e
            val color = if (ph < WRONG_S) Night.Alert else if (f < 1f) Night.Mist else Night.Gold
            // Estela mientras viaja
            if (f in 0.01f..0.99f) drawLine(Night.Gold.copy(alpha = 0.35f), center(m.first), pos, cs * 0.12f, StrokeCap.Round)
            pulsingStar(pos, cs, t * 1.3f, color, 1f)
            // Destello al llegar
            if (ph >= WRONG_S + MOVE_S) {
                val k = ((ph - WRONG_S - MOVE_S) / 0.6f).coerceIn(0f, 1f)
                drawCircle(Night.Gold.copy(alpha = 0.6f * (1f - k)), cs * (0.3f + 0.6f * k), pos, style = Stroke(3.dp.toPx()))
            }
        }
    }
}

/** ¿Dos celdas del mini tablero rompen alguna regla entre sí? */
private fun conflicts(a: Int, b: Int): Boolean {
    val ra = a / 4; val ca = a % 4; val rb = b / 4; val cb = b % 4
    return ra == rb || ca == cb || MINI_REGIONS[a] == MINI_REGIONS[b] ||
        (kotlin.math.abs(ra - rb) <= 1 && kotlin.math.abs(ca - cb) <= 1)
}

/** Estrella del tutorial que palpita con halo (nunca se queda quieta). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.pulsingStar(
    center: Offset, cs: Float, phase: Float, color: Color, alpha: Float,
) {
    val beat = 0.5f + 0.5f * sin(phase * 3.2f)
    val glow = cs * (0.42f + 0.18f * beat)
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = (0.55f * beat + 0.2f) * alpha), Color.Transparent), center, glow),
        glow, center,
    )
    drawStar(center, cs * (0.31f + 0.05f * beat), color.copy(alpha = alpha))
    drawCircle(Color.White.copy(alpha = 0.7f * beat * alpha), cs * 0.05f, center)
}

/** Tutorial obligatorio la primera vez: reglas + un cielo 5×5 guiado paso a paso. */
@Composable
fun TutorialScreen(vm: GameViewModel) {
    BackHandler { /* el tutorial no se cierra con Atrás: se usa "Ya sé jugar" */ }
    when (vm.tutPhase) {
        0 -> RulesPager(onFinish = { vm.startGuidedSky() }, finishLabel = tr("Probar un cielo ›"), onSkip = { vm.finishTutorial() })
        else -> GuidedSky(vm)
    }
}

@Composable
private fun GuidedSky(vm: GameViewModel) {
    val s = vm.tutSession ?: return
    val step = vm.tutStep
    val version = vm.tutVersion
    val placed = s.stars().count { it }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(tr("TU PRIMER CIELO"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold)
        Text(tr("✦ {0} de {1} estrellas", placed, s.n), color = Night.Text, fontSize = 18.sp)
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Board(
                session = s, version = version, selectedCell = -1, highlight = false,
                hintFocus = step?.focus ?: emptyList(),
                hintCell = step?.placeStars?.firstOrNull() ?: -1,
                errorCell = -1,
                onTap = { i, _ -> vm.tutorialTap(i) },
                onDragStart = {}, onDragOver = {}, onDragEnd = {},
            )
        }
        val text = when {
            vm.tutPhase == 2 -> tr("¡Lo lograste! Así se resuelve cada cielo: con lógica, paso a paso, sin adivinar. Si te atascas, la Pista te enseña el siguiente paso como lo hicimos aquí.")
            step == null -> "…"
            step.placeStars.isNotEmpty() -> tr("{0}\n\nToca la celda con el borde dorado para poner la estrella.", step.explanation)
            else -> tr("{0}\n\nPulsa \"Marcar las X\" para anotarlo.", step.explanation)
        }
        Text(text, color = Night.Text, fontSize = 17.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
        vm.tutMessage?.let { Text(it, color = Night.Gold, fontSize = 17.sp, modifier = Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { vm.finishTutorial() }) { Text(tr("Saltar"), color = Night.Mist) }
            when {
                vm.tutPhase == 2 -> Button(
                    onClick = { vm.finishTutorial() },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
                ) { Text(tr("¡A jugar!"), fontWeight = FontWeight.SemiBold) }
                step != null && step.placeStars.isEmpty() -> Button(
                    onClick = { vm.tutorialApplyX() },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
                ) { Text(tr("Marcar las X"), fontWeight = FontWeight.SemiBold) }
                else -> OutlinedButton(onClick = {}, enabled = false) { Text(tr("Toca la celda dorada")) }
            }
        }
    }
}

/** "¿Cómo se juega?" siempre disponible (portada y pantalla de juego). */
@Composable
fun HowToScreen(vm: GameViewModel) {
    BackHandler { vm.closeHowTo() }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { RulesPager(onFinish = { vm.closeHowTo() }, finishLabel = tr("Entendido")) }
        Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { vm.openPromo() }) { Text(tr("▶ Ver el video"), color = Night.Gold) }
            TextButton(onClick = { vm.startTutorial(); vm.startGuidedSky() }) { Text(tr("Repetir el cielo guiado"), color = Night.Mist) }
        }
    }
}
