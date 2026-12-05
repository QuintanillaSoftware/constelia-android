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

    /** 10 colores de región basados en Okabe-Ito (aptos para daltonismo). */
    val regionColors = listOf(
        Color(0xFFF0E442), // dorada (amarillo)
        Color(0xFF56B4E9), // celeste
        Color(0xFF009E73), // verde
        Color(0xFFE69F00), // naranja
        Color(0xFF0072B2), // azul
        Color(0xFFD55E00), // bermellón
        Color(0xFFCC79A7), // rosa
        Color(0xFF999999), // gris
        Color(0xFF8B6FD6), // violeta
        Color(0xFF3FC1B0), // turquesa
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
        content = content,
    )
}
