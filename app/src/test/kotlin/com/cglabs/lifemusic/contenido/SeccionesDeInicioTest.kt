package com.cglabs.lifemusic.contenido

import com.cglabs.lifemusic.db.entities.Album
import com.cglabs.lifemusic.db.entities.AlbumEntity
import com.cglabs.lifemusic.db.entities.Artist as ArtistaLocal
import com.cglabs.lifemusic.db.entities.ArtistEntity
import com.cglabs.lifemusic.db.entities.Song
import com.cglabs.lifemusic.db.entities.SongEntity
import com.cglabs.lifemusic.models.SimilarRecommendation
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import com.music.innertube.pages.HomePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 15-12 · Qué secciones de YouTube Music entran al Inicio, y «Esto no va conmigo» en todo el Inicio. */
class SeccionesDeInicioTest {
    private fun cancion(id: String, artista: String = "a-$id", explicita: Boolean = false, tipo: String? = null) =
        SongItem(
            id = id, title = id, artists = listOf(Artist(artista, artista)), thumbnail = "",
            explicit = explicita, musicVideoType = tipo,
        )

    private fun seccion(titulo: String, vararg items: YTItem, etiqueta: String? = null, enVivo: Boolean = false) =
        HomePage.Section(titulo, etiqueta, null, null, items.toList(), soloEnVivo = enVivo)

    private fun utiles(
        vararg secciones: HomePage.Section,
        cuenta: String = "",
        explicitas: Boolean = false,
        videos: Boolean = false,
    ) = SeccionesDeInicio.utiles(secciones.toList(), cuenta, explicitas, videos, false)

    private fun apartado(id: String) = setOf(NoVaConmigo.codificar(id, id))

    @Test
    fun noVanVolverAEscucharNiLasEstacionesEnVivo() {
        val r = utiles(
            seccion("Selecciones rápidas", cancion("a")),
            seccion("Volver a escuchar", cancion("b")),
            seccion("Da ascoltare insieme", cancion("c"), enVivo = true),
            seccion("Listen again", cancion("d")),
            seccion("Mezclas para ti", cancion("e")),
        )
        assertEquals(listOf("Selecciones rápidas", "Mezclas para ti"), r.map { it.title })
    }

    @Test
    fun volverAEscucharSeReconoceEnOtroIdiomaPorElNombreDeLaCuenta() {
        val r = utiles(
            seccion("Riascolta", cancion("a"), etiqueta = " Persona de Prueba "),
            seccion("Brani simili", cancion("b"), etiqueta = "SIMILI A"),
            cuenta = "persona de prueba",
        )
        assertEquals(listOf("Brani simili"), r.map { it.title })
    }

    @Test
    fun sinNombreDeCuentaUnaSeccionSinEtiquetaSeQueda() {
        assertEquals(1, utiles(seccion("Para ti", cancion("a"), etiqueta = ""), cuenta = "").size)
        assertEquals(1, utiles(seccion("Para ti", cancion("a"), etiqueta = null), cuenta = "  ").size)
    }

    @Test
    fun respetaLosAjustesDeContenidoYSacaLaSeccionVacia() {
        val r = utiles(
            seccion("Mixta", cancion("limpia"), cancion("fuerte", explicita = true), cancion("video", tipo = "MUSIC_VIDEO_TYPE_OMV")),
            seccion("Solo fuertes", cancion("fuerte2", explicita = true)),
            explicitas = true,
            videos = true,
        )
        assertEquals(listOf("Mixta"), r.map { it.title })
        assertEquals(listOf("limpia"), r.single().items.map { it.id })
    }

    @Test
    fun loApartadoSaleDeLasSeccionesPorCancionArtistaYAlbum() {
        val album = AlbumItem("disco", "p", title = "Disco", artists = listOf(Artist("x", "x")), thumbnail = "")
        val discoDeOtro = AlbumItem("disco2", "p", title = "Disco 2", artists = listOf(Artist("vetado", "vetado")), thumbnail = "")
        val artista = ArtistItem("vetado", "Vetado", "", shuffleEndpoint = null, radioEndpoint = null)
        val lista = PlaylistItem("lista", "Lista", null, null, "", null, null, null)
        val secciones = listOf(
            seccion("Mixta", cancion("fuera"), cancion("otra", artista = "vetado"), album, discoDeOtro, artista, lista, cancion("queda")),
            seccion("Vacía", cancion("fuera")),
        )
        val apartadas = NoVaConmigo.Lista(apartado("fuera"), apartado("vetado"), apartado("disco"))
        val r = SeccionesDeInicio.sinLoApartado(secciones, apartadas)
        assertEquals(listOf("Mixta"), r.map { it.title })
        assertEquals(listOf("lista", "queda"), r.single().items.map { it.id })
        assertEquals(secciones, SeccionesDeInicio.sinLoApartado(secciones, NoVaConmigo.Lista()))
    }

    @Test
    fun siApartasAQuienDaElTituloDeParecidoASeVaLaFila() {
        fun fila(id: String, vararg items: YTItem) =
            SimilarRecommendation(ArtistaLocal(ArtistEntity(id, id), 0), items.toList())
        val r = SeccionesDeInicio.parecidosSinLoApartado(
            listOf(fila("vetado", cancion("a")), fila("bueno", cancion("b"), cancion("c", artista = "vetado"))),
            NoVaConmigo.Lista(artistas = apartado("vetado")),
        )
        assertEquals(listOf("bueno"), r.map { it.title.id })
        assertEquals(listOf("b"), r.single().items.map { it.id })
    }

    @Test
    fun loDeTuBibliotecaTambienRespetaLoApartado() {
        val apartadas = NoVaConmigo.Lista(apartado("c1"), apartado("ar1"), apartado("al1"))
        fun song(id: String, artista: String, album: String?) =
            Song(SongEntity(id = id, title = id, albumId = album), listOf(ArtistEntity(artista, artista)))
        assertFalse(apartadas.cabe(song("c1", "x", null)))
        assertFalse(apartadas.cabe(song("c2", "ar1", null)))
        assertFalse(apartadas.cabe(song("c2", "x", "al1")))
        assertTrue(apartadas.cabe(song("c2", "x", "al2")))
        assertFalse(apartadas.cabe(ArtistaLocal(ArtistEntity("ar1", "ar1"), 0)))
        assertFalse(apartadas.cabe(Album(AlbumEntity(id = "al1", title = "al1", songCount = 1, duration = 1))))
        assertTrue(apartadas.cabe(Album(AlbumEntity(id = "al2", title = "al2", songCount = 1, duration = 1))))
    }
}
