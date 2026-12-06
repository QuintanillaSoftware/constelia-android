package com.tuestudio.constelia.core

/**
 * Datos de un cielo compartido, metidos DENTRO del enlace (sin servidor).
 * Formato: base64url de "2|nombre|clave-de-constelación|n|dificultad|tiempoMs|pistas|fechaMs|código".
 */
data class SharePayload(
    val player: String,
    /** Clave de la constelación: "Ori", "UMa"... o "azt-tianquiztli" para las culturas. */
    val constellation: String,
    val n: Int,
    val difficulty: Difficulty,
    val timeMs: Long,
    val hints: Int,
    val atMs: Long,
    val code: String,
) {
    fun encode(): String {
        val clean = player.replace("|", " ").take(24)
        val raw = listOf("2", clean, constellation.replace("|", ""), n, difficulty.ordinal, timeMs, hints, atMs, code).joinToString("|")
        return B64.encode(raw.toByteArray(Charsets.UTF_8))
    }

    companion object {
        /** Página pública (GitHub Pages) que abre la app o muestra el cielo en el navegador. */
        /** Orden de la lista de 10 constelaciones de las versiones 0.3 a 0.5. */
        val LEGACY = listOf("Ori", "Cru", "UMa", "Cas", "Sco", "Lyr", "Cyg", "Leo", "CMa", "Tau")

        const val WEB_BASE = "https://amoisesquintanilla-create.github.io/constelia-cielo/"

        fun decode(s: String): SharePayload? = runCatching {
            val p = String(B64.decode(s.trim()), Charsets.UTF_8).split("|")
            if (p.size < 9 || (p[0] != "1" && p[0] != "2")) return null
            SharePayload(
                player = p[1].take(24),
                // v1 (hasta la 0.5.x) guardaba la posición en la lista vieja de 10 constelaciones.
                constellation = if (p[0] == "1") LEGACY.getOrElse(p[2].toIntOrNull() ?: 0) { "Ori" } else p[2].take(24),
                n = p[3].toInt().coerceIn(5, 10),
                difficulty = Difficulty.entries[p[4].toInt().coerceIn(0, 3)],
                timeMs = p[5].toLong(),
                hints = p[6].toInt(),
                atMs = p[7].toLong(),
                code = p[8].take(16),
            )
        }.getOrNull()
    }
}

/** Base64 "url-safe" sin relleno, propio para funcionar igual en Android 7 y en pruebas. */
object B64 {
    private const val A = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun encode(b: ByteArray): String {
        val sb = StringBuilder()
        var i = 0
        while (i < b.size) {
            val b0 = b[i].toInt() and 0xff
            val b1 = if (i + 1 < b.size) b[i + 1].toInt() and 0xff else 0
            val b2 = if (i + 2 < b.size) b[i + 2].toInt() and 0xff else 0
            val v = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(A[(v shr 18) and 63]).append(A[(v shr 12) and 63])
            if (i + 1 < b.size) sb.append(A[(v shr 6) and 63])
            if (i + 2 < b.size) sb.append(A[v and 63])
            i += 3
        }
        return sb.toString()
    }

    fun decode(s: String): ByteArray {
        val clean = s.replace('+', '-').replace('/', '_').trimEnd('=')
        val out = java.io.ByteArrayOutputStream()
        var buf = 0; var bits = 0
        for (ch in clean) {
            val v = A.indexOf(ch)
            require(v >= 0) { "carácter inválido" }
            buf = (buf shl 6) or v; bits += 6
            if (bits >= 8) { bits -= 8; out.write((buf shr bits) and 0xff) }
        }
        return out.toByteArray()
    }
}
