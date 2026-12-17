package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.tuestudio.constelia.audio.SoundPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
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
                color = Night.Mist, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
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
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(16.dp)) {
                    drawConstellation(cons, Offset.Zero, size.width, clock.value, pulse = 0.45f)
                }
            }
            Text(cons.shownNote, color = Night.Text, textAlign = TextAlign.Center, fontSize = 17.sp)
            if (vm.sharedIsMine) FactSheetLink(vm, ads, cons)
            Spacer(Modifier.height(10.dp))
            Text("⏱ ${vm.formatTime(p.timeMs)}", color = Night.Gold, fontSize = 26.sp, fontFamily = Cinzel)
            Text(
                "${p.n}×${p.n} ${p.difficulty.shown} · " + if (p.hints == 0) tr("sin pistas ✨") else tr("{0} pista(s)", p.hints),
                color = Night.Text,
            )
            Text(tr("Resuelto el {0}", formatDateTime(p.atMs)), color = Night.Mist, fontSize = 16.sp)
            Text(tr("Código del cielo: {0}", p.code), color = Night.Mist, fontSize = 16.sp)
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

// =====================================================================
// Mejores tiempos
// =====================================================================

@Composable
fun RecordsScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val all = vm.data.records
    val sizes = all.map { it.n }.distinct().sorted()
    var filter by remember { mutableStateOf<Int?>(null) }
    val list = all.filter { filter == null || it.n == filter }.sortedBy { it.timeMs }.take(30)
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Text(tr("MEJORES TIEMPOS"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Text)
        }
        if (sizes.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RecChip(tr("Todos"), filter == null) { filter = null }
                for (sz in sizes) RecChip("${sz}×$sz", filter == sz) { filter = sz }
            }
        }
        if (list.isNotEmpty()) Text(tr("Toca un tiempo para ver su constelación ✦"), color = Night.Mist, fontSize = 15.sp,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (list.isEmpty()) {
                Text(tr("Aún no hay tiempos. Resuelve un cielo y aparecerá aquí."), color = Night.Mist, modifier = Modifier.padding(top = 24.dp))
            }
            list.forEachIndexed { i, r ->
                Row(
                    // Tocar un tiempo abre su constelación en el espacio.
                    Modifier.fillMaxWidth().clickable { vm.openRecord(r, i + 1) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${i + 1}.", color = if (i < 3) Night.Gold else Night.Mist, modifier = Modifier.padding(end = 10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${vm.formatTime(r.timeMs)} · ${tr(r.constellation)}", color = Night.Text, fontSize = 18.sp)
                        Text(
                            "${r.n}×${r.n} ${tr(r.difficulty)} · ${tr(r.mode)}" + if (r.hints == 0) tr(" · sin pistas") else tr(" · {0} pista(s)", r.hints),
                            color = Night.Mist, fontSize = 16.sp,
                        )
                        Text(formatDateTime(r.atMs), color = Night.Mist, fontSize = 15.sp)
                    }
                    Text("✦ ›", color = Night.Gold, fontSize = 20.sp)
                }
                HorizontalDivider(color = Night.Surface)
            }
        }
    }
}

@Composable
private fun RecChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(text, fontSize = 15.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Night.Gold, selectedLabelColor = Night.BgBottom, labelColor = Night.Text,
        ),
    )
}

