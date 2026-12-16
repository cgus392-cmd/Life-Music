package com.cglabs.lifemusic.utils

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import io.ktor.client.plugins.ResponseException
import com.cglabs.lifemusic.contenido.FichaDeCancion



object Wikipedia {
    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(
                    Json {
                        isLenient = true
                        ignoreUnknownKeys = true
                    }
                )
            }
            defaultRequest { url("https://en.wikipedia.org/api/rest_v1/") }
            expectSuccess = true
        }
    }

    @Serializable
    private data class WikiSummary(val extract: String? = null, val type: String? = null)

    private suspend fun fetchPageSummary(title: String): String? = runCatching {
        client.get("page/summary/${title.replace(" ", "_").encodeURLQueryComponent()}")
            .body<WikiSummary>()
            .extract
    }.onFailure {
        if (it is ResponseException && it.response.status == HttpStatusCode.NotFound) {
            Timber.d("No Wikipedia summary found for: $title")
        } else {
            Timber.w("Failed to fetch Wikipedia summary for: $title (${it.message})")
        }
    }.getOrNull()

    
    suspend fun fetchAlbumInfo(albumTitle: String, artistName: String?): String? {
        
        if (artistName != null) {
            val preciseQueries = listOf(
                "$albumTitle ($artistName album)",
                "$albumTitle ($artistName)"
            )
            for (query in preciseQueries) {
                val summary = fetchPageSummary(query)
                if (summary != null && !summary.contains("may refer to", ignoreCase = true)) {
                    return summary
                }
            }
        }

        
        val genericQueries = listOf(
            "$albumTitle (album)",
            albumTitle
        )

        for (query in genericQueries) {
            val summary = fetchPageSummary(query)
            if (summary != null && !summary.contains("may refer to", ignoreCase = true)) {
                
                
                if (artistName != null) {
                    if (summary.contains(artistName, ignoreCase = true)) {
                        return summary
                    }
                } else {
                    return summary
                }
            }
        }

        return null
    }

    suspend fun fetchPlaylistInfo(playlistTitle: String): String? = fetchPageSummary(playlistTitle)

    // ─── 2.3.0 · La ficha de la canción ───────────────────────────────────────────────────────────────────────────
    // La búsqueda es la del «Song DNA» de Echo (`Wikipedia.fetchArtistBio` y `fetchSongStory`, upstream/main), con dos
    // cambios nuestros: se pide primero en español y luego en inglés, y el artículo tiene que nombrar al artista (Echo
    // solo miraba palabras sueltas como «song», y así podía traer otra canción con el mismo nombre).

    /** Un artículo, con lo que pide su licencia CC BY-SA: el título, el idioma y el enlace. */
    data class Articulo(
        val titulo: String,
        val extracto: String,
        val idioma: String,
        val enlace: String,
        val imagen: String?,
        val descripcion: String?,
    )

    enum class Sobre { CANCION, ALBUM }

    data class Historia(val articulo: Articulo, val sobre: Sobre)

    private val IDIOMAS = listOf("es", "en")

    // Wikipedia pide que cada app diga quién es; sin datos de nadie.
    private const val AGENTE = "LifeMusic/2.3 (Android; app de musica educativa)"

    @Serializable private data class Imagen(val source: String? = null)
    @Serializable private data class Pagina(val page: String? = null)
    @Serializable private data class Enlaces(val desktop: Pagina? = null)
    @Serializable
    private data class Resumen(
        val title: String? = null,
        val extract: String? = null,
        val description: String? = null,
        val type: String? = null,
        val thumbnail: Imagen? = null,
        @kotlinx.serialization.SerialName("content_urls") val contentUrls: Enlaces? = null,
    )
    @Serializable private data class Hallazgo(val title: String = "")
    @Serializable private data class Consulta(val search: List<Hallazgo> = emptyList())
    @Serializable private data class Busqueda(val query: Consulta? = null)

    suspend fun articulo(titulo: String, idioma: String): Articulo? = runCatching {
        val pagina = titulo.trim().replace(" ", "_").encodeURLQueryComponent()
        val r = client.get("https://$idioma.wikipedia.org/api/rest_v1/page/summary/$pagina") {
            header(HttpHeaders.UserAgent, AGENTE)
        }.body<Resumen>()
        val extracto = r.extract?.trim().orEmpty()
        val esLista = r.type == "disambiguation" ||
            extracto.contains("may refer to", ignoreCase = true) || extracto.contains("puede referirse", ignoreCase = true)
        if (extracto.isEmpty() || esLista) null else Articulo(
            titulo = r.title ?: titulo,
            extracto = extracto,
            idioma = idioma,
            enlace = r.contentUrls?.desktop?.page ?: "https://$idioma.wikipedia.org/wiki/$pagina",
            imagen = r.thumbnail?.source,
            descripcion = r.description,
        )
    }.onFailure {
        if (it is kotlinx.coroutines.CancellationException) throw it
    }.getOrNull()

    /** Busca en Wikipedia y devuelve el primero de los 5 primeros que cumpla. La búsqueda no mira mayúsculas. */
    private suspend fun buscar(consulta: String, idioma: String, cumple: (Articulo) -> Boolean): Articulo? {
        val titulos = runCatching {
            client.get("https://$idioma.wikipedia.org/w/api.php") {
                header(HttpHeaders.UserAgent, AGENTE)
                parameter("action", "query")
                parameter("list", "search")
                parameter("srsearch", consulta)
                parameter("srlimit", 5)
                parameter("format", "json")
                parameter("utf8", 1)
            }.body<Busqueda>().query?.search.orEmpty().map { it.title }
        }.onFailure {
            if (it is kotlinx.coroutines.CancellationException) throw it
        }.getOrNull().orEmpty()
        for (t in titulos) articulo(t, idioma)?.takeIf(cumple)?.let { return it }
        return null
    }

    /** Sobre el artista, en el idioma pedido. Tiene que hablar de música y nombrar al artista. */
    suspend fun bioDelArtista(nombre: String, idioma: String): Articulo? {
        val limpio = FichaDeCancion.artistaLimpio(nombre)
        if (limpio.isBlank()) return null
        val esElArtista = { a: Articulo ->
            FichaDeCancion.hablaDeMusica(a.descripcion, a.extracto) && FichaDeCancion.nombra("${a.titulo} ${a.extracto}", limpio)
        }
        articulo(limpio, idioma)?.takeIf(esElArtista)?.let { return it }
        return buscar(if (idioma == "es") "$limpio música" else "$limpio musician", idioma, esElArtista)
    }

    /** Detrás de la canción; si no hay artículo de la canción, el del álbum. Primero en español y luego en inglés. */
    suspend fun historiaDeLaCancion(titulo: String, artista: String?, album: String?): Historia? {
        val t = FichaDeCancion.tituloLimpio(titulo)
        val a = artista?.let { FichaDeCancion.artistaLimpio(it) }?.ifBlank { null }
        val delArtista = { x: Articulo -> a == null || FichaDeCancion.nombra("${x.descripcion} ${x.extracto}", a) }
        val deEsta = { x: Articulo -> delArtista(x) && FichaDeCancion.nombra("${x.titulo} ${x.extracto}", t) }
        for (idioma in IDIOMAS) {
            val (cancion, disco) = if (idioma == "es") "canción" to "álbum" else "song" to "album"
            if (t.isNotBlank()) {
                articulo("$t ($cancion)", idioma)?.takeIf(deEsta)?.let { return Historia(it, Sobre.CANCION) }
                buscar("$t ${a.orEmpty()} $cancion".trim(), idioma, deEsta)?.let { return Historia(it, Sobre.CANCION) }
            }
            val disco0 = album?.trim()?.takeUnless { it.isEmpty() || it.equals("Unknown", ignoreCase = true) }
            if (disco0 != null && !FichaDeCancion.normalizar(disco0).equals(FichaDeCancion.normalizar(t))) {
                val delDisco = { x: Articulo -> delArtista(x) && FichaDeCancion.nombra("${x.titulo} ${x.extracto}", disco0) }
                (articulo("$disco0 ($disco)", idioma)?.takeIf(delDisco) ?: articulo(disco0, idioma)?.takeIf(delDisco))
                    ?.let { return Historia(it, Sobre.ALBUM) }
            }
        }
        return null
    }
}
