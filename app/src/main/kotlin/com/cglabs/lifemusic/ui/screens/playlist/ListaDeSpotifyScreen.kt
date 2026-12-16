package com.cglabs.lifemusic.ui.screens.playlist

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.AppBarHeight
import com.cglabs.lifemusic.constants.ListThumbnailSize
import com.cglabs.lifemusic.constants.ThumbnailCornerRadius
import com.cglabs.lifemusic.models.toMediaMetadata
import com.cglabs.lifemusic.spotify.ColaDeSpotify
import com.cglabs.lifemusic.spotify.ResolutorDeSpotify
import com.cglabs.lifemusic.spotify.SpotifyMapper
import com.cglabs.lifemusic.spotify.models.SpotifyTrack
import com.cglabs.lifemusic.spotifyimport.SpotifyImportRepository
import com.cglabs.lifemusic.ui.component.EmptyPlaceholder
import com.cglabs.lifemusic.ui.component.ListItem
import com.cglabs.lifemusic.ui.component.OnlineBlur
import com.cglabs.lifemusic.ui.component.PlayingIndicator
import com.cglabs.lifemusic.ui.screens.library.PORTADA_ME_GUSTA_SPOTIFY
import com.cglabs.lifemusic.ui.screens.library.RUTA_ME_GUSTA
import com.cglabs.lifemusic.utils.joinByBullet
import com.cglabs.lifemusic.utils.listItemShape
import com.cglabs.lifemusic.utils.makeTimeString
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoListaDeSpotify(
    val titulo: String = "",
    val portada: String? = null,
    val canciones: List<SpotifyTrack> = emptyList(),
    val cargando: Boolean = true,
    val error: Boolean = false,
    /** La canción que se está buscando en YouTube Music al tocarla (lleva un círculo de carga encima). */
    val buscando: String? = null,
)

@HiltViewModel
class ListaDeSpotifyViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val repositorio: SpotifyImportRepository,
    val resolutor: ResolutorDeSpotify,
) : ViewModel() {
    val listaId: String = estadoGuardado.get<String>("playlistId").orEmpty()
    private val esMeGusta = listaId == RUTA_ME_GUSTA

    private val estado = MutableStateFlow(
        EstadoListaDeSpotify(
            titulo = estadoGuardado.get<String>("title").orEmpty(),
            portada = estadoGuardado.get<String>("cover")?.takeIf { it.isNotBlank() }
                ?: if (esMeGusta) PORTADA_ME_GUSTA_SPOTIFY else null,
        ),
    )
    val ui = estado.asStateFlow()

    init {
        viewModelScope.launch { traer() }
    }

    fun cargar() {
        viewModelScope.launch { traer() }
    }

    /** Resincronizar: vuelve a traer la lista desde Spotify. Devuelve si salió bien. */
    suspend fun resincronizar(): Boolean = traer()

    private suspend fun traer(): Boolean {
        estado.update { it.copy(cargando = true, error = false) }
        return try {
            val canciones = repositorio.cancionesDe(if (esMeGusta) null else listaId)
            estado.update { it.copy(canciones = canciones, cargando = false) }
            adelantar(canciones)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            estado.update { it.copy(cargando = false, error = it.canciones.isEmpty()) }
            false
        }
    }

    /** Se adelanta la búsqueda de las primeras para que el primer toque suene rápido (como Echo). */
    private fun adelantar(canciones: List<SpotifyTrack>) {
        viewModelScope.launch {
            for (cancion in canciones.take(15)) {
                if (!isActive) break
                resolutor.resolver(cancion)
            }
        }
    }

    /**
     * Busca la canción [desde] de [canciones] en YouTube Music y arma la cola con toda la lista desde ella.
     * Mientras busca, adelanta también la anterior y la siguiente.
     */
    fun tocar(canciones: List<SpotifyTrack>, desde: Int, alListo: (ColaDeSpotify) -> Unit, alFallar: () -> Unit) {
        if (canciones.isEmpty()) return
        val inicio = desde.coerceIn(0, canciones.lastIndex)
        val elegida = canciones[inicio]
        viewModelScope.launch {
            estado.update { it.copy(buscando = elegida.id) }
            canciones.getOrNull(inicio + 1)?.let { launch { resolutor.resolver(it) } }
            canciones.getOrNull(inicio - 1)?.let { launch { resolutor.resolver(it) } }
            val hallada = resolutor.resolver(elegida)
            estado.update { it.copy(buscando = null) }
            if (hallada == null) {
                alFallar()
                return@launch
            }
            alListo(
                ColaDeSpotify(
                    titulo = estado.value.titulo,
                    canciones = canciones,
                    desde = inicio,
                    preloadItem = hallada.toMediaMetadata(),
                    resolutor = resolutor,
                ),
            )
        }
    }
}

/**
 * 2.3.0 · Una lista de Spotify abierta desde la Biblioteca. Port de `SpotifyPlaylistDetailScreen` de Echo Music
 * (GPL-3.0), en español:
 * - arriba, Volver, **Buscar** dentro de la lista y **Resincronizar** (gira mientras trae la lista de Spotify);
 * - la portada grande sobre su propio color difuminado, el título, «Lista de Spotify» y «N canciones • 1 h 17 min»;
 * - **Reproducir** (si ya suena, pausa), **Aleatorio** y **Compartir**;
 * - las canciones en tarjetas agrupadas; la que suena lleva el indicador, y la que se busca, un círculo de carga.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaDeSpotifyScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ListaDeSpotifyViewModel = hiltViewModel(),
) {
    val estado by viewModel.ui.collectAsState()
    val conexion = LocalPlayerConnection.current
    val sonando by conexion?.mediaMetadata?.collectAsState() ?: remember { mutableStateOf(null) }
    val reproduciendo by conexion?.isEffectivelyPlaying?.collectAsState() ?: remember { mutableStateOf(false) }

    val alcance = rememberCoroutineScope()
    val avisos = remember { SnackbarHostState() }
    val lista = rememberLazyListState()
    val contexto = LocalContext.current

    var buscando by rememberSaveable { mutableStateOf(false) }
    var consulta by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val foco = remember { FocusRequester() }
    LaunchedEffect(buscando) { if (buscando) foco.requestFocus() }
    if (buscando) {
        BackHandler {
            buscando = false
            consulta = TextFieldValue()
        }
    }

    // El ícono de Resincronizar gira mientras carga (vuelta completa, sin quedarse a medias).
    val giro = remember { Animatable(0f) }
    var pedirGiro by remember { mutableStateOf(false) }
    LaunchedEffect(estado.cargando, pedirGiro) {
        if (estado.cargando || pedirGiro) {
            while (estado.cargando || pedirGiro) {
                pedirGiro = false
                giro.animateTo(giro.value + 360f, tween(durationMillis = 700, easing = LinearEasing))
            }
            giro.snapTo(giro.value % 360f)
        }
    }

    val filtradas = remember(estado.canciones, consulta) {
        if (consulta.text.isEmpty()) {
            estado.canciones
        } else {
            estado.canciones.filter { c ->
                c.name.contains(consulta.text, ignoreCase = true) ||
                    c.artists.any { it.name.contains(consulta.text, ignoreCase = true) }
            }
        }
    }
    val mostradas = if (buscando) filtradas else estado.canciones

    // Qué canción de la lista suena: la que el resolutor encontró con el mismo id (o, si no, el mismo título).
    fun esLaQueSuena(c: SpotifyTrack): Boolean {
        val actual = sonando ?: return false
        return viewModel.resolutor.guardada(c.id)?.id == actual.id || c.name.equals(actual.title, ignoreCase = true)
    }
    val listaSonando = estado.canciones.any { esLaQueSuena(it) }

    val barraTransparente by remember {
        derivedStateOf { lista.firstVisibleItemIndex == 0 && lista.firstVisibleItemScrollOffset < 150 }
    }

    val avisarQueNo: (String?) -> Unit = { nombre ->
        alcance.launch {
            avisos.showSnackbar(
                if (nombre != null) contexto.getString(R.string.spotify_no_encontrada_nombre, nombre)
                else contexto.getString(R.string.spotify_no_encontrada),
            )
        }
    }
    val tocar: (List<SpotifyTrack>, Int) -> Unit = { canciones, desde ->
        viewModel.tocar(
            canciones = canciones,
            desde = desde,
            alListo = { cola -> conexion?.playQueue(cola) },
            alFallar = { avisarQueNo(canciones.getOrNull(desde)?.name) },
        )
    }

    Box(Modifier.fillMaxSize()) {
        if (estado.cargando && estado.canciones.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(36.dp), color = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            LazyColumn(
                state = lista,
                modifier = Modifier.fillMaxSize(),
                contentPadding = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues(),
            ) {
                if (!buscando) {
                    item(key = "cabecera") {
                        CabeceraDeListaSpotify(
                            titulo = estado.titulo,
                            portada = estado.portada,
                            canciones = estado.canciones,
                            sonando = reproduciendo && listaSonando,
                            alReproducir = {
                                if (listaSonando) conexion?.togglePlayPause() else tocar(estado.canciones, 0)
                            },
                            alAleatorio = { tocar(estado.canciones.shuffled(), 0) },
                            alCompartir = {
                                val enlace = if (viewModel.listaId == RUTA_ME_GUSTA) {
                                    "https://open.spotify.com/collection/tracks"
                                } else {
                                    "https://open.spotify.com/playlist/${viewModel.listaId}"
                                }
                                compartir(contexto, "${estado.titulo}: $enlace")
                            },
                        )
                    }
                }

                if (estado.error) {
                    item(key = "error") {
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
                            TextButton(onClick = viewModel::cargar) { Text(stringResource(R.string.retry)) }
                        }
                    }
                }

                if (buscando && mostradas.isEmpty()) {
                    item(key = "sin_resultados") {
                        EmptyPlaceholder(
                            icon = R.drawable.search,
                            text = stringResource(R.string.no_results_found),
                            modifier = Modifier.padding(top = 64.dp),
                        )
                    }
                }

                itemsIndexed(mostradas, key = { i, c -> "${c.id}_$i" }) { i, cancion ->
                    val esActual = esLaQueSuena(cancion)
                    val duracion = if (cancion.durationMs > 0) makeTimeString(cancion.durationMs.toLong()) else null
                    ListItem(
                        title = cancion.name,
                        subtitle = {
                            val linea = joinByBullet(cancion.artists.joinToString(", ") { it.name }, duracion)
                            if (linea.isNotBlank()) {
                                Text(
                                    linea,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        thumbnailContent = {
                            Box(Modifier.size(ListThumbnailSize), contentAlignment = Alignment.Center) {
                                AsyncImage(
                                    model = SpotifyMapper.getTrackThumbnail(cancion),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                )
                                if (estado.buscando == cancion.id || esActual) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                            .background(Color.Black.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when {
                                            estado.buscando == cancion.id -> CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                            )
                                            reproduciendo -> PlayingIndicator(
                                                color = Color.White,
                                                modifier = Modifier.height(20.dp),
                                            )
                                            else -> Icon(
                                                painterResource(R.drawable.play),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        trailingContent = {
                            IconButton(onClick = {
                                compartir(contexto, "${cancion.name}: https://open.spotify.com/track/${cancion.id}")
                            }) {
                                Icon(
                                    painterResource(R.drawable.more_vert),
                                    contentDescription = stringResource(R.string.share),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                        },
                        shape = listItemShape(i, mostradas.size),
                        isActive = esActual,
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (esActual) conexion?.togglePlayPause() else tocar(mostradas, i)
                        },
                    )
                }
            }
        }

        TopAppBar(
            title = {
                if (buscando) {
                    TextField(
                        value = consulta,
                        onValueChange = { consulta = it },
                        placeholder = {
                            Text(stringResource(R.string.search), style = MaterialTheme.typography.titleLarge)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth().focusRequester(foco),
                    )
                } else {
                    AnimatedVisibility(visible = !barraTransparente, enter = fadeIn(), exit = fadeOut()) {
                        Text(estado.titulo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (buscando) {
                            buscando = false
                            consulta = TextFieldValue()
                        } else {
                            navController.navigateUp()
                        }
                    },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), CircleShape),
                ) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
                }
            },
            actions = {
                if (buscando) {
                    if (consulta.text.isNotEmpty()) {
                        IconButton(onClick = { consulta = TextFieldValue() }) {
                            Icon(painterResource(R.drawable.close), contentDescription = null)
                        }
                    }
                } else {
                    IconButton(
                        onClick = { buscando = true },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(painterResource(R.drawable.search), contentDescription = stringResource(R.string.search))
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            pedirGiro = true
                            alcance.launch {
                                val bien = viewModel.resincronizar()
                                Toast.makeText(
                                    contexto,
                                    if (bien) R.string.spotify_resincronizada else R.string.spotify_no_resincronizo,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(
                            painterResource(R.drawable.cached),
                            contentDescription = stringResource(R.string.spotify_resincronizar),
                            modifier = Modifier.graphicsLayer { rotationZ = giro.value },
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = if (barraTransparente && !buscando) Color.Transparent else MaterialTheme.colorScheme.surface,
            ),
            scrollBehavior = scrollBehavior,
        )

        SnackbarHost(hostState = avisos, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private fun compartir(contexto: android.content.Context, texto: String) {
    val intento = Intent().apply {
        action = Intent.ACTION_SEND
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    contexto.startActivity(Intent.createChooser(intento, null))
}

@Composable
private fun CabeceraDeListaSpotify(
    titulo: String,
    portada: String?,
    canciones: List<SpotifyTrack>,
    sonando: Boolean,
    alReproducir: () -> Unit,
    alAleatorio: () -> Unit,
    alCompartir: () -> Unit,
) {
    val densidad = LocalDensity.current
    val arriba = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val subirFondo = with(densidad) { -(arriba + AppBarHeight).roundToPx() }

    Box(Modifier.fillMaxWidth()) {
        // El color de la portada, difuminado, llega hasta debajo de la barra de estado (como en Echo).
        OnlineBlur(
            thumbnailUrl = portada,
            modifier = Modifier.matchParentSize().offset { IntOffset(0, subirFondo) },
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().padding(horizontal = 48.dp), contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = portada,
                    contentDescription = titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .then(
                            if (LocalConfiguration.current.screenWidthDp > 600) Modifier.size(300.dp)
                            else Modifier.fillMaxWidth().aspectRatio(1f),
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                titulo,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.spotify_lista_de_spotify),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Spacer(Modifier.height(16.dp))
            val totalMs = remember(canciones) { canciones.sumOf { it.durationMs.toLong() } }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                val cuantas = pluralStringResource(R.plurals.n_song, canciones.size, canciones.size)
                val segundos = totalMs / 1000
                val horas = segundos / 3600
                val minutos = (segundos % 3600) / 60
                val dura = when {
                    totalMs <= 0 -> null
                    horas > 0 -> "$horas h $minutos min"
                    else -> "$minutos min"
                }
                Text(
                    joinByBullet(cuantas, dura),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = alReproducir,
                    enabled = canciones.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painterResource(if (sonando) R.drawable.pause else R.drawable.play),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (sonando) R.string.pause else R.string.play),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Button(
                    onClick = alAleatorio,
                    enabled = canciones.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(painterResource(R.drawable.shuffle), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.shuffle),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    onClick = alCompartir,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            painterResource(R.drawable.share),
                            contentDescription = stringResource(R.string.share),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
