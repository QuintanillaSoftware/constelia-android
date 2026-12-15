package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.BuildConfig
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.Screen

/**
 * Identidad comercial (Manual de marca QS v1.1). Un solo lugar para los datos
 * del estudio: si cambia algo (correo, web), se cambia aquí.
 */
object Studio {
    const val NAME = "Quintanilla Software"
    const val SHORT = "QS"
    const val TAGLINE = "Ideas que cobran vida."
    const val LINE = "Estudio independiente de videojuegos, tecnología y soluciones informáticas"
    const val COUNTRY = "El Salvador"
    const val FOUNDER = "Aldo Moisés Quintanilla Quintanilla"
    const val YEAR = "2026"
    /**
     * Datos reales (8-dic-2026). Si cambian, cámbialos aquí y en tools/privacy.py.
     * La web oficial es el sitio de GitHub Pages del estudio (repositorio
     * QuintanillaSoftware/quintanillasoftware.github.io), que también aloja app-ads.txt.
     */
    const val EMAIL = "quintanillasoftware@gmail.com"
    const val WEB = "https://quintanillasoftware.github.io"
    const val PRIVACY_URL = "https://quintanillasoftware.github.io/constelia/privacidad.html"

    // Paleta funcional QS (manual v1.1, sección 05)
    val AzulPulso = Color(0xFF3458F5)
    val LimaVector = Color(0xFFD1F53A)
    val GrafitoNucleo = Color(0xFF101827)
    val BlancoNiebla = Color(0xFFF4F7FC)
}

@Composable
fun AboutScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val ctx = LocalContext.current
    val clock = rememberSpaceClock(2400)
    // El logotipo QS se añade al compilar (no vive en el repositorio público).
    // Si no está, se muestra la firma en texto con la tipografía de la marca.
    val logoId = remember { ctx.resources.getIdentifier("qs_logo", "drawable", ctx.packageName) }
    fun open(url: String) = runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Text(tr("ACERCA DE"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Text)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // --- El juego
            Canvas(Modifier.size(96.dp)) {
                glowingStar(Offset(size.width / 2, size.height / 2), size.width * 0.22f, clock.value, 0.6f)
            }
            Text("CONSTELIA", fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = Night.Gold)
            Text(tr("Puzle de estrellas"), color = Night.Text, fontSize = 18.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            Text(tr("Versión {0} · compilación {1}", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), color = Night.Mist, fontSize = 15.sp)
            Text(
                tr("Un puzle de lógica: coloca una estrella por fila, columna y zona, sin que se toquen, y enciende las 88 constelaciones del cielo y los cielos de 6 culturas antiguas."),
                color = Night.Text, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
            )

            Spacer(Modifier.height(22.dp))
            Text(tr("UN JUEGO DE"), color = Night.Mist, fontSize = 13.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))

            // --- La marca del estudio, con su paleta y tipografía (fondo grafito, acento lima)
            Column(
                Modifier.fillMaxWidth().background(Studio.GrafitoNucleo, RoundedCornerShape(16.dp))
                    .border(1.dp, Studio.AzulPulso.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (logoId != 0) {
                    Image(
                        painterResource(logoId), contentDescription = tr("Quintanilla Software (QS)"),
                        contentScale = ContentScale.Fit, modifier = Modifier.widthIn(min = 220.dp, max = 300.dp).fillMaxWidth(),
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Q", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 40.sp, color = Studio.LimaVector)
                        Text("S", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 40.sp, color = Studio.BlancoNiebla)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Quintanilla", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Studio.BlancoNiebla)
                            Text("SOFTWARE", fontFamily = Inter, fontSize = 13.sp, letterSpacing = 4.sp, color = Studio.BlancoNiebla)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.width(36.dp).height(3.dp).background(Studio.LimaVector))
                Spacer(Modifier.height(10.dp))
                Text(Studio.TAGLINE, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Studio.LimaVector)
                Text("${Studio.LINE}.", fontFamily = Inter, fontSize = 15.sp, color = Studio.BlancoNiebla,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                Text(Studio.COUNTRY, fontFamily = Inter, fontSize = 15.sp, color = Studio.BlancoNiebla.copy(alpha = 0.75f))
                Spacer(Modifier.height(12.dp))
                Text(tr("Diseño y desarrollo"), fontFamily = Inter, fontSize = 13.sp, letterSpacing = 1.sp, color = Studio.BlancoNiebla.copy(alpha = 0.7f))
                Text(Studio.FOUNDER, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Studio.BlancoNiebla, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(tr("Soporte"), fontFamily = Inter, fontSize = 13.sp, letterSpacing = 1.sp, color = Studio.BlancoNiebla.copy(alpha = 0.7f))
                if (Studio.EMAIL.isNotBlank()) TextButton(onClick = { open("mailto:${Studio.EMAIL}?subject=Constelia%20${BuildConfig.VERSION_NAME}") }) { Text(Studio.EMAIL, fontFamily = Inter, fontSize = 14.sp, maxLines = 1, color = Studio.LimaVector) }
                Text(tr("Sitio web"), fontFamily = Inter, fontSize = 13.sp, letterSpacing = 1.sp, color = Studio.BlancoNiebla.copy(alpha = 0.7f))
                if (Studio.WEB.isNotBlank()) TextButton(onClick = { open(Studio.WEB) }) { Text(Studio.WEB.removePrefix("https://"), fontFamily = Inter, fontSize = 14.sp, maxLines = 1, color = Studio.LimaVector) }
            }

            // --- Redes del estudio (v1.6.0)
            Spacer(Modifier.height(20.dp))
            SocialConstellation(Modifier.fillMaxWidth())

            // --- Privacidad
            Section(tr("TU PRIVACIDAD"))
            Para(tr("Constelia no tiene cuentas ni servidores: tu nombre, tus cielos, rachas y récords se guardan solo en tu teléfono."))
            Para(tr("Los anuncios los sirve Google AdMob, que puede usar el identificador de publicidad del teléfono según tu consentimiento. Puedes cambiarlo en Ajustes → Opciones de privacidad."))
            Para(tr("Para mejorar el juego usamos Google Firebase: estadísticas de juego anónimas (cielos, tiempos, pistas) e informes de cierres inesperados."))
            TextButton(onClick = { vm.screen = Screen.PRIVACY }, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Leer la política de privacidad completa ›"), color = Night.Gold) }
            TextButton(onClick = { open(Studio.PRIVACY_URL) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Ver la política en la web ›"), color = Night.Gold) }

            // --- Créditos
            Section(tr("CRÉDITOS Y LICENCIAS"))
            Credit(tr("Música, sonidos, animaciones e ilustraciones"), tr("Creados para Constelia por {0} (síntesis y dibujo con código).", Studio.NAME))
            Credit(tr("Figuras de constelaciones y datos de estrellas"), tr("d3-celestial © Olaf Frohn, licencia BSD-3."))
            Credit(tr("Tipografías"), tr("Cinzel, Lexend e Inter, licencia SIL Open Font License 1.1."))
            Credit(tr("Historias de las constelaciones"), tr("Textos propios basados en la mitología y la astronomía cultural de cada pueblo."))
            Credit(tr("Anuncios"), tr("Google Mobile Ads (AdMob) y Google UMP para el consentimiento."))

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Night.Surface)
            Spacer(Modifier.height(10.dp))
            Text(tr("© {0} {1}. Todos los derechos reservados.", Studio.YEAR, Studio.NAME), color = Night.Mist, fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(22.dp))
    Text(title, fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun Para(text: String) {
    Text(text, color = Night.Text, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp))
}

@Composable
private fun Credit(what: String, who: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(what, color = Night.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(who, color = Night.Mist, fontSize = 15.sp)
    }
}

/** Política de privacidad completa dentro del juego (Google Play pide que esté en la app y en una página pública). */
@Composable
fun PrivacyScreen(vm: GameViewModel) {
    val ctx = LocalContext.current
    BackHandler { vm.screen = Screen.ABOUT }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { vm.screen = Screen.ABOUT }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Text(tr("PRIVACIDAD"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Text)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(tr("Política de privacidad"), fontFamily = Cinzel, fontSize = 24.sp, color = Night.Gold)
            Text(tr("Constelia: Puzle de estrellas · {0}", Studio.NAME), color = Night.Mist, fontSize = 15.sp)
            Text(tr("Última actualización: {0}", tr(PrivacyText.UPDATED)), color = Night.Mist, fontSize = 15.sp)
            for ((title, paras) in PrivacyText.sections) {
                Section(tr(title).uppercase())
                paras.forEach { Para(tr(it)) }
            }
            Spacer(Modifier.height(14.dp))
            Text(tr("También en la web:"), color = Night.Mist, fontSize = 14.sp)
            TextButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Studio.PRIVACY_URL))) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(Studio.PRIVACY_URL.removePrefix("https://"), color = Night.Gold, fontSize = 14.sp)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
