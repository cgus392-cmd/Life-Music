package com.cglabs.lifemusic.ui.screens

import kotlin.random.Random

/**
 * 15-12 · El orden del Inicio como el de YouTube Music, portado de Echo (73f3bc74, `HomeScreen.kt:732-793`):
 *  1. el carrusel y el Speed dial;
 *  2. las primeras secciones de YouTube Music, como en su app;
 *  3. las tuyas (Descubre hoy, tus listas, la comunidad, «Parecido a», favoritos olvidados, géneros);
 *  4. el resto de YouTube Music, al final porque sigue cargando al bajar.
 *
 * «Cambiar el orden del Inicio» solo mueve las tuyas.
 */
object OrdenDelInicio {
    /** Secciones de YouTube Music que van antes de las tuyas. */
    const val PRIMERAS_DE_YOUTUBE = 3

    /** Filas de «Parecido a…»; las demás siguen alimentando el carrusel y el botón aleatorio. */
    const val PARECIDOS = 2

    fun ordenar(secciones: List<HomeSection>, alAzar: Boolean, semilla: Long): List<HomeSection> =
        secciones.sortedByDescending { seccion ->
            when (seccion) {
                HomeSection.QuickPicks -> 20000
                HomeSection.SpeedDial -> 19000
                is HomeSection.HomePageSection ->
                    if (seccion.index < PRIMERAS_DE_YOUTUBE) 10000 - seccion.index else -seccion.index
                else -> 1000 + if (alAzar) Random(semilla + seccion.id.hashCode()).nextInt(0, 1000) else fijo(seccion)
            }
        }

    private fun fijo(seccion: HomeSection): Int = when (seccion) {
        HomeSection.AiRecommendations -> 950
        HomeSection.DailyDiscover -> 900
        HomeSection.AccountPlaylists -> 800
        HomeSection.FromTheCommunity -> 700
        is HomeSection.SimilarRecommendation -> 600 - seccion.index
        HomeSection.KeepListening -> 550
        HomeSection.ForgottenFavorites -> 500
        HomeSection.MoodAndGenres -> 400
        else -> 0
    }
}
