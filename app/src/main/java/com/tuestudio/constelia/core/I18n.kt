package com.tuestudio.constelia.core

/**
 * Idiomas del juego (v1.5.0): español (el original), inglés y portugués; francés desde la v1.8.3.
 *
 * Los textos se escriben en el código en español, tal cual estaban, y se
 * pasan por [tr]. En español se devuelven sin tocar (así nada cambia para
 * quien juega en español); en inglés o portugués se buscan en su catálogo
 * ([I18nEn], [I18nPt]), traducido a mano una sola vez y guardado dentro de la
 * app: sin internet y sin costo. Si un texto no tiene traducción, se muestra
 * en español (nunca vacío).
 *
 * Las variables van como {0}, {1}...: tr("Hola, {0} ✦", nombre).
 *
 * El idioma sale del teléfono (español → es, portugués → pt, cualquier otro
 * → inglés) o del selector de Ajustes. Cambiarlo redibuja todo al instante.
 */
object I18n {
    const val ES = "es"
    const val EN = "en"
    const val PT = "pt"
    const val FR = "fr"
    val supported = listOf(ES, EN, PT, FR)

    /** Quien lo observa (Compose) se redibuja cuando cambia; lo conecta la UI. */
    @Volatile var onChange: (() -> Unit)? = null

    @Volatile private var current = ES

    /** Idioma activo ("es", "en" o "pt"). */
    var lang: String
        get() = current
        set(v) { val n = if (v in supported) v else EN; if (n != current) { current = n; onChange?.invoke() } }

    /** Idioma que corresponde al del teléfono. */
    fun fromLocale(language: String?): String = when (language?.lowercase()) {
        "es" -> ES
        "pt" -> PT
        "fr" -> FR
        else -> EN
    }

    private fun catalog(): Map<String, String>? = when (current) {
        EN -> I18nEn.map
        PT -> I18nPt.map
        FR -> I18nFr.map
        else -> null
    }

    /** Traduce un texto (escrito en español) al idioma activo. */
    fun tr(src: String, vararg args: Any?): String {
        val t = catalog()?.get(src) ?: src
        if (args.isEmpty()) return t
        var out = t
        args.forEachIndexed { k, a -> out = out.replace("{$k}", a.toString()) }
        return out
    }

    /** Elige el texto según el idioma (para datos largos que viven en otro archivo). */
    fun <T> pick(es: T, en: T?, pt: T?): T = when (current) {
        EN -> en ?: es
        PT -> pt ?: en ?: es
        FR -> en ?: es
        else -> es
    }
}

/** Atajo: tr("texto en español", args...). */
fun tr(src: String, vararg args: Any?): String = I18n.tr(src, *args)

/**
 * «12 de 37» en el idioma activo. Aparte de tr("{0} de {1}"), que es para fechas
 * («5 de enero») y en inglés invierte el orden: con cantidades salía «37 12».
 */
fun countOf(have: Int, total: Int): String = "$have " + when (I18n.lang) { I18n.EN -> "of"; I18n.FR -> "sur"; else -> "de" } + " $total"
