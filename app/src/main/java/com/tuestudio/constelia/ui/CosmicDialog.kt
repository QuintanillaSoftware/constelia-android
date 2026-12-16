package com.tuestudio.constelia.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tuestudio.constelia.core.tr
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * v1.8.0: ventana temática de Constelia para ofrecer pistas y recompensas.
 * Nada de cuadro gris del sistema: es un pedazo de cielo nocturno con estrellas
 * que titilan, una fugaz que lo cruza, un dibujo animado arriba (que reacciona
 * al tocarlo con un estallido de chispas), título en Cinzel con brillo,
 * textos en Lexend y botones dorados. Con "movimiento reducido" todo queda
 * quieto pero igual de bonito.
 */
@Composable
fun CosmicDialog(
    title: String,
    onDismiss: () -> Unit,
    art: DrawScope.(t: Float, burst: Float) -> Unit,
    primary: String?,
    onPrimary: () -> Unit,
    secondary: String?,
    onSecondary: () -> Unit = onDismiss,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val reduce = LocalCosmos.current.reduce
        val seconds = rememberSeconds()
        val burst = remember { Animatable(1f) }
        val scope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current
        val sky = remember { List(46) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) } }
        val shape = RoundedCornerShape(26.dp)
        Box(
            Modifier.padding(horizontal = 22.dp).widthIn(max = 460.dp).fillMaxWidth().cosmicEnter()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF1E2458), Color(0xFF0E1233), Color(0xFF070A1F))))
                .border(BorderStroke(2.dp, Brush.linearGradient(listOf(Night.Gold, Color(0xFFFFF1C9), Night.Gold.copy(alpha = 0.5f), Night.Gold))), shape),
        ) {
            // Fondo vivo: estrellas que titilan y una estrella fugaz cada pocos segundos.
            Canvas(Modifier.matchParentSize()) {
                val t = if (reduce) 0f else seconds.value
                for ((k, s) in sky.withIndex()) {
                    val tw = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * (1.2f + s.third * 2f) + k))
                    drawCircle(Color.White.copy(alpha = 0.18f + 0.5f * tw * s.third), (0.8f + 1.6f * s.third) * density,
                        Offset(s.first * size.width, s.second * size.height))
                }
                if (!reduce) {
                    val cycle = (t % 6f) / 1.3f
                    if (cycle < 1f) {
                        val a = Offset(size.width * (1.1f - cycle * 1.3f), size.height * (0.05f + cycle * 0.25f))
                        val tail = a + Offset(70.dp.toPx(), -16.dp.toPx())
                        drawLine(Brush.linearGradient(listOf(Color.White, Color.Transparent), a, tail), a, tail, 2.dp.toPx(), StrokeCap.Round)
                        drawCircle(Color.White, 2.dp.toPx(), a)
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Arte animado e interactivo: al tocarlo, estalla en chispas.
                Canvas(
                    Modifier.fillMaxWidth().height(132.dp).pointerInput(Unit) {
                        detectTapGestures {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch { burst.snapTo(0f); burst.animateTo(1f, tween(900)) }
                        }
                    },
                ) {
                    val t = if (reduce) 1.3f else seconds.value
                    art(t, burst.value)
                    sparkles(burst.value)
                }
                Spacer(Modifier.height(6.dp))
                ShimmerTitle(title, 24, Modifier.padding(bottom = 6.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
                Spacer(Modifier.height(14.dp))
                if (primary != null) GoldButton(primary) { onPrimary() }
                if (secondary != null) OutlinedButton(
                    onClick = onSecondary,
                    border = BorderStroke(1.dp, Night.Gold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 50.dp),
                ) { Text(secondary, color = Night.Text, fontSize = 16.sp) }
            }
        }
    }
}

/** Fila de "lo que recibes": tres medallones con ícono y texto corto. */
@Composable
fun CosmicPerks(items: List<Pair<String, String>>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((icon, label) in items) {
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Night.Gold.copy(alpha = 0.20f), Night.Gold.copy(alpha = 0.05f))))
                    .border(1.dp, Night.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(icon, fontSize = 24.sp)
                Text(label, color = Night.Text, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
            }
        }
    }
}

/** Texto de cuerpo de las ventanas temáticas. */
@Composable
fun CosmicText(text: String, color: Color = Night.Text, size: Int = 16, bold: Boolean = false) {
    Text(text, color = color, fontSize = size.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
}

/** Chispas doradas que salen del centro al tocar el dibujo. */
private fun DrawScope.sparkles(p: Float) {
    if (p >= 1f) return
    val c = Offset(size.width / 2, size.height / 2)
    for (k in 0 until 14) {
        val a = k / 14f * 2 * PI.toFloat()
        val d = p * size.height * 0.75f
        drawStar(c + Offset(cos(a) * d, sin(a) * d), (1f - p) * 7.dp.toPx(), Color(0xFFFFE08A).copy(alpha = 1f - p), glow = false)
    }
}

// ---------------------------------------------------------------------
// Dibujos de cada ventana
// ---------------------------------------------------------------------

/** El telescopio del astrónomo apunta a una constelación; su lente revela una estrella que late. */
fun DrawScope.telescopeArt(t: Float, burst: Float) {
    val w = size.width; val h = size.height
    val cx = w / 2
    // Constelación que se dibuja sola arriba a la derecha.
    val pts = listOf(Offset(cx + 40f, h * 0.22f), Offset(cx + 95f, h * 0.12f), Offset(cx + 150f, h * 0.28f), Offset(cx + 120f, h * 0.48f))
    val prog = ((t * 0.6f) % 2.2f).coerceAtMost(1f)
    for (k in 0 until pts.size - 1) {
        val f = (prog * (pts.size - 1) - k).coerceIn(0f, 1f)
        if (f > 0f) drawLine(Night.Line.copy(alpha = 0.8f), pts[k], pts[k] + (pts[k + 1] - pts[k]) * f, 2.dp.toPx(), StrokeCap.Round)
    }
    pts.forEachIndexed { k, p -> glowingStar(p, 7.dp.toPx(), t * 2f + k, 0.8f) }
    // La estrella elegida: anillo amarillo que crece y se encoge (como la pista en el tablero).
    val target = pts[2]
    val pulse = 0.5f + 0.5f * sin(t * 4.4f)
    drawCircle(Color(0xFFFFE600), (14f + 8f * pulse) * density, target, style = Stroke(3.dp.toPx()))
    // Telescopio de latón sobre trípode.
    val base = Offset(cx - 60.dp.toPx(), h * 0.72f)
    val stroke = 3.dp.toPx()
    drawLine(Night.Gold.copy(alpha = 0.8f), base, base + Offset(-28.dp.toPx(), 26.dp.toPx()), stroke, StrokeCap.Round)
    drawLine(Night.Gold.copy(alpha = 0.8f), base, base + Offset(28.dp.toPx(), 26.dp.toPx()), stroke, StrokeCap.Round)
    drawLine(Night.Gold.copy(alpha = 0.8f), base, base + Offset(0f, 30.dp.toPx()), stroke, StrokeCap.Round)
    val sway = sin(t * 0.8f) * 3f
    rotate(-32f + sway, base) {
        val len = 92.dp.toPx(); val th = 18.dp.toPx()
        val tl = Offset(base.x - len * 0.35f, base.y - th / 2)
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFF8A6A1C), Night.Gold, Color(0xFFFFF1C9), Night.Gold), tl, tl + Offset(0f, th)),
            tl, Size(len, th), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
        // Anillos del tubo
        for (k in 1..3) drawLine(Color(0xFF5A4410), Offset(tl.x + len * k / 4.5f, tl.y), Offset(tl.x + len * k / 4.5f, tl.y + th), 2.dp.toPx())
        // Lente que brilla
        val lens = Offset(tl.x + len, base.y)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFBFE6FF).copy(alpha = 0.6f), Color.Transparent), lens, th * 1.2f), th * 1.2f, lens)
    }
    // Rayo de luz del telescopio hacia la estrella.
    drawLine(Brush.linearGradient(listOf(Color(0x00FFF1C9), Color(0x66FFF1C9)), base, target), base, target, 10.dp.toPx() * (0.6f + 0.4f * pulse), StrokeCap.Round)
}

/** Un cofre de latón con tapa que se abre un poquito y deja escapar luz. */
fun DrawScope.chestArt(t: Float, burst: Float) {
    val w = size.width; val h = size.height
    val cw = 110.dp.toPx(); val ch = 62.dp.toPx()
    val tl = Offset(w / 2 - cw / 2, h - ch - 6.dp.toPx())
    val open = (0.5f + 0.5f * sin(t * 2f)) * 0.35f + (1f - burst) * 0.6f
    // Luz que sale del cofre
    val glowC = Offset(w / 2, tl.y)
    drawCircle(Brush.radialGradient(listOf(Color(0xCCFFE08A), Color(0x33FFE08A), Color.Transparent), glowC, h * (0.5f + open)), h * (0.5f + open), glowC)
    for (k in 0 until 5) {
        val y = tl.y - ((t * 30f + k * 22f) % (h * 0.8f))
        val x = w / 2 + sin(t * 2f + k * 1.7f) * cw * 0.3f
        drawStar(Offset(x, y), 4.dp.toPx(), Color(0xFFFFF1C9).copy(alpha = 0.8f), glow = false)
    }
    // Cuerpo
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF6B3E1A), Color(0xFF3D2210)), tl.y, tl.y + ch), tl, Size(cw, ch),
        androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
    drawRoundRect(Night.Gold, tl, Size(cw, ch), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), style = Stroke(3.dp.toPx()))
    drawLine(Night.Gold, Offset(tl.x + cw * 0.25f, tl.y), Offset(tl.x + cw * 0.25f, tl.y + ch), 3.dp.toPx())
    drawLine(Night.Gold, Offset(tl.x + cw * 0.75f, tl.y), Offset(tl.x + cw * 0.75f, tl.y + ch), 3.dp.toPx())
    drawStar(Offset(w / 2, tl.y + ch * 0.45f), 9.dp.toPx(), Night.Gold, glow = true)
    // Tapa (gira sobre su bisagra trasera)
    rotate(-open * 40f, Offset(tl.x, tl.y)) {
        val lh = 22.dp.toPx()
        val path = Path().apply {
            moveTo(tl.x, tl.y); lineTo(tl.x, tl.y - lh * 0.4f)
            quadraticTo(tl.x + cw / 2, tl.y - lh * 1.6f, tl.x + cw, tl.y - lh * 0.4f)
            lineTo(tl.x + cw, tl.y); close()
        }
        drawPath(path, Brush.verticalGradient(listOf(Color(0xFF8A5126), Color(0xFF5A3318)), tl.y - lh, tl.y))
        drawPath(path, Night.Gold, style = Stroke(3.dp.toPx()))
    }
}

/** Sol que aparta las nubes: el cielo despejado. */
fun DrawScope.clearSkyArt(t: Float, burst: Float) {
    val w = size.width; val h = size.height
    val c = Offset(w / 2, h * 0.52f)
    val r = 30.dp.toPx() * (1f + 0.15f * (1f - burst))
    rotate(t * 12f, c) {
        for (k in 0 until 12) {
            val a = k / 12f * 2 * PI.toFloat()
            drawLine(Color(0xFFFFD36A).copy(alpha = 0.8f), c + Offset(cos(a), sin(a)) * (r * 1.35f), c + Offset(cos(a), sin(a)) * (r * 1.9f), 3.dp.toPx(), StrokeCap.Round)
        }
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D8), Color(0xFFFFC94A), Color(0xFFE59A1A)), c, r), r, c)
    // Nubes que se abren hacia los lados.
    val gap = (0.5f + 0.5f * sin(t * 0.9f)) * 30.dp.toPx() + 40.dp.toPx()
    for (side in listOf(-1f, 1f)) {
        val cc = Offset(c.x + side * (gap + 20.dp.toPx()), c.y + 18.dp.toPx())
        val cloud = Color(0xFFDDE6F5).copy(alpha = 0.9f)
        drawCircle(cloud, 18.dp.toPx(), cc)
        drawCircle(cloud, 14.dp.toPx(), cc + Offset(side * 20.dp.toPx(), 4.dp.toPx()))
        drawCircle(cloud, 13.dp.toPx(), cc + Offset(-side * 18.dp.toPx(), 6.dp.toPx()))
    }
}

/** Una estrella grande que gira y late, con una órbita de luz: para avisos y recompensas. */
fun DrawScope.starArt(t: Float, burst: Float) {
    val c = Offset(size.width / 2, size.height / 2)
    val orbit = size.height * 0.38f
    drawCircle(Night.Gold.copy(alpha = 0.35f), orbit, c, style = Stroke(1.5f.dp.toPx()))
    val a = t * 1.4f
    drawCircle(Color.White, 3.dp.toPx(), c + Offset(cos(a) * orbit, sin(a) * orbit))
    rotate(t * 20f, c) { glowingStar(c, 26.dp.toPx() * (1f + 0.25f * (1f - burst)), t * 2f, 1f) }
}

/** Aviso temático con un solo botón (resultado de un vídeo, una recompensa, etc.). */
@Composable
fun CosmicNotice(text: String, onClose: () -> Unit) {
    CosmicDialog(
        title = "✦", onDismiss = onClose, art = { t, b -> starArt(t, b) },
        primary = tr("¡Entendido!"), onPrimary = onClose, secondary = null,
    ) { CosmicText(text, size = 17) }
}

/** Lluvia de estrellas: meteoros que caen en diagonal sobre una luna creciente. */
fun DrawScope.meteorArt(t: Float, burst: Float) {
    val w = size.width; val h = size.height
    val moon = Offset(w * 0.5f, h * 0.5f)
    val r = 26.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(Color(0x55FFF1C9), Color.Transparent), moon, r * 2.4f), r * 2.4f, moon)
    drawCircle(Color(0xFFFFF1C9), r, moon)
    drawCircle(Color(0xFF141A45), r * 0.92f, moon + Offset(r * 0.45f, -r * 0.2f))
    for (k in 0 until 6) {
        val speed = 0.55f + (k % 3) * 0.2f
        val p = ((t * speed + k * 0.37f) % 1.4f) / 1.4f
        val start = Offset(w * (0.15f + 0.14f * k), -10f)
        val head = start + Offset(-h * 0.9f * p, h * 1.1f * p)
        val tail = head + Offset(34.dp.toPx(), -42.dp.toPx())
        val a = (1f - p) * (0.6f + 0.4f * (1f - burst))
        drawLine(Brush.linearGradient(listOf(Color.White.copy(alpha = a), Color.Transparent), head, tail), head, tail, 2.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White.copy(alpha = a), 2.2f.dp.toPx(), head)
    }
}
