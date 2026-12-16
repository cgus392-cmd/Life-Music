

package com.cglabs.lifemusic.playback.queues

import androidx.media3.common.MediaItem
import com.cglabs.lifemusic.extensions.metadata
import com.cglabs.lifemusic.models.MediaMetadata

interface Queue {
    val preloadItem: MediaMetadata?

    /** 15-12 · En una radio, lo que ya está en la cola no se vuelve a agregar. En una lista de la persona, sí. */
    val sinRepetidas: Boolean get() = false

    /** 15-12 · Toda la cola la escogió la app. En la radio de un álbum no: el álbum lo puso la persona. */
    val esRadioCompleta: Boolean get() = false

    suspend fun getInitialStatus(): Status

    fun hasNextPage(): Boolean

    suspend fun nextPage(): List<MediaItem>

    data class Status(
        val title: String?,
        val items: List<MediaItem>,
        val mediaItemIndex: Int,
        val position: Long = 0L,
        /** 15-12 · En falso, la primera la puso la app (la radio de un artista, una mezcla) y también se filtra. */
        val hayElegida: Boolean = true,
    ) {
        fun filterExplicit(enabled: Boolean = true) =
            if (enabled) filtrando { it.metadata?.explicit == true } else this

        fun filterVideoSongs(disableVideos: Boolean = false) =
            if (disableVideos) filtrando { it.metadata?.isVideoSong == true } else this

        /**
         * 15-12 · «Esto no va conmigo» en una radio. La canción que la persona tocó se queda aunque la haya apartado:
         * la pidió ahora. Si no quedara ninguna, la radio suena como vino.
         */
        fun sinLoApartado(cabe: (MediaItem) -> Boolean): Status {
            if (hayElegida) return filtrando { !cabe(it) }
            val quedan = items.filter(cabe)
            if (quedan.isEmpty()) return this
            val indice = items.take(mediaItemIndex).count(cabe)
            return copy(items = quedan, mediaItemIndex = indice.coerceAtMost(quedan.lastIndex))
        }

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

/**
 * 15-12 · Pide páginas hasta que una deje algo, con [intentos] de tope. Sin esto, una página filtrada por completo
 * (todo apartado, o todo repetido) dejaba la radio sin canciones y se acababa.
 */
suspend fun <T> paginaConAlgo(intentos: Int, hayMas: () -> Boolean, pedir: suspend () -> List<T>): List<T> {
    repeat(intentos) {
        if (!hayMas()) return emptyList()
        val pagina = pedir()
        if (pagina.isNotEmpty()) return pagina
    }
    return emptyList()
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
