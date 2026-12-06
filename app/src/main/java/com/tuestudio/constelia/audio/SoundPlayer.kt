package com.tuestudio.constelia.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.tuestudio.constelia.core.Synth

/**
 * Reproductor de los sonidos generados por [Synth].
 *
 * Un solo hilo mezcla campanas sueltas (estrellas que se encienden) y el fondo
 * ambiental ("la música de las esferas"). El hilo se apaga solo cuando no hay
 * nada sonando, así no gasta batería.
 */
object SoundPlayer {
    @Volatile var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopAll()
        }

    private val lock = Object()
    private val cache = HashMap<Int, FloatArray>()
    private val activationSound: FloatArray by lazy { Synth.activation() }
    private val errorSound: FloatArray by lazy { Synth.error() }

    /** Prepara los sonidos en segundo plano para que el primero no tarde. */
    fun warmUp() {
        Thread({
            runCatching {
                activationSound
                errorSound
                for (s in 0..9) chime(s, 0.45, -1)
            }
        }, "constelia-audio-warmup").apply { isDaemon = true; start() }
    }
    private val voices = ArrayList<IntArrayVoice>()
    private var ambient: Synth.Ambient? = null
    private var thread: Thread? = null

    private class IntArrayVoice(val data: FloatArray, var pos: Int = 0, var delay: Int = 0)

    /** Campana de la nota [step] de la pentatónica (0 = La4). */
    fun chime(step: Int, volume: Double = 0.45, delayMs: Int = 0) {
        if (!enabled) return
        val key = step * 100 + (volume * 100).toInt()
        val data = synchronized(cache) {
            cache.getOrPut(key) { Synth.chime(Synth.pentatonic(step), 1.6, volume) }
        }
        if (delayMs >= 0) add(data, delayMs)
    }

    /** Sonido de error: la estrella quedó en un lugar donde no puede ir. */
    fun error() {
        if (!enabled) return
        add(errorSound, 0)
    }

    /** Sonido de "activación": las estrellas despiertan. */
    fun activation() {
        if (!enabled) return
        add(activationSound, 0)
    }

    /** Empieza el fondo ambiental (si ya suena, no hace nada). */
    fun startAmbient(seed: Int = 1) {
        if (!enabled) return
        synchronized(lock) {
            val a = ambient
            if (a != null && !a.fadingOut) return
            ambient = Synth.Ambient(seed)
        }
        ensureThread()
    }

    /** Apaga el fondo ambiental con un desvanecido suave. */
    fun stopAmbient() {
        synchronized(lock) { ambient?.fadingOut = true }
    }

    /** Silencio inmediato (pausa de la app, sonido desactivado). */
    fun stopAll() {
        synchronized(lock) {
            voices.clear()
            ambient = null
        }
    }

    private fun add(data: FloatArray, delayMs: Int) {
        synchronized(lock) {
            if (voices.size > 12) voices.removeAt(0)
            voices += IntArrayVoice(data, 0, Synth.SR * delayMs / 1000)
        }
        ensureThread()
    }

    private fun ensureThread() {
        synchronized(lock) {
            if (thread != null) return
            thread = Thread({ loop() }, "constelia-audio").apply {
                isDaemon = true
                start()
            }
        }
    }

    private fun loop() {
        val track = runCatching { buildTrack() }.getOrNull()
        if (track == null) { synchronized(lock) { thread = null; voices.clear(); ambient = null }; return }
        val chunk = 1024
        val pcm = ShortArray(chunk)
        var idle = 0
        var stop = false
        try {
            track.play()
            while (true) {
                val mix = FloatArray(chunk)
                var active: Boolean
                synchronized(lock) {
                    val a = ambient
                    if (a != null) {
                        val amb = a.render(chunk)
                        for (i in 0 until chunk) mix[i] += amb[i]
                        if (a.finished) ambient = null
                    }
                    val it = voices.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        for (i in 0 until chunk) {
                            if (v.delay > 0) { v.delay--; continue }
                            if (v.pos >= v.data.size) break
                            mix[i] += v.data[v.pos++]
                        }
                        if (v.pos >= v.data.size) it.remove()
                    }
                    active = ambient != null || voices.isNotEmpty()
                    idle = if (active) 0 else idle + 1
                    // ~1 s de silencio: se apaga el hilo (dentro del candado, para
                    // que un sonido nuevo arranque otro hilo y no se pierda).
                    if (idle > 40) { thread = null; stop = true }
                }
                for (i in 0 until chunk) {
                    // Limitador suave: nunca satura aunque suenen muchas campanas.
                    val x = mix[i]
                    val y = x / (1f + kotlin.math.abs(x))
                    pcm[i] = (y * 32000f).toInt().toShort()
                }
                track.write(pcm, 0, chunk)
                if (stop) break
            }
        } catch (_: Throwable) {
            // El sonido nunca debe tumbar la app.
            synchronized(lock) { thread = null }
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun buildTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            Synth.SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(Synth.SR)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, 4096 * 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }
}
