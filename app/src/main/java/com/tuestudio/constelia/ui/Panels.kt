package com.tuestudio.constelia.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.core.I18n

// =====================================================================
// v1.10.0: piezas para ordenar las pantallas de lectura (Estadísticas,
// final del cielo, Acerca de, Créditos y Privacidad). Una sola regla:
// cada tema vive en su propio recuadro, con el mismo margen en todas
// partes, y el fondo casi opaco para que el cielo no cruce las letras.
// =====================================================================

/** Margen lateral de la pantalla y espacio entre recuadros. */
internal val ScreenMargin = 20.dp
internal val PanelGap = 14.dp

/** Pantalla con título arriba y recuadros que se deslizan. */
@Composable
internal fun PanelScreen(title: String, onBack: () -> Unit, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader(title, onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = ScreenMargin, end = ScreenMargin, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(PanelGap),
            content = content,
        )
        footer?.invoke()
    }
}

/** Recuadro de un tema: título en Cinzel y contenido con margen propio. */
@Composable
internal fun Panel(
    title: String? = null, modifier: Modifier = Modifier, accent: Color = Night.Gold,
    align: Alignment.Horizontal = Alignment.Start, note: String? = null, content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = Night.Surface.copy(alpha = 0.9f), shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)), modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), horizontalAlignment = align) {
            if (title != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontFamily = Cinzel, letterSpacing = 2.sp, fontSize = 15.sp, lineHeight = 20.sp, color = accent,
                        modifier = Modifier.weight(1f).semantics { heading() })
                    if (note != null) Text(note, color = Night.Mist, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                }
            }
            content()
        }
    }
}

/** Párrafo justificado: con guiones, para que no queden huecos entre palabras. */
@Composable
internal fun JustifiedText(text: String, modifier: Modifier = Modifier, color: Color = Night.Text, size: Int = 16) {
    Text(
        text, color = color, fontSize = size.sp, lineHeight = (size * 1.45f).sp, textAlign = TextAlign.Justify,
        style = TextStyle(fontFamily = Lexend, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph, localeList = LocaleList(I18n.lang)),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Cifras en columnas iguales separadas por una línea fina, sin una caja por cifra. */
@Composable
internal fun FigureRow(items: List<Pair<String, String>>) {
    // Las líneas se dibujan detrás: medir la altura mínima con cifras que se ajustan solas cortaba los rótulos.
    Row(Modifier.fillMaxWidth().drawBehind {
        for (k in 1 until items.size) {
            val x = size.width * k / items.size
            drawLine(Night.Mist.copy(alpha = 0.18f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        }
    }) {
        items.forEach { (value, label) ->
            Column(
                Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(value, color = Night.Gold, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 21.sp, stepSize = 1.sp))
                Text(label, color = Night.Mist, fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

@Composable
internal fun PanelDivider(space: Int = 10) {
    HorizontalDivider(color = Night.Mist.copy(alpha = 0.18f), modifier = Modifier.padding(vertical = space.dp))
}

/** Renglón con icono alineado a la izquierda: recompensas y avisos del final del cielo. */
@Composable
internal fun IconLine(icon: String, text: String, color: Color = Night.Text, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp) else Modifier)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 18.sp, color = Night.Gold, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
        Text(text, color = color, fontSize = 16.sp, lineHeight = 21.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
        if (onClick != null) Text("›", color = Night.Gold, fontSize = 20.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Accesos directos en cuadrícula de dos columnas, iguales a los de la portada. */
@Composable
internal fun TileGrid(tiles: List<HomeTile>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in tiles.chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (t in row) HomeTileView(t, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** Pestañas del mismo ancho: una parte a la vez, en lugar de una lista larguísima. */
@Composable
internal fun SkyTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().background(Night.Surface.copy(alpha = 0.9f), shape)
            .border(1.dp, Night.Gold.copy(alpha = 0.32f), shape).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { k, label ->
            val on = k == selected
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(11.dp))
                    .background(if (on) Night.Gold else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { onSelect(k) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Night.BgBottom else Night.Text, maxLines = 1, softWrap = false,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(10.sp, 15.sp, 0.5.sp),
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}
