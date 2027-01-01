package com.tuestudio.constelia.data

import android.content.Context
import com.tuestudio.constelia.core.Difficulty
import com.tuestudio.constelia.core.GameSession
import com.tuestudio.constelia.core.Puzzle
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/** Ajustes del jugador. Ningún cambio visual se impone (sección 7.3). */
data class Settings(
    var autoX: Boolean = false,
    var highlight: Boolean = true,
    var starByLongPress: Boolean = false,
    var zen: Boolean = false,
    var adsMuted: Boolean = false,
    var sound: Boolean = true,
    /** v1.0: el cielo sigue la hora real del teléfono (de día se aclara, de noche brilla más). */
    var realSky: Boolean = true,
    /** v1.1: cielo animado y efectos (constelaciones que se dibujan, fugaces, tarjetas que entran). */
    var motion: Boolean = true,
    /** v1.4: recordatorio diario opcional (apagado hasta que el jugador lo active). */
    var reminder: Boolean = false,
    /** v1.4: hora local del recordatorio (0..23). */
    var reminderHour: Int = 19,
    /** v1.8.2: avisos de eventos del cielo (lluvias de estrellas, eclipses, solsticios): la víspera y el día. */
    var eventAlerts: Boolean = false,
    /** v1.9.0: avisos temáticos, hasta 3 al día a horas sorpresa. Reemplazan a los dos anteriores. */
    var notices: Boolean = true,
)

/** Un cielo resuelto, para la pantalla de mejores tiempos. */
data class SolveRecord(
    val atMs: Long,
    val n: Int,
    val difficulty: String,
    val timeMs: Long,
    val hints: Int,
    val constellation: String,
    val mode: String,
    val code: String,
)

/** Todo lo que se guarda en el teléfono. Sin servidor y sin cuentas. */
class AppData {
    val settings = Settings()
    var totalSolved = 0
    var solvedSinceLastAd = 0
    var lastInterstitialAt = 0L
    var clearSkyUntil = 0L
    /** El último cielo se terminó con la ayuda de la última estrella: el siguiente empieza con anuncio. */
    var adBeforeNextSky = false
    var streak = 0
    var bestStreak = 0
    /** Último día que contó para la racha (AAAAMMDD). Desde la v1.10 vale cualquier cielo; el nombre se conserva por las partidas guardadas. */
    var lastDailySolved = 0
    /** v1.10: misiones de la noche: día al que pertenecen, metas con su avance y si ya se recogió el premio. */
    var missionsDay = 0
    val missions = ArrayList<com.tuestudio.constelia.core.Missions.Mission>()
    var missionsClaimed = false
    val dailySolved = HashSet<Int>()
    /** Culturas desbloqueadas en los Cielos ancestrales ("azteca", "egipcia"...). */
    val unlockedCultures = LinkedHashSet<String>()
    val bestTimes = HashMap<Int, Long>() // tamaño -> ms
    val history = LinkedHashSet<String>() // claves canónicas de cielos jugados
    var freeHintsTodayKey = 0
    var tutorialDone = false
    /** ¿Ya vio el video de introducción? (se muestra solo la primera vez) */
    var promoSeen = false
    /** Recompensas por vídeo (v0.8.0) */
    var streakSaveKey = 0            // AAAAMMDD del último rescate de racha (1 por semana)
    var archiveDays = 30             // días del Archivo disponibles (+30 por vídeo, hasta 365)
    var dayStyle = ""                // cultura cuyo estilo de tablero está activo
    var dayStyleUntil = 0L
    val unlockedCards = LinkedHashSet<String>() // fichas ampliadas desbloqueadas (clave de constelación)
    var playerName = ""
    /** v1.0: pistas ganadas atrapando estrellas fugaces en el tablero (máximo 5 desde v1.8). */
    var starHints = 0
    /** v1.8: estrellas encendidas en el mapa (los cielos difíciles y grandes encienden más de una). */
    var mapStars = 0
    /** v1.8: mayor tamaño ganado (abre el siguiente en el Cielo libre; 0 = ninguno). */
    var maxSizeWon = 0
    /** v1.8: ordinal de la mayor dificultad ganada (abre la siguiente; -1 = ninguna). */
    var maxDiffWon = -1
    /** v1.8.2: ya se le preguntó (una sola vez) si quiere avisos del cielo. */
    var notifyAsked = false
    /** v1.9.0: ya se le ofrecieron (una sola vez) los avisos temáticos. */
    var noticesAsked = false
    /** v1.8: cofres estelares guardados (nombres de Chests.Kind), cielos hacia el próximo y su mejor dificultad. */
    val chests = ArrayList<String>()
    var chestProgress = 0
    var chestBestDiff = -1
    /** v1.8: cielos libres rápidos y sin pistas seguidos (y en qué dificultad), para subir de nivel solo. */
    /** v1.10.2: tamaño y dificultad del Cielo libre que eligió el jugador (0 y "" = aún no elige). */
    var freeSize = 0
    var freeDiff = ""
    var fastStreak = 0
    var fastStreakDiff = -1
    /** v1.0: estrellas del mapa que el jugador ya vio encenderse (las nuevas se animan al abrirlo). */
    var mapSeen = 0
    val records = ArrayList<SolveRecord>()
    /** v1.4: logros ganados (id -> momento en que se ganó). */
    val achievements = LinkedHashMap<String, Long>()
    /** v1.4: logros que el jugador ya vio en su pantalla (los nuevos se marcan). */
    var achievementsSeen = 0
    /** v1.4: estrellas fugaces atrapadas en total. */
    var shootingCaught = 0
    /** v1.10: estrellas fugaces juntadas para el próximo «Verificar» (0 a 4) y usos guardados. */
    var verifyStars = 0
    var verifyUses = 0
    /** v1.10: ya se le explicó que las estrellas fugaces activan «Verificar». */
    var verifyIntroSeen = false
    /** v1.4: cielos pasados del Archivo resueltos. */
    var archiveSolved = 0
    /** v1.4: eventos astronómicos resueltos ("geminidas-2026"). */
    val eventsSolved = LinkedHashSet<String>()
    /** v1.4: ya se pidió la reseña de Google Play (solo una vez). */
    var reviewAsked = false
    /** Partidas en curso: "daily:20261205", "free", "challenge", "ancestral:azteca". */
    val sessions = HashMap<String, GameSession>()
    var activeKey: String? = null
}

/**
 * Guardado automático en un archivo JSON interno.
 *
 * - Se escribe en cada toque (en un hilo aparte para no trabar la pantalla).
 * - Escritura atómica: primero a un archivo temporal y luego se renombra, así
 *   un cierre a mitad de escritura nunca corrompe la partida.
 * - Como todo vive en el archivo, la partida sobrevive a que Android cierre
 *   la app por memoria ("No conservar actividades").
 * - El archivo entra en la copia de seguridad automática de Android.
 */
class SaveStore(context: Context) {
    private val file = File(context.filesDir, "save.json")
    private val tmp = File(context.filesDir, "save.json.tmp")
    private val writer = Executors.newSingleThreadExecutor()

    @Volatile private var frozen = false

    /** v1.4 "Borrar mi progreso": elimina la partida guardada (bloqueante). */
    fun wipe() {
        frozen = true // ningún guardado pendiente o posterior vuelve a escribir el archivo
        val f = writer.submit { runCatching { file.delete(); tmp.delete() } }
        runCatching { f.get() }
    }

    fun load(): AppData {
        val data = AppData()
        val text = runCatching { file.readText() }.getOrNull() ?: return data
        runCatching { fromJson(JSONObject(text), data) }
        return data
    }

    /** Serializa en el hilo actual (rápido) y escribe en segundo plano. */
    fun save(data: AppData) {
        if (frozen) return
        val json = toJson(data).toString()
        writer.execute { writeAtomic(json) }
    }

    /** Guardado inmediato y bloqueante: antes de mostrar un anuncio (sección 6.1). */
    fun saveNow(data: AppData) {
        if (frozen) return
        val json = toJson(data).toString()
        val f = writer.submit { writeAtomic(json) }
        runCatching { f.get() }
    }

    /** v1.5: copia del progreso para la nube de Play Juegos. */
    fun exportJson(data: AppData): String = toJson(data).toString()

    /** v1.5: reemplaza la partida por una copia (de la nube). Devuelve false si no es válida. */
    fun importJson(json: String): Boolean {
        val ok = runCatching { val d = AppData(); fromJson(JSONObject(json), d); d.totalSolved >= 0 }.getOrDefault(false)
        if (!ok || frozen) return false
        val f = writer.submit { writeAtomic(json) }
        runCatching { f.get() }
        frozen = true // la app se reinicia enseguida con la copia
        return true
    }

    @Synchronized
    private fun writeAtomic(json: String) {
        if (frozen) return
        runCatching {
            tmp.writeText(json)
            if (!tmp.renameTo(file)) {
                file.writeText(json)
                tmp.delete()
            }
        }
    }

    // ---------------- JSON ----------------

    private fun toJson(d: AppData): JSONObject = JSONObject().apply {
        put("version", 1)
        put("settings", JSONObject().apply {
            put("autoX", d.settings.autoX)
            put("highlight", d.settings.highlight)
            put("starByLongPress", d.settings.starByLongPress)
            put("zen", d.settings.zen)
            put("adsMuted", d.settings.adsMuted)
            put("sound", d.settings.sound)
            put("realSky", d.settings.realSky)
            put("motion", d.settings.motion)
            put("reminder", d.settings.reminder)
            put("reminderHour", d.settings.reminderHour)
            put("eventAlerts", d.settings.eventAlerts)
            put("notices", d.settings.notices)
        })
        put("totalSolved", d.totalSolved)
        put("solvedSinceLastAd", d.solvedSinceLastAd)
        put("lastInterstitialAt", d.lastInterstitialAt)
        put("clearSkyUntil", d.clearSkyUntil)
        put("adBeforeNextSky", d.adBeforeNextSky)
        put("streak", d.streak)
        put("bestStreak", d.bestStreak)
        put("lastDailySolved", d.lastDailySolved)
        put("missionsDay", d.missionsDay)
        put("missions", JSONArray(d.missions.map { it.encode() }))
        put("missionsClaimed", d.missionsClaimed)
        put("freeHintsTodayKey", d.freeHintsTodayKey)
        put("tutorialDone", d.tutorialDone)
        put("promoSeen", d.promoSeen)
        put("streakSaveKey", d.streakSaveKey)
        put("archiveDays", d.archiveDays)
        put("dayStyle", d.dayStyle)
        put("dayStyleUntil", d.dayStyleUntil)
        put("unlockedCards", JSONArray(d.unlockedCards.toList()))
        put("playerName", d.playerName)
        put("starHints", d.starHints)
        put("mapStars", d.mapStars)
        put("maxSizeWon", d.maxSizeWon)
        put("maxDiffWon", d.maxDiffWon)
        put("notifyAsked", d.notifyAsked)
        put("noticesAsked", d.noticesAsked)
        put("chests", JSONArray(d.chests.toList()))
        put("chestProgress", d.chestProgress)
        put("chestBestDiff", d.chestBestDiff)
        put("freeSize", d.freeSize); put("freeDiff", d.freeDiff)
        put("fastStreak", d.fastStreak)
        put("fastStreakDiff", d.fastStreakDiff)
        put("mapSeen", d.mapSeen)
        put("achievements", JSONObject().apply { d.achievements.forEach { (k, v) -> put(k, v) } })
        put("achievementsSeen", d.achievementsSeen)
        put("shootingCaught", d.shootingCaught)
        put("verifyStars", d.verifyStars)
        put("verifyUses", d.verifyUses)
        put("verifyIntroSeen", d.verifyIntroSeen)
        put("archiveSolved", d.archiveSolved)
        put("eventsSolved", JSONArray(d.eventsSolved.toList()))
        put("reviewAsked", d.reviewAsked)
        put("records", JSONArray().apply {
            d.records.takeLast(500).forEach { r ->
                put(JSONObject().apply {
                    put("at", r.atMs); put("n", r.n); put("d", r.difficulty); put("t", r.timeMs)
                    put("h", r.hints); put("c", r.constellation); put("m", r.mode); put("code", r.code)
                })
            }
        })
        put("dailySolved", JSONArray(d.dailySolved.toList()))
        put("unlockedCultures", JSONArray(d.unlockedCultures.toList()))
        put("bestTimes", JSONObject().apply { d.bestTimes.forEach { (k, v) -> put(k.toString(), v) } })
        put("history", JSONArray(d.history.toList().takeLast(3000)))
        put("activeKey", d.activeKey ?: "")
        put("sessions", JSONObject().apply { d.sessions.forEach { (k, s) -> put(k, sessionToJson(s)) } })
    }

    private fun fromJson(o: JSONObject, d: AppData) {
        o.optJSONObject("settings")?.let { s ->
            d.settings.autoX = s.optBoolean("autoX", false)
            d.settings.highlight = s.optBoolean("highlight", true)
            d.settings.starByLongPress = s.optBoolean("starByLongPress", false)
            d.settings.zen = s.optBoolean("zen", false)
            d.settings.adsMuted = s.optBoolean("adsMuted", false)
            d.settings.sound = s.optBoolean("sound", true)
            d.settings.realSky = s.optBoolean("realSky", true)
            d.settings.motion = s.optBoolean("motion", true)
            d.settings.reminder = s.optBoolean("reminder", false)
            d.settings.reminderHour = s.optInt("reminderHour", 19).coerceIn(0, 23)
            d.settings.eventAlerts = s.optBoolean("eventAlerts", false)
            // Quien ya había dicho que no quería avisos no los recibe sin que se le vuelva a preguntar.
            val declined = o.optBoolean("notifyAsked", false) && !d.settings.reminder && !d.settings.eventAlerts
            d.settings.notices = s.optBoolean("notices", !declined)
        }
        d.totalSolved = o.optInt("totalSolved")
        d.solvedSinceLastAd = o.optInt("solvedSinceLastAd")
        d.lastInterstitialAt = o.optLong("lastInterstitialAt")
        d.clearSkyUntil = o.optLong("clearSkyUntil")
        d.adBeforeNextSky = o.optBoolean("adBeforeNextSky")
        d.streak = o.optInt("streak")
        d.bestStreak = o.optInt("bestStreak")
        d.lastDailySolved = o.optInt("lastDailySolved")
        d.missionsDay = o.optInt("missionsDay")
        o.optJSONArray("missions")?.let { a -> for (i in 0 until a.length()) com.tuestudio.constelia.core.Missions.Mission.decode(a.optString(i))?.let { d.missions += it } }
        d.missionsClaimed = o.optBoolean("missionsClaimed")
        d.freeHintsTodayKey = o.optInt("freeHintsTodayKey")
        d.tutorialDone = o.optBoolean("tutorialDone", false)
        d.promoSeen = o.optBoolean("promoSeen", false)
        d.streakSaveKey = o.optInt("streakSaveKey")
        d.archiveDays = o.optInt("archiveDays", 30).coerceIn(30, 365)
        d.dayStyle = o.optString("dayStyle", "")
        d.dayStyleUntil = o.optLong("dayStyleUntil")
        o.optJSONArray("unlockedCards")?.let { a -> for (i in 0 until a.length()) d.unlockedCards += a.getString(i) }
        d.playerName = o.optString("playerName", "")
        d.starHints = o.optInt("starHints").coerceIn(0, com.tuestudio.constelia.core.SkyEvents.MAX_STAR_HINTS)
        d.mapSeen = o.optInt("mapSeen")
        o.optJSONObject("achievements")?.let { b -> b.keys().forEach { k -> d.achievements[k] = b.optLong(k) } }
        d.achievementsSeen = o.optInt("achievementsSeen")
        d.shootingCaught = o.optInt("shootingCaught")
        d.verifyStars = o.optInt("verifyStars").coerceIn(0, com.tuestudio.constelia.core.VerifyPower.STARS_PER_USE - 1)
        d.verifyUses = o.optInt("verifyUses").coerceIn(0, com.tuestudio.constelia.core.VerifyPower.MAX_USES)
        d.verifyIntroSeen = o.optBoolean("verifyIntroSeen")
        d.archiveSolved = o.optInt("archiveSolved")
        o.optJSONArray("eventsSolved")?.let { a -> for (i in 0 until a.length()) d.eventsSolved += a.getString(i) }
        d.reviewAsked = o.optBoolean("reviewAsked", false)
        o.optJSONArray("records")?.let { a ->
            for (i in 0 until a.length()) {
                val r = a.getJSONObject(i)
                d.records += SolveRecord(
                    r.optLong("at"), r.optInt("n"), r.optString("d"), r.optLong("t"),
                    r.optInt("h"), r.optString("c"), r.optString("m"), r.optString("code"),
                )
            }
        }
        o.optJSONArray("dailySolved")?.let { a -> for (i in 0 until a.length()) d.dailySolved += a.getInt(i) }
        o.optJSONArray("unlockedCultures")?.let { a -> for (i in 0 until a.length()) d.unlockedCultures += a.getString(i) }
        o.optJSONObject("bestTimes")?.let { b -> b.keys().forEach { k -> d.bestTimes[k.toInt()] = b.getLong(k) } }
        // v1.8: quien venía de una versión anterior conserva su mapa (1 estrella por cielo)
        // y tiene abiertos los tamaños y dificultades que ya ganó.
        d.mapStars = if (o.has("mapStars")) o.optInt("mapStars") else d.totalSolved
        d.maxSizeWon = if (o.has("maxSizeWon")) o.optInt("maxSizeWon")
            else (d.bestTimes.keys + d.records.map { it.n }).maxOrNull() ?: 0
        d.maxDiffWon = if (o.has("maxDiffWon")) o.optInt("maxDiffWon", -1)
            else d.records.mapNotNull { r -> Difficulty.entries.firstOrNull { it.label == r.difficulty }?.ordinal }.maxOrNull() ?: -1
        o.optJSONArray("chests")?.let { a -> for (i in 0 until a.length()) a.optString(i).takeIf { k -> com.tuestudio.constelia.core.Chests.Kind.entries.any { it.name == k } }?.let { d.chests += it } }
        d.chestProgress = o.optInt("chestProgress").coerceIn(0, com.tuestudio.constelia.core.Chests.SKIES_PER_CHEST - 1)
        d.chestBestDiff = o.optInt("chestBestDiff", -1)
        d.freeSize = o.optInt("freeSize"); d.freeDiff = o.optString("freeDiff", "")
        d.fastStreak = o.optInt("fastStreak")
        d.notifyAsked = o.optBoolean("notifyAsked", false)
        d.noticesAsked = o.optBoolean("noticesAsked", false)
        d.fastStreakDiff = o.optInt("fastStreakDiff", -1)
        o.optJSONArray("history")?.let { a -> for (i in 0 until a.length()) d.history += a.getString(i) }
        d.activeKey = o.optString("activeKey").ifEmpty { null }
        o.optJSONObject("sessions")?.let { ss ->
            ss.keys().forEach { k -> runCatching { d.sessions[k] = sessionFromJson(ss.getJSONObject(k)) } }
        }
    }

    private fun sessionToJson(s: GameSession) = JSONObject().apply {
        val p = s.puzzle
        // Se guarda el tablero completo (no solo la semilla): si una versión
        // futura cambia el generador, la partida guardada sigue igual.
        put("n", p.n)
        put("regions", p.regions.joinToString(","))
        put("solution", p.solution.joinToString(","))
        put("code", p.code)
        put("difficulty", p.difficulty.name)
        put("maxTechnique", p.maxTechnique)
        put("state", s.snapshot())
        put("elapsedMs", s.elapsedMs)
        put("hintsUsed", s.hintsUsed)
        put("solved", s.solved)
        put("undo", JSONArray(s.undoStack.toList()))
        put("redo", JSONArray(s.redoStack.toList()))
    }

    private fun sessionFromJson(o: JSONObject): GameSession {
        val n = o.getInt("n")
        val p = Puzzle(
            n = n,
            regions = o.getString("regions").split(",").map { it.toInt() }.toIntArray(),
            solution = o.getString("solution").split(",").map { it.toInt() }.toIntArray(),
            code = o.getString("code"),
            difficulty = Difficulty.valueOf(o.getString("difficulty")),
            maxTechnique = o.getInt("maxTechnique"),
        )
        val s = GameSession(
            puzzle = p,
            elapsedMs = o.optLong("elapsedMs"),
            hintsUsed = o.optInt("hintsUsed"),
            solved = o.optBoolean("solved"),
        )
        s.restore(o.getString("state"))
        o.optJSONArray("undo")?.let { a -> for (i in 0 until a.length()) s.undoStack.addLast(a.getString(i)) }
        o.optJSONArray("redo")?.let { a -> for (i in 0 until a.length()) s.redoStack.addLast(a.getString(i)) }
        return s
    }
}
