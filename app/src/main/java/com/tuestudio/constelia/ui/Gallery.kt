package com.tuestudio.constelia.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.core.Cell
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.GameSession
import com.tuestudio.constelia.core.Generator
import kotlinx.coroutines.delay
import java.io.File

/**
 * Solo pruebas (versión debug, enlace constelia://cielo?galeria=1): exporta a PNG
 * todo el arte del juego, que se dibuja con código (estrellas, culturas, tableros,
 * fondos y constelaciones). Lo usa la compilación automática para armar el
 * paquete de imágenes del proyecto.
 */
private class GalleryItem(val path: String, val wDp: Int, val hDp: Int, val content: @Composable () -> Unit)

private fun slug(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
    .replace(Regex("\\p{M}"), "").lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

private fun sample(n: Int, d: Difficulty, seed: Int, stars: Int, xs: Boolean = false, wrong: Boolean = false): GameSession {
    val p = Generator.generate(n, d, seed)
    val s = GameSession(p)
    for (r in 0 until stars) s.cells[r * n + p.solution[r]] = Cell.STAR
    if (wrong && stars < n) s.cells[stars * n + (p.solution[stars] + 2) % n] = Cell.STAR
    if (xs) for (r in 0 until stars) for (c in 0 until n) if (s.cells[r * n + c] == 0) s.cells[r * n + c] = Cell.X
    return s
}

@Composable
private fun BoardImage(make: () -> GameSession, theme: CultureTheme? = null) {
    val s = remember { make() }
    Box(Modifier.fillMaxSize().background(Night.background).padding(8.dp)) {
        Board(s, 1, -1, false, emptyList(), -1, -1, { _, _ -> }, {}, {}, {}, theme = theme)
    }
}

private fun items(): List<GalleryItem> {
    val l = ArrayList<GalleryItem>()
    fun add(path: String, w: Int, h: Int, c: @Composable () -> Unit) { l += GalleryItem(path, w, h, c) }
    fun star(path: String, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) = add(path, 128, 128) { Canvas(Modifier.fillMaxSize(), onDraw = draw) }
    star("estrellas/estrella-dorada.png") { drawStar(center, size.width * 0.3f, Night.Gold) }
    star("estrellas/estrella-error-roja.png") { drawStar(center, size.width * 0.3f, Night.Alert) }
    star("estrellas/estrella-tenue.png") { drawStar(center, size.width * 0.3f, Night.Mist.copy(alpha = 0.6f), glow = false) }
    star("estrellas/estrella-brillante-constelacion.png") { glowingStar(center, size.width * 0.16f, 1f, 0.6f) }
    add("estrellas/estrella-logo-constelia.png", 256, 256) { Canvas(Modifier.fillMaxSize()) { glowingStar(center, size.width * 0.2f, 0.8f, 0.7f) } }
    for (c in Cultures.all) {
        star("culturas/${c.id}/estrella-${c.id}.png") { c.drawStar(this, center, size.width * 0.32f, c.star) }
        add("culturas/${c.id}/emblema-${c.id}.png", 256, 256) { Canvas(Modifier.fillMaxSize()) { c.drawEmblem(this, size.width) } }
        add("culturas/${c.id}/tablero-${c.id}.png", 360, 360) { BoardImage({ sample(7, Difficulty.MEDIO, (c.id.hashCode() and 0xFFFF) + 1, 4, xs = true) }, c) }
    }
    for (n in 5..10) add("tableros/tablero-${n}x$n.png", 360, 360) { BoardImage({ sample(n, Difficulty.MEDIO, 100 + n, 0) }) }
    add("tableros/tablero-7x7-en-juego.png", 360, 360) { BoardImage({ sample(7, Difficulty.MEDIO, 77, 3, xs = true) }) }
    add("tableros/tablero-7x7-con-error.png", 360, 360) { BoardImage({ sample(7, Difficulty.MEDIO, 77, 3, wrong = true) }) }
    add("tableros/tablero-8x8-resuelto.png", 360, 360) { BoardImage({ sample(8, Difficulty.DIFICIL, 88, 8, xs = true) }) }
    add("fondos/cielo-vivo-portada.png", 360, 780) { LivingSky() }
    add("fondos/cielo-vivo-sereno.png", 360, 780) { LivingSky(calm = true) }
    add("fondos/espacio.png", 360, 780) { SpaceBackground() }
    add("fondos/degradado-noche.png", 360, 780) { Box(Modifier.fillMaxSize().background(Night.background)) }
    for (k in Constellations.all + Constellations.cultural.values.flatten()) {
        val dir = if (k.culture == null) "constelaciones/oficiales" else "constelaciones/culturas/${k.culture}"
        add("$dir/${slug(k.key)}-${slug(k.name)}.png", 320, 380) {
            Column(Modifier.fillMaxSize().background(Night.background).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(k.name, fontFamily = Cinzel, fontSize = 22.sp, color = Night.Gold, maxLines = 1)
                Text(k.popular, fontSize = 12.sp, color = Night.Mist, maxLines = 2)
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    val th = Cultures.byId(k.culture)
                    if (th == null) drawConstellation(k, Offset.Zero, size.width, 1f, pulse = 0.45f)
                    else {
                        val pts = k.points.map { (x, y) -> Offset(x * size.width, y * size.width) }
                        k.lines.forEach { (a, b) -> drawLine(th.accent, pts[a], pts[b], 2f * density) }
                        pts.forEach { th.drawStar(this, it, size.width * 0.03f, th.star) }
                    }
                }
            }
        }
    }
    add("marca/constelia-nombre.png", 420, 120) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("CONSTELIA", fontFamily = Cinzel, fontSize = 48.sp, color = Night.Gold)
            Text("Puzle de estrellas", fontSize = 18.sp, color = Night.Text, letterSpacing = 3.sp)
        }
    }
    add("marca/paleta-de-zonas.png", 500, 60) {
        Row(Modifier.fillMaxSize()) { Night.regionColors.forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) } }
    }
    return l
}

@Composable
fun GalleryExport(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val list = remember { items() }
    var index by remember { mutableIntStateOf(0) }
    val root = remember { File(ctx.filesDir, "galeria").apply { deleteRecursively(); mkdirs() } }
    if (index >= list.size) { LaunchedEffect(Unit) { File(root, "LISTO").writeText("${list.size}"); onDone() }; return }
    val item = list[index]
    val layer = rememberGraphicsLayer()
    // Densidad 2: cada imagen sale al doble de su tamaño en dp (nítida en pantallas modernas).
    CompositionLocalProvider(LocalDensity provides Density(2f, 1f)) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black), contentAlignment = Alignment.TopStart) {
            Box(
                Modifier.wrapContentSize(unbounded = true, align = Alignment.TopStart).requiredSize(item.wDp.dp, item.hDp.dp)
                    .drawWithContent { layer.record { this@drawWithContent.drawContent() }; drawLayer(layer) },
            ) { key(index) { item.content() } }
        }
    }
    LaunchedEffect(index) {
        delay(if (item.path.startsWith("fondos")) 1500 else 250)
        runCatching {
            val bmp = layer.toImageBitmap().asAndroidBitmap()
            val f = File(root, item.path); f.parentFile?.mkdirs()
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        index++
    }
}
