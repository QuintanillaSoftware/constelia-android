package com.tuestudio.constelia.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.R
import com.tuestudio.constelia.core.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Las redes del estudio (v1.6.0). Un solo lugar para los enlaces: si cambia una cuenta, se cambia aquí.
 * En Constelia cada red es una estrella de una constelación pequeña: «la Constelación QS».
 */
object Social {
    data class Red(val name: String, val user: String, val url: String, val icon: Int, val tint: Color, val x: Float, val y: Float)

    val REDES = listOf(
        Red("TikTok", "@quintanilla.softw", "https://www.tiktok.com/@quintanilla.softw", R.drawable.ic_red_tiktok, Color(0xFF25F4EE), 0.10f, 0.20f),
        Red("Instagram", "@quintanillasoftware", "https://www.instagram.com/quintanillasoftware/", R.drawable.ic_red_instagram, Color(0xFFFF4F8B), 0.30f, 0.66f),
        // v1.10.0: la página web del estudio, en el centro de la constelación.
        Red("Página web", "quintanillasoftware.github.io", Studio.WEB, R.drawable.ic_red_web, Color(0xFFD1F53A), 0.50f, 0.20f),
        Red("Facebook", "Quintanilla Software", "https://www.facebook.com/profile.php?id=61597620839382", R.drawable.ic_red_facebook, Color(0xFF4D8BFF), 0.70f, 0.66f),
        Red("YouTube", "@QuintanillaSoftware", "https://www.youtube.com/@QuintanillaSoftware", R.drawable.ic_red_youtube, Color(0xFFFF4B4B), 0.90f, 0.20f),
    )
}

/**
 * «Síguenos entre las estrellas»: la web y las cuatro redes, unidas por líneas doradas, cada una
 * con su icono. Titilan; al tocar una, se enciende con un destello y se abre la red.
 */
@Composable
fun SocialConstellation(modifier: Modifier = Modifier, showTitle: Boolean = true) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clock = rememberSpaceClock(5200)
    val reduce = LocalCosmos.current.reduce
    val flares = remember { Social.REDES.map { Animatable(0f) } }
    val icons: List<Painter> = Social.REDES.map { painterResource(it.icon) }
    val h = 168.dp
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (showTitle) {
            Text(tr("SÍGUENOS ENTRE LAS ESTRELLAS"), fontFamily = Cinzel, letterSpacing = 2.sp, fontSize = 15.sp, color = Night.Gold, textAlign = TextAlign.Center)
            Text(tr("Nuestra web y nuestras redes forman una constelación. Toca una estrella para abrirla."), color = Night.Mist, fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(h)) {
            Canvas(Modifier.fillMaxSize()) {
                val t = clock.value
                val pts = Social.REDES.map { Offset(it.x * size.width, it.y * (size.height - 26.dp.toPx())) }
                val r = 21.dp.toPx()
                // Las líneas de la constelación (de borde a borde de cada estrella).
                for (i in 0 until pts.size - 1) {
                    val a = pts[i]; val b = pts[i + 1]
                    val d = (b - a); val len = d.getDistance(); val u = d / len
                    drawLine(
                        Night.Line.copy(alpha = 0.55f + 0.35f * maxOf(flares[i].value, flares[i + 1].value)),
                        a + u * (r + 4f), b - u * (r + 4f), 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), if (reduce) 0f else -t * 12f),
                    )
                }
                Social.REDES.forEachIndexed { i, red ->
                    val c = pts[i]
                    val f = flares[i].value
                    val tw = if (reduce) 0.5f else 0.5f + 0.5f * sin(t * 2f + i * 1.7f)
                    // Halo con el color de la red y el oro de las estrellas.
                    drawCircle(Brush.radialGradient(listOf(red.tint.copy(alpha = 0.35f + 0.25f * tw + 0.4f * f), Color.Transparent), c, r * (2.1f + f * 1.6f)), r * (2.1f + f * 1.6f), c)
                    // Rayos del destello al tocarla.
                    if (f > 0.01f) for (k in 0 until 8) {
                        val a = k * PI.toFloat() / 4f + 0.3f
                        val rr = r * (1.2f + 1.8f * (1f - f))
                        drawLine(Night.Gold.copy(alpha = f), c + Offset(cos(a), sin(a)) * (r + 2f), c + Offset(cos(a), sin(a)) * (r + rr), 2.dp.toPx())
                    }
                    drawCircle(Night.BgBottom, r, c)
                    drawCircle(Night.Gold.copy(alpha = 0.65f + 0.35f * tw), r, c, style = Stroke(1.6.dp.toPx()))
                    val s = r * 1.0f
                    translate(c.x - s / 2, c.y - s / 2) { with(icons[i]) { draw(Size(s, s), colorFilter = ColorFilter.tint(Night.Text)) } }
                }
            }
            // Zonas táctiles (y lo que lee TalkBack), una por estrella, con su nombre debajo.
            Social.REDES.forEachIndexed { i, red ->
                val cx = maxWidth * red.x
                val cy = (h - 26.dp) * red.y
                val open: () -> Unit = {
                    scope.launch { flares[i].snapTo(1f); flares[i].animateTo(0f, tween(if (reduce) 300 else 900)) }
                    scope.launch {
                        delay(420)
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(red.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
                // Con cinco estrellas, cada zona táctil ocupa su quinto del ancho (sin pisarse).
                val zone = (maxWidth * 0.2f).coerceAtMost(96.dp)
                Column(
                    Modifier.offset(x = cx - zone / 2, y = cy - 26.dp).size(zone, 78.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${tr(red.name)}: ${red.user}"; role = Role.Button
                            onClick { open(); true }
                        }
                        // v1.8.2: toque "a prueba de listas": se escucha antes que la lista
                        // (pase inicial) y cuenta aunque ella se quede con el toque; solo se
                        // descarta si el dedo se movió (entonces era un desplazamiento).
                        .reliableTap(open),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(52.dp))
                    Text(tr(red.name), color = Night.Text, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Visible)
                }
            }
        }
    }
}
