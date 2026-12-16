package com.cglabs.lifemusic.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.ChipSortTypeKey
import com.cglabs.lifemusic.constants.LibraryFilter
import com.cglabs.lifemusic.ui.component.ChipsRow
import com.cglabs.lifemusic.utils.rememberEnumPreference
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.constants.FloatingToolbarBottomPadding
import com.cglabs.lifemusic.constants.MiniPlayerBottomSpacing
import com.cglabs.lifemusic.constants.MiniPlayerHeight
import com.cglabs.lifemusic.constants.NavigationBarHeight
import com.cglabs.lifemusic.ui.component.TextFieldDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import com.cglabs.lifemusic.LocalEstadoBarraDeArriba
import com.cglabs.lifemusic.constants.AppBarHeight
import com.cglabs.lifemusic.ui.utils.resetHeightOffset
import kotlin.math.roundToInt

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun LibraryScreen(navController: NavController) {
    var filterType by rememberEnumPreference(ChipSortTypeKey, LibraryFilter.LIBRARY)
    var showFabMenu by remember { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
    var showYoutubeImportDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistOptionsDialog by rememberSaveable { mutableStateOf(false) }
    var showAiPlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showGusto by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    val paginas = rememberPagerState { 2 }

    BackHandler(enabled = filterType != LibraryFilter.LIBRARY || paginas.currentPage == 1) {
        if (paginas.currentPage == 1) {
            alcance.launch { paginas.animateScrollToPage(0) }
        } else {
            filterType = LibraryFilter.LIBRARY
        }
    }

    val filterContent = @Composable {
        Row {
            ChipsRow(
                chips =
                listOf(
                    LibraryFilter.PLAYLISTS to stringResource(R.string.filter_playlists),
                    LibraryFilter.SONGS to stringResource(R.string.filter_songs),
                    LibraryFilter.ALBUMS to stringResource(R.string.filter_albums),
                    LibraryFilter.ARTISTS to stringResource(R.string.filter_artists),
                    LibraryFilter.LOCAL to stringResource(R.string.filter_local),
                ),
                currentValue = filterType,
                onValueUpdate = {
                    filterType =
                        if (filterType == it) {
                            LibraryFilter.LIBRARY
                        } else {
                            it
                        }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    val currentInsets = LocalPlayerAwareWindowInsets.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val fabHeightPlusSpacing = 140.dp
    val newInsets = remember(currentInsets, density, layoutDirection) {
        object : WindowInsets {
            override fun getLeft(density: Density, layoutDirection: LayoutDirection) = currentInsets.getLeft(density, layoutDirection)
            override fun getTop(density: Density) = currentInsets.getTop(density)
            override fun getRight(density: Density, layoutDirection: LayoutDirection) = currentInsets.getRight(density, layoutDirection)
            override fun getBottom(density: Density) = currentInsets.getBottom(density) + with(density) { fabHeightPlusSpacing.roundToPx() }
        }
    }
    // 2.3.0 · La cabecera de la Biblioteca (píldoras + interruptor) va encima de las dos páginas y se recoge al
    // bajar, pegada a la barra del título; al subir vuelve. Antes quedaba fija y, cuando la barra se escondía,
    // dejaba un hueco arriba (probado en el S25 de CG el 14-12).
    val barraDeArriba = LocalEstadoBarraDeArriba.current
    val barraPx = with(density) { AppBarHeight.toPx() }
    var altoCabecera by remember { mutableIntStateOf(0) }
    // Cuánto se ha recogido todo el bloque (barra + cabecera), en píxeles: de 0 a -(barra + cabecera).
    val recogido = remember { mutableFloatStateOf(0f) }
    val conexionCabecera = remember(barraPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Al tirar hacia abajo con la lista ya arriba, la cabecera también vuelve.
                val delta = consumed.y + if (available.y > 0f) available.y else 0f
                recogido.floatValue = (recogido.floatValue + delta).coerceIn(-(barraPx + altoCabecera), 0f)
                return Offset.Zero
            }
        }
    }
    // Las páginas empiezan justo debajo de la barra de estado; su lista deja libre lo que miden la barra del
    // título y la cabecera, que van por encima.
    val insetsDePaginas = remember(newInsets, altoCabecera, barraPx) {
        object : WindowInsets {
            override fun getLeft(density: Density, layoutDirection: LayoutDirection) = newInsets.getLeft(density, layoutDirection)
            override fun getTop(density: Density) = barraPx.roundToInt() + altoCabecera
            override fun getRight(density: Density, layoutDirection: LayoutDirection) = newInsets.getRight(density, layoutDirection)
            override fun getBottom(density: Density) = newInsets.getBottom(density)
        }
    }
    // Al cambiar de página todo vuelve a verse: la otra lista puede estar arriba del todo.
    LaunchedEffect(paginas.settledPage) {
        recogido.floatValue = 0f
        barraDeArriba?.resetHeightOffset()
    }

    CompositionLocalProvider(LocalPlayerAwareWindowInsets provides newInsets) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            when (filterType) {
                LibraryFilter.LIBRARY -> {
                    val barraDeEstado = with(density) { (newInsets.getTop(density) - barraPx.roundToInt()).coerceAtLeast(0).toDp() }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = barraDeEstado)
                            .clipToBounds()
                            .nestedScroll(conexionCabecera),
                    ) {
                        CompositionLocalProvider(LocalPlayerAwareWindowInsets provides insetsDePaginas) {
                            HorizontalPager(
                                state = paginas,
                                beyondViewportPageCount = 1,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxSize(),
                            ) { pagina ->
                                if (pagina == 0) {
                                    LibraryMixScreen(navController, filterContent = {})
                                } else {
                                    BibliotecaSpotify(navController)
                                }
                            }
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .offset {
                                    // Pegada al borde de abajo de la barra del título, y se recoge 1 a 1 con el dedo.
                                    val barra = barraDeArriba?.heightOffset ?: 0f
                                    val propio = (recogido.floatValue - barra).coerceIn(-altoCabecera.toFloat(), 0f)
                                    IntOffset(0, (barraPx + barra + propio).roundToInt())
                                }
                                .onSizeChanged { altoCabecera = it.height }
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            filterContent()
                            InterruptorBiblioteca(
                                fraccion = paginas.currentPage + paginas.currentPageOffsetFraction,
                                onCambio = { spotify ->
                                    alcance.launch { paginas.animateScrollToPage(if (spotify) 1 else 0) }
                                },
                            )
                        }
                    }
                }
            LibraryFilter.PLAYLISTS -> LibraryPlaylistsScreen(navController, filterContent)
            LibraryFilter.SONGS -> LibrarySongsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY })

            LibraryFilter.ALBUMS -> LibraryAlbumsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY })

            LibraryFilter.ARTISTS -> LibraryArtistsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY })

            LibraryFilter.LOCAL -> LocalSongScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY },
                isEmbedded = true
            )
        }
        }
    }

    if (filterType == LibraryFilter.LIBRARY) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
                .padding(end = 16.dp, bottom = 20.dp),
        ) {
            androidx.compose.material3.FloatingActionButton(
                onClick = { showFabMenu = true },
                modifier = Modifier.align(Alignment.BottomEnd),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(painter = painterResource(R.drawable.add), contentDescription = stringResource(R.string.create_playlist))
            }
        }
    }

    if (showFabMenu) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showFabMenu = false }) {
            com.cglabs.lifemusic.ui.component.Material3SettingsGroup(
                compact = true,
                items = listOf(
                    com.cglabs.lifemusic.ui.component.Material3SettingsItem(
                        title = { Text(stringResource(R.string.create_playlist)) },
                        icon = painterResource(R.drawable.add),
                        onClick = {
                            showFabMenu = false
                            showCreatePlaylistOptionsDialog = true
                        },
                    ),
                    com.cglabs.lifemusic.ui.component.Material3SettingsItem(
                        title = { Text(stringResource(R.string.biblioteca_crear_desde_gusto)) },
                        icon = painterResource(R.drawable.playlist_play),
                        onClick = {
                            showFabMenu = false
                            showGusto = true
                        },
                    ),
                    com.cglabs.lifemusic.ui.component.Material3SettingsItem(
                        title = { Text(stringResource(R.string.import_playlist)) },
                        icon = painterResource(R.drawable.download),
                        onClick = {
                            showFabMenu = false
                            showImportMenu = true
                        },
                    ),
                ),
            )
        }
    }

    if (showImportMenu && filterType == LibraryFilter.LIBRARY) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showImportMenu = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                androidx.compose.material3.ListItem(
                    headlineContent = { Text(stringResource(R.string.import_playlist)) },
                    supportingContent = { Text("Spotify") },
                    modifier = Modifier.clickable {
                        showImportMenu = false
                        navController.navigate("settings/spotify_import")
                    },
                )
                androidx.compose.material3.ListItem(
                    headlineContent = { Text("YouTube Music") },
                    modifier = Modifier.clickable {
                        showImportMenu = false
                        showYoutubeImportDialog = true
                    },
                )
            }
        }
    }

    if (filterType == LibraryFilter.PLAYLISTS) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(
                    end = 16.dp,
                    bottom = FloatingToolbarBottomPadding + NavigationBarHeight + MiniPlayerBottomSpacing + MiniPlayerHeight + 16.dp
                )
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.create_playlist)) },
                    icon = { Icon(painter = painterResource(R.drawable.add), contentDescription = "Create playlist") },
                    onClick = { showCreatePlaylistOptionsDialog = true },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                
                Box {
                    ExtendedFloatingActionButton(
                        text = { Text(stringResource(R.string.import_playlist)) },
                        icon = { Icon(painter = painterResource(R.drawable.download), contentDescription = "Import playlist") },
                        onClick = { showImportMenu = true },
                        shape = androidx.compose.foundation.shape.CircleShape,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                    
                    DropdownMenu(
                        expanded = showImportMenu,
                        onDismissRequest = { showImportMenu = false }
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Import from Spotify") },
                            onClick = {
                                showImportMenu = false
                                navController.navigate("settings/spotify_import")
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Import from YouTube Music") },
                            onClick = {
                                showImportMenu = false
                                showYoutubeImportDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showYoutubeImportDialog) {
        var url by remember { mutableStateOf(TextFieldValue("")) }
        com.cglabs.lifemusic.ui.component.TextFieldDialog(
            icon = { Icon(painter = painterResource(R.drawable.link), contentDescription = null) },
            title = {
                Column {
                    Text(text = "Import playlist from YouTube Music")
                    Text(
                        text = "Paste the public YouTube Music playlist link below",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            },
            initialTextFieldValue = url,
            autoFocus = true,
            onDismiss = { showYoutubeImportDialog = false },
            onDone = { finalUrl ->
                val listId = Regex("[?&]list=([a-zA-Z0-9_-]+)").find(finalUrl)?.groupValues?.get(1)
                if (listId != null) {
                    navController.navigate("online_playlist/$listId")
                } else {
                    android.widget.Toast.makeText(context, "Invalid playlist URL", android.widget.Toast.LENGTH_SHORT).show()
                }
                showYoutubeImportDialog = false
            }
        )
    }

    if (showCreatePlaylistDialog) {
        com.cglabs.lifemusic.ui.component.CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            initialTextFieldValue = null,
            allowSyncing = true,
            onPlaylistCreated = { playlistId ->
                showCreatePlaylistDialog = false
                navController.navigate("local_playlist/$playlistId")
            }
        )
    }

    if (showCreatePlaylistOptionsDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCreatePlaylistOptionsDialog = false },
            title = { Text(stringResource(R.string.create_playlist)) },
            text = { Text(stringResource(R.string.crear_lista_pregunta)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showCreatePlaylistOptionsDialog = false
                    showAiPlaylistDialog = true
                }) {
                    Text(stringResource(R.string.crear_lista_ia))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showCreatePlaylistOptionsDialog = false
                    showCreatePlaylistDialog = true
                }) {
                    Text(stringResource(R.string.crear_lista_normal))
                }
            }
        )
    }

    if (showGusto) {
        DialogoDeGusto(
            onCerrar = { showGusto = false },
            onLista = { id ->
                showGusto = false
                navController.navigate("local_playlist/$id")
            },
        )
    }

    if (showAiPlaylistDialog) {
        com.cglabs.lifemusic.ui.component.CreateAiPlaylistDialog(
            onDismiss = { showAiPlaylistDialog = false },
            onPlaylistCreated = { playlistId ->
                showAiPlaylistDialog = false
                navController.navigate("local_playlist/$playlistId")
            }
        )
    }
}
