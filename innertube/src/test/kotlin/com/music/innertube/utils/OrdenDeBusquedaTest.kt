package com.music.innertube.utils

import com.music.innertube.models.Artist
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.MusicResponsiveListItemRenderer
import com.music.innertube.models.Run
import com.music.innertube.models.Runs
import com.music.innertube.models.SongItem
import com.music.innertube.models.Thumbnail
import com.music.innertube.models.ThumbnailRenderer
import com.music.innertube.models.Thumbnails
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.music.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_UGC
import com.music.innertube.models.response.GetSearchSuggestionsResponse
import com.music.innertube.pages.SearchSummary
import com.music.innertube.pages.SearchSummaryPage
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2.2.0 · Pruebas unitarias del blindaje de búsqueda (13-12):
 * 1. Lectura de sugerencias cuando YouTube Music inserta bloques desconocidos en $.contents[0]
 *    o sugerencias de historial (historySuggestionRenderer).
 * 2. Fusión híbrida catálogo + sesión y prioridad de canción de estudio sobre videos, covers y
 *    canciones en vivo en Top result y Canciones.
 * 3. Tarjeta de artista en Top result sin comerse el artista ni repetir la duración («3:27 • 3:27»).
 */
class OrdenDeBusquedaTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private fun song(
        id: String,
        title: String,
        artists: List<String>,
        videoType: String = MUSIC_VIDEO_TYPE_ATV,
        addToken: String? = null,
    ) = SongItem(
        id = id,
        title = title,
        artists = artists.map { Artist(name = it, id = "UC_$it") },
        duration = 270,
        musicVideoType = videoType,
        thumbnail = "https://img/$id.jpg",
        libraryAddToken = addToken,
    )

    @Test
    fun sugerenciasConBloqueExtraEnContentsCeroNoExplotan() {
        val payload = """
            {
              "contents": [
                {
                  "messageRenderer": { "text": { "runs": [{ "text": "Aviso experimental" }] } }
                },
                {
                  "searchSuggestionsSectionRenderer": {
                    "contents": [
                      {
                        "historySuggestionRenderer": {
                          "suggestion": { "runs": [{ "text": "duerme conmigo" }] }
                        }
                      },
                      {
                        "searchSuggestionRenderer": {
                          "suggestion": { "runs": [{ "text": "duerme " }, { "text": "conmigo esta noche" }] }
                        }
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val resp = json.decodeFromString<GetSearchSuggestionsResponse>(payload)
        val sections = resp.contents.orEmpty().mapNotNull { it.searchSuggestionsSectionRenderer }
        assertEquals(1, sections.size)
        val queries = sections.flatMap { it.contents.orEmpty() }.mapNotNull { c ->
            (c.searchSuggestionRenderer ?: c.historySuggestionRenderer)
                ?.suggestion?.runs?.joinToString("") { it.text }
        }
        assertEquals(listOf("duerme conmigo", "duerme conmigo esta noche"), queries)
    }

    @Test
    fun duermeConmigoPriorizaEstudioSobreSesionSesgadaYVideosEnVivo() {
        val sesionSesgada = SearchSummaryPage(
            summaries = listOf(
                SearchSummary(
                    title = "Top result",
                    items = listOf(
                        song("mFvH6iBI5nQ", "Otro Sol De La Noche", listOf("Farid Ortiz", "Emilio Oviedo")),
                        song("LtJFI6nnCis", "Duerme Conmigo Esta Noche - Luisa Barros #envivo", listOf("Luisa Barros"), MUSIC_VIDEO_TYPE_UGC),
                        song("PSTuwZ70qQo", "Duerme conmigo esta noche", listOf("Rafa Perez"), MUSIC_VIDEO_TYPE_OMV),
                    ),
                ),
                SearchSummary(
                    title = "Songs",
                    items = listOf(
                        song("fav1", "Siempre Seras Mi Novia", listOf("Diomedes Díaz", "Franco Arguelles")),
                        song("fav2", "Romantico", listOf("Diomedes Díaz", "Juancho Rois")),
                        song("fav3", "No Tengo La Culpa", listOf("Diomedes Díaz", "Ivan Zuleta")),
                    ),
                ),
            ),
        )

        val catalogoLimpio = SearchSummaryPage(
            summaries = listOf(
                SearchSummary(
                    title = "Top result",
                    items = listOf(
                        song("ZP1pOPhGis4", "Duerme Conmigo Ésta Noche", listOf("Ivan Zuleta", "Diomedes Díaz"), MUSIC_VIDEO_TYPE_OMV),
                        song("LtJFI6nnCis", "Duerme Conmigo Esta Noche - Luisa Barros #envivo", listOf("Luisa Barros"), MUSIC_VIDEO_TYPE_UGC),
                    ),
                ),
                SearchSummary(
                    title = "Songs",
                    items = listOf(
                        song("asmr1", "Duerme Conmigo", listOf("Asmr with Sasha"), MUSIC_VIDEO_TYPE_ATV),
                        song("64hMHSANnd4", "Duerme Conmigo Ésta Noche", listOf("Diomedes Díaz", "Ivan Zuleta"), MUSIC_VIDEO_TYPE_ATV),
                        song("r-qf8UKAFuQ", "Duerme Conmigo Esta Noche (Live)", listOf("La Banda del 5"), MUSIC_VIDEO_TYPE_ATV),
                        song("EhARpJuYyZs", "Duerme Conmigo Esta Noche", listOf("Jose Alfonso 'Chiche' Maestre"), MUSIC_VIDEO_TYPE_ATV),
                    ),
                ),
            ),
        )

        // Tanto con el nombre completo como escribiendo solo «duerme conmigo» (sin «esta noche»),
        // debe ganar la versión de estudio de la obra elegida en el Top result de YouTube (Diomedes Díaz),
        // nunca un audio homónimo desconocido ni un video en vivo, y Songs no debe incluir videos:
        for (consulta in listOf("duerme conmigo esta noche", "duerme conmigo")) {
            val resultado = OrdenDeBusqueda.ordenarResumen(consulta, catalogoLimpio, sesionSesgada)
            val top = resultado.summaries.first()
            val primeroTop = top.items.first() as SongItem
            assertEquals("Top result debe ser la canción de estudio de Diomedes para '$consulta'", "64hMHSANnd4", primeroTop.id)
            assertFalse(primeroTop.isVideoSong)

            val songs = resultado.summaries.first { it.title == "Songs" }
            val primeroSongs = songs.items.first() as SongItem
            assertEquals("64hMHSANnd4", primeroSongs.id)
            assertTrue("Songs solo debe tener pistas de audio", songs.items.all { it is SongItem && !it.isVideoSong })
        }
    }

    @Test
    fun noTuveAQuienDecirleAmorPoneEstudioDeGrupoNichePrimero() {
        val catalogo = SearchSummaryPage(
            summaries = listOf(
                SearchSummary(
                    title = "Top result",
                    items = listOf(
                        song("XiKLflkAVhI", "No Tuve A Quien Decirle Amor", listOf("Grupo Niche"), MUSIC_VIDEO_TYPE_OMV),
                    ),
                ),
                SearchSummary(
                    title = "Songs",
                    items = listOf(
                        song("WS-NcAPZSAY", "Quien Entiende Este Amor", listOf("Galy Galiano"), MUSIC_VIDEO_TYPE_ATV),
                        song("H3qwyYVoko4", "No Tuve A Quien Decirle Amor", listOf("Grupo Niche"), MUSIC_VIDEO_TYPE_ATV),
                    ),
                ),
            ),
        )

        val ordenado = OrdenDeBusqueda.ordenarResumen("no tuve a quien decirle amor", catalogo, null)
        val topPrimero = ordenado.summaries.first().items.first() as SongItem
        assertEquals("H3qwyYVoko4", topPrimero.id)
        assertFalse(topPrimero.isVideoSong)
    }

    @Test
    fun busquedaDeArtistaRespetaAlArtistaEnTopResult() {
        val badBunny = ArtistItem(
            id = "UCiY3z8HAGD6BlSNKVn2kSvQ",
            title = "Bad Bunny",
            thumbnail = "https://img/bb.jpg",
            shuffleEndpoint = null,
            radioEndpoint = null,
        )
        val catalogo = SearchSummaryPage(
            summaries = listOf(
                SearchSummary(
                    title = "Top result",
                    items = listOf(
                        badBunny,
                        song("yonaguni", "Yonaguni", listOf("Bad Bunny")),
                    ),
                ),
            ),
        )

        val ordenado = OrdenDeBusqueda.ordenarResumen("bad bunny", catalogo, null)
        assertTrue(ordenado.summaries.first().items.first() is ArtistItem)
        assertEquals("Bad Bunny", ordenado.summaries.first().items.first().title)
    }

    @Test
    fun siElUsuarioPideEnVivoNoSePenalizaLaVersionEnVivo() {
        val enVivo = song("live1", "Duerme Conmigo Esta Noche (En Vivo)", listOf("Diomedes Díaz"), MUSIC_VIDEO_TYPE_ATV)
        val estudio = song("studio1", "Duerme Conmigo Esta Noche", listOf("Diomedes Díaz"), MUSIC_VIDEO_TYPE_ATV)
        assertFalse(OrdenDeBusqueda.esEnVivoOCover(enVivo, OrdenDeBusqueda.normalizar("duerme conmigo en vivo")))
        val lista = OrdenDeBusqueda.ordenarCanciones("duerme conmigo esta noche en vivo", listOf(estudio, enVivo))
        assertEquals("live1", lista.first().id)
    }

    @Test
    fun tarjetaDeArtistaNoRepiteDuracionYUsaArtistaDueno() {
        val renderer = MusicResponsiveListItemRenderer(
            badges = null,
            fixedColumns = null,
            flexColumns = listOf(
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        text = Runs(listOf(Run(text = "Yonaguni", navigationEndpoint = null)))
                    )
                ),
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        text = Runs(
                            listOf(
                                Run(text = "Canción", navigationEndpoint = null),
                                Run(text = " • ", navigationEndpoint = null),
                                Run(text = "3:27", navigationEndpoint = null),
                            )
                        )
                    )
                ),
                MusicResponsiveListItemRenderer.FlexColumn(
                    MusicResponsiveListItemRenderer.FlexColumn.MusicResponsiveListItemFlexColumnRenderer(
                        text = Runs(listOf(Run(text = "1410 M reproducciones", navigationEndpoint = null)))
                    )
                ),
            ),
            thumbnail = ThumbnailRenderer(
                musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                    thumbnail = Thumbnails(listOf(Thumbnail(url = "https://img/y.jpg", width = 100, height = 100))),
                    thumbnailCrop = null,
                    thumbnailScale = null,
                ),
                musicAnimatedThumbnailRenderer = null,
                croppedSquareThumbnailRenderer = null,
            ),
            menu = null,
            playlistItemData = MusicResponsiveListItemRenderer.PlaylistItemData(
                playlistSetVideoId = null,
                videoId = "vid_yonaguni",
            ),
            overlay = null,
            navigationEndpoint = null,
        )

        val item = SearchSummaryPage.fromMusicResponsiveListItemRenderer(
            renderer,
            fallbackArtists = listOf(Artist(name = "Bad Bunny", id = "UCiY3z8HAGD6BlSNKVn2kSvQ")),
        ) as? SongItem

        assertNotNull(item)
        assertEquals("Bad Bunny", item!!.artists.single().name)
        assertEquals(207, item.duration)
    }
}
