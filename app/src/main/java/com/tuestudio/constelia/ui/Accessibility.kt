package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tuestudio.constelia.core.Cell
import com.tuestudio.constelia.core.GameSession

/**
 * Accesibilidad con TalkBack (v1.4.0).
 *
 * El tablero se dibuja en un lienzo, que un lector de pantalla no puede
 * recorrer. Cuando TalkBack (exploración táctil) está activo, se pone encima
 * una cuadrícula invisible de casillas que sí se pueden recorrer, leer y tocar:
 * "Fila 2, columna 3, zona 4, azul con puntos. Estrella". Para quien no usa
 * TalkBack no aparece nada y el tablero funciona exactamente igual.
 */

/** Nombre de cada color de zona (mismo orden que [Night.regionColors]). */
private val colorNames = listOf("azul", "naranja", "verde", "magenta", "cian", "lima", "violeta", "plata", "café", "vino")
/** Dibujo de cada zona (mismo orden que los estilos del tablero). */
private val patternNames = listOf("puntos", "diagonales", "cruces", "ondas", "rayas verticales", "anillos", "cuadros", "triángulos", "estrellitas", "rayas horizontales")

/** ¿Está activo TalkBack (u otro lector con exploración táctil)? Se actualiza si cambia. */
@Composable
fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val am = remember { context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager }
    var on by remember { mutableStateOf(am?.isTouchExplorationEnabled == true) }
    DisposableEffect(am) {
        val l = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        am?.addTouchExplorationStateChangeListener(l)
        onDispose { am?.removeTouchExplorationStateChangeListener(l) }
    }
    return on
}

/** Descripción hablada de una casilla. */
fun cellDescription(s: GameSession, i: Int, styles: IntArray, themed: Boolean, conflicts: Set<Int>): String {
    val n = s.n
    val region = s.puzzle.regions[i]
    val st = styles.getOrNull(region) ?: 0
    val zone = if (themed) tr("zona {0}", region + 1) else tr("zona {0}, {1} con {2}", region + 1, tr(colorNames.getOrElse(st) { "" }), tr(patternNames.getOrElse(st) { "" }))
    return tr("Fila {0}, columna {1}, {2}", i / n + 1, i % n + 1, zone)
}

fun cellState(s: GameSession, i: Int, conflicts: Set<Int>): String = when (s.cells[i]) {
    Cell.STAR -> if (i in conflicts) tr("Estrella que rompe una regla") else tr("Estrella")
    Cell.X -> tr("Marcada con X")
    else -> if (s.pencil[i]) tr("Vacía, con nota") else tr("Vacía")
}

/**
 * Cuadrícula accesible encima del tablero (solo con TalkBack).
 * Doble toque = el mismo toque que con el dedo (según el modo elegido).
 */
@Composable
fun BoardA11yLayer(
    session: GameSession,
    version: Int,
    insetFrac: Float,
    themed: Boolean,
    selectedCell: Int,
    modifier: Modifier = Modifier,
    onTap: (Int, Boolean) -> Unit,
) {
    val n = session.n
    val styles = remember(session.puzzle) { regionStyles(n, session.puzzle.regions) }
    @Suppress("UNUSED_VARIABLE") val v = version
    val conflicts = session.conflicts()
    BoxWithConstraints(modifier) {
        val inset = maxWidth * insetFrac
        Column(Modifier.fillMaxSize().padding(inset)) {
            for (r in 0 until n) {
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    for (c in 0 until n) {
                        val i = r * n + c
                        val label = cellDescription(session, i, styles, themed, conflicts)
                        val state = cellState(session, i, conflicts)
                        Box(
                            Modifier.weight(1f).fillMaxSize().semantics {
                                contentDescription = label
                                stateDescription = state
                                role = Role.Button
                                selected = i == selectedCell
                                onClick(label = tr("cambiar")) { onTap(i, false); true }
                                onLongClick(label = tr("pulsación larga")) { onTap(i, true); true }
                            },
                        )
                    }
                }
            }
        }
    }
}
