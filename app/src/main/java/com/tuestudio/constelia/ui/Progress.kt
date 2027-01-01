package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.Screen
import com.tuestudio.constelia.core.Achievements
import com.tuestudio.constelia.core.AstroEvents
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.Ranks
import com.tuestudio.constelia.data.SolveRecord
import com.tuestudio.constelia.play.PlayStore
import kotlinx.coroutines.delay
import java.util.Calendar

// =====================================================================
// v1.4.0: logros, rango, estadísticas, eventos, recordatorio y "borrar progreso".
// Todo es agregado: nada de lo anterior cambia.
// =====================================================================

private val monthsShort = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
private val monthsLong = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")

private fun dateOf(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return "${c.get(Calendar.DAY_OF_MONTH)} ${tr(monthsShort[c.get(Calendar.MONTH)])} ${c.get(Calendar.YEAR)}"
}

private fun dateOfKey(k: Int) = "${k % 100} ${tr(monthsShort[(k / 100) % 100 - 1])}"

/** Cabecera de pantalla: flecha para volver (con nombre para TalkBack) y título. */
@Composable
internal fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
        TextButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = tr("Volver") }) {
            Text("‹", fontSize = 26.sp, color = Night.Text)
        }
        Text(title, fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Text, modifier = Modifier.semantics { heading() })
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold,
        modifier = modifier.padding(top = 18.dp, bottom = 6.dp).semantics { heading() })
}

// ---------------------------------------------------------------------
// Portada: rango, evento del día y actualización lista
// ---------------------------------------------------------------------

/** Una línea bajo el saludo: rango actual y cuánto falta para el siguiente. */
@Composable
fun RankLine(vm: GameViewModel, lit: Int) {
    val r = Ranks.of(lit)
    val next = Ranks.next(lit)
    Text(
        "🔭 ${tr(r.title)}" + (next?.let { tr(" · {0} {1} para {2}", it.from - lit, if (it.from - lit == 1) tr("cielo") else tr("cielos"), tr(it.title)) } ?: ""),
        color = Night.Text, fontSize = 14.sp, textAlign = TextAlign.Center,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { vm.screen = Screen.ACHIEVEMENTS }
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Tarjeta del evento astronómico de hoy (solo aparece en su fecha). */
@Composable
fun EventCard(vm: GameViewModel, @Suppress("UNUSED_PARAMETER") dataVersion: Int) {
    val e = vm.todayEvent() ?: return
    val key = "event:${e.id}"
    val done = e.id in vm.data.eventsSolved
    val inProgress = vm.data.sessions[key]?.let { !it.solved } ?: false
    Spacer(Modifier.height(12.dp))
    Surface(
        color = Night.Surface.copy(alpha = 0.85f), shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Night.Gold.copy(alpha = 0.85f)),
        modifier = Modifier.fillMaxWidth().cosmicEnter().cosmicCard(16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("EVENTO ASTRONÓMICO"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold)
            Text(tr("{0} Hoy: {1}", e.icon, e.shownTitle), color = Night.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text(e.shownBlurb, color = Night.Mist, fontSize = 15.sp)
            Constellations.byKey(e.constellation)?.let {
                Text(tr("Su cielo revela {0}. Resuélvelo para ganar su insignia.", it.shownName), color = Night.Mist, fontSize = 15.sp)
            }
            Spacer(Modifier.height(4.dp))
            GoldButton(when { done -> tr("Ver cielo del evento ✓"); inProgress -> tr("Continuar el cielo del evento"); else -> tr("Jugar el cielo del evento") }) {
                vm.openEvent(e)
            }
        }
    }
}

/** Si Google Play ya descargó una versión nueva, se ofrece instalarla. */
@Composable
fun UpdateReadyBanner() {
    if (!PlayStore.updateReady) return
    Spacer(Modifier.height(8.dp))
    Surface(
        onClick = { PlayStore.completeUpdate() }, shape = RoundedCornerShape(14.dp),
        color = Night.Gold, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(tr("⬇ Nueva versión lista · Toca para reiniciar y actualizar"), color = Night.BgBottom, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp))
    }
}

// ---------------------------------------------------------------------
// Revelación: logros recién ganados
// ---------------------------------------------------------------------

@Composable
fun NewAchievementsNote(vm: GameViewModel, list: List<Achievements.Def>) {
    if (list.isEmpty()) return
    val names = list.take(3).joinToString(" · ") { it.name } + if (list.size > 3) " · " + tr("y {0} más ›", list.size - 3).removeSuffix(" ›") else ""
    IconLine("🏅", (if (list.size == 1) tr("🏅 ¡Logro desbloqueado!") else tr("🏅 ¡{0} logros desbloqueados!", list.size)).removePrefix("🏅 ") + "\n" + names,
        Night.Gold) { vm.screen = Screen.ACHIEVEMENTS }
}

/** Pide la reseña de Google Play una vez, cuando la revelación ya terminó. */
@Composable
fun ReviewRequest(vm: GameViewModel, ready: Boolean) {
    val activity = LocalActivity.current
    LaunchedEffect(ready) {
        if (!ready || activity == null) return@LaunchedEffect
        delay(2500)
        if (vm.consumeReview()) PlayStore.requestReview(activity)
    }
}

// ---------------------------------------------------------------------
// Pantalla de logros (y rango, e insignias de eventos)
// ---------------------------------------------------------------------

@Composable
fun AchievementsScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    @Suppress("UNUSED_VARIABLE") val dv = vm.dataVersion
    val input = remember(vm.dataVersion) { vm.achievementInput() }
    // Los nuevos (ganados desde la última visita) se marcan con "NUEVO".
    val fresh = remember {
        vm.data.achievements.entries.sortedBy { it.value }.map { it.key }.takeLast(vm.unseenAchievements).toSet()
    }
    LaunchedEffect(Unit) { vm.markAchievementsSeen() }
    val got = vm.data.achievements
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader(tr("LOGROS")) { vm.goHome() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            val total = Achievements.all.size
            val have = Achievements.all.count { it.id in got }
            Text(tr("{0} de {1} logros", have, total), color = Night.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            LinearProgressIndicator(
                progress = { have / total.toFloat() }, color = Night.Gold, trackColor = Night.Surface,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
            )

            // ---- Rango ----
            SectionTitle(tr("RANGO DE ASTRÓNOMO"))
            val lit = vm.mapLit
            Text(tr("Sube de rango encendiendo estrellas en tu Mapa estelar: de 1 a 5 por cielo, más cuanto más difícil y grande (llevas {0}).", lit),
                color = Night.Mist, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            val cur = Ranks.index(lit)
            Ranks.all.forEachIndexed { k, r ->
                val reached = k <= cur
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (k == cur) "🔭" else if (reached) "✦" else "·", color = Night.Gold, fontSize = 18.sp,
                        modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                    Text(tr(r.title), color = if (reached) Night.Text else Night.Mist.copy(alpha = 0.7f),
                        fontWeight = if (k == cur) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                    Text(if (r.from == 0) tr("inicio") else "${r.from} ✦", color = Night.Mist, fontSize = 15.sp)
                }
            }

            // ---- Logros por grupo ----
            for (g in Achievements.Group.entries) {
                SectionTitle(tr(g.title).uppercase())
                for (a in Achievements.all.filter { it.group == g }) AchievementRow(a, input, got[a.id], a.id in fresh)
            }

            // ---- Insignias de eventos ----
            SectionTitle(tr("EVENTOS ASTRONÓMICOS"))
            Text(tr("En las fechas de lluvias de meteoros, solsticios, equinoccios y eclipses aparece en la portada un cielo especial. Resuélvelo para guardar su insignia."),
                color = Night.Mist, fontSize = 15.sp)
            val today = vm.todayKey()
            AstroEvents.next(today)?.let {
                Spacer(Modifier.height(6.dp))
                Text(tr("Próximo: {0} {1} · {2}", it.icon, it.shownTitle, dateOfKey(it.startKey)), color = Night.Gold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(6.dp))
            val badges = vm.data.eventsSolved.mapNotNull { AstroEvents.byId(it) }
            if (badges.isEmpty()) Text(tr("Aún no tienes insignias de eventos."), color = Night.Mist, fontSize = 15.sp)
            for (e in badges) {
                Text("${e.icon} ${e.shownTitle} · ${dateOfKey(e.startKey)} ${e.startKey / 10000}", color = Night.Text, fontSize = 16.sp,
                    modifier = Modifier.padding(vertical = 2.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AchievementRow(a: Achievements.Def, input: Achievements.Input, at: Long?, isNew: Boolean) {
    val done = at != null
    val (cur, target) = a.progress(input)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape)
                .background(if (done) Night.Gold.copy(alpha = 0.22f) else Night.Surface)
                .border(1.dp, if (done) Night.Gold else Night.Mist.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(if (done) a.icon else "🔒", fontSize = 20.sp, color = if (done) Night.Text else Night.Mist.copy(alpha = 0.5f)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.name, color = if (done) Night.Text else Night.Mist, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                if (isNew) {
                    Spacer(Modifier.width(6.dp))
                    Text(tr("NUEVO"), color = Night.BgBottom, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(Night.Gold, RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                }
            }
            Text(a.text, color = Night.Mist, fontSize = 15.sp)
            if (done) Text(tr("Ganado el {0}", dateOf(at!!)), color = Night.Gold.copy(alpha = 0.85f), fontSize = 13.sp)
            else if (target > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { cur / target.toFloat() }, color = Night.Gold, trackColor = Night.Surface,
                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                    )
                    Text("  $cur/$target", color = Night.Mist, fontSize = 13.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Estadísticas completas
// ---------------------------------------------------------------------

/** Ordenadas en la v1.10.0: tres pestañas y cada tema en su recuadro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    @Suppress("UNUSED_VARIABLE") val dv = vm.dataVersion
    val d = vm.data
    val recs = d.records
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    PanelScreen(tr("ESTADÍSTICAS"), { vm.goHome() }) {
        SkyTabs(listOf(tr("Resumen"), tr("Calendario"), tr("Tiempos")), tab) { tab = it }
        when (tab) {
            0 -> {
                Panel(tr("TU PROGRESO")) {
                    val clean = recs.count { it.hints == 0 }
                    FigureRow(listOf(
                        "${d.totalSolved}" to tr("cielos resueltos"),
                        (if (recs.isEmpty()) "—" else "${clean * 100 / recs.size}%") to tr("sin pistas"),
                        formatDuration(recs.sumOf { it.timeMs }) to tr("jugando"),
                    ))
                    PanelDivider()
                    FigureRow(listOf(
                        "${vm.shownStreak}" to tr("racha actual"),
                        "${d.bestStreak}" to tr("mejor racha"),
                        "${d.dailySolved.size}" to tr("cielos del día"),
                    ))
                    if (recs.size < d.totalSolved) {
                        PanelDivider()
                        JustifiedText(tr("Los detalles cuentan tus últimos {0} cielos con tiempo guardado.", recs.size), color = Night.Mist, size = 13)
                    }
                }
                Panel(tr("POR DIFICULTAD")) {
                    val top = Difficulty.entries.maxOf { df -> recs.count { it.difficulty == df.label } }
                    for (df in Difficulty.entries) BarLine(df.shown, recs.count { it.difficulty == df.label }, top)
                }
                val modes = recs.groupingBy { modeGroup(it.mode) }.eachCount().toList().sortedByDescending { it.second }
                if (modes.isNotEmpty()) Panel(tr("POR MODO")) {
                    for ((m, k) in modes) BarLine(tr(m), k, modes.first().second)
                }
                Panel(tr("TU COLECCIÓN")) {
                    StatLine(tr("Estrellas fugaces atrapadas"), "${d.shootingCaught}")
                    StatLine(tr("Culturas desbloqueadas"), tr("{0} de {1}", d.unlockedCultures.size, Cultures.all.size))
                    StatLine(tr("Constelaciones completas en el mapa"), "${StarMap.completed(vm.mapLit)}")
                    StatLine(tr("Fichas completas"), "${d.unlockedCards.size}")
                }
            }
            1 -> Panel(tr("CIELO DEL DÍA")) { DailyCalendar(vm) }
            else -> {
                Panel(tr("POR TAMAÑO")) { SizeTable(vm, recs) }
                Panel(tr("TUS TIEMPOS")) {
                    val sizes = recs.map { it.n }.distinct().sorted()
                    if (sizes.isEmpty()) JustifiedText(tr("Resuelve un cielo para ver tus tiempos aquí."), color = Night.Mist, size = 15)
                    else {
                        var size by remember { mutableIntStateOf(sizes.firstOrNull { it == 7 } ?: sizes.last()) }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (n in sizes) Chip("$n×$n", n == size) { size = n } }
                        Spacer(Modifier.height(8.dp))
                        TimesChart(vm, recs.filter { it.n == size }.takeLast(20), d.bestTimes[size])
                    }
                }
            }
        }
    }
}

/** Nombre, barra proporcional y cantidad. */
@Composable
private fun BarLine(label: String, count: Int, top: Int) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {}) {
        Row {
            Text(label, color = Night.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("$count", color = Night.Gold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(Night.Mist.copy(alpha = 0.15f))) {
            if (count > 0) Box(Modifier.fillMaxWidth(count / top.coerceAtLeast(1).toFloat()).height(5.dp).clip(CircleShape).background(Night.Gold.copy(alpha = 0.8f)))
        }
    }
}

private fun modeGroup(mode: String): String = when {
    mode == "Cielo del día" || mode == "Cielo libre" || mode == "Reto" -> mode
    Cultures.all.any { it.title == mode } -> tr("Cielos ancestrales")
    mode.isBlank() -> tr("Otros")
    else -> tr("Eventos astronómicos")
}

private fun formatDuration(ms: Long): String {
    val min = ms / 60000
    return if (min < 60) tr("{0} min", min) else tr("{0} h {1} min", min / 60, min % 60)
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {}) {
        Text(label, color = Night.Text, modifier = Modifier.weight(1f))
        Text(value, color = Night.Gold, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SizeTable(vm: GameViewModel, recs: List<SolveRecord>) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        for ((t, w) in listOf(tr("Tablero") to 1.15f, tr("Cielos") to 1f, tr("Mejor") to 1.15f, tr("Media") to 1.1f, tr("Sin pistas") to 1.1f)) {
            Text(t, color = Night.Mist, fontSize = 13.sp, lineHeight = 15.sp, modifier = Modifier.weight(w), textAlign = TextAlign.Center)
        }
    }
    HorizontalDivider(color = Night.Mist.copy(alpha = 0.18f))
    val sizes = recs.map { it.n }.distinct().sorted()
    if (sizes.isEmpty()) Text("—", color = Night.Mist, modifier = Modifier.padding(vertical = 6.dp))
    for (n in sizes) {
        val list = recs.filter { it.n == n }
        val best = vm.data.bestTimes[n] ?: list.minOf { it.timeMs }
        val avg = list.sumOf { it.timeMs } / list.size
        val clean = list.count { it.hints == 0 } * 100 / list.size
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {
                contentDescription = tr("{0} por {1}: {2} resueltos, mejor {3}, promedio {4}, {5} por ciento sin pistas", n, n, list.size, vm.formatTime(best), vm.formatTime(avg), clean)
            },
        ) {
            Text("${n}×${n}", color = Night.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.15f), textAlign = TextAlign.Center, fontSize = 15.sp, maxLines = 1, softWrap = false)
            Text("${list.size}", color = Night.Text, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 15.sp, maxLines = 1, softWrap = false)
            Text(vm.formatTime(best), color = Night.Gold, modifier = Modifier.weight(1.15f), textAlign = TextAlign.Center, fontSize = 15.sp, maxLines = 1, softWrap = false)
            Text(vm.formatTime(avg), color = Night.Text, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center, fontSize = 15.sp, maxLines = 1, softWrap = false)
            Text("$clean%", color = Night.Text, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center, fontSize = 15.sp, maxLines = 1, softWrap = false)
        }
        if (n != sizes.last()) HorizontalDivider(color = Night.Mist.copy(alpha = 0.18f))
    }
}

/** Barras con los últimos tiempos de un tamaño; la línea punteada es tu récord. */
@Composable
private fun TimesChart(vm: GameViewModel, list: List<SolveRecord>, best: Long?) {
    if (list.isEmpty()) return
    val maxT = list.maxOf { it.timeMs }.coerceAtLeast(1)
    run {
        Column(Modifier.fillMaxWidth()) {
            Canvas(
                Modifier.fillMaxWidth().height(140.dp).semantics {
                    contentDescription = tr("Últimos {0} tiempos: ", list.size) + list.joinToString(", ") { vm.formatTime(it.timeMs) }
                },
            ) {
                val n = list.size
                val slot = size.width / 20f
                val bw = slot * 0.7f
                list.forEachIndexed { k, r ->
                    val h = size.height * (r.timeMs / maxT.toFloat()).coerceIn(0.04f, 1f)
                    val x = (20 - n + k) * slot + (slot - bw) / 2
                    val isBest = best != null && r.timeMs == best
                    drawRoundRect(
                        if (isBest) Night.Gold else if (r.hints == 0) Night.Line.copy(alpha = 0.75f) else Night.Mist.copy(alpha = 0.55f),
                        Offset(x, size.height - h), Size(bw, h), CornerRadius(4f),
                    )
                }
                if (best != null) {
                    val y = size.height - size.height * (best / maxT.toFloat()).coerceIn(0.04f, 1f)
                    drawLine(Night.Gold, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(tr("Tus últimos {0} · más alta = más tiempo · dorada = récord · tenue = con pistas", list.size),
                color = Night.Mist, fontSize = 13.sp)
            Text(tr("Más lento: {0}", vm.formatTime(maxT)) + (best?.let { tr(" · Récord: {0}", vm.formatTime(it)) } ?: ""), color = Night.Text, fontSize = 14.sp)
        }
    }
}

/** Mes con los Cielos del día resueltos marcados; se puede ir a meses anteriores. */
@Composable
private fun DailyCalendar(vm: GameViewModel) {
    var offset by remember { mutableIntStateOf(0) }
    val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -offset) }
    val year = c.get(Calendar.YEAR); val month = c.get(Calendar.MONTH)
    val days = c.getActualMaximum(Calendar.DAY_OF_MONTH)
    val first = c.get(Calendar.DAY_OF_WEEK).let { if (it == Calendar.SUNDAY) 6 else it - 2 } // lunes = 0
    val today = vm.todayKey()
    val solvedInMonth = (1..days).count { (year * 10000 + (month + 1) * 100 + it) in vm.data.dailySolved }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = { if (offset < 24) offset++ }, modifier = Modifier.semantics { contentDescription = tr("Mes anterior") }) {
            Text("‹", color = Night.Gold, fontSize = 22.sp)
        }
        Text("${tr(monthsLong[month])} $year · $solvedInMonth ✦", color = Night.Text, fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        TextButton(onClick = { if (offset > 0) offset-- }, enabled = offset > 0, modifier = Modifier.semantics { contentDescription = tr("Mes siguiente") }) {
            Text("›", color = if (offset > 0) Night.Gold else Night.Mist.copy(alpha = 0.3f), fontSize = 22.sp)
        }
    }
    Row(Modifier.fillMaxWidth()) {
        for (w in tr("L M M J V S D").split(" ")) Text(w, color = Night.Mist, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    }
    val cells = first + days
    for (row in 0 until (cells + 6) / 7) {
        Row(Modifier.fillMaxWidth()) {
            for (col in 0 until 7) {
                val day = row * 7 + col - first + 1
                Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                    if (day in 1..days) {
                        val k = year * 10000 + (month + 1) * 100 + day
                        val solved = k in vm.data.dailySolved
                        Box(
                            Modifier.fillMaxSize().clip(CircleShape)
                                .background(if (solved) Night.Gold.copy(alpha = 0.85f) else Night.Mist.copy(alpha = 0.08f))
                                .then(if (k == today) Modifier.border(2.dp, Night.Gold, CircleShape) else Modifier)
                                .semantics { contentDescription = tr("{0} de {1}: {2}", day, tr(monthsLong[month]), if (solved) tr("resuelto") else tr("sin resolver")) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$day", color = if (solved) Night.BgBottom else Night.Text, fontSize = 13.sp,
                                fontWeight = if (solved) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Ajustes: recordatorio, accesos y "borrar mi progreso"
// ---------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderSettings(vm: GameViewModel) {
    val context = LocalContext.current
    val st = vm.data.settings
    var denied by remember { mutableStateOf(false) }
    // Qué aviso pidió el permiso (0 = Cielo del día, 1 = eventos del cielo, 2 = temáticos).
    var asking by remember { mutableStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.updateSettings { when (asking) { 2 -> it.notices = true; 1 -> it.eventAlerts = true; else -> it.reminder = true } } else denied = true
    }
    fun needsPermission() = Build.VERSION.SDK_INT >= 33 && !com.tuestudio.constelia.notify.Reminders.canNotify(context)
    Spacer(Modifier.height(16.dp))
    Text(tr("AVISOS"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.semantics { heading() })
    // v1.9.0: temáticos. Encendidos ya cuentan el Cielo del día y los eventos, así que los otros dos se ocultan.
    val noticesOn = st.notices && !needsPermission()
    Toggle(tr("Avisos del cielo: hasta 3 al día, a horas sorpresa"), noticesOn) { on ->
        if (on && needsPermission()) { asking = 2; launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        else vm.updateSettings { it.notices = on }
    }
    if (noticesOn) {
        Text(tr("Uno por la mañana, uno por la tarde y uno por la noche: efemérides, constelaciones, la Luna y ciudades donde ya salieron las estrellas."),
            color = Night.Mist, fontSize = 15.sp)
        return
    }
    Toggle(tr("Avisarme del Cielo del día (solo si aún no lo jugué)"), st.reminder) { on ->
        if (on && needsPermission()) { asking = 0; launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        else vm.updateSettings { it.reminder = on }
    }
    Toggle(tr("Avisarme de lluvias de estrellas, eclipses y solsticios (la víspera y el día)"), st.eventAlerts) { on ->
        if (on && needsPermission()) { asking = 1; launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        else vm.updateSettings { it.eventAlerts = on }
    }
    if (st.reminder || st.eventAlerts) {
        Text(tr("Hora de los avisos (de día o de noche)"), color = Night.Mist, fontSize = 15.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (h in listOf(7, 8, 12, 18, 19, 20, 21, 22)) Chip("$h:00", st.reminderHour == h) { vm.updateSettings { it.reminderHour = h } }
        }
        com.tuestudio.constelia.core.AstroEvents.next(vm.todayKey())?.let { e ->
            if (st.eventAlerts) Text(tr("Próximo evento: {0} {1} ({2})", e.icon, e.shownTitle, vm.formatDate(e.startKey)), color = Night.Gold, fontSize = 15.sp)
        }
    }
    if (denied) Text(tr("Android no dio permiso para avisos. Puedes activarlo en Ajustes de Android → Aplicaciones → Constelia → Notificaciones."),
        color = Night.Alert, fontSize = 15.sp)
}

@Composable
fun ProgressLinks(vm: GameViewModel) {
    OutlinedButton(onClick = { vm.screen = Screen.STATS }, modifier = Modifier.fillMaxWidth()) { Text(tr("Ver estadísticas completas"), color = Night.Text) }
    OutlinedButton(onClick = { vm.screen = Screen.ACHIEVEMENTS }, modifier = Modifier.fillMaxWidth()) { Text(tr("Mis logros y rango"), color = Night.Text) }
}

/** "Borrar mi progreso": dos pasos, el segundo pide escribir BORRAR. */
@Composable
fun WipeProgressSection(vm: GameViewModel) {
    val activity = LocalActivity.current
    var step by remember { mutableIntStateOf(0) }
    Spacer(Modifier.height(16.dp))
    Text(tr("TUS DATOS"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.semantics { heading() })
    Text(tr("Todo tu progreso vive solo en este teléfono. Puedes borrarlo aquí cuando quieras."), color = Night.Mist, fontSize = 15.sp)
    OutlinedButton(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Night.Alert.copy(alpha = 0.7f))) { Text(tr("Borrar mi progreso"), color = Night.Alert) }
    if (step == 1) {
        AlertDialog(
            onDismissRequest = { step = 0 }, containerColor = Night.Surface,
            title = { Text(tr("¿Borrar todo?"), color = Night.Text) },
            text = {
                Text(tr("Se borran tus cielos resueltos, rachas, récords, logros, culturas, mapa estelar y ajustes. No se puede deshacer."),
                    color = Night.Text)
            },
            confirmButton = { TextButton(onClick = { step = 2 }) { Text(tr("Continuar"), color = Night.Alert) } },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text(tr("Cancelar"), color = Night.Mist) } },
        )
    }
    if (step == 2) {
        var typed by remember { mutableStateOf("") }
        val ok = typed.trim().equals(tr("BORRAR"), ignoreCase = true)
        AlertDialog(
            onDismissRequest = { step = 0 }, containerColor = Night.Surface,
            title = { Text(tr("Confirma"), color = Night.Text) },
            text = {
                Column {
                    Text(tr("Escribe BORRAR para confirmar. El juego se reiniciará como nuevo."), color = Night.Text)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = typed, onValueChange = { typed = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { if (ok && activity != null) vm.wipeAll(activity) }, enabled = ok,
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Alert, contentColor = Night.BgBottom),
                ) { Text(tr("Borrar todo"), fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text(tr("Cancelar"), color = Night.Mist) } },
        )
    }
}

// ---------------------------------------------------------------------
// v1.5: idioma
// ---------------------------------------------------------------------

/** Selector de idioma en Ajustes. Los nombres van en su propio idioma para encontrarlos siempre. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageSettings(vm: GameViewModel) {
    val activity = LocalActivity.current ?: return
    val chosen = remember { com.tuestudio.constelia.i18n.Language.chosen(activity) }
    Spacer(Modifier.height(8.dp))
    Text(tr("IDIOMA") + " · LANGUAGE", fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.semantics { heading() })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((code, label) in listOf("" to tr("Automático (el del teléfono)"), "es" to "Español", "en" to "English", "pt" to "Português", "fr" to "Français")) {
            Chip(label, chosen == code) { if (chosen != code) vm.changeLanguage(activity, code) }
        }
    }
}

/** v1.5: Google Play Juegos (solo aparece si el juego trae su configuración). */
@Composable
fun PlayGamesSection(vm: GameViewModel) {
    val context = LocalContext.current
    val activity = LocalActivity.current ?: return
    val pg = com.tuestudio.constelia.play.PlayGames
    if (!pg.featuresReady(context)) return
    SectionTitle(tr("GOOGLE PLAY JUEGOS"))
    Text(
        tr("Opcional: compara tus tiempos en las clasificaciones y guarda una copia de tu progreso en tu cuenta para recuperarla en otro teléfono."),
        color = Night.Mist, fontSize = 15.sp,
    )
    if (!pg.signedIn) {
        OutlinedButton(onClick = { pg.signIn(activity) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Conectar con Play Juegos"), color = Night.Text) }
    } else {
        OutlinedButton(onClick = { pg.showLeaderboards(activity) }, modifier = Modifier.fillMaxWidth()) { Text(tr("🏆 Ver clasificaciones"), color = Night.Text) }
        OutlinedButton(onClick = { vm.cloudSave(activity) }, modifier = Modifier.fillMaxWidth()) { Text(tr("☁ Guardar mi progreso en la nube"), color = Night.Text) }
        var confirm by remember { mutableStateOf(false) }
        if (!confirm) {
            OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text(tr("☁ Recuperar mi progreso de la nube"), color = Night.Text) }
        } else {
            Text(tr("Se reemplaza el progreso de este teléfono por la copia de la nube y el juego se reinicia."), color = Night.Gold, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { confirm = false }, modifier = Modifier.weight(1f)) { Text(tr("Cancelar"), color = Night.Text) }
                OutlinedButton(onClick = { confirm = false; vm.cloudRestore(activity) }, modifier = Modifier.weight(1f)) { Text(tr("Recuperar"), color = Night.Gold) }
            }
        }
    }
    if (pg.status.isNotBlank()) Text(pg.status, color = Night.Mist, fontSize = 15.sp)
}
