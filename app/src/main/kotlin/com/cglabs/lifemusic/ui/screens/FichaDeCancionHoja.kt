package com.cglabs.lifemusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.contenido.FichaDeCancion
import com.cglabs.lifemusic.ui.component.LocalBottomSheetPageState
import com.cglabs.lifemusic.utils.Wikipedia
import com.cglabs.lifemusic.utils.isLocalMediaId
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * La ficha de la canción (el «Song DNA» de Echo, a nuestra manera). 14-12: CG eligió la A, «La hoja»
 * (`Brand/maquetas/2026-12-10-biblioteca/ficha-a-*.png`), hecha con los colores de Material You de la app.
 * Para volver a esconderla: `false` (quita la entrada del menú del reproductor y la de Detalles).
 */
const val FICHA_DE_CANCION_VISIBLE = true

/** De dónde sale un texto. Wikipedia lleva su licencia y su enlace; la descripción de YouTube Music, no. */
private data class Fuente(val nombre: Int, val enlace: String?, val conLicencia: Boolean)

private data class EstadoFicha(
    val cargando: Boolean = true,
    val creditos: FichaDeCancion.Creditos = FichaDeCancion.Creditos(),
    val bio: String? = null,
    val fuenteBio: Fuente? = null,
    val foto: String? = null,
    val historia: Wikipedia.Historia? = null,
)

private enum class Oficial { NADA, BUSCANDO, NO_HAY }

private fun fuenteDe(a: Wikipedia.Articulo) =
    Fuente(if (a.idioma == "es") R.string.ficha_wikipedia_es else R.string.ficha_wikipedia_en, a.enlace, conLicencia = true)

/** Todo a la vez: la descripción de la canción, la página del artista y Wikipedia. Lo que falte, falta. */
private suspend fun cargarFicha(
    id: String,
    titulo: String,
    artistas: List<String>,
    artistaId: String?,
    album: String?,
): EstadoFicha = withContext(Dispatchers.IO) {
    coroutineScope {
        val principal = artistas.firstOrNull()
        val info = async { YouTube.getMediaInfo(id).getOrNull() }
        val pagina = async { artistaId?.takeIf { it.isNotBlank() }?.let { YouTube.artist(it).getOrNull() } }
        val enEspanol = async { principal?.let { Wikipedia.bioDelArtista(it, "es") } }
        val historia = async { Wikipedia.historiaDeLaCancion(titulo, principal, album) }

        // Sobre el artista: Wikipedia en español, luego lo que dice YouTube Music y, si nada, Wikipedia en inglés.
        val p = pagina.await()
        val es = enEspanol.await()
        val deYouTube = p?.description?.trim()?.ifEmpty { null }
        var bio: String? = null
        var fuente: Fuente? = null
        var fotoWiki: String? = null
        when {
            es != null -> { bio = es.extracto; fuente = fuenteDe(es); fotoWiki = es.imagen }
            deYouTube != null -> { bio = deYouTube; fuente = Fuente(R.string.ficha_youtube_music, null, conLicencia = false) }
            else -> principal?.let { Wikipedia.bioDelArtista(it, "en") }?.let {
                bio = it.extracto; fuente = fuenteDe(it); fotoWiki = it.imagen
            }
        }
        val i = info.await()
        EstadoFicha(
            cargando = false,
            creditos = FichaDeCancion.leerCreditos(i?.description, artistas.ifEmpty { listOfNotNull(i?.author) }),
            bio = bio,
            fuenteBio = fuente,
            foto = p?.artist?.thumbnail ?: fotoWiki,
            historia = historia.await(),
        )
    }
}

/** La versión oficial: misma canción y mismo artista en YouTube Music, con otro id. */
private suspend fun buscarOficial(titulo: String, artista: String?, actual: String): String? = withContext(Dispatchers.IO) {
    val t = FichaDeCancion.tituloLimpio(titulo)
    val a = artista?.let { FichaDeCancion.artistaLimpio(it) }.orEmpty()
    val r = YouTube.search("$t $a".trim(), YouTube.SearchFilter.FILTER_SONG).getOrNull() ?: return@withContext null
    r.items.filterIsInstance<SongItem>().firstOrNull { s ->
        s.id != actual && FichaDeCancion.nombra(s.title, t) &&
            (a.isEmpty() || s.artists.any { FichaDeCancion.nombra(it.name, a) || FichaDeCancion.nombra(a, it.name) })
    }?.id
}

@Composable
fun FichaDeCancionHoja(
    cancionId: String,
    titulo: String,
    artista: String?,
    artistaId: String? = null,
    album: String? = null,
    portada: String? = null,
    artistas: List<String> = listOfNotNull(artista),
    alVerArtista: ((String) -> Unit)? = null,
) {
    val hoja = LocalBottomSheetPageState.current
    if (cancionId.isLocalMediaId()) {
        Text(
            stringResource(R.string.ficha_cancion_local),
            modifier = Modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        return
    }
    val nombres = remember(artistas, artista) { artistas.ifEmpty { listOfNotNull(artista) } }
    var estado by remember(cancionId) { mutableStateOf(EstadoFicha(creditos = FichaDeCancion.Creditos(interpreta = nombres))) }
    var oficial by remember(cancionId) { mutableStateOf(Oficial.NADA) }
    val alcance = rememberCoroutineScope()
    LaunchedEffect(cancionId) { estado = cargarFicha(cancionId, titulo, nombres, artistaId, album) }

    val idioma = LocalConfiguration.current.locales[0]
    val c = estado.creditos
    val hayCreditos = FichaDeCancion.tieneCreditos(c)

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.ficha_cancion).uppercase(idioma),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { hoja.dismiss() }) {
                Icon(painterResource(R.drawable.close), contentDescription = stringResource(R.string.close))
            }
        }

        // La canción
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = portada,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val linea = listOfNotNull(nombres.joinToString(", ").ifBlank { null }, album?.ifBlank { null }).joinToString(" · ")
                if (linea.isNotEmpty()) {
                    Text(
                        linea,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FichaDeCancion.fechaBonita(c.salio, idioma)?.let {
                    Text(
                        stringResource(R.string.ficha_salio_el, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (estado.cargando) {
            Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.ficha_buscando),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        // Con créditos: artista, créditos y detrás de la canción. Sin créditos se dice primero, como en la maqueta.
        if (hayCreditos) {
            SobreElArtista(estado, artistaId, alVerArtista = alVerArtista?.let { ver -> { id: String -> hoja.dismiss(); ver(id) } })
            Creditos(c)
        } else {
            Seccion(stringResource(R.string.ficha_creditos))
            Caja(stringResource(R.string.ficha_sin_creditos))
            SobreElArtista(estado, artistaId, alVerArtista = alVerArtista?.let { ver -> { id: String -> hoja.dismiss(); ver(id) } })
        }

        estado.historia?.let { h ->
            Seccion(stringResource(if (h.sobre == Wikipedia.Sobre.ALBUM) R.string.ficha_sobre_album else R.string.ficha_historia))
            Text(
                h.articulo.extracto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LineaDeFuente(fuenteDe(h.articulo))
        }

        if (!hayCreditos) {
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(
                onClick = {
                    oficial = Oficial.BUSCANDO
                    alcance.launch {
                        val id = runCatching { buscarOficial(titulo, nombres.firstOrNull(), cancionId) }.getOrNull()
                        val nuevos = id?.let { otro ->
                            withContext(Dispatchers.IO) { YouTube.getMediaInfo(otro).getOrNull() }
                                ?.let { FichaDeCancion.leerCreditos(it.description, nombres) }
                        }
                        if (nuevos != null && FichaDeCancion.tieneCreditos(nuevos)) {
                            estado = estado.copy(creditos = nuevos)
                            oficial = Oficial.NADA
                        } else {
                            oficial = Oficial.NO_HAY
                        }
                    }
                },
                enabled = oficial != Oficial.BUSCANDO,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (oficial == Oficial.BUSCANDO) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.ficha_buscar_oficial))
                }
            }
            Text(
                stringResource(if (oficial == Oficial.NO_HAY) R.string.ficha_no_hay_oficial else R.string.ficha_se_llena_sola),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Seccion(texto: String) {
    Text(
        texto.uppercase(LocalConfiguration.current.locales[0]),
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 24.dp, bottom = 10.dp),
    )
}

/** Lo que no hay, dicho de frente. */
@Composable
private fun Caja(texto: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun SobreElArtista(estado: EstadoFicha, artistaId: String?, alVerArtista: ((String) -> Unit)?) {
    Seccion(stringResource(R.string.ficha_sobre_artista))
    val bio = estado.bio
    if (bio == null) {
        Caja(stringResource(R.string.ficha_sin_artista))
        return
    }
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (estado.foto != null) {
                AsyncImage(
                    model = estado.foto,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp),
                )
            } else {
                Icon(
                    painterResource(R.drawable.person),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            var abierto by remember(bio) { mutableStateOf(false) }
            var seCorta by remember(bio) { mutableStateOf(false) }
            Text(
                bio,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (abierto) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!abierto) seCorta = it.hasVisualOverflow },
            )
            Row(
                Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (seCorta || abierto) {
                    TextButton(onClick = { abierto = !abierto }) {
                        Text(stringResource(if (abierto) R.string.ficha_leer_menos else R.string.ficha_leer_mas))
                    }
                }
                if (artistaId != null && alVerArtista != null) {
                    FilledTonalButton(onClick = { alVerArtista(artistaId) }) {
                        Text(stringResource(R.string.ficha_ver_artista))
                    }
                }
            }
        }
    }
    estado.fuenteBio?.let { LineaDeFuente(it) }
}

@Composable
private fun Creditos(c: FichaDeCancion.Creditos) {
    Seccion(stringResource(R.string.ficha_creditos))
    Fila(stringResource(R.string.ficha_interpreta), c.interpreta.joinToString(", "))
    Fila(stringResource(R.string.ficha_compuso), c.compuso.joinToString(", "))
    Fila(stringResource(R.string.ficha_produjo), c.produjo.joinToString(", "))
    Fila(stringResource(R.string.ficha_sello), c.sello)
    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.ficha_creditos_de_donde),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Fila(nombre: String, valor: String?) {
    if (valor.isNullOrBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        Text(
            nombre,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(112.dp),
        )
        Text(
            valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** «Fuente: Wikipedia en español · CC BY-SA 4.0», con el enlace al artículo, como pide la licencia. */
@Composable
private fun LineaDeFuente(f: Fuente) {
    val uri = LocalUriHandler.current
    val prefijo = stringResource(R.string.ficha_fuente_prefijo)
    val nombre = stringResource(f.nombre)
    val fuerte = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .then(if (f.enlace != null) Modifier.clickable { runCatching { uri.openUri(f.enlace) } } else Modifier)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(if (f.enlace != null) R.drawable.link else R.drawable.info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            buildAnnotatedString {
                append(prefijo)
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = fuerte)) { append(nombre) }
                if (f.conLicencia) append(" · CC BY-SA 4.0")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
