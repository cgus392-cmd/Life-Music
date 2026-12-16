package com.cglabs.lifemusic.spotify

import androidx.media3.common.MediaItem
import com.cglabs.lifemusic.extensions.toMediaItem
import com.cglabs.lifemusic.models.MediaMetadata
import com.cglabs.lifemusic.playback.queues.Queue
import com.cglabs.lifemusic.spotify.models.SpotifyTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 2.3.0 · La cola para tocar una lista de Spotify. Basada en `SpotifyQueue` de Echo Music (GPL-3.0).
 *
 * No busca todas las canciones antes de sonar: resuelve una ventana alrededor de la elegida (10 antes y 20
 * después) y el resto por tandas de 25 a medida que la cola avanza. Respeta el orden de la lista.
 */
class ColaDeSpotify(
    private val titulo: String?,
    private val canciones: List<SpotifyTrack>,
    private val desde: Int,
    override val preloadItem: MediaMetadata?,
    private val resolutor: ResolutorDeSpotify,
) : Queue {
    private var pendientes: List<SpotifyTrack> = emptyList()
    private var lista = false

    override suspend fun getInitialStatus(): Queue.Status = withContext(Dispatchers.IO) {
        if (canciones.isEmpty()) {
            lista = true
            return@withContext Queue.Status(title = titulo, items = emptyList(), mediaItemIndex = 0)
        }
        val elegida = desde.coerceIn(0, canciones.lastIndex)
        val inicio = (elegida - ANTES).coerceAtLeast(0)
        val fin = (elegida + DESPUES).coerceAtMost(canciones.size)
        val ventana = canciones.subList(inicio, fin)
        pendientes = canciones.subList(fin, canciones.size)

        val halladas = resolutor.resolverVarias(ventana)
        val items = ArrayList<MediaItem>(ventana.size)
        var indice = 0
        ventana.forEachIndexed { i, cancion ->
            if (inicio + i == elegida) {
                // La elegida siempre entra, aunque sea con lo que ya se había resuelto al tocarla.
                indice = items.size
                (halladas[cancion.id]?.toMediaItem() ?: preloadItem?.toMediaItem())?.let(items::add)
            } else {
                halladas[cancion.id]?.toMediaItem()?.let(items::add)
            }
        }
        lista = true
        Queue.Status(
            title = titulo,
            items = items,
            mediaItemIndex = if (items.isEmpty()) 0 else indice.coerceIn(0, items.lastIndex),
        )
    }

    override fun hasNextPage(): Boolean = !lista || pendientes.isNotEmpty()

    override suspend fun nextPage(): List<MediaItem> {
        if (pendientes.isEmpty()) return emptyList()
        return withContext(Dispatchers.IO) {
            val tanda = pendientes.take(TANDA)
            pendientes = pendientes.drop(TANDA)
            val halladas = resolutor.resolverVarias(tanda)
            tanda.mapNotNull { halladas[it.id]?.toMediaItem() }
        }
    }

    private companion object {
        const val ANTES = 10
        const val DESPUES = 20
        const val TANDA = 25
    }
}
