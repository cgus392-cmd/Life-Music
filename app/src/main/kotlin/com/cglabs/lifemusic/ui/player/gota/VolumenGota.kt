/*
 * Life Music — el volumen que muestra la barra del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.cglabs.lifemusic.ui.screens.ambient.AmbienteVolumen
import kotlinx.coroutines.flow.drop
import kotlin.math.roundToInt

/**
 * El volumen de la musica, para que la barra de Gota se vuelva barra de volumen al tocar los botones (idea de CG,
 * 30-11). Las teclas las atiende [AmbienteVolumen], el mismo que usa el modo ambiente: sin el panel del sistema.
 */
@Stable
internal class VolumenGota(private val audio: AudioManager) {
    val maximo = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    var nivel by mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC))
        private set

    /** Sube con cada cambio o pulsacion (tambien en el tope): la barra lo mira para asomar y para su ola. */
    var cambios by mutableIntStateOf(0)
        private set

    val fraccion: Float get() = nivel.toFloat() / maximo

    fun releer() {
        nivel = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        cambios++
    }

    /** Desde el dedo, 0..1. Sin panel del sistema. */
    fun poner(f: Float) {
        val n = (f * maximo).roundToInt().coerceIn(0, maximo)
        if (n == nivel) return
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, n, 0)
        releer()
    }
}

/** [teclas]: si Gota se queda con los botones de volumen (abierto y sonando en el telefono, no en el TV). */
@Composable
internal fun rememberVolumenGota(teclas: Boolean): VolumenGota {
    val contexto = LocalContext.current
    val volumen = remember { VolumenGota(contexto.getSystemService(Context.AUDIO_SERVICE) as AudioManager) }
    DisposableEffect(teclas) {
        AmbienteVolumen.porGota = teclas
        onDispose { if (teclas) AmbienteVolumen.porGota = false }
    }
    // Cualquier otro cambio (audifonos, el panel del sistema, otra app): la barra tambien lo muestra.
    DisposableEffect(contexto) {
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.getIntExtra(AmbienteVolumen.EXTRA_TIPO_STREAM, -1) != AudioManager.STREAM_MUSIC) return
                if ((contexto.getSystemService(Context.AUDIO_SERVICE) as AudioManager).getStreamVolume(AudioManager.STREAM_MUSIC) != volumen.nivel) {
                    volumen.releer()
                }
            }
        }
        contexto.registerReceiver(receptor, IntentFilter(AmbienteVolumen.ACCION_VOLUMEN))
        onDispose { runCatching { contexto.unregisterReceiver(receptor) } }
    }
    // Las teclas atendidas sin panel: cuenta aunque ya este en el tope, para que la barra asome y rebote.
    LaunchedEffect(Unit) {
        AmbienteVolumen.pulsaciones.drop(1).collect { if (AmbienteVolumen.porGota) volumen.releer() }
    }
    return volumen
}
