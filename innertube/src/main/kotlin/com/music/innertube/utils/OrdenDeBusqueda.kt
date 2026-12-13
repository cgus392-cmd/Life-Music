package com.music.innertube.utils

import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import com.music.innertube.pages.SearchSummary
import com.music.innertube.pages.SearchSummaryPage
import java.text.Normalizer

/**
 * 2.2.0 · Orden y fusión de resultados de búsqueda (13-12).
 *
 * Lógica pura sin dependencias de Android (100 % verificable en JVM y segura frente a ICU):
 * 1. Une el catálogo limpio de YouTube Music con los resultados de la sesión del usuario
 *    para que la personalización nunca esconda la canción buscada, conservando los tokens
 *    de biblioteca cuando una canción aparece en ambos.
 * 2. Prioriza siempre la versión de estudio oficial (audio de álbum, no video, no en vivo,
 *    no cover/karaoke) cuando el usuario busca una canción y no pidió esas variantes.
 */
object OrdenDeBusqueda {

    private val PALABRAS_NO_ESTUDIO = setOf(
        "vivo",
        "envivo",
        "live",
        "cover",
        "karaoke",
        "tributo",
        "tribute",
        "concierto",
        "parranda",
        "acustico",
        "acoustic",
        "unplugged",
        "instrumental",
    )

    private val SECCIONES_NO_TOP = setOf(
        "songs",
        "canciones",
        "videos",
        "vídeos",
        "albums",
        "álbumes",
        "artists",
        "artistas",
        "playlists",
        "listas",
        "listas de reproducción",
        "community playlists",
        "featured playlists",
        "episodes",
        "episodios",
        "podcasts",
        "profiles",
        "perfiles",
    )

    /**
     * Normaliza texto sin usar expresiones regulares ICU: quita tildes/diacríticos,
     * pasa a minúsculas y deja solo letras y números separados por un espacio simple.
     */
    fun normalizar(texto: String): String {
        if (texto.isBlank()) return ""
        val descompuesto = Normalizer.normalize(texto, Normalizer.Form.NFD)
        val sb = StringBuilder(descompuesto.length)
        var ultimoFueEspacio = true
        for (i in 0 until descompuesto.length) {
            val ch = descompuesto[i]
            val tipo = Character.getType(ch)
            if (tipo == Character.NON_SPACING_MARK.toInt() ||
                tipo == Character.COMBINING_SPACING_MARK.toInt() ||
                tipo == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            if (ch.isLetterOrDigit()) {
                sb.append(ch.lowercaseChar())
                ultimoFueEspacio = false
            } else if (!ultimoFueEspacio) {
                sb.append(' ')
                ultimoFueEspacio = true
            }
        }
        return sb.toString().trim()
    }

    /**
     * Extrae el título base de una canción antes de paréntesis, corchetes, « - », « | » o «#».
     */
    fun tituloBase(titulo: String): String {
        var corte = titulo.length
        val marcadores = listOf(" (", " [", " - ", " – ", " — ", " | ", " #", "#")
        for (m in marcadores) {
            val idx = titulo.indexOf(m)
            if (idx > 0 && idx < corte) {
                corte = idx
            }
        }
        val recortado = titulo.substring(0, corte).trim()
        return recortado.ifEmpty { titulo.trim() }
    }

    /**
     * Devuelve true si la canción parece grabación en vivo, cover o karaoke y el usuario
     * NO escribió explícitamente esa variante en su búsqueda.
     */
    fun esEnVivoOCover(song: SongItem, queryNormalizada: String): Boolean {
        val palabrasQuery = queryNormalizada.split(' ').filter { it.isNotEmpty() }.toSet()
        val textoCancion = normalizar("${song.title} ${song.album?.name.orEmpty()}")
        val palabrasCancion = textoCancion.split(' ').filter { it.isNotEmpty() }

        for (palabra in palabrasCancion) {
            if (palabra in PALABRAS_NO_ESTUDIO && palabra !in palabrasQuery) {
                // Evitar falsos positivos si el usuario pidió "en vivo" / "envivo".
                if ((palabra == "vivo" || palabra == "envivo") &&
                    ("vivo" in palabrasQuery || "envivo" in palabrasQuery || "live" in palabrasQuery)
                ) {
                    continue
                }
                if (palabra == "live" && ("vivo" in palabrasQuery || "envivo" in palabrasQuery)) {
                    continue
                }
                return true
            }
        }
        return false
    }

    /**
     * Una canción es de estudio pura cuando es pista de audio (no video) y no es en vivo/cover.
     */
    fun esCancionDeEstudio(song: SongItem, queryNormalizada: String): Boolean =
        !song.isVideoSong && !esEnVivoOCover(song, queryNormalizada)

    data class ReferenciaCatalogo(
        val tituloTopNorm: String? = null,
        val artistasNorm: Set<String> = emptySet(),
    )

    /**
     * Puntúa qué tan bien responde una canción a [query].
     * Un puntaje >= 600 indica que la canción sí corresponde directamente a lo buscado.
     */
    fun puntajeCancion(
        song: SongItem,
        query: String,
        referencia: ReferenciaCatalogo = ReferenciaCatalogo(),
        indiceOriginal: Int = 0,
    ): Int {
        val q = normalizar(query)
        if (q.isEmpty()) return 0

        val palabrasQuery = q.split(' ').filter { it.isNotEmpty() }
        val tFull = normalizar(song.title)
        val tBase = normalizar(tituloBase(song.title)).ifEmpty { tFull }
        val artistasNorm = song.artists.map { normalizar(it.name) }.filter { it.isNotEmpty() }
        val palabrasTituloBase = tBase.split(' ').filter { it.isNotEmpty() }
        val palabrasTituloFull = tFull.split(' ').filter { it.isNotEmpty() }.toSet()
        val palabrasArtista = artistasNorm.flatMap { it.split(' ') }.filter { it.isNotEmpty() }.toSet()
        val palabrasCombinadas = palabrasTituloFull + palabrasArtista

        val todasEnTitulo = palabrasQuery.all { it in palabrasTituloFull }
        val todasEnCombinado = palabrasQuery.all { it in palabrasCombinadas }
        val algunaEnTitulo = palabrasQuery.any { it in palabrasTituloFull }
        val algunaEnArtista = palabrasQuery.any { it in palabrasArtista }
        val tituloCubiertoPorQuery =
            palabrasTituloBase.isNotEmpty() && palabrasTituloBase.all { it in palabrasQuery }

        val coincidencia = when {
            tBase == q || tFull == q -> 1000
            todasEnCombinado && algunaEnTitulo && algunaEnArtista && tituloCubiertoPorQuery -> 960
            q.length >= 4 && (tBase.startsWith("$q ") || tFull.startsWith("$q ")) -> 860
            todasEnCombinado && algunaEnTitulo && algunaEnArtista -> 820
            (q.length >= 4 && tBase.contains(q)) || (palabrasQuery.size >= 2 && todasEnTitulo) -> 720
            palabrasQuery.size == 1 && todasEnTitulo -> 620
            artistasNorm.any { it == q } -> 320
            else -> {
                val significativas = palabrasQuery.filter { it.length >= 3 }
                if (significativas.isEmpty()) {
                    0
                } else {
                    val aciertos = significativas.count { it in palabrasTituloFull }
                    // Menos de la mayoría de palabras nunca debe pasar el umbral 600.
                    (aciertos * 200) / significativas.size
                }
            }
        }

        if (coincidencia < 600) {
            // Si el usuario buscó un artista, las pistas de estudio de ese artista van antes que videos/podcasts.
            val ajusteTipo = if (!song.isVideoSong) 40 else 0
            return coincidencia + ajusteTipo - minOf(indiceOriginal, 30)
        }

        val esEnVivo = esEnVivoOCover(song, q)
        val bonoVersion = when {
            !song.isVideoSong && !esEnVivo -> 500 // Canción de estudio oficial
            !song.isVideoSong && esEnVivo -> 100  // Pista de audio pero en vivo / cover
            song.isVideoSong && !esEnVivo -> 50   // Video musical oficial
            else -> -200                          // Video en vivo / cover subido por terceros
        }

        val comparteArtistaRef =
            referencia.artistasNorm.isNotEmpty() && artistasNorm.any { it in referencia.artistasNorm }
        val mismaObraTop =
            referencia.tituloTopNorm != null && tBase == referencia.tituloTopNorm && comparteArtistaRef
        val bonoReferencia = when {
            mismaObraTop -> 350
            comparteArtistaRef -> 120
            else -> 0
        }

        return coincidencia + bonoVersion + bonoReferencia - minOf(indiceOriginal, 40)
    }

    /**
     * Enriquecer canciones del catálogo con tokens de biblioteca de la sesión si coinciden por ID.
     */
    fun enriquecerConTokensDeSesion(
        base: List<YTItem>,
        sesion: List<YTItem>,
    ): List<YTItem> {
        if (sesion.isEmpty()) return base
        val cancionesSesion = sesion.filterIsInstance<SongItem>().associateBy { it.id }
        return base.map { item ->
            if (item is SongItem && item.libraryAddToken == null && item.libraryRemoveToken == null) {
                val deSesion = cancionesSesion[item.id]
                if (deSesion != null) {
                    item.copy(
                        libraryAddToken = deSesion.libraryAddToken,
                        libraryRemoveToken = deSesion.libraryRemoveToken,
                    )
                } else {
                    item
                }
            } else {
                item
            }
        }
    }

    /**
     * Ordena una lista de resultados (como el filtro «Canciones») poniendo primero
     * la versión de estudio que coincide con [query], y uniendo resultados de sesión sin duplicar.
     */
    fun ordenarCanciones(
        query: String,
        catalogo: List<YTItem>,
        sesion: List<YTItem> = emptyList(),
    ): List<YTItem> {
        val unidos = (enriquecerConTokensDeSesion(catalogo, sesion) + sesion).distinctBy { it.id }
        if (query.isBlank() || unidos.isEmpty()) return unidos

        val ref = extraerReferenciaLista(catalogo, query)
        return unidos
            .mapIndexed { idx, item -> idx to item }
            .sortedWith(
                compareByDescending<Pair<Int, YTItem>> { (idx, item) ->
                    if (item is SongItem) {
                        puntajeCancion(item, query, ref, idx)
                    } else {
                        puntajeNoCancion(item, query) - idx
                    }
                }.thenBy { (idx, _) -> idx }
            )
            .map { it.second }
    }

    /**
     * Fusiona el resumen del catálogo limpio con el de la sesión del usuario y asegura que,
     * cuando se busca una canción, la pista de estudio oficial encabece el Top result y Songs.
     */
    fun ordenarResumen(
        query: String,
        catalogo: SearchSummaryPage,
        sesion: SearchSummaryPage? = null,
    ): SearchSummaryPage {
        val q = normalizar(query)
        val todosSesion = sesion?.summaries?.flatMap { it.items }.orEmpty()
        val summariesBase = fusionarSummaries(catalogo, sesion, todosSesion)
        if (q.isEmpty() || summariesBase.isEmpty()) {
            return SearchSummaryPage(summaries = summariesBase)
        }

        val ref = extraerReferenciaResumen(catalogo, query)

        // Todas las canciones disponibles en la respuesta combinada, enriquecidas con tokens.
        val todasLasCanciones = enriquecerConTokensDeSesion(
            summariesBase.flatMap { it.items }.filterIsInstance<SongItem>(),
            todosSesion,
        ).filterIsInstance<SongItem>().distinctBy { it.id }

        val cancionesOrdenadas = todasLasCanciones
            .mapIndexed { idx, song -> idx to song }
            .sortedWith(
                compareByDescending<Pair<Int, SongItem>> { (idx, song) ->
                    puntajeCancion(song, query, ref, idx)
                }.thenBy { (idx, _) -> idx }
            )
            .map { it.second }

        val mejorCancion = cancionesOrdenadas.firstOrNull()
        val mejorPuntaje = mejorCancion?.let { puntajeCancion(it, query, ref, 0) } ?: 0

        // 1. Reordenar las secciones de Canciones («Songs» / «Canciones»): solo pistas de audio (!isVideoSong)
        // y con la canción de estudio buscada siempre de primera.
        val summariesConSongsOrdenadas = summariesBase.map { summary ->
            val nombreSeccion = normalizar(summary.title)
            if (nombreSeccion == "songs" || nombreSeccion == "canciones") {
                val soloAudioSeccion = summary.items
                    .filterIsInstance<SongItem>()
                    .filter { !it.isVideoSong }
                val baseSeccion = soloAudioSeccion.ifEmpty { summary.items.filterIsInstance<SongItem>() }
                val relevantesAudio = cancionesOrdenadas.filter {
                    !it.isVideoSong && puntajeCancion(it, query, ref, 0) >= 600
                }
                val nuevasCanciones = (relevantesAudio + baseSeccion)
                    .distinctBy { it.id }
                    .mapIndexed { idx, song -> idx to song }
                    .sortedWith(
                        compareByDescending<Pair<Int, SongItem>> { (idx, song) ->
                            puntajeCancion(song, query, ref, idx)
                        }.thenBy { (idx, _) -> idx }
                    )
                    .map { it.second }
                    .take(maxOf(summary.items.size, 5))
                summary.copy(items = nuevasCanciones)
            } else {
                summary
            }
        }

        // 2. Asegurar que el Top result muestre de #1 la canción de estudio cuando se busca una canción.
        val primeraSeccion = summariesConSongsOrdenadas.first()
        val esTopResult = normalizar(primeraSeccion.title) !in SECCIONES_NO_TOP

        if (esTopResult) {
            val primerItem = primeraSeccion.items.firstOrNull()
            val esArtistaOAlbumExacto = when (primerItem) {
                is ArtistItem -> normalizar(primerItem.title) == q
                is AlbumItem -> normalizar(primerItem.title) == q && mejorPuntaje < 1300
                else -> false
            }

            if (!esArtistaOAlbumExacto && mejorCancion != null && mejorPuntaje >= 600) {
                val tituloMejor = normalizar(tituloBase(mejorCancion.title))
                val artistasMejor = mejorCancion.artists.map { normalizar(it.name) }.toSet()

                val acompañantes = primeraSeccion.items
                    .filter { item ->
                        if (item.id == mejorCancion.id) return@filter false
                        // Si ya pusimos la pista de estudio #1, evitar duplicar justo debajo su mismo video OMV,
                        // y descartar canciones coladas de la biblioteca que no coinciden con la búsqueda.
                        if (item is SongItem) {
                            val mismoTemaYArtistaEnVideo =
                                item.isVideoSong &&
                                    !mejorCancion.isVideoSong &&
                                    normalizar(tituloBase(item.title)) == tituloMejor &&
                                    item.artists.any { normalizar(it.name) in artistasMejor }
                            val puntajeItem = puntajeCancion(item, query, ref, 10)
                            !mismoTemaYArtistaEnVideo && puntajeItem >= 400
                        } else {
                            true
                        }
                    }

                val nuevosTopItems = (listOf(mejorCancion) + acompañantes)
                    .distinctBy { it.id }
                    .take(maxOf(primeraSeccion.items.size, 1))

                return SearchSummaryPage(
                    summaries = listOf(primeraSeccion.copy(items = nuevosTopItems)) +
                        summariesConSongsOrdenadas.drop(1)
                )
            }
        } else if (mejorCancion != null && mejorPuntaje >= 1100) {
            // Si YouTube no mandó sección Top result pero sí hay una canción de estudio exacta, crearla arriba.
            val topCreado = SearchSummary(
                title = "Top result",
                items = listOf(mejorCancion),
            )
            return SearchSummaryPage(summaries = listOf(topCreado) + summariesConSongsOrdenadas)
        }

        return SearchSummaryPage(summaries = summariesConSongsOrdenadas)
    }

    private fun extraerReferenciaResumen(catalogo: SearchSummaryPage, query: String): ReferenciaCatalogo {
        val topShelf = catalogo.summaries.firstOrNull()
            ?.takeIf { normalizar(it.title) !in SECCIONES_NO_TOP }
        val topSong = topShelf?.items?.firstOrNull() as? SongItem
        if (topSong != null && puntajeCancion(topSong, query) >= 700) {
            return ReferenciaCatalogo(
                tituloTopNorm = normalizar(tituloBase(topSong.title)).takeIf { it.isNotEmpty() },
                artistasNorm = topSong.artists.map { normalizar(it.name) }.filter { it.isNotEmpty() }.toSet(),
            )
        }
        return extraerReferenciaLista(catalogo.summaries.flatMap { it.items }, query)
    }

    private fun extraerReferenciaLista(itemsCatalogo: List<YTItem>, query: String): ReferenciaCatalogo {
        val q = normalizar(query)
        val candidatos = itemsCatalogo.filterIsInstance<SongItem>().filter { song ->
            val tBase = normalizar(tituloBase(song.title))
            val tFull = normalizar(song.title)
            tBase == q || tFull == q || (q.length >= 4 && (tBase.startsWith("$q ") || tFull.startsWith("$q ")))
        }
        val preferido = candidatos.firstOrNull { !it.isVideoSong && !esEnVivoOCover(it, q) }
            ?: candidatos.firstOrNull()
        return ReferenciaCatalogo(
            tituloTopNorm = preferido?.let { normalizar(tituloBase(it.title)).takeIf { s -> s.isNotEmpty() } },
            artistasNorm = preferido?.artists
                ?.map { normalizar(it.name) }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                .orEmpty(),
        )
    }

    private fun puntajeNoCancion(item: YTItem, query: String): Int {
        val q = normalizar(query)
        val t = normalizar(item.title)
        return when {
            t == q && item is ArtistItem -> 950
            t == q && item is AlbumItem -> 900
            t == q && item is PlaylistItem -> 700
            q.length >= 4 && t.startsWith("$q ") -> 600
            else -> 200
        }
    }

    private fun fusionarSummaries(
        catalogo: SearchSummaryPage,
        sesion: SearchSummaryPage?,
        todosSesion: List<YTItem>,
    ): List<SearchSummary> {
        if (sesion == null || sesion.summaries.isEmpty()) {
            return catalogo.summaries
        }
        if (catalogo.summaries.isEmpty()) {
            return sesion.summaries
        }

        val sesionPorClave = sesion.summaries.associateBy { claveSeccion(it.title) }
        val clavesUsadas = mutableSetOf<String>()

        val fusionadas = catalogo.summaries.map { catSummary ->
            val clave = claveSeccion(catSummary.title)
            clavesUsadas.add(clave)
            val sesSummary = sesionPorClave[clave]
            val enriquecidos = enriquecerConTokensDeSesion(catSummary.items, todosSesion)
            val unidos = if (sesSummary != null) {
                (enriquecidos + sesSummary.items).distinctBy { it.id }
            } else {
                enriquecidos
            }
            // Conservar el título localizado si la sesión lo trajo en español y el catálogo en otro, o el del catálogo.
            val tituloFinal = sesSummary?.title?.takeIf { it.isNotBlank() } ?: catSummary.title
            SearchSummary(title = tituloFinal, items = unidos)
        }

        val extrasSesion = sesion.summaries.filter { claveSeccion(it.title) !in clavesUsadas }
        return fusionadas + extrasSesion
    }

    private fun claveSeccion(titulo: String): String {
        return when (val n = normalizar(titulo)) {
            "top result", "mejor resultado", "resultado principal" -> "top_result"
            "songs", "canciones" -> "songs"
            "videos", "vídeos" -> "videos"
            "albums", "albumes" -> "albums"
            "artists", "artistas" -> "artists"
            "playlists", "listas", "listas de reproduccion" -> "playlists"
            else -> n
        }
    }
}
