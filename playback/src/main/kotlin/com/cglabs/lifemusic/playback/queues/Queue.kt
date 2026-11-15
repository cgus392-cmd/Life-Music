

package com.cglabs.lifemusic.playback.queues

import androidx.media3.common.MediaItem
import com.cglabs.lifemusic.extensions.metadata
import com.cglabs.lifemusic.models.MediaMetadata

interface Queue {
    val preloadItem: MediaMetadata?

    suspend fun getInitialStatus(): Status

    fun hasNextPage(): Boolean

    suspend fun nextPage(): List<MediaItem>

    data class Status(
        val title: String?,
        val items: List<MediaItem>,
        val mediaItemIndex: Int,
        val position: Long = 0L,
    ) {
        fun filterExplicit(enabled: Boolean = true) =
            if (enabled) filtrando { it.metadata?.explicit == true } else this

        fun filterVideoSongs(disableVideos: Boolean = false) =
            if (disableVideos) filtrando { it.metadata?.isVideoSong == true } else this

        /**
         * 2.1.1 · Prueba.4 (reporte de un usuario, 14-11): quitar canciones de la cola sin mover el indice hacia
         * caer N canciones mas abajo de la tocada (N = las quitadas antes de ella; con «Ahorro de datos» u «Ocultar
         * videos», los videos de «Tus me gusta»). Ahora la elegida se queda siempre —la persona la toco— y el indice
         * la sigue senalando.
         */
        private fun filtrando(quitar: (MediaItem) -> Boolean): Status {
            val quedan = ArrayList<MediaItem>(items.size)
            var indice = 0
            items.forEachIndexed { i, item ->
                if (i == mediaItemIndex) {
                    indice = quedan.size
                    quedan.add(item)
                } else if (!quitar(item)) {
                    quedan.add(item)
                }
            }
            return copy(items = quedan, mediaItemIndex = indice)
        }
    }
}

fun List<MediaItem>.filterExplicit(enabled: Boolean = true) =
    if (enabled) {
        filterNot {
            it.metadata?.explicit == true
        }
    } else {
        this
    }

fun List<MediaItem>.filterVideoSongs(disableVideos: Boolean = false) =
    if (disableVideos) {
        filterNot { it.metadata?.isVideoSong == true }
    } else {
        this
    }
