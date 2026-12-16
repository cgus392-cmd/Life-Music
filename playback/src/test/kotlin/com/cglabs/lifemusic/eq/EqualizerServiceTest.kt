package com.cglabs.lifemusic.eq

import com.cglabs.lifemusic.eq.audio.CustomEqualizerAudioProcessor
import com.cglabs.lifemusic.eq.data.ParametricEQ
import com.cglabs.lifemusic.eq.data.ParametricEQBand
import com.cglabs.lifemusic.eq.data.SavedEQProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class EqualizerServiceTest {

    private val ajuste = SavedEQProfile("a", "Mio", "", listOf(ParametricEQBand(62.0, 6.0)))
    private val audifonos = ParametricEQ(-3.0, listOf(ParametricEQBand(3_000.0, -4.0)))

    @Test
    fun lasDosCapasSeSuman() {
        val juntas = EqualizerService.juntar(audifonos, ajuste)!!
        assertEquals(-3.0, juntas.preamp, 0.0)
        assertEquals(listOf(3_000.0, 62.0), juntas.bands.map { it.frequency })
        assertNull(EqualizerService.juntar(null, null))
    }

    @Test
    fun compararQuitaElSonidoSinBorrarLoTuyo() {
        val s = EqualizerService()
        val p = CustomEqualizerAudioProcessor()
        s.addAudioProcessor(p)
        s.applyProfile(ajuste)
        assertTrue(p.isEnabled())
        s.comparar(true)
        assertFalse("suena el original", p.isEnabled())
        assertTrue("pero lo tuyo sigue puesto", s.isEnabled())
        s.comparar(false)
        assertTrue(p.isEnabled())
    }

    @Test
    fun elReproductorQueEntraEnUnaMezclaLlevaLoMismo() {
        val s = EqualizerService()
        s.applyProfile(ajuste)
        val segundo = CustomEqualizerAudioProcessor()
        s.addAudioProcessor(segundo)
        assertTrue(segundo.isEnabled())
        s.disable()
        assertFalse(segundo.isEnabled())
    }
}
