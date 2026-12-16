package com.tuestudio.constelia.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// =====================================================================
// Cosmos (v1.1.0): el universo vivo que hay detrás y encima de cada pantalla.
//
//  - Un solo reloj de cuadros para todo (el cielo, los bordes de las tarjetas
//    y los destellos del toque leen el mismo): nada de decenas de animaciones sueltas.
//  - Toques: cada toque deja una onda de luz y polvo de estrellas; al arrastrar
//    el dedo queda una estela. Las estrellas del fondo se apartan con la onda.
//  - Viaje entre pantallas: al avanzar, el cielo da un salto "a la velocidad
//    de la luz"; al regresar, la pantalla vuelve deslizándose.
//  - Movimiento reducido: si Android tiene las animaciones apagadas, o el
//    jugador apaga "Cielo animado" en Ajustes, todo queda quieto y sereno.
// =====================================================================

/** Onda de luz donde tocó el dedo. */
class Ripple(val p: Offset, val born: Float, val strong: Boolean)

/** Chispa de polvo de estrellas. */
class Dust(
    val p: Offset, val v: Offset, val born: Float, val life: Float, val r: Float, val tint: Int,
)

/** Estado compartido del cielo: toques, inclinación del teléfono y saltos entre pantallas. */
class Cosmos {
    /** true = sin movimiento (accesibilidad). */
    var reduce by mutableStateOf(false)

    /** Segundos del reloj común (lo actualiza quien dibuja). */
    var now = 0f

    // Inclinación suavizada del teléfono (-1..1): da profundidad (paralaje).
    var tiltX = 0f
    var tiltY = 0f
    internal var rawX = 0f
    internal var rawY = 0f
    private var baseX = 0f
    private var baseY = 0f
    private var hasBase = false

    val ripples = ArrayList<Ripple>()
    val dust = ArrayList<Dust>()
    private var lastTrail = Offset.Unspecified
    private val rnd = Random(2026)

    // Salto entre pantallas
    var warpStart = -100f
    var warpForward = true

    fun touch(p: Offset, density: Float) {
        if (reduce) return
        ripples.add(Ripple(p, now, true))
        if (ripples.size > 6) ripples.removeAt(0)
        repeat(14) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = (40f + rnd.nextFloat() * 160f) * density
            dust.add(Dust(p, Offset(cos(a) * sp, sin(a) * sp), now, 0.6f + rnd.nextFloat() * 0.7f,
                (0.8f + rnd.nextFloat() * 1.6f) * density, rnd.nextInt(4)))
        }
        trimDust()
        lastTrail = p
    }

    /** El dedo se arrastra: deja una estela de chispas cada pocos píxeles. */
    fun drag(p: Offset, density: Float) {
        if (reduce) return
        val last = lastTrail
        if (last != Offset.Unspecified && (p - last).getDistance() < 14f * density) return
        lastTrail = p
        repeat(2) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = (6f + rnd.nextFloat() * 30f) * density
            dust.add(Dust(p, Offset(cos(a) * sp, sin(a) * sp - 12f * density), now, 0.7f + rnd.nextFloat() * 0.6f,
                (0.7f + rnd.nextFloat() * 1.3f) * density, rnd.nextInt(4)))
        }
        trimDust()
    }

    fun release() { lastTrail = Offset.Unspecified }

    private fun trimDust() {
        while (dust.size > 160) dust.removeAt(0)
    }

    fun warp(forward: Boolean) {
        if (reduce) return
        warpStart = now; warpForward = forward
    }

    /** 0..1..0: intensidad del salto (dura 0,9 s). */
    fun warpLevel(): Float {
        val e = now - warpStart
        if (e < 0f || e > 0.9f) return 0f
        val x = e / 0.9f
        return sin(x * PI.toFloat()) * (1f - x * 0.35f)
    }

    /** Lectura del sensor: se calibra sola (lo que importa es el movimiento, no cómo sostienes el teléfono). */
    fun onGravity(x: Float, y: Float) {
        if (!hasBase) { baseX = x; baseY = y; hasBase = true }
        baseX += (x - baseX) * 0.008f
        baseY += (y - baseY) * 0.008f
        rawX = ((x - baseX) / 3.5f).coerceIn(-1f, 1f)
        rawY = ((y - baseY) / 3.5f).coerceIn(-1f, 1f)
    }

    /** Se llama una vez por cuadro: suaviza la inclinación y borra lo que ya se apagó. */
    fun step(t: Float) {
        now = t
        val k = if (reduce) 0f else 0.08f
        tiltX += (rawX - tiltX) * k
        tiltY += (rawY - tiltY) * k
        if (reduce) { tiltX = 0f; tiltY = 0f }
        ripples.removeAll { t - it.born > 1.2f }
        dust.removeAll { t - it.born > it.life }
    }
}

val LocalCosmos = staticCompositionLocalOf { Cosmos() }

/** Reloj común en segundos (un solo bucle de cuadros para toda la app). */
val LocalSkyTime = staticCompositionLocalOf<State<Float>> { mutableStateOf(0f) }

/** ¿Android tiene las animaciones apagadas? (Opciones de accesibilidad / desarrollador). */
fun systemReducedMotion(context: Context): Boolean = runCatching {
    android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

/** Escucha la inclinación del teléfono mientras la app está a la vista. */
@Composable
fun TiltSensor(cosmos: Cosmos, active: Boolean) {
    val context = LocalContext.current
    DisposableEffect(active) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { cosmos.onGravity(e.values[0], e.values[1]) }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (active && sm != null && sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }
}

/** Observa TODOS los toques de la pantalla sin quitárselos a nadie (botones, tablero…). */
fun Modifier.cosmicTouches(cosmos: Cosmos): Modifier = pointerInput(cosmos) {
    awaitPointerEventScope {
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            for (c in ev.changes) {
                if (c.pressed && !c.previousPressed) cosmos.touch(c.position, density)
                else if (c.pressed && c.positionChanged()) cosmos.drag(c.position, density)
                else if (!c.pressed && c.previousPressed) cosmos.release()
            }
        }
    }
}

private val dustTints = listOf(Color(0xFFFFF1C9), Color(0xFFF2C14E), Color(0xFFB8E3FF), Color(0xFFFFC9E8))

/** Capa encima de todo: ondas de luz y polvo de estrellas de los toques. No bloquea los toques. */
@Composable
fun TouchFxLayer(modifier: Modifier = Modifier.fillMaxSize()) {
    val cosmos = LocalCosmos.current
    val time = LocalSkyTime.current
    Canvas(modifier) {
        val t = time.value
        if (cosmos.ripples.isEmpty() && cosmos.dust.isEmpty()) return@Canvas
        for (r in cosmos.ripples) {
            val e = t - r.born
            if (e < 0f) continue
            val x = (e / 0.9f).coerceIn(0f, 1f)
            val ease = 1f - (1f - x) * (1f - x) * (1f - x)
            val rad = (8f + 110f * ease) * density
            val a = (1f - x)
            // Destello central
            if (e < 0.35f) {
                val fl = 1f - e / 0.35f
                val fr = 34f * density * (0.6f + 0.4f * fl)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D8).copy(alpha = 0.55f * fl), Color.Transparent), r.p, fr), fr, r.p)
            }
            // Dos anillos: dorado y azul hielo
            drawCircle(Night.Gold.copy(alpha = 0.55f * a), rad, r.p, style = Stroke(width = 2.2f * density * a + 0.5f))
            val rad2 = rad * 0.62f
            drawCircle(Color(0xFFB8E3FF).copy(alpha = 0.35f * a), rad2, r.p, style = Stroke(width = 1.2f * density))
            // Rayos de la estrella tocada
            if (e < 0.5f) {
                val rl = (1f - e / 0.5f)
                val len = 26f * density * (0.4f + ease)
                for (k in 0 until 4) {
                    val ang = k * (PI.toFloat() / 2f) + PI.toFloat() / 4f
                    val d = Offset(cos(ang), sin(ang))
                    drawLine(Color.White.copy(alpha = 0.6f * rl), r.p + d * (6f * density), r.p + d * len, 1.4f * density, StrokeCap.Round)
                }
            }
        }
        for (d in cosmos.dust) {
            val e = t - d.born
            if (e < 0f) continue
            val x = (e / d.life).coerceIn(0f, 1f)
            // Frenado suave: recorre cada vez menos
            val travel = (1f - (1f - x) * (1f - x)) * d.life * 0.6f
            val p = d.p + d.v * travel
            val tw = 0.6f + 0.4f * sin(e * 22f + d.r)
            val a = (1f - x) * tw
            val c = dustTints[d.tint]
            drawCircle(c.copy(alpha = 0.25f * a), d.r * 3f, p)
            drawCircle(c.copy(alpha = a), d.r, p)
        }
    }
}

// ---------------------------------------------------------------------
// Tarjetas vivas
// ---------------------------------------------------------------------

/** Reparte el turno de entrada de cada tarjeta de una pantalla (en cascada). */
class Stagger {
    private var count = 0
    private val start = System.nanoTime()
    /** Milisegundos que espera la siguiente tarjeta antes de entrar. */
    fun nextDelay(): Long {
        val i = count++
        val elapsed = (System.nanoTime() - start) / 1_000_000
        // Lo que aparece después (al desplazarse o al abrir algo) entra enseguida.
        return if (elapsed > 700) 0L else min(i, 9) * 70L
    }
}

val LocalStagger = staticCompositionLocalOf { Stagger() }

/**
 * Entrada en cascada: la tarjeta sube desde la profundidad, girando un poco
 * en 3D, y se asienta con un rebote suave.
 */
fun Modifier.cosmicEnter(): Modifier = composed {
    val cosmos = LocalCosmos.current
    val stagger = LocalStagger.current
    val reduce = cosmos.reduce
    val wait = remember { stagger.nextDelay() }
    val p = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) {
            delay(wait)
            p.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 140f))
        }
    }
    // v1.8: el movimiento se hace SOLO al dibujar (translate/scale en drawWithContent),
    // no con graphicsLayer: así la zona táctil de los botones siempre está donde
    // está la tarjeta de verdad, aunque la animación no haya terminado. Antes,
    // tras volver a una pantalla, los toques podían caer "fuera" del botón hasta
    // que se desplazaba la pantalla. El alfa sí va en capa (no cambia los toques).
    graphicsLayer { alpha = p.value.coerceIn(0f, 1f) }
        .drawWithContent {
            val v = p.value
            if (v >= 1f) { drawContent(); return@drawWithContent }
            val s = 0.9f + 0.1f * v
            translate(0f, (1f - v) * 70.dp.toPx()) {
                // Un leve "aplastado" vertical sustituye al giro 3D de antes.
                scale(s, s * (1f - (1f - v) * 0.12f), Offset(size.width / 2, size.height / 2)) { this@drawWithContent.drawContent() }
            }
        }
}

/**
 * Tarjeta viva: una luz recorre su borde como un cometa, al entrar la cruza
 * un destello, y al tocarla se hunde un poquito y se ilumina bajo el dedo.
 */
fun Modifier.cosmicCard(corner: Dp = 16.dp, glowColor: Color = Night.Gold, haptic: Boolean = false): Modifier = composed {
    val cosmos = LocalCosmos.current
    val time = LocalSkyTime.current
    val reduce = cosmos.reduce
    val phase = remember { Random.nextFloat() }
    val press = remember { Animatable(0f) }
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    var pressed by remember { mutableStateOf(false) }
    val born = remember { cosmos.now }
    val hf = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            if (haptic) hf.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            press.animateTo(1f, tween(90))
        } else press.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }
    this
        // v1.8: hundirse al tocar, solo al dibujar (no mueve la zona táctil).
        .drawWithContent {
            val s = 1f - 0.035f * press.value * (if (reduce) 0f else 1f)
            if (s >= 1f) drawContent() else scale(s, Offset(size.width / 2, size.height / 2)) { this@drawWithContent.drawContent() }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                touch = down.position; pressed = true
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Final)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    // Si la pantalla se está desplazando, la tarjeta se suelta.
                    if (ch.isConsumed && ch.positionChanged()) break
                    touch = ch.position
                }
                pressed = false
            }
        }
        .drawWithContent {
            drawContent()
            val t = time.value
            val cr = corner.toPx()
            // Brillo bajo el dedo
            val pv = press.value
            if (pv > 0.01f && touch != Offset.Unspecified) {
                val gr = size.maxDimension * 0.55f
                drawRoundRect(
                    Brush.radialGradient(listOf(glowColor.copy(alpha = 0.28f * pv), Color.Transparent), touch, gr),
                    cornerRadius = CornerRadius(cr),
                )
            }
            drawCometBorder(t, phase, cr, glowColor, reduce, pv)
            // Destello que cruza la tarjeta al entrar
            val e = t - born - 0.8f
            if (!reduce && e in 0f..1.1f) {
                val x = e / 1.1f
                val cx = -size.width * 0.4f + size.width * 1.8f * x
                val band = size.width * 0.22f
                drawRoundRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.10f * sin(x * PI.toFloat())), Color.Transparent),
                        Offset(cx - band, 0f), Offset(cx + band, size.height * 0.6f),
                    ),
                    cornerRadius = CornerRadius(cr),
                )
            }
        }
}

/** Borde con una luz que lo recorre (gradiente de barrido que gira). */
private fun DrawScope.drawCometBorder(t: Float, phase: Float, cr: Float, color: Color, reduce: Boolean, press: Float) {
    if (size.width < 4f || size.height < 4f) return
    val sw = 1.3f.dp.toPx()
    val head = if (reduce) phase else ((t / 7f) + phase) % 1f
    val n = 17
    val colors = List(n) { i ->
        val f = i / (n - 1f)
        var d = abs(f - head); if (d > 0.5f) d = 1f - d
        val b = (1f - d * 5f).coerceIn(0f, 1f)
        color.copy(alpha = (0.14f + 0.7f * b * b + 0.4f * press).coerceAtMost(1f))
    }
    drawRoundRect(
        Brush.sweepGradient(colors, Offset(size.width / 2f, size.height / 2f)),
        topLeft = Offset(sw / 2f, sw / 2f), size = Size(size.width - sw, size.height - sw),
        cornerRadius = CornerRadius(cr), style = Stroke(sw),
    )
}

/** Botones dorados: un brillo los cruza cada pocos segundos y se hunden al tocarlos. */
fun Modifier.cosmicButton(): Modifier = composed {
    val cosmos = LocalCosmos.current
    val time = LocalSkyTime.current
    val reduce = cosmos.reduce
    val phase = remember { Random.nextFloat() * 4f }
    val press = remember { Animatable(0f) }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) press.animateTo(1f, tween(80))
        else press.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
    }
    this
        .drawWithContent {
            val s = 1f - 0.05f * press.value * (if (reduce) 0f else 1f)
            if (s >= 1f) drawContent() else scale(s, Offset(size.width / 2, size.height / 2)) { this@drawWithContent.drawContent() }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Final)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    if (ch.isConsumed && ch.positionChanged()) break
                }
                pressed = false
            }
        }
        .drawWithContent {
            drawContent()
            if (reduce) return@drawWithContent
            val t = time.value + phase
            val cycle = 4.5f
            val e = t % cycle
            if (e < 0.9f) {
                val x = e / 0.9f
                val cx = -size.width * 0.3f + size.width * 1.6f * x
                val band = size.height * 0.9f
                drawRoundRect(
                    Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                        Offset(cx - band, 0f), Offset(cx + band * 0.4f, size.height)),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
        }
}

/**
 * v1.8.2: toque que no se pierde dentro de una lista que se desplaza. Escucha en el
 * pase inicial (antes que la lista) e ignora si otro ya "se quedó" con el toque;
 * solo lo descarta si el dedo se movió más que el margen de toque (era un
 * desplazamiento) o si pasó demasiado tiempo (era una pulsación larga).
 */
fun Modifier.reliableTap(onTap: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val slop = viewConfiguration.touchSlop
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if ((ch.position - down.position).getDistance() > slop) return@awaitEachGesture
            if (!ch.pressed) {
                if (ch.uptimeMillis - down.uptimeMillis < 1500 &&
                    ch.position.x in 0f..size.width.toFloat() && ch.position.y in 0f..size.height.toFloat()
                ) onTap()
                return@awaitEachGesture
            }
        }
    }
}
