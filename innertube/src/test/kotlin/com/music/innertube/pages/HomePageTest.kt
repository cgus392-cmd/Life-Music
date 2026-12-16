package com.music.innertube.pages

import com.music.innertube.models.MusicCarouselShelfRenderer
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 15-12 · Las secciones del Inicio de YouTube Music. `seccion_en_lista_es.json` es un recorte de la respuesta real de
 * YouTube del 15-12-2026, pedida en español y sin cuenta: la primera sección del Inicio, «Mixes de canciones».
 */
class HomePageTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun seccion(texto: String) =
        HomePage.Section.fromMusicCarouselShelfRenderer(json.decodeFromString<MusicCarouselShelfRenderer>(texto))

    private val enLista by lazy {
        seccion(javaClass.getResource("/inicio/seccion_en_lista_es.json")!!.readText())
    }

    private fun tarjeta(id: String, tipo: String = "MUSIC_VIDEO_TYPE_ATV", insignias: String = "") = """
        {"musicTwoRowItemRenderer":{
          "title":{"runs":[{"text":"Titulo $id"}]},
          "subtitle":{"runs":[{"text":"Artista","navigationEndpoint":{"browseEndpoint":{"browseId":"UC1"}}}]},
          $insignias
          "thumbnailRenderer":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"https://x/$id"}]}}},
          "navigationEndpoint":{"watchEndpoint":{"videoId":"$id",
            "watchEndpointMusicSupportedConfigs":{"watchEndpointMusicConfig":{"musicVideoType":"$tipo"}}}}}}
    """

    private fun conTarjetas(titulo: String, vararg tarjetas: String) = seccion(
        """{"header":{"musicCarouselShelfBasicHeaderRenderer":{"title":{"runs":[{"text":"$titulo"}]}}},
            "itemSize":"COLLECTION_STYLE_ITEM_SIZE_MEDIUM","contents":[${tarjetas.joinToString(",")}]}"""
    )

    private val enVivo = """"subtitleBadges":[{"liveBadgeRenderer":{"label":{"runs":[{"text":"EN VIVO"}]}}}],"""
    private val explicita =
        """"subtitleBadges":[{"musicInlineBadgeRenderer":{"icon":{"iconType":"MUSIC_EXPLICIT_BADGE"}}}],"""

    @Test
    fun laSeccionEnListaYaNoSePierde() {
        assertNotNull(enLista)
        assertEquals("Mixes de canciones", enLista!!.title)
        assertEquals(
            listOf("Todo Lo Fue", "BbY WOW", "MAÑA", "Sexo Nama"),
            enLista!!.items.map { it.title },
        )
        assertFalse(enLista!!.esEstacionEnVivo)
    }

    @Test
    fun cadaCancionDeLaListaTraeSusArtistasYSuAlbum() {
        val canciones = enLista!!.items.map { it as SongItem }.associateBy { it.title }
        assertEquals(listOf("Lenin Ramirez"), canciones.getValue("Todo Lo Fue").artists.map { it.name })
        assertEquals("Reinicio", canciones.getValue("Todo Lo Fue").album?.name)
        assertEquals(listOf("KAROL G", "Judeline", "rusowsky"), canciones.getValue("BbY WOW").artists.map { it.name })
        assertEquals(listOf("Anuel AA", "De La Rose"), canciones.getValue("Sexo Nama").artists.map { it.name })
        assertTrue(canciones.values.all { it.id.length == 11 && it.thumbnail.startsWith("https://") })
        assertTrue(canciones.values.none { it.isVideoSong })
    }

    @Test
    fun unArtistaSinEnlaceNoSeCambiaPorLasReproducciones() {
        val manana = enLista!!.items.first { it.title == "MAÑA" } as SongItem
        assertEquals(listOf("Clave Especial"), manana.artists.map { it.name })
        assertNull(manana.artists.single().id)
        assertEquals("MAÑA", manana.album?.name)
    }

    @Test
    fun lasEstacionesEnVivoSeReconocenEnCualquierIdioma() {
        val estaciones = conTarjetas(
            "Para escuchar juntos",
            tarjeta("v1", "MUSIC_VIDEO_TYPE_UGC", enVivo),
            tarjeta("v2", "MUSIC_VIDEO_TYPE_UGC", enVivo),
        )
        assertTrue(estaciones!!.esEstacionEnVivo)
    }

    @Test
    fun unaTransmisionSueltaNoTumbaLaSeccionYLaInsigniaDeExplicitoNoEsEnVivo() {
        assertFalse(conTarjetas("Para ti", tarjeta("v1", insignias = enVivo), tarjeta("c1"))!!.esEstacionEnVivo)
        assertFalse(conTarjetas("Para ti", tarjeta("c1", insignias = explicita))!!.esEstacionEnVivo)
    }

    @Test
    fun losVideosDelInicioSeReconocenComoVideos() {
        val mezcla = conTarjetas("Para ti", tarjeta("c1"), tarjeta("v1", "MUSIC_VIDEO_TYPE_OMV"))!!
        assertEquals(listOf(false, true), mezcla.items.map { (it as SongItem).isVideoSong })
    }

    @Test
    fun losEpisodiosDePodcastNoEntranAlInicio() {
        val mezcla = conTarjetas("Para ti", tarjeta("p1", "MUSIC_VIDEO_TYPE_PODCAST_EPISODE"), tarjeta("c1"))!!
        assertEquals(listOf("c1"), mezcla.items.map { it.id })
        assertNull(conTarjetas("Episodios", tarjeta("p1", "MUSIC_VIDEO_TYPE_PODCAST_EPISODE")))
        assertTrue(mezcla.items.none { it is PlaylistItem })
    }
}
