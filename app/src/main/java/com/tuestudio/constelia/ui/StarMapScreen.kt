package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.audio.SoundPlayer
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/** Cuántas estrellas nuevas se animan como máximo al abrir el mapa. */
private const val MAX_IGNITE = 12
private const val IGNITE_FIRST_S = 0.9f
private const val IGNITE_STEP_S = 0.45f

/**
 * Pantalla "Tu mapa estelar": el cielo real (88 constelaciones en su lugar
 * verdadero), donde cada cielo resuelto enciende una estrella. Se arrastra para
 * recorrerlo, se pellizca para acercarse y se toca una figura para ver su avance.
 */
@Composable
fun StarMapScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val lit = vm.mapLit
    val total = StarMap.total
    val current = remember(lit) { StarMap.current(lit) }
    var selected by remember { mutableStateOf(current) }
    // Estrellas que se encendieron desde la última visita: se animan al entrar.
    val igniteFrom = remember { max(vm.data.mapSeen.coerceIn(0, lit), lit - MAX_IGNITE) }
    val seconds = rememberSeconds()
    // v1.10: las figuras recién completas despiertan después de encender su última estrella.
    val waking = remember { androidx.compose.runtime.mutableStateListOf<Constellation>() }
    val fresh = remember { StarMap.completedBetween(vm.data.mapSeen.coerceIn(0, lit), lit) }
    val openedAt = remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(Unit) {
        if (igniteFrom < lit) {
            delay((IGNITE_FIRST_S * 1000).toLong())
            for (g in igniteFrom + 1..lit) {
                SoundPlayer.chime((g - igniteFrom - 1).coerceAtMost(9), 0.30)
                delay((IGNITE_STEP_S * 1000).toLong())
            }
        }
        vm.markMapSeen()
        if (fresh.isNotEmpty()) { delay(700); waking.addAll(fresh.takeLast(3)) }
    }
    val measurer = rememberTextMeasurer(cacheSize = 48)
    val dens = LocalDensity.current

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = { vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Column(Modifier.weight(1f)) {
                Text(tr("TU MAPA ESTELAR"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold, fontSize = 18.sp)
                Text(tr("{0} de {1} estrellas · {2} de {3} constelaciones", lit, total, StarMap.completed(lit), StarMap.list.size),
                    color = Night.Mist, fontSize = 14.sp)
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            // Escala: grados del cielo -> píxeles. Con zoom 1, de polo a polo cabe en la altura.
            val basePpd = hPx / 180f
            var zoom by remember { mutableFloatStateOf(2.2f) }
            // Desplazamiento en píxeles; arranca centrado en la constelación en curso.
            var offset by remember {
                val ppd = basePpd * 2.2f
                mutableStateOf(Offset(wPx / 2 - (360f - current.ra) * ppd, hPx / 2 - (90f - current.dec) * ppd))
            }
            fun clampY(o: Offset, ppd: Float): Offset {
                val worldH = 180f * ppd
                val y = if (worldH <= hPx) (hPx - worldH) / 2 else o.y.coerceIn(hPx - worldH - 40f, 40f)
                return Offset(o.x, y)
            }
            val minTile = with(dens) { 40.dp.toPx() }

            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, pan, z, _ ->
                            val oldPpd = basePpd * zoom
                            val nz = (zoom * z).coerceIn(1f, 6f)
                            val newPpd = basePpd * nz
                            // El punto bajo los dedos se queda quieto al hacer zoom.
                            val degX = (centroid.x - offset.x) / oldPpd
                            val degY = (centroid.y - offset.y) / oldPpd
                            zoom = nz
                            offset = clampY(Offset(centroid.x - degX * newPpd + pan.x, centroid.y - degY * newPpd + pan.y), newPpd)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { p ->
                            val ppd = basePpd * zoom
                            val worldW = 360f * ppd
                            var best: MapConstellation? = null
                            var bestD = Float.MAX_VALUE
                            for (m in StarMap.list) {
                                val c = wrapNear(Offset((360f - m.ra) * ppd, (90f - m.dec) * ppd) + offset, worldW, p.x)
                                val r = max(m.sizeDeg * ppd, minTile) * 0.6f
                                val d = (c - p).getDistance()
                                if (d < r && d < bestD) { bestD = d; best = m }
                            }
                            best?.let { selected = it }
                        }
                    },
            ) {
                val t = seconds.value
                if (openedAt.floatValue < 0f) openedAt.floatValue = t
                val since = t - openedAt.floatValue
                val ppd = basePpd * zoom
                val worldW = 360f * ppd
                val cx = size.width / 2

                drawRect(Brush.verticalGradient(listOf(Color(0xE603040F), Color(0xE60A0F2C), Color(0xE6141B45))))
                drawGrid(offset, ppd, worldW)

                // Estrellas reales de fondo (hasta magnitud 4,5).
                for (s in StarMap.background) {
                    val p = wrapNear(Offset((360f - s.ra) * ppd, (90f - s.dec) * ppd) + offset, worldW, cx)
                    if (p.x < -4 || p.x > size.width + 4 || p.y < -4 || p.y > size.height + 4) continue
                    val r = ((5.2f - s.mag) * 0.32f).coerceIn(0.35f, 1.9f) * dens.density * 0.8f
                    drawCircle(Color(0xFFC9D3F2).copy(alpha = 0.30f), r, p)
                }

                // Constelaciones del viaje.
                for (m in StarMap.list) {
                    val side = max(m.sizeDeg * ppd, minTile) / 0.86f
                    val center = wrapNear(Offset((360f - m.ra) * ppd, (90f - m.dec) * ppd) + offset, worldW, cx)
                    if (center.x + side < 0 || center.x - side > size.width || center.y + side < 0 || center.y - side > size.height) continue
                    val area = center - Offset(side / 2, side / 2)
                    val litHere = m.litOf(lit)
                    val isCur = m === current && lit < total
                    val isSel = m === selected
                    val pts = m.cons.points.map { (x, y) -> Offset(area.x + x * side, area.y + y * side) }
                    // ¿Ya está encendida esta estrella, contando la animación de las nuevas?
                    fun glowOf(p: Int): Float {
                        val g = m.startAt + m.rank[p] + 1 // número global de la estrella
                        if (g > lit) return 0f
                        if (g <= igniteFrom) return 1f
                        val at = IGNITE_FIRST_S + (g - igniteFrom - 1) * IGNITE_STEP_S
                        return ((since - at) / 0.35f).coerceIn(0f, 1f)
                    }
                    val glow = FloatArray(pts.size) { glowOf(it) }
                    // Silueta tenue de la figura en curso o tocada: muestra lo que falta.
                    if (isCur || isSel) {
                        m.cons.lines.forEach { (a, b) -> drawLine(Night.Line.copy(alpha = 0.13f), pts[a], pts[b], 1.dp.toPx(), StrokeCap.Round) }
                    }
                    m.cons.lines.forEach { (a, b) ->
                        val f = minOf(glow[a], glow[b])
                        if (f > 0f) drawLine(Night.Line.copy(alpha = 0.75f * f), pts[a], pts[b], 1.6.dp.toPx(), StrokeCap.Round)
                    }
                    pts.forEachIndexed { k, p ->
                        val g = glow[k]
                        if (g <= 0f) {
                            if (litHere > 0 || isCur || isSel) drawCircle(Night.Mist.copy(alpha = 0.45f), 1.6.dp.toPx(), p)
                        } else {
                            val tw = 0.75f + 0.25f * sin(t * 1.9f + k * 1.3f + m.index)
                            val r = 2.6.dp.toPx() * tw
                            drawCircle(Night.Gold.copy(alpha = 0.22f * g), r * 3.2f, p)
                            drawCircle(Color(0xFFFFF1C9).copy(alpha = g), r, p)
                            // Destello al encenderse.
                            val fl = glowFlash(m, k, lit, igniteFrom, since)
                            if (fl < 1f) {
                                drawCircle(Color.White.copy(alpha = 0.6f * (1f - fl)), r * (2f + 8f * fl), p,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                            }
                        }
                    }
                    if (isSel) {
                        drawCircle(Night.Gold.copy(alpha = 0.35f), side * 0.62f, center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                    }
                    // Nombre: de las completas, la en curso y la tocada.
                    if (litHere == m.size || isCur || isSel) {
                        val style = TextStyle(
                            color = if (litHere == m.size) Night.Gold else Night.Mist,
                            fontSize = 11.sp, fontFamily = Cinzel, textAlign = TextAlign.Center,
                        )
                        val tl = measurer.measure(m.cons.shownName, style)
                        drawText(tl, topLeft = Offset(center.x - tl.size.width / 2f, center.y + side * 0.48f))
                    }
                }
            }
        }

        // Ficha de la constelación tocada (o la que se está encendiendo).
        val m = selected
        val litHere = m.litOf(lit)
        Surface(color = Night.Surface.copy(alpha = 0.9f), shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.cons.shownName, fontFamily = Cinzel, fontSize = 22.sp, color = Night.Text)
                        Text(m.cons.shownPopular, color = Night.Gold, fontSize = 15.sp)
                    }
                    // Completa: su criatura vive aquí; al tocarla se ve despertar otra vez.
                    if (litHere == m.size) Canvas(
                        Modifier.size(92.dp, 72.dp).clickable(onClickLabel = tr("Ver cómo cobra vida")) { waking.add(m.cons) },
                    ) { drawCreature(m.cons, center, size.width * 0.94f, if (vm.data.settings.motion) seconds.value else 0.6f) }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { litHere / m.size.toFloat() }, color = Night.Gold, trackColor = Night.Mist.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                )
                Spacer(Modifier.height(6.dp))
                val next = m.starLabel(litHere.coerceAtMost(m.size - 1))
                Text(
                    when {
                        litHere == m.size -> tr("✦ Completa: sus {0} estrellas brillan en tu cielo.", m.size)
                        litHere > 0 -> tr("{0} de {1} estrellas. ", litHere, m.size) +
                            (if (next.isNotBlank()) tr("La próxima es {0}. ", next) else "") +
                            tr("Faltan {0} cielo{1}.", m.size - litHere, if (m.size - litHere == 1) "" else "s")
                        m.startAt - lit + 1 == 1 -> tr("Aún apagada: llegarás a ella en tu próximo cielo.")
                        else -> tr("Aún apagada: llegarás a ella dentro de {0} cielos.", m.startAt - lit + 1)
                    },
                    color = Night.Text, fontSize = 16.sp,
                )
                Text(tr("Arrastra para recorrer el cielo · pellizca para acercarte · toca una figura"),
                    color = Night.Mist, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    waking.firstOrNull()?.let { c -> AwakeningOverlay(c, vm.data.settings.motion) { waking.removeAt(0) } }
    }
}

/** 0..1: avance del destello de una estrella que se acaba de encender (1 = ya pasó). */
private fun glowFlash(m: MapConstellation, k: Int, lit: Int, igniteFrom: Int, since: Float): Float {
    val g = m.startAt + m.rank[k] + 1
    if (g > lit || g <= igniteFrom) return 1f
    val at = IGNITE_FIRST_S + (g - igniteFrom - 1) * IGNITE_STEP_S
    return ((since - at) / 0.9f).coerceIn(0f, 1f)
}

/** Lleva un punto a la copia del cielo (que da la vuelta) más cercana a [nearX]. */
private fun wrapNear(p: Offset, worldW: Float, nearX: Float): Offset {
    val k = floor((nearX - p.x) / worldW + 0.5f)
    return Offset(p.x + k * worldW, p.y)
}

/** Cuadrícula celeste muy tenue: ecuador, trópicos y meridianos cada 2 horas. */
private fun DrawScope.drawGrid(offset: Offset, ppd: Float, worldW: Float) {
    val c = Night.Line.copy(alpha = 0.07f)
    for (dec in -60..60 step 30) {
        val y = (90f - dec) * ppd + offset.y
        if (y in 0f..size.height) drawLine(if (dec == 0) Night.Line.copy(alpha = 0.14f) else c, Offset(0f, y), Offset(size.width, y), 1f)
    }
    for (h in 0 until 24 step 2) {
        val x0 = wrapNear(Offset((360f - h * 15f) * ppd + offset.x, 0f), worldW, size.width / 2).x
        if (x0 in 0f..size.width) drawLine(c, Offset(x0, max(0f, offset.y)), Offset(x0, minOf(size.height, offset.y + 180f * ppd)), 1f)
    }
}

/**
 * Constelación en curso, en pequeño (portada): estrellas encendidas brillando,
 * las que faltan como puntitos y las líneas que ya se unieron.
 */
@Composable
fun MiniConstellation(map: MapConstellation, lit: Int, modifier: Modifier = Modifier) {
    val seconds = rememberSeconds()
    Canvas(modifier) {
        val t = seconds.value
        val side = minOf(size.width, size.height)
        val area = Offset((size.width - side) / 2, (size.height - side) / 2)
        val pts = map.cons.points.map { (x, y) -> Offset(area.x + x * side, area.y + y * side) }
        val litHere = map.litOf(lit)
        fun on(p: Int) = map.rank[p] < litHere
        map.cons.lines.forEach { (a, b) ->
            drawLine(Night.Line.copy(alpha = if (on(a) && on(b)) 0.75f else 0.12f), pts[a], pts[b], 1.5.dp.toPx(), StrokeCap.Round)
        }
        pts.forEachIndexed { k, p ->
            if (on(k)) glowingStar(p, 5.dp.toPx(), t * 1.3f + k * 0.9f, 0.5f)
            else drawCircle(Night.Mist.copy(alpha = 0.55f), 2.dp.toPx(), p)
        }
    }
}
