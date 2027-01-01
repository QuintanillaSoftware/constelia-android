package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.tuestudio.constelia.audio.SoundPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val esLocale = Locale("es")
fun formatDateTime(ms: Long): String = SimpleDateFormat("d MMM yyyy, h:mm a",
    when (com.tuestudio.constelia.core.I18n.lang) { "en" -> Locale.ENGLISH; "pt" -> Locale("pt"); "fr" -> Locale.FRENCH; else -> esLocale }).format(Date(ms))

// =====================================================================
// Nombre de jugador (primera vez y desde Ajustes)
// =====================================================================

@Composable
fun ProfileScreen(vm: GameViewModel) {
    val first = vm.data.playerName.isBlank()
    if (!first) BackHandler { vm.screen = Screen.SETTINGS }
    var name by remember { mutableStateOf(vm.data.playerName) }
    val valid = name.trim().length >= 2
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("CONSTELIA", fontFamily = Cinzel, fontSize = 34.sp, letterSpacing = 6.sp, color = Night.Text)
            Spacer(Modifier.height(24.dp))
            Text(if (first) tr("¡Bienvenido! ¿Cómo te llamas?") else tr("Cambiar tu nombre de jugador"),
                color = Night.Text, fontSize = 20.sp, textAlign = TextAlign.Center)
            Text(tr("Así sabrán tus amigos quién les compartió una constelación. Se guarda solo en tu teléfono."),
                color = Night.Mist, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(20) }, singleLine = true,
                label = { Text(tr("Nombre de jugador")) }, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { vm.savePlayerName(name) }, enabled = valid, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
            ) { Text(if (first) tr("Empezar") else tr("Guardar"), fontWeight = FontWeight.SemiBold) }
            if (!first) TextButton(onClick = { vm.screen = Screen.SETTINGS }) { Text(tr("Cancelar"), color = Night.Mist) }
        }
    }
}

// =====================================================================
// Cielo compartido: se abre desde el enlace, a pantalla completa
// =====================================================================

@Composable
fun SharedSkyScreen(vm: GameViewModel, ads: com.tuestudio.constelia.ads.AdService) {
    val p = vm.shared ?: return
    BackHandler { vm.closeShared() }
    val cons = Constellations.byKey(p.constellation) ?: Constellations.all.first { it.key == "Ori" }
    val culture = Cultures.byId(cons.culture)
    val clock = rememberSpaceClock(2400)
    // La constelación compartida también "vive": campanitas de bienvenida y música de fondo.
    DisposableEffect(p.code) {
        for (k in 0 until 5) SoundPlayer.chime(k * 2, 0.32, delayMs = k * 220)
        SoundPlayer.startAmbient(p.code.hashCode())
        onDispose { SoundPlayer.stopAmbient() }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.closeShared() }) {
                    Text(if (vm.sharedIsMine) tr("‹ Mejores tiempos") else tr("‹ Volver"), color = Night.Text, fontSize = 18.sp)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                if (vm.sharedIsMine) {
                    Text(tr("Tu cielo resuelto · puesto {0} · {1}", vm.mineRank, tr(vm.mineMode)), color = Night.Mist, fontSize = 17.sp, textAlign = TextAlign.Center)
                } else {
                    Text(tr("{0} te comparte", p.player), color = Night.Mist, fontSize = 17.sp)
                }
                culture?.let { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CultureEmblem(c, Modifier.size(34.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(c.shownTitle, color = c.star, fontSize = 17.sp)
                    }
                }
                Text(cons.shownName, fontFamily = Cinzel, fontSize = 34.sp, color = Night.Text, textAlign = TextAlign.Center)
                Text(cons.shownPopular, color = Night.Gold, textAlign = TextAlign.Center)
                Box(Modifier.padding(vertical = 8.dp).widthIn(max = 250.dp).fillMaxWidth()) {
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(16.dp)) {
                        drawConstellation(cons, Offset.Zero, size.width, clock.value, pulse = 0.45f)
                    }
                }
                Panel {
                    FigureRow(listOf(
                        vm.formatTime(p.timeMs) to tr("tiempo"),
                        "${p.n}×${p.n}" to p.difficulty.shown,
                        "${p.hints}" to if (p.hints == 1) tr("pista") else tr("pistas"),
                    ))
                    PanelDivider()
                    JustifiedText(cons.shownNote, size = 15)
                    if (vm.sharedIsMine) FactSheetLink(vm, ads, cons)
                    PanelDivider()
                    Text(tr("Resuelto el {0}", formatDateTime(p.atMs)), color = Night.Mist, fontSize = 14.sp)
                    Text(tr("Código del cielo: {0}", p.code), color = Night.Mist, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            if (vm.sharedIsMine) OutlinedButton(
                onClick = { vm.closeShared() }, modifier = Modifier.fillMaxWidth(),
            ) { Text(tr("Volver a Mejores tiempos"), color = Night.Text) }
            Button(
                onClick = { vm.goToMyHome() }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
            ) { Text(tr("Ir a mi inicio"), fontWeight = FontWeight.SemiBold) }
        }
    }
}


