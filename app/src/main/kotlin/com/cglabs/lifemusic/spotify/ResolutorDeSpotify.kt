package com.cglabs.lifemusic.spotify

import com.cglabs.lifemusic.spotify.models.SpotifyTrack
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 2.3.0 · Encuentra en YouTube Music la canción que corresponde a una de Spotify, para poder tocarla.
 *
 * Basado en `SpotifyPlaybackResolver` de Echo Music (GPL-3.0). Busca «artista título», luego «título artista»
 * y por último solo el título, y se queda con el candidato que mejor puntúa en título, artista y duración
 * ([SpotifyMapper.matchScore]). Guarda lo encontrado para no buscar dos veces la misma canción.
 */
@Singleton
class ResolutorDeSpotify @Inject constructor() {
    private val guardadas =
        object : LinkedHashMap<String, SongItem>(256, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SongItem>?): Boolean =
                size > MAXIMO_GUARDADAS
        }
    private val aLaVez = Semaphore(6)

    /** El puntaje de [SpotifyMapper] usa memorias internas que no aguantan hilos a la vez. */
    private val puntaje = Mutex()

    fun guardada(cancionId: String): SongItem? = synchronized(guardadas) { guardadas[cancionId] }

    suspend fun resolver(cancion: SpotifyTrack): SongItem? {
        guardada(cancion.id)?.let { return it }
        return try {
            aLaVez.withPermit {
                guardada(cancion.id)?.let { return@withPermit it }
                val hallada = buscar(cancion)
                if (hallada != null && cancion.id.isNotBlank()) {
                    synchronized(guardadas) { guardadas[cancion.id] = hallada }
                }
                hallada
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("ResolutorDeSpotify").w(e, "No se pudo resolver: %s", cancion.name)
            null
        }
    }

    /** Resuelve varias a la vez. Devuelve id de Spotify → canción de YouTube Music (las que se encontraron). */
    suspend fun resolverVarias(canciones: List<SpotifyTrack>): Map<String, SongItem> = coroutineScope {
        val resultado = ConcurrentHashMap<String, SongItem>()
        canciones.distinctBy { it.id }
            .map { cancion -> async { resolver(cancion)?.let { resultado[cancion.id] = it } } }
            .awaitAll()
        resultado
    }

    private suspend fun buscar(cancion: SpotifyTrack): SongItem? {
        val artistas = cancion.artists.joinToString(" ") { it.name }.trim()
        val primerArtista = cancion.artists.firstOrNull()?.name.orEmpty().trim()
        val busquedas = buildList {
            add(SpotifyMapper.buildSearchQuery(cancion).trim())
            add("${cancion.name} $primerArtista".trim())
            add(cancion.name.trim())
        }.filter { it.isNotBlank() }.distinct()

        var mejor: SongItem? = null
        var mejorPuntaje = 0.0
        for (busqueda in busquedas) {
            val candidatas = YouTube.search(busqueda, YouTube.SearchFilter.FILTER_SONG)
                .getOrNull()
                ?.items
                ?.filterIsInstance<SongItem>()
                ?.distinctBy { it.id }
                .orEmpty()
            for (candidata in candidatas) {
                val nota = puntaje.withLock {
                    SpotifyMapper.matchScore(
                        spotifyTitle = cancion.name,
                        spotifyArtist = artistas,
                        spotifyDurationMs = cancion.durationMs,
                        candidateTitle = candidata.title,
                        candidateArtist = candidata.artists.joinToString(" ") { it.name },
                        candidateDurationSec = candidata.duration,
                    )
                }
                if (nota > mejorPuntaje) {
                    mejorPuntaje = nota
                    mejor = candidata
                }
                if (mejorPuntaje >= SEGURA) return mejor
            }
            if (mejorPuntaje >= BUENA) return mejor
        }
        return if (mejorPuntaje >= ACEPTABLE) mejor else null
    }

    private companion object {
        const val MAXIMO_GUARDADAS = 1000
        const val SEGURA = 0.85
        const val BUENA = 0.55
        const val ACEPTABLE = 0.35
    }
}
