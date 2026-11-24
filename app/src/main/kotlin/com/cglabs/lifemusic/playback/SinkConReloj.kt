/*
 * Life Music — cuanto falta para que se oiga el audio que se esta procesando.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.playback

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import com.cglabs.lifemusic.eq.audio.LevelMeterAudioProcessor
import java.nio.ByteBuffer

/**
 * 2.1.x · El audio se procesa antes de sonar, y no siempre con el mismo adelanto. Cada bloque llega con la hora a la que
 * le toca sonar; la diferencia con lo que suena ahora es lo que falta. Se la deja al medidor para que el compas caiga
 * con el oido. Solo hace la cuenta cuando alguien la pidio.
 */
@UnstableApi
class SinkConReloj(sink: AudioSink, private val medidor: LevelMeterAudioProcessor) : ForwardingAudioSink(sink) {
    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        if (medidor.golpesActivo) {
            val ahora = super.getCurrentPositionUs(false)
            medidor.adelantoUs = if (ahora == AudioSink.CURRENT_POSITION_NOT_SET) 250_000L else (presentationTimeUs - ahora).coerceIn(0L, 2_000_000L)
        }
        return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
    }
}
