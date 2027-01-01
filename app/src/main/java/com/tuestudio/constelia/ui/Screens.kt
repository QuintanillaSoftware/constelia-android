package com.tuestudio.constelia.ui

import com.tuestudio.constelia.core.tr
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import com.tuestudio.constelia.audio.SoundPlayer
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tuestudio.constelia.core.AncestralSky
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuestudio.constelia.GameViewModel
import com.tuestudio.constelia.Screen
import com.tuestudio.constelia.ads.AdService
import com.tuestudio.constelia.core.AdPolicy
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.InputMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Serif = Cinzel

@Composable
fun AppRoot(vm: GameViewModel, ads: AdService) {
    val activity = LocalActivity.current

    // Flujo al resolver: 0,7 s de animación -> (intersticial si el contrato lo permite) -> revelación.
    LaunchedEffect(vm.solvedEvent) {
        if (!vm.consumeSolveFlow() || activity == null) return@LaunchedEffect
        delay(AdPolicy.DELAY_AFTER_SOLVE_MS) // nunca un anuncio justo bajo el dedo
        if (AdPolicy.adsAllowed(vm.data.totalSolved)) {
            // Al terminar el 5.º cielo se pide el consentimiento (solo donde la ley lo exige).
            ads.prepare(activity, allowConsentForm = true, mutedAds = vm.data.settings.adsMuted)
        }
        vm.showReveal()
        // Si se terminó con la ayuda de la última estrella, el anuncio va al
        // empezar el próximo cielo (no dos seguidos).
        if (!vm.data.adBeforeNextSky && vm.interstitialAllowedNow()) {
            ads.showInterstitial(activity, "tras_cielo") { impression -> vm.onInterstitialFinished(impression) }
        } else {
            vm.revealReady = true
        }
    }

    // v1.1.0 "Cosmos": un solo reloj, el estado de toques/inclinación y el
    // movimiento reducido (Android sin animaciones o el ajuste "Cielo animado" apagado).
    val cosmos = remember { Cosmos() }
    @Suppress("UNUSED_VARIABLE") val dvMotion = vm.dataVersion
    val context = androidx.compose.ui.platform.LocalContext.current
    val systemReduce = remember(vm.foreground) { systemReducedMotion(context) }
    cosmos.reduce = systemReduce || !vm.data.settings.motion
    val skyTime = rememberSeconds()
    TiltSensor(cosmos, active = vm.foreground && !cosmos.reduce)
    val nav = remember { NavMemory(vm.screen) }

    // v1.8.2: sin el "estirón" de Android al llegar al borde de una lista. Ese efecto,
    // mientras se relaja, hace que la lista se quede con el siguiente toque para
    // "agarrar" el estirón, y el botón que estaba debajo (las redes, al final de la
    // portada; los de arriba al volver a ella) no se enteraba del toque.
    androidx.compose.runtime.CompositionLocalProvider(
        LocalCosmos provides cosmos, LocalSkyTime provides skyTime,
        androidx.compose.foundation.LocalOverscrollFactory provides null,
    ) {
    Box(Modifier.fillMaxSize().background(Night.BgBottom).cosmicTouches(cosmos)) {
        // Cielo vivo detrás de todas las pantallas (más tranquilo en el tablero
        // y cuando la constelación propia está en primer plano).
        @Suppress("UNUSED_VARIABLE") val dvSky = vm.dataVersion
        LivingSky(
            calm = vm.screen == Screen.GAME || vm.screen == Screen.REVEAL || vm.screen == Screen.SHARED || vm.screen == Screen.PROMO || vm.screen == Screen.MAP,
            realTime = vm.data.settings.realSky,
        )
        // Cada pantalla entra con su propia animación: al avanzar llega desde la
        // profundidad (y el cielo salta a la velocidad de la luz); al regresar,
        // vuelve deslizándose desde la izquierda.
        androidx.compose.runtime.key(vm.screen) {
            val back = remember { nav.arrive(vm.screen) }
            remember { if (nav.moved) cosmos.warp(!back) }
            val enter = remember { androidx.compose.animation.core.Animatable(if (cosmos.reduce || !nav.moved) 1f else 0f) }
            LaunchedEffect(Unit) {
                if (enter.value < 1f) enter.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 160f))
            }
            androidx.compose.runtime.CompositionLocalProvider(LocalStagger provides remember { Stagger() }) {
                // v1.8: la entrada se mueve solo al dibujar; la zona táctil de los botones
                // queda siempre en su lugar real (antes, al llegar a una pantalla, los
                // toques fallaban hasta desplazar la pantalla).
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = enter.value.coerceIn(0f, 1f) }.drawWithContent {
                    val v = enter.value
                    if (v >= 1f) { drawContent(); return@drawWithContent }
                    val pivot = Offset(size.width / 2, size.height / 2)
                    if (back) {
                        val sc = 1f + 0.05f * (1f - v)
                        translate(-(1f - v) * 60.dp.toPx(), 0f) { scale(sc, pivot) { this@drawWithContent.drawContent() } }
                    } else {
                        val sc = 0.92f + 0.08f * v
                        translate(0f, (1f - v) * 24.dp.toPx()) { scale(sc, pivot) { this@drawWithContent.drawContent() } }
                    }
                }) {
                    when (vm.screen) {
                        Screen.HOME -> TabletWidth { HomeScreen(vm, ads) }
                        Screen.GAME -> GameScreen(vm, ads)
                        Screen.REVEAL -> TabletWidth { RevealScreen(vm, ads) }
                        Screen.ARCHIVE -> TabletWidth { ArchiveScreen(vm, ads) }
                        Screen.SETTINGS -> TabletWidth { SettingsScreen(vm, ads) }
                        Screen.TUTORIAL -> TutorialScreen(vm)
                        Screen.HOWTO -> TabletWidth { HowToScreen(vm) }
                        Screen.PROFILE -> TabletWidth { ProfileScreen(vm) }
                        Screen.SHARED -> SharedSkyScreen(vm, ads)
                        Screen.RECORDS -> TabletWidth { RecordsScreen(vm) }
                        Screen.SPECIAL -> TabletWidth { SpecialIntroScreen(vm) }
                        Screen.PROMO -> PromoScreen(vm, active = vm.openingDone)
                        Screen.ABOUT -> TabletWidth { AboutScreen(vm) }
                        Screen.PRIVACY -> TabletWidth { PrivacyScreen(vm) }
                        Screen.CREDITS -> TabletWidth { CreditsScreen(vm) }
                        Screen.MAP -> StarMapScreen(vm)
                        Screen.CULTURES -> TabletWidth { CulturesScreen(vm, ads) }
                        Screen.ACHIEVEMENTS -> TabletWidth { AchievementsScreen(vm) }
                        Screen.STATS -> TabletWidth { StatsScreen(vm) }
                    }
                }
            }
        }
        if (vm.debugGallery) GalleryExport { vm.debugGallery = false }
        vm.debugFacts?.let { k ->
            val c = Constellations.byKey(k); val f = SkyFacts.of(k)
            if (c != null && f != null) FactSheetDialog(c, f) { vm.debugFacts = null }
        }
        // Opening de marca cada vez que se abre la app (no al girar la pantalla).
        if (!vm.openingDone) OpeningSplash(active = vm.foreground) { vm.openingDone = true }
        if (vm.loading) {
            Box(Modifier.fillMaxSize().background(Color(0xAA0B1026)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Night.Gold)
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Preparando el cielo…"), color = Night.Text)
                }
            }
        }
        // Encima de todo (sin bloquear toques): ondas de luz y polvo de estrellas.
        TouchFxLayer()
    }
    }
}

/** Recuerda la pantalla anterior para saber si el jugador avanza o regresa. */
private class NavMemory(var current: Screen) {
    var moved = false
    private fun depth(s: Screen) = when (s) {
        Screen.HOME, Screen.PROMO -> 0
        Screen.GAME, Screen.PRIVACY, Screen.CREDITS -> 2
        Screen.REVEAL -> 3
        else -> 1
    }
    /** Devuelve true si es un regreso (a una pantalla menos profunda). */
    fun arrive(s: Screen): Boolean {
        if (s == current) { moved = false; return false }
        val back = depth(s) < depth(current)
        current = s; moved = true
        return back
    }
}

// =====================================================================
// Portada
// =====================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: GameViewModel, ads: AdService) {
    // v1.3.0: portada simplificada. Arriba lo esencial (continuar, Cielo del día y
    // Cielo libre); lo demás vive en accesos que abren su propia pantalla o ventana.
    val activity = LocalActivity.current
    @Suppress("UNUSED_VARIABLE") val dv = vm.dataVersion
    val d = vm.data
    val today = vm.todayKey()
    val (dn, dd, _) = vm.dailyParams(today)
    val dailyDone = today in d.dailySolved
    val dailyInProgress = d.sessions["daily:$today"]?.let { !it.solved } ?: false
    val newbie = d.totalSolved < 3
    // El Cielo libre recuerda el último tamaño y dificultad que se jugó.
    val lastFree = d.sessions["free"]
    // v1.8: solo tamaños y dificultades ya desbloqueados.
    var size by remember { mutableIntStateOf((lastFree?.n?.takeIf { it in 5..10 } ?: if (newbie) 5 else 7).let { n -> (n downTo 5).first { vm.sizeUnlocked(it) } }) }
    var diff by remember { mutableStateOf((lastFree?.puzzle?.difficulty ?: if (newbie) Difficulty.FACIL else Difficulty.MEDIO).let { x -> Difficulty.entries.take(x.ordinal + 1).last { vm.diffUnlocked(it) } }) }
    var lockNote by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var chooseFree by remember { mutableStateOf(false) }
    var challengeOpen by remember { mutableStateOf(false) }
    var clearSkyOpen by remember { mutableStateOf(false) }
    var chestsOpen by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // ---- Cabecera: título, saludo y Ajustes ----
        // Ajustes: un engrane arriba a la derecha (el título queda con todo el ancho).
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .background(Night.Surface.copy(alpha = 0.7f)).clickable { vm.screen = Screen.SETTINGS },
                contentAlignment = Alignment.Center,
            ) { Text("⚙", fontSize = 21.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Ajustes") }) }
        }
        ShimmerTitle("CONSTELIA", 34, Modifier.cosmicEnter())
        Text(
            if (d.playerName.isNotBlank()) tr("Hola, {0} ✦", d.playerName) else tr("Puzle de estrellas"),
            color = if (d.playerName.isNotBlank()) Night.Gold else Night.Mist, textAlign = TextAlign.Center,
        )
        if (d.settings.realSky) {
            // El cielo de fondo sigue la hora real: aquí se dice en qué momento está.
            var skyNow by remember { mutableStateOf(System.currentTimeMillis()) }
            LaunchedEffect(Unit) { while (true) { delay(60_000); skyNow = System.currentTimeMillis() } }
            Text(com.tuestudio.constelia.core.SkyClock.status(skyNow, java.util.TimeZone.getDefault().getOffset(skyNow)),
                color = Night.Mist, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
        }
        // v1.4: rango de astrónomo (toca para ver logros) y actualización lista, si la hay.
        if (d.playerName.isNotBlank()) RankLine(vm, vm.mapLit)
        UpdateReadyBanner()
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("${d.totalSolved}", tr("cielos resueltos"), Modifier.weight(1f).fillMaxHeight())
            StatBox("${vm.shownStreak}", tr("racha diaria"), Modifier.weight(1f).fillMaxHeight())
            StatBox(d.bestTimes.values.minOrNull()?.let { vm.formatTime(it) } ?: "—", tr("mejor tiempo"), Modifier.weight(1f).fillMaxHeight())
        }

        // ---- Seguir donde se quedó (lo primero, si hay una partida a medias) ----
        val active = vm.session
        if (active != null && !active.solved && vm.sessionKey?.startsWith("daily:") == false) {
            Spacer(Modifier.height(12.dp))
            GoldButton(tr("▶ Continuar {0} ({1}×{2})", vm.currentCulture?.shownTitle ?: vm.currentEvent?.shownTitle ?: if (vm.sessionKey == "free") tr("cielo libre") else tr("reto"), active.n, active.n)) {
                vm.continueActive()
            }
        }

        // ---- Cielo del día ----
        Spacer(Modifier.height(14.dp))
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("CIELO DEL DÍA"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(36.dp).clip(CircleShape).clickable {
                        info = tr("La racha diaria sube al resolver el Cielo del día en días seguidos (tu mejor racha: {0}). Los cielos libres suman a tus cielos resueltos y a tus récords.", d.bestStreak)
                    },
                    contentAlignment = Alignment.Center,
                ) { Text("ⓘ", color = Night.Mist, fontSize = 20.sp, modifier = Modifier.semantics { contentDescription = tr("Qué es la racha diaria") }) }
            }
            val todaySize = d.sessions["daily:$today"]?.n ?: if (newbie) 6 else dn
            val todayDiff = d.sessions["daily:$today"]?.puzzle?.difficulty ?: if (newbie) Difficulty.FACIL else dd
            Text("${vm.formatDate(today)} · ${todaySize}×${todaySize} · ${todayDiff.shown}", color = Night.Text)
            if (vm.streakAtRisk) {
                Spacer(Modifier.height(6.dp))
                Surface(color = Night.Surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Night.Gold.copy(alpha = 0.6f))) {
                    Column(Modifier.padding(10.dp)) {
                        Text(tr("Ayer no jugaste: tu racha de {0} días se va a perder.", d.streak), color = Night.Gold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (vm.rewardsFree) tr("Puedes salvarla gratis (una vez por semana).") else tr("Mira un vídeo opcional para salvarla (una vez por semana)."),
                            color = Night.Text, fontSize = 15.sp)
                        OutlinedButton(onClick = {
                            showReward(vm, ads, activity, "streak", { info = it }) {
                                vm.saveStreak(); info = tr("¡Racha salvada! Resuelve el cielo de hoy para que siga creciendo.")
                            }
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(if (vm.rewardsFree) tr("✦ Salvar mi racha") else tr("▶ Salvar mi racha (vídeo)"), color = Night.Gold, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GoldButton(
                when { dailyDone -> tr("Ver cielo resuelto ✓"); dailyInProgress -> tr("Continuar"); else -> tr("Jugar") },
            ) { vm.openDaily(today) }
        }

        // ---- v1.4: evento astronómico (solo en su fecha) ----
        EventCard(vm, vm.dataVersion)

        // ---- Cielo libre: un botón; el tamaño y la dificultad se cambian aparte ----
        Spacer(Modifier.height(12.dp))
        Card {
            Text(tr("CIELO LIBRE"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${size}×${size} · ${diff.shown}", color = Night.Text, modifier = Modifier.weight(1f))
                TextButton(onClick = { chooseFree = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(tr("Cambiar ›"), color = Night.Gold, fontWeight = FontWeight.Medium)
                }
            }
            Text(rewardLine(size, diff), color = Night.Mist, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
            GoldButton(tr("Nuevo cielo")) { vm.openFree(size, diff) }
        }

        // ---- Más: todo lo demás, en accesos compactos ----
        Spacer(Modifier.height(18.dp))
        Text(tr("MÁS PARA EXPLORAR"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Mist, fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
        val lit = vm.mapLit
        val fresh = lit - d.mapSeen.coerceAtMost(lit)
        val curMap = remember(lit) { StarMap.current(lit) }
        val mapNote = if (fresh > 0) "✦ ${if (fresh == 1) tr("1 estrella nueva") else tr("{0} nuevas", fresh)}"
            else "${curMap.cons.shownName}: ${curMap.litOf(lit)}/${curMap.size}"
        val readyChests = vm.chests.size
        val tiles = listOf(
            // v1.8: cofres estelares (se ganan jugando y se abren con un vídeo opcional).
            HomeTile("🧰", tr("Cofres estelares"),
                if (readyChests > 0) "✦ " + (if (readyChests == 1) tr("1 listo para abrir") else tr("{0} listos para abrir", readyChests))
                else tr("{0} de {1} cielos", d.chestProgress, com.tuestudio.constelia.core.Chests.SKIES_PER_CHEST),
                highlight = readyChests > 0) { chestsOpen = true },
            HomeTile("🗺", tr("Mapa estelar"), mapNote, highlight = fresh > 0) { vm.openMap() },
            HomeTile("🏛", tr("Cielos ancestrales"), tr("{0} de {1}", d.unlockedCultures.size, Cultures.all.size)) { vm.screen = Screen.CULTURES },
            HomeTile("🤝", tr("Reto a un amigo"), tr("Juega un código")) { challengeOpen = true },
            HomeTile("🏆", tr("Mejores tiempos"), null) { vm.screen = Screen.RECORDS },
            HomeTile("🗓", tr("Archivo"), tr("Días anteriores")) { vm.screen = Screen.ARCHIVE },
            HomeTile("📖", tr("Cómo se juega"), null) { vm.openHowTo() },
            // v1.4: logros y estadísticas.
            HomeTile("🏅", tr("Logros"), vm.unseenAchievements.let { u ->
                if (u > 0) "✦ ${if (u == 1) tr("1 nuevo") else tr("{0} nuevos", u)}" else tr("{0} de {1}", d.achievements.size, com.tuestudio.constelia.core.Achievements.all.size)
            }, highlight = vm.unseenAchievements > 0) { vm.screen = Screen.ACHIEVEMENTS },
            HomeTile("📊", tr("Estadísticas"), tr("Tu progreso")) { vm.screen = Screen.STATS },
            HomeTile("ℹ️", tr("Acerca de"), tr("Versión {0}", com.tuestudio.constelia.BuildConfig.VERSION_NAME)) { vm.screen = Screen.ABOUT },
        )
        for (row in tiles.chunked(2)) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (t in row) HomeTileView(t, Modifier.weight(1f).fillMaxHeight())
            }
            Spacer(Modifier.height(10.dp))
        }

        // Cielo despejado: una sola línea (solo cuando ya hay anuncios).
        if (AdPolicy.adsAllowed(d.totalSolved)) {
            val left = d.clearSkyUntil - System.currentTimeMillis()
            Surface(
                onClick = { clearSkyOpen = true },
                shape = RoundedCornerShape(14.dp), color = Night.Surface.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    if (left > 0) tr("🌤 Cielo despejado: {0} min sin anuncios", left / 60000 + 1)
                    else tr("🌤 Cielo despejado: gana tiempo sin anuncios ›"),
                    color = Night.Text, fontSize = 15.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }

        // ---- La web y las redes del estudio, como una constelación ----
        Spacer(Modifier.height(14.dp))
        Panel { SocialConstellation(Modifier.fillMaxWidth()) }

        // ---- Pie: una línea ----
        Spacer(Modifier.height(14.dp))
        Text(tr("Un juego de Quintanilla Software"), color = Night.Mist, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
    }

    if (chooseFree) {
        AlertDialog(
            onDismissRequest = { chooseFree = false },
            containerColor = Night.Surface,
            title = { Text(tr("CIELO LIBRE"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Tamaño"), color = Night.Mist)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 5..10) {
                            if (vm.sizeUnlocked(s)) Chip("$s×$s", size == s) { size = s; lockNote = null }
                            else Chip("🔒 $s×$s", false) {
                                lockNote = tr("Gana un cielo de {0}×{1} para abrir {2}×{3}.", s - 1, s - 1, s, s)
                            }
                        }
                    }
                    Text(tr("Dificultad"), color = Night.Mist)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (x in Difficulty.entries) {
                            if (vm.diffUnlocked(x)) Chip(x.shown, diff == x) { diff = x; lockNote = null }
                            else Chip("🔒 ${x.shown}", false) {
                                lockNote = tr("Gana un cielo {0} para abrir {1}.", com.tuestudio.constelia.core.SkyRewards.diffNeeded(x)?.shown ?: "", x.shown)
                            }
                        }
                    }
                    lockNote?.let { Text(it, color = Night.Alert, fontSize = 15.sp) }
                    Spacer(Modifier.height(4.dp))
                    Text(tr("Qué ganas"), color = Night.Mist)
                    Text(rewardLine(size, diff), color = Night.Gold, fontSize = 16.sp)
                    RewardTable(size, diff)
                }
            },
            confirmButton = {
                Button(onClick = { chooseFree = false; vm.openFree(size, diff) },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom)) {
                    Text(tr("Jugar {0}×{1}", size, size), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { chooseFree = false; lockNote = null }) { Text(tr("Listo"), color = Night.Mist) } },
        )
    }

    if (challengeOpen) {
        var code by remember { mutableStateOf("") }
        var codeError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { challengeOpen = false },
            containerColor = Night.Surface,
            title = { Text(tr("RETO A UN AMIGO"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold) },
            text = {
                Column {
                    Text(tr("Escribe el código que te enviaron (ej. CNST-8K3F-27). Al terminar un cielo puedes compartir el tuyo."),
                        color = Night.Mist, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = code, onValueChange = { code = it.uppercase(); codeError = false },
                        singleLine = true, isError = codeError, label = { Text(tr("Código")) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (codeError) Text(tr("Ese código no es válido."), color = Night.Alert, fontSize = 16.sp)
                }
            },
            confirmButton = {
                Button(onClick = { if (vm.openChallenge(code)) challengeOpen = false else codeError = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom)) {
                    Text(tr("Jugar este cielo"), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { challengeOpen = false }) { Text(tr("Cancelar"), color = Night.Mist) } },
        )
    }

    if (chestsOpen) ChestsDialog(vm, ads, activity, onInfo = { info = it }) { chestsOpen = false }

    // v1.9.0: una sola vez, tras el 2.º cielo: ¿quiere los avisos temáticos?
    if (vm.shouldAskNotify && !chestsOpen && !clearSkyOpen && !chooseFree && !challengeOpen && info == null) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val perm = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        ) { ok -> vm.answerNotify(ok) }
        CosmicDialog(
            title = tr("¿TE AVISO DEL CIELO?"),
            onDismiss = { vm.answerNotify(false) },
            art = { t, burst -> meteorArt(t, burst) },
            primary = tr("✦ Sí, avísame"),
            onPrimary = {
                if (android.os.Build.VERSION.SDK_INT >= 33 && !com.tuestudio.constelia.notify.Reminders.canNotify(ctx))
                    perm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else vm.answerNotify(true)
            },
            secondary = tr("Ahora no"),
        ) {
            CosmicText(tr("El cielo tiene algo que contarte cada día. Hasta 3 avisos, a horas sorpresa: uno por la mañana, uno por la tarde y uno por la noche."))
            CosmicPerks(listOf("🌍" to tr("Cielos del mundo"), "📖" to tr("Mitos y datos"), "☄" to tr("Lluvias de estrellas")))
            CosmicText(tr("Apágalos cuando quieras en Ajustes ⚙."), Night.Mist, 14)
        }
    }

    if (clearSkyOpen) {
        val left = d.clearSkyUntil - System.currentTimeMillis()
        CosmicDialog(
            title = tr("CIELO DESPEJADO"),
            onDismiss = { clearSkyOpen = false },
            art = { t, burst -> clearSkyArt(t, burst) },
            primary = tr("▶ Vídeo: 15 min sin anuncios"),
            onPrimary = {
                clearSkyOpen = false
                if (activity != null) ads.showRewarded(activity, "cielo_despejado") { r ->
                    when (r) {
                        AdService.RewardResult.EARNED -> { vm.grantClearSky(AdPolicy.CLEAR_SKY_VIDEO_MS); info = tr("¡Listo! 15 minutos de cielo despejado.") }
                        AdService.RewardResult.CLOSED_EARLY -> info = tr("El vídeo se cerró antes del final. No pasa nada.")
                        AdService.RewardResult.UNAVAILABLE -> {
                            vm.grantClearSky(AdPolicy.CLEAR_SKY_VIDEO_MS)
                            info = tr("El anuncio falló; la recompensa va por nuestra cuenta. 15 minutos de cielo despejado.")
                        }
                    }
                }
            },
            secondary = tr("Ahora no"),
        ) {
            if (left > 0) CosmicText(tr("Sin anuncios entre cielos durante {0} min más.", left / 60000 + 1), Night.Gold, 16, bold = true)
            CosmicText(tr("Gana tiempo sin anuncios: resuelve el cielo del día sin pistas o mira un vídeo opcional (15 min cada uno). Como máximo se guardan 15 minutos."))
        }
    }

    info?.let { msg -> CosmicNotice(msg) { info = null } }
}

/** Acceso de la portada: icono, nombre y (opcional) una nota corta de estado. */
internal class HomeTile(val icon: String, val label: String, val note: String?, val highlight: Boolean = false, val onClick: () -> Unit)

@Composable
internal fun HomeTileView(t: HomeTile, modifier: Modifier) {
    Surface(
        onClick = t.onClick, modifier = modifier.heightIn(min = 64.dp).cosmicEnter().cosmicCard(14.dp),
        shape = RoundedCornerShape(14.dp), color = Night.Surface.copy(alpha = 0.85f),
        border = BorderStroke(if (t.highlight) 1.5.dp else 1.dp, Night.Gold.copy(alpha = if (t.highlight) 0.95f else 0.4f)),
    ) {
        // Icono arriba y texto debajo: los nombres largos caben enteros aun con letra grande.
        Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Text(t.icon, fontSize = 22.sp)
            Text(t.label, color = Night.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp,
                maxLines = 2, textAlign = TextAlign.Center)
            t.note?.let {
                Text(it, color = if (t.highlight) Night.Gold else Night.Mist, fontSize = 13.sp, lineHeight = 16.sp,
                    maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Cielos ancestrales en su propia pantalla (antes era una tarjeta larga en la portada). */
@Composable
fun CulturesScreen(vm: GameViewModel, ads: AdService) {
    BackHandler { vm.goHome() }
    var info by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Text(tr("CIELOS ANCESTRALES"), fontFamily = Cinzel, letterSpacing = 3.sp, color = Night.Text)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            AncestralCard(vm, ads, showTitle = false) { info = it }
            Spacer(Modifier.height(24.dp))
        }
    }
    info?.let { msg -> CosmicNotice(msg) { info = null } }
}

// =====================================================================
// Pantalla de juego (SIN anuncios, contrato punto 2)
// =====================================================================

@Composable
fun GameScreen(vm: GameViewModel, ads: AdService) {
    val activity = LocalActivity.current
    val s = vm.session ?: return
    BackHandler { if (!vm.autoSolving) vm.goHome() }
    // El cielo anterior se terminó con ayuda: anuncio antes de empezar este.
    LaunchedEffect(s, vm.preSkyAdPending) {
        if (!vm.preSkyAdPending) return@LaunchedEffect
        if (activity == null) { vm.onPreSkyAdFinished(false); return@LaunchedEffect }
        if (!vm.claimPreSkyAd()) return@LaunchedEffect
        delay(400)
        ads.showInterstitial(activity, "antes_de_cielo") { impression -> vm.onPreSkyAdFinished(impression) }
    }
    val key = vm.sessionKey ?: ""
    val title = when {
        key.startsWith("daily:") -> tr("CIELO DEL DÍA")
        key == "challenge" -> tr("RETO")
        vm.currentCulture != null -> vm.currentCulture!!.shownShort.uppercase()
        vm.currentEvent != null -> vm.currentEvent!!.shownTitle.uppercase()
        else -> tr("CIELO LIBRE")
    }
    val theme = vm.boardTheme
    // Leer boardVersion hace que esta pantalla se actualice en cada toque.
    val version = vm.boardVersion
    var timeText by remember { mutableStateOf(vm.formatTime(s.elapsedMs)) }
    LaunchedEffect(s) { while (true) { timeText = vm.formatTime(s.elapsedMs); delay(500) } }
    val hint = vm.hintState
    val touchExploration = rememberTouchExploration()
    LaunchedEffect(touchExploration) { vm.autoCatch = touchExploration }

    BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
    // El tablero manda: el panel de abajo nunca ocupa más del 42 % de la pantalla
    // (si no cabe, se desliza), así la letra grande no achica el tablero.
    val panelMax = maxHeight * 0.42f
    // v1.4: en horizontal o en tableta (ancho de 600 dp o más y mayor que el alto), el
    // tablero va a la izquierda y el panel a la derecha. En un teléfono vertical, igual que antes.
    val wide = maxWidth > maxHeight && maxWidth >= 600.dp
    val top: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (!vm.autoSolving) vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            theme?.let { CultureEmblem(it, Modifier.size(30.dp)); Spacer(Modifier.width(6.dp)) }
            Text(title, fontFamily = Serif, letterSpacing = 1.sp, fontSize = 19.sp, maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis, color = Night.Text, modifier = Modifier.weight(1f))
            if (!vm.data.settings.zen) Text("⏱ $timeText", color = Night.Gold, fontSize = 20.sp,
                modifier = Modifier.semantics { contentDescription = tr("Tiempo {0}", timeText) })
            TextButton(onClick = { vm.openHowTo() }) { Text("?", fontSize = 20.sp, color = Night.Gold, modifier = Modifier.semantics { contentDescription = tr("Cómo se juega") }) }
        }
        val sub = buildString {
            if (key.startsWith("daily:")) append(vm.formatDate(key.removePrefix("daily:").toInt())).append(" · ")
            append("${s.n}×${s.n} · ${s.puzzle.difficulty.shown}")
            if (key.startsWith("daily:")) append(tr(" · racha {0} ✦", vm.shownStreak))
            val rec = vm.data.bestTimes[s.n]
            if (!vm.data.settings.zen) {
                if (rec != null) append(tr(" · récord {0}", vm.formatTime(rec))) else append(tr(" · ¡lo más rápido posible!"))
            }
        }
        Text(sub, color = Night.Mist, fontSize = 16.sp, maxLines = 2, modifier = Modifier.padding(start = 12.dp))

        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
          val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
          Box {
            Board(
                session = s,
                version = version,
                selectedCell = vm.selectedCell,
                highlight = vm.data.settings.highlight,
                hintFocus = if (hint != null) hint.hint.focus else emptyList(),
                hintCell = if (vm.autoCell >= 0) vm.autoCell else if (hint != null && (hint.level >= 3 || hint.hint.isError)) hint.hint.cell else -1,
                errorCell = vm.errorCell,
                onTap = { i, long -> vm.onCellTap(i, long) },
                onDragStart = { vm.onDragStart(it) },
                onDragOver = { vm.onDragOver(it) },
                onDragEnd = { vm.onDragEnd() },
                theme = theme,
                onTapAt = { x, y ->
                    vm.tryCatchShootingStar(x, y).also {
                        if (it) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    }
                },
            )
            // v1.8: lo que señala la pista parpadea con contraste fuerte y la casilla exacta late.
            HintPulseLayer(
                focus = if (hint != null) hint.hint.focus else emptyList(),
                cell = if (vm.autoCell >= 0) vm.autoCell else if (hint != null && (hint.level >= 3 || hint.hint.isError)) hint.hint.cell else -1,
                n = s.n, insetFrac = boardInsetFrac(theme), motion = vm.data.settings.motion,
                modifier = Modifier.matchParentSize(),
            )
            // Cielo reactivo: titileos, nubes y estrella fugaz por encima del tablero.
            BoardFxLayer(vm.fx, s.n, boardInsetFrac(theme), Modifier.matchParentSize())
            // v1.4: con TalkBack, casillas que se pueden recorrer y tocar (sin TalkBack no hay nada).
            if (touchExploration && !vm.autoSolving && !vm.preSkyAdPending) {
                BoardA11yLayer(s, version, boardInsetFrac(theme), theme != null, vm.selectedCell, Modifier.matchParentSize()) { i, long -> vm.onCellTap(i, long) }
            }
            if (vm.preSkyAdPending) {
                // Mientras llega el anuncio de entrada, el cielo queda tapado y el reloj quieto.
                Box(Modifier.matchParentSize().background(Night.BgBottom.copy(alpha = 0.92f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center) {
                    Text(tr("Un anuncio y empezamos ✦"), color = Night.Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            }
          }
        }

    }
    val panel: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        if (hint != null) {
            Surface(color = Night.Surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    // v1.8: en palabras sencillas: dónde mirar → por qué → qué hacer.
                    val h = hint.hint
                    val where = h.where.ifBlank { null }
                    if (hint.level >= 3 || h.isError) Text(h.action, color = Night.Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            hint.level == 1 && h.isError -> if (where != null) tr("👀 Algo no encaja en lo que parpadea: {0}.", where) else tr("👀 Algo no encaja en lo que parpadea.")
                            hint.level == 1 -> if (where != null) tr("👀 Mira lo que parpadea: {0}.", where) else tr("👀 Mira lo que parpadea.")
                            else -> h.explanation
                        },
                        color = Night.Text, fontSize = 17.sp,
                    )
                    Row {
                        if (hint.level < 3) TextButton(onClick = { vm.requestHint() }) {
                            Text(if (hint.level == 1) tr("¿Por qué?") else tr("Muéstrame la casilla"), color = Night.Gold)
                        }
                        TextButton(onClick = { vm.dismissHint() }) { Text(tr("Cerrar"), color = Night.Mist) }
                    }
                }
            }
        } else if (vm.offerRescue) {
            RescueCard(vm, ads, activity)
        } else {
            val placed = s.cells.count { it == com.tuestudio.constelia.core.Cell.STAR }
            val clash = s.conflicts().isNotEmpty()
            Text(
                tr("✦ {0} de {1} estrellas", placed, s.n),
                color = Night.Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                when {
                    vm.message != null -> vm.message!!
                    clash -> tr("Las estrellas en rojo rompen una regla: comparten fila, columna o zona, o se tocan.")
                    else -> tr("Falta{0} {1}: una por fila, columna y zona, sin tocarse.", if (s.n - placed == 1) "" else "n", s.n - placed)
                },
                color = if (clash && vm.message == null) Night.Alert else Night.Mist,
                fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Spacer(Modifier.height(8.dp))

        // Selector de modo explícito (ficha v2.1): evita marcar una cosa por otra.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ModeButton(tr("✦ Estrella"), vm.mode == InputMode.STAR, Modifier.weight(1.1f)) { vm.mode = InputMode.STAR }
            ModeButton(tr("✕ Marca X"), vm.mode == InputMode.X, Modifier.weight(1.1f)) { vm.mode = InputMode.X }
            ModeButton(tr("✎ Nota"), vm.mode == InputMode.PENCIL, Modifier.weight(0.9f)) { vm.mode = InputMode.PENCIL }
        }
        Text(
            when (vm.mode) {
                InputMode.STAR -> tr("Toca una celda para poner o quitar una estrella.")
                InputMode.X -> tr("Marca con X donde seguro NO va estrella. Arrastra el dedo para marcar varias.")
                InputMode.PENCIL -> tr("Pon un puntito de \"quizá aquí\". Es solo una nota: no cuenta.")
                InputMode.CYCLE -> tr("Cada toque cambia: vacía → X → estrella.")
            },
            color = Night.Text, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            RoundTool("↶", tr("Deshacer"), s.canUndo(), Modifier.weight(1f)) { vm.undo() }
            RoundTool("↷", tr("Rehacer"), s.canRedo(), Modifier.weight(1f)) { vm.redo() }
            RoundTool("?", if (vm.data.starHints > 0) tr("Pista ☄{0}", vm.data.starHints) else tr("Pista"), modifier = Modifier.weight(1f)) { vm.message = null; vm.requestHint() }
            VerifyTool(vm.data.verifyStars, vm.data.verifyUses, Modifier.weight(1f)) { vm.verify() }
        }
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = { vm.clearX() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(tr("Borrar mis X"), color = Night.Mist, fontSize = 16.sp, maxLines = 1) }
            TextButton(onClick = { vm.clearPencil() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(tr("Borrar notas"), color = Night.Mist, fontSize = 16.sp, maxLines = 1) }
        }
        Text(
            tr("Sin anuncios aquí · se guarda en cada toque"),
            color = Night.Mist, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        }
    if (wide) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) { top() }
            Spacer(Modifier.width(16.dp))
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) { panel() }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
            top()
            Column(Modifier.fillMaxWidth().heightIn(max = panelMax).verticalScroll(rememberScrollState())) { panel() }
        }
    }
    }

    // v1.10: una sola vez, para quien ya jugaba o se saltó las reglas (el reloj espera).
    if (vm.verifyIntro && !vm.preSkyAdPending) {
        CosmicDialog(
            title = tr("ATRAPA ESTRELLAS FUGACES"),
            onDismiss = { vm.closeVerifyIntro() },
            art = { t, burst -> meteorArt(t, burst) },
            primary = tr("¡A atraparlas!"), onPrimary = { vm.closeVerifyIntro() }, secondary = null,
        ) {
            CosmicText(tr("Mientras juegas, cruzan estrellas fugaces por el tablero. Tócalas antes de que se vayan."))
            CosmicPerks(listOf("🌠" to tr("Atrapa {0}", 5), "✓" to tr("Activa Verificar"), "🔎" to tr("Revisa tu cielo")))
            CosmicText(tr("Verificar empieza dormido: cada 5 estrellas te dan un uso. Lo que juntes se guarda para el próximo cielo."), Night.Mist, 15)
        }
    }

    if (vm.offerRewardedHint) {
        // v1.8: ventana temática (telescopio animado, cielo vivo, Cinzel y botones dorados).
        val close = { vm.offerRewardedHint = false }
        CosmicDialog(
            title = tr("¿OTRA PISTA?"),
            onDismiss = close,
            art = { t, burst -> telescopeArt(t, burst) },
            primary = tr("▶ Ver vídeo · 1 pista"),
            onPrimary = {
                vm.offerRewardedHint = false
                if (activity != null) ads.showRewarded(activity, "pista") { r ->
                    when (r) {
                        AdService.RewardResult.EARNED -> vm.giveNewHint()
                        AdService.RewardResult.CLOSED_EARLY -> vm.message = tr("El vídeo se cerró antes del final.")
                        AdService.RewardResult.UNAVAILABLE -> {
                            vm.giveNewHint(); vm.message = tr("El anuncio falló; la pista va por nuestra cuenta.")
                        }
                    }
                }
            },
            secondary = tr("Ahora no, sigo yo"),
        ) {
            CosmicText(tr("El telescopio del astrónomo puede mostrarte el camino. Ya usaste la pista gratis de este cielo: con un vídeo opcional te doy otra."))
            CosmicPerks(listOf("👀" to tr("Dónde mirar"), "💡" to tr("Por qué"), "⭐" to tr("La casilla exacta")))
            CosmicText(tr("☄ Gana pistas abriendo cofres y resolviendo cielos difíciles sin pistas"), Night.Mist, 14)
        }
    }
}

// =====================================================================
// Revelación de la constelación (momento firma)
// =====================================================================

@Composable
fun RevealScreen(vm: GameViewModel, ads: AdService) {
    val activity = LocalActivity.current
    val s = vm.session ?: return
    BackHandler { vm.goHome() }
    val code = s.puzzle.code
    val theme = vm.currentCulture
    val shapes = vm.boardTheme
    val cons = remember(code) { vm.constellationFor(s) }
    val n = s.n
    val starCells = remember(code) { (0 until n).map { r -> r * n + s.puzzle.solution[r] } }
    // Fases: 1) se encienden una por una  2) palpitan ~3 s  3) vuelan a la constelación  4) líneas
    val light = remember(code) { Animatable(0f) }
    val beat = remember(code) { Animatable(0f) }
    val fly = remember(code) { Animatable(0f) }
    val lines = remember(code) { Animatable(0f) }
    val clock = rememberSpaceClock(2400)
    val revealStyles = remember(s.puzzle) { regionStyles(n, s.puzzle.regions) }
    val scope = rememberCoroutineScope()
    // Red de seguridad: si un anuncio se cuelga sin avisar, la revelación no se queda esperando.
    LaunchedEffect(Unit) { delay(8000); vm.revealReady = true }
    DisposableEffect(Unit) { onDispose { SoundPlayer.stopAmbient() } }
    LaunchedEffect(vm.revealReady) {
        if (!vm.revealReady) return@LaunchedEffect
        // Cada estrella suena como una campanita al encenderse (escala que sube).
        for (k in light.value.toInt() until n) {
            SoundPlayer.chime(k, 0.40)
            light.animateTo(k + 1f, tween(380, easing = LinearEasing))
        }
        // Las estrellas empiezan a palpitar: sonido de "activación".
        SoundPlayer.activation()
        beat.animateTo(1f, tween(3000, easing = LinearEasing))
        // La constelación cobra vida: fondo musical suave mientras se muestra.
        SoundPlayer.startAmbient(code.hashCode())
        fly.animateTo(1f, tween(1600))
        lines.animateTo(1f, tween(1500, easing = LinearEasing))
    }
    val done = lines.value >= 1f
    // v1.4: reseña de Google Play (una sola vez, tras el 5.º cielo sin pistas).
    ReviewRequest(vm, done)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(if (theme != null) tr("¡{0} RESUELTO!", theme.shownTitle.uppercase()) else tr("¡CIELO RESUELTO!"), fontFamily = Serif,
                letterSpacing = 3.sp, color = theme?.star ?: Night.Gold, fontSize = 20.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            Canvas(
                Modifier.fillMaxWidth(0.86f).aspectRatio(1f).padding(8.dp).clickable {
                    // Se puede saltar la animación.
                    if (!done) SoundPlayer.startAmbient(code.hashCode())
                    scope.launch { light.snapTo(n.toFloat()); beat.snapTo(1f); fly.snapTo(1f); lines.snapTo(1f) }
                },
            ) {
                val w = size.width
                val cs = w / n
                val f = fly.value
                val t = clock.value
                // El tablero se desvanece mientras las estrellas despegan.
                if (f < 1f) {
                    for (i in 0 until n * n) {
                        val col = Night.regionColors[revealStyles[s.puzzle.regions[i]]]
                        drawRoundRect(
                            col.copy(alpha = 0.22f * (1f - f)),
                            Offset((i % n) * cs + 2, (i / n) * cs + 2), androidx.compose.ui.geometry.Size(cs - 4, cs - 4),
                            androidx.compose.ui.geometry.CornerRadius(6f),
                        )
                    }
                }
                val pts = cons.points.map { (x, y) -> Offset(x * w, y * w) }
                // Líneas de la constelación.
                val drawn = lines.value * cons.lines.size
                cons.lines.forEachIndexed { k, (a, b) ->
                    val p = (drawn - k).coerceIn(0f, 1f)
                    if (p > 0f) drawLine(Night.Line.copy(alpha = 0.8f), pts[a], pts[a] + (pts[b] - pts[a]) * p, 2.dp.toPx(), StrokeCap.Round)
                }
                val pulse = if (beat.value in 0.001f..0.999f) 1f else 0.4f
                for (k in starCells.indices) {
                    val i = starCells[k]
                    val from = Offset((i % n) * cs + cs / 2, (i / n) * cs + cs / 2)
                    val target = if (k < pts.size) pts[k] else from
                    val pos = from + (target - from) * f
                    val lit = (light.value - k).coerceIn(0f, 1f)
                    val alpha = if (k < pts.size) 1f else 1f - f
                    if (lit <= 0f) {
                        drawStar(pos, cs * 0.28f, Night.Mist.copy(alpha = 0.5f), glow = false)
                    } else {
                        // Destello al encenderse: el halo crece y se asienta.
                        val flash = 1f + (1f - lit) * 1.2f
                        val r = (cs * 0.30f * (1f - f) + 10.dp.toPx() * f) * flash
                        revealStar(pos, r, t + k * 0.9f, pulse, alpha * lit, shapes)
                    }
                }
                // Estrellas de la constelación que no venían del tablero: aparecen al final.
                for (k in starCells.size until pts.size) revealStar(pts[k], 10.dp.toPx(), t + k * 0.9f, 0.4f, f, shapes)
            }
            if (done) {
                // v1.10: tres recuadros en orden: qué lograste, qué ganaste y qué constelación es.
                Text(cons.shownName, fontFamily = Serif, fontSize = 28.sp, lineHeight = 34.sp, color = Night.Text, textAlign = TextAlign.Center)
                Text(cons.shownPopular, color = Night.Gold, fontSize = 16.sp, textAlign = TextAlign.Center)
                Column(Modifier.padding(top = PanelGap, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(PanelGap)) {
                    Panel(tr("TU RESULTADO")) {
                        FigureRow(listOf(
                            vm.formatTime(s.elapsedMs) to tr("tiempo"),
                            "${n}×${n}" to s.puzzle.difficulty.shown,
                            (if (s.hintsUsed == 0) "✨" else "${s.hintsUsed}") to (if (s.hintsUsed == 0) tr("sin pistas") else tr("pistas usadas")),
                        ))
                        val best = vm.data.bestTimes[n]
                        if (vm.lastSolveWasRecord || best != null || vm.lastSolveWasDaily) PanelDivider()
                        if (vm.lastSolveWasRecord) IconLine("⏱", tr("¡NUEVO RÉCORD en {0}×{1}! ⏱✨", n, n).replace(" ⏱✨", ""), Night.Gold)
                        else best?.let { IconLine("⏱", tr("Tu récord en {0}×{1}: {2}. ¿Puedes bajarlo?", n, n, vm.formatTime(it)), Night.Mist) }
                        if (vm.lastSolveWasDaily) IconLine("🔥", tr("Racha diaria: {0} ✦", vm.data.streak))
                        vm.lastPromotion?.let { up ->
                            if (vm.sessionKey == "free") IconLine("⚡", tr("⚡ ¡Vas volando! Dos cielos rápidos y sin pistas: el siguiente sube a {0}.", up.shown).removePrefix("⚡ "), Night.Gold)
                        }
                    }
                    Panel(tr("TUS RECOMPENSAS")) {
                        vm.lastEarned?.let { EarnedNote(it) }
                        vm.lastUnlockedCulture?.let { IconLine("🔓", tr("🔓 ¡Desbloqueaste el {0}! Ya está en tu colección.", it.shownTitle).removePrefix("🔓 "), it.star) }
                        ChestNote(vm)
                        NewAchievementsNote(vm, vm.lastNewAchievements)
                        vm.lastLitStar?.let { ls -> LitStarNote(ls) { vm.openMap() } }
                    }
                    Panel(tr("LA CONSTELACIÓN"), align = Alignment.CenterHorizontally) {
                        JustifiedText(cons.shownNote)
                        FactSheetLink(vm, ads, cons)
                    }
                    Text(tr("Código del cielo: {0}", code), color = Night.Mist, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            } else {
                Text(tr("Toca el cielo para saltar la animación"), color = Night.Mist, fontSize = 15.sp)
            }
            }
            Spacer(Modifier.height(8.dp))
            // Dos botones del mismo ancho: con letra grande ninguno se aplasta.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, vm.shareText()) }
                    activity?.startActivity(Intent.createChooser(send, tr("Compartir o retar a un amigo")))
                }, modifier = Modifier.weight(1f).heightIn(min = 54.dp)) { Text(tr("Compartir / Retar"), color = Night.Text, textAlign = TextAlign.Center) }
                val up = vm.lastPromotion
                GoldButton(
                    when {
                        vm.sessionKey == "free" && up != null -> tr("Subir a {0} ⚡", up.shown)
                        vm.sessionKey == "free" -> tr("Siguiente cielo")
                        else -> tr("Inicio")
                    }, Modifier.weight(1f),
                ) { vm.nextAfterReveal() }
            }
            // v1.8: subir de nivel nunca es obligatorio.
            if (done && vm.sessionKey == "free" && vm.lastPromotion != null) {
                TextButton(onClick = { vm.stayAtLevel() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(tr("Quedarme en {0}", s.puzzle.difficulty.shown), color = Night.Mist, fontSize = 16.sp)
                }
            }
        }
    }
}

// =====================================================================
// Archivo de cielos (últimos 30 días, offline gracias a semillas deterministas)
// =====================================================================

@Composable
fun ArchiveScreen(vm: GameViewModel, ads: AdService) {
    val activity = LocalActivity.current
    BackHandler { vm.goHome() }
    @Suppress("UNUSED_VARIABLE") val dv = vm.dataVersion
    var info by remember { mutableStateOf<String?>(null) }
    info?.let { msg -> CosmicNotice(msg) { info = null } }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Text(tr("ARCHIVO DE CIELOS"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Text)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            for (off in 0 until vm.data.archiveDays) {
                val k = vm.todayKey(off)
                val (n, d, _) = vm.dailyParams(k)
                val done = k in vm.data.dailySolved
                Row(
                    Modifier.fillMaxWidth().clickable { vm.openDaily(k) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (off == 0) tr("Hoy · {0}", vm.formatDate(k)) else vm.formatDate(k), color = Night.Text, modifier = Modifier.weight(1f))
                    Text("${n}×${n} ${d.shown}", color = Night.Mist, fontSize = 16.sp)
                    Text(if (done) "  ✦" else "   ", color = Night.Gold)
                }
                HorizontalDivider(color = Night.Surface)
            }
            if (vm.data.archiveDays < com.tuestudio.constelia.core.Rewards.ARCHIVE_MAX_DAYS) {
                Spacer(Modifier.height(12.dp))
                Card {
                    Text(tr("REVIVE MÁS CIELOS"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold)
                    Text(tr("Tienes {0} días de cielos del día. Desbloquea 30 días más hacia atrás, para siempre (hasta un año).", vm.data.archiveDays),
                        color = Night.Mist, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        showReward(vm, ads, activity, "archive", { info = it }) { vm.extendArchive(); info = tr("¡Listo! Ya puedes jugar {0} días de cielos pasados.", vm.data.archiveDays) }
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(if (vm.rewardsFree) tr("✦ +30 días de cielos") else tr("▶ +30 días de cielos (vídeo)"), color = Night.Gold, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        AdBanner(enabled = AdPolicy.adsAllowed(vm.data.totalSolved) && ads.sdkReady)
    }
}

// =====================================================================
// Ajustes, estadísticas y contrato de anuncios
// =====================================================================

@Composable
fun SettingsScreen(vm: GameViewModel, ads: AdService) {
    val activity = LocalActivity.current
    BackHandler { vm.goHome() }
    @Suppress("UNUSED_VARIABLE") val dv = vm.dataVersion
    val st = vm.data.settings
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { vm.goHome() }) { Text("‹", fontSize = 26.sp, color = Night.Text, modifier = Modifier.semantics { contentDescription = tr("Volver") }) }
            Text(tr("AJUSTES"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Text)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Jugador: {0}", vm.data.playerName), color = Night.Text, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.screen = Screen.PROFILE }) { Text(tr("Cambiar"), color = Night.Gold) }
            }
            // v1.5: idioma del juego.
            LanguageSettings(vm)
            Toggle(tr("Auto-X al poner una estrella"), st.autoX) { v -> vm.updateSettings { it.autoX = v } }
            Toggle(tr("Resaltar fila, columna y región"), st.highlight) { v -> vm.updateSettings { it.highlight = v } }
            Toggle(tr("Modo Zen (sin cronómetro)"), st.zen) { v -> vm.updateSettings { it.zen = v } }
            Toggle(tr("Sonidos y música de las estrellas"), st.sound) { v -> vm.updateSettings { it.sound = v } }
            Toggle(tr("Cielo según la hora real (día, crepúsculo y noche)"), st.realSky) { v -> vm.updateSettings { it.realSky = v } }
            Toggle(tr("Cielo animado y efectos (apágalo si el movimiento te molesta)"), st.motion) { v -> vm.updateSettings { it.motion = v } }
            Toggle(tr("Anuncios en silencio"), st.adsMuted) { v -> vm.updateSettings { it.adsMuted = v }; ads.setMuted(v) }

            Spacer(Modifier.height(16.dp))
            Text(tr("ESTADÍSTICAS"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold)
            val d = vm.data
            Text(tr("Cielos resueltos: {0}", d.totalSolved), color = Night.Text)
            Text(tr("Racha actual: {0} · Mejor racha: {1}", vm.shownStreak, d.bestStreak), color = Night.Text)
            for ((n, ms) in d.bestTimes.toSortedMap()) Text(tr("Récord {0}×{1}: {2}", n, n, vm.formatTime(ms)), color = Night.Mist)
            TextButton(onClick = { vm.screen = Screen.RECORDS }) { Text(tr("Ver mejores tiempos ›"), color = Night.Gold) }
            // v1.4: estadísticas completas, logros y recordatorio diario.
            ProgressLinks(vm)
            ReminderSettings(vm)

            Spacer(Modifier.height(16.dp))
            Text(tr("CONTRATO DE ANUNCIOS"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold)
            listOf(
                tr("Ningún anuncio en tus primeros 5 cielos."),
                tr("Nunca anuncios mientras juegas, al equivocarte, en pistas, en la verificación ni en la Academia."),
                tr("Como máximo 1 anuncio entre cielos cada 3 cielos y nunca dos en menos de 3 minutos."),
                tr("Los vídeos con recompensa son siempre opcionales."),
                tr("Puedes ganar tiempo sin anuncios jugando."),
                tr("Nunca un anuncio al abrir ni al salir del juego."),
                tr("Si un anuncio falla o se cuelga, no pierdes nada: tu cielo y tu racha se guardan antes, y la recompensa prometida se entrega igual."),
                tr("El juego funciona sin internet; sin conexión simplemente no hay anuncios."),
                tr("Estas reglas nunca se endurecen con tu avance ni con las actualizaciones."),
            ).forEachIndexed { i, t -> Text("${i + 1}. $t", color = Night.Text, fontSize = 17.sp, modifier = Modifier.padding(vertical = 3.dp)) }
            Text(
                tr("¿Por qué no puedo pagar para quitar anuncios? Desde El Salvador Google Play aún no permite vender dentro de la app. Por eso existe \"Cielo despejado\": tiempo sin anuncios que ganas jugando."),
                color = Night.Mist, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { vm.screen = Screen.ABOUT }, modifier = Modifier.fillMaxWidth()) { Text(tr("Acerca de Constelia"), color = Night.Text) }
            OutlinedButton(onClick = { vm.screen = Screen.PRIVACY }, modifier = Modifier.fillMaxWidth()) { Text(tr("Política de privacidad"), color = Night.Text) }
            OutlinedButton(onClick = {
                val code = vm.session?.puzzle?.code ?: "-"
                val body = tr("Código del cielo: {0}\nHora: {1}\nPantalla: {2}\n\nCuéntanos qué pasó:", code, java.util.Date(), vm.screen)
                val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    if (Studio.EMAIL.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(Studio.EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, tr("Constelia: reportar cielo o anuncio"))
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                runCatching { activity?.startActivity(i) }
            }, modifier = Modifier.fillMaxWidth()) { Text(tr("Reportar cielo o anuncio"), color = Night.Text) }
            if (ads.privacyOptionsRequired && activity != null) {
                OutlinedButton(onClick = { ads.showPrivacyOptions(activity) }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Opciones de privacidad"), color = Night.Text)
                }
            }
            // v1.4: borrar el progreso desde el juego.
            PlayGamesSection(vm)
            WipeProgressSection(vm)
            Spacer(Modifier.height(16.dp))
        }
        AdBanner(enabled = AdPolicy.adsAllowed(vm.data.totalSolved) && ads.sdkReady)
    }
}

// =====================================================================
// Piezas pequeñas
// =====================================================================

@Composable
internal fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    // Las tres cajas se reparten el ancho por igual: con letra grande nunca se salen de la pantalla.
    Surface(color = Night.Surface.copy(alpha = 0.72f), shape = RoundedCornerShape(12.dp), modifier = modifier.cosmicEnter().cosmicCard(12.dp)) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = Night.Gold, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(label, color = Night.Mist, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 17.sp, maxLines = 2)
        }
    }
}

@Composable
internal fun Card(content: @Composable () -> Unit) {
    Surface(color = Night.Surface.copy(alpha = 0.72f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().cosmicEnter().cosmicCard(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

@Composable
internal fun GoldButton(text: String, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier.heightIn(min = 54.dp).cosmicButton(),
        colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom),
    ) { Text(text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

@Composable
internal fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(text, fontSize = 17.sp, fontWeight = FontWeight.Medium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Night.Gold, selectedLabelColor = Night.BgBottom, labelColor = Night.Text,
        ),
    )
}

/** Botón de modo (Estrella / Marca X / Nota): se reparten el ancho y el texto nunca se parte. */
@Composable
private fun ModeButton(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(46.dp)
            .background(if (selected) Night.Gold else Night.Surface.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
            .border(1.dp, if (selected) Night.Gold else Night.Mist.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = if (selected) Night.BgBottom else Night.Text, fontSize = 17.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RoundTool(symbol: String, label: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // Toda la columna (círculo + nombre) responde al toque: más fácil de acertar.
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(50.dp).background(Night.Surface, CircleShape), contentAlignment = Alignment.Center) {
            Text(symbol, color = if (enabled) Night.Gold else Night.Mist.copy(alpha = 0.4f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = Night.Text, fontSize = 15.sp, maxLines = 1)
    }
}

/**
 * v1.10: «Verificar» se activa con estrellas fugaces. El anillo tiene cinco tramos, uno por
 * estrella atrapada; con un uso guardado el botón se enciende en dorado y dice cuántos hay.
 */
@Composable
private fun VerifyTool(stars: Int, uses: Int, modifier: Modifier, onClick: () -> Unit) {
    val need = com.tuestudio.constelia.core.VerifyPower.STARS_PER_USE
    val active = uses > 0
    val state = if (active) tr("Activado: {0} usos guardados", uses) else tr("Dormido: {0} de {1} estrellas fugaces", stars, need)
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) { stateDescription = state },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(if (active) Night.Gold else Night.Surface)
                val w = 3.5.dp.toPx()
                val inset = w / 2
                val arc = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
                if (!active || stars > 0) for (k in 0 until need) drawArc(
                    color = if (k < stars) (if (active) Color.White else Night.Gold) else Night.Mist.copy(alpha = if (active) 0f else 0.35f),
                    startAngle = -90f + k * 360f / need + 7f, sweepAngle = 360f / need - 14f, useCenter = false,
                    topLeft = Offset(inset, inset), size = arc,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = StrokeCap.Round),
                )
            }
            if (active) Text(if (uses > 1) "✓$uses" else "✓", color = Night.BgBottom, fontSize = if (uses > 1) 20.sp else 24.sp, fontWeight = FontWeight.Bold)
            else Text("$stars/$need", color = Night.Mist, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(tr("Verificar"), color = if (active) Night.Gold else Night.Mist, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
internal fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Night.Text, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}



/** Estrella de la revelación: normal, o con la forma de su cultura en un Cielo ancestral. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.revealStar(
    pos: Offset, r: Float, phase: Float, pulse: Float, alpha: Float, theme: CultureTheme?,
) {
    if (theme == null) { glowingStar(pos, r, phase, pulse, alpha); return }
    if (r < 0.5f || alpha <= 0f) return
    val glow = r * (2.2f + pulse * 0.8f * (0.5f + 0.5f * kotlin.math.sin(phase * 2f)))
    drawCircle(
        androidx.compose.ui.graphics.Brush.radialGradient(
            listOf(theme.star.copy(alpha = 0.5f * alpha), theme.accent.copy(alpha = 0.12f * alpha), Color.Transparent), pos, glow,
        ), glow, pos,
    )
    theme.drawStar(this, pos, r * (1.15f + pulse * 0.15f * kotlin.math.sin(phase * 2f)), theme.star.copy(alpha = alpha))
}

// =====================================================================
// Cielos ancestrales: aviso de nivel especial y colección
// =====================================================================

/** Aviso antes de un nivel especial: emblema, cultura y qué se gana. */
@Composable
fun SpecialIntroScreen(vm: GameViewModel) {
    val c = vm.specialCulture ?: return
    BackHandler { vm.cancelSpecial() }
    val clock = rememberSpaceClock(5000)
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Text(tr("✦ NIVEL ESPECIAL ✦"), fontFamily = Serif, letterSpacing = 2.sp, color = c.star, fontSize = 20.sp, maxLines = 1)
        Text(if (vm.specialIsReplay) tr("Cielo ancestral") else tr("¡Bono! Cielo ancestral"), color = Night.Mist, fontSize = 17.sp)
        Spacer(Modifier.height(14.dp))
        val s = 1f + 0.03f * kotlin.math.sin(clock.value)
        Box(Modifier.fillMaxWidth(0.62f).graphicsLayer { scaleX = s; scaleY = s; rotationZ = 2f * kotlin.math.sin(clock.value * 0.5f) }) {
            CultureEmblem(c, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(14.dp))
        Text(c.shownTitle, fontFamily = Serif, fontSize = 32.sp, color = Night.Text, textAlign = TextAlign.Center)
        Text(tr("Bajo el cielo de {0}", c.shownPeople), color = c.accent, fontSize = 17.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(c.shownIntro, color = Night.Text, fontSize = 17.sp, lineHeight = 25.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(c.shownSymbols, color = Night.Mist, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(
            if (vm.specialIsReplay) tr("Las reglas son las mismas. Al resolverlo verás una de sus constelaciones.")
            else tr("Las reglas son las mismas. Resuélvelo para DESBLOQUEAR esta cultura y ver una de sus constelaciones."),
            color = c.star, fontSize = 17.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(18.dp))
        GoldButton(tr("Comenzar ✦")) { vm.startSpecial() }
        TextButton(onClick = { vm.cancelSpecial() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(tr("Ahora no"), color = Night.Mist) }
    }
}

/** Tarjeta de la portada: las 6 culturas, cuáles están desbloqueadas y cómo volver a jugarlas. */
@Composable
private fun AncestralCard(vm: GameViewModel, ads: AdService, showTitle: Boolean = true, onInfo: (String) -> Unit) {
    val activity = LocalActivity.current
    val unlocked = vm.data.unlockedCultures
    var pick by remember { mutableStateOf<CultureTheme?>(null) }
    pick?.let { c ->
        val paid = !vm.rewardsFree
        AlertDialog(
            onDismissRequest = { pick = null },
            icon = { CultureEmblem(c, Modifier.size(56.dp)) },
            title = { Text(c.shownTitle, textAlign = TextAlign.Center) },
            text = {
                Column {
                    Text(tr("¿Qué quieres hacer?") + if (paid) tr(" Cada opción es con un vídeo opcional.") else tr(" Por ahora, gratis."))
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = {
                        pick = null
                        if (!paid || activity == null) vm.replayCulture(c.id)
                        else showReward(vm, ads, activity, "ancestral", onInfo) { vm.replayCulture(c.id) }
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text((if (paid) "▶ " else "✦ ") + tr("Jugar un nivel especial"), color = c.star) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = {
                        pick = null
                        showReward(vm, ads, activity, "style", onInfo) {
                            vm.activateDayStyle(c.id)
                            onInfo(tr("¡Listo! Durante 24 horas tus cielos libres, del día y retos usan el marco y las estrellas del {0}.", c.shownTitle))
                        }
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text((if (paid) "▶ " else "✦ ") + tr("Usar su estilo por 24 h"), color = c.star) }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pick = null }) { Text(tr("Cancelar"), color = Night.Mist) } },
        )
    }
    Card {
        if (showTitle) Text(tr("CIELOS ANCESTRALES"), fontFamily = Serif, letterSpacing = 3.sp, color = Night.Gold)
        Text(tr("{0} de {1} culturas desbloqueadas", unlocked.size, Cultures.all.size), color = Night.Text)
        Text(
            tr("Cada {0}.º cielo libre es un nivel especial bajo el cielo de una cultura antigua. Resuélvelo para desbloquearla. Toca una cultura desbloqueada para volver a jugarla o usar su estilo de tablero por 24 horas", AncestralSky.EVERY) +
                if (AdPolicy.adsAllowed(vm.data.totalSolved)) tr(", con un vídeo opcional.") else tr(" (por ahora, gratis)."),
            color = Night.Mist, fontSize = 16.sp,
        )
        vm.dayStyle?.let { st ->
            val left = ((vm.data.dayStyleUntil - System.currentTimeMillis()) / 3_600_000L + 1).coerceAtLeast(1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("🎨 Estilo activo: {0} (quedan {1} h)", st.shownTitle, left), color = st.star, fontSize = 15.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.clearDayStyle() }) { Text(tr("Quitar"), color = Night.Mist) }
            }
        }
        Spacer(Modifier.height(6.dp))
        for (row in Cultures.all.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in row) {
                    val open = c.id in unlocked
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(if (open) c.bg else Night.Surface.copy(alpha = 0.6f))
                            .clickable {
                                if (!open) { onInfo(tr("El {0} aparecerá como nivel especial en tus cielos libres. ¡Sigue jugando!", c.shownTitle)); return@clickable }
                                pick = c
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.fillMaxWidth(0.7f).graphicsLayer { alpha = if (open) 1f else 0.35f }) {
                            CultureEmblem(c, Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(c.shownShort, color = if (open) Night.Text else Night.Mist, fontSize = 15.sp,
                            maxLines = 1, textAlign = TextAlign.Center)
                        Text(if (open) tr("▶ Elegir") else "🔒", color = if (open) c.star else Night.Mist, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Aviso discreto (no es una ventana emergente) cuando el jugador lleva rato
 * atascado con la última estrella. v1.8.0: como las pistas de Añil, cada vídeo
 * arregla UNA estrella (corrige una mal puesta o enciende una que falta); si
 * aún no sale, se ofrece otra con otro vídeo. Si no hay vídeo o falla, la ayuda
 * va por nuestra cuenta, todas las veces que haga falta (v1.8.4).
 */
@Composable
private fun RescueCard(vm: GameViewModel, ads: AdService, activity: android.app.Activity?) {
    val again = vm.rescueStars > 0
    Surface(color = Night.Surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Night.Gold.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth().cosmicEnter().cosmicCard(12.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(
                if (again) vm.message ?: tr("¿Aún se resiste?") else tr("¿Se te resiste la última estrella?"),
                color = Night.Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(
                when {
                    again && vm.rescueIsFree -> tr("¿Aún no sale? Te arreglo otra estrella.")
                    again -> tr("¿Aún no sale? Mira otro vídeo y te arreglo otra estrella.")
                    vm.rescueIsFree -> tr("Te arreglo una estrella: si hay una mal puesta la corrijo; si no, enciendo una de las que faltan.")
                    else -> tr("Mira un vídeo y te arreglo una estrella: si hay una mal puesta la corrijo; si no, enciendo una de las que faltan. Una estrella por vídeo.")
                },
                color = Night.Text, fontSize = 16.sp,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                if (vm.rescueIsFree || activity == null) { vm.startAutoSolve(); return@Button }
                vm.declineRescue()
                ads.showRewarded(activity, "rescate") { r ->
                    when (r) {
                        AdService.RewardResult.EARNED -> vm.startAutoSolve()
                        AdService.RewardResult.CLOSED_EARLY -> vm.message = tr("El vídeo se cerró antes del final; el cielo sigue como estaba.")
                        // v1.8.4: sin vídeo, la estrella se arregla igual, siempre (sin tope diario):
                        // el jugador nunca se queda atascado porque AdMob no tenga anuncio.
                        AdService.RewardResult.UNAVAILABLE -> {
                            vm.startAutoSolve(); vm.message = tr("El anuncio falló; la ayuda va por nuestra cuenta.")
                        }
                    }
                }
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Night.Gold, contentColor = Night.BgBottom)) {
                Text(
                    when {
                        vm.rescueIsFree -> if (again) tr("✦ Otra estrella") else tr("✦ Arréglame una estrella")
                        again -> tr("▶ Otra estrella (vídeo)")
                        else -> tr("▶ Vídeo: 1 estrella")
                    },
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                )
            }
            TextButton(onClick = { vm.declineRescue(); if (again) vm.message = null }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (again) tr("Sigo yo") else tr("No, gracias"), color = Night.Mist, fontSize = 16.sp, maxLines = 1)
            }
        }
    }
}

/** v1.8: una línea con lo que se gana en este tamaño y dificultad. */
@Composable
private fun rewardLine(n: Int, d: Difficulty): String {
    val stars = com.tuestudio.constelia.core.SkyRewards.mapStars(n, d)
    val base = if (stars == 1) tr("Ganas ✦1 estrella en tu mapa") else tr("Ganas ✦{0} estrellas en tu mapa", stars)
    return if (com.tuestudio.constelia.core.SkyRewards.givesHint(d)) base + tr(" · ☄ +1 pista si lo resuelves sin pistas") else base
}

/** v1.8: tabla completa de recompensas (dificultad × tamaño); la casilla elegida va en dorado. */
@Composable
private fun RewardTable(n: Int, d: Difficulty) {
    val rows = listOf(5..7, 8..10)
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text("", Modifier.weight(1.3f))
            for (x in Difficulty.entries) Text(x.shown, Modifier.weight(1f), color = Night.Mist, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1)
        }
        for (r in rows) {
            Row(Modifier.fillMaxWidth()) {
                Text("${r.first}–${r.last}", Modifier.weight(1.3f), color = Night.Mist, fontSize = 14.sp)
                for (x in Difficulty.entries) {
                    val here = n in r && x == d
                    val txt = "✦" + com.tuestudio.constelia.core.SkyRewards.mapStars(r.first, x) +
                        if (com.tuestudio.constelia.core.SkyRewards.givesHint(x)) " ☄" else ""
                    Text(txt, Modifier.weight(1f), color = if (here) Night.Gold else Night.Text, fontSize = 14.sp,
                        fontWeight = if (here) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
        Text(tr("✦ estrellas en tu mapa (suben tu rango) · ☄ pista guardada si no usas pistas"), color = Night.Mist, fontSize = 13.sp)
    }
}

/** v1.8: cofre ganado (o cuánto falta para el próximo) en la revelación. */
@Composable
private fun ChestNote(vm: GameViewModel) {
    val won = vm.lastChest
    val per = com.tuestudio.constelia.core.Chests.SKIES_PER_CHEST
    if (won != null) IconLine(won.icon, tr("{0} ¡Ganaste un {1}! Ábrelo cuando quieras desde la portada.", "", won.shownTitle).trim(), Night.Gold)
    else IconLine("🧰", tr("🧰 Próximo cofre: {0} de {1} cielos", vm.data.chestProgress, per).removePrefix("🧰 "), Night.Mist)
}

/** v1.8: lo que trae un cofre, en una línea (siempre se ve antes de abrirlo). */
private fun chestContents(k: com.tuestudio.constelia.core.Chests.Kind): String = chestContentsPlain(k)

/**
 * v1.8: los cofres estelares. Todo a la vista: qué trae cada uno, cómo se
 * gana el próximo y que abrirlos es opcional (los cofres no caducan).
 */
@Composable
private fun ChestsDialog(vm: GameViewModel, ads: AdService, activity: android.app.Activity?, onInfo: (String) -> Unit, onClose: () -> Unit) {
    val list = vm.chests
    val per = com.tuestudio.constelia.core.Chests.SKIES_PER_CHEST
    fun opened(k: com.tuestudio.constelia.core.Chests.Kind?, extra: String = "") {
        if (k != null) onInfo(extra + tr("{0} Abriste el {1}: {2}.", k.icon, k.shownTitle, chestContentsPlain(k)))
    }
    CosmicDialog(
        title = tr("COFRES ESTELARES"),
        onDismiss = onClose,
        art = { t, burst -> chestArt(t, burst) },
        primary = if (list.isEmpty()) null else if (vm.rewardsFree) tr("✦ Abrir {0}", list.first().icon) else tr("▶ Vídeo: abrir {0}", list.first().icon),
        onPrimary = {
            onClose()
            if (vm.rewardsFree || activity == null) { opened(vm.openChest()) }
            else ads.showRewarded(activity, "cofre") { r ->
                when (r) {
                    AdService.RewardResult.EARNED -> opened(vm.openChest())
                    AdService.RewardResult.CLOSED_EARLY -> onInfo(tr("El vídeo se cerró antes del final. Tu cofre sigue guardado."))
                    AdService.RewardResult.UNAVAILABLE -> opened(vm.openChest(), tr("El anuncio falló; va por nuestra cuenta. "))
                }
            }
        },
        secondary = tr("Ahora no"),
    ) {
        CosmicText(tr("Cada {0} cielos resueltos ganas un cofre. Cuanto más difícil el cielo, mejor el cofre. Se abren con un vídeo opcional y nunca caducan (guardas hasta {1}).", per, com.tuestudio.constelia.core.Chests.MAX_CHESTS), size = 15)
        LinearProgressIndicator(progress = { vm.data.chestProgress / per.toFloat() }, color = Night.Gold,
            trackColor = Night.Mist.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
        CosmicText(tr("Próximo cofre: {0} de {1} cielos", vm.data.chestProgress, per), Night.Mist, 14)
        if (list.isEmpty()) CosmicText(tr("Aún no tienes cofres por abrir."), Night.Mist, 15)
        for (k in list) CosmicText("${k.icon} ${k.shownTitle}: ${chestContents(k)}", Night.Gold, 15, bold = true)
        CosmicText(tr("Qué trae cada cofre"), Night.Mist, 14)
        for (k in com.tuestudio.constelia.core.Chests.Kind.entries) {
            CosmicText("${k.icon} ${k.shownTitle} (${Difficulty.entries[k.ordinal].shown}): ${chestContents(k)}", Night.Text, 13)
        }
    }
}

/** Igual que [chestContents] pero fuera de Compose (para el aviso al abrir). */
private fun chestContentsPlain(k: com.tuestudio.constelia.core.Chests.Kind): String {
    val parts = ArrayList<String>()
    parts += if (k.hints == 1) tr("☄1 pista") else tr("☄{0} pistas", k.hints)
    if (k.stars > 0) parts += tr("✦{0} estrellas en tu mapa", k.stars)
    if (k.clearSkyMin > 0) parts += tr("🌤 {0} min sin anuncios", k.clearSkyMin)
    return parts.joinToString(" · ")
}

/** v1.8: lo que dejó el cielo en la revelación. */
@Composable
private fun EarnedNote(e: com.tuestudio.constelia.core.SkyRewards.Earned) {
    IconLine("✦", if (e.stars == 1) tr("Ganaste ✦1 estrella en tu mapa") else tr("Ganaste ✦{0} estrellas en tu mapa", e.stars))
    if (e.hints > 0) IconLine("☄", tr("☄ +1 pista guardada por resolverlo sin pistas").removePrefix("☄ "))
    e.newSize?.let { IconLine("🔓", tr("🔓 Nuevo en Cielo libre: {0}×{1}", it, it).removePrefix("🔓 "), Night.Gold) }
    e.newDiff?.let { IconLine("🔓", tr("🔓 Nuevo en Cielo libre: {0}", it.shown).removePrefix("🔓 "), Night.Gold) }
}

/**
 * Vídeo opcional con recompensa (contrato de anuncios): antes del 6.º cielo es
 * gratis; si el vídeo no está disponible, la recompensa va por nuestra cuenta
 * siempre (v1.8.4); si se cierra antes, no se pierde nada.
 */
fun showReward(vm: GameViewModel, ads: AdService, activity: android.app.Activity?, type: String, onInfo: (String) -> Unit, grant: () -> Unit) {
    if (vm.rewardsFree || activity == null) { grant(); return }
    ads.showRewarded(activity, "recompensa_$type") { r ->
        when (r) {
            // v1.8.4: sin vídeo disponible, la recompensa se da igual, sin tope diario.
            AdService.RewardResult.EARNED, AdService.RewardResult.UNAVAILABLE -> grant()
            AdService.RewardResult.CLOSED_EARLY -> onInfo(tr("El vídeo se cerró antes del final. Puedes intentarlo de nuevo."))
        }
    }
}

/** Enlace a la ficha ampliada de una constelación (se desbloquea una vez, para siempre). */
@Composable
fun FactSheetLink(vm: GameViewModel, ads: AdService, cons: Constellation) {
    val activity = LocalActivity.current
    @Suppress("UNUSED_VARIABLE") val dv = vm.dataVersion
    val facts = SkyFacts.of(cons.key) ?: return
    var open by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    val unlocked = cons.key in vm.data.unlockedCards
    TextButton(onClick = {
        if (unlocked) open = true
        else showReward(vm, ads, activity, "card", { info = it }) { vm.unlockCard(cons.key); open = true }
    }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(
            when { unlocked -> tr("📜 Ver ficha completa ›"); vm.rewardsFree -> tr("📜 Desbloquear ficha completa ›"); else -> tr("▶ Ficha completa (vídeo) ›") },
            color = Night.Gold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
        )
    }
    info?.let { msg -> CosmicNotice(msg) { info = null } }
    if (open) FactSheetDialog(cons, facts) { open = false }
}

@Composable
fun FactSheetDialog(cons: Constellation, facts: ConstellationFacts, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Night.Surface,
        title = { Text(cons.shownName, fontFamily = Cinzel, color = Night.Gold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(cons.shownPopular, color = Night.Mist, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                Text(tr("HISTORIA Y MITO"), color = Night.Gold, fontSize = 14.sp, letterSpacing = 2.sp)
                Text(tr(facts.story), color = Night.Text, fontSize = 16.sp, lineHeight = 23.sp)
                Spacer(Modifier.height(10.dp))
                Text(tr("ESTRELLAS PRINCIPALES"), color = Night.Gold, fontSize = 14.sp, letterSpacing = 2.sp)
                facts.stars.forEach { Text("✦ ${starLine(it)}", color = Night.Text, fontSize = 16.sp) }
                Text(tr("Su figura une {0} estrellas. A menor magnitud, más brillante.", facts.figureStars), color = Night.Mist, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Text(tr("CUÁNDO Y DÓNDE VERLA"), color = Night.Gold, fontSize = 14.sp, letterSpacing = 2.sp)
                Text(tr(facts.whenToSee), color = Night.Text, fontSize = 16.sp)
                Text(tr(facts.where), color = Night.Text, fontSize = 16.sp)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(tr("Cerrar"), color = Night.Gold) } },
    )
}


// =====================================================================
// Mapa de viaje estelar (v1.0.0): tarjeta de portada y aviso de la revelación
// =====================================================================

@Composable
private fun LitStarNote(ls: LitStar, onMap: () -> Unit) {
    val who = if (ls.name.isNotBlank()) tr("{0}, en {1}", ls.name, ls.map.cons.shownName) else tr("una estrella de {0}", ls.map.cons.shownName)
    val lit = tr("✦ Encendiste {0} ({1} de {2})", who, ls.k + 1, ls.map.size).removePrefix("✦ ")
    IconLine("🗺", if (ls.completes) lit + "\n" + tr("¡Completaste {0}! Ya brilla entera en tu mapa.", ls.map.cons.shownName) else lit, onClick = onMap)
}

/**
 * v1.4: en tabletas y en horizontal, las pantallas de lectura no se estiran de
 * borde a borde: quedan centradas con un ancho cómodo. En un teléfono vertical
 * (menos de 640 dp de ancho) no cambia nada.
 */
@Composable
internal fun TabletWidth(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) { content() }
    }
}
