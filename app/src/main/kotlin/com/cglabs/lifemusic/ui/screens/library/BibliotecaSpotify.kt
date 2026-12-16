package com.cglabs.lifemusic.ui.screens.library

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.GridItemSize
import com.cglabs.lifemusic.constants.GridItemsSizeKey
import com.cglabs.lifemusic.constants.GridThumbnailHeight
import com.cglabs.lifemusic.constants.LibraryViewType
import com.cglabs.lifemusic.constants.PlaylistViewTypeKey
import com.cglabs.lifemusic.constants.ThumbnailCornerRadius
import com.cglabs.lifemusic.extensions.reversed
import com.cglabs.lifemusic.spotifyimport.SpotifyImportRepository
import com.cglabs.lifemusic.spotifyimport.SpotifyImportSource
import com.cglabs.lifemusic.ui.component.EmptyPlaceholder
import com.cglabs.lifemusic.ui.component.GridItem
import com.cglabs.lifemusic.ui.component.SortHeader
import com.cglabs.lifemusic.ui.component.shimmer.ListItemPlaceHolder
import com.cglabs.lifemusic.ui.component.shimmer.ShimmerHost
import com.cglabs.lifemusic.utils.rememberEnumPreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

/** La portada que Spotify usa para «Me gusta» (la misma que muestra Echo). */
internal const val PORTADA_ME_GUSTA_SPOTIFY = "https://misc.scdn.co/liked-songs/liked-songs-640.png"

/** El id de ruta para «Me gusta» (no es una lista de Spotify con id propio). */
internal const val RUTA_ME_GUSTA = "liked"

/** Cómo se ordenan las listas (como Echo): el orden de Spotify, por nombre o por número de canciones. */
enum class OrdenListasSpotify { SPOTIFY, NOMBRE, CANCIONES }

data class EstadoSpotify(
    val conectado: Boolean = false,
    val cargando: Boolean = true,
    /** «Me gusta» primero y después las listas, con su portada y cuántas canciones tienen. */
    val fundas: List<SpotifyImportSource> = emptyList(),
    val error: Boolean = false,
)

@HiltViewModel
class BibliotecaSpotifyViewModel @Inject constructor(
    private val repositorio: SpotifyImportRepository,
) : ViewModel() {
    private val estado = MutableStateFlow(EstadoSpotify())
    val ui = estado.asStateFlow()

    // Sin `init`: la pantalla llama a recargar() al aparecer (ON_RESUME), y así no se lee dos veces al abrir.
    fun recargar() {
        viewModelScope.launch {
            estado.update { it.copy(cargando = it.fundas.isEmpty(), error = false) }
            val sesion = runCatching { repositorio.restoreSession() }.getOrNull()
            if (sesion?.isAuthenticated != true) {
                estado.value = EstadoSpotify(conectado = false, cargando = false)
                return@launch
            }
            // La misma lectura que usa «Importar de Spotify»: con reintento del permiso y con el número de
            // canciones de cada lista.
            try {
                val fundas = repositorio.loadSources()
                estado.value = EstadoSpotify(conectado = true, cargando = false, fundas = fundas)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                estado.update { it.copy(conectado = true, cargando = false, error = true) }
            }
        }
    }
}

/**
 * 2.3.0 · El lado Spotify de la Biblioteca, port de `LibrarySpotifyScreen` de Echo Music (GPL-3.0), en español:
 * - «Me gusta» siempre primero y después tus listas, cada una con su portada y cuántas canciones tiene;
 * - con más de 4 listas, un buscador para filtrarlas;
 * - ordenar (orden de Spotify, nombre, número de canciones, ascendente o descendente);
 * - cambiar entre cuadrícula y lista (la misma preferencia que tus listas de Life Music, como en Echo).
 * Al tocar una funda se abre la lista (`spotify_playlist/…`).
 */
@Composable
fun BibliotecaSpotify(
    navController: NavController,
    viewModel: BibliotecaSpotifyViewModel = hiltViewModel(),
) {
    val estado by viewModel.ui.collectAsState()
    val tamano by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
    var vista by rememberEnumPreference(PlaylistViewTypeKey, LibraryViewType.GRID)
    var orden by rememberSaveable { mutableStateOf(OrdenListasSpotify.SPOTIFY) }
    var descendente by rememberSaveable { mutableStateOf(false) }
    var filtro by rememberSaveable { mutableStateOf("") }

    // Al volver a la app (por ejemplo, después de conectar la cuenta) se actualiza solo.
    val dueno = LocalLifecycleOwner.current
    DisposableEffect(dueno) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) viewModel.recargar()
        }
        dueno.lifecycle.addObserver(observador)
        onDispose { dueno.lifecycle.removeObserver(observador) }
    }

    val meGusta = estado.fundas.filterIsInstance<SpotifyImportSource.LikedSongs>().firstOrNull()
    val listas = remember(estado.fundas) { estado.fundas.filterIsInstance<SpotifyImportSource.Playlist>() }
    val cotejo = remember { Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY } }
    val listasMostradas = remember(listas, orden, descendente, filtro) {
        val q = filtro.trim()
        val filtradas = if (q.isEmpty()) listas else listas.filter { it.title.contains(q, ignoreCase = true) }
        when (orden) {
            OrdenListasSpotify.SPOTIFY -> filtradas
            OrdenListasSpotify.NOMBRE -> filtradas.sortedWith(compareBy(cotejo) { it.title })
            OrdenListasSpotify.CANCIONES -> filtradas.sortedBy { it.trackCount ?: 0 }
        }.reversed(descendente)
    }
    val nombreMeGusta = stringResource(R.string.spotify_me_gusta_vivo)
    val mostrarMeGusta = meGusta != null &&
        (filtro.isBlank() || nombreMeGusta.contains(filtro.trim(), ignoreCase = true))

    val abrir: (SpotifyImportSource, String) -> Unit = { funda, titulo ->
        val id = when (funda) {
            is SpotifyImportSource.LikedSongs -> RUTA_ME_GUSTA
            is SpotifyImportSource.Playlist -> funda.spotifyId
        }
        val portada = when (funda) {
            is SpotifyImportSource.LikedSongs -> PORTADA_ME_GUSTA_SPOTIFY
            is SpotifyImportSource.Playlist -> funda.thumbnailUrl.orEmpty()
        }
        navController.navigate("spotify_playlist/$id?title=${Uri.encode(titulo)}&cover=${Uri.encode(portada)}")
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(
            minSize = GridThumbnailHeight + if (tamano == GridItemSize.BIG) 24.dp else (-24).dp,
        ),
        modifier = Modifier.fillMaxSize(),
        // Arriba deja libre la cabecera de la Biblioteca; abajo, el reproductor.
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
    ) {
        when {
            estado.cargando -> item(key = "cargando", span = { GridItemSpan(maxLineSpan) }) {
                ShimmerHost(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    repeat(5) { ListItemPlaceHolder() }
                }
            }

            !estado.conectado -> item(key = "conectar", span = { GridItemSpan(maxLineSpan) }) {
                TarjetaConectarSpotify(onConectar = { navController.navigate("settings/spotify_import") })
            }

            estado.error && estado.fundas.isEmpty() -> item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.spotify_no_cargo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = viewModel::recargar) { Text(stringResource(R.string.retry)) }
                }
            }

            else -> {
                item(key = "controles", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (listas.size > 4) {
                            OutlinedTextField(
                                value = filtro,
                                onValueChange = { filtro = it },
                                placeholder = { Text(stringResource(R.string.spotify_filtrar_listas)) },
                                leadingIcon = {
                                    Icon(
                                        painterResource(R.drawable.search),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                trailingIcon = {
                                    if (filtro.isNotEmpty()) {
                                        IconButton(onClick = { filtro = "" }) {
                                            Icon(
                                                painterResource(R.drawable.close),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SortHeader(
                                sortType = orden,
                                sortDescending = descendente,
                                onSortTypeChange = { orden = it },
                                onSortDescendingChange = { descendente = it },
                                sortTypeText = { o ->
                                    when (o) {
                                        OrdenListasSpotify.SPOTIFY -> R.string.default_
                                        OrdenListasSpotify.NOMBRE -> R.string.sort_by_name
                                        OrdenListasSpotify.CANCIONES -> R.string.sort_by_song_count
                                    }
                                },
                            )
                            IconButton(onClick = { vista = vista.toggle() }) {
                                Icon(
                                    painterResource(
                                        when (vista) {
                                            LibraryViewType.LIST -> R.drawable.list
                                            LibraryViewType.GRID -> R.drawable.grid_view
                                        },
                                    ),
                                    contentDescription = null,
                                )
                            }
                        }
                    }
                }

                if (!mostrarMeGusta && listasMostradas.isEmpty()) {
                    item(key = "sin_resultados", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyPlaceholder(
                            icon = R.drawable.search,
                            text = stringResource(R.string.no_results_found),
                            modifier = Modifier.padding(top = 32.dp),
                        )
                    }
                } else if (vista == LibraryViewType.LIST) {
                    if (mostrarMeGusta && meGusta != null) {
                        item(key = meGusta.id, span = { GridItemSpan(maxLineSpan) }) {
                            FilaDeSpotify(
                                titulo = nombreMeGusta,
                                total = meGusta.trackCount,
                                portada = { PortadaMeGusta(esquina = 12.dp, corazon = 24.dp) },
                                alTocar = { abrir(meGusta, nombreMeGusta) },
                            )
                        }
                    }
                    items(listasMostradas, key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { lista ->
                        FilaDeSpotify(
                            titulo = lista.title,
                            total = lista.trackCount,
                            portada = {
                                AsyncImage(
                                    model = lista.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                )
                            },
                            alTocar = { abrir(lista, lista.title) },
                        )
                    }
                } else {
                    if (mostrarMeGusta && meGusta != null) {
                        item(key = meGusta.id) {
                            FundaDeSpotify(
                                titulo = nombreMeGusta,
                                total = meGusta.trackCount,
                                portada = { PortadaMeGusta() },
                                alTocar = { abrir(meGusta, nombreMeGusta) },
                            )
                        }
                    }
                    items(listasMostradas, key = { it.id }) { lista ->
                        FundaDeSpotify(
                            titulo = lista.title,
                            total = lista.trackCount,
                            portada = {
                                AsyncImage(
                                    model = lista.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                )
                            },
                            alTocar = { abrir(lista, lista.title) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FundaDeSpotify(titulo: String, total: Int?, portada: @Composable () -> Unit, alTocar: () -> Unit) {
    GridItem(
        title = {
            Text(
                titulo,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        subtitle = {
            if (total != null) {
                Text(
                    pluralStringResource(R.plurals.n_song, total, total),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        thumbnailContent = { portada() },
        fillMaxWidth = true,
        modifier = Modifier.fillMaxWidth().clickable(onClick = alTocar),
    )
}

@Composable
private fun FilaDeSpotify(titulo: String, total: Int?, portada: @Composable () -> Unit, alTocar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = alTocar),
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp)) { portada() }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (total != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        pluralStringResource(R.plurals.n_song, total, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** La portada de «Me gusta»: la de Spotify y, mientras carga o si no carga, un corazón sobre su degradado. */
@Composable
internal fun PortadaMeGusta(
    modifier: Modifier = Modifier,
    esquina: androidx.compose.ui.unit.Dp = ThumbnailCornerRadius,
    corazon: androidx.compose.ui.unit.Dp = 32.dp,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(esquina))
            .background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFF8E8EE5), Color(0xFFABEDD8)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.favorite),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(corazon),
        )
        AsyncImage(
            model = PORTADA_ME_GUSTA_SPOTIFY,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
