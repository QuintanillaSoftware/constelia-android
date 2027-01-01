package com.tuestudio.constelia.core

import kotlin.random.Random

/**
 * Misiones de la noche (v1.10.0): tres metas cortas que cambian cada día.
 *
 * Una fácil, una media y una con más reto, siempre posibles con los tamaños y
 * dificultades que el jugador ya tiene abiertos. Salen de la fecha, así que
 * cerrar el juego no las cambia. Al cumplir las tres hay un premio, que se
 * puede duplicar con un vídeo opcional (nadie pierde nada si no lo ve).
 * Lo que no se termina no se castiga: mañana hay otras tres.
 */
object Missions {
    enum class Kind { CATCH, SOLVE, DAILY, NO_HINT, SIZE, SIZE_NO_HINT, LEVEL, FAST, ZONES }

    /** @param arg tamaño, dificultad (ordinal) o minutos, según la misión. */
    class Mission(val kind: Kind, val target: Int, val arg: Int = 0, progress: Int = 0) {
        var progress: Int = progress.coerceIn(0, target)
            private set
        val done get() = progress >= target
        /** Suma un avance. Devuelve true si con esto se cumplió. */
        fun add(k: Int = 1): Boolean {
            if (done) return false
            progress = (progress + k).coerceAtMost(target)
            return done
        }

        val icon: String get() = when (kind) {
            Kind.CATCH -> "🌠"; Kind.SOLVE -> "✨"; Kind.DAILY -> "🗓"; Kind.NO_HINT -> "🧠"
            Kind.SIZE -> "🔭"; Kind.SIZE_NO_HINT -> "🎯"; Kind.LEVEL -> "⚔️"; Kind.FAST -> "⚡"; Kind.ZONES -> "🌌"
        }

        val text: String get() = when (kind) {
            Kind.CATCH -> tr("Atrapa {0} estrellas fugaces", target)
            Kind.SOLVE -> if (target == 1) tr("Resuelve un cielo") else tr("Resuelve {0} cielos", target)
            Kind.DAILY -> tr("Resuelve el Cielo del día")
            Kind.NO_HINT -> if (target == 1) tr("Resuelve un cielo sin pistas") else tr("Resuelve {0} cielos sin pistas", target)
            Kind.SIZE -> tr("Resuelve un cielo de {0}×{1} o más", arg, arg)
            Kind.SIZE_NO_HINT -> tr("Resuelve un {0}×{1} o más sin pistas", arg, arg)
            Kind.LEVEL -> tr("Resuelve un cielo {0} o más difícil", Difficulty.entries[arg].shown)
            Kind.FAST -> tr("Resuelve un cielo en menos de {0} minutos", arg)
            Kind.ZONES -> tr("Cierra {0} zonas: su estrella y todas sus ✕", target)
        }

        fun encode() = "${kind.name},$target,$arg,$progress"

        companion object {
            fun decode(s: String): Mission? = runCatching {
                val p = s.split(",")
                Mission(Kind.valueOf(p[0]), p[1].toInt().coerceAtLeast(1), p[2].toInt(), p[3].toInt())
            }.getOrNull()
        }
    }

    /** Premio de cumplir las tres. */
    const val PRIZE_HINTS = 1
    const val PRIZE_VERIFY = 1
    const val PRIZE_STARS = 2

    /**
     * Las tres misiones de un día.
     * @param maxSize mayor tamaño abierto. @param maxDiff ordinal de la mayor dificultad abierta.
     */
    fun forDay(dateKey: Int, maxSize: Int, maxDiff: Int): List<Mission> {
        val rnd = Random(dateKey * 31L + 7)
        val easy = listOf(Mission(Kind.CATCH, 3), Mission(Kind.SOLVE, 2), Mission(Kind.DAILY, 1), Mission(Kind.ZONES, 4))
        val size = minOf(maxSize, 7)
        val medium = listOf(Mission(Kind.NO_HINT, 1), Mission(Kind.SIZE, 1, size), Mission(Kind.CATCH, 6), Mission(Kind.SOLVE, 3))
        val level = minOf(maxDiff, Difficulty.DIFICIL.ordinal)
        val hard = listOfNotNull(
            Mission(Kind.SIZE_NO_HINT, 1, size), Mission(Kind.NO_HINT, 2), Mission(Kind.FAST, 1, 3),
            if (level > 0) Mission(Kind.LEVEL, 1, level) else null,
        )
        val out = ArrayList<Mission>()
        for (pool in listOf(easy, medium, hard)) {
            // Que no se repita el mismo tipo de meta en una noche.
            val family = { k: Kind -> when (k) { Kind.SIZE_NO_HINT -> Kind.SIZE; else -> k } }
            out += pool.shuffled(rnd).first { m -> out.none { family(it.kind) == family(m.kind) } }
        }
        return out
    }

    /** Un cielo resuelto hoy, con lo único que miran las misiones. */
    class Solve(val n: Int, val diff: Int, val hints: Int, val timeMs: Long)

    /**
     * Pone al día las misiones que salen de resolver cielos mirando lo que de verdad se
     * jugó hoy (v1.10.1). Antes solo contaban los cielos resueltos después de crearse la
     * lista: si el jugador ya había hecho el Cielo del día o uno rápido (por ejemplo, antes
     * de actualizar la app), su misión se quedaba en 0 todo el día. Nunca resta avance.
     */
    fun sync(list: List<Mission>, today: List<Solve>, dailyDone: Boolean) {
        for (m in list) {
            val k = when (m.kind) {
                Kind.SOLVE -> today.size
                Kind.DAILY -> if (dailyDone) 1 else 0
                Kind.NO_HINT -> today.count { it.hints == 0 }
                Kind.SIZE -> today.count { it.n >= m.arg }
                Kind.SIZE_NO_HINT -> today.count { it.n >= m.arg && it.hints == 0 }
                Kind.LEVEL -> today.count { it.diff >= m.arg }
                Kind.FAST -> today.count { it.timeMs < m.arg * 60_000L }
                Kind.CATCH, Kind.ZONES -> 0
            }
            if (k > m.progress) m.add(k - m.progress)
        }
    }

    fun onCatch(list: List<Mission>): List<Mission> = list.filter { it.kind == Kind.CATCH && it.add() }
    fun onZones(list: List<Mission>, k: Int): List<Mission> = list.filter { it.kind == Kind.ZONES && it.add(k) }
}
