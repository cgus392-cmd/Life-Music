package com.cglabs.lifemusic.contenido

import com.cglabs.lifemusic.db.entities.Song
import com.music.innertube.models.Album
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterVideoSongs

/**
 * 15-12 · El carrusel de arriba del Inicio, portado línea por línea de Echo Music (`utils/HeroCarouselSongs.kt`,
 * commits 73f3bc74, cc28951c y d1a92b75). Ver docs/investigacion/2026-12-15-recomendaciones-echo.md, punto 1.
 *
 * Junta tres fuentes y las intercala una a una: lo que sonó hace poco, tu biblioteca (con las listas de tu cuenta) y
 * lo nuevo (la radio de tres semillas, «Parecido a», Descubre hoy y el Inicio de YouTube Music). No deja dos carátulas
 * iguales seguidas mientras haya otras. Lo único nuestro: en vez de la lista de artistas bloqueados de Echo, manda
 * «Esto no va conmigo» (canción, artista y álbum).
 */
object CarruselDeInicio {
    const val TARJETAS = 20

    fun comoTarjeta(song: Song) =
        SongItem(
            id = song.id,
            title = song.title,
            artists = song.artists.map { Artist(name = it.name, id = it.id) },
            album = song.album?.let { Album(name = it.title, id = it.id) },
            duration = song.song.duration,
            thumbnail = song.thumbnailUrl.orEmpty(),
            explicit = song.song.explicit,
            musicVideoType = if (song.song.isVideo) "MUSIC_VIDEO_TYPE_OMV" else null,
            libraryAddToken = song.song.libraryAddToken,
            libraryRemoveToken = song.song.libraryRemoveToken,
        )

    fun elegir(
        recientes: List<SongItem>,
        biblioteca: List<SongItem>,
        recomendaciones: List<SongItem>,
        cuenta: List<SongItem> = emptyList(),
        excluidas: Set<String> = emptySet(),
        apartadas: NoVaConmigo.Lista = NoVaConmigo.Lista(),
        ocultarExplicitas: Boolean = false,
        ocultarVideos: Boolean = false,
        limite: Int = TARJETAS,
    ): List<SongItem> {
        if (limite <= 0) return emptyList()

        val fuentes =
            listOf(recientes, intercalar(listOf(biblioteca, cuenta)), recomendaciones).map { canciones ->
                permitidas(canciones.filterNot { it.id in excluidas }, apartadas, ocultarExplicitas, ocultarVideos)
            }
        val candidatas = intercalar(fuentes).distinctBy { it.id }

        val caratulas = mutableSetOf<String>()
        val elegidas = mutableListOf<SongItem>()
        val caratulaRepetida = mutableListOf<SongItem>()
        for (cancion in candidatas) {
            val claves =
                listOfNotNull(
                    cancion.album?.id?.let { "album:$it" },
                    cancion.thumbnail
                        .substringBefore('?')
                        .substringBefore('=')
                        .takeIf { it.isNotBlank() }
                        ?.let { "art:$it" },
                )
            if (claves.none { it in caratulas }) {
                caratulas.addAll(claves)
                elegidas.add(cancion)
                if (elegidas.size == limite) return elegidas
            } else {
                caratulaRepetida.add(cancion)
            }
        }
        return (elegidas + caratulaRepetida).take(limite)
    }

    /** Lo que puede salir en el Inicio: sin lo apartado con «Esto no va conmigo» y según los ajustes de contenido. */
    fun permitidas(
        canciones: List<SongItem>,
        apartadas: NoVaConmigo.Lista,
        ocultarExplicitas: Boolean,
        ocultarVideos: Boolean,
    ): List<SongItem> =
        canciones
            .filter { apartadas.cabe(it) }
            .filterExplicit(ocultarExplicitas)
            .filterVideoSongs(ocultarVideos)
            .distinctBy { it.id }

    private fun intercalar(fuentes: List<List<SongItem>>) = buildList {
        for (i in 0 until (fuentes.maxOfOrNull { it.size } ?: 0)) {
            fuentes.forEach { fuente -> fuente.getOrNull(i)?.let { add(it) } }
        }
    }
}
