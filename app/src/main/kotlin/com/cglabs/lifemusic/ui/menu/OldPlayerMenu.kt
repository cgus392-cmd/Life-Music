package com.cglabs.lifemusic.ui.menu

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.media3.common.Player
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.music.innertube.YouTube
import com.cglabs.lifemusic.LocalDatabase
import com.cglabs.lifemusic.LocalDownloadUtil
import com.cglabs.lifemusic.LocalListenTogetherManager
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.EnableExportAsMp3Key
import com.cglabs.lifemusic.constants.ExportDirectoryUriKey
import com.cglabs.lifemusic.constants.ExportedSongIdsKey
import com.cglabs.lifemusic.constants.ExportingSongIdsKey
import com.cglabs.lifemusic.constants.ListItemHeight
import com.cglabs.lifemusic.extensions.toggleRepeatMode
import com.cglabs.lifemusic.listentogether.RoomRole
import com.cglabs.lifemusic.models.MediaMetadata
import com.cglabs.lifemusic.models.toMediaMetadata
import com.cglabs.lifemusic.playback.ExoDownloadService
import com.cglabs.lifemusic.ui.component.BottomSheetState
import com.cglabs.lifemusic.ui.component.ListDialog
import com.cglabs.lifemusic.ui.component.Material3MenuGroup
import com.cglabs.lifemusic.ui.component.Material3MenuItemData
import com.cglabs.lifemusic.ui.component.NewAction
import com.cglabs.lifemusic.ui.component.NewActionGrid
import com.cglabs.lifemusic.ui.component.VolumeSlider
import com.cglabs.lifemusic.utils.rememberPreference
import com.cglabs.lifemusic.viewmodels.CachePlaylistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun OldPlayerMenu(
    mediaMetadata: MediaMetadata?,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    onShowDetailsDialog: () -> Unit,
    onDismiss: () -> Unit,
) {
    mediaMetadata ?: return
    val context = LocalContext.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val coroutineScope = rememberCoroutineScope()
    val playerVolume = playerConnection.service.playerVolume.collectAsState()
    val hojaDeLaFicha = com.cglabs.lifemusic.ui.component.LocalBottomSheetPageState.current


    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }
    val castVolume by castHandler?.castVolume?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    val castDeviceName by castHandler?.castDeviceName?.collectAsState() ?: remember { mutableStateOf<String?>(null) }

    val download by LocalDownloadUtil.current.getDownload(mediaMetadata.id).collectAsState(initial = null)

    // 2.x · Karaoke propio (beta): solo para canciones que ya estan en el telefono.
    val karaoke = opcionesKaraoke(mediaMetadata.id, mediaMetadata.title, download?.state == Download.STATE_COMPLETED, onDismiss)

    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest by listenTogetherManager?.guestPlaybackRestricted?.collectAsState(initial = false) ?: remember { mutableStateOf(false) }

    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val librarySong by database.song(mediaMetadata.id).collectAsState(initial = null)
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()

    val artists = remember(mediaMetadata.artists) {
        mediaMetadata.artists.filter { it.id != null }
    }

    val ringtoneViewModel = com.cglabs.lifemusic.LocalRingtoneViewModel.current

    val (enableExportAsMp3) = rememberPreference(key = EnableExportAsMp3Key, defaultValue = false)
    val (exportDirectoryUri) = rememberPreference(key = ExportDirectoryUriKey, defaultValue = "")
    val (exportingSongIds) = rememberPreference(key = ExportingSongIdsKey, defaultValue = "")
    val (exportedSongIds) = rememberPreference(key = ExportedSongIdsKey, defaultValue = "")
    val (apartadasCanciones, setApartadasCanciones) =
        rememberPreference(com.cglabs.lifemusic.constants.NoVaConmigoCancionesKey, emptySet())
    val (apartadosArtistas, setApartadosArtistas) =
        rememberPreference(com.cglabs.lifemusic.constants.NoVaConmigoArtistasKey, emptySet())
    val (apartadosAlbumes, setApartadosAlbumes) =
        rememberPreference(com.cglabs.lifemusic.constants.NoVaConmigoAlbumesKey, emptySet())

    val isExporting = remember(exportingSongIds, mediaMetadata.id) { exportingSongIds.split(",").contains(mediaMetadata.id) }
    val isExported = remember(exportedSongIds, mediaMetadata.id) { exportedSongIds.split(",").contains(mediaMetadata.id) }

    var showChoosePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showListenTogetherDialog by rememberSaveable { mutableStateOf(false) }
    var showSelectArtistDialog by rememberSaveable { mutableStateOf(false) }
    var showPitchTempoDialog by rememberSaveable { mutableStateOf(false) }
    var refetchIconDegree by remember { mutableFloatStateOf(0f) }
    val cacheViewModel = hiltViewModel<CachePlaylistViewModel>()
    val rotationAnimation by animateFloatAsState(
        targetValue = refetchIconDegree,
        animationSpec = tween(durationMillis = 800, easing = LinearEasing),
        label = ""
    )

    AddToPlaylistDialog(
        isVisible = showChoosePlaylistDialog,
        onGetSong = { playlist ->
            database.transaction { insert(mediaMetadata) }
            coroutineScope.launch(Dispatchers.IO) {
                playlist.playlist.browseId?.let { YouTube.addToPlaylist(it, mediaMetadata.id) }
            }
            onDismiss()
            listOf(mediaMetadata.id)
        },
        onDismiss = { showChoosePlaylistDialog = false }
    )

    ListenTogetherDialog(
        visible = showListenTogetherDialog,
        mediaMetadata = mediaMetadata,
        onDismiss = { showListenTogetherDialog = false }
    )

    if (showSelectArtistDialog) {
        ListDialog(onDismiss = { showSelectArtistDialog = false }) {
            items(artists) { artist ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .height(ListItemHeight)
                        .clickable {
                            navController.navigate("artist/${artist.id}")
                            showSelectArtistDialog = false
                            playerBottomSheetState.collapseSoft()
                            onDismiss()
                        }
                        .padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = artist.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showPitchTempoDialog) {
        TempoPitchDialog(onDismiss = { showPitchTempoDialog = false })
    }

    if (isCasting && castDeviceName != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.cast),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.casting_to, castDeviceName ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }


    LazyColumn(
        contentPadding = PaddingValues(
            start = 0.dp,
            top = 0.dp,
            end = 0.dp,
            bottom = 8.dp + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
        ),
    ) {
        
        item {
            val startingRadioText = stringResource(R.string.starting_radio)
            NewActionGrid(
                actions = listOfNotNull(
                    if (!isListenTogetherGuest) {
                        NewAction(
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.radio),
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            text = stringResource(R.string.start_an_radio),
                            onClick = {
                                Toast.makeText(context, startingRadioText, Toast.LENGTH_SHORT).show()
                                playerConnection.startRadioSeamlessly()
                                onDismiss()
                            }
                        )
                    } else null,
                    NewAction(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.playlist_add),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        text = stringResource(R.string.add_to_an_playlist),
                        onClick = { showChoosePlaylistDialog = true }
                    ),
                    NewAction(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.share),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        text = stringResource(R.string.share),
                        onClick = {
                            val intent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "https://music.youtube.com/watch?v=${mediaMetadata.id}"
                                )
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, null))
                            onDismiss()
                        }
                    )
                ),
                columns = if (isListenTogetherGuest) 2 else 3,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        
        item {
            Material3MenuGroup(
                items = buildList {
                    add(
                        Material3MenuItemData(
                            customComposable = {
                                com.cglabs.lifemusic.ui.component.CastButton(asMenuItem = true)
                            }
                        )
                    )
                    
                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.ambient_mode)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.fullscreen),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                navController.navigate("ambient_mode")
                                playerBottomSheetState.collapseSoft()
                                onDismiss()
                            }
                        )
                    )

                    // Clip: un video corto del modo ambiente para las historias.
                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.clip_titulo)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.slow_motion_video),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                onDismiss()
                                com.cglabs.lifemusic.clip.ClipLanzador.abrir()
                            }
                        )
                    )

                    // 2.3.0 · Lo tenian los demas reproductores y Gota no (pedido de CG, 15-12).
                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.canvas_recargar)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.refresh),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                com.cglabs.lifemusic.ui.player.CanvasArtworkPlaybackCache.recargar(mediaMetadata.id)
                                android.widget.Toast.makeText(
                                    context, context.getString(R.string.canvas_recargando), android.widget.Toast.LENGTH_SHORT,
                                ).show()
                                onDismiss()
                            }
                        )
                    )

                    if (!isListenTogetherGuest) {
                        add(
                            Material3MenuItemData(
                                title = { Text(stringResource(R.string.shuffle)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.shuffle),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (shuffleModeEnabled) MaterialTheme.colorScheme.primary else androidx.compose.material3.LocalContentColor.current
                                    )
                                },
                                onClick = {
                                    playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                                    onDismiss()
                                }
                            )
                        )
                    }

                    
                    when (download?.state) {
                        Download.STATE_COMPLETED -> {
                            add(
                                Material3MenuItemData(
                                    title = { Text(stringResource(R.string.remove_download)) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.offline),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    onClick = {
                                        DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, mediaMetadata.id, false)
                                        onDismiss()
                                    }
                                )
                            )
                        }
                        Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                            add(
                                Material3MenuItemData(
                                    title = { Text(stringResource(R.string.downloading)) },
                                    icon = {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                    },
                                    onClick = {
                                        DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, mediaMetadata.id, false)
                                        onDismiss()
                                    }
                                )
                            )
                        }
                        else -> {
                            add(
                                Material3MenuItemData(
                                    title = { Text(stringResource(R.string.action_download)) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.download),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    onClick = {
                                        database.transaction { insert(mediaMetadata) }
                                        val downloadRequest = DownloadRequest.Builder(mediaMetadata.id, mediaMetadata.id.toUri())
                                            .setCustomCacheKey(mediaMetadata.id)
                                            .setData(mediaMetadata.title.toByteArray())
                                            .build()
                                        DownloadService.sendAddDownload(context, ExoDownloadService::class.java, downloadRequest, false)
                                        onDismiss()
                                    }
                                )
                            )
                        }
                    }

                    if (enableExportAsMp3) {
                        when {
                            isExporting -> add(
                                Material3MenuItemData(
                                    title = { Text(text = stringResource(R.string.exporting)) },
                                    icon = {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp
                                        )
                                    },
                                    onClick = {}
                                )
                            )
                            isExported -> add(
                                Material3MenuItemData(
                                    title = { Text(text = stringResource(R.string.action_exported)) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.folder_managed),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    onClick = {}
                                )
                            )
                            else -> add(
                                Material3MenuItemData(
                                    title = { Text(text = stringResource(R.string.action_export)) },
                                    icon = {
                                        Icon(
                                            painter = painterResource(R.drawable.file_export),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    onClick = {
                                        if (exportDirectoryUri.isBlank()) {
                                            android.widget.Toast.makeText(context, context.getString(R.string.export_directory_not_set), android.widget.Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        } else {
                                            onDismiss()
                                            com.cglabs.lifemusic.playback.AudioExportService.start(
                                                context = context,
                                                songId = mediaMetadata.id,
                                                songTitle = mediaMetadata.title,
                                                songArtist = artists.joinToString(", ") { it.name },
                                                songAlbum = mediaMetadata.album?.title ?: "",
                                                artworkUrl = mediaMetadata.thumbnailUrl ?: "",
                                                targetDirectoryUri = exportDirectoryUri
                                            )
                                        }
                                    }
                                )
                            )
                        }
                    }

                    
                    val isLiked = currentSong?.song?.liked == true
                    add(
                        Material3MenuItemData(
                            title = { Text(stringResource(if (isLiked) R.string.liked else R.string.like)) },
                            icon = {
                                Icon(
                                    painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = if (isLiked) MaterialTheme.colorScheme.error else androidx.compose.material3.LocalContentColor.current
                                )
                            },
                            onClick = {
                                playerConnection.toggleLike()
                                onDismiss()
                            }
                        )
                    )

                    
                    if (!isListenTogetherGuest) {
                        add(
                            Material3MenuItemData(
                                title = { Text(stringResource(R.string.repeat)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(
                                            when (repeatMode) {
                                                Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL -> R.drawable.repeat
                                                Player.REPEAT_MODE_ONE -> R.drawable.repeat_one
                                                else -> R.drawable.repeat
                                            }
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else androidx.compose.material3.LocalContentColor.current
                                    )
                                },
                                onClick = {
                                    playerConnection.player.toggleRepeatMode()
                                }
                            )
                        )
                    }

                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.refetch)) },
                            description = { Text(text = stringResource(R.string.refetch_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.sync),
                                    contentDescription = null,
                                    modifier = Modifier.graphicsLayer(rotationZ = rotationAnimation)
                                )
                            },
                            onClick = {
                                refetchIconDegree -= 360
                                cacheViewModel.removeSongFromCache(mediaMetadata.id)
                                androidx.media3.exoplayer.offline.DownloadService.sendRemoveDownload(context, com.cglabs.lifemusic.playback.ExoDownloadService::class.java, mediaMetadata.id, false)
                                val intent = android.content.Intent(context, com.cglabs.lifemusic.playback.MusicService::class.java).apply {
                                    action = "com.cglabs.lifemusic.ACTION_CLEAR_SONG_CACHE"
                                    putExtra("songId", mediaMetadata.id)
                                }
                                context.startService(intent)
                                coroutineScope.launch(Dispatchers.IO) {
                                    database.query { deleteFormat(mediaMetadata.id) }
                                    YouTube.queue(listOf(mediaMetadata.id)).onSuccess {
                                        val newSong = it.firstOrNull()
                                        if (newSong != null) {
                                            database.transaction {
                                                val songToUpdate = librarySong
                                                if (songToUpdate != null) {
                                                    update(songToUpdate, newSong.toMediaMetadata())
                                                } else {
                                                    insert(newSong.toMediaMetadata())
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    )
                }
            )
        }

        if (karaoke.isNotEmpty()) {
            item { Spacer(modifier = Modifier.height(12.dp)) }
            item { Material3MenuGroup(items = karaoke) }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }


        item {
            Material3MenuGroup(
                items = buildList {
                    if (artists.isNotEmpty()) {
                        add(
                            Material3MenuItemData(
                                title = { Text(text = stringResource(R.string.view_artist)) },
                                description = {
                                    Text(
                                        text = mediaMetadata.artists.joinToString { it.name },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.artist),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    if (mediaMetadata.artists.size == 1) {
                                        navController.navigate("artist/${mediaMetadata.artists[0].id}")
                                        playerBottomSheetState.collapseSoft()
                                        onDismiss()
                                    } else {
                                        showSelectArtistDialog = true
                                    }
                                }
                            )
                        )
                    }

                    mediaMetadata.album?.let { album ->
                        add(
                            Material3MenuItemData(
                                title = { Text(text = stringResource(R.string.view_album)) },
                                description = { Text(text = album.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.album),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    navController.navigate("album/${album.id}")
                                    playerBottomSheetState.collapseSoft()
                                    onDismiss()
                                }
                            )
                        )
                    }

                    val isInLibrary = librarySong?.song?.inLibrary != null
                    add(
                        Material3MenuItemData(
                            title = { 
                                Text(
                                    text = stringResource(
                                        if (isInLibrary) R.string.remove_from_library
                                        else R.string.add_to_library
                                    )
                                )
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(
                                        if (isInLibrary) R.drawable.library_add_check
                                        else R.drawable.library_add
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                playerConnection.toggleLibrary()
                                onDismiss()
                            }
                        )
                    )
                }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item {
            Material3MenuGroup(
                items = listOf(
                    Material3MenuItemData(
                        title = { Text(text = "Set as Ringtone") },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.notification),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onClick = {
                            if (ringtoneViewModel.hasSettingsPermission(context)) {
                                ringtoneViewModel.showTrimmer(
                                    mediaMetadata.id,
                                    mediaMetadata.title,
                                    mediaMetadata.artists.joinToString { it.name },
                                    mediaMetadata.duration
                                )
                            } else {
                                ringtoneViewModel.requestSettingsPermission(context)
                            }
                            onDismiss()
                        }
                    )
                )
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        
        item {
            Material3MenuGroup(
                items = buildList {
                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.listen_together)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.group),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = { showListenTogetherDialog = true }
                        )
                    )
                    if (isListenTogetherGuest) {
                        add(
                            Material3MenuItemData(
                                title = { Text(text = stringResource(R.string.resync)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.replay),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    listenTogetherManager?.requestSync()
                                    onDismiss()
                                }
                            )
                        )
                    }
                }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        
        item {
            Material3MenuGroup(
                items = buildList {
                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.details)) },
                            description = { Text(text = stringResource(R.string.details_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.info),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                onShowDetailsDialog()
                                onDismiss()
                            }
                        )
                    )
                    // 14-12 · La ficha de la canción también aquí: este es el menú de Gota y del reproductor clásico.
                    if (com.cglabs.lifemusic.ui.screens.FICHA_DE_CANCION_VISIBLE) add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.ficha_cancion)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.artist),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                onDismiss()
                                hojaDeLaFicha.show {
                                    com.cglabs.lifemusic.ui.screens.FichaDeCancionHoja(
                                        cancionId = mediaMetadata.id,
                                        titulo = mediaMetadata.title,
                                        artista = mediaMetadata.artists.firstOrNull()?.name,
                                        artistaId = mediaMetadata.artists.firstOrNull()?.id,
                                        album = mediaMetadata.album?.title,
                                        portada = mediaMetadata.thumbnailUrl,
                                        artistas = mediaMetadata.artists.map { it.name },
                                        alVerArtista = { id ->
                                            navController.navigate("artist/$id")
                                            playerBottomSheetState.collapseSoft()
                                        },
                                    )
                                }
                            }
                        )
                    )
                    // 14-12 · «Esto no va conmigo» también aquí: Grok lo puso solo en PlayerMenu, y Gota usa este menú.
                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.no_va_conmigo_cancion)) },
                            description = { Text(text = stringResource(R.string.no_va_conmigo_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.close),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                setApartadasCanciones(
                                    com.cglabs.lifemusic.contenido.NoVaConmigo.agregar(apartadasCanciones, mediaMetadata.id, mediaMetadata.title)
                                )
                                onDismiss()
                            }
                        )
                    )
                    mediaMetadata.artists.firstOrNull { it.id != null }?.let { artista ->
                        add(
                            Material3MenuItemData(
                                title = { Text(text = stringResource(R.string.no_va_conmigo_artista, artista.name)) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    setApartadosArtistas(
                                        com.cglabs.lifemusic.contenido.NoVaConmigo.agregar(apartadosArtistas, artista.id!!, artista.name)
                                    )
                                    onDismiss()
                                }
                            )
                        )
                    }
                    mediaMetadata.album?.let { album ->
                        add(
                            Material3MenuItemData(
                                title = { Text(text = stringResource(R.string.no_va_conmigo_album)) },
                                description = { Text(text = album.title) },
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                onClick = {
                                    setApartadosAlbumes(
                                        com.cglabs.lifemusic.contenido.NoVaConmigo.agregar(apartadosAlbumes, album.id, album.title)
                                    )
                                    onDismiss()
                                }
                            )
                        )
                    }

                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.audio_lab)) },
                            description = { Text(text = stringResource(R.string.audio_lab_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.equalizer),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                navController.navigate("settings/audio_lab")
                                playerBottomSheetState.collapseSoft()
                                onDismiss()
                            }
                        )
                    )

                    add(
                        Material3MenuItemData(
                            title = { Text(text = stringResource(R.string.advanced)) },
                            description = { Text(text = stringResource(R.string.advanced_desc)) },
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.tune),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            onClick = {
                                showPitchTempoDialog = true
                            }
                        )
                    )
                }
            )
        }
    }
}
