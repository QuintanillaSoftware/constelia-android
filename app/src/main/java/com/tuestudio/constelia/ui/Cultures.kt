package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Las 9 culturas de los Cielos ancestrales: textos, colores, emblema, marco del
 * tablero y forma de sus estrellas. Todo se dibuja con código (sin imágenes de
 * terceros), con motivos geométricos sencillos inspirados en el arte de cada pueblo.
 */
class CultureTheme(
    val id: String,
    /** "Cielo azteca" */
    val title: String,
    /** Quiénes miraban ese cielo. */
    val people: String,
    /** Texto del aviso de nivel especial. */
    val intro: String,
    /** Qué representan el emblema y las estrellas. */
    val symbols: String,
    val bg: Color,
    val accent: Color,
    val star: Color,
    val second: Color,
    private val starShape: (DrawScope, Offset, Float, Color) -> Unit,
    private val frame: (DrawScope, Float, Float, CultureTheme) -> Unit,
    private val emblem: (DrawScope, Float, CultureTheme) -> Unit,
) {
    fun drawStar(d: DrawScope, c: Offset, r: Float, color: Color) {
        // Sombra suave para que resalte sobre cualquier color de zona.
        starShape(d, c + Offset(0f, r * 0.08f), r * 1.08f, Color.Black.copy(alpha = 0.45f))
        starShape(d, c, r, color)
    }
    fun drawFrame(d: DrawScope, w: Float, inset: Float) = frame(d, w, inset, this)
    fun drawEmblem(d: DrawScope, side: Float) = emblem(d, side, this)

    // v1.5: textos en el idioma del jugador (title sigue en español: se guarda en los récords).
    val shownTitle: String get() = tr(title)
    /** "azteca", "egipcio"...: el título sin "Cielo ". */
    val shownShort: String get() = tr(title.removePrefix("Cielo "))
    val shownPeople: String get() = tr(people)
    val shownIntro: String get() = tr(intro)
    val shownSymbols: String get() = tr(symbols)
}

/** Emblema de una cultura, dibujado en un cuadrado. */
@Composable
fun CultureEmblem(theme: CultureTheme, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) { theme.drawEmblem(this, size.minDimension) }
}

// ---------------------------------------------------------------- formas base

private fun DrawScope.polyStar(c: Offset, rOut: Float, rIn: Float, points: Int, color: Color, rot: Float = -PI.toFloat() / 2) {
    val path = Path()
    for (k in 0 until points * 2) {
        val r = if (k % 2 == 0) rOut else rIn
        val a = rot + k * PI.toFloat() / points
        val p = Offset(c.x + r * cos(a), c.y + r * sin(a))
        if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.square(c: Offset, half: Float, color: Color, deg: Float) {
    rotate(deg, c) { drawRect(color, c - Offset(half, half), Size(2 * half, 2 * half)) }
}

/** Cruz escalonada de los Andes. */
private fun DrawScope.chakana(c: Offset, r: Float, color: Color) {
    val u = r / 3f
    drawRect(color, c - Offset(u, 3 * u), Size(2 * u, 6 * u))
    drawRect(color, c - Offset(2 * u, 2 * u), Size(4 * u, 4 * u))
    drawRect(color, c - Offset(3 * u, u), Size(6 * u, 2 * u))
}

/** Repite una figura a lo largo del marco (los 4 lados). */
private inline fun frameLoop(w: Float, inset: Float, step: Float, f: (Offset, Boolean) -> Unit) {
    val m = inset / 2
    var t = inset
    while (t < w - inset + 0.1f) {
        f(Offset(t, m), true); f(Offset(t, w - m), true)
        f(Offset(m, t), false); f(Offset(w - m, t), false)
        t += step
    }
}

// ---------------------------------------------------------------- culturas

object Cultures {
    val all: List<CultureTheme> = listOf(
        // v1.10.0: el cielo maya abre la colección: es el de la tierra del estudio, El Salvador.
        CultureTheme(
            "maya", "Cielo maya", "los mayas, desde Yucatán hasta El Salvador",
            "Los mayas midieron el cielo durante siglos y lo escribieron en sus códices. En Orión veían una tortuga y las tres piedras del fogón de la creación; en las Pléyades, el cascabel de una serpiente.",
            "El emblema es un templo bajo las estrellas, con una barra y tres puntos: el número ocho en la escritura maya. Sus estrellas recuerdan el glifo ekʼ, estrella.",
            bg = Color(0xFF2A1712), accent = Color(0xFF4FB9DD), star = Color(0xFFFFE3A3), second = Color(0xFFE0633A),
            starShape = { d, c, r, col -> with(d) {
                // Cruz de brazos anchos con cuatro círculos entre ellos.
                drawRoundRect(col, c - Offset(r * 0.24f, r * 0.95f), Size(r * 0.48f, r * 1.9f), CornerRadius(r * 0.18f))
                drawRoundRect(col, c - Offset(r * 0.95f, r * 0.24f), Size(r * 1.9f, r * 0.48f), CornerRadius(r * 0.18f))
                for (k in 0 until 4) { val a = PI.toFloat() / 4 + k * PI.toFloat() / 2; drawCircle(col, r * 0.25f, c + Offset(cos(a), sin(a)) * (r * 0.72f)) }
                drawCircle(Color(0xFFE0633A), r * 0.16f, c)
            } },
            frame = { d, w, inset, t -> with(d) {
                // Numerales mayas: puntos (uno) y barras (cinco).
                var k = 0
                frameLoop(w, inset, inset * 1.25f) { o, horiz ->
                    if ((k++ / 2) % 2 == 0) { val l = inset * 0.34f; val v = if (horiz) Offset(l, 0f) else Offset(0f, l); drawLine(t.accent, o - v, o + v, inset * 0.2f, StrokeCap.Round) }
                    else for (j in -1..1) drawCircle(t.second, inset * 0.11f, o + if (horiz) Offset(j * inset * 0.3f, 0f) else Offset(0f, j * inset * 0.3f))
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(Color(0xFF12263A), r, c)
                for ((x, y, z) in listOf(Triple(0.26f, 0.24f, 0.05f), Triple(0.74f, 0.22f, 0.05f), Triple(0.5f, 0.14f, 0.07f), Triple(0.16f, 0.42f, 0.03f), Triple(0.84f, 0.42f, 0.03f)))
                    polyStar(Offset(side * x, side * y), side * z, side * z * 0.35f, 4, t.star)
                // Templo escalonado con su escalinata.
                val stone = Color(0xFFD8B98A); val shade = Color(0xFFA9855A)
                for (k in 0 until 5) { val hw = side * (0.34f - k * 0.05f); val y = side * (0.72f - k * 0.075f); drawRect(if (k % 2 == 0) stone else shade, Offset(side / 2 - hw, y), Size(2 * hw, side * 0.078f)) }
                drawRect(stone, Offset(side * 0.40f, side * 0.31f), Size(side * 0.20f, side * 0.12f)); drawRect(t.second, Offset(side * 0.465f, side * 0.35f), Size(side * 0.07f, side * 0.08f))
                drawRect(shade, Offset(side * 0.38f, side * 0.285f), Size(side * 0.24f, side * 0.03f))
                for (k in 0 until 7) drawLine(Color(0xFF6E5233), Offset(side * 0.455f, side * (0.46f + k * 0.05f)), Offset(side * 0.545f, side * (0.46f + k * 0.05f)), side * 0.012f)
                // El número ocho: tres puntos sobre una barra.
                for (k in -1..1) drawCircle(t.accent, side * 0.022f, Offset(side * (0.5f + k * 0.07f), side * 0.845f))
                drawLine(t.accent, Offset(side * 0.40f, side * 0.90f), Offset(side * 0.60f, side * 0.90f), side * 0.035f, StrokeCap.Round)
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.05f))
            } },
        ),
        CultureTheme(
            "azteca", "Cielo azteca", "los mexicas (aztecas)",
            "Los mexicas observaban el cielo desde Tenochtitlan. Cuando Tianquiztli, el mercado (las Pléyades), cruzaba lo más alto del cielo a medianoche, sabían que el mundo seguiría: era la ceremonia del Fuego Nuevo.",
            "El emblema recuerda los anillos de la Piedra del Sol. Sus estrellas son \"ojos de estrella\", como se pintaban en los códices.",
            bg = Color(0xFF1A2E2A), accent = Color(0xFF2EC4B6), star = Color(0xFFFFE7A3), second = Color(0xFFC0392B),
            starShape = { d, c, r, col -> with(d) {
                for (k in 0 until 4) {
                    val a = k * PI.toFloat() / 2
                    drawLine(col, c + Offset(cos(a), sin(a)) * (r * 0.55f), c + Offset(cos(a), sin(a)) * r, r * 0.16f, StrokeCap.Round)
                }
                drawCircle(col, r * 0.55f, c)
                drawCircle(Color(0xFFC0392B), r * 0.30f, c) // el "ojo"
                drawCircle(Color.White, r * 0.10f, c + Offset(-r * 0.08f, -r * 0.08f))
            } },
            frame = { d, w, inset, t -> with(d) {
                // Greca escalonada (xicalcoliuhqui) en el marco.
                val s = inset * 0.5f
                frameLoop(w, inset, inset * 1.1f) { o, _ ->
                    drawRect(t.accent, o - Offset(s / 2, s / 2), Size(s, s / 2))
                    drawRect(t.second, o - Offset(0f, 0f), Size(s / 2, s / 2))
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(Color(0xFF8C6A3F), r, c)
                drawCircle(t.second, r * 0.92f, c, style = Stroke(r * 0.06f))
                for (k in 0 until 16) { // anillo de cuadros
                    val a = k * 2 * PI.toFloat() / 16
                    square(c + Offset(cos(a), sin(a)) * (r * 0.8f), r * 0.05f, t.accent, a * 57.3f)
                }
                for (k in 0 until 8) { // rayos
                    val a = k * 2 * PI.toFloat() / 8 - PI.toFloat() / 2
                    val tip = c + Offset(cos(a), sin(a)) * (r * 0.68f)
                    val l = c + Offset(cos(a - 0.18f), sin(a - 0.18f)) * (r * 0.42f)
                    val rr = c + Offset(cos(a + 0.18f), sin(a + 0.18f)) * (r * 0.42f)
                    drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(rr.x, rr.y); close() }, Color(0xFFF2C14E))
                }
                drawCircle(t.accent, r * 0.38f, c)
                drawCircle(Color(0xFF8C6A3F), r * 0.30f, c)
                for (k in 0 until 4) { // quincunce central
                    val a = PI.toFloat() / 4 + k * PI.toFloat() / 2
                    drawCircle(Color(0xFFF2C14E), r * 0.07f, c + Offset(cos(a), sin(a)) * (r * 0.16f))
                }
                drawCircle(t.second, r * 0.08f, c)
            } },
        ),
        CultureTheme(
            "egipcia", "Cielo egipcio", "los antiguos egipcios",
            "En Egipto, Orión era Sah, el alma de Osiris, y Sirio era Sopdet, la diosa Isis. Cuando Sopdet volvía a salir antes del amanecer, el Nilo crecía y empezaba el año nuevo.",
            "El emblema muestra una pirámide bajo el disco del sol. Sus estrellas tienen cinco brazos, como el signo jeroglífico de la estrella (sba).",
            bg = Color(0xFF14213D), accent = Color(0xFFE0B354), star = Color(0xFFFFD86B), second = Color(0xFF2A5DB0),
            starShape = { d, c, r, col -> with(d) { polyStar(c, r, r * 0.38f, 5, col) } },
            frame = { d, w, inset, t -> with(d) {
                // Columnas y puntos, como las bandas pintadas de las tumbas.
                frameLoop(w, inset, inset * 0.9f) { o, horiz ->
                    val l = inset * 0.28f
                    if (horiz) drawLine(t.accent, o - Offset(0f, l), o + Offset(0f, l), inset * 0.12f)
                    else drawLine(t.accent, o - Offset(l, 0f), o + Offset(l, 0f), inset * 0.12f)
                    drawCircle(t.second, inset * 0.09f, o + if (horiz) Offset(inset * 0.45f, 0f) else Offset(0f, inset * 0.45f))
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(t.bg, r, c)
                drawCircle(t.second.copy(alpha = 0.5f), r * 0.95f, c)
                drawCircle(Color(0xFFFF9F43), r * 0.2f, Offset(c.x, side * 0.28f)) // disco solar
                val base = side * 0.80f
                drawPath(Path().apply { moveTo(side * 0.18f, base); lineTo(side * 0.5f, side * 0.42f); lineTo(side * 0.82f, base); close() }, Color(0xFFD9B26A))
                drawPath(Path().apply { moveTo(side * 0.5f, side * 0.42f); lineTo(side * 0.82f, base); lineTo(side * 0.56f, base); close() }, Color(0xFFB08A45))
                for ((x, y) in listOf(0.2f to 0.22f, 0.8f to 0.2f, 0.72f to 0.4f, 0.28f to 0.42f)) polyStar(Offset(side * x, side * y), r * 0.07f, r * 0.028f, 5, t.star)
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.05f))
            } },
        ),
        CultureTheme(
            "arabe", "Cielo árabe", "los astrónomos árabes y los pueblos del desierto",
            "Los pueblos árabes guiaban sus caravanas por las estrellas, y sus astrónomos dieron nombre a muchas de ellas: Aldebarán, Betelgeuse, Rigel o Altair vienen del árabe.",
            "El emblema es un astrolabio, el instrumento con que medían la altura de las estrellas. Sus estrellas tienen ocho puntas, como la estrella geométrica de su arte.",
            bg = Color(0xFF0E2A33), accent = Color(0xFFD4AF37), star = Color(0xFFFFE9A8), second = Color(0xFF1FA187),
            starShape = { d, c, r, col -> with(d) {
                square(c, r * 0.62f, col, 0f); square(c, r * 0.62f, col, 45f)
                drawCircle(Color.Black.copy(alpha = 0.25f), r * 0.22f, c)
            } },
            frame = { d, w, inset, t -> with(d) {
                frameLoop(w, inset, inset * 1.05f) { o, _ ->
                    square(o, inset * 0.18f, t.accent, 0f); square(o, inset * 0.18f, t.accent, 45f)
                    drawCircle(t.second, inset * 0.07f, o)
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side * 0.54f); val r = side * 0.42f
                drawCircle(t.accent, side * 0.07f, Offset(side / 2, side * 0.08f), style = Stroke(side * 0.025f)) // argolla
                drawCircle(Color(0xFF8A6D1F), r, c)
                drawCircle(t.bg, r * 0.86f, c)
                drawCircle(t.accent, r, c, style = Stroke(side * 0.03f))
                for (k in 0 until 24) { // escala de grados
                    val a = k * 2 * PI.toFloat() / 24
                    drawLine(t.accent, c + Offset(cos(a), sin(a)) * (r * 0.86f), c + Offset(cos(a), sin(a)) * (r * 0.97f), side * 0.008f)
                }
                drawCircle(t.second, r * 0.5f, c + Offset(0f, r * 0.12f), style = Stroke(side * 0.012f)) // red (araña)
                drawCircle(t.second, r * 0.66f, c - Offset(0f, r * 0.1f), style = Stroke(side * 0.012f))
                drawLine(t.accent, c - Offset(r * 0.8f, 0f), c + Offset(r * 0.8f, 0f), side * 0.012f)
                drawLine(t.accent, c - Offset(0f, r * 0.8f), c + Offset(0f, r * 0.8f), side * 0.012f)
                square(c, r * 0.2f, t.star, 0f); square(c, r * 0.2f, t.star, 45f)
            } },
        ),
        CultureTheme(
            "hindu", "Cielo hindú", "los astrónomos de la India védica",
            "En la India antigua el cielo se dividía en 27 casas lunares, las nakshatras. La Osa Mayor era Saptarishi, los siete sabios, y las Pléyades eran Krittika.",
            "El emblema es una flor de loto, símbolo de luz y pureza. Sus estrellas tienen pétalos, como pequeñas flores de loto.",
            bg = Color(0xFF3B1029), accent = Color(0xFFFF9933), star = Color(0xFFFFE08A), second = Color(0xFFE84A7F),
            starShape = { d, c, r, col -> with(d) {
                for (k in 0 until 8) {
                    val a = k * PI.toFloat() / 4
                    rotate(a * 57.3f, c) { drawOval(col, c + Offset(r * 0.15f, -r * 0.2f), Size(r * 0.85f, r * 0.4f)) }
                }
                drawCircle(Color(0xFFFF9933), r * 0.3f, c)
            } },
            frame = { d, w, inset, t -> with(d) {
                frameLoop(w, inset, inset * 0.95f) { o, _ ->
                    drawCircle(t.accent, inset * 0.2f, o)
                    drawCircle(t.second, inset * 0.09f, o)
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(t.bg, r, c)
                for (k in 0 until 8) {
                    val a = k * 45f
                    rotate(a, c) { drawOval(t.second, c + Offset(-r * 0.17f, -r * 0.88f), Size(r * 0.34f, r * 0.62f)) }
                }
                for (k in 0 until 8) {
                    val a = k * 45f + 22.5f
                    rotate(a, c) { drawOval(t.accent, c + Offset(-r * 0.13f, -r * 0.66f), Size(r * 0.26f, r * 0.46f)) }
                }
                drawCircle(Color(0xFFFFD166), r * 0.26f, c)
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.04f))
            } },
        ),
        CultureTheme(
            "polinesia", "Cielo polinesio", "los navegantes de Polinesia",
            "Los navegantes polinesios cruzaron el océano Pacífico en canoas sin brújula, leyendo las estrellas. Su anzuelo de Māui es nuestro Escorpión y Matariki (las Pléyades) anuncia su año nuevo.",
            "El emblema une una canoa con vela de pinza de cangrejo y una rosa de estrellas para navegar. Sus estrellas son de brújula: cuatro puntas largas y cuatro cortas.",
            bg = Color(0xFF06303F), accent = Color(0xFF3FD0C9), star = Color(0xFFFFF1C1), second = Color(0xFFFF7F50),
            starShape = { d, c, r, col -> with(d) {
                polyStar(c, r * 0.62f, r * 0.2f, 4, col, rot = -PI.toFloat() / 4)
                polyStar(c, r, r * 0.2f, 4, col)
            } },
            frame = { d, w, inset, t -> with(d) {
                // Dientes de tiburón (niho manō), motivo de sus tatuajes y tallas.
                frameLoop(w, inset, inset * 0.7f) { o, horiz ->
                    val s = inset * 0.26f
                    val path = if (horiz) Path().apply { moveTo(o.x - s, o.y + s); lineTo(o.x, o.y - s); lineTo(o.x + s, o.y + s); close() }
                    else Path().apply { moveTo(o.x + s, o.y - s); lineTo(o.x - s, o.y); lineTo(o.x + s, o.y + s); close() }
                    drawPath(path, t.accent)
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(t.bg, r, c)
                for (k in 0 until 32) { // rosa de estrellas
                    val a = k * 2 * PI.toFloat() / 32
                    drawLine(t.accent.copy(alpha = if (k % 4 == 0) 0.9f else 0.35f), c + Offset(cos(a), sin(a)) * (r * 0.55f), c + Offset(cos(a), sin(a)) * (r * 0.95f), side * 0.008f)
                }
                // Olas
                for (k in 0 until 2) {
                    val y = side * (0.72f + k * 0.08f)
                    val p = Path(); p.moveTo(side * 0.15f, y)
                    var x = side * 0.15f
                    while (x <= side * 0.85f) { p.lineTo(x, y + sin((x / side) * 30f) * side * 0.015f); x += 2f }
                    drawPath(p, t.accent, style = Stroke(side * 0.015f))
                }
                // Canoa y vela de pinza de cangrejo
                drawPath(Path().apply { moveTo(side * 0.25f, side * 0.66f); quadraticBezierTo(side * 0.5f, side * 0.74f, side * 0.75f, side * 0.66f); close() }, Color(0xFF8B5A2B))
                drawPath(Path().apply {
                    moveTo(side * 0.5f, side * 0.66f); lineTo(side * 0.36f, side * 0.26f)
                    quadraticBezierTo(side * 0.52f, side * 0.4f, side * 0.64f, side * 0.3f); close()
                }, t.second)
                polyStar(Offset(side * 0.5f, side * 0.17f), r * 0.1f, r * 0.03f, 4, t.star)
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.04f))
            } },
        ),
        CultureTheme(
            "nordica", "Cielo nórdico", "los pueblos nórdicos (vikingos)",
            "Para los pueblos nórdicos, la Osa Mayor era el carro de Odín y el cinturón de Orión era la rueca de Frigg. Los navegantes vikingos usaban el cielo para cruzar el mar del Norte.",
            "El emblema es un barco vikingo con proa de dragón. Sus estrellas tienen seis brazos rectos, como si estuvieran talladas en madera o escarcha.",
            bg = Color(0xFF15202B), accent = Color(0xFF9FB8D0), star = Color(0xFFE8F4FF), second = Color(0xFFB23A48),
            starShape = { d, c, r, col -> with(d) {
                for (k in 0 until 6) {
                    val a = k * PI.toFloat() / 3 - PI.toFloat() / 2
                    val tip = c + Offset(cos(a), sin(a)) * r
                    drawLine(col, c, tip, r * 0.2f, StrokeCap.Round)
                    val mid = c + Offset(cos(a), sin(a)) * (r * 0.6f)
                    drawLine(col, mid, mid + Offset(cos(a + 0.8f), sin(a + 0.8f)) * (r * 0.28f), r * 0.12f, StrokeCap.Round)
                    drawLine(col, mid, mid + Offset(cos(a - 0.8f), sin(a - 0.8f)) * (r * 0.28f), r * 0.12f, StrokeCap.Round)
                }
                drawCircle(col, r * 0.18f, c)
            } },
            frame = { d, w, inset, t -> with(d) {
                // Chevrones, como los grabados en madera.
                frameLoop(w, inset, inset * 0.8f) { o, horiz ->
                    val s = inset * 0.24f
                    if (horiz) {
                        drawLine(t.accent, o + Offset(-s, -s / 2), o + Offset(0f, s / 2), inset * 0.09f, StrokeCap.Round)
                        drawLine(t.accent, o + Offset(0f, s / 2), o + Offset(s, -s / 2), inset * 0.09f, StrokeCap.Round)
                    } else {
                        drawLine(t.accent, o + Offset(-s / 2, -s), o + Offset(s / 2, 0f), inset * 0.09f, StrokeCap.Round)
                        drawLine(t.accent, o + Offset(s / 2, 0f), o + Offset(-s / 2, s), inset * 0.09f, StrokeCap.Round)
                    }
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(t.bg, r, c)
                for (k in 0 until 24) drawCircle(t.accent.copy(alpha = 0.6f), side * 0.012f, c + Offset(cos(k * 0.2618f), sin(k * 0.2618f)) * (r * 0.88f))
                // Vela a rayas
                drawLine(Color(0xFF6B4F35), Offset(side * 0.5f, side * 0.2f), Offset(side * 0.5f, side * 0.64f), side * 0.025f)
                for (k in 0 until 4) drawRect(if (k % 2 == 0) t.second else Color(0xFFEDE6D6), Offset(side * 0.34f + k * side * 0.08f, side * 0.24f), Size(side * 0.08f, side * 0.3f))
                // Casco con proa y popa en espiral
                drawPath(Path().apply {
                    moveTo(side * 0.18f, side * 0.56f); quadraticBezierTo(side * 0.5f, side * 0.82f, side * 0.82f, side * 0.56f)
                    lineTo(side * 0.74f, side * 0.62f); quadraticBezierTo(side * 0.5f, side * 0.72f, side * 0.26f, side * 0.62f); close()
                }, Color(0xFF8B5E3C))
                drawCircle(Color(0xFF8B5E3C), side * 0.035f, Offset(side * 0.18f, side * 0.5f), style = Stroke(side * 0.02f))
                drawCircle(Color(0xFF8B5E3C), side * 0.035f, Offset(side * 0.82f, side * 0.5f), style = Stroke(side * 0.02f))
                for (k in 0 until 5) drawCircle(Color(0xFFD4AF37), side * 0.018f, Offset(side * (0.32f + k * 0.09f), side * 0.6f))
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.04f))
            } },
        ),
        CultureTheme(
            "inca", "Cielo inca", "los incas y los pueblos de los Andes",
            "Desde Cusco, los incas leían el cielo para sembrar y para viajar. Veían figuras en las estrellas y también en las manchas oscuras de la Vía Láctea, el gran río del cielo, donde camina una llama.",
            "El emblema es la chakana, la cruz escalonada de los Andes, sobre el sol. Sus estrellas tienen la misma forma.",
            bg = Color(0xFF2B1B0C), accent = Color(0xFFF2B632), star = Color(0xFFFFEDB8), second = Color(0xFFD8344A),
            starShape = { d, c, r, col -> with(d) { chakana(c, r * 0.98f, col); drawCircle(Color(0xFFD8344A), r * 0.22f, c) } },
            frame = { d, w, inset, t -> with(d) {
                // Cuadros escalonados, como los tocapus de los tejidos.
                var k = 0
                frameLoop(w, inset, inset * 1.0f) { o, _ ->
                    val s = inset * 0.3f
                    if ((k++ / 2) % 2 == 0) { square(o, s, t.accent, 0f); square(o, s * 0.45f, t.second, 0f) } else { square(o, s, t.second, 45f); square(o, s * 0.4f, t.accent, 45f) }
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2
                drawCircle(Color(0xFF17304A), r, c)
                for (k in 0 until 16) { val a = k * 2 * PI.toFloat() / 16; drawLine(t.accent, c + Offset(cos(a), sin(a)) * (r * 0.66f), c + Offset(cos(a), sin(a)) * (r * (if (k % 2 == 0) 0.9f else 0.8f)), side * 0.03f, StrokeCap.Round) }
                drawCircle(t.accent, r * 0.68f, c)
                chakana(c, r * 0.6f, t.second); chakana(c, r * 0.45f, Color(0xFFFFEDB8)); drawCircle(Color(0xFF17304A), r * 0.13f, c)
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.05f))
            } },
        ),
        CultureTheme(
            "china", "Cielo chino", "los astrónomos de la antigua China",
            "Los astrónomos chinos observaron el cielo durante más de dos mil años. Lo dividieron en cuatro animales guardianes y 28 mansiones por donde pasa la Luna, y contaron en él una historia de amor: la tejedora y el pastor.",
            "El emblema es una esfera armilar, el instrumento de anillos con que medían el cielo. Sus estrellas son círculos, como en los antiguos mapas chinos.",
            bg = Color(0xFF2C0B14), accent = Color(0xFFE8594A), star = Color(0xFFFFDC8C), second = Color(0xFF5FB894),
            starShape = { d, c, r, col -> with(d) { drawCircle(col, r * 0.86f, c); drawCircle(Color(0xFF2C0B14), r * 0.58f, c); drawCircle(col, r * 0.40f, c) } },
            frame = { d, w, inset, t -> with(d) {
                // Greca de meandros (huiwen), como en bronces y porcelanas.
                val s = inset * 0.3f; val lw = inset * 0.09f
                frameLoop(w, inset, inset * 1.0f) { o, _ ->
                    drawPath(Path().apply { moveTo(o.x + s, o.y + s); lineTo(o.x - s, o.y + s); lineTo(o.x - s, o.y - s); lineTo(o.x + s, o.y - s); lineTo(o.x + s, o.y + s * 0.35f); lineTo(o.x - s * 0.3f, o.y + s * 0.35f); lineTo(o.x - s * 0.3f, o.y - s * 0.3f) }, t.star.copy(alpha = 0.85f), style = Stroke(lw))
                }
            } },
            emblem = { d, side, t -> with(d) {
                val c = Offset(side / 2, side / 2); val r = side / 2; val o = Offset(side / 2, side * 0.44f); val q = side * 0.27f
                drawCircle(t.bg, r, c); drawCircle(t.accent.copy(alpha = 0.18f), r * 0.95f, c)
                // Pie con nubes
                drawLine(t.accent, o + Offset(0f, q), Offset(side / 2, side * 0.84f), side * 0.045f)
                for (k in -1..1) drawCircle(t.accent, side * (0.07f - 0.012f * k * k), Offset(side * (0.5f + k * 0.11f), side * 0.85f))
                // Anillos
                drawCircle(t.star, q, o, style = Stroke(side * 0.03f))
                for ((a, ry) in listOf(0f to 0.32f, 62f to 0.36f, -58f to 0.30f)) rotate(a, o) { drawOval(if (a == 0f) t.second else t.star, o - Offset(q, q * ry), Size(2 * q, 2 * q * ry), style = Stroke(side * 0.02f)) }
                drawCircle(t.accent, side * 0.045f, o); drawCircle(t.star, side * 0.02f, o)
                for ((x, y) in listOf(0.18f to 0.3f, 0.84f to 0.28f, 0.2f to 0.62f, 0.82f to 0.6f)) { drawCircle(t.star, side * 0.022f, Offset(side * x, side * y)); drawCircle(t.bg, side * 0.01f, Offset(side * x, side * y)) }
                drawCircle(t.accent, r * 0.97f, c, style = Stroke(r * 0.05f))
            } },
        ),
    )

    fun byId(id: String?): CultureTheme? = all.firstOrNull { it.id == id }
}

