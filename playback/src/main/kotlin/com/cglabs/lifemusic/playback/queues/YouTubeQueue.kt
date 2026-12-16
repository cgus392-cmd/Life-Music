

package com.cglabs.lifemusic.playback.queues

import androidx.media3.common.MediaItem
import com.music.innertube.models.WatchEndpoint
import com.cglabs.lifemusic.extensions.toMediaItem
import com.cglabs.lifemusic.models.MediaMetadata
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext

class YouTubeQueue(
    endpoint: WatchEndpoint,
    override val preloadItem: MediaMetadata? = null,
) : Queue {
    private val paginas = PaginasDeRadio(endpoint)

    /** Si la radio salió de una canción que la persona tocó, y no de un artista o de una mezcla. */
    private val hayElegida = preloadItem != null || endpoint.videoId != null

    override val sinRepetidas: Boolean get() = paginas.esRadio
    override val esRadioCompleta: Boolean get() = paginas.esRadio

    override suspend fun getInitialStatus(): Queue.Status = withContext(IO) {
        val primera = paginas.primera()
        Queue.Status(
            title = primera.titulo,
            items = primera.canciones.map { it.toMediaItem() },
            mediaItemIndex = primera.indice,
            hayElegida = hayElegida,
        )
    }

    override fun hasNextPage(): Boolean = paginas.hayMas()

    override suspend fun nextPage(): List<MediaItem> = withContext(IO) {
        paginas.siguiente().map { it.toMediaItem() }
    }

    companion object {
        
        fun radio(song: MediaMetadata): YouTubeQueue {
            return YouTubeQueue(
                WatchEndpoint(videoId = song.id),
                song
            )
        }
    }
}
