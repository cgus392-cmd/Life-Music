

package com.cglabs.lifemusic.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.WindowManager
import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.produceState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import coil3.size.Size as CoilSize
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.cglabs.lifemusic.LocalDatabase
import com.cglabs.lifemusic.LocalDownloadUtil
import com.cglabs.lifemusic.LocalListenTogetherManager
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.ui.component.HeartBurstIcon
import com.cglabs.lifemusic.ui.guia.objetivoDeGuia
import com.cglabs.lifemusic.constants.AudioQuality
import com.cglabs.lifemusic.constants.AudioQualityKey
import com.cglabs.lifemusic.constants.CropAlbumArtKey
import com.cglabs.lifemusic.constants.DarkModeKey
import com.cglabs.lifemusic.constants.HidePlayerThumbnailKey
import com.cglabs.lifemusic.constants.HideStatusBarOnFullscreenKey
import com.cglabs.lifemusic.constants.EnableLyricsThumbnailPlayPauseKey
import com.cglabs.lifemusic.constants.KeepScreenOn
import com.cglabs.lifemusic.constants.PlayerBackgroundStyle
import com.cglabs.lifemusic.constants.PlayerBackgroundStyleDefault
import com.cglabs.lifemusic.constants.PlayerBackgroundStyleKey
import com.cglabs.lifemusic.constants.PlayerButtonsStyle
import com.cglabs.lifemusic.constants.PlayerButtonsStyleKey
import com.cglabs.lifemusic.constants.PlayerHorizontalPadding
import com.cglabs.lifemusic.constants.QueuePeekHeight
import com.cglabs.lifemusic.constants.SliderStyle
import com.cglabs.lifemusic.constants.SliderStyleKey
import com.cglabs.lifemusic.constants.SquigglySliderKey
import com.cglabs.lifemusic.constants.SwipeLyricsKey
import com.cglabs.lifemusic.constants.ThumbnailCornerRadius
import com.cglabs.lifemusic.constants.UseNewPlayerDesignDefault
import com.cglabs.lifemusic.constants.UseNewPlayerDesignKey
import com.cglabs.lifemusic.db.entities.LyricsEntity
import com.cglabs.lifemusic.extensions.SwipeGesture
import com.cglabs.lifemusic.extensions.togglePlayPause
import com.cglabs.lifemusic.extensions.toggleRepeatMode
import com.cglabs.lifemusic.listentogether.RoomRole
import com.cglabs.lifemusic.models.MediaMetadata
import com.cglabs.lifemusic.playback.ExoDownloadService
import com.cglabs.lifemusic.appcore.getConnectedBluetoothDeviceName
import com.cglabs.lifemusic.appcore.isBuds
import com.cglabs.lifemusic.appcore.isSpeaker
import com.cglabs.lifemusic.appcore.AudioDeviceBottomSheet
import com.cglabs.lifemusic.ui.component.BottomSheet
import com.cglabs.lifemusic.ui.component.BottomSheetState
import com.cglabs.lifemusic.ui.component.CastButton
import com.cglabs.lifemusic.ui.component.LocalBottomSheetPageState
import com.cglabs.lifemusic.ui.component.LocalMenuState
import com.cglabs.lifemusic.ui.component.LifeLineSection
import com.cglabs.lifemusic.ui.component.Lyrics
import com.cglabs.lifemusic.ui.component.PlayerSliderTrack
import com.cglabs.lifemusic.ui.component.ResizableIconButton
import com.cglabs.lifemusic.ui.component.SquigglySlider
import com.cglabs.lifemusic.ui.component.WavySlider
import com.cglabs.lifemusic.ui.component.rememberBottomSheetState
import com.cglabs.lifemusic.ui.menu.OldPlayerMenu
import com.cglabs.lifemusic.ui.menu.PlayerMenu
import com.cglabs.lifemusic.ui.component.VolumeSlider
import com.cglabs.lifemusic.ui.screens.settings.DarkMode
import com.cglabs.lifemusic.ui.theme.PlayerColorExtractor
import com.cglabs.lifemusic.ui.theme.PlayerSliderColors
import com.cglabs.lifemusic.ui.utils.ShowMediaInfo
import com.cglabs.lifemusic.ui.utils.ShowOffsetDialog
import com.cglabs.lifemusic.utils.makeTimeString
import com.cglabs.lifemusic.utils.isLocalMediaId
import com.cglabs.lifemusic.utils.rememberEnumPreference
import com.cglabs.lifemusic.utils.rememberPreference
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt
import com.cglabs.lifemusic.ui.component.Icon as MIcon
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.DefaultLoadControl
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.cglabs.lifemusic.canvas.CanvasArtwork
import com.cglabs.lifemusic.constants.CanvasThumbnailAnimationKey
import com.cglabs.lifemusic.extensions.metadata
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Size

private data class WavyShape(
    val sides: Int,
    val indent: Float,
    val rotationDegrees: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val maxRadiusX = size.width / 2f
        val maxRadiusY = size.height / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f

        val steps = 120
        val rotationRad = rotationDegrees * Math.PI / 180.0
        for (i in 0..steps) {
            val angle = i * Math.PI * 2 / steps
            val bumpAngle = angle - rotationRad
            val r = 1f - indent + indent * cos(sides * bumpAngle)
            val x = cx + maxRadiusX * r * cos(angle)
            val y = cy + maxRadiusY * r * sin(angle)
            if (i == 0) path.moveTo(x.toFloat(), y.toFloat())
            else path.lineTo(x.toFloat(), y.toFloat())
        }
        path.close()
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
    /** La vista previa de Ajustes (30-11): el mismo reproductor en pequeno; no toca la ventana (barra de estado, pantalla encendida). */
    vistaPrevia: Boolean = false,
    /** Solo la vista previa: con valor abre (true) o cierra (false) la letra; null la deja en manos de la persona. */
    letraAbierta: Boolean? = null,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val (useNewPlayerDesign, onUseNewPlayerDesignChange) = rememberPreference(
        UseNewPlayerDesignKey,
        defaultValue = UseNewPlayerDesignDefault
    )
    val showCodecOnPlayer by rememberPreference(com.cglabs.lifemusic.constants.ShowCodecOnPlayerKey, false)
    val hidePlayerSlider by rememberPreference(com.cglabs.lifemusic.constants.HidePlayerSliderKey, false)
    val (hidePlayerThumbnail, onHidePlayerThumbnailChange) = rememberPreference(HidePlayerThumbnailKey, false)
    val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val isLocalMedia = mediaMetadata?.id?.isLocalMediaId() == true

    val playerBackgroundPref by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyleDefault
    )
    // 2.1.x · Reproductor «Gota» (24-11): manda en vertical; en horizontal queda el de siempre. Desde la 2.3.0 tambien
    // pinta la mezcla (MezclaGota). Los textos y los iconos van en blanco, como con el fondo borroso.
    val reproductorGota by rememberPreference(com.cglabs.lifemusic.constants.ReproductorGotaKey, false)
    val gotaActiva = reproductorGota &&
        LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
    val estadoGota = com.cglabs.lifemusic.ui.player.gota.rememberEstadoGota(
        activo = gotaActiva,
        id = mediaMetadata?.id,
        url = (mediaMetadata?.thumbnailUrl ?: playerConnection.player.currentMediaItem?.mediaMetadata?.artworkUri?.toString()),
    )
    val playerBackground = when {
        gotaActiva -> PlayerBackgroundStyle.BLUR
        isLocalMedia -> PlayerBackgroundStyle.DEFAULT
        else -> playerBackgroundPref
    }
    val playerButtonsStyle by rememberEnumPreference(
        key = PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val dataSaverEnabled by rememberPreference(key = com.cglabs.lifemusic.constants.DataSaverEnabledKey, defaultValue = false)
    val enableCanvasPref by rememberPreference(CanvasThumbnailAnimationKey, true)
    val enableCanvas = if (dataSaverEnabled) false else enableCanvasPref

    val shouldUseDarkButtonColors = remember(playerBackground, useDarkTheme) {
        when (playerBackground) {
            PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.GLOW_ANIMATED, PlayerBackgroundStyle.APPLE_MUSIC, PlayerBackgroundStyle.LIVE_MESH, PlayerBackgroundStyle.LIQUID_GLASS -> true
            PlayerBackgroundStyle.DEFAULT -> useDarkTheme
        }
    }
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isCrossfading by playerConnection.isCrossfading.collectAsState()
    val isAutomixing by playerConnection.isAutomixing.collectAsState()
    // 2.1.0 · Mixed Editor: la sesion esta mezclando (boton «Mezclar»). Pedido de CG, 09-11: que se
    // sepa siempre, con la etiqueta del formato en verde.
    val mezclando by playerConnection.service.mixedEditor.collectAsState()
    var mostrarModoMezcla by remember { mutableStateOf(false) }
    val automixDebug by playerConnection.automixDebugInfo.collectAsState()
    // 2.1.0 · El tocadiscos del Mixed Editor: un solo reloj para la caratula en tarjeta y para Apple Music.
    val tocadiscos = com.cglabs.lifemusic.ui.player.tocadiscos.rememberTocadiscos(estaAbierto = { state.isExpanded })
    val transiciones by playerConnection.transicionesAutomix.collectAsState()
    val automixDebugOverlayEnabled by rememberPreference(com.cglabs.lifemusic.constants.AutomixDebugOverlayKey, false)

    var currentAudioFormat by remember { mutableStateOf<androidx.media3.common.Format?>(null) }
    DisposableEffect(playerConnection, isCrossfading) {
        val playerToListen = playerConnection.player
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val audioTrack = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO }
                currentAudioFormat = audioTrack?.getTrackFormat(0)
            }
        }
        playerToListen.addListener(listener)
        currentAudioFormat = playerToListen.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO }?.getTrackFormat(0)
        onDispose {
            playerToListen.removeListener(listener)
        }
    }
    val swipeLyrics by rememberPreference(SwipeLyricsKey, false)
    val enableLyricsThumbnailPlayPause by rememberPreference(EnableLyricsThumbnailPlayPauseKey, false)
    val isKeepScreenOn by rememberPreference(KeepScreenOn, false)
    val keepScreenOn = isPlaying && isKeepScreenOn

    DisposableEffect(playerBackground, state.isExpanded, useDarkTheme, keepScreenOn, mediaMetadata?.id) {
        if (vistaPrevia) return@DisposableEffect onDispose { }
        val window = (context as? android.app.Activity)?.window
        if (window != null && state.isExpanded) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            
            val isLocal = mediaMetadata?.id?.isLocalMediaId() == true
            if (isLocal || playerBackground in listOf(PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.GLOW_ANIMATED, PlayerBackgroundStyle.APPLE_MUSIC, PlayerBackgroundStyle.LIVE_MESH)) {
                insetsController.isAppearanceLightStatusBars = false
            } else {
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
            }

            if (keepScreenOn && state.isExpanded)
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        
        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    val onBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val useBlackBackground =
        remember(isSystemInDarkTheme, darkTheme, pureBlack) {
            val useDarkTheme =
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            useDarkTheme && pureBlack
        }

    val playbackState by playerConnection.playbackState.collectAsState()
    val currentFormatEntity by database.format(mediaMetadata?.id).collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val automix by playerConnection.service.automixItems.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val isMuted by playerConnection.isMuted.collectAsState()
    val playerVolume by playerConnection.service.playerVolume.collectAsState()

    val (audioQuality) = rememberEnumPreference(
        AudioQualityKey,
        defaultValue = AudioQuality.AUTO
    )
    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.SLIM)
    val squigglySlider by rememberPreference(SquigglySliderKey, defaultValue = false)
    
    
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest by listenTogetherManager?.guestPlaybackRestricted?.collectAsState(initial = false) ?: remember { mutableStateOf(false) }
    
    
    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }
    val castDeviceName by castHandler?.castDeviceName?.collectAsState() ?: remember { mutableStateOf(null) }
    val castPosition by castHandler?.castPosition?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    val castDuration by castHandler?.castDuration?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val castVolume by castHandler?.castVolume?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    
    
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying

    
    
    val positionState = remember { mutableLongStateOf(0L) }
    val durationState = remember { mutableLongStateOf(0L) }
    
    
    var position by positionState
    var duration by durationState
    
    val effectivePosition by remember {
        derivedStateOf {
            if (isCasting) {
                castPosition
            } else {
                position
            }
        }
    }
    
    var sliderPosition by remember {
        mutableStateOf<Long?>(null)
    }

    val automixDebugOverlay: @Composable () -> Unit = {
        if (automixDebugOverlayEnabled) {
            automixDebug?.let { dbg ->
                val mono = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                )
                Column(
                    modifier = Modifier
                        .padding(horizontal = PlayerHorizontalPadding, vertical = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(6.dp)
                ) {
                    Text("AUTOMIX  ${dbg.status}", style = mono, color = Color.White)
                    // Resumen de lo que ha pasado de verdad, no de lo que va a pasar.
                    if (transiciones.isNotEmpty()) {
                        val beat = transiciones.count { it.alBeat }
                        val motivos = transiciones.filter { !it.alBeat }
                            .groupingBy { it.motivo }.eachCount()
                            .entries.sortedByDescending { it.value }
                            .joinToString("  ") { "${it.value} ${it.key}" }
                        Text(
                            "ultimas ${transiciones.size}: $beat al beat, ${transiciones.size - beat} fundido" +
                                (if (motivos.isNotEmpty()) "  ($motivos)" else ""),
                            style = mono, color = Color(0xFF10B981)
                        )
                    }
                    Text(
                        "out: ${dbg.outBpm?.let { "%.1f bpm".format(it) } ?: "—"}" +
                            (dbg.outConfidence?.let { "  conf %.2f".format(it) } ?: "") +
                            (dbg.outMixOutMs?.takeIf { it > 0 }?.let { "  mixOut ${makeTimeString(it)}" } ?: ""),
                        style = mono, color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        "in:  ${dbg.inBpm?.let { "%.1f bpm".format(it) } ?: "—"}" +
                            (dbg.inConfidence?.let { "  conf %.2f".format(it) } ?: "") +
                            (dbg.inMixInMs?.takeIf { it > 0 }?.let { "  mixIn ${makeTimeString(it)}" } ?: ""),
                        style = mono, color = Color.White.copy(alpha = 0.85f)
                    )
                    if (dbg.triggerTimeMs != null) {
                        val remainingS = ((dbg.triggerTimeMs - (sliderPosition ?: effectivePosition)) / 1000).coerceAtLeast(0)
                        Text(
                            "mix @ ${makeTimeString(dbg.triggerTimeMs)} (in ${remainingS}s)" +
                                (dbg.incomingStartMs?.let { "  from ${makeTimeString(it)}" } ?: "") +
                                (dbg.tempoRatio?.let { "  ×%.3f".format(it) } ?: ""),
                            style = mono, color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }

    var lastManualSeekTime by remember { mutableLongStateOf(0L) }
    
    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }
    val gradientColorsCache = remember { mutableMapOf<String, List<Color>>() }

    if (!canSkipNext && automix.isNotEmpty()) {
        playerConnection.service.addToQueueAutomix(automix[0], 0)
    }

    val bluetoothDeviceName by produceState<String?>(initialValue = getConnectedBluetoothDeviceName(context)) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                value = getConnectedBluetoothDeviceName(context)
            }
        }

        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            object : android.media.AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out android.media.AudioDeviceInfo>?) {
                    value = getConnectedBluetoothDeviceName(context)
                }
                override fun onAudioDevicesRemoved(removedDevices: Array<out android.media.AudioDeviceInfo>?) {
                    value = getConnectedBluetoothDeviceName(context)
                }
            }
        } else null

        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction("android.bluetooth.adapter.action.STATE_CHANGED")
            addAction("android.bluetooth.device.action.ACL_CONNECTED")
            addAction("android.bluetooth.device.action.ACL_DISCONNECTED")
            addAction("android.media.AUDIO_BECOMING_NOISY")
        }
        
        context.registerReceiver(receiver, filter)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && callback != null) {
            audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        }
        
        awaitDispose {
            context.unregisterReceiver(receiver)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && callback != null) {
                audioManager.unregisterAudioDeviceCallback(callback)
            }
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxSystemVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    val systemVolume by produceState(initialValue = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxSystemVolume) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == "android.media.VOLUME_CHANGED_ACTION") {
                    value = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxSystemVolume
                }
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        context.registerReceiver(receiver, filter)
        awaitDispose {
            context.unregisterReceiver(receiver)
        }
    }

    val defaultGradientColors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()

    LaunchedEffect(mediaMetadata?.id, playerBackground) {
        if (playerBackground == PlayerBackgroundStyle.GRADIENT || playerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
            val currentMetadata = mediaMetadata
            if (currentMetadata != null && currentMetadata.thumbnailUrl != null) {
                val cachedColors = gradientColorsCache[currentMetadata.id]
                if (cachedColors != null) {
                    gradientColors = cachedColors
                    return@LaunchedEffect
                }
                withContext(Dispatchers.IO) {
                    val request = ImageRequest.Builder(context)
                        .data(currentMetadata.thumbnailUrl)
                        .size(100, 100)
                        .allowHardware(false)
                        .memoryCacheKey("gradient_${currentMetadata.id}")
                        .build()

                    val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
                    if (result != null) {
                        val bitmap = result.image?.toBitmap()
                        if (bitmap != null) {
                            val palette = withContext(Dispatchers.Default) {
                                Palette.from(bitmap)
                                    .maximumColorCount(8)
                                    .resizeBitmapArea(100 * 100)
                                    .generate()
                            }
                            val extractedColors = if (playerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
                                listOfNotNull(
                                    palette.getVibrantColor(fallbackColor).let { Color(it) },
                                    palette.getLightVibrantColor(fallbackColor).let { Color(it) },
                                    palette.getDarkVibrantColor(fallbackColor).let { Color(it) },
                                    palette.getMutedColor(fallbackColor).let { Color(it) },
                                    palette.getLightMutedColor(fallbackColor).let { Color(it) },
                                    palette.getDarkMutedColor(fallbackColor).let { Color(it) }
                                ).distinct()
                            } else {
                                PlayerColorExtractor.extractGradientColors(
                                    palette = palette,
                                    fallbackColor = fallbackColor
                                )
                            }
                            gradientColorsCache[currentMetadata.id] = extractedColors
                            withContext(Dispatchers.Main) { gradientColors = extractedColors }
                        }
                    }
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    // Los fondos que salen de la caratula —Apple Music, degradado, difuminado— no
    // llevan velo: el texto va directo sobre la portada difuminada. Con una portada
    // blanca, texto blanco fijo daba gris sobre gris, y lo pendiente de Life Line
    // al 42 % desaparecia. Se decide por la luminancia media de los colores
    // extraidos, que es lo que de verdad hay detras. Umbral en 0,45 y no en 0,5
    // porque lo que mas contraste necesita es lo atenuado, no lo pleno.
    val fondoClaro = remember(gradientColors, playerBackground) {
        playerBackground != PlayerBackgroundStyle.DEFAULT &&
            gradientColors.isNotEmpty() &&
            gradientColors.map { it.luminance() }.average() > 0.45
    }
    val TextBackgroundColor by animateColorAsState(
        targetValue = when {
            isLocalMedia -> Color.White
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
            fondoClaro -> Color(0xFF141414)
            else -> Color.White
        },
        label = "TextBackgroundColor"
    )

    val icBackgroundColor by animateColorAsState(
        targetValue = when {
            isLocalMedia -> Color.Black
            playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surface
            else -> Color.Black
        },
        label = "icBackgroundColor"
    )

    var canvasArtwork by remember(mediaMetadata?.id) { mutableStateOf<CanvasArtwork?>(null) }
    var canvasFetchInFlight by remember(mediaMetadata?.id) { mutableStateOf(false) }

    val recargaDeCanvas by CanvasArtworkPlaybackCache.recargas.collectAsState()
    LaunchedEffect(mediaMetadata?.id, playerBackground, gotaActiva, recargaDeCanvas) {
        if ((playerBackground != PlayerBackgroundStyle.APPLE_MUSIC && !gotaActiva) || !enableCanvas) {
            canvasArtwork = null
            return@LaunchedEffect
        }
        val item = mediaMetadata ?: return@LaunchedEffect

        // 2.1.x · Sin candado (ver Thumbnail): una recarga tiene que poder buscar aunque la anterior no termino.
        canvasFetchInFlight = true
        canvasArtwork = null
        // La busqueda (cache + proveedores + filtro de artista) vive en
        // BusquedaDeCanvas.kt; la comparte con el modo ambiente.
        canvasArtwork = buscarCanvas(item)
        canvasFetchInFlight = false
    }

    val (textButtonColor, iconButtonColor) = when {
        isLocalMedia ||
        playerBackground == PlayerBackgroundStyle.BLUR || 
        playerBackground == PlayerBackgroundStyle.GRADIENT ||
        playerBackground == PlayerBackgroundStyle.GLOW_ANIMATED ||
        playerBackground == PlayerBackgroundStyle.APPLE_MUSIC ||
        playerBackground == PlayerBackgroundStyle.LIVE_MESH || playerBackground == PlayerBackgroundStyle.LIQUID_GLASS -> {
            when (playerButtonsStyle) {
                PlayerButtonsStyle.DEFAULT -> Pair(Color.White, Color.Black)
                PlayerButtonsStyle.PRIMARY -> Pair(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary
                )
                PlayerButtonsStyle.TERTIARY -> Pair(
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.onTertiary
                )
            }
        }
        else -> {
            when (playerButtonsStyle) {
                PlayerButtonsStyle.DEFAULT ->
                    if (useDarkTheme) Pair(Color.White, Color.Black)
                    else Pair(Color.Black, Color.White)
                PlayerButtonsStyle.PRIMARY -> Pair(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary
                )
                PlayerButtonsStyle.TERTIARY -> Pair(
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.onTertiary
                )
            }
        }
    }

    
    val (sideButtonContainerColor, sideButtonContentColor) = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> Pair(
            Color.White.copy(alpha = 0.2f),
            Color.White
        )
        PlayerButtonsStyle.PRIMARY -> Pair(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        PlayerButtonsStyle.TERTIARY -> Pair(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
    }

    val download by LocalDownloadUtil.current.getDownload(mediaMetadata?.id ?: "")
        .collectAsState(initial = null)

    // Corazon: un toque marca favorito, como siempre; mantenerlo pulsado ademas
    // descarga la cancion, con el estallido del corazon y un aviso corto (CG).
    var pulsoCorazon by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Centro del corazon en la raiz, para que los corazones flotantes salgan de el.
    var centroCorazon by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val hapticoCorazon = androidx.compose.ui.platform.LocalHapticFeedback.current
    val descargarConCorazon: () -> Unit = descargar@{
        val meta = mediaMetadata ?: return@descargar
        pulsoCorazon++
        hapticoCorazon.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        // Favorito ademas de descargar (si ya lo era, se queda).
        if (currentSong?.song?.liked != true) playerConnection.toggleLike()
        com.cglabs.lifemusic.ui.component.Corazones.lanzar(centroCorazon)
        com.cglabs.lifemusic.ui.guia.Guia.hecho(com.cglabs.lifemusic.ui.guia.Guia.EV_CORAZON_LARGO)
        when (download?.state) {
            Download.STATE_COMPLETED -> Toast.makeText(context, R.string.corazon_ya_descargada, Toast.LENGTH_SHORT).show()
            Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> Toast.makeText(context, context.getString(R.string.corazon_descargando, meta.title), Toast.LENGTH_SHORT).show()
            else -> {
                database.transaction { insert(meta) }
                DownloadService.sendAddDownload(
                    context,
                    ExoDownloadService::class.java,
                    DownloadRequest.Builder(meta.id, meta.id.toUri()).setCustomCacheKey(meta.id).setData(meta.title.toByteArray()).build(),
                    false,
                )
                Toast.makeText(context, context.getString(R.string.corazon_descargando, meta.title), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val sleepTimerEnabled =
        remember(
            playerConnection.service.sleepTimer.triggerTime,
            playerConnection.service.sleepTimer.pauseWhenSongEnd
        ) {
            playerConnection.service.sleepTimer.isActive
        }

    var sleepTimerTimeLeft by remember {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        playerConnection.service.sleepTimer.triggerTime - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    var showSleepTimerDialog by remember {
        mutableStateOf(false)
    }

    var sleepTimerValue by remember {
        mutableFloatStateOf(30f)
    }
    if (mostrarModoMezcla) {
        // 2.1.0 · Mixed Editor, tanda 5: estilo y largo de la transicion.
        com.cglabs.lifemusic.ui.screens.mixed.HojaDeMezcla(
            onDejarDeMezclar = {
                playerConnection.service.dejarDeMezclar()
                mostrarModoMezcla = false
            },
            onCerrar = { mostrarModoMezcla = false },
            onAbrirMesa = {
                mostrarModoMezcla = false
                state.collapseSoft()
                navController.navigate("mixed/mesa")
            },
        )
    }

    if (showSleepTimerDialog) {
        AlertDialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { showSleepTimerDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.bedtime),
                    contentDescription = null
                )
            },
            title = { Text(stringResource(R.string.sleep_timer)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSleepTimerDialog = false
                        playerConnection.service.sleepTimer.start(sleepTimerValue.roundToInt())
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSleepTimerDialog = false },
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.minute,
                            sleepTimerValue.roundToInt(),
                            sleepTimerValue.roundToInt()
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )

                    Slider(
                        value = sleepTimerValue,
                        onValueChange = { sleepTimerValue = it },
                        valueRange = 5f..120f,
                        steps = (120 - 5) / 5 - 1,
                    )

                    OutlinedIconButton(
                        onClick = {
                            showSleepTimerDialog = false
                            playerConnection.service.sleepTimer.start(-1)
                        },
                    ) {
                        Text(stringResource(R.string.end_of_song))
                    }
                }
            },
        )
    }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showInlineLyrics by rememberSaveable {
        mutableStateOf(letraAbierta ?: false)
    }
    if (letraAbierta != null) LaunchedEffect(letraAbierta) { showInlineLyrics = letraAbierta }

    var isFullScreen by rememberSaveable {
        mutableStateOf(false)
    }

    val hideStatusBarOnFullscreen by rememberPreference(HideStatusBarOnFullscreenKey, defaultValue = false)

    DisposableEffect(isFullScreen, hideStatusBarOnFullscreen) {
        if (vistaPrevia) return@DisposableEffect onDispose { }
        val window = (context as? android.app.Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullScreen && hideStatusBarOnFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.statusBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        
        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    
    
    
    LaunchedEffect(isPlaying, isCasting) {
        if (!isCasting && isPlaying) {
            while (isActive) {
                delay(100) 
                if (sliderPosition == null) { 
                    position = playerConnection.player.currentPosition
                    duration = playerConnection.player.duration
                }
            }
        }
    }
    
    
    LaunchedEffect(playbackState, mediaMetadata?.id) {
        if (!isCasting) {
            position = playerConnection.player.currentPosition
            duration = playerConnection.player.duration
        }
    }
    
    
    
    LaunchedEffect(isCasting, castPosition, castDuration) {
        if (isCasting && sliderPosition == null) {
            val timeSinceManualSeek = System.currentTimeMillis() - lastManualSeekTime
            if (timeSinceManualSeek > 1500) {
                
                position = castPosition
                if (castDuration > 0) duration = castDuration
            }
        }
    }

    val dismissedBound = QueuePeekHeight + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

    val queueSheetState = rememberBottomSheetState(
        dismissedBound = dismissedBound,
        expandedBound = state.expandedBound,
        collapsedBound = dismissedBound + 1.dp,
        initialAnchor = 1
    )

    val bottomSheetBackgroundColor = when {
        isLocalMedia -> Color.Black
        playerBackground in listOf(PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.GLOW_ANIMATED, PlayerBackgroundStyle.APPLE_MUSIC) ->
            MaterialTheme.colorScheme.surfaceContainer
        playerBackground == PlayerBackgroundStyle.LIVE_MESH || playerBackground == PlayerBackgroundStyle.LIQUID_GLASS -> Color.Black
        else ->
            if (useBlackBackground) Color.Black
            else MaterialTheme.colorScheme.surfaceContainer
    }

    val backgroundAlpha = state.progress.coerceIn(0f, 1f)
    // 2.1.0 · Tocadiscos en Apple Music (version 2): mientras suena, el fondo lo pinta el tocadiscos y el
    // reproductor se recoge. En gama baja, con letra en linea o en horizontal se queda el fundido de siempre.
    val tocadiscosApple = tocadiscos != null && !tocadiscos.quieto && tocadiscos.tapaLaCaratula &&
        playerBackground == PlayerBackgroundStyle.APPLE_MUSIC && !showInlineLyrics &&
        LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE

    BottomSheet(
        state = state,
        modifier = modifier,
        background = {
            val backgroundThumbnailUrl = mediaMetadata?.thumbnailUrl ?: playerConnection.player.currentMediaItem?.mediaMetadata?.artworkUri?.toString()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bottomSheetBackgroundColor)
            ) {
                if (gotaActiva) {
                    // Abierto del todo, el reproductor ya trae su fondo: no se pinta dos veces. El sencillo si usa este.
                    if (estadoGota.sencillo || !state.isExpanded) com.cglabs.lifemusic.ui.player.gota.FondoGota(estadoGota)
                } else when (playerBackground) {
                    PlayerBackgroundStyle.BLUR -> {
                        AnimatedContent(
                            targetState = backgroundThumbnailUrl,
                            transitionSpec = {
                                fadeIn(tween(800)).togetherWith(fadeOut(tween(800)))
                            },
                            label = "blurBackground"
                        ) { thumbnailUrl ->
                            if (thumbnailUrl != null) {
                                Box(modifier = Modifier.alpha(backgroundAlpha)) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(100, 100)
                                            .allowHardware(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(if (useDarkTheme) 150.dp else 100.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.3f))
                                    )
                                }
                            }
                        }
                    }
                    PlayerBackgroundStyle.GRADIENT -> {
                        AnimatedContent(
                            targetState = gradientColors,
                            transitionSpec = {
                                fadeIn(tween(800)).togetherWith(fadeOut(tween(800)))
                            },
                            label = "gradientBackground"
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val gradientColorStops = if (colors.size >= 3) {
                                    arrayOf(
                                        0.0f to colors[0],
                                        0.5f to colors[1],
                                        1.0f to colors[2]
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to colors[0],
                                        0.6f to colors[0].copy(alpha = 0.7f),
                                        1.0f to Color.Black
                                    )
                                }
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                        .background(Brush.verticalGradient(colorStops = gradientColorStops))
                                        .background(Color.Black.copy(alpha = 0.2f))
                                )
                            }
                        }
                    }
                    PlayerBackgroundStyle.GLOW_ANIMATED -> {
                        AnimatedContent(
                            targetState = gradientColors,
                            transitionSpec = {
                                fadeIn(tween(1200)) togetherWith fadeOut(tween(1200))
                            },
                            label = "GlowAnimatedContent"
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val infiniteTransition =
                                    rememberInfiniteTransition(label = "GlowAnimation")

                                val progress by infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(20000, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "glowProgress"
                                )

                                fun rotatedColorAt(index: Int): Color {
                                    val size = colors.size
                                    val idx = index.toFloat() + progress * size
                                    val a = kotlin.math.floor(idx).toInt() % size
                                    val b = (a + 1) % size
                                    val frac = idx - kotlin.math.floor(idx)
                                    return androidx.compose.ui.graphics.lerp(
                                        colors.getOrElse(a) { Color.DarkGray },
                                        colors.getOrElse(b) { Color.DarkGray },
                                        frac
                                    )
                                }

                                fun oscillate(
                                    min: Float,
                                    max: Float,
                                    phase: Float,
                                    speed: Float = 1f
                                ): Float {
                                    val v = kotlin.math.sin(
                                        2f * kotlin.math.PI.toFloat() * (progress * speed + phase)
                                    )
                                    return min + (max - min) * ((v + 1f) * 0.5f)
                                }

                                val color1 = rotatedColorAt(0)
                                val color2 = rotatedColorAt(1)
                                val color3 = rotatedColorAt(2)
                                val color4 = rotatedColorAt(3)
                                val color5 = rotatedColorAt(4)
                                val color6 = rotatedColorAt(5)

                                val o1x = oscillate(0.0f, 1.0f, 0.00f, 1.0f)
                                val o1y = oscillate(0.0f, 0.5f, 0.07f, 1.0f)
                                val r1 = oscillate(0.8f, 1.6f, 0.12f, 1.0f)

                                val o2x = oscillate(1.0f, 0.0f, 0.2f, 1.0f)
                                val o2y = oscillate(0.5f, 1.0f, 0.25f, 1.0f)
                                val r2 = oscillate(0.7f, 1.5f, 0.18f, 1.0f)

                                val o3x = oscillate(0.2f, 0.8f, 0.33f, 1.0f)
                                val o3y = oscillate(0.8f, 0.2f, 0.36f, 1.0f)
                                val r3 = oscillate(0.6f, 1.4f, 0.29f, 1.0f)

                                val o4x = oscillate(0.3f, 0.7f, 0.44f, 1.0f)
                                val o4y = oscillate(0.2f, 0.8f, 0.41f, 1.0f)
                                val r4 = oscillate(0.9f, 1.7f, 0.47f, 1.0f)

                                val o5x = oscillate(0.4f, 0.6f, 0.55f, 1.0f)
                                val o5y = oscillate(0.0f, 1.0f, 0.51f, 1.0f)
                                val r5 = oscillate(0.7f, 1.5f, 0.58f, 1.0f)

                                val o6x = oscillate(0.0f, 1.0f, 0.66f, 1.0f)
                                val o6y = oscillate(0.5f, 0.7f, 0.62f, 1.0f)
                                val r6 = oscillate(0.8f, 1.8f, 0.69f, 1.0f)

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                        .drawWithCache {
                                            val width = size.width
                                            val height = size.height
                                            val baseColor = Color(0xFF050505)

                                            val brush1 = Brush.radialGradient(
                                                colors = listOf(
                                                    color1.copy(alpha = 0.85f),
                                                    color1.copy(alpha = 0.5f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o1x, height * o1y),
                                                radius = width * r1
                                            )
                                            val brush2 = Brush.radialGradient(
                                                colors = listOf(
                                                    color2.copy(alpha = 0.8f),
                                                    color2.copy(alpha = 0.45f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o2x, height * o2y),
                                                radius = width * r2
                                            )
                                            val brush3 = Brush.radialGradient(
                                                colors = listOf(
                                                    color3.copy(alpha = 0.75f),
                                                    color3.copy(alpha = 0.4f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o3x, height * o3y),
                                                radius = width * r3
                                            )
                                            val brush4 = Brush.radialGradient(
                                                colors = listOf(
                                                    color4.copy(alpha = 0.7f),
                                                    color4.copy(alpha = 0.35f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o4x, height * o4y),
                                                radius = width * r4
                                            )
                                            val brush5 = Brush.radialGradient(
                                                colors = listOf(
                                                    color5.copy(alpha = 0.65f),
                                                    color5.copy(alpha = 0.3f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o5x, height * o5y),
                                                radius = width * r5
                                            )
                                            val brush6 = Brush.radialGradient(
                                                colors = listOf(
                                                    color6.copy(alpha = 0.6f),
                                                    color6.copy(alpha = 0.25f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(width * o6x, height * o6y),
                                                radius = width * r6
                                            )

                                            onDrawBehind {
                                                drawRect(color = baseColor)
                                                drawRect(brush = brush1)
                                                drawRect(brush = brush2)
                                                drawRect(brush = brush3)
                                                drawRect(brush = brush4)
                                                drawRect(brush = brush5)
                                                drawRect(brush = brush6)
                                            }
                                        }
                                )
                            }
                        }
                    }
                    PlayerBackgroundStyle.APPLE_MUSIC -> {
                        // 2.1.0 · Tocadiscos: la caratula que habia al empezar, para el enfoque de camara.
                        val urlFondoA = remember(tocadiscos?.idA) { backgroundThumbnailUrl }
                        if (tocadiscosApple && tocadiscos != null) {
                            com.cglabs.lifemusic.ui.player.tocadiscos.FondoAppleConTocadiscos(
                                estado = tocadiscos,
                                urlA = urlFondoA,
                                urlB = if (backgroundThumbnailUrl != urlFondoA) backgroundThumbnailUrl else tocadiscos.arteB,
                                alfaFondo = backgroundAlpha,
                            )
                        } else {
                        AnimatedContent(
                            targetState = backgroundThumbnailUrl,
                            transitionSpec = {
                                fadeIn(tween(1200)).togetherWith(fadeOut(tween(1200)))
                            },
                            label = "appleMusicBackground"
                        ) { thumbnailUrl ->
                            if (thumbnailUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                ) {
                                    
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(128, 128) 
                                            .allowHardware(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(150.dp)
                                    )

                                    
                                    
                                    val clearArtworkAlpha by animateFloatAsState(
                                        targetValue = if (showInlineLyrics) 0f else 1f,
                                        animationSpec = tween(500),
                                        label = "clearArtworkAlpha"
                                    )
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.65f) 
                                            .alpha(clearArtworkAlpha)
                                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                            .drawWithContent {
                                                drawContent()
                                                
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.00f to Color.Black,
                                                            0.75f to Color.Black,
                                                            0.92f to Color.Black.copy(alpha = 0.4f),
                                                            1.00f to Color.Transparent,
                                                        )
                                                    ),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(thumbnailUrl)
                                                .size(CoilSize.ORIGINAL)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )

                                        if (enableCanvas && canvasArtwork != null && backgroundAlpha > 0.01f) {
                                            BackgroundVideoView(
                                                videoUrl = canvasArtwork?.animated ?: canvasArtwork?.videoUrl ?: "",
                                                isPlaying = isPlaying,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Black.copy(alpha = 0.05f),
                                                        Color.Black.copy(alpha = 0.4f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                        }
                    }
                    PlayerBackgroundStyle.LIVE_MESH, PlayerBackgroundStyle.LIQUID_GLASS -> {
                        val infiniteTransition = rememberInfiniteTransition(label = "liveMeshRotation")
                        
                        val anchorRotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = -360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(80000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "anchorRotation"
                        )
                        
                        val fastRotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(40000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "fastRotation"
                        )
                        
                        val slowRotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(60000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "slowRotation"
                        )

                        AnimatedContent(
                            targetState = backgroundThumbnailUrl,
                            transitionSpec = {
                                fadeIn(tween(1500)).togetherWith(fadeOut(tween(1500)))
                            },
                            label = "liveMeshBackground"
                        ) { thumbnailUrl ->
                            if (thumbnailUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(backgroundAlpha)
                                        .graphicsLayer {
                                            
                                            scaleX = 1.7f
                                            scaleY = 1.7f
                                        }
                                ) {
                                    val matrix = remember { 
                                        val m = ColorMatrix()
                                        m.setToSaturation(1.8f) 
                                        m
                                    }
                                    val colorFilter = ColorFilter.colorMatrix(matrix)

                                    
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(128, 128) 
                                            .allowHardware(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = colorFilter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(100.dp)
                                            .graphicsLayer { rotationZ = anchorRotation }
                                    )

                                    
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(128, 128) 
                                            .allowHardware(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = colorFilter,
                                        alignment = Alignment.TopStart,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(120.dp)
                                            .graphicsLayer { 
                                                rotationZ = fastRotation
                                                alpha = 0.6f
                                            }
                                    )

                                    
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .size(128, 128) 
                                            .allowHardware(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = colorFilter,
                                        alignment = Alignment.BottomEnd,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur(120.dp)
                                            .graphicsLayer { 
                                                rotationZ = slowRotation
                                                alpha = 0.5f
                                            }
                                    )
                                    
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.2f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.25f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                    PlayerBackgroundStyle.DEFAULT -> {
                        
                    }
                }
            }
        },
        onDismiss = {
            playerConnection.service.clearAutomix()
            playerConnection.player.stop()
            playerConnection.player.clearMediaItems()
        },
        collapsedContent = {
            MiniPlayer(
                positionState = positionState,
                durationState = durationState,
                onClick = { state.expandSoft() }
            )
        },
    ) {
        val controlsContent: @Composable ColumnScope.(MediaMetadata) -> Unit = { mediaMetadata ->
            val playPauseRoundness by animateDpAsState(
                targetValue = if (isPlaying) 24.dp else 36.dp,
                animationSpec = tween(durationMillis = 90, easing = LinearEasing),
                label = "playPauseRoundness",
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlayerHorizontalPadding),
            ) {
                AnimatedContent(
                    targetState = showInlineLyrics,
                    label = "ThumbnailAnimation"
                ) { showLyrics ->
                    if (showLyrics) {
                        Row {
                            if (hidePlayerThumbnail) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_launcher_nobg),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(32.dp),
                                        tint = textButtonColor.copy(alpha = 0.7f)
                                    )
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                        .clickable(enabled = isFullScreen && enableLyricsThumbnailPlayPause) {
                                            playerConnection.togglePlayPause()
                                        }
                                ) {
                                    AsyncImage(
                                        model = mediaMetadata.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = if (cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isFullScreen && enableLyricsThumbnailPlayPause) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = if (isPlaying) 0f else 0.4f))
                                        )

                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = !isPlaying,
                                            enter = fadeIn(),
                                            exit = fadeOut()
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    if (playbackState == Player.STATE_ENDED) R.drawable.replay
                                                    else R.drawable.play
                                                ),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(0.dp))
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .SwipeGesture(
                            enabled = isFullScreen && swipeLyrics,
                            onSwipeRight = { playerConnection.seekToPrevious() },
                            onSwipeLeft = { playerConnection.seekToNext() }
                        )
                ) {
                    AnimatedContent(
                        targetState = mediaMetadata.title,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "",
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = TextBackgroundColor,
                            modifier =
                            Modifier
                                .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                .combinedClickable(
                                    enabled = true,
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = {
                                        mediaMetadata.album?.let { album ->
                                            navController.navigate("album/${album.id}")
                                            state.collapseSoft()
                                        }
                                    },
                                    onLongClick = {
                                        val clip = ClipData.newPlainText(context.getString(R.string.copied_title), title)
                                        clipboardManager.setPrimaryClip(clip)
                                        Toast
                                            .makeText(context, context.getString(R.string.copied_title), Toast.LENGTH_SHORT)
                                            .show()
                                    }
                                )
                            ,
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    if (isCasting && castDeviceName != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.cast_connected),
                                contentDescription = null,
                                tint = TextBackgroundColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.cast_sonando_en, castDeviceName ?: ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextBackgroundColor.copy(alpha = 0.7f)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mediaMetadata.explicit) MIcon.Explicit()

                        if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                            val annotatedString = buildAnnotatedString {
                                mediaMetadata.artists.forEachIndexed { index, artist ->
                                    val tag = "artist_${artist.id.orEmpty()}"
                                    pushStringAnnotation(tag = tag, annotation = artist.id.orEmpty())
                                    withStyle(SpanStyle(color = TextBackgroundColor, fontSize = 16.sp)) {
                                        append(artist.name)
                                    }
                                    pop()
                                    if (index != mediaMetadata.artists.lastIndex) append(", ")
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                    .padding(end = 12.dp)
                            ) {
                                var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                                var clickOffset by remember { mutableStateOf<Offset?>(null) }
                                Text(
                                    text = annotatedString,
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextBackgroundColor),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { layoutResult = it },
                                    modifier = Modifier
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val tapPosition = event.changes.firstOrNull()?.position
                                                    if (tapPosition != null) {
                                                        clickOffset = tapPosition
                                                    }
                                                }
                                            }
                                        }
                                        .combinedClickable(
                                            enabled = true,
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {
                                                val tapPosition = clickOffset
                                                val layout = layoutResult
                                                if (tapPosition != null && layout != null) {
                                                    val offset = layout.getOffsetForPosition(tapPosition)
                                                    annotatedString
                                                        .getStringAnnotations(offset, offset)
                                                        .firstOrNull()
                                                        ?.let { ann ->
                                                            val artistId = ann.item
                                                            if (artistId.isNotBlank()) {
                                                                navController.navigate("artist/$artistId")
                                                                state.collapseSoft()
                                                            }
                                                        }
                                                }
                                            },
                                            onLongClick = {
                                                val clip =
                                                    ClipData.newPlainText(
                                                        context.getString(R.string.copied_artist),
                                                        annotatedString
                                                    )
                                                clipboardManager.setPrimaryClip(clip)
                                                Toast
                                                    .makeText(
                                                        context,
                                                        context.getString(R.string.copied_artist),
                                                        Toast.LENGTH_SHORT
                                                    )
                                                    .show()
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 2.0 · Nova: lo unico suyo en el reproductor, la estrella para invocarla.
                // El resto vive en su cabina, para que esta pantalla siga limpia.
                val novaEnReproductor by rememberPreference(com.cglabs.lifemusic.constants.NovaActivaKey, defaultValue = false)
                if (novaEnReproductor) {
                    com.cglabs.lifemusic.ui.component.NovaBotonEstrella(
                        fondo = textButtonColor.copy(alpha = 0.2f),
                        tamano = if (useNewPlayerDesign) 42.dp else 40.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }

                if (useNewPlayerDesign) {
                    val shareShape = RoundedCornerShape(
                        topStart = 50.dp, bottomStart = 50.dp,
                        topEnd = 3.dp, bottomEnd = 3.dp
                    )

                    val favShape = RoundedCornerShape(
                        topStart = 3.dp, bottomStart = 3.dp,
                        topEnd = 50.dp, bottomEnd = 50.dp
                    )

                    val middleShape = RoundedCornerShape(3.dp)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(targetState = showInlineLyrics, label = "DownloadButton") { showLyrics ->
                            if (showLyrics) {
                                FilledIconButton(
                                    onClick = { isFullScreen = !isFullScreen },
                                    shape = shareShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = textButtonColor,
                                        contentColor = iconButtonColor,
                                    ),
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.fullscreen),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                FilledIconButton(
                                    onClick = {
                                        mediaMetadata?.let { meta ->
                                            when (download?.state) {
                                                Download.STATE_COMPLETED, Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                                                    DownloadService.sendRemoveDownload(
                                                        context,
                                                        ExoDownloadService::class.java,
                                                        meta.id,
                                                        false,
                                                    )
                                                }
                                                else -> {
                                                    database.transaction {
                                                        insert(meta)
                                                    }
                                                    val downloadRequest =
                                                        DownloadRequest
                                                            .Builder(meta.id, meta.id.toUri())
                                                            .setCustomCacheKey(meta.id)
                                                            .setData(meta.title.toByteArray())
                                                            .build()
                                                    DownloadService.sendAddDownload(
                                                        context,
                                                        ExoDownloadService::class.java,
                                                        downloadRequest,
                                                        false,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    shape = shareShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = textButtonColor,
                                        contentColor = iconButtonColor,
                                    ),
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    when (download?.state) {
                                        Download.STATE_COMPLETED -> {
                                            Icon(
                                                painter = painterResource(R.drawable.offline),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Download.STATE_QUEUED, Download.STATE_DOWNLOADING -> {
                                            CircularWavyProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                painter = painterResource(R.drawable.download),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedContent(targetState = showInlineLyrics, label = "LikeButton") { showLyrics ->
                            if (showLyrics) {
                                val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
                                FilledIconButton(
                                    onClick = {
                                        menuState.show {
                                            com.cglabs.lifemusic.ui.menu.LyricsMenu(
                                                lyricsProvider = { currentLyrics },
                                                songProvider = { currentSong?.song },
                                                mediaMetadataProvider = { mediaMetadata },
                                                onDismiss = menuState::dismiss,
                                                onShowOffsetDialog = {
                                                    bottomSheetPageState.show {
                                                        ShowOffsetDialog(
                                                            songProvider = { currentSong?.song }
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    },
                                    shape = favShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = textButtonColor,
                                        contentColor = iconButtonColor,
                                    ),
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.more_horiz),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                // Mismo aspecto que FilledIconButton, pero con pulsacion larga.
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(favShape)
                                        .background(textButtonColor)
                                        .objetivoDeGuia(com.cglabs.lifemusic.ui.guia.Guia.CORAZON)
                                        .onGloballyPositioned { centroCorazon = it.boundsInRoot().center }
                                        .combinedClickable(
                                            onClick = playerConnection::toggleLike,
                                            onLongClick = descargarConCorazon,
                                        ),
                                ) {
                                    HeartBurstIcon(
                                        isLiked = currentSong?.song?.liked == true,
                                        iconSize = 24.dp,
                                        unlikedColor = iconButtonColor,
                                        pulso = pulsoCorazon,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    AnimatedContent(targetState = showInlineLyrics, label = "DownloadButton") { showLyrics ->
                        if (showLyrics) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(textButtonColor.copy(alpha = 0.2f))
                                    .clickable { isFullScreen = !isFullScreen },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.fullscreen),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(24.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(textButtonColor.copy(alpha = 0.2f))
                                    .clickable {
                                        menuState.show {
                                            OldPlayerMenu(
                                                mediaMetadata = mediaMetadata,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                onShowDetailsDialog = {
                                                    mediaMetadata.id.let {
                                                        bottomSheetPageState.show {
                                                           ShowMediaInfo(it)
                                                        }
                                                    }
                                                },
                                                onDismiss = menuState::dismiss
                                            )
                                        }
                                    },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.more_vert),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(12.dp))

                    AnimatedContent(targetState = showInlineLyrics, label = "LikeButton") { showLyrics ->
                        if (showLyrics) {
                            val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(textButtonColor.copy(alpha = 0.2f))
                                    .clickable {
                                        menuState.show {
                                            com.cglabs.lifemusic.ui.menu.LyricsMenu(
                                                lyricsProvider = { currentLyrics },
                                                songProvider = { currentSong?.song },
                                                mediaMetadataProvider = { mediaMetadata },
                                                onDismiss = menuState::dismiss,
                                                onShowOffsetDialog = {
                                                    bottomSheetPageState.show {
                                                        ShowOffsetDialog(
                                                            songProvider = { currentSong?.song }
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.more_horiz),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(24.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(textButtonColor.copy(alpha = 0.2f))
                                    .objetivoDeGuia(com.cglabs.lifemusic.ui.guia.Guia.CORAZON)
                                    .onGloballyPositioned { centroCorazon = it.boundsInRoot().center }
                                    .combinedClickable(onClick = playerConnection::toggleLike, onLongClick = descargarConCorazon),
                            ) {
                                HeartBurstIcon(
                                    isLiked = currentSong?.song?.liked == true,
                                    iconSize = 24.dp,
                                    unlikedColor = textButtonColor,
                                    pulso = pulsoCorazon,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(24.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Life Line: la letra viva, entre el artista y la barra de progreso.
            //
            // Se lleva tambien la separacion que antes era un Spacer suelto aqui.
            // No es un capricho de organizacion: asi la linea se coloca DENTRO de
            // ese hueco —que estaba vacio— en vez de anadir una banda propia
            // encima. El reproductor mide exactamente lo mismo con letra que sin
            // ella salvo por la fila de la linea, y cuando no hay letra
            // sincronizada la maqueta vuelve a ser la original.
            //
            // El padding horizontal lo aplica cada hijo del reproductor por su
            // cuenta, no el contenedor: sin esto la linea se iria a los bordes.
            LifeLineSection(
                positionMs = sliderPosition ?: effectivePosition,
                baseColor = TextBackgroundColor,
                onOpenLyrics = { showInlineLyrics = true },
                separation = if (useNewPlayerDesign) 24.dp else 20.dp,
                lyricsExpanded = showInlineLyrics,
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
            )

            // 2.1.x · Mixed Editor: la luz de la barra mientras mezcla, como el «Mixing» de Apple. Se prende en
            // 0,35 s y se apaga despacio (3,5 s). En fondos claros el halo va en el color del tema: uno oscuro
            // pareceria una sombra.
            val barraMezclando = isCrossfading && mezclando
            val brilloDeLaBarra by animateFloatAsState(
                targetValue = if (barraMezclando) 1f else 0f,
                animationSpec = tween(durationMillis = if (barraMezclando) 350 else 3500, easing = LinearOutSlowInEasing),
                label = "brilloDeLaBarra",
            )
            val colorDelBrillo = if (textButtonColor.luminance() > 0.5f) Color.White else MaterialTheme.colorScheme.primary
            val modificadorDeBarra = Modifier
                .padding(horizontal = PlayerHorizontalPadding)
                .brilloDeMezcla(
                    intensidad = { brilloDeLaBarra },
                    progreso = {
                        val total = duration
                        if (total == C.TIME_UNSET || total <= 0L) 0f
                        else (sliderPosition ?: effectivePosition).toFloat() / total.toFloat()
                    },
                    color = colorDelBrillo,
                )

            // 2.1.0 · Mixed Editor: mientras mezcla, la barra se vuelve ondulada (maqueta, lamina 4).
            when (if (barraMezclando) SliderStyle.WAVY else sliderStyle) {
                SliderStyle.DEFAULT -> {
                    Slider(
                        value = (sliderPosition ?: effectivePosition).toFloat(),
                        valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                        onValueChange = {
                            if (!isListenTogetherGuest) {
                                sliderPosition = it.toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (!isListenTogetherGuest) {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.player.seekTo(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            }
                        },
                        enabled = !isListenTogetherGuest,
                        colors = PlayerSliderColors.getSliderColors(
                            activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                            playerBackground = playerBackground,
                            useDarkTheme = useDarkTheme
                        ),
                        modifier = modificadorDeBarra,
                    )
                }

                SliderStyle.WAVY -> {
                    if (squigglySlider) {
                        SquigglySlider(
                            value = (sliderPosition ?: effectivePosition).toFloat(),
                            valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                            onValueChange = {
                                sliderPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.player.seekTo(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            },
                            modifier = modificadorDeBarra,
                            colors = PlayerSliderColors.getSliderColors(
                                activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                                playerBackground = playerBackground,
                                useDarkTheme = useDarkTheme
                            ),
                            isPlaying = effectiveIsPlaying,
                        )
                    } else {
                        WavySlider(
                            value = (sliderPosition ?: effectivePosition).toFloat(),
                            valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                            onValueChange = {
                                sliderPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.player.seekTo(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            },
                            colors = PlayerSliderColors.getSliderColors(
                                activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                                playerBackground = playerBackground,
                                useDarkTheme = useDarkTheme
                            ),
                            modifier = modificadorDeBarra,
                            isPlaying = effectiveIsPlaying
                        )
                    }
                }

                SliderStyle.SLIM -> {
                    val trackInteractionSource = remember { MutableInteractionSource() }
                    val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
                    val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
                    val isTrackActive = (isTrackDragged || isTrackPressed) && !useNewPlayerDesign

                    val trackHeight by animateDpAsState(
                        targetValue = if (isTrackActive) 16.dp else 10.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "trackHeight"
                    )

                    Slider(
                        value = (sliderPosition ?: effectivePosition).toFloat(),
                        valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                        onValueChange = {
                            if (!isListenTogetherGuest) {
                                sliderPosition = it.toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (!isListenTogetherGuest) {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.player.seekTo(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            }
                        },
                        enabled = !isListenTogetherGuest,
                        interactionSource = trackInteractionSource,
                        thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                        track = { sliderState ->
                            PlayerSliderTrack(
                                sliderState = sliderState,
                                trackHeight = trackHeight,
                                colors = PlayerSliderColors.getSliderColors(
                                    activeColor = if (useNewPlayerDesign) textButtonColor else textButtonColor.copy(alpha = 0.7f),
                                    playerBackground = playerBackground,
                                    useDarkTheme = useDarkTheme
                                )
                            )
                        },
                        modifier = modificadorDeBarra
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlayerHorizontalPadding + 4.dp),
            ) {
                Text(
                    text = makeTimeString(sliderPosition ?: effectivePosition),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextBackgroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    val formatText = remember(currentAudioFormat, currentFormatEntity) {
                        val localAudioFormat = currentAudioFormat
                        val localFormatEntity = currentFormatEntity
                        val codecStr = localAudioFormat?.sampleMimeType?.substringAfter("audio/")?.uppercase() ?: localFormatEntity?.codecs?.uppercase() ?: ""
                        var bitrateStr = ""
                        if (localFormatEntity?.bitrate != null && localFormatEntity.bitrate > 0) {
                            bitrateStr = "${localFormatEntity.bitrate / 1000} kbps"
                        } else if (localAudioFormat?.bitrate != null && localAudioFormat.bitrate > 0) {
                            bitrateStr = "${localAudioFormat.bitrate / 1000} kbps"
                        }
                        listOf(codecStr, bitrateStr).filter { it.isNotEmpty() }.joinToString(" • ")
                    }

                    val isBuffering = playbackState == androidx.media3.common.Player.STATE_BUFFERING

                    // Beat-synced automix countdown: beats left until the planned mix point,
                    // ticking with playback position and pulsing at the track's tempo.
                    val mixBeatMs = automixDebug?.outBpm?.takeIf { it > 0f }?.let { 60_000f / it } ?: 500f
                    val mixBeatsLeft = automixDebug?.triggerTimeMs?.let {
                        kotlin.math.ceil((it - (sliderPosition ?: effectivePosition)) / mixBeatMs).toInt()
                    }
                    val mixCountdownActive = !isCrossfading && mixBeatsLeft != null && mixBeatsLeft in 1..16

                    val shouldShowCodecBox = showCodecOnPlayer && (formatText.isNotEmpty() || isBuffering) || isCrossfading || mixCountdownActive || mezclando
                    if (sleepTimerEnabled || shouldShowCodecBox) {
                        val verdeMix = Color(0xFF34C759)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (mezclando) verdeMix.copy(alpha = 0.22f) else TextBackgroundColor.copy(alpha = 0.08f))
                                .border(
                                    width = if (mezclando) 1.dp else 0.5.dp,
                                    color = if (mezclando) verdeMix.copy(alpha = 0.7f) else TextBackgroundColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                // 2.1.0 · La guia la senala la primera vez que aparece en verde.
                                .then(if (mezclando) Modifier.objetivoDeGuia(com.cglabs.lifemusic.ui.guia.Guia.ETIQUETA_MIX) else Modifier)
                                .combinedClickable(
                                    enabled = sleepTimerEnabled || mezclando,
                                    // Toque largo con la mezcla prendida: una pasada del tocadiscos, sin cambiar la musica.
                                    onLongClick = {
                                        if (mezclando) com.cglabs.lifemusic.ui.player.tocadiscos.Tocadiscos.ensayar(playerConnection)
                                    },
                                ) {
                                    if (sleepTimerEnabled) {
                                        showSleepTimerDialog = true
                                    } else {
                                        mostrarModoMezcla = true
                                        com.cglabs.lifemusic.ui.guia.Guia.hecho(com.cglabs.lifemusic.ui.guia.Guia.EV_HOJA_MIX)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            val codecBoxState = when {
                                sleepTimerEnabled -> 0
                                isCrossfading -> 1
                                mixCountdownActive -> 4
                                mezclando -> 5
                                isBuffering -> 2
                                else -> 3
                            }
                            AnimatedContent(
                                targetState = codecBoxState,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                                },
                                label = "QualityTimerSwitcher"
                            ) { state ->
                                when (state) {
                                    0 -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.sleep_timer),
                                                contentDescription = null,
                                                tint = TextBackgroundColor.copy(alpha = 0.8f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = makeTimeString(sleepTimerTimeLeft.coerceAtLeast(0)),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.5.sp
                                                ),
                                                color = TextBackgroundColor.copy(alpha = 0.8f),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    1 -> {
                                        val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "ShiningCrossfade")
                                        val alpha by infiniteTransition.animateFloat(
                                            initialValue = 0.3f,
                                            targetValue = 1f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(800, easing = LinearEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "CrossfadeAlpha"
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(if (isAutomixing) R.drawable.graphic_eq else R.drawable.sync),
                                                contentDescription = if (isAutomixing) "Automixing" else "Crossfading",
                                                tint = TextBackgroundColor.copy(alpha = alpha),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = stringResource(if (isAutomixing) R.string.automixing else R.string.crossfading),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.sp
                                                ),
                                                color = TextBackgroundColor.copy(alpha = alpha),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    2 -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            androidx.compose.material3.CircularProgressIndicator(
                                                modifier = Modifier.size(10.dp),
                                                color = TextBackgroundColor.copy(alpha = 0.8f),
                                                strokeWidth = 1.5.dp
                                            )
                                            Text(
                                                text = stringResource(R.string.loading),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.sp
                                                ),
                                                color = TextBackgroundColor.copy(alpha = 0.8f),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    3 -> {
                                        Text(
                                            text = formatText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp,
                                                fontSize = 10.sp
                                            ),
                                            color = TextBackgroundColor.copy(alpha = 0.8f),
                                            maxLines = 1,
                                        )
                                    }
                                    5 -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.mezclar),
                                                contentDescription = null,
                                                tint = Color(0xFF7CE495),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.mixed_etiqueta) + if (formatText.isNotEmpty()) " • $formatText" else "",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.sp
                                                ),
                                                color = Color(0xFF7CE495),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    4 -> {
                                        val beatTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "MixCountdownBeat")
                                        val beatAlpha by beatTransition.animateFloat(
                                            initialValue = 1f,
                                            targetValue = 0.35f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(mixBeatMs.toInt().coerceIn(200, 1000), easing = LinearEasing),
                                                repeatMode = RepeatMode.Restart
                                            ),
                                            label = "MixCountdownAlpha"
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.graphic_eq),
                                                contentDescription = null,
                                                tint = TextBackgroundColor.copy(alpha = beatAlpha),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.automix_mix_in, mixBeatsLeft ?: 0),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.5.sp
                                                ),
                                                color = TextBackgroundColor.copy(alpha = beatAlpha),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (duration != C.TIME_UNSET) makeTimeString(duration) else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextBackgroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            automixDebugOverlay()

            Spacer(Modifier.height(if (useNewPlayerDesign) 24.dp else 12.dp))

            // 2.1.x · Pedido de CG (09-11): mientras se acerca y dura la mezcla, en el lugar de los controles se ven las
            // dos ondas, la que sale y la que entra. Un toque devuelve los controles cinco segundos.
            var verControlesEnMezcla by remember { mutableStateOf(false) }
            LaunchedEffect(verControlesEnMezcla) {
                if (verControlesEnMezcla) {
                    kotlinx.coroutines.delay(5_000)
                    verControlesEnMezcla = false
                }
            }
            val vistaDeMezclaActiva = mezclando && tocadiscos?.activo == true && !verControlesEnMezcla
            val vistaDeMezcla: @Composable () -> Unit = {
                if (tocadiscos != null) {
                    com.cglabs.lifemusic.ui.screens.mixed.VistaDeMezcla(
                        estado = tocadiscos,
                        colorSale = textButtonColor,
                        colorEntra = Color(0xFF7CE495),
                        colorTexto = textButtonColor,
                        onTocar = { verControlesEnMezcla = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding),
                    )
                }
            }

            AnimatedVisibility(
                visible = !isFullScreen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Column {
                    if (useNewPlayerDesign) {
                        if (vistaDeMezclaActiva) vistaDeMezcla() else Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PlayerHorizontalPadding)
                        ) {
                            val backInteractionSource = remember { MutableInteractionSource() }
                            val nextInteractionSource = remember { MutableInteractionSource() }
                            val playPauseInteractionSource = remember { MutableInteractionSource() }

                            val isPlayPausePressed by playPauseInteractionSource.collectIsPressedAsState()
                            val isBackPressed by backInteractionSource.collectIsPressedAsState()
                            val isNextPressed by nextInteractionSource.collectIsPressedAsState()

                            val playPauseScale by animateFloatAsState(
                                targetValue = if (isPlayPausePressed) 0.9f else 1f,
                                animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                                label = "playPauseScale"
                            )

                            val backButtonScale by animateFloatAsState(
                                targetValue = if (isBackPressed) 0.9f else 1f,
                                animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                                label = "backButtonScale"
                            )

                            val nextButtonScale by animateFloatAsState(
                                targetValue = if (isNextPressed) 0.9f else 1f,
                                animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                                label = "nextButtonScale"
                            )

                            FilledIconButton(
                                onClick = playerConnection::seekToPrevious,
                                enabled = canSkipPrevious && !isListenTogetherGuest,
                                shape = CircleShape,
                                interactionSource = backInteractionSource,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = sideButtonContainerColor,
                                    contentColor = sideButtonContentColor,
                                ),
                                modifier = Modifier
                                    .size(68.dp)
                                    .graphicsLayer { scaleX = backButtonScale; scaleY = backButtonScale }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.skip_previous),
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(24.dp))

                            val cookieIndent by animateFloatAsState(
                                targetValue = if (effectiveIsPlaying) 0.08f else 0f,
                                animationSpec = tween(durationMillis = 300, easing = LinearEasing),
                                label = "cookieIndent",
                            )

                            val infiniteTransition = rememberInfiniteTransition(label = "rotation")
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(8000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "rotation"
                            )

                            FilledIconButton(
                                onClick = {
                                    if (isListenTogetherGuest) {
                                        playerConnection.toggleMute()
                                        return@FilledIconButton
                                    }
                                    if (isCasting) {
                                        if (castIsPlaying) {
                                            castHandler?.pause()
                                        } else {
                                            castHandler?.play()
                                        }
                                    } else if (playbackState == STATE_ENDED) {
                                        playerConnection.player.seekTo(0, 0)
                                        playerConnection.player.playWhenReady = true
                                    } else {
                                        playerConnection.togglePlayPause()
                                    }
                                },
                                shape = if (cookieIndent > 0f) WavyShape(9, cookieIndent, rotation) else CircleShape,
                                interactionSource = playPauseInteractionSource,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = textButtonColor,
                                    contentColor = iconButtonColor,
                                ),
                                modifier = Modifier
                                    .size(84.dp)
                                    .graphicsLayer { scaleX = playPauseScale; scaleY = playPauseScale }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isListenTogetherGuest) {
                                                if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                            } else {
                                                if (effectiveIsPlaying) R.drawable.pause else R.drawable.play
                                            }
                                        ),
                                        contentDescription = if (isListenTogetherGuest) {
                                            if (isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute)
                                        } else {
                                            if (effectiveIsPlaying) stringResource(R.string.pause) else stringResource(R.string.play)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(24.dp))

                            FilledIconButton(
                                onClick = playerConnection::seekToNext,
                                enabled = canSkipNext && !isListenTogetherGuest,
                                shape = CircleShape,
                                interactionSource = nextInteractionSource,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = sideButtonContainerColor,
                                    contentColor = sideButtonContentColor,
                                ),
                                modifier = Modifier
                                    .size(68.dp)
                                    .graphicsLayer { scaleX = nextButtonScale; scaleY = nextButtonScale }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.skip_next),
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    } else {
                        if (vistaDeMezclaActiva) vistaDeMezcla() else Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PlayerHorizontalPadding),
                        ) {




















                            Box(modifier = Modifier.weight(1f)) {
                                ResizableIconButton(
                                    icon = R.drawable.apple_skip_previous,
                                    enabled = canSkipPrevious && !isListenTogetherGuest,
                                    color = TextBackgroundColor,
                                    modifier =
                                Modifier
                                    .size(48.dp)
                                    .align(Alignment.Center)
                                    .alpha(if (isListenTogetherGuest) 0.5f else 1f),
                                    onClick = playerConnection::seekToPrevious,
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Box(
                                modifier =
                                Modifier
                                    .size(100.dp) 
                                    .clip(RoundedCornerShape(playPauseRoundness))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (isListenTogetherGuest) {
                                            playerConnection.toggleMute()
                                            return@clickable
                                        }
                                        if (isCasting) {
                                            if (castIsPlaying) {
                                                castHandler?.pause()
                                            } else {
                                                castHandler?.play()
                                            }
                                        } else if (playbackState == STATE_ENDED) {
                                            playerConnection.player.seekTo(0, 0)
                                            playerConnection.player.playWhenReady = true
                                        } else {
                                            playerConnection.player.togglePlayPause()
                                        }
                                    },
                            ) {
                                Image(
                                    painter =
                                    painterResource(
                                        if (isListenTogetherGuest) {
                                            if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                        } else if (playbackState ==
                                            STATE_ENDED
                                        ) {
                                            R.drawable.replay
                                        } else if (effectiveIsPlaying) {
                                            R.drawable.pause_applemusic
                                        } else {
                                            R.drawable.play_applemusic
                                        },
                                    ),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(TextBackgroundColor),
                                    modifier =
                                    Modifier
                                        .align(Alignment.Center)
                                        .size(72.dp),
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Box(modifier = Modifier.weight(1f)) {
                                ResizableIconButton(
                                    icon = R.drawable.apple_skip_next,
                                    enabled = canSkipNext && !isListenTogetherGuest,
                                    color = TextBackgroundColor,
                                    modifier =
                                Modifier
                                    .size(48.dp)
                                    .align(Alignment.Center)
                                    .alpha(if (isListenTogetherGuest) 0.5f else 1f),
                                    onClick = playerConnection::seekToNext,
                                )
                            }













                        }

                        if (!hidePlayerSlider) {
                            Spacer(modifier = Modifier.height(8.dp)) 

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerHorizontalPadding)
                                    .graphicsLayer {
                                        // 2.1.0 · Apple Music con tocadiscos: el volumen baja y se apaga.
                                        val esconde = if (tocadiscosApple && tocadiscos != null) {
                                            com.cglabs.lifemusic.ui.player.tocadiscos.Coreografia.escondeVolumen(tocadiscos.golpeParaPintar)
                                        } else {
                                            0f
                                        }
                                        alpha = 1f - esconde
                                        translationY = esconde * 60.dp.toPx()
                                    }
                            ) {
                                val volumeInteractionSource = remember { MutableInteractionSource() }
                                val isVolumeDragged by volumeInteractionSource.collectIsDraggedAsState()
                                val isVolumePressed by volumeInteractionSource.collectIsPressedAsState()
                                val isVolumeActive = isVolumeDragged || isVolumePressed

                                
                                var dragVolume by remember { mutableFloatStateOf(systemVolume) }
                                
                                
                                val scope = rememberCoroutineScope()
                                
                                LaunchedEffect(systemVolume) {
                                    if (!isVolumeActive) dragVolume = systemVolume
                                }

                                
                                val animatedSystemVolume by animateFloatAsState(
                                    targetValue = systemVolume,
                                    animationSpec = tween(150, easing = LinearOutSlowInEasing),
                                    label = "animatedSystemVolume"
                                )
                                
                                val volume = if (isCasting) castVolume else {
                                    if (isVolumeActive) dragVolume else animatedSystemVolume
                                }
                                
                                val volumeTrackHeight by animateDpAsState(
                                    targetValue = if (isVolumeActive) 16.dp else 10.dp,
                                    animationSpec = spring(
                                        dampingRatio = 0.7f, 
                                        stiffness = 600f 
                                    ),
                                    label = "volumeTrackHeight"
                                )

                                val volumeIconScale by animateFloatAsState(
                                    targetValue = if (isVolumeActive) 1.15f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = 0.7f,
                                        stiffness = 600f
                                    ),
                                    label = "volumeIconScale"
                                )

                                Icon(
                                    painter = painterResource(R.drawable.volume_mute),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer(scaleX = volumeIconScale, scaleY = volumeIconScale)
                                )

                                Spacer(Modifier.width(12.dp))

                                Slider(
                                    value = volume,
                                    onValueChange = { newVolume ->
                                        dragVolume = newVolume
                                        if (isCasting) {
                                            castHandler?.setVolume(newVolume)
                                        } else {
                                            scope.launch(Dispatchers.Default) {
                                                val newStep = (newVolume * maxSystemVolume).roundToInt()
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStep, 0)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    interactionSource = volumeInteractionSource,
                                    thumb = {},
                                    track = { sliderState ->
                                        PlayerSliderTrack(
                                            sliderState = sliderState,
                                            colors = SliderDefaults.colors(
                                                activeTrackColor = textButtonColor.copy(alpha = 0.7f),
                                                inactiveTrackColor = textButtonColor.copy(alpha = 0.15f)
                                            ),
                                            trackHeight = volumeTrackHeight
                                        )
                                    }
                                )

                                Spacer(Modifier.width(12.dp))

                                Icon(
                                    painter = painterResource(R.drawable.volume_up),
                                    contentDescription = null,
                                    tint = textButtonColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer(scaleX = volumeIconScale, scaleY = volumeIconScale)
                                )
                            }
                        }

                        val displayBluetoothName = remember(bluetoothDeviceName) {
                            if (bluetoothDeviceName != null) bluetoothDeviceName else bluetoothDeviceName
                        }
                        
                        var lastNonNullName by remember { mutableStateOf<String?>(null) }
                        LaunchedEffect(bluetoothDeviceName) {
                            if (bluetoothDeviceName != null) lastNonNullName = bluetoothDeviceName
                        }

                        AnimatedVisibility(
                            visible = !useNewPlayerDesign && bluetoothDeviceName != null,
                            enter = fadeIn(tween(400)) + expandVertically(tween(400)),
                            exit = fadeOut(tween(400)) + shrinkVertically(tween(400)),
                            label = "BluetoothInfoVisibility"
                        ) {
                            val nameToShow = bluetoothDeviceName ?: lastNonNullName
                            Column {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            when {
                                                isSpeaker(nameToShow) -> R.drawable.speaker_applemusic
                                                isBuds(nameToShow) -> R.drawable.apple_airpods
                                                else -> R.drawable.apple_headset
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = textButtonColor.copy(alpha = 0.7f),
                                        modifier = Modifier.size(
                                            when {
                                                isSpeaker(nameToShow) -> 18.dp
                                                isBuds(nameToShow) -> 20.dp
                                                else -> 16.dp
                                            }
                                        )
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = nameToShow ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textButtonColor.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (LocalConfiguration.current.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                
                val density = LocalDensity.current
                val verticalPadding = max(
                    WindowInsets.systemBars.getTop(density),
                    WindowInsets.systemBars.getBottom(density)
                )
                val verticalPaddingDp = with(density) { verticalPadding.toDp() }
                val verticalWindowInsets = WindowInsets(left = 0.dp, top = verticalPaddingDp, right = 0.dp, bottom = verticalPaddingDp)
                
                Row(
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).add(verticalWindowInsets)
                        )
                        .padding(bottom = 24.dp)
                        .fillMaxSize()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .nestedScroll(state.preUpPostDownNestedScrollConnection)
                    ) {
                        val currentSliderPosition by rememberUpdatedState(sliderPosition)
                        val sliderPositionProvider = remember { { currentSliderPosition } }
                        val isExpandedProvider = remember(state) { { state.isExpanded } }
                        AnimatedContent(
                            targetState = showInlineLyrics,
                            label = "Lyrics",
                            transitionSpec = { fadeIn() togetherWith fadeOut() }
                        ) { showLyrics ->
                            if (showLyrics) {
                                InlineLyricsView(
                                    mediaMetadata = mediaMetadata,
                                    showLyrics = showLyrics,
                                    positionProvider = { effectivePosition }
                                )
                            } else {
                                Thumbnail(
                                    sliderPositionProvider = sliderPositionProvider,
                                    modifier = Modifier.animateContentSize(),
                                    isPlayerExpanded = isExpandedProvider,
                                    isLandscape = true,
                                    isListenTogetherGuest = isListenTogetherGuest,
                                    tocadiscos = tocadiscos,
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(if (showInlineLyrics) 0.65f else 1f, false)
                            .animateContentSize()
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                    ) {
                        Spacer(Modifier.weight(1f))

                        mediaMetadata?.let {
                            controlsContent(it)
                        }

                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            else -> if (gotaActiva) {
                val errorGota by playerConnection.error.collectAsState()
                val formatoGota = remember(currentAudioFormat, currentFormatEntity) {
                    val codec = currentAudioFormat?.sampleMimeType?.substringAfter("audio/")?.uppercase() ?: currentFormatEntity?.codecs?.uppercase()
                    val tasa = (currentFormatEntity?.bitrate ?: currentAudioFormat?.bitrate)?.takeIf { it > 0 }?.let { "${it / 1000} KBPS" }
                    listOfNotNull(codec?.takeIf { it.isNotBlank() }, tasa).joinToString("  ").ifBlank { null }
                }
                mediaMetadata?.let { meta ->
                    com.cglabs.lifemusic.ui.player.gota.ReproductorGota(
                        estado = estadoGota,
                        meta = meta,
                        datos = com.cglabs.lifemusic.ui.player.gota.DatosGota(
                            gusta = currentSong?.song?.liked == true,
                            sonando = effectiveIsPlaying,
                            cargando = playbackState == androidx.media3.common.Player.STATE_BUFFERING,
                            puedeAnterior = canSkipPrevious,
                            puedeSiguiente = canSkipNext,
                            invitado = isListenTogetherGuest,
                            silenciado = isMuted,
                            duracion = if (duration == C.TIME_UNSET) 0L else duration,
                            salida = if (isCasting) castDeviceName else null,
                            etiqueta = if (showCodecOnPlayer) formatoGota else null,
                            error = errorGota,
                            transmitiendo = isCasting,
                        ),
                        acciones = com.cglabs.lifemusic.ui.player.gota.AccionesGota(
                            play = {
                                when {
                                    isListenTogetherGuest -> playerConnection.toggleMute()
                                    isCasting -> if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                    playbackState == STATE_ENDED -> {
                                        playerConnection.player.seekTo(0, 0)
                                        playerConnection.player.playWhenReady = true
                                    }
                                    else -> playerConnection.togglePlayPause()
                                }
                            },
                            anterior = { playerConnection.seekToPrevious() },
                            siguiente = { playerConnection.seekToNext() },
                            anteriorSinVolver = { playerConnection.player.seekToPreviousMediaItem() },
                            meGusta = { playerConnection.toggleLike() },
                            meGustaLargo = descargarConCorazon,
                            dondeEstaElCorazon = { centroCorazon = it },
                            menu = {
                                menuState.show {
                                    OldPlayerMenu(
                                        mediaMetadata = meta,
                                        navController = navController,
                                        playerBottomSheetState = state,
                                        onShowDetailsDialog = { bottomSheetPageState.show { ShowMediaInfo(meta.id) } },
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                            artista = { id ->
                                navController.navigate("artist/$id")
                                state.collapseSoft()
                            },
                            buscar = { ms ->
                                if (isCasting) {
                                    castHandler?.seekTo(ms)
                                    lastManualSeekTime = System.currentTimeMillis()
                                } else {
                                    playerConnection.player.seekTo(ms)
                                }
                                position = ms
                            },
                            reintentar = { playerConnection.player.prepare() },
                            abrirLetra = { showInlineLyrics = true },
                        ),
                        servicio = playerConnection.service,
                        expandido = state.isExpanded,
                        posicion = { effectivePosition },
                        verLetra = showInlineLyrics,
                        letra = {
                            InlineLyricsView(
                                mediaMetadata = mediaMetadata,
                                showLyrics = showInlineLyrics,
                                positionProvider = { effectivePosition },
                            )
                        },
                        canvas = canvasArtwork,
                        mezcla = com.cglabs.lifemusic.ui.player.gota.MezclaGota(activa = mezclando, tocadiscos = tocadiscos),
                        abajo = queueSheetState.collapsedBound,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                            .nestedScroll(state.preUpPostDownNestedScrollConnection),
                    )
                }
            } else {
                val bottomPadding by animateDpAsState(
                    targetValue = if (isFullScreen) 0.dp else queueSheetState.collapsedBound,
                    label = "bottomPadding"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                    Modifier
                        .graphicsLayer {
                            // 2.1.0 · Apple Music con tocadiscos: el reproductor baja y le deja sitio al disco.
                            translationY = if (tocadiscosApple && tocadiscos != null) {
                                com.cglabs.lifemusic.ui.player.tocadiscos.Coreografia.recoge(tocadiscos.golpeParaPintar) * minOf(130.dp.toPx(), size.height * 0.16f)
                            } else {
                                0f
                            }
                        }
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = bottomPadding)
                        .animateContentSize(),
                ) {
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f),
                    ) {
                        val currentSliderPosition by rememberUpdatedState(sliderPosition)
                        val sliderPositionProvider = remember { { currentSliderPosition } }
                        val isExpandedProvider = remember(state) { { state.isExpanded } }
                        AnimatedContent(
                            targetState = showInlineLyrics,
                            label = "Lyrics",
                            transitionSpec = { fadeIn() togetherWith fadeOut() }
                        ) { showLyrics ->
                            if (showLyrics) {
                                InlineLyricsView(
                                    mediaMetadata = mediaMetadata,
                                    showLyrics = showLyrics,
                                    positionProvider = { effectivePosition }
                                )
                            } else {
                                Thumbnail(
                                    sliderPositionProvider = sliderPositionProvider,
                                    modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection),
                                    isPlayerExpanded = isExpandedProvider,
                                    isListenTogetherGuest = isListenTogetherGuest,
                                    tocadiscos = tocadiscos,
                                )
                            }
                        }
                    }

                    mediaMetadata?.let {
                        controlsContent(it)
                    }

                    Spacer(Modifier.height(if (useNewPlayerDesign) 30.dp else 8.dp))
                }
            }
        }

        // 2.1.0 · Mixed Editor: el aviso de arriba mientras se acerca y dura la transicion.
        val avisoVisible = mezclando && tocadiscos?.activo == true
        val estiloPlaneado = com.cglabs.lifemusic.ui.screens.mixed.nombreDeEstiloPlaneado(automixDebug?.estilo)
        val compasesPlaneados = automixDebug?.compases ?: 0
        val textoDelAviso = remember(tocadiscos?.idA, estiloPlaneado, compasesPlaneados) {
            when {
                // Con menos de 2 compases (las mezclas cortas del Auto) solo se nombra el estilo: «1 compases» no.
                automixDebug?.estilo in listOf("corte", "eco", "cierre") || compasesPlaneados < 2 ->
                    context.getString(R.string.mixed_aviso, estiloPlaneado)
                else -> context.getString(R.string.mixed_aviso_compases, estiloPlaneado, compasesPlaneados)
            }
        }
        com.cglabs.lifemusic.ui.screens.mixed.AvisoDeMezcla(
            visible = avisoVisible,
            texto = textoDelAviso,
            sobreOscuro = playerBackground != PlayerBackgroundStyle.DEFAULT,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp),
        )

        // 2.1.0 · Apple Music con tocadiscos: la fila de abajo se va mientras el reproductor esta recogido.
        val filaEscondida by remember(tocadiscosApple, tocadiscos) {
            derivedStateOf {
                tocadiscosApple && tocadiscos != null && queueSheetState.isCollapsed &&
                    com.cglabs.lifemusic.ui.player.tocadiscos.Coreografia.escondeFila(tocadiscos.golpeParaPintar) > 0.5f
            }
        }
        AnimatedVisibility(
            visible = !isFullScreen && !filaEscondida,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Queue(
                state = queueSheetState,
                playerBottomSheetState = state,
            navController = navController,
            background =
            if (useBlackBackground) {
                Color.Black
            } else {
                MaterialTheme.colorScheme.surface 
            },
            onBackgroundColor = onBackgroundColor,
            TextBackgroundColor = TextBackgroundColor,
            textButtonColor = textButtonColor,
            iconButtonColor = iconButtonColor,
            pureBlack = pureBlack,
            showInlineLyrics = showInlineLyrics,
            playerBackground = playerBackground,
            gota = gotaActiva,
            onAbrirMezcla = {
                mostrarModoMezcla = true
                com.cglabs.lifemusic.ui.guia.Guia.hecho(com.cglabs.lifemusic.ui.guia.Guia.EV_HOJA_MIX)
            },
            onToggleLyrics = {
                showInlineLyrics = !showInlineLyrics
            },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InlineLyricsView(
    mediaMetadata: MediaMetadata?,
    showLyrics: Boolean,
    positionProvider: () -> Long
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val lyrics = remember(currentLyrics) { currentLyrics?.lyrics?.trim() }
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(mediaMetadata?.id, currentLyrics) {
        if (mediaMetadata != null && currentLyrics == null) {
            delay(500)
            // withContext y no coroutineScope.launch: aquel se escapaba del
            // efecto y seguia vivo al cambiar de cancion, encadenando peticiones
            // a los proveedores por cada pista que pasara. Asi muere con el.
            withContext(Dispatchers.IO) {
                try {
                    val existing = database.lyrics(mediaMetadata.id).firstOrNull()
                    if (existing != null) return@withContext
                    val entryPoint = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        com.cglabs.lifemusic.di.LyricsHelperEntryPoint::class.java
                    )
                    val lyricsHelper = entryPoint.lyricsHelper()
                    val fetchedLyricsWithProvider = lyricsHelper.getLyrics(mediaMetadata)
                    database.query {
                        upsert(LyricsEntity(mediaMetadata.id, fetchedLyricsWithProvider.lyrics ?: "", fetchedLyricsWithProvider.providerName))
                    }
                } catch (e: Exception) {
                    
                }
            }
        }
    }

    Box (
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            lyrics == null -> {
                ContainedLoadingIndicator()
            }
            lyrics == LyricsEntity.LYRICS_NOT_FOUND -> {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
            else -> {
                val lyricsContent: @Composable () -> Unit = {
                    Lyrics(
                        sliderPositionProvider = positionProvider,
                        modifier = Modifier.padding(horizontal = 24.dp),
                        showLyrics = showLyrics
                    )
                }
                ProvideTextStyle(
                    value = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                ) {
                    lyricsContent()
                }
            }
        }
    }
}


@Composable
fun MoreActionsButton(
    mediaMetadata: MediaMetadata,
    navController: NavController,
    state: BottomSheetState,
    textButtonColor: Color,
    iconButtonColor: Color
) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(textButtonColor)
            .clickable {
                menuState.show {
                    PlayerMenu(
                        mediaMetadata = mediaMetadata,
                        navController = navController,
                        playerBottomSheetState = state,
                        onShowDetailsDialog = {
                            mediaMetadata.id.let {
                                bottomSheetPageState.show {
                                    ShowMediaInfo(it)
                                }
                            }
                        },
                        onDismiss = menuState::dismiss
                    )
                }
            }
    ) {
        Image(
            painter = painterResource(R.drawable.more_vert),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconButtonColor)
        )
    }
}

@Composable
private fun PlayerMoreMenuButton(
    mediaMetadata: MediaMetadata,
    navController: NavController,
    state: BottomSheetState,
    textButtonColor: Color,
    iconButtonColor: Color,
) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(textButtonColor)
            .clickable {
                menuState.show {
                    PlayerMenu(
                        mediaMetadata = mediaMetadata,
                        navController = navController,
                        playerBottomSheetState = state,
                        onShowDetailsDialog = {
                            mediaMetadata.id.let {
                                bottomSheetPageState.show {
                                    ShowMediaInfo(it)
                                }
                            }
                        },
                        onDismiss = menuState::dismiss,
                    )
                }
            },
    ) {
        Image(
            painter = painterResource(R.drawable.more_horiz),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconButtonColor),
        )
    }
}

@Composable
private fun BackgroundVideoView(
    videoUrl: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    
    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setMaxVideoSize(4096, 4096)
                .setForceHighestSupportedBitrate(true)
                .build()
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setTargetBufferBytes(20 * 1024 * 1024) 
                    .build()
            )
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                playWhenReady = isPlaying
            }
    }

    val aspectRatioFrameLayout = remember {
        AspectRatioFrameLayout(context).apply {
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspectRatioFrameLayout.setAspectRatio(videoSize.width.toFloat() / videoSize.height)
                }
            }
            override fun onRenderedFirstFrame() {
                isVideoReady = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(videoUrl) {
        isVideoReady = false
        val mediaItem = MediaItem.Builder()
            .setUri(videoUrl)
            .setMimeType(if (videoUrl.contains("m3u8")) MimeTypes.APPLICATION_M3U8 else MimeTypes.VIDEO_MP4)
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
    }

    LaunchedEffect(isPlaying) {
        exoPlayer.playWhenReady = isPlaying
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (isVideoReady) 1f else 0f,
        animationSpec = tween(800),
        label = "videoAlpha"
    )

    AndroidView(
        factory = { _ ->
            aspectRatioFrameLayout.apply {
                
                isEnabled = false
                isClickable = false
                isFocusable = false

                
                if (childCount == 0) {
                    val textureView = TextureView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    }
                    addView(textureView)
                    exoPlayer.setVideoTextureView(textureView)
                }
            }
        },
        modifier = modifier.alpha(alpha)
    )
}
