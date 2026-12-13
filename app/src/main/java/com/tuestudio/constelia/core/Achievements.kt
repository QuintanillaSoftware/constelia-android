package com.tuestudio.constelia.core

/**
 * Logros (v1.4.0). Se calculan a partir de lo que ya se guarda (cielos,
 * récords, racha, culturas, mapa...), así quien ya jugaba recibe al abrir la
 * versión nueva todos los que ya se ganó. No dan ventajas: solo se coleccionan.
 */
object Achievements {

    /** Un cielo resuelto, tal como lo ven los logros. */
    class Solve(
        val n: Int,
        val difficulty: Difficulty?,
        val timeMs: Long,
        val hints: Int,
        val mode: String,
        /** Hora local (0..23) en que se resolvió. */
        val hour: Int,
    )

    /** Todo lo que miran los logros. */
    class Input(
        val totalSolved: Int,
        val solves: List<Solve>,
        val bestStreak: Int,
        val dailyCount: Int,
        val cultures: Int,
        val culturesTotal: Int,
        val mapCompleted: Int,
        val mapLit: Int,
        val mapTotal: Int,
        val shootingCaught: Int,
        val archiveSolved: Int,
        val eventsSolved: Int,
        val cards: Int,
    )

    enum class Group(val title: String) {
        CIELOS("Cielos resueltos"),
        MAESTRIA("Maestría"),
        VELOCIDAD("Velocidad"),
        CONSTANCIA("Constancia"),
        EXPLORACION("Exploración"),
    }

    class Def(
        val id: String,
        val icon: String,
        val title: String,
        val desc: String,
        val group: Group,
        /** Avance actual y meta. */
        val progress: (Input) -> Pair<Int, Int>,
    ) {
        fun isDone(i: Input): Boolean { val (a, b) = progress(i); return a >= b }
        /** v1.5: nombre y descripción en el idioma del jugador. */
        val name: String get() = tr(title)
        val text: String get() = tr(desc)
    }

    private fun count(target: Int, f: (Input) -> Int): (Input) -> Pair<Int, Int> = { i -> f(i).coerceAtMost(target) to target }
    private fun flag(f: (Input) -> Boolean): (Input) -> Pair<Int, Int> = { i -> (if (f(i)) 1 else 0) to 1 }
    private fun Input.any(p: (Solve) -> Boolean) = solves.any(p)
    private fun Input.countOf(p: (Solve) -> Boolean) = solves.count(p)

    const val CHALLENGE_MODE = "Reto"

    val all: List<Def> = listOf(
        // ---- Cielos resueltos ----
        Def("first", "✦", "Primera luz", "Resuelve tu primer cielo.", Group.CIELOS, count(1) { it.totalSolved }),
        Def("solved10", "✨", "Diez cielos", "Resuelve 10 cielos.", Group.CIELOS, count(10) { it.totalSolved }),
        Def("solved50", "🌌", "Coleccionista de cielos", "Resuelve 50 cielos.", Group.CIELOS, count(50) { it.totalSolved }),
        Def("solved100", "💫", "Cien cielos", "Resuelve 100 cielos.", Group.CIELOS, count(100) { it.totalSolved }),
        Def("solved250", "🌠", "Firmamento propio", "Resuelve 250 cielos.", Group.CIELOS, count(250) { it.totalSolved }),
        Def("solved500", "👑", "Leyenda del cielo", "Resuelve 500 cielos.", Group.CIELOS, count(500) { it.totalSolved }),

        // ---- Maestría ----
        Def("nohint1", "🧠", "Sin ayuda", "Resuelve un cielo sin pistas.", Group.MAESTRIA, count(1) { i -> i.countOf { it.hints == 0 } }),
        Def("nohint10", "🎯", "Mente clara", "Resuelve 10 cielos sin pistas.", Group.MAESTRIA, count(10) { i -> i.countOf { it.hints == 0 } }),
        Def("nohint50", "🔭", "Ojo de astrónomo", "Resuelve 50 cielos sin pistas.", Group.MAESTRIA, count(50) { i -> i.countOf { it.hints == 0 } }),
        Def("size8", "🟨", "Cielo amplio", "Resuelve un cielo de 8×8 o más.", Group.MAESTRIA, flag { i -> i.any { it.n >= 8 } }),
        Def("size10", "🟧", "El gran cielo", "Resuelve un cielo de 10×10.", Group.MAESTRIA, flag { i -> i.any { it.n >= 10 } }),
        Def("hard", "⚔", "Valiente", "Resuelve un cielo Difícil.", Group.MAESTRIA, flag { i -> i.any { it.difficulty == Difficulty.DIFICIL || it.difficulty == Difficulty.EXPERTO } }),
        Def("expert", "🏅", "Experto", "Resuelve un cielo Experto.", Group.MAESTRIA, flag { i -> i.any { it.difficulty == Difficulty.EXPERTO } }),
        Def("expertClean", "💎", "Perfección", "Resuelve un 10×10 Experto sin pistas.", Group.MAESTRIA,
            flag { i -> i.any { it.n >= 10 && it.difficulty == Difficulty.EXPERTO && it.hints == 0 } }),

        // ---- Velocidad ----
        Def("fast5", "⚡", "Relámpago", "Resuelve un 5×5 en menos de 1 minuto.", Group.VELOCIDAD, flag { i -> i.any { it.n == 5 && it.timeMs < 60_000 } }),
        Def("fast7", "⏱", "Cometa", "Resuelve un 7×7 en menos de 3 minutos.", Group.VELOCIDAD, flag { i -> i.any { it.n == 7 && it.timeMs < 180_000 } }),
        Def("fast8", "🚀", "Velocidad de escape", "Resuelve un 8×8 en menos de 5 minutos.", Group.VELOCIDAD, flag { i -> i.any { it.n == 8 && it.timeMs < 300_000 } }),
        Def("fast10", "☄", "Supernova", "Resuelve un 10×10 en menos de 10 minutos.", Group.VELOCIDAD, flag { i -> i.any { it.n == 10 && it.timeMs < 600_000 } }),

        // ---- Constancia ----
        Def("streak3", "🔥", "Tres noches", "Logra una racha diaria de 3 días.", Group.CONSTANCIA, count(3) { it.bestStreak }),
        Def("streak7", "📅", "Una semana de estrellas", "Logra una racha diaria de 7 días.", Group.CONSTANCIA, count(7) { it.bestStreak }),
        Def("streak30", "🌙", "Un ciclo lunar", "Logra una racha diaria de 30 días.", Group.CONSTANCIA, count(30) { it.bestStreak }),
        Def("streak100", "🌞", "Cien amaneceres", "Logra una racha diaria de 100 días.", Group.CONSTANCIA, count(100) { it.bestStreak }),
        Def("daily30", "🗓", "Fiel al cielo", "Resuelve 30 Cielos del día.", Group.CONSTANCIA, count(30) { it.dailyCount }),
        Def("archive1", "📜", "Viajero del tiempo", "Resuelve un cielo pasado del Archivo.", Group.CONSTANCIA, count(1) { it.archiveSolved }),
        Def("night", "🦉", "Noctámbulo", "Resuelve un cielo entre la medianoche y las 5 de la mañana.", Group.CONSTANCIA, flag { i -> i.any { it.hour in 0..4 } }),
        Def("dawn", "🌅", "Madrugador", "Resuelve un cielo entre las 5 y las 8 de la mañana.", Group.CONSTANCIA, flag { i -> i.any { it.hour in 5..7 } }),

        // ---- Exploración ----
        Def("culture1", "🏛", "Cielo ancestral", "Desbloquea tu primera cultura.", Group.EXPLORACION, count(1) { it.cultures }),
        Def("cultureAll", "🌍", "Todos los cielos del mundo", "Desbloquea las 6 culturas.", Group.EXPLORACION,
            { i -> i.cultures.coerceAtMost(i.culturesTotal) to i.culturesTotal }),
        Def("map1", "🗺", "Primera figura", "Completa tu primera constelación en el Mapa estelar.", Group.EXPLORACION, count(1) { it.mapCompleted }),
        Def("map10", "🧭", "Cartógrafo", "Completa 10 constelaciones en el Mapa estelar.", Group.EXPLORACION, count(10) { it.mapCompleted }),
        Def("mapAll", "🌐", "Todo el firmamento", "Enciende todas las estrellas del Mapa estelar.", Group.EXPLORACION,
            { i -> i.mapLit.coerceAtMost(i.mapTotal) to i.mapTotal }),
        Def("shooting1", "🌠", "Deseo concedido", "Atrapa una estrella fugaz.", Group.EXPLORACION, count(1) { it.shootingCaught }),
        Def("shooting10", "🎆", "Cazador de fugaces", "Atrapa 10 estrellas fugaces.", Group.EXPLORACION, count(10) { it.shootingCaught }),
        Def("challenge", "🤝", "Reto aceptado", "Resuelve un reto de un amigo.", Group.EXPLORACION, flag { i -> i.any { it.mode == CHALLENGE_MODE } }),
        Def("event1", "🪐", "Testigo del cielo", "Resuelve un cielo de evento astronómico.", Group.EXPLORACION, count(1) { it.eventsSolved }),
        Def("event5", "🔆", "Cronista del cielo", "Resuelve 5 cielos de eventos astronómicos.", Group.EXPLORACION, count(5) { it.eventsSolved }),
        Def("card1", "📖", "Curiosidad", "Desbloquea una ficha completa de constelación.", Group.EXPLORACION, count(1) { it.cards }),
    )

    fun byId(id: String): Def? = all.firstOrNull { it.id == id }

    /** Logros cumplidos que aún no estaban en [have]. */
    fun newlyDone(input: Input, have: Set<String>): List<Def> = all.filter { it.id !in have && it.isDone(input) }
}

/**
 * Rango de astrónomo (v1.4.0): depende de las estrellas encendidas en el Mapa
 * estelar (una por cielo resuelto).
 */
object Ranks {
    class Rank(val title: String, val from: Int)

    val all = listOf(
        Rank("Observador", 0),
        Rank("Aprendiz de las estrellas", 5),
        Rank("Navegante", 15),
        Rank("Cartógrafo del cielo", 40),
        Rank("Astrónomo", 80),
        Rank("Astrónomo real", 150),
        Rank("Guardián de las estrellas", 300),
        Rank("Señor del firmamento", 600),
    )

    fun of(lit: Int): Rank = all.last { lit >= it.from }
    fun next(lit: Int): Rank? = all.firstOrNull { it.from > lit }
    fun index(lit: Int): Int = all.indexOfLast { lit >= it.from }
}
