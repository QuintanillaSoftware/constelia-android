package com.tuestudio.constelia

import com.tuestudio.constelia.core.tr
import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tuestudio.constelia.audio.SoundPlayer
import com.tuestudio.constelia.core.AdPolicy
import com.tuestudio.constelia.core.AncestralSky
import com.tuestudio.constelia.core.Cell
import com.tuestudio.constelia.core.BoardKey
import com.tuestudio.constelia.core.ChallengeCode
import com.tuestudio.constelia.core.DailySky
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.GameSession
import com.tuestudio.constelia.core.Generator
import com.tuestudio.constelia.core.HintEngine
import com.tuestudio.constelia.core.Rewards
import com.tuestudio.constelia.core.InputMode
import com.tuestudio.constelia.core.LogicSolver
import com.tuestudio.constelia.core.Rules
import com.tuestudio.constelia.core.Verifier
import com.tuestudio.constelia.core.VerifyPower
import com.tuestudio.constelia.data.AppData
import com.tuestudio.constelia.data.SaveStore
import com.tuestudio.constelia.data.Telemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.random.Random

enum class Screen { HOME, GAME, REVEAL, ARCHIVE, SETTINGS, TUTORIAL, HOWTO, PROFILE, SHARED, RECORDS, SPECIAL, PROMO, ABOUT, PRIVACY, CREDITS, MAP, CULTURES, ACHIEVEMENTS, STATS }

/** Estado de la pista gradual que se está mostrando. */
/** La pista abierta y la escena por la que va (0 = la primera). */
class HintState(val hint: HintEngine.Hint, val step: Int) {
    val scene get() = hint.scenes[step]
    val isLast get() = step == hint.scenes.lastIndex
}

/**
 * Cerebro de la app. Sobrevive a giros de pantalla; y como todo se guarda en
 * disco en cada toque, también sobrevive a que Android cierre la app.
 */
/** Cielos resueltos antes de pedir la reseña de Google Play. */
private const val REVIEW_AFTER_SOLVED = 5

private val SHOOTING_MSG: String get() = tr("🌠 ¡Una estrella fugaz! Tócala antes de que se vaya.")

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SaveStore(app)
    /** Cambia con cada avance guardado: avisa a las pantallas que deben redibujarse. */
    var dataVersion by mutableIntStateOf(0)
        private set
    private val saved: AppData = store.load()
    /**
     * Todo el progreso. Leerlo desde una pantalla también la suscribe a [dataVersion]
     * (v1.10.1): así ninguna tarjeta se queda con cifras viejas mientras se juega.
     */
    val data: AppData get() { dataVersion; return saved }

    var screen by mutableStateOf(Screen.HOME)
    var session by mutableStateOf<GameSession?>(null)
        private set
    var sessionKey by mutableStateOf<String?>(null)
        private set
    /** Cambia en cada toque para que el tablero se vuelva a dibujar. */
    var boardVersion by mutableIntStateOf(0)
        private set
    var mode by mutableStateOf(InputMode.STAR)
    var loading by mutableStateOf(false)
        private set
    var selectedCell by mutableIntStateOf(-1)
    var message by mutableStateOf<String?>(null)
    var errorCell by mutableIntStateOf(-1)
        private set
    var hintState by mutableStateOf<HintState?>(null)
        private set
    /** Se activa cuando el jugador pide una pista que necesita vídeo opcional. */
    var offerRewardedHint by mutableStateOf(false)

    /**
     * Rescate de la última estrella (core/Rescue.kt, v1.2.0): con una sola
     * estrella por poner y 5 toques equivocados o 2 minutos atascado, se ofrece
     * arreglar una estrella por vídeo (v1.8).
     */
    var offerRescue by mutableStateOf(false)
        private set
    /** v1.8.0: estrellas que el rescate ya arregló en este cielo (una por vídeo). */
    var rescueStars by mutableIntStateOf(0)
        private set
    /** Toques equivocados desde que se llegó a la última estrella. */
    private var wrongMoves = 0
    /** Tiempo de juego en que se llegó a la última estrella (-1: aún no). */
    private var lastStarSinceMs = -1L
    /** El juego está haciendo solo los movimientos que faltan (no se puede tocar). */
    var autoSolving by mutableStateOf(false)
        private set
    /** Casilla que el final automático está moviendo ahora (borde dorado). */
    var autoCell by mutableIntStateOf(-1)
        private set
    /** Anuncio antes de empezar este cielo (el anterior se terminó con ayuda). */
    var preSkyAdPending by mutableStateOf(false)
        private set
    private var preSkyAdShowing = false

    /** Antes del 6.º cielo no hay anuncios: el rescate es gratis. */
    val rescueIsFree get() = !AdPolicy.adsAllowed(data.totalSolved)
    /** Número que cambia cada vez que se resuelve un cielo (la UI reacciona). */
    var solvedEvent by mutableIntStateOf(0)
        private set
    /** La revelación espera a que se cierre el intersticial, si lo hubo. */
    var revealReady by mutableStateOf(true)
    var lastSolveWasDaily = false
    /** ¿El último cielo bajó el mejor tiempo de ese tamaño? */
    var lastSolveWasRecord = false
        private set

    /** v1.10: este cielo fue el primero de hoy: la racha creció. */
    var streakGrew = false
        private set

    // ---------------- Misiones de la noche (v1.10.0) ----------------

    /** Misiones que se cumplieron con el último cielo (para el final). */
    var lastMissions: List<com.tuestudio.constelia.core.Missions.Mission> = emptyList()
        private set

    /** Las tres de hoy; a medianoche cambian solas. */
    fun missions(): List<com.tuestudio.constelia.core.Missions.Mission> {
        val today = todayKey()
        if (data.missionsDay != today || data.missions.size != 3) {
            // ¿Las cumplió y no llegó a recogerlo antes de medianoche? El premio se da igual.
            if (data.missions.size == 3 && data.missions.all { it.done } && !data.missionsClaimed) grantMissionPrize(1)
            data.missionsDay = today
            data.missionsClaimed = false
            data.missions.clear()
            data.missions += com.tuestudio.constelia.core.Missions.forDay(today,
                (com.tuestudio.constelia.core.SkyRewards.MIN_SIZE..com.tuestudio.constelia.core.SkyRewards.MAX_SIZE).last { sizeUnlocked(it) },
                Difficulty.entries.last { diffUnlocked(it) }.ordinal)
        }
        com.tuestudio.constelia.core.Missions.sync(data.missions, solvedToday(), today in data.dailySolved)
        return data.missions
    }

    /** Los cielos resueltos hoy (fecha del teléfono), según los récords guardados. */
    private fun solvedToday(): List<com.tuestudio.constelia.core.Missions.Solve> {
        val start = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        return data.records.filter { it.atMs >= start }.map { r ->
            com.tuestudio.constelia.core.Missions.Solve(r.n,
                Difficulty.entries.firstOrNull { it.label == r.difficulty }?.ordinal ?: 0, r.hints, r.timeMs)
        }
    }

    private var dayShown = todayKey()
    /** Pasó la medianoche con el juego abierto: cambian el Cielo del día, las misiones y el calendario. */
    fun checkNewDay() { val t = todayKey(); if (t != dayShown) { dayShown = t; dataVersion++ } }

    val missionPrizeReady: Boolean get() = !data.missionsClaimed && missions().all { it.done }

    /** Recoge el premio de las tres misiones ([times] = 2 si vio el vídeo opcional). */
    fun claimMissions(times: Int) {
        if (!missionPrizeReady) return
        data.missionsClaimed = true
        grantMissionPrize(times)
        SoundPlayer.activation()
        checkAchievements()
        dataVersion++; persist()
    }

    private fun grantMissionPrize(times: Int) {
        val m = com.tuestudio.constelia.core.Missions
        data.starHints = (data.starHints + m.PRIZE_HINTS * times).coerceAtMost(com.tuestudio.constelia.core.SkyEvents.MAX_STAR_HINTS)
        data.verifyUses = (data.verifyUses + m.PRIZE_VERIFY * times).coerceAtMost(VerifyPower.MAX_USES)
        data.mapStars += m.PRIZE_STARS * times
    }

    private fun missionNote(done: List<com.tuestudio.constelia.core.Missions.Mission>) {
        val m = done.firstOrNull() ?: return
        message = listOfNotNull(message, tr("✓ Misión cumplida: {0}", m.text)).joinToString("\n")
    }

    private var verifyArmed = false

    // ---------------- Cielo reactivo y mapa estelar (v1.0.0) ----------------

    /** Efectos sobre el tablero: titileo, nubes y estrella fugaz. */
    val fx = com.tuestudio.constelia.ui.BoardFx().also { f ->
        f.onMissed = { if (message == SHOOTING_MSG) message = tr("La estrella fugaz se fue. Enseguida pasa otra ✦") }
    }
    private val closedRegions = HashSet<Int>()
    /** Zonas ya contadas en este cielo: abrir y cerrar la misma no suma otra vez. */
    private val missionZones = HashSet<Int>()
    private var shootingThisSky = 0
    /** v1.10: tiempo de juego en que pasa la próxima estrella fugaz. */
    private var nextPassAt = 0L
    /** v1.10: con TalkBack no se puede perseguir una estrella: se atrapa sola al pasar. */
    var autoCatch = false
    /** v1.10: ventana que explica, una sola vez, cómo se activa «Verificar». */
    var verifyIntro by mutableStateOf(false)
        private set

    fun closeVerifyIntro() { verifyIntro = false; data.verifyIntroSeen = true; persist() }

    /** Estrellas encendidas en el mapa de viaje: de 1 a 5 por cielo según dificultad y tamaño (v1.8). */
    val mapLit: Int get() = data.mapStars.coerceAtMost(com.tuestudio.constelia.ui.StarMap.total)

    /** v1.8: lo que dejó el último cielo resuelto (estrellas, pista ☄ y desbloqueos). */
    var lastEarned: com.tuestudio.constelia.core.SkyRewards.Earned? = null
        private set

    /** v1.8: cofre ganado con el último cielo (null si ninguno). */
    var lastChest: com.tuestudio.constelia.core.Chests.Kind? = null
        private set
    /** v1.8: el último cielo libre fue rápido y sin pistas por segunda vez seguida: el siguiente sube a esta dificultad. */
    var lastPromotion: Difficulty? = null
        private set

    /** v1.8: cofres guardados, del más valioso al menos. */
    val chests: List<com.tuestudio.constelia.core.Chests.Kind>
        get() = data.chests.mapNotNull { k -> com.tuestudio.constelia.core.Chests.Kind.entries.firstOrNull { it.name == k } }

    /** v1.8: abrir el mejor cofre guardado (después del vídeo, o gratis en los primeros 5 cielos). */
    fun openChest(): com.tuestudio.constelia.core.Chests.Kind? {
        val list = chests
        val k = list.firstOrNull() ?: return null
        data.chests.clear(); data.chests.addAll(list.drop(1).map { it.name })
        data.starHints = (data.starHints + k.hints).coerceAtMost(com.tuestudio.constelia.core.SkyEvents.MAX_STAR_HINTS)
        data.mapStars += k.stars
        if (k.clearSkyMin > 0) grantClearSky(k.clearSkyMin * 60_000L)
        checkAchievements()
        dataVersion++; persist()
        return k
    }

    /** ¿Toca ofrecer (una sola vez) los avisos temáticos? Tras el 2.º cielo, si aún no pueden sonar. */
    val shouldAskNotify: Boolean
        get() = !data.noticesAsked && data.totalSolved >= 2 &&
            (!data.settings.notices || !com.tuestudio.constelia.notify.Reminders.canNotify(getApplication<Application>()))

    /** Respuesta a la oferta de avisos. */
    fun answerNotify(yes: Boolean) {
        data.notifyAsked = true
        data.noticesAsked = true
        updateSettings { it.notices = yes }
    }

    /** v1.8: ¿está abierto este tamaño / dificultad en el Cielo libre? */
    fun sizeUnlocked(n: Int) = com.tuestudio.constelia.core.SkyRewards.sizeUnlocked(n, data.maxSizeWon)
    fun diffUnlocked(d: Difficulty) = com.tuestudio.constelia.core.SkyRewards.diffUnlocked(d, data.maxDiffWon)
    /** Estrella que encendió el último cielo resuelto (para la revelación). */
    var lastLitStar: com.tuestudio.constelia.ui.LitStar? = null
        private set

    fun openMap() { screen = Screen.MAP }

    fun markMapSeen() {
        if (data.mapSeen != mapLit) { data.mapSeen = mapLit; persist(); dataVersion++ }
    }

    /** Toque sobre el tablero: ¿atrapó la estrella fugaz? */
    fun tryCatchShootingStar(x: Float, y: Float): Boolean {
        if (!fx.tryCatch(x, y)) return false
        onStarCaught()
        return true
    }

    /** v1.10: cada 5 estrellas fugaces atrapadas dan un uso de «Verificar». */
    private fun onStarCaught() {
        val st = VerifyPower.catchStar(data.verifyStars, data.verifyUses)
        data.verifyStars = st.stars; data.verifyUses = st.uses
        data.shootingCaught++
        if (BuildConfig.DEBUG) android.util.Log.i("ConsteliaDemo", "caught ${st.stars} ${st.uses}")
        message = when {
            st.gained -> tr("✓ ¡Verificar activado! Tócalo cuando quieras revisar tu cielo.")
            st.full -> tr("🌠 ¡Atrapada! Ya tienes {0} Verificar guardados, el máximo.", st.uses)
            else -> tr("🌠 ¡Atrapada! Llevas {0} de {1} para activar Verificar.", st.stars, VerifyPower.STARS_PER_USE)
        }
        if (st.gained) SoundPlayer.activation()
        else { SoundPlayer.chime(9, 0.4); SoundPlayer.chime(7, 0.3, 120); SoundPlayer.chime(9, 0.3, 240) }
        missionNote(com.tuestudio.constelia.core.Missions.onCatch(missions()))
        checkAchievements().firstOrNull()?.let { message = message + tr("\n🏅 Logro: {0}", it.name) }
        persist()
        dataVersion++
        boardVersion++
    }

    /** v1.10: las estrellas fugaces pasan solas cada pocos segundos de juego. */
    private fun checkPassingStar(s: GameSession) {
        if (s.elapsedMs < nextPassAt) return
        // Nunca encima de una pista, del rescate o de una ventana: espera a que se cierren.
        if (fx.shooting != null || hintState != null || offerRescue || offerRewardedHint) return
        nextPassAt = s.elapsedMs + com.tuestudio.constelia.core.SkyEvents.nextPassMs(Random)
        launchStar(Random.nextInt())
    }

    private fun launchStar(seed: Int) {
        fx.launchShooting(seed)
        if (BuildConfig.DEBUG) fx.shooting?.let { val at = it.from + (it.to - it.from) * 0.7f; android.util.Log.i("ConsteliaDemo", "star ${(at.x * 1000).toInt()} ${(at.y * 1000).toInt()}") }
        // El aviso escrito es para quien empieza; después basta con verla pasar.
        if (message == null && data.shootingCaught < VerifyPower.STARS_PER_USE) message = SHOOTING_MSG
        if (autoCatch) viewModelScope.launch {
            delay(1200)
            if (fx.catchNow()) onStarCaught()
        }
    }

    /** Revisa si se cerró una zona nueva y, si toca, lanza una estrella fugaz. */
    private fun checkClosedRegions(s: GameSession) {
        val now = com.tuestudio.constelia.core.SkyEvents.closedRegions(s)
        val fresh = now - closedRegions - missionZones
        missionZones += fresh
        if (fresh.isNotEmpty() && !s.solved) { missionNote(com.tuestudio.constelia.core.Missions.onZones(missions(), fresh.size)); dataVersion++ }
        closedRegions.clear(); closedRegions.addAll(now)
        if (fresh.isEmpty() || s.solved || fx.shooting != null) return
        if (shootingThisSky >= com.tuestudio.constelia.core.SkyEvents.MAX_SHOOTING_PER_SKY) return
        shootingThisSky++
        launchStar(s.puzzle.code.hashCode() * 31 + fresh.first() + shootingThisSky)
    }
    private var running = false

    /** La app está a la vista (false en segundo plano): pausa el video y su música. */
    var foreground by mutableStateOf(true)
        private set

    /** El opening de marca ya se mostró en este arranque. */
    var openingDone by mutableStateOf(false)
    private var tickJob: Job? = null

    init {
        // v1.8.0: un "Cielo despejado" guardado de versiones viejas (1 h acumulable) se recorta a 15 min.
        data.clearSkyUntil = AdPolicy.capClearSky(data.clearSkyUntil, System.currentTimeMillis())
        // Recuperar la partida que estaba abierta cuando se cerró la app.
        data.activeKey?.let { key ->
            data.sessions[key]?.let { s ->
                if (!s.solved) { session = s; sessionKey = key }
            }
        }
    }

    // ---------------- Tutorial ----------------

    /** Pantalla a la que vuelve "¿Cómo se juega?". */
    var howtoReturn = Screen.HOME
    var tutSession by mutableStateOf<GameSession?>(null)
        private set
    var tutStep by mutableStateOf<LogicSolver.Step?>(null)
        private set
    var tutPhase by mutableIntStateOf(0) // 0 = reglas, 1 = cielo guiado, 2 = terminado
    var tutMessage by mutableStateOf<String?>(null)
    var tutVersion by mutableIntStateOf(0)
        private set

    // OJO: este bloque va DESPUÉS de declarar el estado del tutorial. Kotlin
    // inicializa en orden de arriba abajo; si se llama antes, la app se cierra
    // al abrirse por primera vez (error de la v0.2.0).
    init {
        // Primera vez: video de introducción, nombre de jugador y luego el tutorial obligatorio.
        if (!data.promoSeen) screen = Screen.PROMO
        else if (data.playerName.isBlank()) screen = Screen.PROFILE
        else if (!data.tutorialDone) startTutorial()
        // v1.4: quien ya jugaba recibe al instante los logros que ya se ganó.
        checkAchievements()
        // v1.8.2: los avisos se vuelven a programar al abrir (por si el sistema los borró).
        runCatching {
            com.tuestudio.constelia.notify.Alerts.schedule(getApplication<Application>(), data.settings)
        }
    }

    // ---------------- Video de introducción ----------------

    private var promoFromHowTo = false

    /** Desde "¿Cómo se juega?": volver a ver el video. */
    fun openPromo() { promoFromHowTo = true; screen = Screen.PROMO }

    /** Fin del video (o "Saltar"): sigue el camino normal. */
    fun finishPromo() {
        SoundPlayer.stopAmbient()
        if (!data.promoSeen) { data.promoSeen = true; persist() }
        screen = when {
            promoFromHowTo -> { promoFromHowTo = false; Screen.HOWTO }
            data.playerName.isBlank() -> Screen.PROFILE
            !data.tutorialDone -> { startTutorial(); Screen.TUTORIAL }
            else -> Screen.HOME
        }
    }

    // ---------------- Perfil ----------------

    fun savePlayerName(name: String) {
        val clean = name.trim().replace("|", " ").take(20)
        if (clean.length < 2) return
        val first = data.playerName.isBlank()
        data.playerName = clean
        persist()
        dataVersion++
        if (first) { if (!data.tutorialDone) startTutorial() else screen = Screen.HOME }
        else screen = Screen.SETTINGS
    }

    // ---------------- Cielo compartido (enlace) ----------------

    var shared by mutableStateOf<com.tuestudio.constelia.core.SharePayload?>(null)
        private set
    private var sharedReturn = Screen.HOME

    /** Se llama cuando la app se abre desde un enlace compartido. */
    fun openShared(encoded: String): Boolean {
        val p = com.tuestudio.constelia.core.SharePayload.decode(encoded) ?: return false
        shared = p
        if (screen != Screen.SHARED) sharedReturn = screen
        sharedIsMine = false
        screen = Screen.SHARED
        return true
    }

    /** ¿La constelación en pantalla es un cielo propio (desde Mejores tiempos)? */
    var sharedIsMine by mutableStateOf(false)
        private set
    /** Modo del cielo propio ("Cielo libre", "Cielo del día", "Reto") y su puesto en la lista. */
    var mineMode = ""
        private set
    var mineRank = 0
        private set

    /** Abre en el espacio la constelación de un cielo resuelto (pantalla Mejores tiempos). */
    fun openRecord(r: com.tuestudio.constelia.data.SolveRecord, rank: Int) {
        val cons = com.tuestudio.constelia.ui.Constellations
        val culture = com.tuestudio.constelia.ui.Cultures.all.firstOrNull { it.title == r.mode }?.id
        val key = (cons.all + cons.cultural.values.flatten()).firstOrNull { it.name == r.constellation }?.key
            ?: cons.forPuzzle(r.code, r.n, culture).key
        shared = com.tuestudio.constelia.core.SharePayload(
            player = data.playerName, constellation = key, n = r.n,
            difficulty = Difficulty.entries.firstOrNull { it.label == r.difficulty } ?: Difficulty.MEDIO,
            timeMs = r.timeMs, hints = r.hints, atMs = r.atMs, code = r.code,
        )
        sharedIsMine = true
        mineMode = r.mode
        mineRank = rank
        sharedReturn = Screen.RECORDS
        screen = Screen.SHARED
    }

    /** "Volver": regresa a donde estaba (o a su perfil si es nuevo). */
    fun closeShared() {
        shared = null
        screen = when {
            data.playerName.isBlank() -> Screen.PROFILE
            !data.tutorialDone -> { startTutorial(); Screen.TUTORIAL }
            sharedReturn == Screen.SHARED -> Screen.HOME
            else -> sharedReturn
        }
    }

    fun goToMyHome() {
        shared = null
        sharedReturn = Screen.HOME
        screen = Screen.HOME
        closeShared()
    }

    fun shareLink(): String {
        val s = session ?: return ""
        val p = com.tuestudio.constelia.core.SharePayload(
            player = data.playerName.ifBlank { tr("Alguien") },
            constellation = constellationFor(s).key,
            n = s.n, difficulty = s.puzzle.difficulty, timeMs = s.elapsedMs, hints = s.hintsUsed,
            atMs = solvedAt.takeIf { it > 0 } ?: System.currentTimeMillis(), code = s.puzzle.code,
        )
        return com.tuestudio.constelia.core.SharePayload.WEB_BASE + "?d=" + p.encode()
    }

    /** Momento en que se resolvió el cielo actual. */
    private var solvedAt = 0L

    fun startTutorial() {
        tutPhase = 0
        tutSession = GameSession(Generator.generate(5, Difficulty.FACIL, 2026))
        tutStep = null
        tutMessage = null
        screen = Screen.TUTORIAL
    }

    fun openHowTo() { howtoReturn = screen; screen = Screen.HOWTO }
    fun closeHowTo() { screen = howtoReturn }

    fun startGuidedSky() {
        data.verifyIntroSeen = true // ya leyó la página de las estrellas fugaces
        tutPhase = 1
        computeTutStep()
    }

    private fun computeTutStep() {
        val s = tutSession ?: return
        if (s.checkSolved()) { tutStep = null; tutPhase = 2; tutVersion++; return }
        val solver = LogicSolver(s.n, s.puzzle.regions)
        val cand = BooleanArray(s.n * s.n) { s.cells[it] != com.tuestudio.constelia.core.Cell.X }
        tutStep = solver.nextStep(cand, s.stars())
        tutVersion++
    }

    /** En el cielo guiado solo vale tocar la celda que indica el paso. */
    fun tutorialTap(i: Int) {
        val s = tutSession ?: return
        val step = tutStep ?: return
        val target = step.placeStars.firstOrNull()
        if (target == null) { tutMessage = tr("Ahora pulsa \"Marcar las X\" para anotar dónde NO va estrella."); return }
        if (i == target) {
            s.cells[i] = com.tuestudio.constelia.core.Cell.STAR
            tutMessage = tr("¡Bien! ✦")
            computeTutStep()
        } else {
            tutMessage = tr("Esa no. Busca la celda con el borde dorado.")
            tutVersion++
        }
    }

    fun tutorialApplyX() {
        val s = tutSession ?: return
        val step = tutStep ?: return
        for (i in step.eliminate) s.cells[i] = com.tuestudio.constelia.core.Cell.X
        tutMessage = null
        computeTutStep()
    }

    fun finishTutorial() {
        data.tutorialDone = true
        persist()
        tutSession = null
        tutStep = null
        screen = Screen.HOME
        dataVersion++
    }

    // ---------------- Fechas locales ----------------

    fun todayKey(offsetDays: Int = 0): Int {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -offsetDays)
        return dateKeyOf(c)
    }

    private fun dateKeyOf(c: Calendar) =
        c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)

    private fun dayOfWeek(dateKey: Int): Int {
        val c = Calendar.getInstance()
        c.set(dateKey / 10000, (dateKey / 100) % 100 - 1, dateKey % 100)
        val d = c.get(Calendar.DAY_OF_WEEK) // domingo = 1
        return if (d == Calendar.SUNDAY) 7 else d - 1
    }

    fun dailyParams(dateKey: Int) = DailySky.params(dateKey, dayOfWeek(dateKey))

    fun formatDate(dateKey: Int): String {
        val months = listOf(tr("enero"), tr("febrero"), tr("marzo"), tr("abril"), tr("mayo"), tr("junio"), tr("julio"),
            tr("agosto"), tr("septiembre"), tr("octubre"), tr("noviembre"), tr("diciembre"))
        return tr("{0} de {1}", dateKey % 100, months[(dateKey / 100) % 100 - 1])
    }

    // ---------------- Abrir partidas ----------------

    fun openDaily(dateKey: Int = todayKey()) {
        val key = "daily:$dateKey"
        val existing = data.sessions[key]
        if (existing != null) { startSession(key, existing); return }
        var (n, d, seed) = dailyParams(dateKey)
        // Para jugadores nuevos, el cielo del día empieza suave (6×6 Fácil).
        if (data.totalSolved < 3) { n = 6; d = Difficulty.FACIL }
        generateAndStart(key) { Generator.generate(n, d, seed) }
    }

    /** Tamaño y dificultad del Cielo libre: lo que eligió el jugador, y solo él lo cambia (v1.10.2). */
    val freeChoice: Pair<Int, Difficulty> get() {
        val last = data.sessions["free"]
        return com.tuestudio.constelia.core.FreeChoice.of(
            data.freeSize, Difficulty.entries.firstOrNull { it.name == data.freeDiff }, last?.n, last?.puzzle?.difficulty,
            newbie = data.totalSolved < 3, maxSizeWon = data.maxSizeWon, maxDiffWon = data.maxDiffWon,
        )
    }

    fun chooseFree(n: Int, d: Difficulty) {
        data.freeSize = n; data.freeDiff = d.name
        dataVersion++; persist()
    }

    fun openFree() {
        val (n, d) = freeChoice
        // ¿Toca un Cielo ancestral (bono)? Primero se avisa con una pantalla especial.
        val bonus = AncestralSky.bonusFor(data.totalSolved, data.unlockedCultures)
        if (bonus != null) { prepareSpecial(bonus, n, d, replay = false); return }
        generateAndStart("free") { freshPuzzle(n, d) }
    }

    // ---------------- Cielos ancestrales (nivel especial) ----------------

    /** Cultura de la partida en pantalla (null si es un cielo normal). */
    val currentCulture: com.tuestudio.constelia.ui.CultureTheme?
        get() = sessionKey?.takeIf { it.startsWith("ancestral:") }
            ?.let { com.tuestudio.constelia.ui.Cultures.byId(it.removePrefix("ancestral:")) }

    // ---------------- Recompensas por vídeo (v0.8.0) ----------------

    /** Estilo de cultura activo por 24 h (solo culturas desbloqueadas). */
    val dayStyle: com.tuestudio.constelia.ui.CultureTheme?
        get() = data.dayStyle.takeIf { it in data.unlockedCultures && System.currentTimeMillis() < data.dayStyleUntil }
            ?.let { com.tuestudio.constelia.ui.Cultures.byId(it) }

    /** Aspecto del tablero: el de su cultura en un nivel especial; si no, el estilo del día. */
    val boardTheme: com.tuestudio.constelia.ui.CultureTheme? get() = currentCulture ?: dayStyle

    fun activateDayStyle(id: String) {
        if (id !in data.unlockedCultures) return
        data.dayStyle = id
        data.dayStyleUntil = System.currentTimeMillis() + Rewards.DAY_STYLE_MS
        dataVersion++; persist()
    }

    fun clearDayStyle() { data.dayStyle = ""; data.dayStyleUntil = 0L; dataVersion++; persist() }

    /** ¿Ayer no se jugó y la racha se puede salvar hoy con un vídeo? */
    val streakAtRisk: Boolean
        get() = Rewards.streakAtRisk(data.streak, data.lastDailySolved, todayKey(), todayKey(1), todayKey(2),
            data.streakSaveKey, (0 until Rewards.STREAK_SAVE_EVERY_DAYS).map { todayKey(it) })

    /** Racha que se muestra: si ya se rompió (y no se puede salvar), es 0. */
    val shownStreak: Int
        get() = if (data.lastDailySolved == todayKey() || data.lastDailySolved == todayKey(1) || streakAtRisk) data.streak else 0

    fun saveStreak() {
        if (!streakAtRisk) return
        data.lastDailySolved = todayKey(1) // como si ayer se hubiera jugado: hoy la racha sigue
        data.streakSaveKey = todayKey()
        dataVersion++; persist()
    }

    fun extendArchive() {
        data.archiveDays = (data.archiveDays + Rewards.ARCHIVE_STEP_DAYS).coerceAtMost(Rewards.ARCHIVE_MAX_DAYS)
        dataVersion++; persist()
    }

    fun unlockCard(key: String) { if (data.unlockedCards.add(key)) { checkAchievements(); dataVersion++; persist() } }

    /** Antes del 6.º cielo no hay anuncios: estas recompensas son gratis. */
    val rewardsFree get() = !AdPolicy.adsAllowed(data.totalSolved)

    /** Cultura desbloqueada con el último cielo resuelto (para celebrarlo). */
    var lastUnlockedCulture: com.tuestudio.constelia.ui.CultureTheme? = null
        private set

    /** Nivel especial que se está anunciando en la pantalla de aviso. */
    var specialCulture by mutableStateOf<com.tuestudio.constelia.ui.CultureTheme?>(null)
        private set
    var specialIsReplay = false
        private set
    var specialN = 7
        private set
    var specialD = Difficulty.MEDIO
        private set

    private fun prepareSpecial(id: String, n: Int, d: Difficulty, replay: Boolean) {
        specialCulture = com.tuestudio.constelia.ui.Cultures.byId(id) ?: return
        specialIsReplay = replay
        specialN = n; specialD = d
        screen = Screen.SPECIAL
        SoundPlayer.activation()
    }

    /** "Comenzar" en la pantalla de aviso. */
    fun startSpecial() {
        val c = specialCulture ?: return
        generateAndStart("ancestral:${c.id}") { freshPuzzle(specialN, specialD) }
    }

    fun cancelSpecial() { specialCulture = null; screen = Screen.HOME }

    /** Volver a jugar una cultura ya desbloqueada (después del vídeo opcional). */
    fun replayCulture(id: String) {
        if (id !in data.unlockedCultures) return
        // v1.10.2: antes era siempre 7×7 Medio, sin mirar lo que el jugador había elegido.
        val (n, d) = freeChoice
        prepareSpecial(id, n, d, replay = true)
    }

    /** Solo pruebas: elige tamaño y dificultad («8,EXPERTO») y vuelve a jugar una cultura, como desde su pantalla. */
    fun debugChoice(spec: String) {
        val (n, d) = spec.split(",")
        data.maxSizeWon = 10; data.maxDiffWon = 3
        data.unlockedCultures += "polinesia"
        chooseFree(n.toInt(), Difficulty.valueOf(d))
        replayCulture("polinesia")
    }

    /** Solo para pruebas (versión debug): muestra el aviso de nivel especial de una cultura. */
    fun debugOpenSpecial(id: String, play: Boolean = false) {
        prepareSpecial(id, 6, Difficulty.FACIL, replay = false)
        if (play) { data.verifyIntroSeen = true; startSpecial() }
    }

    /** Solo pruebas: racha en riesgo y una cultura desbloqueada (para las capturas). */
    fun debugRewards() {
        data.streak = 4; data.lastDailySolved = todayKey(2); data.streakSaveKey = 0
        data.unlockedCultures += "azteca"
        dataVersion++; persist()
        screen = Screen.HOME
    }

    /** Solo pruebas: cielo fijo para grabar el video promocional ("n,semilla,dificultad"). */
    fun debugDemo(spec: String) {
        data.verifyIntroSeen = true
        val parts = spec.split(",")
        val n = parts.getOrNull(0)?.toIntOrNull() ?: 7
        val seed = parts.getOrNull(1)?.toIntOrNull() ?: 2026
        val d = Difficulty.entries.firstOrNull { it.name == parts.getOrNull(2) } ?: Difficulty.MEDIO
        generateAndStart("free") { Generator.generate(n, d, seed) }
    }

    /** Solo pruebas (v1.4): progreso de ejemplo para las capturas de logros y estadísticas. */
    fun debugProgress() {
        val now = System.currentTimeMillis()
        val rnd = java.util.Random(7)
        val sizes = intArrayOf(5, 6, 6, 7, 7, 7, 8, 8, 9, 10)
        for (k in 0 until 26) {
            val n = sizes[k % sizes.size]
            val d = Difficulty.entries[(k / 3) % 4]
            val t = (n * n * 2500L + rnd.nextInt(90_000)) / (1 + k / 12)
            data.records += com.tuestudio.constelia.data.SolveRecord(
                now - (26 - k) * 86_400_000L + 3_600_000L * (k % 9), n, d.label, t, if (k % 4 == 0) 1 else 0,
                "Orión", if (k % 3 == 0) "Cielo del día" else "Cielo libre", "CNST-TEST-$k",
            )
            if (data.bestTimes[n]?.let { t < it } != false) data.bestTimes[n] = t
            if (k % 3 == 0) data.dailySolved += todayKey(26 - k)
        }
        for (k in 1..6) data.dailySolved += todayKey(k)
        data.totalSolved = maxOf(data.totalSolved, 26)
        data.mapStars = maxOf(data.mapStars, 26); data.maxSizeWon = maxOf(data.maxSizeWon, 8); data.maxDiffWon = maxOf(data.maxDiffWon, 2)
        data.streak = 6; data.bestStreak = 9; data.lastDailySolved = todayKey(1)
        data.shootingCaught = 3
        data.unlockedCultures += "azteca"
        for ((k, m) in missions().withIndex()) if (k == 0) m.add(m.target) else if (m.target > 1) m.add(1)
        checkAchievements()
        dataVersion++; persist()
        screen = Screen.HOME
    }

    /** Solo pruebas: exportar el arte del juego a PNG. */
    var debugGallery by mutableStateOf(false)

    /** Solo pruebas: ficha ampliada abierta. */
    var debugFacts by mutableStateOf<String?>(null)

    /** Solo pruebas: cielo 5×5 con una estrella por poner (y otra mal puesta) y el rescate ofrecido (para las capturas). */
    fun debugRescue() {
        data.verifyIntroSeen = true
        val p = Generator.generate(5, Difficulty.FACIL, 4242)
        val s = GameSession(p)
        // Como en la vida real: una de las estrellas está mal puesta, así el final
        // automático tiene que moverla antes de encender la última.
        for (r in 0 until p.n - 2) s.cells[r * p.n + p.solution[r]] = com.tuestudio.constelia.core.Cell.STAR
        val r = p.n - 2
        s.cells[r * p.n + (p.solution[r] + 2) % p.n] = com.tuestudio.constelia.core.Cell.STAR
        startSession("challenge", s)
        offerRescue = true
    }

    /** Solo pruebas (capturas v1.10): cielo empezado con [caught] estrellas fugaces ya atrapadas y una pasando. */
    fun debugStars(caught: Int) {
        data.verifyIntroSeen = caught >= 0
        data.verifyStars = 0; data.verifyUses = 0
        startSession("challenge", GameSession(Generator.generate(7, Difficulty.MEDIO, 2026)))
        preSkyAdPending = false
        repeat(caught.coerceAtLeast(0)) { onStarCaught() }
        if (caught >= 0) { nextPassAt = 0; checkPassingStar(session ?: return) }
    }

    /** Solo pruebas (capturas v1.10): el mapa con [key] recién completa, o la portada con ella paseando. */
    fun debugAwake(key: String, home: Boolean) {
        val m = com.tuestudio.constelia.ui.StarMap.list.firstOrNull { it.cons.key == key } ?: return
        data.mapStars = m.startAt + m.size
        data.totalSolved = maxOf(data.totalSolved, 1)
        data.mapSeen = if (home) data.mapStars else data.mapStars - 2
        dataVersion++; persist()
        screen = if (home) Screen.HOME else Screen.MAP
    }

    /** Solo pruebas (capturas v1.10): las tres misiones cumplidas, con el premio por abrir. */
    fun debugMissions() {
        data.missionsClaimed = false
        for (m in missions()) m.add(m.target)
        data.totalSolved = maxOf(data.totalSolved, 1)
        dataVersion++; persist(); screen = Screen.HOME
    }

    /** Solo pruebas (capturas v1.10): resuelve un cielo y muestra el final. */
    fun debugSolved() {
        data.verifyIntroSeen = true
        val p = Generator.generate(6, Difficulty.DIFICIL, 77)
        val s = GameSession(p, elapsedMs = 83_000)
        startSession("free", s)
        preSkyAdPending = false
        for (r in 0 until p.n) s.cells[r * p.n + p.solution[r]] = Cell.STAR
        afterChange()
    }

    /** Solo pruebas (capturas v1.8): 0 = ventana "¿Otra pista?"; 1..3 = pista en esa escena. */
    fun debugHint(level: Int) {
        data.verifyIntroSeen = true
        val p = Generator.generate(7, Difficulty.MEDIO, 2026)
        startSession("free", GameSession(p))
        preSkyAdPending = false
        // De 11 en adelante: la tercera pista del cielo (la decena dice cuántas se aplican antes).
        repeat((level / 10) * 2) {
            val sess = session ?: return
            val h = com.tuestudio.constelia.core.HintEngine.hint(sess) ?: return@repeat
            sess.setAll(h.targets, when (h.act) {
                com.tuestudio.constelia.core.HintEngine.Act.STAR -> com.tuestudio.constelia.core.Cell.STAR
                com.tuestudio.constelia.core.HintEngine.Act.CROSS -> com.tuestudio.constelia.core.Cell.X
                else -> com.tuestudio.constelia.core.Cell.EMPTY
            })
        }
        if (level <= 0) offerRewardedHint = true else giveNewHint(level % 10 - 1)
    }

    /** Constelación que revela un cielo (oficial o de su cultura). */
    fun constellationFor(s: GameSession): com.tuestudio.constelia.ui.Constellation =
        currentEvent?.let { com.tuestudio.constelia.ui.Constellations.byKey(it.constellation) }
            ?: com.tuestudio.constelia.ui.Constellations.forPuzzle(s.puzzle.code, s.n, currentCulture?.id)

    private fun freshPuzzle(n: Int, d: Difficulty): com.tuestudio.constelia.core.Puzzle {
        run {
            // Ningún cielo se repite, ni girado ni en espejo (ficha v2.2, punto 14).
            var p = Generator.generate(n, d, Random.nextInt(ChallengeCode.SEED_MASK))
            var tries = 0
            while (BoardKey.canonical(p.n, p.regions) in data.history && tries++ < 20) {
                p = Generator.generate(n, d, Random.nextInt(ChallengeCode.SEED_MASK))
            }
            return p
        }
    }

    /** @return false si el código no es válido. */
    fun openChallenge(code: String): Boolean {
        val dec = ChallengeCode.decode(code) ?: return false
        generateAndStart("challenge") { Generator.generate(dec.n, dec.difficulty, dec.seed) }
        return true
    }

    fun continueActive() {
        val key = sessionKey ?: return
        val s = session ?: return
        startSession(key, s)
    }

    private fun generateAndStart(key: String, gen: () -> com.tuestudio.constelia.core.Puzzle) {
        if (loading) return
        loading = true
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) { gen() }
            loading = false
            startSession(key, GameSession(puzzle))
        }
    }

    private fun startSession(key: String, s: GameSession) {
        if (BuildConfig.DEBUG) android.util.Log.i("ConsteliaDemo", "solution ${s.n} ${s.puzzle.solution.joinToString(",")}")
        message = null // un aviso de la partida anterior no debe aparecer en la nueva
        data.sessions[key] = s
        data.activeKey = key
        session = s
        sessionKey = key
        selectedCell = -1
        clearTransient()
        offerRescue = false; rescueStars = 0; wrongMoves = 0; lastStarSinceMs = -1L; autoSolving = false; autoCell = -1
        // Si el cielo anterior se terminó con ayuda, este empieza con un anuncio
        // (cualquier dificultad). "Cielo despejado" sigue librando de anuncios.
        if (data.adBeforeNextSky && !s.solved) {
            if (System.currentTimeMillis() < data.clearSkyUntil) { data.adBeforeNextSky = false }
            else preSkyAdPending = true
        }
        fx.clear()
        missionZones.clear(); missionZones.addAll(com.tuestudio.constelia.core.SkyEvents.closedRegions(s))
        closedRegions.clear(); closedRegions.addAll(com.tuestudio.constelia.core.SkyEvents.closedRegions(s))
        shootingThisSky = 0
        nextPassAt = s.elapsedMs + com.tuestudio.constelia.core.SkyEvents.firstPassMs(Random)
        verifyIntro = !data.verifyIntroSeen && !s.solved
        lastLitStar = null
        lastEarned = null
        lastChest = null
        lastPromotion = null
        boardVersion++
        screen = if (s.solved) Screen.REVEAL else Screen.GAME
        revealReady = true
        persist()
        startTicker()
        if (!s.solved) Telemetry.skyStart(Telemetry.modeOf(key, currentCulture != null, currentEvent != null), s.n, s.puzzle.difficulty.name.lowercase())
    }

    fun goHome() {
        persist()
        screen = Screen.HOME
        dataVersion++
    }

    // ---------------- Cronómetro ----------------

    fun onResume() {
        running = true
        foreground = true
        checkNewDay()
        startTicker()
        // Si volvemos a la constelación, vuelve su música de fondo.
        if (screen == Screen.SHARED || (screen == Screen.REVEAL && revealReady)) SoundPlayer.startAmbient()
    }

    fun onPause() {
        running = false
        foreground = false
        SoundPlayer.stopAll()
        // Guardado inmediato al salir de la app (llamada, mensaje, etc.).
        store.saveNow(data)
        refreshWidget()
    }

    private fun startTicker() {
        if (tickJob?.isActive == true) return
        tickJob = viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            var sinceSave = 0L
            while (isActive) {
                delay(1000)
                val now = SystemClock.elapsedRealtime()
                val s = session
                if (running && screen == Screen.GAME && s != null && !s.solved && !preSkyAdPending && !autoSolving && !verifyIntro) {
                    val dt = (now - last).coerceIn(0, 2000)
                    s.elapsedMs += dt
                    sinceSave += dt
                    if (sinceSave >= 10_000) { persist(); sinceSave = 0 }
                    checkRescue(s)
                    checkPassingStar(s)
                }
                last = now
            }
        }
    }

    // ---------------- Toques ----------------

    /** Mientras va el anuncio de entrada o el final automático, el tablero no se toca. */
    private val inputLocked get() = autoSolving || preSkyAdPending

    fun onCellTap(i: Int, longPress: Boolean) {
        val s = session ?: return
        if (inputLocked) return
        if (hintState != null) { hintTap(i); return }
        selectedCell = i
        val wasStar = s.cells[i] == Cell.STAR
        val before = s.cells.copyOf()
        val changed = s.tap(i, mode, data.settings.autoX, data.settings.starByLongPress, longPress)
        if (changed) countWrongMove(s, before)
        if (changed && !wasStar && s.cells[i] == Cell.STAR) {
            val stars = s.stars()
            if (Rules.placementBreaksRule(s.n, s.puzzle.regions, stars, i)) {
                // Estrella en un lugar donde no puede ir (queda roja): sonido de error
                // y una nube pasa sobre las estrellas que chocan.
                SoundPlayer.error()
                fx.cloud(s.conflicts())
            } else {
                // Estrella bien puesta: campanita (nota según cuántas van) y sus vecinas titilan.
                SoundPlayer.chime((stars.count { it } - 1).coerceIn(0, 9), 0.22)
                fx.twinkle(i)
            }
        }
        if (changed) afterChange() else boardVersion++
    }

    private var dragBeforeCells: IntArray? = null
    fun onDragStart(i: Int) {
        if (inputLocked || hintState != null) return
        dragBeforeCells = session?.cells?.copyOf()
        session?.dragStart(i); selectedCell = i; boardVersion++
    }
    fun onDragOver(i: Int) { if (inputLocked || hintState != null) return; session?.dragOver(i); boardVersion++ }
    fun onDragEnd() {
        if (inputLocked || hintState != null) return
        val s = session ?: return
        val before = dragBeforeCells; dragBeforeCells = null
        if (s.dragEnd()) { if (before != null) countWrongMove(s, before); afterChange() }
    }

    fun undo() { if (!inputLocked && session?.undo() == true) afterChange() }
    fun redo() { if (!inputLocked && session?.redo() == true) afterChange() }

    /** Cuenta el toque si fue equivocado estando ya en la última estrella. */
    private fun countWrongMove(s: GameSession, before: IntArray) {
        val starsBefore = before.count { it == Cell.STAR }
        val inPhase = starsBefore >= s.n - 1 || s.cells.count { it == Cell.STAR } >= s.n - 1
        if (inPhase && com.tuestudio.constelia.core.Rescue.isWrongMove(s.puzzle, before, s.cells)) wrongMoves++
    }
    fun clearX() { if (session?.clearAllX() == true) afterChange() }
    fun clearPencil() { if (session?.clearPencil() == true) afterChange() }

    private fun clearTransient() {
        errorCell = -1
        verifyArmed = false
        hintState = null
        offerRewardedHint = false
    }

    private fun afterChange() {
        clearTransient()
        message = null
        boardVersion++
        val s = session ?: return
        if (s.checkSolved()) onSolved(s) else { checkClosedRegions(s); checkRescue(s) }
        persist()
    }

    fun persist() = store.save(data)

    // ---------------- Verificar ----------------

    /**
     * Primer toque: cuántos errores. Segundo toque: señala la celda.
     * v1.10: empieza dormido; cada 5 estrellas fugaces dan un uso. El uso se gasta
     * en el primer toque y el segundo (ver cuál es) va incluido.
     */
    fun verify() {
        val s = session ?: return
        if (inputLocked) return
        if (!verifyArmed) {
            if (data.verifyUses <= 0) {
                val left = VerifyPower.STARS_PER_USE - data.verifyStars
                message = if (left == 1) tr("✓ Verificar está dormido. Atrapa 1 estrella fugaz más para activarlo 🌠")
                else tr("✓ Verificar está dormido. Atrapa {0} estrellas fugaces más para activarlo 🌠", left)
                return
            }
            if (s.cells.all { it == Cell.EMPTY }) {
                message = tr("Aún no hay nada que revisar: pon una estrella o una X y guarda tu Verificar.")
                return
            }
            data.verifyUses--
            if (BuildConfig.DEBUG) android.util.Log.i("ConsteliaDemo", "verify used ${data.verifyUses}")
            dataVersion++; persist()
        }
        val report = Verifier.check(s)
        if (report.ok) {
            val placed = s.stars().count { it }
            message = if (placed < s.n) tr("Vas bien: nada está mal. Faltan {0} estrellas. Sigue buscando ✦", s.n - placed)
            else tr("Todo correcto ✦")
            verifyArmed = false
            errorCell = -1
        } else if (!verifyArmed) {
            val k = report.errors.size
            message = if (k == 1) tr("Hay 1 marca que no encaja. Toca Verificar otra vez para verla.")
            else tr("Hay {0} marcas que no encajan. Toca Verificar otra vez para ver una.", k)
            verifyArmed = true
        } else {
            errorCell = report.errors.first()
            message = tr("Esta marca no encaja con el cielo.")
        }
        boardVersion++
    }

    // ---------------- Pistas graduales ----------------

    /** El jugador pide una pista (nunca se muestran solas). */
    fun requestHint() {
        val s = session ?: return
        if (hintState != null) { nextHintScene(); return }
        val freeHint = s.hintsUsed == 0 || !AdPolicy.adsAllowed(data.totalSolved)
        when {
            freeHint -> { giveNewHint(); Telemetry.hint("gratis") }
            data.starHints > 0 -> {
                Telemetry.hint("estrella_fugaz") // nombre histórico: pista guardada
                // Pista guardada (cofres y cielos difíciles sin pistas): no hace falta vídeo.
                val used = s.hintsUsed
                giveNewHint()
                if (s.hintsUsed > used) {
                    data.starHints--
                    dataVersion++
                    persist()
                    message = tr("☄ Usaste una pista guardada (te quedan {0}).", data.starHints)
                }
            }
            else -> offerRewardedHint = true
        }
    }

    fun giveNewHint(step: Int = 0, free: Boolean = false) {
        val s = session ?: return
        offerRewardedHint = false
        val h = HintEngine.hint(s) ?: return
        if (!free) s.hintsUsed++
        errorCell = -1; selectedCell = -1; message = null
        hintState = HintState(h, step.coerceIn(0, h.scenes.lastIndex))
        SoundPlayer.chime(4, 0.22)
        boardVersion++
        persist()
    }

    /** «Siguiente»: pasa a la escena que sigue. */
    fun nextHintScene() {
        val h = hintState ?: return
        if (h.isLast) return
        hintState = HintState(h.hint, h.step + 1)
        SoundPlayer.chime(4 + h.step + 1, 0.22)
        boardVersion++
    }

    /** Vuelve a contar la pista desde el principio. */
    fun replayHint() { hintState = hintState?.let { HintState(it.hint, 0) }; boardVersion++ }

    /** Un toque en el tablero con la pista abierta: avanza el cuento o, en la última escena, hace la jugada. */
    private fun hintTap(i: Int) {
        val h = hintState ?: return
        if (!h.isLast) { nextHintScene(); return }
        if (i in h.hint.targets) applyHint() else { hintMiss++; SoundPlayer.chime(1, 0.15) }
    }

    /** Toques fuera de lugar en la última escena: Lucero salta para decir «aquí». */
    var hintMiss by mutableIntStateOf(0)
        private set

    /** Hace lo que enseña la pista (un solo paso de Deshacer). */
    fun applyHint() {
        val s = session ?: return
        val h = hintState?.hint ?: return
        if (inputLocked) return
        val changed = s.setAll(h.targets, when (h.act) {
            HintEngine.Act.STAR -> Cell.STAR
            HintEngine.Act.CROSS -> Cell.X
            HintEngine.Act.REMOVE -> Cell.EMPTY
        })
        if (!changed) { dismissHint(); return }
        when (h.act) {
            HintEngine.Act.STAR -> { SoundPlayer.chime((s.cells.count { it == Cell.STAR } - 1).coerceIn(0, 9), 0.25); fx.twinkle(h.cell) }
            else -> SoundPlayer.chime(6, 0.2)
        }
        afterChange()
        if (s.solved) return
        message = h.lesson
        // Marcar lo que ya tapaban las estrellas solo ordena: la pista de verdad sigue, sin costo.
        if (h.warmUp) giveNewHint(free = true)
    }

    // ---------------- Rescate de la última estrella ----------------

    private fun checkRescue(s: GameSession) {
        if (s.solved || autoSolving) { offerRescue = false; return }
        val stars = s.cells.count { it == Cell.STAR }
        val inPhase = com.tuestudio.constelia.core.Rescue.inLastStarPhase(s.n, stars, s.solved)
        if (inPhase && lastStarSinceMs < 0) lastStarSinceMs = s.elapsedMs
        // Si ya se arregló alguna estrella con el rescate, la ayuda sigue disponible
        // aunque al quitar una mal puesta queden menos de n-1 estrellas.
        val helpPhase = inPhase || rescueStars > 0
        if (offerRescue && !helpPhase) offerRescue = false
        if (offerRescue || !helpPhase || offerRewardedHint) return
        val stuck = wrongMoves >= com.tuestudio.constelia.core.Rescue.WRONG_MOVES ||
            s.elapsedMs - lastStarSinceMs >= com.tuestudio.constelia.core.Rescue.STUCK_MS
        if (stuck && lastStarSinceMs >= 0) {
            hintState = null
            offerRescue = true
            boardVersion++
        }
    }

    /** "No, gracias" / "Sigo yo": se vuelve a ofrecer tras otros 5 toques equivocados o 2 minutos más. */
    fun declineRescue() {
        offerRescue = false
        wrongMoves = 0
        session?.let { lastStarSinceMs = it.elapsedMs }
    }

    /**
     * Una estrella por vídeo (v1.8.0, como las pistas de Añil): tras el vídeo
     * (o gratis antes del 6.º cielo) el juego arregla UNA estrella a la vista:
     * si hay una mal puesta la quita y enciende la correcta de su fila; si no,
     * enciende una de las que faltan. Si el cielo sigue sin completarse, el
     * aviso vuelve a ofrecer otra estrella con otro vídeo.
     */
    fun startAutoSolve() {
        val s = session ?: return
        if (s.solved || autoSolving) return
        offerRescue = false
        hintState = null
        errorCell = -1
        autoSolving = true
        // Si ya hay anuncios, el próximo cielo empezará con uno (cualquier dificultad).
        val adNext = AdPolicy.adsAllowed(data.totalSolved)
        message = tr("✦ Mira cómo se acomoda una estrella…")
        boardVersion++
        viewModelScope.launch {
            // Esperar a volver a la pantalla después del vídeo.
            while (!foreground) delay(150)
            delay(700)
            val before = s.snapshot()
            val steps = com.tuestudio.constelia.core.Rescue.oneStarSteps(s.puzzle, s.cells)
            val fixedWrong = steps.any { it.value == Cell.EMPTY }
            var placed = s.cells.count { it == Cell.STAR }
            for (st in steps) {
                autoCell = st.cell; selectedCell = st.cell; boardVersion++
                delay(420)
                s.cells[st.cell] = st.value
                if (st.value == Cell.STAR) {
                    s.pencil[st.cell] = false
                    placed++
                    SoundPlayer.chime((placed - 1).coerceIn(0, 9), 0.25)
                    fx.twinkle(st.cell)
                } else {
                    placed--
                    SoundPlayer.chime(0, 0.15)
                }
                boardVersion++
                delay(480)
            }
            autoCell = -1
            selectedCell = -1
            s.undoStack.addLast(before)
            s.hintsUsed++
            rescueStars++
            if (adNext) data.adBeforeNextSky = true
            autoSolving = false
            afterChange()
            if (!s.solved) {
                message = if (fixedWrong) tr("✦ Corregí una estrella mal puesta y encendí la buena.")
                    else tr("✦ Encendí una estrella más.")
                // ¿Aún no sale? Se ofrece otra estrella con otro vídeo.
                wrongMoves = 0; lastStarSinceMs = s.elapsedMs
                offerRescue = true
                boardVersion++
            }
        }
    }

    /** El tablero de juego pide mostrar el anuncio de entrada (una sola vez). */
    fun claimPreSkyAd(): Boolean {
        if (!preSkyAdPending || preSkyAdShowing) return false
        preSkyAdShowing = true
        return true
    }

    fun onPreSkyAdFinished(impression: Boolean) {
        preSkyAdShowing = false
        preSkyAdPending = false
        data.adBeforeNextSky = false
        if (impression) {
            data.solvedSinceLastAd = 0
            data.lastInterstitialAt = System.currentTimeMillis()
        }
        persist()
    }

    fun dismissHint() { hintState = null; boardVersion++ }

    fun grantClearSky(ms: Long) {
        val now = System.currentTimeMillis()
        data.clearSkyUntil = AdPolicy.clearSkyUntil(data.clearSkyUntil, now, ms)
        dataVersion++
        persist()
    }

    // ---------------- Cielo resuelto ----------------

    private fun onSolved(s: GameSession) {
        hintState = null
        fx.clear()
        data.totalSolved++
        // v1.8: recompensas según dificultad y tamaño (core/SkyRewards.kt).
        val earned = com.tuestudio.constelia.core.SkyRewards.earned(s.n, s.puzzle.difficulty, s.hintsUsed, data.maxSizeWon, data.maxDiffWon)
        lastEarned = earned
        data.maxSizeWon = maxOf(data.maxSizeWon, s.n)
        data.maxDiffWon = maxOf(data.maxDiffWon, s.puzzle.difficulty.ordinal)
        if (earned.hints > 0) data.starHints = (data.starHints + earned.hints).coerceAtMost(com.tuestudio.constelia.core.SkyEvents.MAX_STAR_HINTS)
        // Mapa de viaje: este cielo enciende las siguientes estrellas reales (1 a 5 según el nivel).
        data.mapStars += earned.stars
        lastLitStar = com.tuestudio.constelia.ui.StarMap.star(mapLit)
        // v1.8: cofres estelares (uno cada 3 cielos; su tipo lo da la dificultad más alta).
        val step = com.tuestudio.constelia.core.Chests.afterSolve(data.chestProgress, data.chestBestDiff, s.puzzle.difficulty)
        data.chestProgress = step.progress; data.chestBestDiff = step.bestDiff
        lastChest = step.won
        step.won?.let { w ->
            val all = com.tuestudio.constelia.core.Chests.add(chests, w)
            data.chests.clear(); data.chests.addAll(all.map { it.name })
        }
        // v1.8: subir de dificultad solo (cielo libre rápido y sin pistas, dos seguidos).
        lastPromotion = null
        if (sessionKey == "free") {
            val fast = com.tuestudio.constelia.core.AutoLevel.isFast(s.n, s.puzzle.difficulty, s.elapsedMs, s.hintsUsed)
            data.fastStreak = com.tuestudio.constelia.core.AutoLevel.nextStreak(data.fastStreak, data.fastStreakDiff, s.puzzle.difficulty, fast)
            data.fastStreakDiff = s.puzzle.difficulty.ordinal
            lastPromotion = com.tuestudio.constelia.core.AutoLevel.promoteTo(data.fastStreak, s.puzzle.difficulty)
        }
        // Los cielos gratis no cuentan para el intervalo: el primer intersticial
        // posible llega 3 cielos DESPUÉS de los 5 primeros.
        if (data.totalSolved > AdPolicy.FREE_SKIES) data.solvedSinceLastAd++
        val key = sessionKey ?: ""
        val culture = currentCulture
        Telemetry.skyEnd(Telemetry.modeOf(key, culture != null, currentEvent != null), s.n, s.puzzle.difficulty.name.lowercase(), s.elapsedMs / 1000, s.hintsUsed, data.totalSolved)
        data.history += BoardKey.canonical(s.n, s.puzzle.regions)
        solvedAt = System.currentTimeMillis()
        val pendingMissions = missions().filter { !it.done }
        data.records += com.tuestudio.constelia.data.SolveRecord(
            atMs = solvedAt, n = s.n, difficulty = s.puzzle.difficulty.label, timeMs = s.elapsedMs,
            hints = s.hintsUsed, constellation = constellationFor(s).name,
            mode = when {
                key.startsWith("daily:") -> "Cielo del día"; key == "challenge" -> "Reto"
                culture != null -> culture.title
                currentEvent != null -> currentEvent!!.title
                else -> "Cielo libre"
            },
            code = s.puzzle.code,
        )
        // Cielo ancestral: al resolverlo, la cultura queda desbloqueada.
        lastUnlockedCulture = if (culture != null && data.unlockedCultures.add(culture.id)) culture else null
        val best = data.bestTimes[s.n]
        lastSolveWasRecord = best != null && s.elapsedMs < best
        if (best == null || s.elapsedMs < best) data.bestTimes[s.n] = s.elapsedMs
        com.tuestudio.constelia.play.PlayGames.submitSolve(s.n, s.elapsedMs, data.totalSolved)
        lastSolveWasDaily = false
        if (key.startsWith("daily:")) {
            val dk = key.removePrefix("daily:").toInt()
            if (dk != todayKey() && dk !in data.dailySolved) data.archiveSolved++
            data.dailySolved += dk
            if (dk == todayKey()) {
                lastSolveWasDaily = true
                // Cielo del día sin pistas = 15 min de "Cielo despejado".
                if (s.hintsUsed == 0) grantClearSky(AdPolicy.CLEAR_SKY_DAILY_NO_HINTS_MS)
            }
        }
        // v1.10: cualquier cielo cuenta para la racha. Se calcula por fechas locales: un cierre
        // o un anuncio colgado no la rompe.
        streakGrew = data.lastDailySolved != todayKey()
        data.streak = Rewards.nextStreak(data.streak, data.lastDailySolved, todayKey(), todayKey(1))
        data.lastDailySolved = todayKey()
        data.bestStreak = maxOf(data.bestStreak, data.streak)
        // v1.10: misiones de la noche.
        missions()
        lastMissions = pendingMissions.filter { it.done }
        currentEvent?.let { data.eventsSolved += it.id }
        // v1.4: logros nuevos (se celebran en la revelación) y reseña de Google Play.
        lastNewAchievements = checkAchievements()
        reviewPending = !data.reviewAsked && data.totalSolved >= REVIEW_AFTER_SOLVED && s.hintsUsed == 0
        // Guardar TODO antes de cualquier anuncio (contrato, punto 7).
        store.saveNow(data)
        refreshWidget()
        dataVersion++
        revealReady = false
        solveFlowPending = true
        solvedEvent++
    }

    /** Evita repetir el flujo (y el anuncio) si la pantalla se recrea, por ejemplo al girar. */
    private var solveFlowPending = false
    fun consumeSolveFlow(): Boolean {
        val p = solveFlowPending
        solveFlowPending = false
        return p
    }

    /** ¿Toca intersticial según el contrato? */
    fun interstitialAllowedNow(): Boolean = AdPolicy.canShowInterstitial(
        totalSolved = data.totalSolved,
        solvedSinceLastAd = data.solvedSinceLastAd,
        lastInterstitialAtMs = data.lastInterstitialAt,
        nowMs = System.currentTimeMillis(),
        clearSkyUntilMs = data.clearSkyUntil,
    )

    fun onInterstitialFinished(impression: Boolean) {
        // Solo cuenta como "anuncio visto" si hubo impresión real.
        if (impression) {
            data.solvedSinceLastAd = 0
            data.lastInterstitialAt = System.currentTimeMillis()
            persist()
        }
        revealReady = true
    }

    fun showReveal() { screen = Screen.REVEAL }

    /** El siguiente cielo va siempre con el tamaño y la dificultad que eligió el jugador. */
    fun nextAfterReveal() {
        // Siguió sin aceptar subir de dificultad: se le volverá a proponer tras otros dos rápidos.
        if (lastPromotion != null) { lastPromotion = null; data.fastStreak = 0; persist() }
        if (sessionKey == "free" || currentCulture != null) openFree() else goHome()
    }

    /** El jugador aceptó subir de dificultad tras dos cielos rápidos y sin pistas. */
    fun acceptPromotion() {
        val up = lastPromotion ?: return
        val n = session?.n ?: return
        data.maxDiffWon = maxOf(data.maxDiffWon, up.ordinal - 1)
        data.fastStreak = 0
        lastPromotion = null
        chooseFree(n, up)
        openFree()
    }

    // ---------------- Logros, rango y eventos (v1.4.0) ----------------

    /** Logros ganados con el último cielo (se celebran en la revelación). */
    var lastNewAchievements: List<com.tuestudio.constelia.core.Achievements.Def> = emptyList()
        private set

    /** Lo que miran los logros, sacado de lo que ya se guarda. */
    fun achievementInput(): com.tuestudio.constelia.core.Achievements.Input {
        val cal = Calendar.getInstance()
        val solves = data.records.map { r ->
            cal.timeInMillis = r.atMs
            com.tuestudio.constelia.core.Achievements.Solve(
                r.n, Difficulty.entries.firstOrNull { it.label == r.difficulty || it.name == r.difficulty },
                r.timeMs, r.hints, r.mode, cal.get(Calendar.HOUR_OF_DAY),
            )
        }
        return com.tuestudio.constelia.core.Achievements.Input(
            totalSolved = data.totalSolved, solves = solves, bestStreak = data.bestStreak,
            dailyCount = data.dailySolved.size, cultures = data.unlockedCultures.size,
            culturesTotal = com.tuestudio.constelia.ui.Cultures.all.size,
            mapCompleted = com.tuestudio.constelia.ui.StarMap.completed(mapLit), mapLit = mapLit,
            mapTotal = com.tuestudio.constelia.ui.StarMap.total, shootingCaught = data.shootingCaught,
            archiveSolved = data.archiveSolved, eventsSolved = data.eventsSolved.size, cards = data.unlockedCards.size,
        )
    }

    /** Anota los logros recién cumplidos y los devuelve. */
    fun checkAchievements(): List<com.tuestudio.constelia.core.Achievements.Def> {
        val fresh = com.tuestudio.constelia.core.Achievements.newlyDone(achievementInput(), data.achievements.keys)
        if (fresh.isEmpty()) return fresh
        val now = System.currentTimeMillis()
        for (a in fresh) data.achievements[a.id] = now
        dataVersion++
        persist()
        return fresh
    }

    /** Logros nuevos que el jugador aún no vio en su pantalla. */
    val unseenAchievements: Int get() = (data.achievements.size - data.achievementsSeen).coerceAtLeast(0)

    fun markAchievementsSeen() {
        if (data.achievementsSeen != data.achievements.size) { data.achievementsSeen = data.achievements.size; persist(); dataVersion++ }
    }

    /** Rango de astrónomo según las estrellas encendidas en el mapa. */
    val rank get() = com.tuestudio.constelia.core.Ranks.of(mapLit)
    val nextRank get() = com.tuestudio.constelia.core.Ranks.next(mapLit)

    /** Evento astronómico de la partida en pantalla (null si no es un cielo de evento). */
    val currentEvent: com.tuestudio.constelia.core.AstroEvents.Event?
        get() = sessionKey?.takeIf { it.startsWith("event:") }?.let { com.tuestudio.constelia.core.AstroEvents.byId(it.removePrefix("event:")) }

    /** Evento astronómico de hoy (o null). */
    fun todayEvent(): com.tuestudio.constelia.core.AstroEvents.Event? = com.tuestudio.constelia.core.AstroEvents.today(todayKey())

    fun openEvent(e: com.tuestudio.constelia.core.AstroEvents.Event) {
        val key = "event:${e.id}"
        data.sessions[key]?.let { startSession(key, it); return }
        val (n, d, seed) = com.tuestudio.constelia.core.AstroEvents.params(e, data.totalSolved < 3)
        generateAndStart(key) { Generator.generate(n, d, seed) }
    }

    // ---------------- Reseña de Google Play (v1.4.0) ----------------

    /** Tras el 5.º cielo, al terminar uno sin pistas, se pide la reseña una sola vez. */
    var reviewPending = false
        private set

    fun consumeReview(): Boolean {
        if (!reviewPending) return false
        reviewPending = false
        data.reviewAsked = true
        persist()
        return true
    }

    // ---------------- Widget y borrar progreso (v1.4.0) ----------------

    fun refreshWidget() {
        runCatching { com.tuestudio.constelia.widget.DailyWidget.refresh(getApplication<Application>(), data) }
    }

    /** "Borrar mi progreso": borra todo lo guardado y reinicia la app como nueva. */
    fun wipeAll(activity: android.app.Activity) {
        com.tuestudio.constelia.notify.Alerts.cancelAll(activity)
        com.tuestudio.constelia.i18n.Language.clear(activity)
        store.wipe()
        val restart = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
            ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity.finishAffinity()
        if (restart != null) activity.startActivity(restart)
        Runtime.getRuntime().exit(0)
    }

    /** v1.5: Play Juegos. Sube una copia del progreso a la nube. */
    fun cloudSave(activity: android.app.Activity) {
        val pg = com.tuestudio.constelia.play.PlayGames
        pg.status = tr("Guardando en la nube…")
        val desc = tr("{0} cielos resueltos · racha {1}", data.totalSolved, data.streak)
        pg.saveToCloud(activity, store.exportJson(data), desc) { ok ->
            pg.status = if (ok) tr("✓ Progreso guardado en la nube.") else tr("No se pudo guardar. Revisa tu conexión e inténtalo de nuevo.")
        }
    }

    /** v1.5: Play Juegos. Trae la copia de la nube y reinicia el juego con ella. */
    fun cloudRestore(activity: android.app.Activity) {
        val pg = com.tuestudio.constelia.play.PlayGames
        pg.status = tr("Buscando tu copia en la nube…")
        pg.loadFromCloud(activity) { json ->
            if (json == null) { pg.status = tr("No hay ninguna copia en la nube todavía."); return@loadFromCloud }
            if (!store.importJson(json)) { pg.status = tr("La copia de la nube no se pudo leer."); return@loadFromCloud }
            val restart = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
                ?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
            activity.finishAffinity()
            if (restart != null) activity.startActivity(restart)
            Runtime.getRuntime().exit(0)
        }
    }

    /** v1.5: cambia el idioma ("" = el del teléfono) y vuelve a dibujar todo. */
    fun changeLanguage(activity: android.app.Activity, code: String) {
        com.tuestudio.constelia.i18n.Language.choose(activity, code)
        refreshWidget()
        activity.recreate()
    }

    // ---------------- Ajustes ----------------

    fun updateSettings(block: (com.tuestudio.constelia.data.Settings) -> Unit) {
        fun alerts() = data.settings.run { listOf(reminder, reminderHour, eventAlerts, notices) }
        val before = alerts()
        block(data.settings)
        if (before != alerts()) com.tuestudio.constelia.notify.Alerts.schedule(getApplication<Application>(), data.settings)
        SoundPlayer.enabled = data.settings.sound
        dataVersion++
        boardVersion++
        persist()
    }

    fun formatTime(ms: Long): String {
        val t = ms / 1000
        return "%02d:%02d".format(t / 60, t % 60)
    }

    fun shareText(): String {
        val s = session ?: return ""
        val p = s.puzzle
        val what = when {
            sessionKey?.startsWith("daily:") == true ->
                tr("Cielo del día · {0}", formatDate(sessionKey!!.removePrefix("daily:").toInt()))
            sessionKey == "challenge" -> tr("Reto")
            currentCulture != null -> tr("{0} (nivel especial)", currentCulture!!.shownTitle)
            currentEvent != null -> "${currentEvent!!.shownTitle} · ${currentEvent!!.icon}"
            else -> tr("Cielo libre")
        }
        val hints = if (s.hintsUsed == 0) tr("sin pistas ✨") else tr("{0} pista(s)", s.hintsUsed)
        val stars = "✦".repeat(p.n)
        val cons = constellationFor(s).shownName
        return tr("✨ {0} encendió {1} en Constelia\n{2} · {3}×{4} {5} · {6} · {7}\n{8}\nMira la constelación: {9}\n¿Te atreves? Código de reto: {10}", data.playerName.ifBlank { tr("Alguien") }, cons, what, p.n, p.n, p.difficulty.shown, formatTime(s.elapsedMs), hints, stars, shareLink(), p.code)
    }
}
