package com.cglabs.lifemusic.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class OrdenDelInicioTest {
    private val deYouTube = (0..7).map { HomeSection.HomePageSection(it) }
    private val tuyas = listOf(
        HomeSection.DailyDiscover,
        HomeSection.AccountPlaylists,
        HomeSection.FromTheCommunity,
        HomeSection.SimilarRecommendation(0),
        HomeSection.SimilarRecommendation(1),
        HomeSection.KeepListening,
        HomeSection.ForgottenFavorites,
        HomeSection.MoodAndGenres,
    )
    private val todas = (deYouTube + tuyas + HomeSection.SpeedDial + HomeSection.QuickPicks).shuffled()

    @Test
    fun elOrdenEsElDeYouTubeMusic() {
        assertEquals(
            listOf(HomeSection.QuickPicks, HomeSection.SpeedDial) + deYouTube.take(3) + tuyas + deYouTube.drop(3),
            OrdenDelInicio.ordenar(todas, alAzar = false, semilla = 1),
        )
    }

    @Test
    fun alAzarSoloSeMuevenLasTuyas() {
        val ordenes = (1L..20L).map { OrdenDelInicio.ordenar(todas, alAzar = true, semilla = it * 7919) }
        ordenes.forEach { r ->
            assertEquals(listOf(HomeSection.QuickPicks, HomeSection.SpeedDial) + deYouTube.take(3), r.take(5))
            assertEquals(tuyas.toSet(), r.drop(5).take(tuyas.size).toSet())
            assertEquals(deYouTube.drop(3), r.takeLast(5))
        }
        assertNotEquals(1, ordenes.toSet().size)
    }

    @Test
    fun conLaMismaSemillaElOrdenNoBaila() {
        assertEquals(
            OrdenDelInicio.ordenar(todas, true, 42),
            OrdenDelInicio.ordenar(todas.shuffled(), true, 42),
        )
    }

    @Test
    fun conUnaPildoraSoloEstaSuPaginaYEnOrden() {
        assertEquals(deYouTube, OrdenDelInicio.ordenar(deYouTube.shuffled(), true, 5))
    }
}
