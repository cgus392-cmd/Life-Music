package com.cglabs.lifemusic.contenido

import com.cglabs.lifemusic.db.entities.Song
import com.cglabs.lifemusic.db.entities.SongEntity
import com.music.innertube.models.Album
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 15-12 · Las pruebas de Echo (`HeroCarouselSongsTest`), una por una, con «Esto no va conmigo» en vez de bloqueados. */
class CarruselDeInicioTest {
    private fun cancion(id: String, caratula: String = id) =
        SongItem(id = id, title = id, artists = emptyList(), thumbnail = "https://art/$caratula")

    private fun elegir(
        recientes: List<SongItem>,
        biblioteca: List<SongItem>,
        recomendaciones: List<SongItem>,
        cuenta: List<SongItem> = emptyList(),
        excluidas: Set<String> = emptySet(),
        apartadas: NoVaConmigo.Lista = NoVaConmigo.Lista(),
        ocultarExplicitas: Boolean = false,
        ocultarVideos: Boolean = false,
        limite: Int = CarruselDeInicio.TARJETAS,
    ) = CarruselDeInicio.elegir(
        recientes, biblioteca, recomendaciones, cuenta, excluidas, apartadas, ocultarExplicitas, ocultarVideos, limite,
    )

    @Test
    fun mezclaLasTresFuentesConLoMasRecientePrimero() {
        val r = elegir(
            recientes = (1..30).map { cancion("reciente-$it") },
            biblioteca = (1..30).map { cancion("biblioteca-$it") },
            recomendaciones = (1..30).map { cancion("radio-$it") },
        )
        assertEquals(20, r.size)
        assertEquals("reciente-1", r.first().id)
        assertTrue(r.any { it.id.startsWith("biblioteca-") })
        assertTrue(r.any { it.id.startsWith("radio-") })
    }

    @Test
    fun guardaLasRecomendacionesQueNoEstanEnLaBiblioteca() {
        assertEquals(listOf("nueva"), elegir(emptyList(), emptyList(), listOf(cancion("nueva"))).map { it.id })
    }

    @Test
    fun lasDeLaCuentaEntranAunqueLaBibliotecaSeaGrande() {
        val r = elegir(
            emptyList(), (1..50).map { cancion("local-$it") }, emptyList(),
            cuenta = listOf(cancion("solo-en-la-cuenta")), limite = 4,
        )
        assertTrue(r.any { it.id == "solo-en-la-cuenta" })
    }

    @Test
    fun noRepiteCancionesYSeQuedaConLosDatosDeLoReciente() {
        val reciente = cancion("compartida").copy(title = "Título reciente")
        val r = elegir(listOf(reciente, reciente), listOf(cancion("compartida")), listOf(cancion("compartida"), cancion("nueva")))
        assertEquals(listOf("compartida", "nueva"), r.map { it.id })
        assertEquals("Título reciente", r.first().title)
    }

    @Test
    fun prefiereCaratulasDistintasAunqueCambieElTamano() {
        val primera = cancion("primera", "igual").copy(thumbnail = "https://art/igual=w300-h300")
        val repetida = cancion("repetida", "igual").copy(thumbnail = "https://art/igual=w600-h600")
        val r = elegir(listOf(primera, repetida, cancion("distinta")), emptyList(), emptyList(), limite = 2)
        assertEquals(listOf("primera", "distinta"), r.map { it.id })
    }

    @Test
    fun separaLasDelMismoAlbumYLlenaSiHayPocas() {
        val album = Album(name = "Álbum", id = "album-id")
        val r = elegir(
            listOf(cancion("primera").copy(album = album), cancion("segunda").copy(album = album), cancion("nueva")),
            emptyList(), emptyList(),
        )
        assertEquals(listOf("primera", "nueva", "segunda"), r.map { it.id })
    }

    @Test
    fun reconoceLaMismaCaratulaCuandoSoloUnaTraeElAlbum() {
        val r = elegir(
            listOf(cancion("reciente", "igual")), emptyList(), listOf(cancion("nueva")),
            cuenta = listOf(cancion("cuenta", "igual").copy(album = Album(name = "Álbum", id = "album"))), limite = 2,
        )
        assertEquals(listOf("reciente", "nueva"), r.map { it.id })
    }

    @Test
    fun aplicaLosAjustesDeContenidoATodasLasFuentes() {
        val explicita = cancion("explicita").copy(explicit = true)
        val video = cancion("video").copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV")
        val permitida = cancion("permitida")
        val r = elegir(
            listOf(explicita), listOf(video), listOf(explicita, video, permitida),
            cuenta = listOf(explicita, video), ocultarExplicitas = true, ocultarVideos = true,
        )
        assertEquals(listOf(permitida), r)
        assertEquals(3, elegir(listOf(explicita), listOf(video), listOf(permitida)).size)
    }

    @Test
    fun aguantaFuentesVaciasYLimitesSinSentido() {
        assertTrue(elegir(emptyList(), emptyList(), emptyList()).isEmpty())
        assertTrue(elegir(listOf(cancion("reciente")), emptyList(), emptyList(), limite = 0).isEmpty())
        assertTrue(elegir(listOf(cancion("reciente")), emptyList(), emptyList(), limite = -1).isEmpty())
    }

    @Test
    fun lasOcultasNoVuelvenPorNingunaFuente() {
        val oculta = cancion("oculta")
        val permitida = cancion("permitida")
        val r = elegir(
            listOf(oculta), listOf(oculta), listOf(oculta, permitida),
            cuenta = listOf(oculta), excluidas = setOf(oculta.id),
        )
        assertEquals(listOf(permitida), r)
    }

    @Test
    fun loQueNoVaConmigoNoSaleNiPorCancionNiPorArtistaNiPorAlbum() {
        val porCancion = cancion("apartada")
        val porArtista = cancion("del-artista").copy(artists = listOf(Artist("Artista", "artista-id")))
        val porAlbum = cancion("del-album").copy(album = Album(name = "Álbum", id = "album-id"))
        val permitida = cancion("permitida")
        val apartadas = NoVaConmigo.Lista(
            canciones = setOf(NoVaConmigo.codificar("apartada", "Apartada")),
            artistas = setOf(NoVaConmigo.codificar("artista-id", "Artista")),
            albumes = setOf(NoVaConmigo.codificar("album-id", "Álbum")),
        )
        val r = elegir(
            listOf(porCancion), listOf(porArtista), listOf(porAlbum, permitida),
            cuenta = listOf(porCancion), apartadas = apartadas,
        )
        assertEquals(listOf(permitida), r)
    }

    @Test
    fun alPasarUnaCancionGuardadaConservaVideoYExplicita() {
        val t = CarruselDeInicio.comoTarjeta(
            Song(SongEntity(id = "local", title = "Local", explicit = true, isVideo = true), emptyList()),
        )
        assertTrue(t.explicit)
        assertTrue(t.isVideoSong)
        assertEquals("", t.thumbnail)
    }
}
