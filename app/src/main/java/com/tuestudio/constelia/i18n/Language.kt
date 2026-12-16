package com.tuestudio.constelia.i18n

import android.content.Context
import com.tuestudio.constelia.core.I18n

/**
 * Idioma elegido por el jugador (v1.5.0).
 *
 * - "" (por defecto): el del teléfono. Español → español; portugués → portugués; francés → francés;
 *   cualquier otro → inglés. En Android 13+ también se puede cambiar desde
 *   Ajustes de Android → Apps → Constelia → Idioma.
 * - "es", "en", "pt" o "fr": lo eligió en Ajustes del juego.
 *
 * Se guarda aparte de la partida (preferencias), para que el widget y el
 * recordatorio lo sepan sin cargar todo el progreso.
 */
object Language {
    private const val PREFS = "constelia_prefs"
    private const val KEY = "lang"

    fun chosen(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()

    fun systemLanguage(context: Context): String =
        runCatching { context.resources.configuration.locales[0].language }.getOrNull().orEmpty()

    /** Deja listo [I18n.lang] según lo elegido (o el idioma del teléfono). */
    fun apply(context: Context) {
        val c = chosen(context)
        I18n.lang = if (c in I18n.supported) c else I18n.fromLocale(systemLanguage(context))
    }

    /** Guarda la elección ("" = idioma del teléfono) y la aplica. */
    fun choose(context: Context, code: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, code).apply()
        apply(context)
    }

    /** "Borrar mi progreso" también olvida el idioma elegido. */
    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }
}
