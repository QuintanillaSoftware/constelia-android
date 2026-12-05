package com.tuestudio.constelia.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel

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
)

// Ejemplo válido de 4×4: estrellas en (0,1), (1,3), (2,0), (3,2).
private val MINI_REGIONS = intArrayOf(
    0, 0, 1, 1,
    0, 2, 1, 1,
    2, 2, 3, 1,
    2, 3, 3, 3,
)
private val MINI_SOLUTION = listOf(1, 7, 8, 14)

private val PAGES = listOf(
    RulePage(
        "El objetivo",
        "Coloca estrellas en el tablero. Este tablero tiene 4 filas, 4 columnas y 4 zonas de color, así que necesita 4 estrellas. " +
            "Las zonas también se distinguen por su dibujo y por el borde dorado.",
        stars = MINI_SOLUTION,
    ),
    RulePage(
        "Regla 1 · Una estrella por fila",
        "Cada fila (de izquierda a derecha) lleva exactamente una estrella. Aquí, la fila resaltada tiene dos: eso no vale, por eso se ven en rojo.",
        stars = listOf(1), badStars = listOf(4, 7), highlight = listOf(4, 5, 6, 7),
    ),
    RulePage(
        "Regla 2 · Una estrella por columna",
        "Cada columna (de arriba abajo) lleva exactamente una estrella. Dos estrellas en la misma columna también se marcan en rojo.",
        badStars = listOf(1, 13), highlight = listOf(1, 5, 9, 13),
    ),
    RulePage(
        "Regla 3 · Una estrella por zona de color",
        "Cada zona de color lleva exactamente una estrella. La zona resaltada tiene dos estrellas: no vale.",
        badStars = listOf(2, 11), highlight = listOf(2, 3, 6, 7, 11),
    ),
    RulePage(
        "Regla 4 · Las estrellas no se tocan",
        "Dos estrellas nunca pueden estar juntas, ni siquiera en diagonal. Siempre debe haber al menos una celda de espacio.",
        badStars = listOf(5, 10),
    ),
    RulePage(
        "Tus herramientas",
        "✦ Estrella: pon o quita una estrella.\n" +
            "✕ Marca X: anota \"aquí seguro NO va estrella\". Ayuda a ver dónde quedan lugares libres.\n" +
            "✎ Nota: un puntito de \"quizá aquí\". No cuenta para la solución.\n\n" +
            "Verificar te dice si algo está mal, sin darte la respuesta. Pista te enseña el siguiente paso lógico. " +
            "No hay vidas: equivocarte no cuesta nada.",
        stars = listOf(1), xs = listOf(0, 2, 3, 4, 5, 6), pencil = listOf(8, 15),
    ),
    RulePage(
        "El truco para empezar",
        "Cuando pones una estrella, toda su fila, su columna, su zona y las 8 celdas que la rodean quedan prohibidas. " +
            "Márcalas con X. Luego busca una fila, columna o zona donde quede UN solo lugar libre: ahí va la siguiente estrella.",
        stars = listOf(1), xs = listOf(0, 2, 3, 4, 5, 6, 9, 13),
    ),
)

/** Reglas paso a paso. Se usa en el tutorial y en "¿Cómo se juega?". */
@Composable
fun RulesPager(onFinish: () -> Unit, finishLabel: String, onSkip: (() -> Unit)? = null) {
    var page by remember { mutableIntStateOf(0) }
    val p = PAGES[page]
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("¿CÓMO SE JUEGA?", fontFamily = FontFamily.Serif, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.weight(1f))
            Text("${page + 1} / ${PAGES.size}", color = Night.Mist)
        }
        Spacer(Modifier.height(12.dp))
        Text(p.title, fontFamily = FontFamily.Serif, fontSize = 22.sp, color = Night.Text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        MiniBoard(p, Modifier.fillMaxWidth(0.7f))
        Spacer(Modifier.height(16.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(p.text, color = Night.Text, fontSize = 16.sp, lineHeight = 23.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) TextButton(onClick = { page-- }) { Text("‹ Atrás", color = Night.Mist) }
            else if (onSkip != null) TextButton(onClick = onSkip) { Text("Ya sé jugar", color = Night.Mist) }
            else Spacer(Modifier.width(8.dp))
            Button(
                onClick = { if (page < PAGES.size - 1) page++ else onFinish() },
                colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
            ) { Text(if (page < PAGES.size - 1) "Siguiente ›" else finishLabel, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun MiniBoard(p: RulePage, modifier: Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val n = 4
        val cs = size.width / n
        val gap = 2.dp.toPx()
        for (i in 0 until n * n) {
            val r = i / n; val c = i % n
            val tl = Offset(c * cs + gap / 2, r * cs + gap / 2)
            val sz = Size(cs - gap, cs - gap)
            val col = Night.regionColors[MINI_REGIONS[i]]
            drawRoundRect(col.copy(alpha = if (p.colored) 0.45f else 0.15f), tl, sz, CornerRadius(5.dp.toPx()))
            if (i in p.highlight) drawRoundRect(Night.Gold.copy(alpha = 0.25f), tl, sz, CornerRadius(5.dp.toPx()))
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
        for (i in 0 until n * n) {
            val center = Offset((i % n) * cs + cs / 2, (i / n) * cs + cs / 2)
            when (i) {
                in p.badStars -> drawStar(center, cs * 0.34f, Night.Alert)
                in p.stars -> drawStar(center, cs * 0.34f, Night.Gold)
                in p.xs -> {
                    val d = cs * 0.16f; val w = 2.dp.toPx()
                    drawLine(Night.Mist, center + Offset(-d, -d), center + Offset(d, d), w, StrokeCap.Round)
                    drawLine(Night.Mist, center + Offset(-d, d), center + Offset(d, -d), w, StrokeCap.Round)
                }
                in p.pencil -> drawCircle(Night.Gold, cs * 0.09f, center, style = Stroke(2.dp.toPx()))
            }
        }
    }
}

/** Tutorial obligatorio la primera vez: reglas + un cielo 5×5 guiado paso a paso. */
@Composable
fun TutorialScreen(vm: GameViewModel) {
    BackHandler { /* el tutorial no se cierra con Atrás: se usa "Ya sé jugar" */ }
    when (vm.tutPhase) {
        0 -> RulesPager(onFinish = { vm.startGuidedSky() }, finishLabel = "Probar un cielo ›", onSkip = { vm.finishTutorial() })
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
        Text("TU PRIMER CIELO", fontFamily = FontFamily.Serif, letterSpacing = 3.sp, color = Night.Gold)
        Text("✦ $placed de ${s.n} estrellas", color = Night.Text, fontSize = 16.sp)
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
            vm.tutPhase == 2 -> "¡Lo lograste! Así se resuelve cada cielo: con lógica, paso a paso, sin adivinar. " +
                "Si te atascas, la Pista te enseña el siguiente paso como lo hicimos aquí."
            step == null -> "…"
            step.placeStars.isNotEmpty() -> "${step.explanation}\n\nToca la celda con el borde dorado para poner la estrella."
            else -> "${step.explanation}\n\nPulsa \"Marcar las X\" para anotarlo."
        }
        Text(text, color = Night.Text, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        vm.tutMessage?.let { Text(it, color = Night.Gold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { vm.finishTutorial() }) { Text("Saltar", color = Night.Mist) }
            when {
                vm.tutPhase == 2 -> Button(
                    onClick = { vm.finishTutorial() },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
                ) { Text("¡A jugar!", fontWeight = FontWeight.SemiBold) }
                step != null && step.placeStars.isEmpty() -> Button(
                    onClick = { vm.tutorialApplyX() },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
                ) { Text("Marcar las X", fontWeight = FontWeight.SemiBold) }
                else -> OutlinedButton(onClick = {}, enabled = false) { Text("Toca la celda dorada") }
            }
        }
    }
}

/** "¿Cómo se juega?" siempre disponible (portada y pantalla de juego). */
@Composable
fun HowToScreen(vm: GameViewModel) {
    BackHandler { vm.closeHowTo() }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { RulesPager(onFinish = { vm.closeHowTo() }, finishLabel = "Entendido") }
        TextButton(onClick = { vm.startTutorial(); vm.startGuidedSky() }, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp)) {
            Text("Repetir el cielo guiado", color = Night.Mist)
        }
    }
}
