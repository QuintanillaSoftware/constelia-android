package com.tuestudio.constelia.ui

/** Ficha ampliada de una constelación (se desbloquea con un vídeo opcional). */
class ConstellationFacts(
    val story: String,
    val stars: List<String>,
    val where: String,
    val whenToSee: String,
    val figureStars: Int,
)

/**
 * v1.5: línea de estrella ("Rigel (Beta Orionis) · magnitud 0,1") en el idioma
 * del jugador: los nombres latinos y las letras griegas son internacionales; solo
 * cambian "magnitud", el nombre en español de algunas estrellas y la coma decimal.
 */
fun starLine(es: String): String {
    val lang = com.tuestudio.constelia.core.I18n.lang
    if (lang == com.tuestudio.constelia.core.I18n.ES) return es
    var s = es
    val greek = if (lang == com.tuestudio.constelia.core.I18n.EN)
        listOf("Alfa " to "Alpha ", "Épsilon " to "Epsilon ", "Ómicron " to "Omicron ", "Ípsilon " to "Upsilon ", "Ji " to "Chi ", "Psi " to "Psi ", "Fi " to "Phi ", "Ro " to "Rho ", "Nu " to "Nu ", "Mi " to "Mu ")
    else if (lang == com.tuestudio.constelia.core.I18n.FR)
        listOf("Alfa " to "Alpha ", "Épsilon " to "Epsilon ", "Ómicron " to "Omicron ", "Ípsilon " to "Upsilon ", "Ji " to "Chi ", "Psi " to "Psi ", "Fi " to "Phi ", "Ro " to "Rho ", "Nu " to "Nu ", "Mi " to "Mu ")
    else listOf("Épsilon " to "Épsilon ", "Ómicron " to "Ómicron ", "Ípsilon " to "Úpsilon ", "Ji " to "Qui ", "Fi " to "Fi ", "Ro " to "Rô ", "Mi " to "Mi ")
    for ((a, b) in greek) s = s.replace(a, b)
    val names = if (lang == com.tuestudio.constelia.core.I18n.EN)
        listOf("Espiga" to "Spica", "Canopo" to "Canopus", "la estrella Polar" to "the North Star", "Proción" to "Procyon", "Aldebarán" to "Aldebaran", "Régulo" to "Regulus", "Cástor" to "Castor", "Pólux" to "Pollux", "Arturo" to "Arcturus", "Sirio" to "Sirius", "Antares" to "Antares", "Fomalhaut" to "Fomalhaut")
    else if (lang == com.tuestudio.constelia.core.I18n.FR)
        listOf("Espiga" to "l'Épi", "Canopo" to "Canopus", "la estrella Polar" to "l'étoile Polaire", "Proción" to "Procyon", "Aldebarán" to "Aldébaran", "Régulo" to "Régulus", "Cástor" to "Castor", "Pólux" to "Pollux", "Arturo" to "Arcturus", "Sirio" to "Sirius", "Antares" to "Antarès", "Fomalhaut" to "Fomalhaut")
    else listOf("Espiga" to "Espiga", "Canopo" to "Canopus", "la estrella Polar" to "a Estrela Polar", "Proción" to "Prócion", "Aldebarán" to "Aldebarã", "Régulo" to "Régulo", "Pólux" to "Pólux", "Arturo" to "Arcturo", "Sirio" to "Sírius")
    for ((a, b) in names) s = s.replace(a, b)
    val mag = if (lang == com.tuestudio.constelia.core.I18n.EN) "magnitude" else "magnitude"
    s = s.replace(Regex("magnitud (-?\\d+),(\\d+)")) { m ->
        if (lang == com.tuestudio.constelia.core.I18n.EN) "$mag ${m.groupValues[1]}.${m.groupValues[2]}" else "$mag ${m.groupValues[1]},${m.groupValues[2]}"
    }
    return s
}

object SkyFacts {
    private val map: Map<String, ConstellationFacts> by lazy {
        SkyFactsData.all.associate { a ->
            a[0] to ConstellationFacts(a[1], a[2].split('|').filter { it.isNotBlank() }, a[3], a[4], a[5].toIntOrNull() ?: 0)
        }
    }
    fun of(key: String): ConstellationFacts? = map[key]
    val total: Int get() = map.size
}
