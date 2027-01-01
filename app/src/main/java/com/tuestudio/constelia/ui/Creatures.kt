package com.tuestudio.constelia.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/** Punto del dibujo (un tipo propio: Offset no admite un número variable de argumentos). */
internal class Pt(val x: Float, val y: Float) {
    operator fun plus(o: Pt) = Pt(x + o.x, y + o.y)
    operator fun minus(o: Pt) = Pt(x - o.x, y - o.y)
    val at get() = Offset(x, y)
}

/**
 * Constelaciones vivas (v1.10.0).
 *
 * Al completar una constelación en el mapa, su figura despierta: el León ruge,
 * el Escorpión camina, el Cisne vuela. Cada criatura es una silueta de luz
 * dibujada y animada con código (sin imágenes), con estrellas en las
 * articulaciones. Las que son objetos (una lira, una corona, una cruz) flotan
 * y destellan con su propia figura de estrellas.
 *
 * Espacio de dibujo: 100 de ancho por 80 de alto, mirando a la derecha y con el
 * suelo en y = 76.
 */
internal class Ink {
    private class Op(val kind: Int, val pts: List<Offset>, val w: Float, val ry: Float = 0f, val deg: Float = 0f)
    private val ops = ArrayList<Op>()
    private val details = ArrayList<Triple<Offset, Float, Color>>()
    private val marks = ArrayList<Triple<List<Offset>, Float, Color>>()
    private val joints = ArrayList<Offset>()

    fun line(w: Float, vararg p: Pt) { ops += Op(0, p.map { it.at }, w) }
    fun line(w: Float, p: List<Pt>) { ops += Op(0, p.map { it.at }, w) }
    fun blob(c: Pt, rx: Float, ry: Float = rx, deg: Float = 0f) { ops += Op(1, listOf(c.at), rx, ry, deg) }
    fun poly(vararg p: Pt) { ops += Op(2, p.map { it.at }, 0f) }
    fun dot(c: Pt, r: Float, col: Color) { details += Triple(c.at, r, col) }
    fun mark(w: Float, col: Color, vararg p: Pt) { marks += Triple(p.map { it.at }, w, col) }
    fun star(vararg p: Pt) { p.forEach { joints += it.at } }
    fun eye(c: Pt, r: Float = 1.5f) { dot(c, r, Color(0xFFFFF6D8)); dot(c + Pt(r * 0.25f, 0f), r * 0.55f, Color(0xFF141033)) }

    private fun DrawScope.op(o: Op, grow: Float, brush: Brush) {
        when (o.kind) {
            0 -> {
                val path = Path()
                // Curva suave que pasa por los puntos.
                path.moveTo(o.pts[0].x, o.pts[0].y)
                for (k in 1 until o.pts.size) {
                    val a = o.pts[k - 1]; val b = o.pts[k]
                    if (k == o.pts.size - 1) path.quadraticTo(a.x, a.y, b.x, b.y)
                    else { val m = (a + b) / 2f; path.quadraticTo(a.x, a.y, m.x, m.y) }
                }
                drawPath(path, brush, style = Stroke(o.w + 2 * grow, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            1 -> rotate(o.deg, o.pts[0]) { drawOval(brush, o.pts[0] - Offset(o.w + grow, o.ry + grow), Size(2 * (o.w + grow), 2 * (o.ry + grow))) }
            else -> {
                val path = Path().apply { moveTo(o.pts[0].x, o.pts[0].y); for (p in o.pts.drop(1)) lineTo(p.x, p.y); close() }
                drawPath(path, brush)
                drawPath(path, brush, style = Stroke(1.2f + 2 * grow, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }

    fun DrawScope.render(accent: Color, t: Float) {
        val edge = Brush.verticalGradient(listOf(lerp(accent, Color.White, 0.55f), accent), 5f, 76f)
        val fill = Brush.verticalGradient(listOf(lerp(accent, Color(0xFF1A1F55), 0.45f), lerp(accent, Color(0xFF0B1030), 0.82f)), 8f, 76f)
        for (o in ops) op(o, 1.1f, edge)
        for (o in ops) op(o, 0f, fill)
        for ((p, w, c) in marks) {
            val path = Path().apply { moveTo(p[0].x, p[0].y); for (q in p.drop(1)) lineTo(q.x, q.y) }
            drawPath(path, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        for ((c, r, col) in details) drawCircle(col, r, c)
        joints.forEachIndexed { k, p ->
            val tw = 0.75f + 0.25f * sin(t * 2.1f + k * 1.7f)
            drawCircle(Color(0xFFFFE9A8).copy(alpha = 0.35f), 3.1f * tw, p)
            drawStar(p, 2.3f * tw, Color(0xFFFFFBEA), glow = false)
        }
    }
}

private fun o(x: Float, y: Float) = Pt(x, y)
private fun turn(a: Float, len: Float) = Pt(sin(a) * len, cos(a) * len)

internal object Creatures {
    /** Cómo avanza por el cielo de la portada. */
    enum class Gait { WALK, FLY, SWIM, FLOAT }

    class Spec(val gait: Gait, val accent: Color, val verb: String, val draw: Ink.(t: Float, act: Float) -> Unit)

    private val gold = Color(0xFFFFC44D)
    private val ice = Color(0xFF9CC9FF)
    private val rust = Color(0xFFFF8A5C)
    private val leaf = Color(0xFF7BE0A0)
    private val violet = Color(0xFFC79BFF)
    private val rose = Color(0xFFFF8FB4)
    private val aqua = Color(0xFF5FD9E8)
    private val silver = Color(0xFFD5DEF5)

    // ------------------------------------------------------------ animales de cuatro patas

    private class Beast(
        val leg: Float = 26f, val body: Float = 20f, val neck: Float = 12f, val neckUp: Float = 0.9f, val head: Float = 8f, val snout: Float = 7f,
        val tail: Float = 20f, val tailW: Float = 3.5f, val tuft: Boolean = false, val ears: Int = 1, val mane: Boolean = false,
        val horns: Int = 0, val wings: Boolean = false, val limb: Float = 6f, val jump: Boolean = false, val fishTail: Boolean = false, val crest: Boolean = false,
    )

    /** horns: 1 toro, 2 carnero, 3 unicornio, 4 jirafa, 5 cabra. ears: 1 redondas, 2 en punta, 3 de liebre. */
    private fun Ink.beast(b: Beast, t: Float, act: Float) {
        val ph = t * 4.2f
        val hop = if (b.jump) abs(sin(ph * 0.55f)) * 9f else abs(sin(ph)) * 1.2f
        val ground = 76f
        val backY = ground - b.leg - b.body * 0.45f - hop
        val hip = o(26f, backY); val sh = o(60f, backY - 1f)
        // Cola
        val sway = sin(t * 2.3f) * 5f
        if (b.fishTail) {
            val a = hip + o(-10f, 4f + sway * 0.4f); val e = hip + o(-20f, -6f + sway)
            line(12f, hip, a, e); poly(e, e + o(-9f, -8f), e + o(-5f, 2f), e + o(-10f, 9f))
        } else if (b.tail > 0f) {
            val e = hip + o(-b.tail * 0.75f, if (b.tail > 12f) b.tail * 0.35f + sway else -b.tail * 0.2f)
            line(b.tailW, hip + o(-4f, 0f), hip + o(-b.tail * 0.6f, -6f + sway * 0.4f), e)
            if (b.tuft) blob(e, 4f, 3.4f)
        }
        // Patas: las del lado lejano primero
        fun leg(x: Float, off: Float, hind: Boolean) {
            val sw = if (b.jump) sin(ph * 0.55f) * (if (hind) -0.5f else 0.5f) else sin(ph + off) * 0.42f * (1f - act * 0.8f)
            val lift = max(0f, cos(ph + off)) * 3.2f * (1f - act)
            val knee = o(x, backY + b.body * 0.25f) + turn(sw * 0.7f + (if (hind) -0.12f else 0.06f), b.leg * 0.55f)
            val foot = o(x + sin(sw) * b.leg * 1.05f, ground - lift - hop * (if (b.jump) 1f else 0.3f))
            line(b.limb, o(x, backY), knee, foot, foot + o(2.6f, 0f))
        }
        if (!b.fishTail) { leg(31f, PI.toFloat() * 0.5f, true); leg(24f, PI.toFloat() * 1.5f, true) }
        leg(63f, 0f, false); leg(56f, PI.toFloat(), false)
        // Cuerpo
        line(b.body, hip, o(43f, backY + 1.5f), sh)
        blob(hip + o(1f, 0f), b.body * 0.54f); blob(sh, b.body * 0.56f)
        // Cuello y cabeza: al actuar, la levanta
        val up = b.neckUp + act * 0.35f
        val nod = sin(ph * 0.5f) * 1.2f
        val headC = sh + o(cos(up) * (b.neck + b.head * 0.9f) + 2f, -sin(up) * (b.neck + b.head * 0.9f) - 2f + nod)
        line(max(7f, b.body * 0.5f), sh + o(1f, -2f), headC)
        if (b.mane) for (k in 0 until 11) { val a = k * 2 * PI.toFloat() / 11 + sin(t * 2f) * 0.05f; blob(headC + o(cos(a) * b.head * 1.15f - 2.5f, sin(a) * b.head * 1.2f), 4.6f) }
        if (b.crest) for (k in 0..4) { val f = k / 4f; val p = Pt(sh.x + (headC.x - sh.x) * f - 4f, sh.y + (headC.y - sh.y) * f - 5f); blob(p + o(sin(t * 3f + k) * 1.2f, 0f), 3.4f, 4.6f) }
        blob(headC, b.head, b.head * 0.92f)
        val tilt = -act * 0.45f
        val jaw = act * 4.5f
        val nose = headC + o(cos(tilt) * (b.head * 0.55f + b.snout), 2f + sin(tilt) * (b.head + b.snout))
        line(b.head * 0.82f, headC + o(2f, 1.5f), nose)
        if (jaw > 0.3f) line(b.head * 0.4f, headC + o(1f, 4f), nose + o(-1.5f, 3.5f + jaw))
        when (b.ears) {
            1 -> { blob(headC + o(-3f, -b.head * 0.95f), 2.8f); blob(headC + o(2.5f, -b.head * 0.98f), 2.6f) }
            2 -> { poly(headC + o(-5f, -4f), headC + o(-4.5f, -b.head - 6f), headC + o(0f, -b.head * 0.7f)); poly(headC + o(0f, -5f), headC + o(2.5f, -b.head - 5.5f), headC + o(4.5f, -b.head * 0.6f)) }
            3 -> for (k in 0..1) line(3.6f, headC + o(-2f + k * 2.5f, -5f), headC + o(-5f + k * 3f, -b.head - 8f), headC + o(-9f + k * 4f + sin(t * 3f) * 1.5f, -b.head - 15f))
        }
        when (b.horns) {
            1 -> for (k in 0..1) line(2.8f, headC + o(-1f + k * 3f, -6f), headC + o(-4f + k * 9f, -11f), headC + o(0f + k * 9f, -17f))
            2 -> line(4f, headC + o(1f, -6f), headC + o(-7f, -10f), headC + o(-11f, -2f), headC + o(-6f, 4f), headC + o(-3f, 1f))
            3 -> poly(headC + o(1f, -b.head * 0.8f), headC + o(10f, -b.head - 15f), headC + o(5f, -b.head * 0.55f))
            4 -> for (k in 0..1) { line(1.8f, headC + o(-2f + k * 4f, -5f), headC + o(-3f + k * 4f, -12f)); blob(headC + o(-3f + k * 4f, -12.5f), 1.8f) }
            5 -> for (k in 0..1) line(2.8f, headC + o(k * 3f, -6f), headC + o(-3f + k * 2f, -14f), headC + o(-12f + k * 3f, -17f))
        }
        if (b.wings) {
            val f = sin(t * 5f) * 0.55f
            val r = sh + o(-6f, -b.body * 0.35f)
            poly(r, r + o(-10f, -22f - f * 12f), r + o(-26f, -28f - f * 20f), r + o(-24f, -17f - f * 12f), r + o(-28f, -12f - f * 9f), r + o(-20f, -6f - f * 4f), r + o(-14f, 2f))
        }
        eye(headC + o(b.head * 0.3f, -b.head * 0.18f), b.head * 0.2f)
        dot(nose + o(b.head * 0.25f, -1f), 1.3f, Color(0xFF141033))
        star(hip, sh, headC + o(-b.head * 0.45f, 0f), o(43f, backY + 1f))
    }

    // ------------------------------------------------------------ aves y peces

    private fun Ink.bird(t: Float, act: Float, neck: Float = 10f, beak: Float = 8f, tail: Float = 16f, legs: Boolean = false, crest: Boolean = false, fan: Boolean = false, big: Float = 1f) {
        val flap = sin(t * 4.6f)
        val c = o(46f, 42f - flap * 2.5f)
        if (fan) for (k in 0 until 7) { val a = 2.2f + k * 0.28f + sin(t * 1.6f) * 0.06f; val e = c + o(cos(a) * 34f, -sin(a) * 30f + 6f); line(3.2f, c + o(-8f, 0f), e); blob(e, 4.2f); dot(e, 1.8f, Color(0xFF58E0C8)) }
        else poly(c + o(-10f, -3f), c + o(-14f - tail, -6f + flap * 2f), c + o(-11f - tail, 1f + flap), c + o(-14f - tail, 7f), c + o(-10f, 5f))
        if (legs) for (k in 0..1) line(2f, c + o(-6f - k * 4f, 6f), c + o(-18f - k * 5f, 16f), c + o(-28f - k * 5f, 18f))
        fun wing(far: Boolean) {
            val s = if (far) 0.86f else 1f
            val r = c + o(if (far) 6f else 0f, -5f)
            val yy = -flap * 30f * s * big
            poly(r + o(8f, 2f), r + o(6f * s, yy * 0.55f - 4f), r + o(-4f, yy - 4f), r + o(-14f, yy * 0.95f), r + o(-15f, yy * 0.66f), r + o(-21f, yy * 0.56f), r + o(-19f, yy * 0.3f), r + o(-13f, 3f))
        }
        wing(true)
        blob(c, 17f, 9f, -8f)
        val head = c + o(15f + neck * 0.85f, -5f - neck * 0.42f - act * 4f)
        line(if (neck > 14f) 5f else 8.5f, c + o(10f, -2f), c + o(14f + neck * 0.4f, -1f - neck * 0.05f), head)
        blob(head, 6f, 5.4f)
        val open = act * 3f
        poly(head + o(4f, -2.6f - open * 0.3f), head + o(5f + beak, 0.2f - open * 0.6f), head + o(4f, 1f))
        poly(head + o(4f, 0.6f), head + o(4f + beak * 0.9f, 1.4f + open), head + o(3.5f, 3.2f))
        if (crest) for (k in 0..2) { line(1.4f, head + o(-2f + k * 2f, -4f), head + o(-6f + k * 3.4f, -13f)); blob(head + o(-6f + k * 3.4f, -13f), 1.7f) }
        wing(false)
        eye(head + o(1.5f, -1.2f), 1.5f)
        star(c + o(-8f, 0f), c + o(9f, 0f), head + o(-2.6f, 0.6f))
    }

    private fun Ink.fish(t: Float, act: Float, rx: Float = 24f, ry: Float = 11f, dolphin: Boolean = false, wings: Boolean = false, whale: Boolean = false) {
        val s = sin(t * 4f)
        val c = o(52f, 44f - act * 10f + sin(t * 2f) * 3f)
        val tail = c + o(-rx - 10f, s * 5f)
        line(ry * 0.9f, c + o(-rx * 0.5f, 0f), c + o(-rx * 0.9f, s * 2f), tail)
        poly(tail, tail + o(-12f, -9f + s * 4f), tail + o(-7f, s * 3f), tail + o(-12f, 10f + s * 4f))
        poly(c + o(-6f, -ry * 0.7f), c + o(-10f - s, -ry - 10f), c + o(6f, -ry * 0.8f))
        if (wings) poly(c + o(6f, -2f), c + o(-12f, -24f - s * 7f), c + o(-22f, -20f - s * 7f), c + o(-9f, 1f))
        blob(c, rx, ry, -4f)
        if (dolphin) line(5f, c + o(rx * 0.7f, 1f), c + o(rx + 9f, 3f))
        if (whale) { mark(1.1f, Color(0x99FFFFFF), c + o(6f, 6f), c + o(16f, 5f), c + o(rx - 2f, 0f)); for (k in -1..1) line(1.6f, c + o(8f, -ry - 2f), c + o(8f + k * 3f, -ry - 9f), c + o(8f + k * 9f, -ry - 9f - act * 6f + abs(k) * 4f)) }
        poly(c + o(2f, ry * 0.4f), c + o(-9f, ry + 8f + s * 2f), c + o(8f, ry * 0.7f))
        eye(c + o(rx * 0.62f, -ry * 0.22f), 1.9f)
        star(c + o(-rx * 0.5f, 0f), c, tail, c + o(rx * 0.35f, ry * 0.2f))
    }

    // ------------------------------------------------------------ los que se arrastran

    private fun Ink.serpent(t: Float, act: Float, w: Float = 9f, wings: Boolean = false, heads: Int = 1) {
        val pts = (0..9).map { k -> o(6f + k * 7.6f, 54f + sin(t * 3f - k * 0.95f) * (11f - k * 0.55f)) }
        for (k in 0 until 9) line(w * (0.35f + 0.075f * k), pts[k], pts[k + 1])
        val neck = pts.last()
        if (wings) { val f = sin(t * 4f) * 9f; val r = pts[6]; poly(r + o(3f, -2f), r + o(-4f, -26f - f), r + o(-22f, -32f - f), r + o(-17f, -18f - f * 0.6f), r + o(-23f, -11f - f * 0.3f), r + o(-8f, 0f)) }
        for (h in 0 until heads) {
            val dy = (h - (heads - 1) / 2f) * 15f
            val e = neck + o(13f, -14f + dy - act * 5f + sin(t * 2f + h) * 2f)
            line(w * 0.85f, neck, neck + o(4f, -8f + dy * 0.6f), e)
            blob(e + o(3f, 0f), 7.5f, 5.4f, -8f)
            if (act > 0.15f || (t + h) % 2f < 0.5f) mark(0.9f, Color(0xFFFF7A9A), e + o(10f, 1f), e + o(15f, 1f), e + o(18f, -1.4f))
            eye(e + o(4.5f, -2f), 1.5f)
            if (wings) for (k in 0..1) poly(e + o(-3f + k * 4f, -4f), e + o(-8f + k * 4f, -12f), e + o(1f + k * 4f, -5f))
        }
        star(pts[1], pts[3], pts[5], pts[7], neck)
    }

    private fun Ink.scorpion(t: Float, act: Float) {
        val ph = t * 6f
        val y = 60f + sin(ph) * 0.6f
        // Cola de eslabones que se enrosca y pica
        val tail = ArrayList<Pt>(); var p = o(30f, y); var a = 3.5f
        val curl = 0.34f + 0.06f * sin(t * 2f) + act * 0.05f
        repeat(7) { tail += p; p += o(cos(a) * 9f, sin(a) * 8.4f); a += curl }
        tail += p
        for (k in tail.indices) blob(tail[k], 5.4f - k * 0.34f)
        val end = tail.last(); poly(end + o(-2f, -3f), end + o(8f, 1f + act * 4f), end + o(0f, 4f))
        for (k in 0..3) { val x = 38f + k * 7f; val s = sin(ph + k * 1.7f) * 3.4f; line(2.2f, o(x, y), o(x - 3f + s * 0.4f, y + 3f - 9f), o(x - 6f + s, 75f)); line(2.2f, o(x + 2f, y), o(x + 7f - s * 0.4f, y - 6f), o(x + 9f - s, 75f)) }
        line(13f, o(32f, y), o(46f, y - 1f), o(62f, y)); blob(o(63f, y), 8f, 6.5f)
        for (k in 0..1) {
            val open = 0.5f + 0.5f * sin(t * 3f + k * 2f)
            val e = o(80f + k * 5f, y - 9f + k * 12f - act * 5f)
            line(3.4f, o(66f, y), o(73f, y - 2f + k * 5f), e)
            line(4f, e, e + o(6f, -6f - open * 2f), e + o(13f, -3f - open * 2.4f)); line(3f, e, e + o(6f, 4f + open), e + o(12f, 1.5f + open))
        }
        eye(o(66f, y - 2.6f), 1.4f); eye(o(69.5f, y - 1.6f), 1.2f)
        star(tail[1], tail[3], tail[5], o(40f, y), o(50f, y), o(60f, y + 1f))
    }

    private fun Ink.crab(t: Float, act: Float) {
        val ph = t * 6f; val y = 56f + sin(ph) * 0.8f
        for (s in intArrayOf(-1, 1)) {
            for (k in 0..2) { val w = sin(ph + k * 2f + s) * 3f; line(2.8f, o(50f + s * 14f, y + 2f), o(50f + s * (25f + k * 2f), y - 3f + k * 4f), o(50f + s * (26f + k * 5f) + w, 75f)) }
            val e = o(50f + s * 29f, y - 20f - act * 7f + sin(t * 2.4f + s) * 2f)
            line(4.2f, o(50f + s * 16f, y - 2f), o(50f + s * 27f, y - 7f), e); blob(e, 6f, 5f)
            val q = 1.5f + 1.5f * sin(t * 4f); line(3.4f, e, e + o(-s * 5f, -7f), e + o(-s * 2f, -12f)); line(3.4f, e, e + o(s * 5f + s * q, -7f), e + o(s * 4f, -12f))
            line(1.8f, o(50f + s * 5f, y - 8f), o(50f + s * 6f, y - 16f)); eye(o(50f + s * 6f, y - 16.5f), 2.2f)
        }
        blob(o(50f, y), 20f, 12f); mark(1.2f, Color(0xCC141033), o(45f, y + 4f), o(50f, y + 6.4f), o(55f, y + 4f))
        star(o(40f, y), o(50f, y - 3f), o(60f, y))
    }

    private fun Ink.lizard(t: Float, act: Float, curlTail: Boolean) {
        val ph = t * 5f; val y = 62f
        if (curlTail) line(4.5f, listOf(o(30f, y), o(16f, y - 2f), o(8f, y - 12f), o(15f, y - 20f), o(22f, y - 13f), o(16f, y - 9f)))
        else line(5f, o(30f, y), o(18f, y + 4f + sin(t * 3f) * 3f), o(4f, y - 2f + sin(t * 3f + 1f) * 5f))
        for (k in 0..3) { val x = if (k < 2) 33f + k * 5f else 54f + (k - 2) * 5f; val s = sin(ph + k * 2.4f) * 5f; line(3.4f, o(x, y), o(x + 4f + s * 0.4f, y + 6f), o(x + s, 75f), o(x + s + 3f, 75f)) }
        line(13f, o(32f, y), o(45f, y - 3f), o(60f, y - 1f))
        val h = o(72f, y - 5f - act * 6f); line(10f, o(60f, y - 2f), h); blob(h, 8.5f, 6.5f); line(6f, h, h + o(8f, 2f))
        if (act > 0.2f) mark(1.3f, Color(0xFFFF7A9A), h + o(10f, 2f), h + o(10f + act * 16f, 0f))
        for (k in 0..4) dot(o(34f + k * 6f, y - 5f), 1.1f, Color(0x99FFFFFF))
        eye(h + o(2f, -3f), 2f); star(o(33f, y), o(46f, y - 2f), o(59f, y - 1f))
    }

    private fun Ink.fly(t: Float, act: Float) {
        val b = sin(t * 30f) * 5f; val y = 46f + sin(t * 3f) * 4f - act * 4f
        for (k in 0..2) line(1.6f, o(46f + k * 6f, y + 4f), o(43f + k * 8f, y + 13f), o(45f + k * 9f, y + 18f))
        poly(o(48f, y - 5f), o(26f, y - 24f - b), o(18f, y - 15f - b), o(40f, y)); poly(o(54f, y - 5f), o(42f, y - 30f + b), o(32f, y - 26f + b), o(46f, y - 2f))
        blob(o(40f, y + 2f), 14f, 9f, 8f); blob(o(56f, y - 1f), 9f, 8f); blob(o(67f, y - 1f), 6.5f); eye(o(69f, y - 3f), 3f); star(o(38f, y + 2f), o(55f, y - 1f))
    }

    // ------------------------------------------------------------ personas y centauros

    private enum class Prop { NONE, BOW, CLUB, SWORD, CROWN, CROWN_F, JAR, STAFF, WHEAT, SNAKE, CHAIN, KID, TWIN }

    private fun Ink.person(t: Float, act: Float, prop: Prop, dx: Float = 50f, mirror: Int = 1, dress: Boolean = false) {
        val ph = t * 3.6f
        val hip = o(dx, 48f + abs(sin(ph)) * 0.9f); val neck = hip + o(1.5f, -21f)
        for (k in 0..1) { val s = sin(ph + k * PI.toFloat()) * 0.42f; val knee = hip + turn(s * 0.8f + 0.06f, 14f); val foot = o(hip.x + sin(s) * 27f, 75.5f - max(0f, cos(ph + k * PI.toFloat())) * 2.5f); line(6f, hip, knee, foot, foot + o(3f, 0f)) }
        if (dress) poly(hip + o(-5f, -8f), hip + o(5f, -8f), hip + o(13f + sin(ph) * 2f, 20f), hip + o(-13f + sin(ph) * 2f, 20f))
        line(11f, hip, hip + o(0f, -8f), neck + o(0f, 3f)); blob(neck + o(0f, 3f), 8f, 5f)
        val head = neck + o(1f, -11f); blob(head, 7f, 7.6f)
        val arm = 0.5f * sin(ph)
        fun up(r: Float) = act * r
        val r0 = neck + o(6f, 2f); val l0 = neck + o(-6f, 2f)
        when (prop) {
            Prop.BOW -> {
                val h = r0 + o(17f, -1f); line(3.8f, r0, r0 + o(8f, 1f), h)
                val pull = 3f + act * 9f
                line(1.8f, listOf(h + o(-5f, -19f), h + o(4f, -11f), h + o(6f, 0f), h + o(4f, 11f), h + o(-5f, 19f)))
                mark(0.8f, Color(0xDDFFFFFF), h + o(-5f, -19f), h + o(-5f - pull, 0f), h + o(-5f, 19f)); mark(1.2f, Color(0xFFFFF1C9), h + o(-5f - pull, 0f), h + o(12f, 0f))
                line(3.8f, l0, l0 + o(-2f, 6f), h + o(-6f - pull, 0f))
            }
            Prop.CLUB, Prop.SWORD, Prop.STAFF -> {
                val h = r0 + o(11f, -7f - up(8f)); line(3.8f, r0, r0 + o(9f, 2f), h)
                when (prop) { Prop.CLUB -> { line(3.4f, h, h + o(5f, -11f)); blob(h + o(8f, -17f), 4.4f, 7.4f, 22f) }
                    Prop.SWORD -> { line(2f, h + o(-3f, 2f), h + o(11f, -19f)); line(1.8f, h + o(-3f, -4f), h + o(4f, 1f)) }
                    else -> line(2f, h + o(0f, -24f), h + o(0f, 34f + up(8f))) }
                val g = l0 + o(-9f - act * 2f, 9f + arm * 6f); line(3.8f, l0, l0 + o(-7f, 5f), g)
                if (prop == Prop.CLUB) poly(g + o(-3f, -12f), g + o(4f, -8f), g + o(4f, 9f), g + o(-3f, 13f), g + o(-8f, 0f))
            }
            Prop.JAR -> {
                val j = r0 + o(13f, -5f - up(3f)); line(3.8f, r0, r0 + o(7f, 4f), j); line(3.8f, l0, l0 + o(7f, 8f), j + o(-2f, 3f))
                blob(j + o(3f, -2f), 6.5f, 8f, 60f + act * 20f)
                for (k in 0..6) { val f = ((t * 0.8f + k / 7f) % 1f); dot(j + o(10f + f * 7f, 2f + f * f * 34f), 1.9f - f, Color(0xFF8EE8FF)) }
            }
            Prop.WHEAT -> { val h = r0 + o(11f, -3f - up(8f)); line(3.6f, r0, r0 + o(8f, 4f), h); line(1.6f, h + o(0f, 6f), h + o(2f, -14f)); for (k in 0..3) { blob(h + o(-1.6f + 1f, -6f - k * 3.4f), 1.8f, 2.8f, -25f); blob(h + o(3.6f, -6f - k * 3.4f), 1.8f, 2.8f, 25f) }; line(3.6f, l0, l0 + o(-6f, 6f), l0 + o(-5f, 15f + arm * 3f)) }
            Prop.SNAKE -> { line(3.8f, r0, r0 + o(8f, 5f), r0 + o(16f, 1f)); line(3.8f, l0, l0 + o(-8f, 5f), l0 + o(-16f, 2f)); line(3.6f, (0..8).map { k -> o(dx - 34f + k * 8.5f, neck.y + 6f + sin(t * 3f + k * 1.1f) * 5f) }); eye(o(dx + 35f, neck.y + 5f + sin(t * 3f + 8.8f) * 5f), 1.3f) }
            Prop.CHAIN -> for (s in intArrayOf(-1, 1)) { val b0 = neck + o(6f * s, 2f); val h = b0 + o(15f * s, -12f - up(7f)); line(3.6f, b0, b0 + o(9f * s, -2f), h); for (k in 1..4) dot(h + o(k * 3.6f * s, k * 3f - act * k * 3f + sin(t * 3f + k)), 1.5f, Color(0xFFE8ECFA)) }
            Prop.KID -> { val g = r0 + o(9f, 3f); line(3.8f, r0, r0 + o(7f, 7f), g); blob(g + o(1f, -2f), 7f, 4.6f); blob(g + o(8f, -6f), 3.6f); line(1.4f, g + o(8f, -9f), g + o(5f, -13f)); eye(g + o(9f, -7f), 1f); line(3.8f, l0, l0 + o(-7f, 5f), l0 + o(-7f, 15f + arm * 4f)) }
            else -> for (s in intArrayOf(-1, 1)) { val b0 = neck + o(6f * s, 2f); line(3.8f, b0, b0 + o(6f * s, 8f - up(9f)), b0 + o((6f + 7f * act) * s + arm * 5f * s, 18f - up(30f))) }
        }
        when (prop) {
            Prop.CROWN, Prop.CROWN_F -> poly(head + o(-7f, -5f), head + o(-8f, -14f), head + o(-3.6f, -9.4f), head + o(0f, -16f), head + o(3.6f, -9.4f), head + o(8f, -14f), head + o(7f, -5f))
            else -> if (dress) line(5f, head + o(-3f, -4f), head + o(-8f, 2f), head + o(-9f, 13f + sin(t * 2f) * 2f))
        }
        eye(head + o(3f * mirror, -0.6f), 1.4f)
        star(hip, neck + o(-5f, 3f), neck + o(5f, 3f), head + o(-2.6f, 0f))
    }

    private fun Ink.centaur(t: Float, act: Float, bow: Boolean) {
        val ph = t * 4.2f; val y = 52f - abs(sin(ph)) * 1.2f
        line(4f, o(18f, y - 2f), o(9f, y + 2f), o(6f, y + 15f + sin(t * 2f) * 4f))
        for (k in 0..3) { val x = if (k < 2) 22f + k * 7f else 48f + (k - 2) * 7f; val s = sin(ph + k * 2.2f) * 0.42f; line(5f, o(x, y), o(x, y + 3f) + turn(s * 0.7f, 12f), o(x + sin(s) * 24f, 75f), o(x + sin(s) * 24f + 2.4f, 75f)) }
        line(16f, o(23f, y), o(38f, y + 1f), o(53f, y)); val neck = o(58f, y - 24f); line(11f, o(55f, y), o(57f, y - 10f), neck); blob(neck + o(0f, 2f), 8f, 5f)
        val head = neck + o(1f, -11f); blob(head, 6.6f, 7.2f)
        val h = neck + o(21f, 0f)
        if (bow) {
            val pull = 3f + act * 9f
            line(3.6f, neck + o(5f, 2f), neck + o(13f, 3f), h); line(1.8f, listOf(h + o(-5f, -17f), h + o(4f, -10f), h + o(6f, 0f), h + o(4f, 10f), h + o(-5f, 17f)))
            mark(0.8f, Color(0xDDFFFFFF), h + o(-5f, -17f), h + o(-5f - pull, 0f), h + o(-5f, 17f)); mark(1.2f, Color(0xFFFFF1C9), h + o(-5f - pull, 0f), h + o(13f, 0f)); line(3.6f, neck + o(-5f, 2f), neck + o(-6f, 8f), h + o(-6f - pull, 0f))
        } else { val s = neck + o(15f, -5f - act * 8f); line(3.6f, neck + o(5f, 2f), neck + o(12f, 3f), s); line(2f, s + o(-14f, 13f), s + o(14f, -13f)); poly(s + o(12f, -15f), s + o(20f, -19f), s + o(16f, -11f)); line(3.6f, neck + o(-5f, 2f), neck + o(-9f, 9f), neck + o(-4f, 15f)) }
        eye(head + o(2.8f, -0.6f), 1.3f); star(o(24f, y), o(39f, y), o(54f, y - 1f), neck + o(0f, 3f), head + o(-2.4f, 0f))
    }

    // ------------------------------------------------------------ quién es quién

    private val lion = Beast(mane = true, tuft = true, tail = 24f, snout = 6f, head = 8.5f)
    private val bear = Beast(leg = 21f, body = 27f, tail = 6f, tailW = 6f, limb = 8.5f, neck = 7f, neckUp = 0.35f, head = 9f)
    private val dog = Beast(leg = 27f, body = 15f, ears = 2, tail = 19f, limb = 4.6f, head = 6.8f, snout = 8f)
    private val horse = Beast(leg = 32f, body = 18f, ears = 2, neck = 19f, head = 6.5f, snout = 11f, tail = 22f, tailW = 6f, limb = 4.6f, crest = true)

    private fun b(s: Beast, c: Color, verb: String) = Spec(Gait.WALK, c, verb) { t, a -> beast(s, t, a) }
    private fun w(c: Color, verb: String, f: Ink.(Float, Float) -> Unit) = Spec(Gait.WALK, c, verb, f)
    private fun f(c: Color, verb: String, g: Ink.(Float, Float) -> Unit) = Spec(Gait.FLY, c, verb, g)
    private fun s(c: Color, verb: String, g: Ink.(Float, Float) -> Unit) = Spec(Gait.SWIM, c, verb, g)

    const val ROARS = "¡Escúchala rugir!"
    private const val WALKS = "¡Mira cómo camina!"
    private const val FLIES = "¡Mira cómo vuela!"
    private const val SWIMS = "¡Mira cómo nada!"
    private const val LIVES = "¡Mira cómo se mueve!"

    val byKey: Map<String, Spec> = mapOf(
        "Leo" to b(lion, gold, ROARS), "LMi" to b(Beast(leg = 20f, body = 16f, tuft = true, tail = 20f, head = 8.5f, snout = 5f, neck = 8f), gold, ROARS),
        "UMa" to b(bear, ice, ROARS), "UMi" to b(Beast(leg = 17f, body = 21f, tail = 9f, tailW = 5f, limb = 7f, neck = 5f, neckUp = 0.5f, head = 9f, snout = 5f), ice, ROARS),
        "Tau" to b(Beast(leg = 23f, body = 26f, horns = 1, tuft = true, neck = 8f, neckUp = 0.25f, head = 8.5f, limb = 6.5f), rust, ROARS),
        "Ari" to b(Beast(leg = 21f, body = 23f, horns = 2, tail = 7f, tailW = 6f, neck = 8f, ears = 0, limb = 5f), rose, WALKS),
        "CMa" to b(dog, silver, WALKS), "CMi" to b(Beast(leg = 19f, body = 13f, ears = 2, tail = 14f, limb = 4.2f, head = 7.4f, snout = 6f, neck = 8f), silver, WALKS),
        "CVn" to b(Beast(leg = 30f, body = 13f, ears = 2, tail = 20f, tailW = 2.6f, limb = 4f, head = 6.2f, snout = 9f), gold, WALKS),
        "Lup" to b(Beast(leg = 26f, body = 17f, ears = 2, tail = 21f, tailW = 7f, limb = 5f, head = 7.4f, snout = 9f), ice, ROARS),
        "Vul" to b(Beast(leg = 20f, body = 13f, ears = 2, tail = 26f, tailW = 8.5f, limb = 3.8f, head = 7f, snout = 8f, neck = 8f), rust, WALKS),
        "Lyn" to b(Beast(leg = 24f, body = 16f, ears = 2, tail = 7f, tailW = 4.5f, head = 7.6f, snout = 4f), gold, WALKS),
        "Mon" to b(Beast(leg = 31f, body = 17f, ears = 2, neck = 18f, head = 6.5f, snout = 10f, tail = 22f, tailW = 6f, limb = 4.4f, crest = true, horns = 3), violet, WALKS),
        "Equ" to b(Beast(leg = 24f, body = 15f, ears = 2, neck = 13f, head = 6.5f, snout = 9f, tail = 17f, tailW = 5f, limb = 4.2f, crest = true), leaf, WALKS),
        "Peg" to b(Beast(leg = 31f, body = 18f, ears = 2, neck = 18f, head = 6.5f, snout = 10f, tail = 22f, tailW = 6f, limb = 4.4f, crest = true, wings = true), silver, FLIES),
        "Lep" to b(Beast(leg = 15f, body = 16f, ears = 3, neck = 7f, head = 7f, snout = 4f, tail = 5f, tailW = 6f, limb = 4.6f, jump = true), leaf, LIVES),
        "Cam" to b(Beast(leg = 31f, body = 15f, neck = 26f, neckUp = 1.15f, head = 5.4f, snout = 8f, horns = 4, tail = 15f, tailW = 2f, tuft = true, limb = 4f), gold, WALKS),
        "Cap" to b(Beast(leg = 24f, body = 18f, horns = 5, neck = 11f, head = 6.8f, snout = 7f, fishTail = true, limb = 5f), aqua, LIVES),
        "Aql" to f(gold, FLIES) { t, a -> bird(t, a, beak = 8f, tail = 14f, big = 1.15f) }, "Cyg" to f(silver, FLIES) { t, a -> bird(t, a, neck = 26f, beak = 7f, tail = 10f, big = 1.1f) },
        "Crv" to f(violet, FLIES) { t, a -> bird(t, a, neck = 7f, beak = 11f, tail = 12f) }, "Col" to f(silver, FLIES) { t, a -> bird(t, a, neck = 7f, beak = 5f, tail = 11f) },
        "Aps" to f(rose, FLIES) { t, a -> bird(t, a, neck = 8f, beak = 7f, tail = 30f) }, "Tuc" to f(rust, FLIES) { t, a -> bird(t, a, neck = 7f, beak = 20f, tail = 12f) },
        "Phe" to f(rust, FLIES) { t, a -> bird(t, a, neck = 13f, beak = 7f, tail = 26f, crest = true, big = 1.2f) }, "Gru" to f(ice, FLIES) { t, a -> bird(t, a, neck = 24f, beak = 13f, tail = 8f, legs = true) },
        "Pav" to f(aqua, FLIES) { t, a -> bird(t, a, neck = 15f, beak = 6f, crest = true, fan = true, big = 0.5f) },
        "Del" to s(aqua, SWIMS) { t, a -> fish(t, a, 23f, 10f, dolphin = true) }, "Psc" to s(violet, SWIMS) { t, a -> fish(t, a, 19f, 10f) }, "PsA" to s(ice, SWIMS) { t, a -> fish(t, a, 22f, 12f) },
        "Vol" to s(aqua, SWIMS) { t, a -> fish(t, a, 20f, 8f, wings = true) }, "Dor" to s(gold, SWIMS) { t, a -> fish(t, a, 25f, 9f) }, "Cet" to s(ice, SWIMS) { t, a -> fish(t, a, 29f, 17f, whale = true) },
        "Ser" to w(leaf, LIVES) { t, a -> serpent(t, a) }, "Hya" to w(aqua, LIVES) { t, a -> serpent(t, a, 10f, heads = 3) }, "Hyi" to w(ice, LIVES) { t, a -> serpent(t, a, 7f) }, "Dra" to w(rust, LIVES) { t, a -> serpent(t, a, 11f, wings = true) },
        "Sco" to w(rust, WALKS) { t, a -> scorpion(t, a) }, "Cnc" to w(rose, WALKS) { t, a -> crab(t, a) }, "Lac" to w(leaf, WALKS) { t, a -> lizard(t, a, false) }, "Cha" to w(leaf, WALKS) { t, a -> lizard(t, a, true) }, "Mus" to f(violet, FLIES) { t, a -> fly(t, a) },
        "Ori" to w(ice, LIVES) { t, a -> person(t, a, Prop.CLUB) }, "Per" to w(gold, LIVES) { t, a -> person(t, a, Prop.SWORD) }, "And" to w(rose, LIVES) { t, a -> person(t, a, Prop.CHAIN, dress = true) },
        "Cas" to w(violet, LIVES) { t, a -> person(t, a, Prop.CROWN_F, dress = true) }, "Cep" to w(gold, LIVES) { t, a -> person(t, a, Prop.CROWN) }, "Aur" to w(gold, LIVES) { t, a -> person(t, a, Prop.KID) },
        "Boo" to w(leaf, LIVES) { t, a -> person(t, a, Prop.STAFF) }, "Vir" to w(rose, LIVES) { t, a -> person(t, a, Prop.WHEAT, dress = true) }, "Aqr" to w(aqua, LIVES) { t, a -> person(t, a, Prop.JAR) },
        "Oph" to w(leaf, LIVES) { t, a -> person(t, a, Prop.SNAKE) }, "Her" to w(rust, LIVES) { t, a -> person(t, a, Prop.CLUB) }, "Ind" to w(rust, LIVES) { t, a -> person(t, a, Prop.BOW) },
        "Gem" to w(silver, LIVES) { t, a -> person(t, a, Prop.TWIN, 35f); person(t + 0.35f, a, Prop.TWIN, 65f) },
        "Sgr" to w(violet, LIVES) { t, a -> centaur(t, a, true) }, "Cen" to w(rust, LIVES) { t, a -> centaur(t, a, false) },
    )

    fun gaitOf(key: String) = byKey[key]?.gait ?: Gait.FLOAT
}

/**
 * Dibuja la criatura de [cons] en un recuadro centrado en [c] de ancho [width].
 * @param act 0..1: su gesto (rugir, saltar, tensar el arco).
 * @param dir 1 mira a la derecha, -1 a la izquierda.
 */
internal fun DrawScope.drawCreature(cons: Constellation, c: Offset, width: Float, t: Float, act: Float = 0f, alpha: Float = 1f, dir: Int = 1) {
    val spec = Creatures.byKey[cons.key]
    val k = width / 100f
    val area = Rect(c - Offset(width * 0.75f, width * 0.7f), Size(width * 1.5f, width * 1.4f))
    val accent = spec?.accent ?: Night.Gold
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.30f * alpha), Color.Transparent), c, width * 0.62f), width * 0.62f, c)
    drawIntoCanvas { it.saveLayer(area, Paint().apply { this.alpha = alpha.coerceIn(0f, 1f) }) }
    if (spec != null) withTransform({ translate(c.x - 50f * k * dir, c.y - 42f * k); scale(k * dir, k, Offset.Zero) }) {
        val ink = Ink(); spec.draw(ink, t, act)
        with(ink) { render(accent, t) }
    } else {
        // Objetos: la propia figura de estrellas flota, se mece y destella.
        val side = width * 0.72f
        rotate(sin(t * 1.1f) * 9f + act * 14f * sin(t * 9f), c) {
            val pts = cons.points.map { (x, y) -> c + Offset((x - 0.5f) * side, (y - 0.5f) * side) }
            for ((pass, w) in listOf(0 to 0.085f, 1 to 0.05f)) for ((a, b) in cons.lines)
                drawLine(if (pass == 0) Color(0xFFFFF1C9) else Color(0xFF3A3F86), pts[a], pts[b], width * w, StrokeCap.Round)
            pts.forEachIndexed { i, p ->
                val tw = 1f + 0.25f * sin(t * 3f + i * 1.9f) + act * 0.5f
                drawStar(p, width * 0.075f * tw, Color(0xFFFFE08A))
            }
        }
    }
    drawIntoCanvas { it.restore() }
    // El gesto lanza ondas de luz (el rugido del León, el destello de la Lira).
    if (act > 0.05f) {
        val from = if (spec?.verb == Creatures.ROARS) c + Offset(width * 0.42f * dir, -width * 0.2f) else c
        for (w in 0..2) {
            val p = (act * 1.1f - w * 0.16f).coerceIn(0f, 1f)
            if (p > 0f) drawArc(accent.copy(alpha = 0.75f * (1f - p) * alpha), if (from == c) 0f else if (dir > 0) -50f else 130f, if (from == c) 360f else 100f, false,
                from - Offset(width * 0.5f * p, width * 0.5f * p), Size(width * p, width * p), style = Stroke(width * 0.016f, cap = StrokeCap.Round))
        }
    }
}

/** Gesto que sube y baja con suavidad: [p] de 0 a 1. */
internal fun gesture(p: Float): Float = if (p <= 0f || p >= 1f) 0f else sin(p * PI.toFloat()).pow(0.7f)
