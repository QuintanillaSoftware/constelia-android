package com.tuestudio.constelia.ui

/** Ficha ampliada de una constelación (se desbloquea con un vídeo opcional). */
class ConstellationFacts(
    val story: String,
    val stars: List<String>,
    val where: String,
    val whenToSee: String,
    val figureStars: Int,
)

object SkyFacts {
    private val map: Map<String, ConstellationFacts> by lazy {
        SkyFactsData.all.associate { a ->
            a[0] to ConstellationFacts(a[1], a[2].split('|').filter { it.isNotBlank() }, a[3], a[4], a[5].toIntOrNull() ?: 0)
        }
    }
    fun of(key: String): ConstellationFacts? = map[key]
    val total: Int get() = map.size
}
