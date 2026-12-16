package com.cglabs.lifemusic.contenido

import com.cglabs.lifemusic.db.entities.Album
import com.cglabs.lifemusic.db.entities.Artist
import com.cglabs.lifemusic.db.entities.LocalItem
import com.cglabs.lifemusic.db.entities.Playlist
import com.cglabs.lifemusic.db.entities.Song
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem

/**
 * 2.3.0 · Lo que la persona apartó para que ni la radio, ni el Automix, ni el Inicio lo vuelvan a poner.
 * Cada guardado es `id` + tabulador + el nombre que se muestra en Ajustes.
 */
object NoVaConmigo {
    data class Apartado(val id: String, val nombre: String)

    data class Lista(
        val canciones: Set<String> = emptySet(),
        val artistas: Set<String> = emptySet(),
        val albumes: Set<String> = emptySet(),
    ) {
        fun estaVacia(): Boolean = canciones.isEmpty() && artistas.isEmpty() && albumes.isEmpty()

        // Se sacan una sola vez: el Inicio pregunta por cientos de canciones seguidas.
        private val idsDeCanciones by lazy { ids(canciones) }
        private val idsDeArtistas by lazy { ids(artistas) }
        private val idsDeAlbumes by lazy { ids(albumes) }

        fun cabe(cancionId: String?, artistaIds: Set<String>, albumId: String?): Boolean {
            if (cancionId != null && cancionId in idsDeCanciones) return false
            if (albumId != null && albumId in idsDeAlbumes) return false
            if (artistaIds.any { it in idsDeArtistas }) return false
            return true
        }

        /** 15-12 · Para el Inicio: lo que viene de YouTube. Las listas siempre caben; solo se apartan sus canciones. */
        fun cabe(item: YTItem): Boolean = when (item) {
            is SongItem -> cabe(item.id, item.artists.mapNotNullTo(HashSet()) { it.id }, item.album?.id)
            is AlbumItem -> cabe(null, item.artists.orEmpty().mapNotNullTo(HashSet()) { it.id }, item.id)
            is ArtistItem -> cabe(null, setOf(item.id), null)
            is PlaylistItem -> true
        }

        /** 15-12 · Para el Inicio: lo que viene de tu biblioteca. */
        fun cabe(item: LocalItem): Boolean = when (item) {
            is Song -> cabe(item.id, item.artists.mapTo(HashSet()) { it.id }, item.album?.id ?: item.song.albumId)
            is Album -> cabe(null, item.artists.mapTo(HashSet()) { it.id }, item.id)
            is Artist -> cabe(null, setOf(item.id), null)
            is Playlist -> true
        }
    }

    fun codificar(id: String, nombre: String): String {
        val limpio = nombre.replace('\t', ' ').replace('\n', ' ').trim().ifEmpty { id }
        return "$id\t$limpio"
    }

    fun decodificar(raw: String): Apartado {
        val corte = raw.indexOf('\t')
        return if (corte < 0) Apartado(raw, raw) else Apartado(raw.substring(0, corte), raw.substring(corte + 1))
    }

    fun agregar(actual: Set<String>, id: String, nombre: String): Set<String> =
        actual.filter { decodificar(it).id != id }.toSet() + codificar(id, nombre)

    fun quitar(actual: Set<String>, id: String): Set<String> =
        actual.filter { decodificar(it).id != id }.toSet()

    /**
     * 15-12 · Los puestos de la cola que se van al apartar algo, de atrás hacia adelante para que los índices no se
     * corran. La que suena se queda, y las primeras [propias] también: las puso la persona (el álbum de su radio).
     */
    fun puestosQueSobran(total: Int, actual: Int, propias: Int, sobra: (Int) -> Boolean): List<Int> =
        (total - 1 downTo propias).filter { it != actual && sobra(it) }

    private fun ids(guardados: Set<String>): Set<String> = guardados.map { decodificar(it).id }.toSet()
}
