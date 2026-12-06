package com.tuestudio.constelia.ui

import androidx.compose.material3.MaterialTheme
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
    val Mist = Color(0xFF8E97C2)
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
        content = content,
    )
}
