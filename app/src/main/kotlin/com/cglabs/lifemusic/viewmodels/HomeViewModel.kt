

package com.cglabs.lifemusic.viewmodels

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.BrowseEndpoint
import com.music.innertube.models.YTItem
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterVideoSongs
import com.music.innertube.models.filterYoutubeShorts
import com.music.innertube.pages.ExplorePage
import com.music.innertube.pages.HomePage
import com.music.innertube.utils.completed
import com.cglabs.lifemusic.constants.AccountNameKey
import com.cglabs.lifemusic.constants.HideExplicitKey
import com.cglabs.lifemusic.constants.HideVideoSongsKey
import com.cglabs.lifemusic.constants.HideYoutubeShortsKey
import com.cglabs.lifemusic.constants.InnerTubeCookieKey
import com.cglabs.lifemusic.constants.NoVaConmigoAlbumesKey
import com.cglabs.lifemusic.constants.NoVaConmigoArtistasKey
import com.cglabs.lifemusic.constants.NoVaConmigoCancionesKey
import com.cglabs.lifemusic.contenido.CarruselDeInicio
import com.cglabs.lifemusic.contenido.NoVaConmigo
import com.cglabs.lifemusic.contenido.SeccionesDeInicio
import com.cglabs.lifemusic.contenido.VariedadDeInicio
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.cglabs.lifemusic.constants.QuickPicks
import com.cglabs.lifemusic.constants.QuickPicksKey
import com.cglabs.lifemusic.db.MusicDatabase
import com.cglabs.lifemusic.db.entities.Album
import com.cglabs.lifemusic.db.entities.LocalItem
import com.cglabs.lifemusic.db.entities.Song
import com.cglabs.lifemusic.db.entities.SpeedDialItem
import com.cglabs.lifemusic.extensions.filterVideoSongs
import com.cglabs.lifemusic.extensions.toEnum
import com.cglabs.lifemusic.models.SimilarRecommendation
import com.cglabs.lifemusic.utils.SyncUtils
import com.cglabs.lifemusic.utils.dataStore
import com.cglabs.lifemusic.utils.get
import com.cglabs.lifemusic.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random

data class DailyDiscoverItem(
    val seed: Song,
    val recommendation: YTItem,
    val relatedEndpoint: BrowseEndpoint?
)

data class CommunityPlaylistItem(
    val playlist: PlaylistItem,
    val songs: List<SongItem>
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val database: MusicDatabase,
    val syncUtils: SyncUtils,
) : ViewModel() {
    val isRefreshing = MutableStateFlow(false)
    val isLoading = MutableStateFlow(false)
    val isRandomizing = MutableStateFlow(false)

    private val quickPicksEnum = context.dataStore.data.map {
        (try { it[QuickPicksKey] } catch(e: Exception) { null }).toEnum(QuickPicks.QUICK_PICKS)
    }.distinctUntilChanged()

    private data class FiltrosDelCarrusel(
        val apartadas: NoVaConmigo.Lista,
        val ocultarExplicitas: Boolean,
        val ocultarVideos: Boolean,
    )
    private val filtrosDelCarrusel =
        context.dataStore.data.map { p ->
            FiltrosDelCarrusel(
                apartadas = NoVaConmigo.Lista(
                    canciones = p[NoVaConmigoCancionesKey].orEmpty(),
                    artistas = p[NoVaConmigoArtistasKey].orEmpty(),
                    albumes = p[NoVaConmigoAlbumesKey].orEmpty(),
                ),
                ocultarExplicitas = p[HideExplicitKey] ?: false,
                ocultarVideos = p[HideVideoSongsKey] ?: false,
            )
        }.distinctUntilChanged()

    /** 15-12 · «Esto no va conmigo» vale para todo el Inicio y se nota al momento, sin refrescar. */
    private val apartadas = filtrosDelCarrusel.map { it.apartadas }.distinctUntilChanged()

    private fun <T : Any> StateFlow<T?>.sinLoApartado(quitar: (T, NoVaConmigo.Lista) -> T): StateFlow<T?> =
        combine(this, apartadas) { valor, lista ->
            if (valor == null || lista.estaVacia()) valor else quitar(valor, lista)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val quickPicks = MutableStateFlow<List<Song>?>(null)
    private val _dailyDiscover = MutableStateFlow<List<DailyDiscoverItem>?>(null)
    val dailyDiscover = _dailyDiscover.sinLoApartado { descubre, lista ->
        descubre.filter { lista.cabe(it.recommendation) && lista.cabe(it.seed) }
    }
    private val _forgottenFavorites = MutableStateFlow<List<Song>?>(null)
    val forgottenFavorites = _forgottenFavorites.sinLoApartado { canciones, lista -> canciones.filter { lista.cabe(it) } }
    private val _keepListening = MutableStateFlow<List<LocalItem>?>(null)
    val keepListening = _keepListening.sinLoApartado { items, lista -> items.filter { lista.cabe(it) } }
    private val _similarRecommendations = MutableStateFlow<List<SimilarRecommendation>?>(null)
    val similarRecommendations = _similarRecommendations.sinLoApartado(SeccionesDeInicio::parecidosSinLoApartado)
    val accountPlaylists = MutableStateFlow<List<PlaylistItem>?>(null)
    private val _homePage = MutableStateFlow<HomePage?>(null)
    val homePage = _homePage.sinLoApartado { pagina, lista ->
        pagina.copy(sections = SeccionesDeInicio.sinLoApartado(pagina.sections, lista))
    }
    val explorePage = MutableStateFlow<ExplorePage?>(null)
    private val _communityPlaylists = MutableStateFlow<List<CommunityPlaylistItem>?>(null)
    val communityPlaylists = _communityPlaylists.sinLoApartado { listas, lista ->
        listas.mapNotNull { item ->
            item.songs.filter { lista.cabe(it) }.takeIf { it.isNotEmpty() }?.let { item.copy(songs = it) }
        }
    }
    val selectedChip = MutableStateFlow<HomePage.Chip?>(null)
    private val previousHomePage = MutableStateFlow<HomePage?>(null)

    // 15-12 · El carrusel de arriba del Inicio, portado de Echo (HomeViewModel.kt:128-191 de Echo). Ver
    // contenido/CarruselDeInicio.kt y docs/investigacion/2026-12-15-recomendaciones-echo.md, punto 1.
    private val carruselCuenta = MutableStateFlow<List<SongItem>>(emptyList())
    private val mutexDeLaCuenta = Mutex()
    private val carruselRadio = MutableStateFlow<List<SongItem>>(emptyList())
    /** Cambia al deslizar para refrescar: la biblioteca sale en otro orden. */
    private val semillaDelCarrusel = MutableStateFlow(Random.nextInt())
    private val carruselBiblioteca =
        combine(database.carouselLibrarySongs(), carruselCuenta, semillaDelCarrusel) { local, cuenta, semilla ->
            local.map(CarruselDeInicio::comoTarjeta).shuffled(Random(semilla)) to cuenta.shuffled(Random(semilla))
        }
    private val carruselRecomendaciones =
        combine(carruselRadio, _similarRecommendations, _dailyDiscover, _homePage) { radio, parecido, descubre, inicio ->
            (radio +
                parecido.orEmpty().flatMap { it.items }.filterIsInstance<SongItem>() +
                descubre.orEmpty().mapNotNull { it.recommendation as? SongItem } +
                inicio?.sections.orEmpty().flatMap { it.items }.filterIsInstance<SongItem>())
                .distinctBy { it.id }
        }

    val heroSongs: StateFlow<List<SongItem>> =
        combine(
            database.recentlyPlayedSongs(),
            carruselBiblioteca,
            carruselRecomendaciones,
            filtrosDelCarrusel,
        ) { recientes, biblioteca, recomendaciones, filtros ->
            CarruselDeInicio.elegir(
                recientes = recientes.map(CarruselDeInicio::comoTarjeta),
                biblioteca = biblioteca.first,
                cuenta = biblioteca.second,
                recomendaciones = recomendaciones,
                apartadas = filtros.apartadas,
                ocultarExplicitas = filtros.ocultarExplicitas,
                ocultarVideos = filtros.ocultarVideos,
            )
        }
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiRecommendedPlaylist = database.playlistsByNameAsc()
        .map { playlists -> playlists.find { it.playlist.name == "Recommended by AI" } }
        .flatMapLatest { playlist -> 
            if (playlist != null && playlist.songCount > 0) {
                database.playlistSongs(playlist.playlist.id).map { playlistSongs -> 
                    playlist to playlistSongs.map { it.song }
                }
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val speedDialItems: StateFlow<List<YTItem>> =
        combine(
            database.speedDialDao.getAll(),
            _keepListening,
            quickPicks,
            apartadas,
        ) { pinned, keepListening, quick, apartadas ->
            // 15-12 · Una conocida y una relacionada por turnos, para que el primer cuadro no sea siempre de las mismas.
            VariedadDeInicio.speedDial(
                fijadas = pinned.map { it.toYTItem() },
                conocidas = keepListening.orEmpty().filter { apartadas.cabe(it) }.mapNotNull { item ->
                    when (item) {
                        is Song -> CarruselDeInicio.comoTarjeta(item)
                        is Album -> AlbumItem(
                            browseId = item.id,
                            playlistId = item.album.playlistId ?: "",
                            title = item.title,
                            artists = item.artists.map { Artist(name = it.name, id = it.id) },
                            year = item.album.year,
                            thumbnail = item.thumbnailUrl ?: ""
                        )
                        else -> null
                    }
                },
                relacionadas = quick.orEmpty().filter { apartadas.cabe(it) }.map(CarruselDeInicio::comoTarjeta),
            )
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /** Lo que el botón aleatorio ya dio desde que se abrió la app. */
    private val yaSalieron = mutableSetOf<String>()

    /**
     * 15-12 · El botón aleatorio: casi siempre algo nuevo y a veces algo de la biblioteca, nunca lo que ya se ve en el
     * Speed dial ni lo que sonó hace poco. Antes sorteaba casi solo entre lo mismo del Speed dial.
     */
    suspend fun getRandomItem(): SongItem? {
        try {
            isRandomizing.value = true

            kotlinx.coroutines.delay(1000)

            return withContext(Dispatchers.IO) {
                val filtros = filtrosDelCarrusel.first()
                fun permitidas(canciones: List<SongItem>) = CarruselDeInicio.permitidas(
                    canciones, filtros.apartadas, filtros.ocultarExplicitas, filtros.ocultarVideos,
                )
                val recientes = database.recentlyPlayedSongs().first().map { it.id }
                val deLaBiblioteca = database.carouselLibrarySongs().first()
                    .filterNot { it.song.isLocal }.map(CarruselDeInicio::comoTarjeta)
                val propias = (deLaBiblioteca + carruselCuenta.value).distinctBy { it.id }
                val idsPropias = propias.mapTo(HashSet()) { it.id }

                VariedadDeInicio.aleatoria(
                    nuevas = permitidas(carruselRecomendaciones.first().filterNot { it.id in idsPropias }),
                    biblioteca = permitidas(propias),
                    fuera = speedDialItems.value.mapTo(HashSet()) { it.id } + recientes,
                    yaSalieron = yaSalieron,
                    respaldo = permitidas(
                        quickPicks.value.orEmpty().filterNot { it.song.isLocal }.map(CarruselDeInicio::comoTarjeta)
                    ),
                )?.also { elegida ->
                    // Si ya había salido es porque se acabaron: se empieza la cuenta de nuevo.
                    if (!yaSalieron.add(elegida.id)) {
                        yaSalieron.clear()
                        yaSalieron.add(elegida.id)
                    }
                }
            }
        } finally {
            isRandomizing.value = false
        }
    }

    val accountName = MutableStateFlow("Guest")
    val accountImageUrl = MutableStateFlow<String?>(null)

    fun togglePin(item: YTItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val speedDialItem = SpeedDialItem.fromYTItem(item)
            val isPinned = database.speedDialDao.isPinned(speedDialItem.id).first()
            if (isPinned) {
                database.speedDialDao.delete(speedDialItem.id)
            } else {
                database.speedDialDao.insert(speedDialItem)
            }
        }
    }
    
    private var lastProcessedCookie: String? = null
    
    private var isProcessingAccountData = false

    private suspend fun getDailyDiscover() {
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val likedSongs = database.likedSongsByCreateDateAsc().first()
        if (likedSongs.isEmpty()) return

        val seeds = likedSongs.shuffled().distinctBy { it.id }.take(5)

        
        val items = java.util.Collections.synchronizedList(mutableListOf<DailyDiscoverItem>())

        kotlinx.coroutines.coroutineScope {
            seeds.map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            val recommendations = page.songs
                                .filter { item ->
                                    if (hideVideoSongs && item.isVideoSong) return@filter false
                                    if (item.explicit) return@filter false
                                    true
                                }
                                .shuffled()

                            
                            val recommendation = recommendations.firstOrNull { rec ->
                                rec.id != seed.id
                            }

                            if (recommendation != null) {
                                items.add(
                                    DailyDiscoverItem(
                                        seed = seed,
                                        recommendation = recommendation,
                                        relatedEndpoint = endpoint
                                    )
                                )
                            }
                        }
                    }
                }
            }.forEach { it.join() }
        }

        
        _dailyDiscover.value = items.toList().distinctBy { it.recommendation.id }.shuffled()
    }

    private suspend fun getQuickPicks() {
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        when (quickPicksEnum.first()) {
            QuickPicks.QUICK_PICKS -> {
                // 15-12 · Otra semilla en cada carga; con quickPicks() siempre salían las mismas.
                val relatedSongs = database.quickPicksVariadas(semilla = Random.nextInt(1, Int.MAX_VALUE) or 1)
                    .first().filterVideoSongs(hideVideoSongs)
                val forgotten = database.forgottenFavorites().first().filterVideoSongs(hideVideoSongs).take(8)

                
                val recentSong = database.events().first().firstOrNull()?.song
                val ytSimilarSongs = mutableListOf<Song>()

                if (recentSong != null) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = recentSong.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            
                            page.songs.take(10).forEach { ytSong ->
                                database.song(ytSong.id).first()?.let { localSong ->
                                    if (!hideVideoSongs || !localSong.song.isVideo) {
                                        ytSimilarSongs.add(localSong)
                                    }
                                }
                            }
                        }
                    }
                }

                
                val combined = (relatedSongs + forgotten + ytSimilarSongs)
                    .distinctBy { it.id }
                    .shuffled()
                    .take(20)

                quickPicks.value = combined.ifEmpty { relatedSongs.shuffled().take(20) }
            }
            QuickPicks.LAST_LISTEN -> {
                val song = database.events().first().firstOrNull()?.song
                if (song != null && database.hasRelatedSongs(song.id)) {
                    quickPicks.value = database.getRelatedSongs(song.id).first().filterVideoSongs(hideVideoSongs).shuffled().take(20)
                }
            }
        }
    }

    private suspend fun getCommunityPlaylists() {
        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 4
        val artistSeeds = database.mostPlayedArtists(fromTimeStamp, limit = 10).first()
            .filter { it.artist.isYouTubeArtist }
            .shuffled().take(3)
        val songSeeds = database.mostPlayedSongs(fromTimeStamp, limit = 5).first()
            .shuffled().take(2)

        val candidatePlaylists = java.util.Collections.synchronizedList(mutableListOf<PlaylistItem>())

        kotlinx.coroutines.coroutineScope {
            artistSeeds.map { seed ->
                launch(Dispatchers.IO) {
                    YouTube.artist(seed.id).onSuccess { page ->
                        page.sections.forEach { section ->
                            section.items.filterIsInstance<PlaylistItem>().forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" &&
                                    playlist.author?.name != "YouTube" &&
                                    playlist.author?.name != "Playlist" &&
                                    playlist.author?.name != seed.artist.name &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }

            songSeeds.map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            page.playlists.forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" &&
                                    playlist.author?.name != "YouTube" &&
                                    playlist.author?.name != "Playlist" &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }
        }

        val uniqueCandidates = candidatePlaylists.distinctBy { it.id }.shuffled().take(5)

        val playlists = java.util.Collections.synchronizedList(mutableListOf<CommunityPlaylistItem>())

        kotlinx.coroutines.coroutineScope {
            uniqueCandidates.map { playlist ->
                launch(Dispatchers.IO) {
                    YouTube.playlist(playlist.id).onSuccess { page ->
                        val songs = page.songs.take(10)
                        if (songs.isNotEmpty()) {
                            
                            val songCountText = page.playlist.songCountText ?: playlist.songCountText
                            val updatedPlaylist = playlist.copy(songCountText = songCountText)
                            playlists.add(CommunityPlaylistItem(updatedPlaylist, songs))
                        }
                    }
                }
            }.forEach { it.join() }
        }

        _communityPlaylists.value = playlists.shuffled()
    }

    
    private suspend fun loadLocalDataPhase() {
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)

        getQuickPicks()

        _forgottenFavorites.value = database.forgottenFavorites().first()
            .filterVideoSongs(hideVideoSongs).shuffled().take(20)

        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 2
        val keepListeningSongs = database.mostPlayedSongs(fromTimeStamp, limit = 15, offset = 5).first()
            .filterVideoSongs(hideVideoSongs).shuffled().take(10)
        val keepListeningAlbums = database.mostPlayedAlbums(fromTimeStamp, limit = 8, offset = 2).first()
            .filter { it.album.thumbnailUrl != null }.shuffled().take(5)
        val keepListeningArtists = database.mostPlayedArtists(fromTimeStamp).first()
            .filter { it.artist.isYouTubeArtist && it.artist.thumbnailUrl != null }.shuffled().take(5)
        _keepListening.value = (keepListeningSongs + keepListeningAlbums + keepListeningArtists).shuffled()
    }

    
    private suspend fun loadSimilarRecommendations() {
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 2

        coroutineScope {
            val artistDeferreds = database.mostPlayedArtists(fromTimeStamp, limit = 15).first()
                .filter { it.artist.isYouTubeArtist }
                .shuffled().take(4)
                .map { artist ->
                    async(Dispatchers.IO) {
                        val items = mutableListOf<YTItem>()
                        YouTube.artist(artist.id).onSuccess { page ->
                            page.sections.takeLast(3).forEach { section -> items += section.items }
                        }
                        SimilarRecommendation(
                            title = artist,
                            items = items
                                .distinctBy { item -> item.id }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .shuffled()
                                .take(12)
                                .ifEmpty { return@async null }
                        )
                    }
                }

            val songDeferreds = database.mostPlayedSongs(fromTimeStamp, limit = 15).first()
                .filter { it.album != null }
                .shuffled().take(3)
                .map { song ->
                    async(Dispatchers.IO) {
                        val endpoint = YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull()?.relatedEndpoint
                            ?: return@async null
                        val page = YouTube.related(endpoint).getOrNull() ?: return@async null
                        SimilarRecommendation(
                            title = song,
                            items = (page.songs.shuffled().take(10) +
                                    page.albums.shuffled().take(5) +
                                    page.artists.shuffled().take(3) +
                                    page.playlists.shuffled().take(3))
                                .distinctBy { it.id }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .shuffled()
                                .ifEmpty { return@async null }
                        )
                    }
                }

            val albumDeferreds = database.mostPlayedAlbums(fromTimeStamp, limit = 10).first()
                .filter { it.album.thumbnailUrl != null }
                .shuffled().take(2)
                .map { album ->
                    async(Dispatchers.IO) {
                        val items = mutableListOf<YTItem>()
                        YouTube.album(album.id).onSuccess { page ->
                            page.otherVersions.let { items += it }
                        }
                        album.artists.firstOrNull()?.id?.let { artistId ->
                            YouTube.artist(artistId).onSuccess { page ->
                                page.sections.lastOrNull()?.items?.let { items += it }
                            }
                        }
                        SimilarRecommendation(
                            title = album,
                            items = items
                                .distinctBy { it.id }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .shuffled()
                                .take(10)
                                .ifEmpty { return@async null }
                        )
                    }
                }

            val results = (artistDeferreds + songDeferreds + albumDeferreds).awaitAll()
            _similarRecommendations.value = results.filterNotNull().shuffled()
        }
    }

    
    private suspend fun loadNetworkDataPhase() {
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)

        coroutineScope {
            launch(Dispatchers.IO) { getDailyDiscover() }
            launch(Dispatchers.IO) { getCommunityPlaylists() }
            launch(Dispatchers.IO) { loadSimilarRecommendations() }
            // 15-12 · La radio de tres semillas del carrusel de arriba (Echo, loadNetworkDataPhase).
            launch(Dispatchers.IO) { cargarRadioDelCarrusel() }
            launch(Dispatchers.IO) {
                YouTube.home().onSuccess { page ->
                    val principal = page.copy(sections = seccionesUtiles(page.sections))
                    // Con una píldora elegida, la página principal espera detrás; refresh() trae la de la píldora.
                    if (selectedChip.value == null) _homePage.value = principal else previousHomePage.value = principal
                }.onFailure { reportException(it) }
            }
            launch(Dispatchers.IO) {
                YouTube.explore().onSuccess { page ->
                    explorePage.value = page.copy(
                        newReleaseAlbums = page.newReleaseAlbums.filterExplicit(hideExplicit)
                    )
                }.onFailure { reportException(it) }
            }
            if (YouTube.cookie != null) {
                launch(Dispatchers.IO) { loadAccountPlaylists() }
            }
        }
    }

    private suspend fun load() {
        isLoading.value = true

        
        loadLocalDataPhase()

        
        loadNetworkDataPhase()
        
        isLoading.value = false
    }

    /** Lo que se muestra de una página de YouTube Music; ver contenido/SeccionesDeInicio.kt. */
    private suspend fun seccionesUtiles(secciones: List<HomePage.Section>): List<HomePage.Section> {
        val ajustes = context.dataStore.data.first()
        return SeccionesDeInicio.utiles(
            secciones = secciones,
            nombreDeLaCuenta = ajustes[AccountNameKey].orEmpty().ifBlank { accountName.value },
            ocultarExplicitas = ajustes[HideExplicitKey] ?: false,
            ocultarVideos = ajustes[HideVideoSongsKey] ?: false,
            ocultarShorts = ajustes[HideYoutubeShortsKey] ?: false,
        )
    }

    private val _isLoadingMore = MutableStateFlow(false)
    fun loadMoreYouTubeItems(continuation: String?) {
        if (continuation == null || _isLoadingMore.value) return

        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingMore.value = true
            val pildora = selectedChip.value
            var currentContinuation = continuation
            var hasNewItems = false

            while (currentContinuation != null && !hasNewItems) {
                val nextSections = YouTube.home(currentContinuation).getOrNull() ?: break
                // Si mientras tanto se eligió o se quitó una píldora, esta página ya no es de lo que se ve.
                if (selectedChip.value != pildora) break
                currentContinuation = nextSections.continuation

                val newSections = seccionesUtiles(nextSections.sections)

                if (newSections.isNotEmpty()) {
                    hasNewItems = true
                }

                _homePage.value = nextSections.copy(
                    chips = _homePage.value?.chips,
                    continuation = currentContinuation,
                    sections = _homePage.value?.sections.orEmpty() + newSections
                )
            }
            _isLoadingMore.value = false
        }
    }

    fun toggleChip(chip: HomePage.Chip?) {
        if (chip == null || chip == selectedChip.value && previousHomePage.value != null) {
            _homePage.value = previousHomePage.value
            previousHomePage.value = null
            selectedChip.value = null
            return
        }

        if (selectedChip.value == null) {
            previousHomePage.value = _homePage.value
        }

        viewModelScope.launch(Dispatchers.IO) {
            val pagina = paginaDeLaPildora(chip) ?: return@launch
            selectedChip.value = chip
            _homePage.value = pagina
        }
    }

    private suspend fun paginaDeLaPildora(chip: HomePage.Chip): HomePage? {
        val pagina = YouTube.home(params = chip.endpoint?.params).getOrNull() ?: return null
        return pagina.copy(chips = _homePage.value?.chips, sections = seccionesUtiles(pagina.sections))
    }

    private suspend fun loadAccountPlaylists() = mutexDeLaCuenta.withLock { traerListasDeLaCuenta() }

    /**
     * 15-12 · Como en Echo (`fetchAccountPlaylists`): además de las listas de tu cuenta, trae sus canciones (y las de
     * «Me gusta» de YouTube) para el carrusel de arriba. De a tres listas a la vez y con 15 s de tope por lista.
     */
    private suspend fun traerListasDeLaCuenta() {
        val cookie = YouTube.cookie ?: return
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
        YouTube.library("FEmusic_liked_playlists").completed().onSuccess {
            if (YouTube.cookie != cookie) return@onSuccess
            accountPlaylists.value = it.items.filterIsInstance<PlaylistItem>()
                .filterNot { it.id == "SE" }
                .filterYoutubeShorts(hideYoutubeShorts)
        }.onFailure {
            reportException(it)
        }

        if (YouTube.cookie != cookie) return
        val listas = accountPlaylists.value.orEmpty()
        val semaforo = Semaphore(3)
        val canciones = coroutineScope {
            val meGusta = async {
                val encontradas = withTimeoutOrNull(15000) {
                    YouTube.library("FEmusic_liked_videos").completed().getOrNull()
                        ?.items.orEmpty().filterIsInstance<SongItem>()
                }.orEmpty()
                sumarCancionesDeLaCuenta(cookie, encontradas)
                encontradas
            }
            val deLasListas = (listOf("LM") + listas.map { it.id })
                .distinct()
                .filterNot { it == "SE" || (hideYoutubeShorts && it.startsWith("SS")) }
                .map { id ->
                    async {
                        semaforo.withPermit {
                            var primeras = emptyList<SongItem>()
                            withTimeoutOrNull(15000) {
                                val pagina = YouTube.playlist(id)
                                primeras = pagina.getOrNull()?.songs.orEmpty()
                                sumarCancionesDeLaCuenta(cookie, primeras)
                                val todas = pagina.completed().getOrNull()?.songs ?: primeras
                                sumarCancionesDeLaCuenta(cookie, todas)
                                todas
                            } ?: primeras
                        }
                    }
                }
                .awaitAll()
            meGusta.await() + deLasListas.flatten()
        }
        if (YouTube.cookie == cookie) {
            carruselCuenta.update { actual -> (actual + canciones).distinctBy { it.id } }
            if (carruselRadio.value.isEmpty() && canciones.isNotEmpty()) cargarRadioDelCarrusel()
        }
    }

    private fun sumarCancionesDeLaCuenta(cookie: String, canciones: List<SongItem>) {
        if (YouTube.cookie == cookie) {
            carruselCuenta.update { actual -> (actual + canciones).distinctBy { it.id } }
        }
    }

    /**
     * 15-12 · Como en Echo (`loadCarouselRadioSongs`): toma tres semillas (lo último que sonó y lo último que guardaste)
     * y les pide a YouTube su radio y sus relacionadas. Eso es lo «nuevo» del carrusel.
     */
    private suspend fun cargarRadioDelCarrusel() {
        val filtros = filtrosDelCarrusel.first()
        val semillas = CarruselDeInicio.elegir(
            recientes = database.recentlyPlayedSongs().first()
                .filterNot { it.song.isLocal }.map(CarruselDeInicio::comoTarjeta),
            biblioteca = database.carouselLibrarySongs().first()
                .filterNot { it.song.isLocal }.map(CarruselDeInicio::comoTarjeta),
            cuenta = carruselCuenta.value,
            recomendaciones = emptyList(),
            apartadas = filtros.apartadas,
            ocultarExplicitas = filtros.ocultarExplicitas,
            ocultarVideos = filtros.ocultarVideos,
            limite = 3,
        )
        carruselRadio.value = coroutineScope {
            semillas.map { semilla ->
                async {
                    withTimeoutOrNull(15000) {
                        val siguiente = YouTube.next(WatchEndpoint(videoId = semilla.id)).getOrNull()
                        val relacionadas = siguiente?.relatedEndpoint?.let { YouTube.related(it).getOrNull()?.songs }
                        (relacionadas.orEmpty() + siguiente?.items.orEmpty()).filterNot { it.id == semilla.id }
                    }.orEmpty()
                }
            }.awaitAll().flatten().distinctBy { it.id }
        }
    }

    fun refresh() {
        if (isRefreshing.value) return
        // 15-12 · Como en Echo: al refrescar, la biblioteca del carrusel sale en otro orden.
        semillaDelCarrusel.value = Random.nextInt()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                isRefreshing.value = true
                // 15-12 · Como en Echo: con una píldora elegida, se refresca también su página.
                val pildora = selectedChip.value
                load()
                if (pildora != null) {
                    val pagina = paginaDeLaPildora(pildora)
                    if (pagina != null && selectedChip.value == pildora) _homePage.value = pagina
                }
            } finally {
                isRefreshing.value = false
            }
        }
        
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.tryAutoSync()
        }
    }

    init {

        
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { (try { it[InnerTubeCookieKey] } catch(e: Exception) { null }) }
                .distinctUntilChanged()
                .first()

            load()
        }

        
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.tryAutoSync()
        }

        
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { (try { it[InnerTubeCookieKey] } catch(e: Exception) { null }) }
                .collect { cookie ->
                    
                    if (isProcessingAccountData) return@collect

                    
                    lastProcessedCookie = cookie
                    isProcessingAccountData = true

                    try {
                        if (cookie != null && cookie.isNotEmpty()) {

                            
                            YouTube.cookie = cookie

                            
                            YouTube.accountInfo().onSuccess { info ->
                                accountName.value = info.name
                                accountImageUrl.value = info.thumbnailUrl
                            }.onFailure {
                                reportException(it)
                            }
                        } else {
                            accountName.value = "Guest"
                            accountImageUrl.value = null
                            accountPlaylists.value = null
                            carruselCuenta.value = emptyList()
                        }
                    } finally {
                        isProcessingAccountData = false
                    }
                }
        }

        
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { (try { it[HideYoutubeShortsKey] } catch(e: Exception) { null }) ?: false }
                .distinctUntilChanged()
                .collect {
                    if (YouTube.cookie != null && accountPlaylists.value != null) {
                        loadAccountPlaylists()
                    }
                }
        }
    }
}
