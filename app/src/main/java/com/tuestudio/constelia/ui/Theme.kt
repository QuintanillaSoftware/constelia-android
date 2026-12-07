package com.tuestudio.constelia.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.R
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Paleta del tema Noche (sección 7.2). */
object Night {
    val BgTop = Color(0xFF1B2452)
    val BgBottom = Color(0xFF0B1026)
    val Gold = Color(0xFFF2C14E)
    val Line = Color(0xFFE9C46A)
    val Text = Color(0xFFF3EEDF)
    val Mist = Color(0xFFC9D0F0) // v0.5.1: más claro, se lee mejor sobre el fondo oscuro
    val Alert = Color(0xFFFF7A59)
    val Surface = Color(0xFF1F2747)

    val background = Brush.verticalGradient(listOf(BgTop, BgBottom))

    /**
     * 10 colores de región bien distintos entre sí (v0.5.0). Sin amarillo
     * (es el color de las estrellas) y sin coral (es el color del error).
     * El orden importa poco: [com.tuestudio.constelia.core.RegionPalette]
     * reparte los colores para que zonas vecinas queden con tonos lejanos.
     */
    val regionColors = listOf(
        Color(0xFF2F6BFF), // 0 azul
        Color(0xFFFF8A00), // 1 naranja
        Color(0xFF22C55E), // 2 verde
        Color(0xFFD946EF), // 3 magenta
        Color(0xFF06C7DB), // 4 cian
        Color(0xFFA3E635), // 5 lima
        Color(0xFF7C3AED), // 6 violeta
        Color(0xFFB0BCCB), // 7 plata
        Color(0xFFB7791F), // 8 café
        Color(0xFFBE123C), // 9 vino
    )

    /** Tono (0..360) de cada color, para que vecinos queden con tonos lejanos. Plata = sin tono. */
    val regionHues = floatArrayOf(224f, 32f, 142f, 292f, 187f, 83f, 262f, -1f, 36f, 345f)
}

/** Títulos: Cinzel, letras clásicas grabadas como en los mapas antiguos del cielo. */
val Cinzel = FontFamily(
    Font(R.font.cinzel_600, FontWeight.Normal),
    Font(R.font.cinzel_600, FontWeight.Medium),
    Font(R.font.cinzel_600, FontWeight.SemiBold),
    Font(R.font.cinzel_700, FontWeight.Bold),
)

/** Marca del estudio (manual QS v1.1): Inter, solo en la ficha de Quintanilla Software. */
val Inter = FontFamily(
    Font(R.font.inter_500, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_700, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
)

/** Textos: Lexend, diseñada para leerse con facilidad (también con baja visión). */
val Lexend = FontFamily(
    Font(R.font.lexend_400, FontWeight.Normal),
    Font(R.font.lexend_500, FontWeight.Medium),
    Font(R.font.lexend_600, FontWeight.SemiBold),
    Font(R.font.lexend_600, FontWeight.Bold),
)

/** Tamaños base más grandes (v0.5.1) con Lexend en todos los textos. */
private val ConsteliaTypography = Typography().let { t ->
    fun TextStyle.l(size: Int, line: Int) = copy(fontFamily = Lexend, fontSize = size.sp, lineHeight = line.sp)
    t.copy(
        bodyLarge = t.bodyLarge.l(18, 25), bodyMedium = t.bodyMedium.l(17, 23), bodySmall = t.bodySmall.l(15, 20),
        labelLarge = t.labelLarge.l(17, 22), labelMedium = t.labelMedium.l(15, 20), labelSmall = t.labelSmall.l(14, 18),
        titleLarge = t.titleLarge.l(24, 30), titleMedium = t.titleMedium.l(19, 25), titleSmall = t.titleSmall.l(17, 22),
        headlineSmall = t.headlineSmall.l(26, 32),
    )
}

@Composable
fun ConsteliaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Night.Gold,
            onPrimary = Night.BgBottom,
            secondary = Night.Line,
            background = Night.BgBottom,
            surface = Night.Surface,
            onSurface = Night.Text,
            onBackground = Night.Text,
            error = Night.Alert,
        ),
        typography = ConsteliaTypography,
        content = content,
    )
}
