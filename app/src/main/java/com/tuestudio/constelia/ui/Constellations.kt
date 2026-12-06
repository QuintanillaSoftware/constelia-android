package com.tuestudio.constelia.ui

/**
 * Constelaciones para la revelación.
 *
 * AVISO: estas formas son APROXIMADAS (dibujadas a mano, coordenadas de 0 a 1,
 * y hacia abajo). Sirven para el primer corte jugable. En la versión final se
 * reemplazan por el catálogo de 88 constelaciones con datos reales de
 * ascensión recta y declinación (sección 8.1), verificando la licencia.
 */
class Constellation(
    val name: String,
    val popular: String,
    val note: String,
    val points: List<Pair<Float, Float>>,
    val lines: List<Pair<Int, Int>>,
)

object Constellations {
    val all = listOf(
        Constellation(
            "Orión", "El cazador · su cinturón son Las Tres Marías",
            "Muy visible en las noches de diciembre a marzo desde toda Latinoamérica.",
            listOf(0.25f to 0.15f, 0.70f to 0.20f, 0.48f to 0.05f, 0.42f to 0.52f, 0.50f to 0.50f,
                0.58f to 0.47f, 0.33f to 0.90f, 0.78f to 0.85f),
            listOf(2 to 0, 2 to 1, 0 to 3, 1 to 5, 3 to 4, 4 to 5, 3 to 6, 5 to 7),
        ),
        Constellation(
            "Cruz del Sur", "La Cruz",
            "Guía de navegantes en el hemisferio sur; desde El Salvador asoma baja hacia el sur en primavera.",
            listOf(0.50f to 0.92f, 0.50f to 0.10f, 0.18f to 0.45f, 0.82f to 0.38f, 0.66f to 0.62f),
            listOf(0 to 1, 2 to 3),
        ),
        Constellation(
            "Osa Mayor", "El Carro",
            "Sus siete estrellas brillantes forman un cucharón que apunta a la estrella polar.",
            listOf(0.05f to 0.35f, 0.25f to 0.25f, 0.43f to 0.30f, 0.60f to 0.40f, 0.62f to 0.65f,
                0.88f to 0.70f, 0.88f to 0.42f),
            listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 3),
        ),
        Constellation(
            "Casiopea", "La reina",
            "Una W en el cielo del norte; ideal en las noches de otoño.",
            listOf(0.05f to 0.35f, 0.28f to 0.70f, 0.50f to 0.45f, 0.72f to 0.72f, 0.95f to 0.30f),
            listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4),
        ),
        Constellation(
            "Escorpión", "El alacrán",
            "Su corazón rojo, Antares, brilla alto en las noches de julio.",
            listOf(0.12f to 0.08f, 0.20f to 0.20f, 0.10f to 0.30f, 0.35f to 0.35f, 0.45f to 0.47f,
                0.50f to 0.62f, 0.56f to 0.76f, 0.66f to 0.88f, 0.80f to 0.92f, 0.90f to 0.82f, 0.86f to 0.70f),
            listOf(0 to 1, 2 to 1, 1 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 8, 8 to 9, 9 to 10),
        ),
        Constellation(
            "Lira", "La lira de Orfeo",
            "Vega, una de las estrellas más brillantes, marca el cielo de verano.",
            listOf(0.50f to 0.08f, 0.40f to 0.35f, 0.62f to 0.38f, 0.35f to 0.82f, 0.58f to 0.86f),
            listOf(0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 4, 3 to 4),
        ),
        Constellation(
            "Cisne", "La Cruz del Norte",
            "Vuela a lo largo de la Vía Láctea en las noches de agosto y septiembre.",
            listOf(0.50f to 0.06f, 0.50f to 0.40f, 0.50f to 0.95f, 0.12f to 0.30f, 0.88f to 0.52f),
            listOf(0 to 1, 1 to 2, 3 to 1, 1 to 4),
        ),
        Constellation(
            "Leo", "El león",
            "Su hoz de estrellas es fácil de ver en las noches de abril.",
            listOf(0.25f to 0.75f, 0.22f to 0.50f, 0.30f to 0.32f, 0.42f to 0.25f, 0.48f to 0.38f,
                0.62f to 0.50f, 0.90f to 0.65f, 0.65f to 0.72f),
            listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 0),
        ),
        Constellation(
            "Can Mayor", "El perro grande",
            "Aquí vive Sirio, la estrella más brillante del cielo nocturno.",
            listOf(0.35f to 0.25f, 0.25f to 0.10f, 0.50f to 0.30f, 0.45f to 0.55f, 0.75f to 0.62f,
                0.60f to 0.85f, 0.85f to 0.95f),
            listOf(1 to 0, 0 to 2, 2 to 3, 3 to 4, 3 to 5, 4 to 6),
        ),
        Constellation(
            "Tauro", "El toro · con las Siete Cabritas (Pléyades)",
            "Aldebarán, su ojo rojo, acompaña a Orión en las noches de diciembre.",
            listOf(0.42f to 0.55f, 0.52f to 0.45f, 0.55f to 0.62f, 0.10f to 0.20f, 0.90f to 0.28f, 0.85f to 0.88f),
            listOf(3 to 0, 0 to 2, 2 to 1, 1 to 4, 2 to 5),
        ),
    )

    fun indexForCode(code: String): Int = (code.hashCode() and 0x7fffffff) % all.size
    fun forCode(code: String): Constellation = all[indexForCode(code)]
}
