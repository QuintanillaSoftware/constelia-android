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

/**
 * Acerca de (ordenada en la v1.10.0): el juego, cuatro accesos, el estudio y sus redes, cada
 * cosa en su recuadro. Los textos largos (privacidad y créditos) viven en su propia pantalla.
 */
@Composable
fun AboutScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val ctx = LocalContext.current
    val clock = rememberSpaceClock(2400)
    // El logotipo QS se añade al compilar (no vive en el repositorio público).
    // Si no está, se muestra la firma en texto con la tipografía de la marca.
    val logoId = remember { ctx.resources.getIdentifier("qs_logo", "drawable", ctx.packageName) }
    fun open(url: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }

    PanelScreen(tr("ACERCA DE"), { vm.goHome() }) {
        // --- El juego
        Panel(align = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(64.dp)) {
                glowingStar(Offset(size.width / 2, size.height / 2), size.width * 0.22f, clock.value, 0.6f)
            }
            Text("CONSTELIA", fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, color = Night.Gold)
            Text(tr("Versión {0} · compilación {1}", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), color = Night.Mist, fontSize = 14.sp)
            PanelDivider()
            JustifiedText(tr("Un puzle de lógica: coloca una estrella por fila, columna y zona, sin que se toquen, y enciende las 88 constelaciones del cielo y los cielos de 9 culturas antiguas."))
        }

        // --- Accesos directos
        TileGrid(listOf(
            HomeTile("🌐", tr("Página web"), tr("Conoce el estudio")) { open(Studio.WEB) },
            HomeTile("✉️", tr("Soporte"), tr("Escríbenos")) { open("mailto:${Studio.EMAIL}?subject=Constelia%20${BuildConfig.VERSION_NAME}") },
            HomeTile("🔒", tr("Tu privacidad"), tr("Qué datos se usan")) { vm.screen = Screen.PRIVACY },
            HomeTile("📜", tr("Créditos"), tr("Arte y licencias")) { vm.screen = Screen.CREDITS },
        ))

        // --- La marca del estudio, con su paleta y tipografía (fondo grafito, acento lima)
        Column(
            Modifier.fillMaxWidth().background(Studio.GrafitoNucleo, RoundedCornerShape(18.dp))
                .border(1.dp, Studio.AzulPulso.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(tr("UN JUEGO DE"), fontFamily = Inter, color = Studio.BlancoNiebla.copy(alpha = 0.7f), fontSize = 12.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(10.dp))
            if (logoId != 0) {
                Image(
                    painterResource(logoId), contentDescription = tr("Quintanilla Software (QS)"),
                    contentScale = ContentScale.Fit, modifier = Modifier.widthIn(min = 220.dp, max = 260.dp).fillMaxWidth(),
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
            Spacer(Modifier.height(12.dp))
            Box(Modifier.width(36.dp).height(3.dp).background(Studio.LimaVector))
            Spacer(Modifier.height(8.dp))
            Text(Studio.TAGLINE, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Studio.LimaVector)
            Text("${Studio.LINE}. ${Studio.COUNTRY}.", fontFamily = Inter, fontSize = 14.sp, lineHeight = 20.sp, color = Studio.BlancoNiebla,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }

        // --- La web y las redes del estudio
        Panel { SocialConstellation(Modifier.fillMaxWidth()) }

        Text(tr("© {0} {1}. Todos los derechos reservados.", Studio.YEAR, Studio.NAME), color = Night.Mist, fontSize = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** Créditos y licencias (v1.10.0: pantalla propia, un recuadro por tema). */
@Composable
fun CreditsScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.ABOUT }
    PanelScreen(tr("CRÉDITOS"), { vm.screen = Screen.ABOUT }) {
        Credit("🎵", tr("Música, sonidos, animaciones e ilustraciones"), tr("Creados para Constelia por {0} (síntesis y dibujo con código).", Studio.NAME))
        Credit("✨", tr("Figuras de constelaciones y datos de estrellas"), tr("d3-celestial © Olaf Frohn, licencia BSD-3."))
        Credit("🏛", tr("Historias de las constelaciones"), tr("Textos propios basados en la mitología y la astronomía cultural de cada pueblo."))
        Credit("🔤", tr("Tipografías"), tr("Cinzel, Lexend e Inter, licencia SIL Open Font License 1.1."))
        Credit("📺", tr("Anuncios"), tr("Google Mobile Ads (AdMob) y Google UMP para el consentimiento."))
    }
}

@Composable
private fun Credit(icon: String, what: String, who: String) {
    Panel {
        Row {
            Text(icon, fontSize = 20.sp, modifier = Modifier.width(34.dp))
            Column(Modifier.weight(1f)) {
                Text(what, color = Night.Gold, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                JustifiedText(who, size = 15)
            }
        }
    }
}

/** Política de privacidad completa dentro del juego (Google Play pide que esté en la app y en una página pública). */
@Composable
fun PrivacyScreen(vm: GameViewModel) {
    val ctx = LocalContext.current
    BackHandler { vm.screen = Screen.ABOUT }
    PanelScreen(tr("PRIVACIDAD"), { vm.screen = Screen.ABOUT }) {
        // Lo esencial primero; la política completa, sección por sección, debajo.
        Panel(tr("LO ESENCIAL")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                JustifiedText(tr("Constelia no tiene cuentas ni servidores: tu nombre, tus cielos, rachas y récords se guardan solo en tu teléfono."))
                JustifiedText(tr("Los anuncios los sirve Google AdMob, que puede usar el identificador de publicidad del teléfono según tu consentimiento. Puedes cambiarlo en Ajustes → Opciones de privacidad."))
                JustifiedText(tr("Para mejorar el juego usamos Google Firebase: estadísticas de juego anónimas (cielos, tiempos, pistas) e informes de cierres inesperados."))
            }
            PanelDivider()
            IconLine("🌐", tr("Ver la política en la web"), Night.Gold) {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Studio.PRIVACY_URL))) }
            }
        }
        Column(Modifier.padding(top = 8.dp)) {
            Text(tr("Política de privacidad"), fontFamily = Cinzel, fontSize = 22.sp, color = Night.Gold)
            Text(tr("Última actualización: {0}", tr(PrivacyText.UPDATED)), color = Night.Mist, fontSize = 14.sp)
        }
        for ((title, paras) in PrivacyText.sections) Panel(tr(title).uppercase()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { paras.forEach { JustifiedText(tr(it), size = 15) } }
        }
    }
}
