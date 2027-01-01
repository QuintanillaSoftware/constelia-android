package com.tuestudio.constelia.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.tuestudio.constelia.BuildConfig
import androidx.compose.ui.unit.dp
import com.tuestudio.constelia.core.Cell
import com.tuestudio.constelia.core.GameSession
import kotlin.math.PI
import kotlin.math.sin

/**
 * Tablero dibujado a mano con Canvas: regiones con color + TEXTURA (nadie
 * depende solo del color), bordes de región en oro, estrella de 4 puntas,
 * X fina, notas de lápiz, resaltado y conflictos en coral.
 */
@Composable
fun Board(
    session: GameSession,
    version: Int,
    selectedCell: Int,
    highlight: Boolean,
    hintFocus: List<Int>,
    hintCell: Int,
    errorCell: Int,
    onTap: (Int, Boolean) -> Unit,
    onDragStart: (Int) -> Unit,
    onDragOver: (Int) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tema de una cultura (Cielo ancestral): marco, colores y forma de estrella propios. */
    theme: CultureTheme? = null,
    /**
     * v1.0: toque con su posición (0..1 sobre la cuadrícula) ANTES de tocar la casilla.
     * Si devuelve true, el toque ya se usó (por ejemplo, para atrapar una estrella fugaz).
     */
    onTapAt: ((Float, Float) -> Boolean)? = null,
) {
    val n = session.n
    // Con tema de cultura se deja un marco decorado alrededor del tablero.
    val insetFrac = boardInsetFrac(theme)
    // Estilo (color + dibujo) de cada zona, elegido para que las vecinas contrasten.
    val styles = remember(session.puzzle) { regionStyles(n, session.puzzle.regions) }
    val tap by rememberUpdatedState(onTap)
    val dStart by rememberUpdatedState(onDragStart)
    val dOver by rememberUpdatedState(onDragOver)
    val dEnd by rememberUpdatedState(onDragEnd)
    val tapAt by rememberUpdatedState(onTapAt)

    fun gridPos(o: Offset, w: Float): Pair<Float, Float> {
        val inset = w * insetFrac
        val side = w - 2 * inset
        return (o.x - inset) / side to (o.y - inset) / side
    }

    fun cellAt(o: Offset, w: Float): Int {
        val inset = w * insetFrac
        val cs = (w - 2 * inset) / n
        val c = ((o.x - inset) / cs).toInt().coerceIn(0, n - 1)
        val r = ((o.y - inset) / cs).toInt().coerceIn(0, n - 1)
        return r * n + c
    }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .onGloballyPositioned { lc ->
                // Solo pruebas: posición del tablero, para el video promocional (toques reales con adb).
                if (BuildConfig.DEBUG) {
                    val o = lc.positionInWindow()
                    val w = lc.size.width.toFloat()
                    android.util.Log.i("ConsteliaDemo", "board ${o.x.toInt()} ${o.y.toInt()} ${w.toInt()} $n ${(w * insetFrac).toInt()}")
                }
            }
            .pointerInput(n) {
                detectTapGestures(
                    onTap = {
                        val (gx, gy) = gridPos(it, size.width.toFloat())
                        if (tapAt?.invoke(gx, gy) != true) tap(cellAt(it, size.width.toFloat()), false)
                    },
                    onLongPress = { tap(cellAt(it, size.width.toFloat()), true) },
                )
            }
            .pointerInput(n) {
                var last = -1
                detectDragGestures(
                    onDragStart = { o -> last = cellAt(o, size.width.toFloat()); dStart(last) },
                    onDrag = { change, _ ->
                        val c = cellAt(change.position, size.width.toFloat())
                        if (c != last) { last = c; dOver(c) }
                    },
                    onDragEnd = { dEnd() },
                    onDragCancel = { dEnd() },
                )
            },
    ) {
        if (version < 0) return@Canvas // leer "version" fuerza el redibujado cuando cambia el tablero
        val inset = size.width * insetFrac
        if (theme != null) {
            drawRoundRect(theme.bg, cornerRadius = CornerRadius(14.dp.toPx()))
            theme.drawFrame(this, size.width, inset)
        }
        translate(inset, inset) {
        val cs = (size.width - 2 * inset) / n
        val lineColor = theme?.accent ?: Night.Line
        val gap = 2.dp.toPx()
        val p = session.puzzle
        val conflicts = session.conflicts()
        val selRow = if (selectedCell >= 0) selectedCell / n else -1
        val selCol = if (selectedCell >= 0) selectedCell % n else -1
        val selReg = if (selectedCell >= 0) p.regions[selectedCell] else -1
        val focus = hintFocus.toHashSet()

        if (theme == null) drawRoundRect(Night.BgBottom, cornerRadius = CornerRadius(12.dp.toPx()))

        for (i in 0 until n * n) {
            val r = i / n; val c = i % n
            val tl = Offset(c * cs + gap / 2, r * cs + gap / 2)
            val sz = Size(cs - gap, cs - gap)
            val g = p.regions[i]
            val st = styles[g]
            val base = Night.regionColors[st]
            // Relleno más intenso (antes 42 %) y dibujo claro y visible encima.
            drawRoundRect(base.copy(alpha = 0.62f), tl, sz, CornerRadius(5.dp.toPx()))
            clipRect(tl.x, tl.y, tl.x + sz.width, tl.y + sz.height) {
                drawTexture(st, tl, sz, lerp(base, Color.White, 0.55f).copy(alpha = 0.62f))
            }
            // Casilla marcada con X: fondo negro para que contraste (la X va en blanco).
            if (session.cells[i] == Cell.X) drawRoundRect(Color.Black.copy(alpha = 0.92f), tl, sz, CornerRadius(5.dp.toPx()))
            if (highlight && selectedCell >= 0 && (r == selRow || c == selCol || g == selReg)) {
                drawRoundRect(Color.White.copy(alpha = 0.10f), tl, sz, CornerRadius(5.dp.toPx()))
            }
            if (i in focus) drawRoundRect(Night.Gold.copy(alpha = 0.22f), tl, sz, CornerRadius(5.dp.toPx()))
        }

        // Bordes de región gruesos en oro, como fronteras de un mapa antiguo.
        val thick = 3.5.dp.toPx()
        for (i in 0 until n * n) {
            val r = i / n; val c = i % n
            val x0 = c * cs; val y0 = r * cs; val x1 = x0 + cs; val y1 = y0 + cs
            val g = p.regions[i]
            if (c == n - 1 || p.regions[i + 1] != g) drawLine(lineColor, Offset(x1, y0), Offset(x1, y1), thick, StrokeCap.Round)
            if (r == n - 1 || p.regions[i + n] != g) drawLine(lineColor, Offset(x0, y1), Offset(x1, y1), thick, StrokeCap.Round)
            if (c == 0) drawLine(lineColor, Offset(x0, y0), Offset(x0, y1), thick, StrokeCap.Round)
            if (r == 0) drawLine(lineColor, Offset(x0, y0), Offset(x1, y0), thick, StrokeCap.Round)
        }

        // Contenido de las celdas.
        for (i in 0 until n * n) {
            val r = i / n; val c = i % n
            val center = Offset(c * cs + cs / 2, r * cs + cs / 2)
            when (session.cells[i]) {
                Cell.STAR -> {
                    // Sombra oscura detrás: la estrella resalta sobre cualquier color de zona.
                    if (theme != null) {
                        // Estrella propia de la cultura; el error se sigue viendo en rojo.
                        theme.drawStar(this, center, cs * 0.38f, if (i in conflicts) Night.Alert else theme.star)
                    } else {
                        drawStar(center + Offset(0f, 1.2f * density), cs * 0.40f, Color.Black.copy(alpha = 0.55f), glow = false)
                        drawStar(center, cs * 0.36f, if (i in conflicts) Night.Alert else Night.Gold)
                    }
                }
                Cell.X -> {
                    val d = cs * 0.19f
                    val w = 2.6.dp.toPx()
                    drawLine(Color.White, center + Offset(-d, -d), center + Offset(d, d), w, StrokeCap.Round)
                    drawLine(Color.White, center + Offset(-d, d), center + Offset(d, -d), w, StrokeCap.Round)
                }
                else -> if (session.pencil[i]) {
                    drawCircle(Night.Gold.copy(alpha = 0.85f), cs * 0.09f, center, style = Stroke(1.6.dp.toPx()))
                }
            }
            if (i == hintCell) {
                drawRoundRect(Night.Gold, Offset(c * cs + 3, r * cs + 3), Size(cs - 6, cs - 6),
                    CornerRadius(6.dp.toPx()), style = Stroke(3.dp.toPx()))
            }
            if (i == errorCell) {
                drawRoundRect(Night.Alert, Offset(c * cs + 3, r * cs + 3), Size(cs - 6, cs - 6),
                    CornerRadius(6.dp.toPx()), style = Stroke(3.dp.toPx()))
            }
        }
        }
    }
}

/** Fracción del ancho que ocupa el marco decorado (solo con tema de cultura). */
fun boardInsetFrac(theme: CultureTheme?): Float = if (theme != null) 0.055f else 0f

/** Estilo de cada zona (índice de color y de dibujo), con vecinas bien distintas. */
fun regionStyles(n: Int, regions: IntArray): IntArray =
    com.tuestudio.constelia.core.RegionPalette.assign(n, regions, Night.regionHues)

/** Destello de 4 puntas con halo suave (sección 7.4). */
fun DrawScope.drawStar(center: Offset, radius: Float, color: Color, glow: Boolean = true) {
    // Al empezar una animación el radio es 0, y Android no admite un degradado sin radio.
    if (radius <= 0.1f) return
    if (glow) {
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), center, radius * 1.5f),
            radius * 1.5f, center,
        )
    }
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color)
}

/** 10 texturas: puntos, diagonales, cruces, ondas, verticales, anillos, cuadros, triángulos, estrellitas, horizontales. */
private fun DrawScope.drawTexture(region: Int, tl: Offset, sz: Size, color: Color) {
    val step = sz.width / 3.5f
    val w = 1.7f * density
    when (region % 10) {
        0 -> forGrid(tl, sz, step) { o -> drawCircle(color, w * 1.3f, o) }
        1 -> { var x = -sz.height; while (x < sz.width) { drawLine(color, Offset(tl.x + x, tl.y + sz.height), Offset(tl.x + x + sz.height, tl.y), w); x += step } }
        2 -> forGrid(tl, sz, step) { o -> val d = step * 0.18f
            drawLine(color, o + Offset(-d, 0f), o + Offset(d, 0f), w); drawLine(color, o + Offset(0f, -d), o + Offset(0f, d), w) }
        3 -> { var y = step / 2; while (y < sz.height) {
            val path = Path(); path.moveTo(tl.x, tl.y + y)
            var x = 0f; while (x <= sz.width) { path.lineTo(tl.x + x, tl.y + y + sin(x / step * 2 * PI).toFloat() * step * 0.15f); x += 2f }
            drawPath(path, color, style = Stroke(w)); y += step } }
        4 -> { var x = step / 2; while (x < sz.width) { drawLine(color, Offset(tl.x + x, tl.y), Offset(tl.x + x, tl.y + sz.height), w); x += step } }
        5 -> forGrid(tl, sz, step) { o -> drawCircle(color, step * 0.2f, o, style = Stroke(w)) }
        6 -> forGrid(tl, sz, step) { o -> val d = step * 0.18f; drawRect(color, o - Offset(d, d), Size(2 * d, 2 * d), style = Stroke(w)) }
        7 -> forGrid(tl, sz, step) { o -> val d = step * 0.2f
            val t = Path().apply { moveTo(o.x, o.y - d); lineTo(o.x + d, o.y + d); lineTo(o.x - d, o.y + d); close() }
            drawPath(t, color, style = Stroke(w)) }
        8 -> forGrid(tl, sz, step) { o -> drawStar(o, step * 0.2f, color, glow = false) }
        else -> { var y = step / 2; while (y < sz.height) { drawLine(color, Offset(tl.x, tl.y + y), Offset(tl.x + sz.width, tl.y + y), w); y += step } }
    }
}

private inline fun forGrid(tl: Offset, sz: Size, step: Float, f: (Offset) -> Unit) {
    var y = step / 2
    while (y < sz.height) {
        var x = step / 2
        while (x < sz.width) { f(Offset(tl.x + x, tl.y + y)); x += step }
        y += step
    }
}

/**
 * v1.8.0: lo que señala una pista, imposible de no ver. Las casillas de la zona
 * parpadean alternando claro y oscuro (cambia el contraste, no solo el color),
 * con un borde grueso amarillo/negro; la casilla exacta tiene un anillo que
 * crece y se encoge. Parpadeo de ~1,4 veces por segundo (por debajo de 3 Hz,
 * seguro para personas fotosensibles). Con "movimiento reducido" el anillo no
 * cambia de tamaño, pero el contraste sigue alternando.
 */
@Composable
fun HintPulseLayer(focus: List<Int>, cell: Int, n: Int, insetFrac: Float, motion: Boolean, modifier: Modifier = Modifier) {
    if (focus.isEmpty() && cell < 0) return
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "pista")
    val phase by t.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ), label = "fase",
    )
    val bright = Color(0xFFFFE600)
    val focusSet = focus.toHashSet()
    Canvas(modifier) {
        val inset = size.width * insetFrac
        translate(inset, inset) {
            val cs = (size.width - 2 * inset) / n
            // Relleno que alterna entre claro y oscuro: el cambio de contraste se ve con cualquier color de zona.
            val fill = lerp(Color.Black.copy(alpha = 0.55f), Color.White.copy(alpha = 0.6f), phase)
            for (i in focusSet) {
                val r = i / n; val c = i % n
                drawRect(fill, Offset(c * cs, r * cs), Size(cs, cs))
            }
            // Borde grueso alrededor de toda la zona señalada (amarillo ↔ negro).
            val edge = lerp(Color.Black, bright, phase)
            val w = 4.dp.toPx()
            for (i in focusSet) {
                val r = i / n; val c = i % n
                val x0 = c * cs; val y0 = r * cs; val x1 = x0 + cs; val y1 = y0 + cs
                if (r == 0 || (i - n) !in focusSet) drawLine(edge, Offset(x0, y0), Offset(x1, y0), w, StrokeCap.Round)
                if (r == n - 1 || (i + n) !in focusSet) drawLine(edge, Offset(x0, y1), Offset(x1, y1), w, StrokeCap.Round)
                if (c == 0 || (i - 1) !in focusSet) drawLine(edge, Offset(x0, y0), Offset(x0, y1), w, StrokeCap.Round)
                if (c == n - 1 || (i + 1) !in focusSet) drawLine(edge, Offset(x1, y0), Offset(x1, y1), w, StrokeCap.Round)
            }
            // La casilla exacta: anillo doble que late (crece y se encoge) y cambia de color.
            if (cell >= 0) {
                val r = cell / n; val c = cell % n
                val center = Offset(c * cs + cs / 2, r * cs + cs / 2)
                val scale = if (motion) 0.85f + 0.5f * phase else 1.1f
                val half = cs / 2 * scale
                val ring = lerp(Color(0xFFFF2D95), bright, phase)
                drawRoundRect(Color.Black, center - Offset(half, half), Size(2 * half, 2 * half),
                    CornerRadius(8.dp.toPx()), style = Stroke(8.dp.toPx()))
                drawRoundRect(ring, center - Offset(half, half), Size(2 * half, 2 * half),
                    CornerRadius(8.dp.toPx()), style = Stroke(5.dp.toPx()))
                drawCircle(ring.copy(alpha = 0.35f + 0.4f * phase), cs * 0.16f, center)
            }
        }
    }
}
