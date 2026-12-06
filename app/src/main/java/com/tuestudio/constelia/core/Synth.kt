package com.tuestudio.constelia.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sintetizador propio: todos los sonidos se GENERAN con matemáticas dentro
 * de la app. No hay archivos de audio, no pesan nada y no tienen derechos de
 * autor de terceros.
 *
 * Escala: pentatónica mayor de La (La, Si, Do#, Mi, Fa#). Cualquier
 * combinación de sus notas suena bien, como pide la sección 7.6 de la ficha.
 */
object Synth {
    const val SR = 44_100
    private const val TWO_PI = 2.0 * PI

    /** Semitonos de la pentatónica mayor. */
    private val PENTA = intArrayOf(0, 2, 4, 7, 9)

    /** Frecuencia de la nota [step] de la pentatónica, a partir de [baseHz]. */
    fun pentatonic(step: Int, baseHz: Double = 440.0): Double {
        val oct = Math.floorDiv(step, 5)
        val semis = PENTA[Math.floorMod(step, 5)] + 12 * oct
        return baseHz * 2.0.pow(semis / 12.0)
    }

    /**
     * Campana de cristal: parciales ligeramente inarmónicos (como una campana
     * real) con ataque rápido y caída larga.
     */
    fun chime(freq: Double, seconds: Double = 1.8, volume: Double = 0.5): FloatArray {
        val n = (SR * seconds).toInt()
        val out = FloatArray(n)
        val partials = doubleArrayOf(1.0, 2.0, 2.76, 4.07, 5.4)
        val amps = doubleArrayOf(1.0, 0.45, 0.28, 0.14, 0.07)
        val decays = doubleArrayOf(2.6, 3.6, 4.8, 6.5, 9.0)
        for (i in 0 until n) {
            val t = i.toDouble() / SR
            val attack = if (t < 0.004) t / 0.004 else 1.0
            var v = 0.0
            for (k in partials.indices) v += amps[k] * exp(-decays[k] * t) * sin(TWO_PI * freq * partials[k] * t)
            out[i] = (v * attack * volume * 0.5).toFloat()
        }
        return out
    }

    /**
     * Sonido de ERROR: una "estrella que se apaga". Dos tonos graves y
     * disonantes (un semitono de distancia) que caen de tono con un zumbido
     * áspero. Corto (0,45 s) y opaco: se distingue al instante de la campana.
     */
    fun error(volume: Double = 0.42): FloatArray {
        val seconds = 0.45
        val n = (SR * seconds).toInt()
        val out = FloatArray(n)
        var p1 = 0.0; var p2 = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SR
            val fall = 2.0.pow(-t * 1.6) // el tono baja casi una octava
            val f1 = 233.08 * fall // La#3
            val f2 = 220.0 * fall  // La3 (choque de semitono)
            p1 += TWO_PI * f1 / SR
            p2 += TWO_PI * f2 / SR
            // Onda "cuadrada suave": más áspera que la campana.
            fun buzz(ph: Double) = sin(ph) + 0.33 * sin(3 * ph) + 0.15 * sin(5 * ph)
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * 6.5)
            val wobble = 1.0 + 0.25 * sin(TWO_PI * 18.0 * t) // vibrato nervioso
            out[i] = (volume * env * wobble * 0.5 * (buzz(p1) + buzz(p2)) / 1.48).toFloat()
        }
        return out
    }

    /**
     * "Activación" del cielo: un barrido luminoso que sube, más un acorde
     * de campanas que se abre. Dura ~2,8 s, lo mismo que la palpitación.
     */
    fun activation(volume: Double = 0.45): FloatArray {
        val seconds = 2.8
        val n = (SR * seconds).toInt()
        val out = FloatArray(n)
        // Barrido brillante (glissando) con trémolo suave.
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SR
            val f = 330.0 * 2.0.pow(t / seconds * 2.0) // dos octavas hacia arriba
            phase += TWO_PI * f / SR
            val env = sin(PI * (t / seconds)).coerceAtLeast(0.0)
            val trem = 0.75 + 0.25 * sin(TWO_PI * 7.0 * t)
            out[i] += (0.18 * env * trem * (sin(phase) + 0.3 * sin(2 * phase))).toFloat()
        }
        // Acorde de campanas que entra escalonado.
        val notes = intArrayOf(0, 2, 3, 5, 7)
        notes.forEachIndexed { k, step ->
            val c = chime(pentatonic(step, 440.0), 2.0, 0.55)
            val offset = (SR * (0.35 + k * 0.32)).toInt()
            for (i in c.indices) if (offset + i < n) out[offset + i] += c[i]
        }
        for (i in 0 until n) out[i] = (out[i] * volume / 0.45).toFloat().coerceIn(-0.95f, 0.95f)
        return out
    }

    /**
     * "Música de las esferas": colchón sonoro que nunca se repite igual.
     * Un acorde grave y cálido que respira despacio (voces desafinadas entre
     * sí para que "viva") + destellos de campana agudos al azar, como
     * estrellas que titilan.
     */
    class Ambient(seed: Int = 1, private val volume: Double = 0.30) {
        private val rnd = Random(seed)
        private val voices = doubleArrayOf(110.0, 164.81, 220.0, 277.18, 329.63) // La2 Mi3 La3 Do#4 Mi4
        private val phA = DoubleArray(voices.size)
        private val phB = DoubleArray(voices.size)
        private val lfoRate = DoubleArray(voices.size) { 1.0 / (7.0 + rnd.nextDouble() * 6.0) }
        private val lfoPhase = DoubleArray(voices.size) { rnd.nextDouble() * TWO_PI }
        private var t = 0L
        private val sparkles = ArrayList<IntArray>() // [inicio, índice de muestra]
        private val sparkleSounds = Array(5) { chime(pentatonic(5 + it, 440.0), 1.6, 0.22) }
        private var nextSparkle = (SR * 0.8).toLong()
        private var fade = 0.0
        var fadingOut = false

        /** Genera las siguientes [n] muestras. */
        fun render(n: Int): FloatArray {
            val out = FloatArray(n)
            for (i in 0 until n) {
                val time = t.toDouble() / SR
                var v = 0.0
                for (k in voices.indices) {
                    phA[k] += TWO_PI * voices[k] / SR
                    phB[k] += TWO_PI * (voices[k] + 0.18) / SR
                    val breath = 0.55 + 0.45 * sin(TWO_PI * lfoRate[k] * time + lfoPhase[k])
                    val g = if (k == 0) 0.9 else 0.6 / k
                    v += g * breath * (sin(phA[k]) + sin(phB[k])) * 0.5
                }
                v *= 0.22
                if (t >= nextSparkle) {
                    sparkles += intArrayOf(rnd.nextInt(sparkleSounds.size), 0)
                    nextSparkle = t + (SR * (0.7 + rnd.nextDouble() * 1.8)).toLong()
                }
                val it2 = sparkles.iterator()
                while (it2.hasNext()) {
                    val s = it2.next()
                    val snd = sparkleSounds[s[0]]
                    if (s[1] >= snd.size) { it2.remove(); continue }
                    v += snd[s[1]]; s[1]++
                }
                // Entrada y salida suaves (3 s y 1,5 s).
                fade = if (fadingOut) (fade - 1.0 / (SR * 1.5)).coerceAtLeast(0.0)
                else (fade + 1.0 / (SR * 3.0)).coerceAtMost(1.0)
                out[i] = (v * volume * fade).toFloat().coerceIn(-0.95f, 0.95f)
                t++
            }
            return out
        }

        val finished get() = fadingOut && fade <= 0.0
    }
}
