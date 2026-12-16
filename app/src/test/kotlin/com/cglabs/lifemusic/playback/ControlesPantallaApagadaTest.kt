package com.cglabs.lifemusic.playback

import android.media.AudioDeviceInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.3.0 · Cuándo el volumen con la pantalla apagada puede cambiar de canción. */
class ControlesPantallaApagadaTest {
    @Test
    fun soloConMusicaPantallaApagadaYElInterruptor() {
        assertTrue(debeTomarVolumenConPantallaApagada(true, false, true, false, false))
        assertFalse(debeTomarVolumenConPantallaApagada(true, false, false, false, false))
        assertFalse(debeTomarVolumenConPantallaApagada(true, true, true, false, false))
        assertFalse(debeTomarVolumenConPantallaApagada(false, false, true, false, false))
        assertFalse(debeTomarVolumenConPantallaApagada(true, false, true, true, false))
        assertFalse(debeTomarVolumenConPantallaApagada(true, false, true, false, true))
    }

    @Test
    fun reconoceSalidaBluetooth() {
        assertTrue(esSalidaBluetooth(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
        assertFalse(esSalidaBluetooth(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER))
    }
}
