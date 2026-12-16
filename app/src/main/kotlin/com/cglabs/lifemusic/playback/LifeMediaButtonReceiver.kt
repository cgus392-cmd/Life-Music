package com.cglabs.lifemusic.playback

import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaButtonReceiver
import timber.log.Timber

/**
 * 14-12 · Parche de Echo eb06f492 (#966). El [MediaButtonReceiver] de Media3, pero solo arranca [MusicService] en
 * primer plano cuando un botón de música de verdad puede poner algo.
 *
 * Un botón de play del audífono, del Bluetooth o del carro, con Life Music sin sonar, llega aquí. Media3 arrancaba el
 * servicio en primer plano y pedía reanudar; nuestra app nunca reanuda sola (`onPlaybackResumption` no responde, para
 * que un aparato que se reconecta no ponga música por su cuenta). No sonaba nada, no salía notificación y Android
 * marcaba un ANR («startForegroundService() did not then call startForeground()»). Ahora ese botón se ignora; con el
 * servicio andando y una cola, sigue funcionando como antes.
 */
@OptIn(UnstableApi::class)
class LifeMediaButtonReceiver : MediaButtonReceiver() {
    override fun shouldStartForegroundService(context: Context, intent: Intent): Boolean {
        val puede = MusicService.puedeAtenderBotonDeMusica()
        if (!puede) Timber.tag("LifeMediaButton").d("Botón de música ignorado: no hay nada que reanudar")
        return puede
    }
}
