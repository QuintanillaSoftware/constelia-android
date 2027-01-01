package com.tuestudio.constelia.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.core.AdPolicy
import com.tuestudio.constelia.ads.AdService
import com.tuestudio.constelia.core.Achievements
import com.tuestudio.constelia.core.AstroEvents
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.Ranks
import com.tuestudio.constelia.core.Rewards
import com.tuestudio.constelia.core.countOf
import com.tuestudio.constelia.core.tr
import java.util.Calendar

// =====================================================================
// v1.10.1: Archivo, Mejores tiempos y Logros con el mismo formato que
// Estadísticas: un resumen arriba, pestañas para ver una parte a la vez
// y renglones cortos con sus columnas siempre en el mismo sitio.
// =====================================================================

/** Botón discreto al pie de una lista larga. */
@Composable
internal fun MoreButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Night.Gold.copy(alpha = 0.5f))) {
        Text(text, color = Night.Gold, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------------
// Archivo de cielos (offline gracias a semillas deterministas)
// ---------------------------------------------------------------------

private class ArchiveDay(val key: Int, val n: Int, val diff: Difficulty, val done: Boolean, val started: Boolean)

@Composable
fun ArchiveScreen(vm: GameViewModel, ads: AdService) {
    val activity = LocalActivity.current
    BackHandler { vm.goHome() }
    var info by remember { mutableStateOf<String?>(null) }
    info?.let { msg -> CosmicNotice(msg) { info = null } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var shown by rememberSaveable { mutableIntStateOf(ARCHIVE_PAGE) }
    val data = vm.data
    val days = remember(vm.dataVersion, data.archiveDays) {
        (0 until data.archiveDays).map { off ->
            val k = vm.todayKey(off)
            val (n, d, _) = vm.dailyParams(k)
            // Si ya lo empezó, manda el tablero guardado (los primeros son 6×6 Fácil).
            val s = data.sessions["daily:$k"]
            val done = k in data.dailySolved
            ArchiveDay(k, s?.n ?: n, s?.puzzle?.difficulty ?: d, done, s != null && !done)
        }
    }
    val solved = days.count { it.done }
    val list = when (tab) { 1 -> days.filter { !it.done }; 2 -> days.filter { it.done }; else -> days }
    PanelScreen(tr("ARCHIVO DE CIELOS"), { vm.goHome() },
        footer = { AdBanner(enabled = AdPolicy.adsAllowed(data.totalSolved) && ads.sdkReady) }) {
        Panel {
            FigureRow(listOf(
                "$solved" to tr("resueltos"),
                "${days.size - solved}" to tr("por resolver"),
                "${days.size}" to tr("días abiertos"),
            ))
        }
        SkyTabs(listOf(tr("Todos"), tr("Por resolver"), tr("Resueltos")), tab) { tab = it; shown = ARCHIVE_PAGE }
        if (list.isEmpty()) Panel {
            JustifiedText(if (tab == 1) tr("¡Los tienes todos! No queda ningún Cielo del día por resolver.")
                else tr("Aún no has resuelto ningún Cielo del día. Toca uno para empezar."), color = Night.Mist)
        }
        for ((month, part) in list.take(shown).groupBy { it.key / 100 }) {
            val all = days.filter { it.key / 100 == month }
            Panel("${tr(monthsLong[month % 100 - 1]).uppercase()} ${month / 100}", note = countOf(all.count { it.done }, all.size)) {
                part.forEachIndexed { k, day ->
                    if (k > 0) PanelDivider(0)
                    ArchiveRow(vm, day)
                }
            }
        }
        if (list.size > shown) MoreButton(tr("Ver más días")) { shown += ARCHIVE_PAGE * 2 }
        if (data.archiveDays < Rewards.ARCHIVE_MAX_DAYS) Panel(tr("REVIVE MÁS CIELOS")) {
            JustifiedText(tr("Tienes {0} días de cielos del día. Desbloquea 30 días más hacia atrás, para siempre (hasta un año).", data.archiveDays),
                color = Night.Mist, size = 15)
            Spacer(Modifier.height(12.dp))
            MoreButton(if (vm.rewardsFree) tr("✦ +30 días de cielos") else tr("▶ +30 días de cielos (vídeo)")) {
                showReward(vm, ads, activity, "archive", { info = it }) {
                    vm.extendArchive(); info = tr("¡Listo! Ya puedes jugar {0} días de cielos pasados.", vm.data.archiveDays)
                }
            }
        }
    }
}

private const val ARCHIVE_PAGE = 14

@Composable
private fun ArchiveRow(vm: GameViewModel, day: ArchiveDay) {
    val today = day.key == vm.todayKey()
    val cal = Calendar.getInstance().apply { set(day.key / 10000, (day.key / 100) % 100 - 1, day.key % 100) }
    val weekday = tr("dom lun mar mié jue vie sáb").split(" ").getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
    val state = if (day.done) tr("resuelto") else if (day.started) tr("en curso") else tr("sin resolver")
    val spoken = "${vm.formatDate(day.key)}, ${day.n}×${day.n} ${day.diff.shown}, $state"
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { vm.openDaily(day.key) }.heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${day.key % 100}", color = if (today) Night.Gold else Night.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(28.dp))
        Text(if (today) tr("Hoy") else weekday, color = if (today) Night.Gold else Night.Mist, fontSize = 14.sp, maxLines = 1,
            modifier = Modifier.width(54.dp).padding(start = 8.dp))
        Text("${day.n}×${day.n}", color = Night.Text, fontSize = 16.sp, maxLines = 1, modifier = Modifier.width(56.dp))
        Text(day.diff.shown, color = Night.Mist, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (day.started) Text(tr("en curso"), color = Night.Gold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(end = 8.dp))
        // Dorada: resuelto. Apagada: por resolver.
        Canvas(Modifier.size(22.dp)) { drawStar(center, size.minDimension * 0.44f, if (day.done) Night.Gold else Night.Mist.copy(alpha = 0.28f)) }
    }
}

// ---------------------------------------------------------------------
// Mejores tiempos
// ---------------------------------------------------------------------

@Composable
fun RecordsScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val all = vm.data.records
    val sizes = all.map { it.n }.distinct().sorted()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var shown by rememberSaveable { mutableIntStateOf(RECORDS_PAGE) }
    val size = sizes.getOrNull(tab - 1)
    val ranked = all.filter { size == null || it.n == size }.sortedBy { it.timeMs }
    PanelScreen(tr("MEJORES TIEMPOS"), { vm.goHome() }) {
        if (ranked.isEmpty()) {
            Panel { JustifiedText(tr("Aún no hay tiempos. Resuelve un cielo y aparecerá aquí."), color = Night.Mist) }
            return@PanelScreen
        }
        SkyTabs(listOf(tr("Todos")) + sizes.map { "$it×$it" }, tab) { tab = it; shown = RECORDS_PAGE }
        Panel {
            FigureRow(listOf(
                vm.formatTime(ranked.first().timeMs) to tr("mejor tiempo"),
                vm.formatTime(ranked.sumOf { it.timeMs } / ranked.size) to tr("promedio"),
                "${ranked.size}" to tr("cielos"),
            ))
        }
        Panel(tr("CLASIFICACIÓN")) {
            JustifiedText(tr("Toca un tiempo para ver su constelación."), color = Night.Mist, size = 14)
            Spacer(Modifier.height(4.dp))
            ranked.take(shown).forEachIndexed { i, r ->
                if (i > 0) PanelDivider(0)
                val extra = if (r.hints == 0) null else if (r.hints == 1) tr("1 pista") else tr("{0} pistas", r.hints)
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { vm.openRecord(r, i + 1) }
                        .heightIn(min = 56.dp).padding(vertical = 8.dp).semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RankMark(i + 1)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(tr(r.constellation), color = Night.Text, fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull("${r.n}×${r.n}", tr(r.difficulty), extra).joinToString(" · "), color = Night.Mist,
                            fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(vm.formatTime(r.timeMs), color = if (i < 3) Night.Gold else Night.Text, fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
            if (minOf(ranked.size, RECORDS_MAX) > shown) {
                Spacer(Modifier.height(8.dp))
                MoreButton(tr("Ver más tiempos")) { shown = RECORDS_MAX }
            }
        }
    }
}

private const val RECORDS_PAGE = 10
private const val RECORDS_MAX = 30

/** Puesto dentro de un círculo: dorado para los tres primeros. */
@Composable
private fun RankMark(k: Int) {
    Box(
        Modifier.size(30.dp).clip(CircleShape).background(if (k <= 3) Night.Gold.copy(alpha = 0.18f) else Night.Mist.copy(alpha = 0.08f))
            .then(if (k <= 3) Modifier.border(1.dp, Night.Gold.copy(alpha = 0.8f), CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text("$k", color = if (k <= 3) Night.Gold else Night.Mist, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

// ---------------------------------------------------------------------
// Logros, rango e insignias de eventos
// ---------------------------------------------------------------------

@Composable
fun AchievementsScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val input = remember(vm.dataVersion) { vm.achievementInput() }
    // Los nuevos (ganados desde la última visita) se marcan con "NUEVO".
    val fresh = remember {
        vm.data.achievements.entries.sortedBy { it.value }.map { it.key }.takeLast(vm.unseenAchievements).toSet()
    }
    LaunchedEffect(Unit) { vm.checkAchievements(); vm.markAchievementsSeen() }
    val got = vm.data.achievements
    var tab by rememberSaveable { mutableIntStateOf(0) }
    PanelScreen(tr("LOGROS"), { vm.goHome() }) {
        SkyTabs(listOf(tr("Logros"), tr("Rango"), tr("Eventos")), tab) { tab = it }
        when (tab) {
            0 -> {
                val total = Achievements.all.size
                val have = Achievements.all.count { it.id in got }
                Panel(tr("TU AVANCE"), note = countOf(have, total)) { ThinBar(have, total, 8) }
                for (g in Achievements.Group.entries) {
                    val part = Achievements.all.filter { it.group == g }
                    Panel(tr(g.title).uppercase(), note = countOf(part.count { it.id in got }, part.size)) {
                        part.forEachIndexed { k, a ->
                            if (k > 0) PanelDivider(0)
                            AchievementRow(a, input, got[a.id], a.id in fresh)
                        }
                    }
                }
            }
            1 -> RankPanels(vm.mapLit)
            else -> EventPanels(vm)
        }
    }
}

@Composable
private fun RankPanels(lit: Int) {
    val cur = Ranks.index(lit)
    val now = Ranks.of(lit)
    val next = Ranks.next(lit)
    Panel(tr("TU RANGO")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔭", fontSize = 26.sp, modifier = Modifier.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr(now.title), color = Night.Gold, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("{0} estrellas encendidas", lit), color = Night.Mist, fontSize = 14.sp)
            }
        }
        if (next != null) {
            Spacer(Modifier.height(12.dp))
            ThinBar(lit - now.from, next.from - now.from, 8)
            Spacer(Modifier.height(6.dp))
            Text(tr("Faltan {0} para {1}", next.from - lit, tr(next.title)), color = Night.Mist, fontSize = 14.sp)
        }
    }
    Panel(tr("TODOS LOS RANGOS")) {
        Ranks.all.forEachIndexed { k, r ->
            if (k > 0) PanelDivider(0)
            val reached = k <= cur
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(20.dp)) { drawStar(center, size.minDimension * 0.44f, if (reached) Night.Gold else Night.Mist.copy(alpha = 0.28f)) }
                Text(tr(r.title), color = if (k == cur) Night.Gold else if (reached) Night.Text else Night.Mist, fontSize = 16.sp,
                    fontWeight = if (k == cur) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                Text(if (r.from == 0) tr("inicio") else "${r.from} ✦", color = Night.Mist, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
    Panel(tr("CÓMO SUBIR")) {
        JustifiedText(tr("Cada cielo enciende de 1 a 5 estrellas en tu Mapa estelar: más cuanto más difícil y grande sea."), color = Night.Mist, size = 15)
    }
}

@Composable
private fun EventPanels(vm: GameViewModel) {
    AstroEvents.next(vm.todayKey())?.let { e ->
        Panel(tr("PRÓXIMO EVENTO")) { NameDate(e.icon, e.shownTitle, dateOfKey(e.startKey), Night.Gold) }
    }
    val badges = vm.data.eventsSolved.mapNotNull { AstroEvents.byId(it) }
    Panel(tr("TUS INSIGNIAS"), note = if (badges.isEmpty()) null else "${badges.size}") {
        if (badges.isEmpty()) JustifiedText(tr("Aún no tienes insignias de eventos."), color = Night.Mist, size = 15)
        badges.forEachIndexed { k, e ->
            if (k > 0) PanelDivider(0)
            NameDate(e.icon, e.shownTitle, "${dateOfKey(e.startKey)} ${e.startKey / 10000}", Night.Text)
        }
    }
    Panel(tr("CÓMO SE GANAN")) {
        JustifiedText(tr("En las fechas de lluvias de meteoros, solsticios, equinoccios y eclipses aparece en la portada un cielo especial. Resuélvelo para guardar su insignia."),
            color = Night.Mist, size = 15)
    }
}

@Composable
private fun NameDate(icon: String, name: String, date: String, color: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
        Text(name, color = color, fontSize = 16.sp, lineHeight = 21.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        Text(date, color = Night.Mist, fontSize = 14.sp, maxLines = 1)
    }
}

/** Barra de avance del mismo grosor y color en todas las pantallas. */
@Composable
internal fun ThinBar(value: Int, total: Int, thick: Int = 5) {
    LinearProgressIndicator(
        progress = { value / total.coerceAtLeast(1).toFloat() }, color = Night.Gold, trackColor = Night.Mist.copy(alpha = 0.15f),
        gapSize = 0.dp, drawStopIndicator = {},
        modifier = Modifier.fillMaxWidth().height(thick.dp).clip(RoundedCornerShape(50)),
    )
}

@Composable
private fun AchievementRow(a: Achievements.Def, input: Achievements.Input, at: Long?, isNew: Boolean) {
    val done = at != null
    val (cur, target) = a.progress(input)
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (done) Night.Gold.copy(alpha = 0.18f) else Night.Mist.copy(alpha = 0.06f))
                .border(1.dp, if (done) Night.Gold.copy(alpha = 0.8f) else Night.Mist.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(a.icon, fontSize = 18.sp, color = Night.Text, modifier = Modifier.graphicsLayer { alpha = if (done) 1f else 0.35f }) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(a.name, color = if (done) Night.Text else Night.Mist, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp)
            Text(a.text, color = Night.Mist, fontSize = 14.sp, lineHeight = 18.sp)
            if (!done && target > 1) { Spacer(Modifier.height(6.dp)); ThinBar(cur, target) }
        }
        // A la derecha, siempre en el mismo sitio: la fecha si lo ganó o el avance si falta.
        Column(Modifier.width(48.dp), horizontalAlignment = Alignment.End) {
            when {
                isNew -> Text(tr("NUEVO"), color = Night.BgBottom, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                    modifier = Modifier.background(Night.Gold, RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 2.dp))
                done -> {
                    val c = Calendar.getInstance().apply { timeInMillis = at!! }
                    Text("${c.get(Calendar.DAY_OF_MONTH)} ${tr(monthsShort[c.get(Calendar.MONTH)])}", color = Night.Gold, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1, softWrap = false)
                    Text("${c.get(Calendar.YEAR)}", color = Night.Mist, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
                }
                else -> Text("$cur/$target", color = Night.Mist, fontSize = 13.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}
