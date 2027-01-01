package com.tuestudio.constelia.core

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nTest {
    @After fun reset() { I18n.lang = I18n.ES }

    @Test fun spanishIsUnchanged() {
        I18n.lang = I18n.ES
        assertEquals("Hola, Luna ✦", tr("Hola, {0} ✦", "Luna"))
        assertEquals("Ajustes", tr("Ajustes"))
    }

    @Test fun englishAndPortuguese() {
        I18n.lang = I18n.EN
        assertEquals("Hi, Luna ✦", tr("Hola, {0} ✦", "Luna"))
        assertEquals("Settings", tr("Ajustes"))
        I18n.lang = I18n.PT
        assertEquals("Olá, Luna ✦", tr("Hola, {0} ✦", "Luna"))
        assertEquals("Ajustes", tr("Ajustes"))
    }

    @Test fun missingTextFallsBackToSpanish() {
        I18n.lang = I18n.EN
        assertEquals("texto sin traducir", tr("texto sin traducir"))
    }

    @Test fun phoneLanguage() {
        assertEquals(I18n.ES, I18n.fromLocale("es"))
        assertEquals(I18n.PT, I18n.fromLocale("pt"))
        assertEquals(I18n.EN, I18n.fromLocale("en"))
        assertEquals(I18n.FR, I18n.fromLocale("fr"))
        assertEquals(I18n.EN, I18n.fromLocale("de"))
    }

    /** Cada traducción usa solo variables que existen en el original, y nunca queda vacía. */
    @Test fun catalogsAreConsistent() {
        val ph = Regex("""\{\d\}""")
        for (cat in listOf(I18nEn.map, I18nPt.map, I18nFr.map)) {
            assertTrue(cat.size > 1000)
            for ((src, dst) in cat) {
                assertTrue(src, dst.isNotBlank())
                val a = ph.findAll(src).map { it.value }.toSet()
                val b = ph.findAll(dst).map { it.value }.toSet()
                assertTrue("$src → $dst", a.containsAll(b))
            }
        }
    }

    /** Datos del juego: constelaciones, logros y eventos. */
    @Test fun dataIsTranslated() {
        I18n.lang = I18n.EN
        assertEquals("Ursa Major", tr("Osa Mayor"))
        assertEquals("First light", tr("Primera luz"))
        assertEquals("Geminid meteor shower", tr("Lluvia de Gemínidas"))
        I18n.lang = I18n.PT
        assertEquals("Cruzeiro do Sul", tr("Cruz del Sur"))
        assertEquals("Conquistas", tr("Logros"))
        I18n.lang = I18n.FR
        assertEquals("Réglages", tr("Ajustes"))
        assertEquals("Salut, Luna ✦", tr("Hola, {0} ✦", "Luna"))
        assertEquals("Grande Ourse", tr("Osa Mayor"))
    }

    /** v1.8.3: el francés cubre todo lo que cubre el inglés. */
    @Test fun frenchIsComplete() {
        val missing = I18nEn.map.keys - I18nFr.map.keys
        assertTrue(missing.toString(), missing.isEmpty())
    }

    /** Las cantidades no se invierten como las fechas. */
    @Test fun countsKeepTheirOrder() {
        val said = I18n.supported.associateWith { I18n.lang = it; countOf(12, 37) }
        assertEquals(mapOf("es" to "12 de 37", "en" to "12 of 37", "pt" to "12 de 37", "fr" to "12 sur 37"), said)
    }
}
