package com.cglabs.lifemusic.playback.queues

import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.pages.NextResult
import kotlinx.coroutines.CancellationException

/** 15-12 · No deja pasar dos veces la misma canción en una radio. Portado de Echo (`RadioQueuePageFilter`). */
internal class FiltroDeRadio {
    private val vistas = mutableSetOf<String>()

    fun reiniciar() = vistas.clear()

    fun filtrar(canciones: List<SongItem>): List<SongItem> = canciones.filter { vistas.add(it.id) }
}

/**
 * 15-12 · Las páginas de una cola de YouTube, portado de Echo (`YouTubeQueue`). En una radio no repite canciones, no
 * vuelve a pedir la misma página y, si una página llega sin nada nuevo, sigue con la otra (hasta cinco). En una lista
 * normal no quita nada: si la persona la puso dos veces, suena dos veces.
 *
 * [pedir] existe para poder probarlo sin internet.
 */
internal class PaginasDeRadio(
    private var endpoint: WatchEndpoint,
    private val pedir: suspend (WatchEndpoint, String?) -> NextResult = { e, c -> YouTube.next(e, c).getOrThrow() },
) {
    class Primera(val titulo: String?, val canciones: List<SongItem>, val indice: Int)

    val esRadio = endpoint.playlistId?.startsWith("RD") != false
    private val filtro = FiltroDeRadio()
    private var continuacion: String? = null

    fun hayMas(): Boolean = continuacion != null

    suspend fun primera(): Primera {
        continuacion = null
        filtro.reiniciar()
        var falla: Exception? = null
        for (intento in 0..REINTENTOS) {
            try {
                val pagina = pedir(endpoint, null)
                endpoint = pagina.endpoint
                continuacion = pagina.continuation
                val elegida = pagina.items.getOrNull(pagina.currentIndex ?: 0)?.id
                val canciones = sinRepetir(pagina.items)
                return Primera(
                    titulo = pagina.title,
                    canciones = canciones,
                    // En una lista con repetidas manda el índice de YouTube; en una radio, dónde quedó la elegida.
                    indice = if (esRadio) canciones.indexOfFirst { it.id == elegida }.coerceAtLeast(0)
                    else pagina.currentIndex ?: 0,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falla = e
                if (intento == 0 && endpoint.videoId != null && endpoint.playlistId == null) {
                    endpoint = WatchEndpoint(videoId = endpoint.videoId, playlistId = "RDAMVM${endpoint.videoId}")
                }
            }
        }
        throw falla ?: Exception("Failed to get initial status")
    }

    suspend fun siguiente(): List<SongItem> {
        val pedidas = mutableSetOf<String>()
        repeat(PAGINAS_VACIAS) {
            val actual = continuacion ?: return emptyList()
            if (!pedidas.add(actual)) {
                continuacion = null
                return emptyList()
            }
            val pagina = pedirConReintentos(actual)
            endpoint = pagina.endpoint
            continuacion = pagina.continuation?.takeUnless { it == actual }
            val canciones = sinRepetir(pagina.items)
            if (canciones.isNotEmpty()) return canciones
        }
        return emptyList()
    }

    /** Si falla del todo, la continuación se conserva: un corte de red no acaba la radio. */
    private suspend fun pedirConReintentos(continuacion: String): NextResult {
        var falla: Exception? = null
        for (intento in 0..REINTENTOS) {
            try {
                return pedir(endpoint, continuacion)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falla = e
            }
        }
        throw falla ?: Exception("Failed to get next page")
    }

    private fun sinRepetir(canciones: List<SongItem>) = if (esRadio) filtro.filtrar(canciones) else canciones

    private companion object {
        const val REINTENTOS = 3
        const val PAGINAS_VACIAS = 5
    }
}
