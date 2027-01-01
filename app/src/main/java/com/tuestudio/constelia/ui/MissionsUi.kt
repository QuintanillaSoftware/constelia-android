package com.tuestudio.constelia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.ads.AdService
import com.tuestudio.constelia.core.Missions
import com.tuestudio.constelia.core.countOf
import com.tuestudio.constelia.core.tr

/** Tarjeta de la portada con las tres misiones de hoy y su avance (v1.10.0). */
@Composable
fun MissionsCard(vm: GameViewModel, onPrize: () -> Unit) {
    val list = vm.missions()
    Spacer(Modifier.height(12.dp))
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("MISIONES DE LA NOCHE"), fontFamily = Cinzel, letterSpacing = 2.sp, color = Night.Gold, modifier = Modifier.weight(1f))
            Text("${list.count { it.done }}/3", color = Night.Mist, fontSize = 15.sp)
        }
        for (m in list) MissionRow(m)
        when {
            vm.data.missionsClaimed -> Text(tr("🎁 Premio recogido. Mañana hay tres nuevas."), color = Night.Mist, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
            vm.missionPrizeReady -> { Spacer(Modifier.height(4.dp)); GoldButton(tr("🎁 Abrir mi premio")) { onPrize() } }
            else -> Text(tr("Cumple las tres y gana un premio. Cambian a medianoche."), color = Night.Mist, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun MissionRow(m: Missions.Mission) {
    val spoken = m.text + ". " + if (m.done) tr("Cumplida") else countOf(m.progress, m.target)
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically) {
        Text(m.icon, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(m.text, color = if (m.done) Night.Mist else Night.Text, fontSize = 16.sp, lineHeight = 20.sp)
            if (!m.done && m.target > 1) Canvas(Modifier.fillMaxWidth().padding(top = 5.dp).height(5.dp)) {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(Night.Mist.copy(alpha = 0.25f), cornerRadius = r)
                if (m.progress > 0) drawRoundRect(Night.Gold, size = Size(size.width * m.progress / m.target, size.height), cornerRadius = r)
            }
        }
        // Cumplida: se enciende una estrella. Si no, el avance en cifras.
        if (m.done) Canvas(Modifier.size(30.dp)) { drawStar(center, size.minDimension * 0.42f, Night.Gold) }
        else Text("${m.progress}/${m.target}", color = Night.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Premio de las tres misiones: se recoge tal cual o se duplica con un vídeo opcional. */
@Composable
internal fun MissionPrizeDialog(vm: GameViewModel, ads: AdService, activity: android.app.Activity?, onInfo: (String) -> Unit, onClose: () -> Unit) {
    fun take(times: Int) {
        vm.claimMissions(times)
        onInfo(tr("¡Premio recogido! +{0} pistas ☄, +{1} Verificar y +{2} estrellas en tu mapa.", Missions.PRIZE_HINTS * times, Missions.PRIZE_VERIFY * times, Missions.PRIZE_STARS * times))
        onClose()
    }
    CosmicDialog(
        title = tr("¡MISIONES CUMPLIDAS!"),
        onDismiss = onClose,
        art = { t, _ ->
            drawCircle(Color(0xFF2A3168), size.minDimension * 0.44f, center)
            drawLucero(center, size.minDimension * 0.25f, t, happy = true)
            for (k in 0..2) drawStar(center + Offset((k - 1) * size.minDimension * 0.62f, if (k == 1) -size.minDimension * 0.42f else 0f), size.minDimension * 0.08f, Night.Gold)
        },
        primary = if (vm.rewardsFree) tr("✦ Recoger doble premio") else tr("▶ Vídeo: doble premio"),
        onPrimary = { showReward(vm, ads, activity, "missions", onInfo) { take(2) } },
        secondary = tr("Recoger mi premio"),
        onSecondary = { take(1) },
    ) {
        CosmicText(tr("Completaste las tres de hoy. Esto es tuyo:"))
        CosmicPerks(listOf("☄️" to tr("+{0} pista", Missions.PRIZE_HINTS), "✅" to tr("+{0} Verificar", Missions.PRIZE_VERIFY), "🗺️" to tr("+{0} estrellas", Missions.PRIZE_STARS)))
        CosmicText(if (vm.rewardsFree) tr("En tus primeros cielos, el doble va por nuestra cuenta.") else tr("El vídeo es opcional: sin él te llevas el premio igual."), Night.Mist, 14)
    }
}
