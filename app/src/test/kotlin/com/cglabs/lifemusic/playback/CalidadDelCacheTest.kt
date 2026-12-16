package com.cglabs.lifemusic.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 14-12 · Parche de Echo d4b1f6c4: al cambiar la calidad, los bytes guardados en la vieja sobran. */
class CalidadDelCacheTest {
    @Test
    fun losBytesDeOtraCalidadSobran() {
        assertTrue(MusicService.cacheDeOtraCalidad(guardada = "LOW", quiere = "HIGH"))
    }

    @Test
    fun losDeLaMismaCalidadSeQuedan() {
        assertFalse(MusicService.cacheDeOtraCalidad(guardada = "HIGH", quiere = "HIGH"))
    }

    @Test
    fun losDeAntesDeLaMarcaSeQuedanPorqueNoSeSabeSuCalidad() {
        assertFalse(MusicService.cacheDeOtraCalidad(guardada = null, quiere = "HIGH"))
    }
}
