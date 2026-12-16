package com.cglabs.lifemusic.ui.player

import com.cglabs.lifemusic.applecanvas.AppleMusicCanvasProvider
import com.cglabs.lifemusic.canvas.CanvasArtwork
import com.cglabs.lifemusic.canvas.TidalCanvasProvider
import com.cglabs.lifemusic.echomusiccanvas.echomusicCanvasProvider
import com.cglabs.lifemusic.models.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Busca el canvas (video corto) de una cancion: primero en la cache de la
 * sesion y, si no esta, en los proveedores por orden (Echo, Tidal, Apple).
 * Solo se acepta si el artista devuelto coincide con el pedido: sin ese
 * filtro un titulo comun («Hold On») trae el video de otro.
 *
 * Es la misma busqueda que hacia el reproductor en linea dentro de Player.kt;
 * vive aqui para que el modo ambiente la use sin copiarla (ya hay otra
 * variante, mas exhaustiva, en Thumbnail.kt; unificar las dos queda pendiente).
 */
suspend fun buscarCanvas(item: MediaMetadata): CanvasArtwork? {
    CanvasArtworkPlaybackCache.get(item.id)?.let { return it }

    val encontrado = withContext(Dispatchers.IO) {
        val storefront = Locale.getDefault().country.lowercase(Locale.ROOT).takeIf { it.length == 2 } ?: "us"
        val artistaPedido = item.artists.joinToString { it.name }
        val album = item.album?.title ?: ""
        val sNorm = normalizeCanvasSongTitle(item.title)
        val aNorm = normalizeCanvasArtistName(artistaPedido)

        // 14-12 · El orden de Echo:
        // 1. la portada animada del álbum en Apple Music (los bucles de álbumes como el de Bad Bunny);
        // 2. el Canvas de Spotify, con la sesión de la persona;
        // 3. Apple Music por canción;
        // 4. Tidal;
        // 5. y, al final, el servidor de Echo, que antes iba primero.
        // Se prueba con el título y el artista limpios y tal como vienen.
        val traido = linkedSetOf(sNorm to aNorm, item.title to aNorm, sNorm to artistaPedido, item.title to artistaPedido)
            .filter { (s, a) -> s.isNotBlank() && a.isNotBlank() }
            .firstNotNullOfOrNull { (s, a) ->
                if (album.isNotBlank()) {
                    AppleMusicCanvasProvider.getByAlbumArtist(album = album, artist = a, storefront = storefront)
                        ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                        ?.let { return@firstNotNullOfOrNull it }
                }
                com.cglabs.lifemusic.spotify.Spotify.getCanvasForSong(title = s, artist = a)?.let { url ->
                    return@firstNotNullOfOrNull CanvasArtwork(name = s, artist = a, animated = url)
                }
                AppleMusicCanvasProvider.getBySongArtist(s, a, album, storefront)
                    ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                    ?: TidalCanvasProvider.getBySongArtist(s, a, album)
                        ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                    ?: echomusicCanvasProvider.getBySongArtist(s, a)
                        ?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
            }

        traido?.takeIf { artwork ->
            val locales = splitAndNormalizeArtists(artistaPedido)
            val devueltos = splitAndNormalizeArtists(artwork.artist ?: "")
            locales.isNotEmpty() && devueltos.isNotEmpty() &&
                locales.any { local -> devueltos.any { it.equals(local, ignoreCase = true) } }
        }
    }

    if (encontrado != null) CanvasArtworkPlaybackCache.put(item.id, encontrado)
    return encontrado
}
