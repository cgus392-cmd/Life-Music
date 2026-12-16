

package com.cglabs.lifemusic
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.ui.screens.settings.RingtoneViewModel
import com.cglabs.lifemusic.ui.component.BrandTitle
import com.cglabs.lifemusic.ui.component.RingtoneTrimmerDialog
import com.cglabs.lifemusic.ui.component.RingtoneProgressDialog
import com.cglabs.lifemusic.ui.component.AppFloatingNavBar
import com.cglabs.lifemusic.ui.component.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.cglabs.lifemusic.constants.UseFloatingNavBarKey
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import android.Manifest
import android.annotation.SuppressLint
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button

import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.cglabs.lifemusic.constants.AppBarHeight
import com.cglabs.lifemusic.constants.AiRecommendationsKey
import com.cglabs.lifemusic.constants.AppLanguageKey
import com.cglabs.lifemusic.constants.DarkModeKey
import com.cglabs.lifemusic.constants.DefaultOpenTabKey
import com.cglabs.lifemusic.constants.DisableScreenshotKey
import com.cglabs.lifemusic.constants.DynamicThemeKey
import com.cglabs.lifemusic.constants.EnableHighRefreshRateKey
import com.cglabs.lifemusic.constants.FloatingToolbarBottomPadding
import com.cglabs.lifemusic.constants.FloatingToolbarHorizontalPadding
import com.cglabs.lifemusic.constants.ListenTogetherInTopBarKey
import com.cglabs.lifemusic.constants.ListenTogetherUsernameKey
import com.cglabs.lifemusic.constants.MiniPlayerBottomSpacing
import com.cglabs.lifemusic.constants.MiniPlayerHeight
import com.cglabs.lifemusic.constants.NavigationBarAnimationSpec
import com.cglabs.lifemusic.constants.NavigationBarHeight
import com.cglabs.lifemusic.appcore.updater.checkForUpdate
import com.cglabs.lifemusic.appcore.updater.getAutoUpdateCheckSetting
import com.cglabs.lifemusic.appcore.updater.isNewerVersion
import com.cglabs.lifemusic.appcore.updater.saveUpdateAvailableState
import com.cglabs.lifemusic.appcore.updater.getUpdateNotificationsSetting
import com.cglabs.lifemusic.appcore.UpdateNotificationHelper
import android.util.Log
import androidx.compose.ui.platform.LocalContext
import com.cglabs.lifemusic.constants.PauseListenHistoryKey
import com.cglabs.lifemusic.constants.PauseSearchHistoryKey
import com.cglabs.lifemusic.constants.PureBlackKey
import com.cglabs.lifemusic.constants.SYSTEM_DEFAULT
import com.cglabs.lifemusic.constants.SelectedThemeColorKey
import com.cglabs.lifemusic.constants.StopMusicOnTaskClearKey
import com.cglabs.lifemusic.constants.UseNewMiniPlayerDesignKey
import com.cglabs.lifemusic.constants.*
import com.cglabs.lifemusic.ui.component.shimmer.getShimmerTheme
import com.cglabs.lifemusic.db.MusicDatabase
import com.cglabs.lifemusic.db.entities.SearchHistory
import com.cglabs.lifemusic.extensions.toEnum
import com.cglabs.lifemusic.models.toMediaMetadata
import com.cglabs.lifemusic.playback.DownloadUtil
import com.cglabs.lifemusic.playback.MusicService
import com.cglabs.lifemusic.playback.MusicService.MusicBinder
import com.cglabs.lifemusic.playback.PlayerConnection
import com.cglabs.lifemusic.playback.queues.YouTubeQueue
import com.cglabs.lifemusic.ui.component.*
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.layerBackdrop
import com.cglabs.lifemusic.ui.menu.YouTubeSongMenu
import com.cglabs.lifemusic.ui.player.BottomSheetPlayer
import com.cglabs.lifemusic.ui.screens.Screens
import com.cglabs.lifemusic.ui.screens.WelcomeDialog
import com.cglabs.lifemusic.ui.screens.BoletinDeVersionDialog
import com.cglabs.lifemusic.ui.screens.Boletines
import com.cglabs.lifemusic.ui.component.SaludoDeEntrada
import com.cglabs.lifemusic.ui.component.SaludoEntrada
import com.cglabs.lifemusic.ui.screens.navigationBuilder
import com.cglabs.lifemusic.ui.screens.settings.DarkMode
import com.cglabs.lifemusic.ui.screens.settings.NavigationTab
import com.cglabs.lifemusic.ui.theme.ColorSaver
import com.cglabs.lifemusic.ui.theme.DefaultThemeColor
import com.cglabs.lifemusic.ui.theme.LifeMusicTheme
import com.cglabs.lifemusic.ui.theme.extractThemeColor
import com.cglabs.lifemusic.ui.utils.appBarScrollBehavior
import com.cglabs.lifemusic.ui.utils.resetHeightOffset
import com.cglabs.lifemusic.utils.SyncUtils
import com.cglabs.lifemusic.utils.dataStore
import com.cglabs.lifemusic.utils.get
import com.cglabs.lifemusic.utils.rememberEnumPreference
import com.cglabs.lifemusic.utils.rememberPreference
import com.cglabs.lifemusic.utils.reportException
import com.cglabs.lifemusic.utils.setAppLocale
import com.cglabs.lifemusic.viewmodels.HomeViewModel
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object {
        const val ACTION_SEARCH = "com.cglabs.lifemusic.action.SEARCH"
        const val ACTION_LIBRARY = "com.cglabs.lifemusic.action.LIBRARY"
        const val ACTION_RECOGNITION = "com.cglabs.lifemusic.action.RECOGNITION"
        /** Abre la pantalla de actualizacion de la app (la usa la notificacion de version nueva). */
        const val ACTION_UPDATE = "com.cglabs.lifemusic.action.UPDATE"
        /** Abre el Reto de la semana (la usa el recordatorio diario). */
        const val ACTION_RETO = "com.cglabs.lifemusic.action.RETO"
        /** 2.2.0 · La notificacion de un aviso del equipo: abre la app y, si el aviso trae enlace, va ahi. */
        const val ACTION_AVISO = "com.cglabs.lifemusic.action.AVISO"
        const val EXTRA_ENLACE_AVISO = "enlace_aviso"

        /** Abren Me gusta y Descargas (los usa el widget «Tu musica»). */
        const val ACTION_ME_GUSTA = "com.cglabs.lifemusic.action.LIKED"
        const val ACTION_DESCARGAS = "com.cglabs.lifemusic.action.DOWNLOADS"

        /** Acciones de notificacion, atajo o widget que abren una pantalla concreta. */
        private fun rutaDeAccion(accion: String?): String? = when (accion) {
            ACTION_UPDATE -> "update"
            ACTION_RETO -> "concurso"
            ACTION_SEARCH -> Screens.Search.route
            ACTION_ME_GUSTA -> "auto_playlist/liked"
            ACTION_DESCARGAS -> "auto_playlist/downloaded"
            else -> null
        }
        const val EXTRA_AUTO_START_RECOGNITION = "auto_start_recognition"
    }

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var listenTogetherManager: com.cglabs.lifemusic.listentogether.ListenTogetherManager

    // 14-12 · Para el Canvas de Spotify: la sesión se carga al abrir la app, no solo al entrar a la pestaña Spotify.
    @Inject
    lateinit var spotifyImportRepository: com.cglabs.lifemusic.spotifyimport.SpotifyImportRepository
    private lateinit var navController: NavHostController
    private var pendingIntent: Intent? = null

    /**
     * Pantalla que abrir al arrancar por una notificacion: solo si la actividad
     * nace de verdad con esa accion. Si el sistema mata el proceso y luego
     * recrea la actividad, el intent raiz de la tarea sigue siendo ese, pero
     * savedInstanceState ya no es null y no se vuelve a abrir.
     */
    private var rutaAlArrancar: String? = null

    /** Igual, para la notificacion de un aviso con enlace (ver [abrirEnlaceDeAviso]). */
    private var avisoAlArrancar: String? = null

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicBinder) {
                try {
                    playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                    Timber.tag("MainActivity").d("PlayerConnection created successfully")
                    
                    listenTogetherManager.setPlayerConnection(playerConnection)
                } catch (e: Exception) {
                    Timber.tag("MainActivity").e(e, "Failed to create PlayerConnection")
                    
                    lifecycleScope.launch {
                        delay(500)
                        try {
                            playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                            listenTogetherManager.setPlayerConnection(playerConnection)
                        } catch (e2: Exception) {
                            Timber.tag("MainActivity").e(e2, "Failed to create PlayerConnection on retry")
                        }
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            
            listenTogetherManager.setPlayerConnection(null)
            playerConnection?.dispose()
            playerConnection = null
        }
    }

    override fun onStart() {
        super.onStart()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1000)
            }
        }

        
        
        
        bindService(
            Intent(this, MusicService::class.java),
            serviceConnection,
            BIND_AUTO_CREATE
        )

        // 14-12 · La sesión de Spotify (si hay cuenta) para pedir los Canvas. Sin cuenta no hace nada; si el
        // permiso venció, lo renueva con la cookie guardada. Nunca tumba la app.
        lifecycleScope.launch {
            runCatching { spotifyImportRepository.restoreSession() }
        }
    }

    override fun onStop() {
        unbindService(serviceConnection)
        super.onStop()
    }

    /**
     * Teclas de volumen en modo ambiente: se las queda la pantalla para que no
     * salga el panel del sistema (ver AmbienteVolumen). En cualquier otra
     * pantalla siguen su camino normal.
     */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean =
        if (com.cglabs.lifemusic.ui.screens.ambient.AmbienteVolumen.atender(this, event)) true
        else super.dispatchKeyEvent(event)

    override fun onDestroy() {
        super.onDestroy()
        if (dataStore.get(StopMusicOnTaskClearKey, false) &&
            playerConnection?.isPlaying?.value == true &&
            isFinishing
        ) {
            stopService(Intent(this, MusicService::class.java))
            unbindService(serviceConnection)
            playerConnection = null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (::navController.isInitialized) {
            handleDeepLinkIntent(intent, navController)
            handleRecognitionIntent(intent, navController)
            handleAssistantSearchIntent(intent, navController)
            handleRutaIntent(intent, navController)
        } else {
            pendingIntent = intent
        }
    }

    private var isPlaying = false

    override fun startForegroundService(service: Intent): android.content.ComponentName? {
        return try {
            super.startForegroundService(service)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                Timber.e(e, "Suppressed ForegroundServiceStartNotAllowedException in MainActivity")
                null
            } else {
                throw e
            }
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        rutaAlArrancar = if (savedInstanceState == null) rutaDeAccion(intent?.action) else null
        avisoAlArrancar = if (savedInstanceState == null && intent?.action == ACTION_AVISO) intent.getStringExtra(EXTRA_ENLACE_AVISO) else null
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

        
        listenTogetherManager.initialize()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val locale = dataStore[AppLanguageKey]
                ?.takeUnless { it == SYSTEM_DEFAULT }
                ?.let { Locale.forLanguageTag(it) }
                ?: Locale.getDefault()
            setAppLocale(this, locale)
        }

        lifecycleScope.launch {
            dataStore.data
                .map { (try { it[DisableScreenshotKey] } catch(e: Exception) { null }) ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }
        
        lifecycleScope.launch {
            dataStore.data
                .map { (try { it[AiRecommendationsKey] } catch(e: Exception) { null }) ?: false }
                .distinctUntilChanged()
                .collectLatest { enabled ->
                    val workManager = androidx.work.WorkManager.getInstance(this@MainActivity)
                    if (enabled) {
                        val request = androidx.work.PeriodicWorkRequestBuilder<com.cglabs.lifemusic.ai.AiRecommendationWorker>(1, java.util.concurrent.TimeUnit.DAYS)
                            .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
                            .build()
                        workManager.enqueueUniquePeriodicWork(
                            "AiRecommendationWorker",
                            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                            request
                        )
                    } else {
                        workManager.cancelUniqueWork("AiRecommendationWorker")
                    }
                }
        }

        setContent {
            LifeMusicApp(
                playerConnection = playerConnection,
                database = database,
                downloadUtil = downloadUtil,
                syncUtils = syncUtils,
            )
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun LifeMusicApp(
        playerConnection: PlayerConnection?,
        database: MusicDatabase,
        downloadUtil: DownloadUtil,
        syncUtils: SyncUtils,
    ) {
        val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
        val enableHighRefreshRate by rememberPreference(EnableHighRefreshRateKey, defaultValue = true)
        val context = LocalContext.current
        var showUpdateDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
        var availableUpdateVersion by remember { androidx.compose.runtime.mutableStateOf("") }
        var availableUpdateChangelog by remember { androidx.compose.runtime.mutableStateOf<List<com.cglabs.lifemusic.appcore.updater.ChangelogSection>>(emptyList()) }
        var availableUpdateDescription by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
        var availableUpdateSize by remember { androidx.compose.runtime.mutableStateOf("") }
        var availableUpdateApkUrl by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) {
            val prefs = context.dataStore.data.first()

            if (getAutoUpdateCheckSetting(context)) {
                
                delay(2000L)
                checkForUpdate(
                    context = context,
                    onSuccess = { latestVersion, isAvailable, changelog, size, _, description, _, apkUrl ->
                        val currentVersion = BuildConfig.VERSION_NAME
                        Log.d("UpdateCheck", "Startup check success. Latest: $latestVersion, Current: $currentVersion, isAvailable: $isAvailable")
                        saveUpdateAvailableState(context, isAvailable)
                        
                        // «Mas tarde» aparta esa version 3 dias; la notificacion sale igual una sola vez.
                        if (isAvailable && !com.cglabs.lifemusic.appcore.updater.estaPospuesta(context, latestVersion)) {
                            availableUpdateVersion = latestVersion
                            availableUpdateChangelog = changelog
                            availableUpdateDescription = description
                            availableUpdateSize = size
                            availableUpdateApkUrl = apkUrl
                            showUpdateDialog = true
                        }

                        if (isAvailable) {
                            UpdateNotificationHelper.avisarSiHaceFalta(context, latestVersion)
                        }
                    },
                    onError = {
                        Log.e("UpdateCheck", "Startup check failed")
                        
                    }
                )
            }
        }

        LaunchedEffect(enableHighRefreshRate) {
            val window = this@MainActivity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val layoutParams = window.attributes
                if (enableHighRefreshRate) {
                    layoutParams.preferredDisplayModeId = 0
                } else {
                    val modes = window.windowManager.defaultDisplay.supportedModes
                    val mode60 = modes.firstOrNull { kotlin.math.abs(it.refreshRate - 60f) < 1f }
                        ?: modes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }

                    if (mode60 != null) {
                        layoutParams.preferredDisplayModeId = mode60.modeId
                    }
                }
                window.attributes = layoutParams
            } else {
                val params = window.attributes
                if (enableHighRefreshRate) {
                    params.preferredRefreshRate = 0f
                } else {
                    params.preferredRefreshRate = 60f
                }
                window.attributes = params
            }
        }

        val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
        val isSystemInDarkTheme = isSystemInDarkTheme()
        val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        }

        LaunchedEffect(useDarkTheme) {
            setSystemBarAppearance(useDarkTheme)
        }

        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val pureBlack = remember(pureBlackEnabled, useDarkTheme) {
            pureBlackEnabled && useDarkTheme
        }

        val (selectedThemeColorInt) = rememberPreference(SelectedThemeColorKey, defaultValue = DefaultThemeColor.toArgb())
        val selectedThemeColor = Color(selectedThemeColorInt)

        var themeColor by rememberSaveable(stateSaver = ColorSaver) {
            mutableStateOf(selectedThemeColor)
        }

        LaunchedEffect(selectedThemeColor) {
            if (!enableDynamicTheme) {
                themeColor = selectedThemeColor
            }
        }

        // Si el reproductor «Gota» esta a la vista: lo avisa la hoja del reproductor, mas abajo.
        val gotaALaVista = remember { mutableStateOf(false) }

        LaunchedEffect(playerConnection, enableDynamicTheme, selectedThemeColor) {
            val playerConnection = playerConnection
            if (!enableDynamicTheme || playerConnection == null) {
                themeColor = selectedThemeColor
                return@LaunchedEffect
            }

            playerConnection.service.currentMediaMetadata.collectLatest { song ->
                if (song?.thumbnailUrl != null) {
                    // Cambiar el color del tema vuelve a armar toda la pantalla (medio segundo en un A04s, 24-11). Con «Gota»
                    // abierto nada de eso se ve: en un telefono modesto espera a que se cierre y termine de bajar.
                    if (gotaALaVista.value && com.cglabs.lifemusic.utils.ModoLigero.esGamaBaja(this@MainActivity)) {
                        snapshotFlow { gotaALaVista.value }.first { !it }
                        delay(500)
                    }
                    withContext(Dispatchers.IO) {
                        try {
                            val result = imageLoader.execute(
                                ImageRequest.Builder(this@MainActivity)
                                    .data(song.thumbnailUrl)
                                    .allowHardware(false)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .networkCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build()
                            )
                            themeColor = result.image?.toBitmap()?.extractThemeColor() ?: selectedThemeColor
                        } catch (e: Exception) {
                            
                            themeColor = selectedThemeColor
                        }
                    }
                } else {
                    themeColor = selectedThemeColor
                }
            }
        }

        val (enableHaptics) = rememberPreference(com.cglabs.lifemusic.constants.EnableHapticsKey, defaultValue = false)
        val view = LocalView.current
        var lastScrollHapticTime by remember { mutableStateOf(0L) }

        LifeMusicTheme(
            darkTheme = useDarkTheme,
            pureBlack = pureBlack,
            themeColor = themeColor,
        ) {


            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface)
                    .pointerInput(enableHaptics) {
                        if (enableHaptics) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    val isClick = event.changes.any { it.changedToDown() }
                                    val isScroll = event.changes.any { it.positionChange() != Offset.Zero && it.pressed }
                                    if (isClick) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    } else if (isScroll) {
                                        val currentTime = System.currentTimeMillis()
                                        if (currentTime - lastScrollHapticTime > 100) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            lastScrollHapticTime = currentTime
                                        }
                                    }
                                }
                            }
                        }
                    }
            ) {
                val focusManager = LocalFocusManager.current
                val density = LocalDensity.current
                val configuration = LocalWindowInfo.current
                val cutoutInsets = WindowInsets.displayCutout
                val windowsInsets = WindowInsets.systemBars
                val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }
                val bottomInsetDp = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

                val navController = rememberNavController()

                if (showUpdateDialog) {
                    // 1.3.1: la hoja con la imagen de la version y sus funciones (antes,
                    // una ventana sencilla). «Actualizar ahora» empieza a bajar y lleva a
                    // la pantalla del actualizador, que muestra el progreso e instala.
                    val novedadesNuevas by com.cglabs.lifemusic.appcore.updater.Novedades.disponibles.collectAsState()
                    com.cglabs.lifemusic.appcore.updater.HojaDeActualizacion(
                        version = availableUpdateVersion,
                        tamanoMb = availableUpdateSize,
                        novedades = novedadesNuevas,
                        changelog = availableUpdateChangelog,
                        descripcion = availableUpdateDescription,
                        onActualizar = {
                            showUpdateDialog = false
                            availableUpdateApkUrl?.let { url ->
                                com.cglabs.lifemusic.appcore.updater.encolarDescarga(context, availableUpdateVersion, url, availableUpdateSize)
                            }
                            navController.navigate("update") { launchSingleTop = true }
                        },
                        onMasTarde = {
                            showUpdateDialog = false
                            com.cglabs.lifemusic.appcore.updater.posponerActualizacion(context, availableUpdateVersion)
                        },
                    )
                }
                val homeViewModel: HomeViewModel = hiltViewModel()
                val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

                val (listenTogetherInTopBar) = rememberPreference(ListenTogetherInTopBarKey, defaultValue = true)
                val navigationItems = remember(listenTogetherInTopBar) { 
                    if (listenTogetherInTopBar) {
                        Screens.MainScreens.filter { it != Screens.ListenTogether }
                    } else {
                        Screens.MainScreens
                    }
                }
                val (useNewMiniPlayerDesign) = rememberPreference(UseNewMiniPlayerDesignKey, defaultValue = true)
                val defaultOpenTab = remember {
                    dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
                }
                // Venian cruzados de Echo: «Buscar» abria la Biblioteca y «Biblioteca»
                // caia en Inicio. Biblioteca arranca en su pestaña; Buscar arranca en
                // Inicio y abre la busqueda encima (rutaDeAccion).
                val tabOpenedFromShortcut = remember {
                    when (intent?.action) {
                        ACTION_LIBRARY -> NavigationTab.LIBRARY
                        else -> null
                    }
                }

                val topLevelScreens = remember {
                    listOf(
                        Screens.Home.route,
                        Screens.Library.route,
                        Screens.ListenTogether.route,
                        "settings",
                    )
                }

                val (query, onQueryChange) = rememberSaveable(stateSaver = TextFieldValue.Saver) {
                    mutableStateOf(TextFieldValue())
                }

                val onSearch: (String) -> Unit = remember {
                    { searchQuery ->
                        if (searchQuery.isNotEmpty()) {
                            navController.navigate("search/${URLEncoder.encode(searchQuery, "UTF-8")}")

                            if (dataStore[PauseSearchHistoryKey] != true) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    database.query {
                                        insert(SearchHistory(query = searchQuery))
                                    }
                                }
                            }
                        }
                    }
                }

                
                val currentRoute by remember {
                    derivedStateOf { navBackStackEntry?.destination?.route }
                }

                val inSearchScreen by remember {
                    derivedStateOf { currentRoute?.startsWith("search/") == true }
                }
                val navigationItemRoutes = remember(navigationItems) {
                    navigationItems.map { it.route }.toSet()
                }

                val shouldShowNavigationBar = remember(currentRoute, navigationItemRoutes) {
                    currentRoute == null ||
                        navigationItemRoutes.contains(currentRoute) ||
                        currentRoute!!.startsWith("search/") ||
                        currentRoute!!.startsWith("album/") ||
                        currentRoute!!.startsWith("online_playlist/") ||
                        currentRoute!!.startsWith("local_playlist/") ||
                        currentRoute!!.startsWith("spotify_playlist/") ||
                        currentRoute!!.startsWith("artist/")
                }

                val isLandscape = configuration.containerDpSize.width > configuration.containerDpSize.height

                val showRail = isLandscape && !inSearchScreen &&
                    currentRoute != "ambient_mode" && currentRoute != "karaoke" && currentRoute != "recorrido"

                val navPadding = if (shouldShowNavigationBar && !showRail) {
                    NavigationBarHeight + FloatingToolbarBottomPadding
                } else {
                    0.dp
                }

                val navigationBarHeight by animateDpAsState(
                    targetValue = if (shouldShowNavigationBar && !showRail) NavigationBarHeight else 0.dp,
                    animationSpec = NavigationBarAnimationSpec,
                    label = "navBarHeight",
                )

                val (useFloatingNavBar) = rememberPreference(UseFloatingNavBarKey, defaultValue = false)
                val floatingNavBarScrollConnection = rememberFloatingTabBarScrollConnection()

                val playerBottomSheetState = rememberBottomSheetState(
                    dismissedBound = 0.dp,
                    collapsedBound = if (useFloatingNavBar && !showRail && shouldShowNavigationBar) {
                        0.dp
                    } else {
                        bottomInset +
                            (if (!showRail && shouldShowNavigationBar) navPadding else 0.dp) +
                            (if (useNewMiniPlayerDesign) MiniPlayerBottomSpacing else 0.dp) +
                            MiniPlayerHeight
                    },
                    expandedBound = maxHeight,
                )

                val (reproductorGota) = rememberPreference(com.cglabs.lifemusic.constants.ReproductorGotaKey, defaultValue = false)
                LaunchedEffect(playerBottomSheetState, reproductorGota) {
                    snapshotFlow { reproductorGota && !playerBottomSheetState.isCollapsed && !playerBottomSheetState.isDismissed }
                        .collect { gotaALaVista.value = it }
                }

                // 2.2.0 · La parte de la app que se esta usando: va en el reporte de una falla y en la señal de vida.
                LaunchedEffect(navBackStackEntry, playerBottomSheetState) {
                    val ruta = navBackStackEntry?.destination?.route
                    snapshotFlow { playerBottomSheetState.isExpanded to gotaALaVista.value }
                        .collect { (abierto, gota) ->
                            com.cglabs.lifemusic.comunidad.SenalDeVida.enPantalla(
                                when {
                                    gota -> "gota"
                                    abierto -> "reproductor"
                                    else -> com.cglabs.lifemusic.comunidad.SenalDeVida.pantallaDe(ruta)
                                }
                            )
                        }
                }

                val onShuffleClick: (() -> Unit)? = remember(playerConnection, playerBottomSheetState) {
                    playerConnection?.let { connection ->
                        {
                            if (playerBottomSheetState.isExpanded) {
                                playerBottomSheetState.collapseSoft()
                            }
                            connection.player.shuffleModeEnabled = !connection.player.shuffleModeEnabled
                        }
                    }
                }

                val onMusicRecognitionClick: (() -> Unit) = remember(navController, playerBottomSheetState) {
                    {
                        if (playerBottomSheetState.isExpanded) {
                            playerBottomSheetState.collapseSoft()
                        }
                        navController.navigate("recognition") {
                            launchSingleTop = true
                        }
                    }
                }

                val playerMediaMetadata = playerConnection?.player?.currentMediaItem?.mediaMetadata
                val hasDockedPlayerAccessory =
                    useFloatingNavBar && playerMediaMetadata != null && !showRail && shouldShowNavigationBar

                val playerAwareWindowInsets = remember(
                    bottomInset,
                    shouldShowNavigationBar,
                    playerBottomSheetState.isDismissed,
                    showRail,
                ) {
                    var bottom = bottomInset
                    if (shouldShowNavigationBar && !showRail) {
                        bottom += NavigationBarHeight
                    }
                    if (!playerBottomSheetState.isDismissed) bottom += MiniPlayerHeight
                    windowsInsets
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                        .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                }
                appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    }
                )

                val topAppBarScrollBehavior = appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    },
                )

                
                LaunchedEffect(navBackStackEntry) {
                    if (inSearchScreen) {
                        val searchQuery = withContext(Dispatchers.IO) {
                            val rawQuery = navBackStackEntry?.arguments?.getString("query")!!
                            try {
                                URLDecoder.decode(rawQuery, "UTF-8")
                            } catch (e: IllegalArgumentException) {
                                rawQuery
                            }
                        }
                        onQueryChange(
                            TextFieldValue(
                                searchQuery,
                                TextRange(searchQuery.length)
                            )
                        )
                    } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        onQueryChange(TextFieldValue())
                    }

                    
                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        if (navigationItems.fastAny { it.route == previousTab }) {
                            topAppBarScrollBehavior.state.resetHeightOffset()
                        }
                    }

                    topAppBarScrollBehavior.state.resetHeightOffset()

                    
                    navController.currentBackStackEntry?.destination?.route?.let {
                        setPreviousTab(it)
                    }
                }

                LaunchedEffect(playerConnection) {
                    val player = playerConnection?.player ?: return@LaunchedEffect
                    if (player.currentMediaItem == null) {
                        if (!playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.dismiss()
                        }
                    } else {
                        if (playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.collapseSoft()
                        }
                    }
                }

                DisposableEffect(playerConnection, playerBottomSheetState) {
                    val player = playerConnection?.player ?: return@DisposableEffect onDispose { }
                    val listener = object : Player.Listener {
                        override fun onMediaItemTransition(
                            mediaItem: MediaItem?,
                            reason: Int,
                        ) {
                            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
                                mediaItem != null &&
                                playerBottomSheetState.isDismissed
                            ) {
                                playerBottomSheetState.collapseSoft()
                            }
                        }
                    }
                    player.addListener(listener)
                    onDispose {
                        player.removeListener(listener)
                    }
                }

                var shouldShowTopBar by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(navBackStackEntry, listenTogetherInTopBar) {
                    val currentRoute = navBackStackEntry?.destination?.route
                    val isListenTogetherScreen = currentRoute == Screens.ListenTogether.route || 
                        currentRoute == "listen_together_from_topbar"
                    shouldShowTopBar = currentRoute in topLevelScreens &&
                        currentRoute != "settings" &&
                        !(isListenTogetherScreen && listenTogetherInTopBar)
                }

                val coroutineScope = rememberCoroutineScope()
                var sharedSong: SongItem? by remember {
                    mutableStateOf(null)
                }
                val snackbarHostState = remember { SnackbarHostState() }

                val (lastOpenedVersionCode, setLastOpenedVersionCode) = rememberPreference(com.cglabs.lifemusic.constants.LastOpenedVersionCodeKey, -1)
                var showWelcomeDialog by remember { mutableStateOf(false) }
                var mostrarBoletin by remember { mutableStateOf(false) }
                // 2.1.0 · Lo nuevo de la version instalada, de su ficha en linea (desde la 2.x).
                var mostrarLoNuevo by remember { mutableStateOf(false) }
                // 2.0: el recorrido de bienvenida es una ruta propia, opaca y a pantalla completa.
                var abrirRecorrido by remember { mutableStateOf(false) }
                // Saludo de entrada: una vez por arranque en frio, y nunca encima de la
                // bienvenida ni del boletin. Dos intros seguidas es una de mas.
                var mostrarSaludo by remember { mutableStateOf(SaludoEntrada.reclamarArranqueEnFrio()) }
                val esPrimerArranque = lastOpenedVersionCode < BuildConfig.VERSION_CODE

                // Instalacion nueva: la bienvenida. Actualizacion: el boletin de lo
                // nuevo, si esta version tiene algo que contar; si no, nada, y se
                // anota la version en silencio. Antes la bienvenida salia en cada
                // actualizacion, como si el usuario no la hubiera visto ya.
                LaunchedEffect(lastOpenedVersionCode) {
                    when {
                        lastOpenedVersionCode < 0 -> {
                            showWelcomeDialog = true
                            // 2.1.1 · Instalacion nueva: este telefono puede confirmar una invitacion del Aguinaldo.
                            com.cglabs.lifemusic.aguinaldo.Aguinaldo.marcarInstalacionNueva(this@MainActivity)
                        }
                        lastOpenedVersionCode < BuildConfig.VERSION_CODE -> {
                            if (com.cglabs.lifemusic.ui.screens.recorrido.Recorrido.hayPara(BuildConfig.VERSION_CODE, lastOpenedVersionCode)) abrirRecorrido = true
                            else if (Boletines.para(BuildConfig.VERSION_CODE) != null) mostrarBoletin = true
                            else if (lastOpenedVersionCode >= com.cglabs.lifemusic.ui.screens.recorrido.Recorrido.DESDE) mostrarLoNuevo = true
                            else setLastOpenedVersionCode(BuildConfig.VERSION_CODE)
                        }
                    }
                }

                // El recorrido anota la version cuando termina o se salta. Se espera a que el
                // NavHost tenga su grafo para navegar.
                LaunchedEffect(abrirRecorrido) {
                    if (abrirRecorrido) {
                        navController.currentBackStackEntryFlow.first()
                        navController.navigate("recorrido") { launchSingleTop = true }
                        abrirRecorrido = false
                    }
                }

                // Reto de la semana: al abrir, si participa, manda sus minutos. Sin
                // registro esta llamada no hace nada, ni toca la red.
                LaunchedEffect(Unit) {
                    com.cglabs.lifemusic.concurso.ConcursoRepository.sincronizar(this@MainActivity, database)
                    // 2.1.1 · El Aguinaldo: al abrir, manda los minutos (si esta inscrito o fue invitado).
                    com.cglabs.lifemusic.aguinaldo.Aguinaldo.sincronizar(this@MainActivity, database, forzar = true)
                }

                // 1.3.1: «¿Te gusta Life Music?». Nunca al abrir ni en la misma sesion
                // que otra ventana (bienvenida, boletin, actualizacion); la regla de
                // cuando preguntar esta en Calificacion.debePreguntar.
                var mostrarCalificacion by remember { mutableStateOf(false) }
                var otraVentanaEnSesion by remember { mutableStateOf(false) }
                LaunchedEffect(showWelcomeDialog, mostrarBoletin, showUpdateDialog) {
                    if (showWelcomeDialog || mostrarBoletin || mostrarLoNuevo || showUpdateDialog) otraVentanaEnSesion = true
                }
                LaunchedEffect(Unit) {
                    delay(45_000)
                    if (otraVentanaEnSesion) return@LaunchedEffect
                    val canciones = runCatching { database.eventCount().first() }.getOrDefault(0)
                    if (com.cglabs.lifemusic.comunidad.Calificacion.debePreguntar(this@MainActivity, canciones, BuildConfig.VERSION_CODE)) {
                        com.cglabs.lifemusic.comunidad.Calificacion.marcarPreguntada(this@MainActivity, BuildConfig.VERSION_CODE)
                        mostrarCalificacion = true
                    }
                }

                LaunchedEffect(Unit) {
                    if (pendingIntent != null) {
                        handleDeepLinkIntent(pendingIntent!!, navController)
                        handleRecognitionIntent(pendingIntent!!, navController)
                        handleAssistantSearchIntent(pendingIntent!!, navController)
                        handleRutaIntent(pendingIntent!!, navController)
                        pendingIntent = null
                    } else if (intent != null && (intent.action == Intent.ACTION_VIEW || intent.action == Intent.ACTION_SEND)) {
                        handleDeepLinkIntent(intent, navController)
                    } else if (intent != null && intent.action == ACTION_RECOGNITION) {
                        handleRecognitionIntent(intent, navController)
                    } else if (intent != null && intent.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
                        handleAssistantSearchIntent(intent, navController)
                    } else if (rutaAlArrancar != null) {
                        val ruta = rutaAlArrancar!!
                        rutaAlArrancar = null
                        navController.navigate(ruta) { launchSingleTop = true }
                    } else if (avisoAlArrancar != null) {
                        val enlace = avisoAlArrancar!!
                        avisoAlArrancar = null
                        abrirEnlaceDeAviso(enlace, navController)
                    }
                }

                DisposableEffect(Unit) {
                    val listener = Consumer<Intent> { intent ->
                        if (intent.action == Intent.ACTION_VIEW || intent.action == Intent.ACTION_SEND) {
                            handleDeepLinkIntent(intent, navController)
                        } else if (intent.action == ACTION_RECOGNITION) {
                            handleRecognitionIntent(intent, navController)
                        } else if (intent.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
                            handleAssistantSearchIntent(intent, navController)
                        } else if (rutaDeAccion(intent.action) != null) {
                            handleRutaIntent(intent, navController)
                        }
                    }

                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }

                val currentTitle = when (navBackStackEntry?.destination?.route) {
                    Screens.Home.route -> stringResource(R.string.app_name)
                    Screens.Search.route -> stringResource(R.string.search)
                    Screens.Library.route -> stringResource(R.string.filter_library)
                    Screens.ListenTogether.route -> stringResource(R.string.together)
                    else -> ""
                }



                val pauseListenHistory by rememberPreference(PauseListenHistoryKey, defaultValue = false)
                val eventCount by database.eventCount().collectAsState(initial = 0)
                val showHistoryButton = remember(pauseListenHistory, eventCount) {
                    !(pauseListenHistory && eventCount == 0)
                }

                val (liquidGlassGlobalEnabled) = rememberPreference(LiquidGlassGlobalEnabledKey, defaultValue = false)
                val (liquidGlassVibrancy) = rememberPreference(LiquidGlassVibrancyKey, defaultValue = 1f)
                val (liquidGlassBlurRadius) = rememberPreference(LiquidGlassBlurRadiusKey, defaultValue = 8f)
                val (liquidGlassLensHeight) = rememberPreference(LiquidGlassLensHeightKey, defaultValue = 0.5f)
                val (liquidGlassLensAmount) = rememberPreference(LiquidGlassLensAmountKey, defaultValue = 0.5f)
                val (liquidGlassChromaticAberration) = rememberPreference(LiquidGlassChromaticAberrationKey, defaultValue = true)
                val (liquidGlassDepthEffect) = rememberPreference(LiquidGlassDepthEffectKey, defaultValue = true)
                val (liquidGlassSurfaceTintColorInt) = rememberPreference(LiquidGlassSurfaceTintColorKey, defaultValue = 0)
                val (liquidGlassSurfaceOpacity) = rememberPreference(LiquidGlassSurfaceOpacityKey, defaultValue = 0.4f)
                val (liquidGlassTextColorInt) = rememberPreference(LiquidGlassTextColorKey, defaultValue = 0)
                val (liquidGlassPlayerEnabled) = rememberPreference(LiquidGlassPlayerEnabledKey, defaultValue = true)
                val (liquidGlassMiniPlayerEnabled) = rememberPreference(LiquidGlassMiniPlayerEnabledKey, defaultValue = true)
                val (liquidGlassNavBarEnabled) = rememberPreference(LiquidGlassNavBarEnabledKey, defaultValue = true)
                val glassEffectConfig = remember(
                    liquidGlassGlobalEnabled, useFloatingNavBar, liquidGlassVibrancy, liquidGlassBlurRadius,
                    liquidGlassLensHeight, liquidGlassLensAmount, liquidGlassChromaticAberration,
                    liquidGlassDepthEffect, liquidGlassSurfaceTintColorInt,
                    liquidGlassSurfaceOpacity, liquidGlassTextColorInt, liquidGlassPlayerEnabled,
                    liquidGlassMiniPlayerEnabled, liquidGlassNavBarEnabled,
                ) {
                    GlassEffectConfig(
                        globalEnabled = liquidGlassGlobalEnabled && useFloatingNavBar,
                        vibrancy = liquidGlassVibrancy,
                        blurRadius = liquidGlassBlurRadius,
                        lensHeight = liquidGlassLensHeight,
                        lensAmount = liquidGlassLensAmount,
                        chromaticAberration = liquidGlassChromaticAberration,
                        depthEffect = liquidGlassDepthEffect,
                        surfaceTintColor = if (liquidGlassSurfaceTintColorInt == 0) Color.Unspecified else Color(liquidGlassSurfaceTintColorInt),
                        surfaceOpacity = liquidGlassSurfaceOpacity,
                        textColor = if (liquidGlassTextColorInt == 0) Color.Unspecified else Color(liquidGlassTextColorInt),
                        playerEnabled = liquidGlassPlayerEnabled,
                        miniPlayerEnabled = liquidGlassMiniPlayerEnabled,
                        navBarEnabled = liquidGlassNavBarEnabled,
                    )
                }
                
                val baseBg = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer
                val appBackdrop = rememberLayerBackdrop {
                    drawRect(baseBg)
                    drawContent()
                }

                val ringtoneViewModel: RingtoneViewModel = viewModel()
                val ringtoneUiState by ringtoneViewModel.uiState.collectAsState()

                CompositionLocalProvider(
                    LocalRingtoneViewModel provides ringtoneViewModel,
                    LocalDatabase provides database,
                    LocalContentColor provides if (pureBlack) Color.White else contentColorFor(MaterialTheme.colorScheme.surface),
                    LocalPlayerConnection provides playerConnection,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalEstadoBarraDeArriba provides topAppBarScrollBehavior.state,
                    LocalDownloadUtil provides downloadUtil,
                    LocalShimmerTheme provides getShimmerTheme(),
                    LocalSyncUtils provides syncUtils,
                    LocalListenTogetherManager provides listenTogetherManager,
                    LocalGlassEffectConfig provides glassEffectConfig,
                    LocalAppBackdrop provides appBackdrop,
                ) {
                    // El dialogo del QR de Life Music TV, si la app se abrio por el (foss).
                    com.cglabs.lifemusic.ui.component.EnlaceTvDesdeQr()

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            AnimatedVisibility(
                                visible = shouldShowTopBar,
                                enter = fadeIn(animationSpec = tween(durationMillis = 300)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 200))
                            ) {
                                // 2.0 · Aurora: en el Inicio la barra no tiene fondo propio. Deja
                                // ver el degradado y, al bajar, se vuelve vidrio (VidrioDeBarra).
                                val auroraActiva by rememberPreference(com.cglabs.lifemusic.constants.AuroraActivaKey, defaultValue = true)
                                val estudioActivo by rememberPreference(com.cglabs.lifemusic.constants.EstudioActivoKey, defaultValue = true)
                                val bandasActiva by rememberPreference(com.cglabs.lifemusic.constants.BandasActivaKey, defaultValue = true)
                                val enInicio = auroraActiva && navBackStackEntry?.destination?.route == Screens.Home.route
                                val recogido = if (enInicio) com.cglabs.lifemusic.ui.component.Aurora.fraccion else 1f
                                Box {
                                    if (enInicio) {
                                        com.cglabs.lifemusic.ui.component.VidrioDeBarra(
                                            fraccion = recogido,
                                            oscuro = useDarkTheme,
                                            negroPuro = pureBlack,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                    }
                                    TopAppBar(
                                        title = {
                                            if (enInicio) {
                                                // El saludo se encoge en su sitio: 33 sp arriba, 20 sp en la barra.
                                                com.cglabs.lifemusic.ui.component.TituloDeInicio(recogido)
                                            } else {
                                                BrandTitle(
                                                    text = currentTitle,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 24.sp
                                                    ),
                                                )
                                            }
                                        },
                                        actions = {
                                            // 2.0 · Nova: la estrella pequeña abre su cabina. Solo con Nova
                                            // prendida en Ajustes; nada mas suyo en la barra.
                                            val novaEnBarra by rememberPreference(com.cglabs.lifemusic.constants.NovaActivaKey, defaultValue = false)
                                            if (novaEnBarra) com.cglabs.lifemusic.ui.component.NovaBotonEstrella()
                                            // 2.1.1 · El Aguinaldo: el bombillo abre el concurso navideño mientras dura, y desde 3 días
                                            // antes con la cuenta regresiva (CG, 30-11). Se le pregunta al servidor al ver Inicio.
                                            val bombilloAguinaldo by com.cglabs.lifemusic.aguinaldo.Aguinaldo.bombilloVisible.collectAsState()
                                            LaunchedEffect(Unit) { com.cglabs.lifemusic.aguinaldo.Aguinaldo.alVerInicio() }
                                            if (bombilloAguinaldo) {
                                                IconButton(onClick = { navController.navigate("aguinaldo") }) {
                                                    Icon(painterResource(R.drawable.lightbulb), contentDescription = "El Aguinaldo de Life Music", tint = androidx.compose.ui.graphics.Color(0xFFFFB547))
                                                }
                                            }
                                          // 2.3.0 · El aro de tu pulso del año (tanda 2, A): todo diciembre, con al
                                          // menos una hora escuchada. Se dibuja cada vez que se abre la app (CG, 14-12).
                                          val anioPulso = remember { java.time.LocalDate.now().year }
                                          val milisDelAnio by remember(anioPulso) {
                                              val (desde, hasta) = com.cglabs.lifemusic.contenido.PulsoDelAnio.rango(anioPulso)
                                              database.tiempoEscuchadoEntre(desde, hasta)
                                          }.collectAsState(initial = 0L)
                                          val pulsoListo = com.cglabs.lifemusic.contenido.PulsoDelAnio.aroListo(
                                              java.time.LocalDate.now(), milisDelAnio,
                                          )
                                          val descripcionCuenta = com.cglabs.lifemusic.ui.component.descripcionDeLaCuenta(pulsoListo, anioPulso)
                                          // 2.3.0 · Un solo menú de la cuenta (tanda 2, A). Ajustes va directo; la hoja
                                          // vieja en inglés ya no sale. 15-12: también sin la barra Aurora.
                                          val (cookieCuenta) = rememberPreference(com.cglabs.lifemusic.constants.InnerTubeCookieKey, "")
                                          val conSesion = remember(cookieCuenta) {
                                              cookieCuenta.isNotEmpty() && "SAPISID" in com.music.innertube.utils.parseCookieString(cookieCuenta)
                                          }
                                          val nombreCuenta by homeViewModel.accountName.collectAsState()
                                          val abrirEnlace = androidx.compose.ui.platform.LocalUriHandler.current
                                          val menuDeLaCuenta: @Composable (Boolean, () -> Unit) -> Unit = { abierto, alCerrar ->
                                              com.cglabs.lifemusic.ui.component.MenuDeLaCuenta(
                                                  abierto = abierto,
                                                  alCerrar = alCerrar,
                                                  conSesion = conSesion,
                                                  nombreCuenta = nombreCuenta,
                                                  fotoCuenta = accountImageUrl,
                                                  version = BuildConfig.VERSION_NAME,
                                                  mostrarHistorial = showHistoryButton,
                                                  mostrarJuntos = listenTogetherInTopBar,
                                                  mostrarEstudio = estudioActivo,
                                                  mostrarBandas = bandasActiva,
                                                  alCuenta = { navController.navigate(if (conSesion) "settings/account" else "login") },
                                                  alHistorial = { navController.navigate("history") },
                                                  alEstadisticas = { navController.navigate("stats") },
                                                  alJuntos = { navController.navigate("listen_together_from_topbar") },
                                                  alEstudio = { navController.navigate("estudio") },
                                                  alBandas = { navController.navigate("bandas") },
                                                  alTraduccion = { navController.navigate("settings/ai") },
                                                  alAjustes = { navController.navigate("settings") },
                                                  alPrivacidad = { abrirEnlace.openUri(com.cglabs.lifemusic.constants.Repo.PRIVACY_POLICY) },
                                                  alTerminos = { abrirEnlace.openUri(com.cglabs.lifemusic.constants.Repo.LEGAL_NOTICE) },
                                                  tarjetaDelPulso = if (pulsoListo) {
                                                      {
                                                          com.cglabs.lifemusic.ui.component.TarjetaDelPulso(
                                                              anio = anioPulso,
                                                              alVer = {
                                                                  alCerrar()
                                                                  // 2c-1 (14-12): la pantalla del pulso del año.
                                                                  navController.navigate("pulso")
                                                              },
                                                              alAhoraNo = alCerrar,
                                                          )
                                                      }
                                                  } else null,
                                              )
                                          }
                                          if (!auroraActiva) {
                                                // 1.3.1: la copa del prerregistro del nuevo concurso, desde
                                                // que el servidor lo abre. Se refresca cada vez que se ve Inicio.
                                                val estadoPrerregistro by com.cglabs.lifemusic.comunidad.Prerregistro.estado.collectAsState()
                                                LaunchedEffect(Unit) { com.cglabs.lifemusic.comunidad.Prerregistro.actualizar() }
                                                if (com.cglabs.lifemusic.comunidad.Prerregistro.copaVisible(estadoPrerregistro)) {
                                                    com.cglabs.lifemusic.comunidad.CopaPrerregistro(
                                                        abierto = estadoPrerregistro?.abierto == true,
                                                        onClick = { navController.navigate("prerregistro") },
                                                    )
                                                }
                                                // Transmitir: solo aparece cuando hay un aparato en la red
                                                // (o ya se transmite). El resto del tiempo, la barra respira.
                                                com.cglabs.lifemusic.ui.component.CastEnBarra()
                                                // Historial y Estadisticas en un solo boton con menu: dos
                                                // iconos por lo mismo («tu actividad») estorbaban.
                                                var menuActividad by remember { mutableStateOf(false) }
                                                Box {
                                                    IconButton(onClick = {
                                                        if (showHistoryButton) menuActividad = true else navController.navigate("stats")
                                                    }) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.stats),
                                                            contentDescription = stringResource(R.string.actividad)
                                                        )
                                                    }
                                                    DropdownMenu(expanded = menuActividad, onDismissRequest = { menuActividad = false }) {
                                                        DropdownMenuItem(
                                                            text = { Text(stringResource(R.string.history)) },
                                                            leadingIcon = { Icon(painterResource(R.drawable.music_history), contentDescription = null) },
                                                            onClick = { menuActividad = false; navController.navigate("history") },
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text(stringResource(R.string.stats)) },
                                                            leadingIcon = { Icon(painterResource(R.drawable.stats), contentDescription = null) },
                                                            onClick = { menuActividad = false; navController.navigate("stats") },
                                                        )
                                                    }
                                                }
                                                if (listenTogetherInTopBar) {
                                                    IconButton(onClick = { navController.navigate("listen_together_from_topbar") }) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.group_outlined),
                                                            contentDescription = stringResource(R.string.together)
                                                        )
                                                    }
                                                }
                                                var menuCuentaSinAurora by remember { mutableStateOf(false) }
                                                Box {
                                                    IconButton(onClick = { menuCuentaSinAurora = true }) {
                                                        if (accountImageUrl != null) {
                                                            AsyncImage(
                                                                model = accountImageUrl,
                                                                contentDescription = descripcionCuenta,
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .clip(CircleShape)
                                                            )
                                                        } else {
                                                            Icon(
                                                                painter = painterResource(R.drawable.settings),
                                                                contentDescription = descripcionCuenta,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                    }
                                                    menuDeLaCuenta(menuCuentaSinAurora) { menuCuentaSinAurora = false }
                                                }
                                          } else {
                                            // Transmitir: solo aparece cuando hay un aparato en la red
                                            // (o ya se transmite). El resto del tiempo, la barra respira.
                                            com.cglabs.lifemusic.ui.component.CastEnBarra()
                                            // 2.0: la foto abre el menú con Tu actividad, Escuchar juntos y
                                            // Ajustes. Buscar queda solo abajo y la copa del concurso salió
                                            // (el concurso está en pausa).
                                            var menuFoto by remember { mutableStateOf(false) }
                                            // 14-12 · CG: el saludo de entrada se comía el dibujo. El aro espera a
                                            // que el saludo se cierre y entonces se dibuja frente a la persona.
                                            val saludoEnPantalla = mostrarSaludo && !esPrimerArranque
                                            val avanceAro = com.cglabs.lifemusic.ui.component.rememberAvanceDelAro(
                                                pulsoListo && !saludoEnPantalla,
                                            )
                                            Box {
                                                IconButton(onClick = { menuFoto = true }) {
                                                    val aro = when {
                                                        menuFoto -> MaterialTheme.colorScheme.onSurface
                                                        useDarkTheme -> Color.White.copy(alpha = 0.55f)
                                                        else -> Color.White.copy(alpha = 0.9f)
                                                    }
                                                    val conAro = Modifier.aroDelPulso(avanceAro, aro, MaterialTheme.colorScheme.primary)
                                                    if (accountImageUrl != null) {
                                                        AsyncImage(
                                                            model = accountImageUrl,
                                                            contentDescription = descripcionCuenta,
                                                            modifier = Modifier
                                                                .size(32.dp)
                                                                .then(conAro)
                                                                .padding(2.dp)
                                                                .clip(CircleShape)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(32.dp)
                                                                .then(conAro)
                                                                .padding(2.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.person),
                                                                contentDescription = descripcionCuenta,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                menuDeLaCuenta(menuFoto) { menuFoto = false }
                                            }
                                          }
                                        },
                                        scrollBehavior = topAppBarScrollBehavior,
                                        colors = TopAppBarDefaults.topAppBarColors(
                                            containerColor = if (enInicio) Color.Transparent else if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer,
                                            scrolledContainerColor = if (enInicio) Color.Transparent else if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer,
                                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                                            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
                                        modifier = Modifier
                                            .windowInsetsPadding(
                                            if (showRail) {
                                                WindowInsets(left = NavigationBarHeight)
                                                    .add(cutoutInsets.only(WindowInsetsSides.Start))
                                            } else {
                                                cutoutInsets.only(WindowInsetsSides.Start + WindowInsetsSides.End)
                                            }
                                        )
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            val onNavItemClick: (Screens, Boolean) -> Unit = remember(navController, coroutineScope, topAppBarScrollBehavior, playerBottomSheetState) {
                                { screen: Screens, isSelected: Boolean ->
                                    if (playerBottomSheetState.isExpanded) {
                                        playerBottomSheetState.collapseSoft()
                                    }

                                    if (isSelected) {
                                        navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                        coroutineScope.launch {
                                            topAppBarScrollBehavior.state.resetHeightOffset()
                                        }
                                    } else {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            }

                            if (!showRail && currentRoute != "update" && currentRoute != "listen_together/chat" && currentRoute != "ambient_mode" && currentRoute != "karaoke" && currentRoute != "uptime" && currentRoute != "recorrido" && currentRoute?.startsWith("settings") != true) {
                                Box {
                                    BottomSheetPlayer(
                                        state = playerBottomSheetState,
                                        navController = navController,
                                        pureBlack = pureBlack
                                    )

                                    val navSlideDistance = bottomInset + FloatingToolbarBottomPadding + NavigationBarHeight

                                    val navOffsetY = if (navigationBarHeight == 0.dp) {
                                        navSlideDistance
                                    } else {
                                        val slideOffset =
                                            navSlideDistance * playerBottomSheetState.progress.coerceIn(0f, 1f)
                                        val hideOffset =
                                            navSlideDistance * (1 - navigationBarHeight.coerceAtMost(NavigationBarHeight) / NavigationBarHeight)
                                        slideOffset + hideOffset
                                    }

                                    if (useFloatingNavBar) {
                                        AppFloatingNavBar(
                                            navigationItems = navigationItems,
                                            currentRoute = currentRoute,
                                            onItemClick = onNavItemClick,
                                            scrollConnection = floatingNavBarScrollConnection,
                                            pureBlack = pureBlack,
                                            showPlayerAccessory = hasDockedPlayerAccessory,
                                            onAccessoryClick = { playerBottomSheetState.expandSoft() },
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 16.dp)
                                                .padding(bottom = bottomInset + 8.dp)
                                                .graphicsLayer {
                                                    val hiddenOffset =
                                                        size.height + (bottomInset + 8.dp).toPx()
                                                    val navBarHeightPx = navigationBarHeight.toPx()
                                                    translationY = if (navBarHeightPx == 0f) {
                                                        hiddenOffset
                                                    } else {
                                                        val progress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                                        val slideOffset = hiddenOffset * progress
                                                        val hideOffset = hiddenOffset * (1 - navBarHeightPx / NavigationBarHeight.toPx())
                                                        slideOffset + hideOffset
                                                    }
                                                }
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .height(navSlideDistance)
                                                .offset(y = navOffsetY),
                                        ) {
                                            FloatingNavigationToolbar(
                                                items = navigationItems,
                                                pureBlack = pureBlack,
                                                onShuffleClick = onShuffleClick,
                                                shuffleIconRes = R.drawable.shuffle,
                                                shuffleContentDescription = stringResource(R.string.shuffle),
                                                onMusicRecognitionClick = onMusicRecognitionClick,
                                                musicRecognitionContentDescription = stringResource(R.string.recognition),
                                                onAiHubClick = { 
                                                    navController.navigate("settings/ai") {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                aiHubIconRes = R.drawable.sparks,
                                                aiHubContentDescription = stringResource(R.string.ai_lyrics_translation),
                                                isSelected = { screen ->
                                                    currentRoute == screen.route || currentRoute?.startsWith("${screen.route}/") == true
                                                },
                                                onItemClick = onNavItemClick,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(
                                                        start = FloatingToolbarHorizontalPadding,
                                                        end = FloatingToolbarHorizontalPadding,
                                                        bottom = bottomInset + FloatingToolbarBottomPadding,
                                                    )
                                                    .height(NavigationBarHeight)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .align(Alignment.BottomCenter)
                                                .height(bottomInsetDp)
                                                
                                                .graphicsLayer {
                                                    val progress = playerBottomSheetState.progress
                                                    alpha = if (progress > 0f || (useNewMiniPlayerDesign && !shouldShowNavigationBar)) 0f else 1f
                                                }
                                                .background(baseBg)
                                        )
                                    }
                                }
                            } else {
                                if (currentRoute != "update" && currentRoute != "listen_together/chat" && currentRoute != "ambient_mode" && currentRoute != "karaoke" && currentRoute != "uptime" && currentRoute != "recorrido" && currentRoute?.startsWith("settings") != true) {
                                    BottomSheetPlayer(
                                        state = playerBottomSheetState,
                                        navController = navController,
                                        pureBlack = pureBlack
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .height(bottomInsetDp)
                                        
                                        .graphicsLayer {
                                            val progress = playerBottomSheetState.progress
                                            alpha = if (progress > 0f || (useNewMiniPlayerDesign && !shouldShowNavigationBar)) 0f else 1f
                                        }
                                        .background(baseBg)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                            .then(
                                if (useFloatingNavBar) {
                                    Modifier.nestedScroll(floatingNavBarScrollConnection)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            val onRailItemClick: (Screens, Boolean) -> Unit = remember(navController, coroutineScope, topAppBarScrollBehavior, playerBottomSheetState) {
                                { screen: Screens, isSelected: Boolean ->
                                    if (playerBottomSheetState.isExpanded) {
                                        playerBottomSheetState.collapseSoft()
                                    }

                                    if (isSelected) {
                                        navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                        coroutineScope.launch {
                                            topAppBarScrollBehavior.state.resetHeightOffset()
                                        }
                                    } else {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            }

                            val onRailSearchLongClick: () -> Unit = remember(navController) {
                                {
                                    navController.navigate("recognition") {
                                        launchSingleTop = true
                                    }
                                }
                            }

                            if (showRail && currentRoute != "update") {
                                AppNavigationRail(
                                    navigationItems = navigationItems,
                                    currentRoute = currentRoute,
                                    onItemClick = onRailItemClick,
                                    pureBlack = pureBlack,
                                    onSearchLongClick = onRailSearchLongClick
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                
                                NavHost(
                                    navController = navController,
                                    startDestination = when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                        NavigationTab.HOME -> Screens.Home
                                        NavigationTab.LIBRARY -> Screens.Library
                                        else -> Screens.Home
                                    }.route,
                                    
                                    enterTransition = {
                                        val currentRouteIndex = navigationItems.indexOfFirst {
                                            it.route == targetState.destination.route
                                        }
                                        val previousRouteIndex = navigationItems.indexOfFirst {
                                            it.route == initialState.destination.route
                                        }

                                        if (currentRouteIndex == -1 || currentRouteIndex > previousRouteIndex)
                                            slideInHorizontally { it / 8 } + fadeIn(tween(200))
                                        else
                                            slideInHorizontally { -it / 8 } + fadeIn(tween(200))
                                    },
                                    
                                    exitTransition = {
                                        val currentRouteIndex = navigationItems.indexOfFirst {
                                            it.route == initialState.destination.route
                                        }
                                        val targetRouteIndex = navigationItems.indexOfFirst {
                                            it.route == targetState.destination.route
                                        }

                                        if (targetRouteIndex == -1 || targetRouteIndex > currentRouteIndex)
                                            slideOutHorizontally { -it / 8 } + fadeOut(tween(200))
                                        else
                                            slideOutHorizontally { it / 8 } + fadeOut(tween(200))
                                    },
                                    
                                    popEnterTransition = {
                                        val currentRouteIndex = navigationItems.indexOfFirst {
                                            it.route == targetState.destination.route
                                        }
                                        val previousRouteIndex = navigationItems.indexOfFirst {
                                            it.route == initialState.destination.route
                                        }

                                        if (previousRouteIndex != -1 && previousRouteIndex < currentRouteIndex)
                                            slideInHorizontally { it / 8 } + fadeIn(tween(200))
                                        else
                                            slideInHorizontally { -it / 8 } + fadeIn(tween(200))
                                    },
                                    
                                    popExitTransition = {
                                        val currentRouteIndex = navigationItems.indexOfFirst {
                                            it.route == initialState.destination.route
                                        }
                                        val targetRouteIndex = navigationItems.indexOfFirst {
                                            it.route == targetState.destination.route
                                        }

                                        if (currentRouteIndex != -1 && currentRouteIndex < targetRouteIndex)
                                            slideOutHorizontally { -it / 8 } + fadeOut(tween(200))
                                        else
                                            slideOutHorizontally { it / 8 } + fadeOut(tween(200))
                                    },
                                    modifier = Modifier
                                        // Con «Gota» abierto del todo, lo de atras no se ve: que no se pinte debajo.
                                        .graphicsLayer { alpha = if (reproductorGota && playerBottomSheetState.isExpanded) 0f else 1f }
                                        .layerBackdrop(appBackdrop)
                                        .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                                ) {
                                    navigationBuilder(
                                        navController = navController,
                                        scrollBehavior = topAppBarScrollBehavior,
                                        activity = this@MainActivity,
                                        snackbarHostState = snackbarHostState
                                    )
                                }
                            }
                        }
                    }

                    BottomSheetMenu(
                        state = LocalMenuState.current,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    BottomSheetPage(
                        state = LocalBottomSheetPageState.current,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    // 2.0 · La cabina de Nova: se despliega sobre todo al tocar su estrella.
                    com.cglabs.lifemusic.ui.component.NovaCabinaHost()



                    sharedSong?.let { song ->
                        playerConnection?.let {
                            Dialog(
                                onDismissRequest = { sharedSong = null },
                                properties = DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                Surface(
                                    modifier = Modifier.padding(24.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = AlertDialogDefaults.containerColor,
                                    tonalElevation = AlertDialogDefaults.TonalElevation,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        YouTubeSongMenu(
                                            song = song,
                                            navController = navController,
                                            onDismiss = { sharedSong = null },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    RingtoneTrimmerDialog(
                        isVisible = ringtoneUiState.showTrimmer,
                        songId = ringtoneUiState.targetSongId,
                        songTitle = ringtoneUiState.targetSongTitle,
                        duration = ringtoneUiState.targetSongDuration,
                        onDismiss = { ringtoneViewModel.hideTrimmer() },
                        onResolveStreamUrl = { ringtoneViewModel.getStreamUrl(this@MainActivity, it) },
                        onConfirm = { start, end -> ringtoneViewModel.setAsRingtone(this@MainActivity, start, end) }
                    )

                    if (ringtoneUiState.showProgress) {
                        RingtoneProgressDialog(
                            isVisible = ringtoneUiState.showProgress,
                            progress = ringtoneUiState.progress,
                            statusMessage = ringtoneUiState.statusMessage,
                            isComplete = ringtoneUiState.isComplete,
                            isSuccess = ringtoneUiState.isSuccess,
                            onDismiss = { ringtoneViewModel.dismissProgress() },
                            onOpenSettings = { ringtoneViewModel.openRingtoneSettings(this@MainActivity) }
                        )
                    }

                    if (showWelcomeDialog) {
                        WelcomeDialog(
                            onDismissRequest = {
                                showWelcomeDialog = false
                                // Instalacion nueva de la 2.0: despues de la bienvenida, el recorrido.
                                if (com.cglabs.lifemusic.ui.screens.recorrido.Recorrido.hayPara(BuildConfig.VERSION_CODE)) {
                                    abrirRecorrido = true
                                    // 15-12 · 0 = bienvenida vista y recorrido a medias. Si la app se cierra ahí (al
                                    // cambiar el ícono, por ejemplo), vuelve al recorrido y no a la bienvenida.
                                    setLastOpenedVersionCode(0)
                                } else setLastOpenedVersionCode(BuildConfig.VERSION_CODE)
                            }
                        )
                    }

                    if (mostrarLoNuevo) {
                        com.cglabs.lifemusic.appcore.updater.HojaDeLoNuevo(
                            version = BuildConfig.VERSION_NAME.substringBefore("-"),
                            alCerrar = {
                                mostrarLoNuevo = false
                                setLastOpenedVersionCode(BuildConfig.VERSION_CODE)
                            },
                            alVerHistorial = {
                                mostrarLoNuevo = false
                                setLastOpenedVersionCode(BuildConfig.VERSION_CODE)
                                navController.navigate("settings/changelog")
                            },
                        )
                    }

                    // 2.1.1 · El Aguinaldo: «¿Te invitó alguien?» en una instalación nueva, después de la bienvenida.
                    if (!showWelcomeDialog && !abrirRecorrido && !mostrarLoNuevo) {
                        com.cglabs.lifemusic.aguinaldo.InvitacionAguinaldo()
                    }

                    if (mostrarBoletin) {
                        Boletines.para(BuildConfig.VERSION_CODE)?.let { boletin ->
                            BoletinDeVersionDialog(
                                boletin = boletin,
                                onCerrar = {
                                    mostrarBoletin = false
                                    setLastOpenedVersionCode(BuildConfig.VERSION_CODE)
                                },
                                onAbrirAjustes = { ruta ->
                                    mostrarBoletin = false
                                    setLastOpenedVersionCode(BuildConfig.VERSION_CODE)
                                    navController.navigate(ruta)
                                },
                            )
                        }
                    }

                    // 2.2.0 · El permiso de datos (fallas, estadisticas, nombre): una vez, cuando ya pasaron la bienvenida,
                    // el recorrido y las novedades de esta version, y sin otra hoja ni el saludo encima.
                    if (!BuildConfig.ES_CARRO && lastOpenedVersionCode == BuildConfig.VERSION_CODE && !mostrarSaludo && !mostrarCalificacion) {
                        com.cglabs.lifemusic.comunidad.PermisoDatosSiFalta()
                    }

                    if (mostrarCalificacion) {
                        val alcance = rememberCoroutineScope()
                        com.cglabs.lifemusic.comunidad.HojaDeCalificacion(onCerrar = { ahoraNo ->
                            mostrarCalificacion = false
                            if (ahoraNo) alcance.launch { com.cglabs.lifemusic.comunidad.Calificacion.ahoraNo(this@MainActivity) }
                        })
                    }

                    // Ultimo hijo del BoxWithConstraints raiz: queda encima de todo.
                    if (mostrarSaludo && !esPrimerArranque) {
                        SaludoDeEntrada(onTerminado = { mostrarSaludo = false })
                    }

                    // Hoja del clip (video corto para historias); se abre desde ClipLanzador.
                    com.cglabs.lifemusic.clip.ClipSheet()
                    // Cuenta atras y REC de la grabacion del modo ambiente (otra ventana).
                    com.cglabs.lifemusic.clip.GrabacionOverlay()
                    // Guia interactiva de novedades (una vez por pantalla con algo nuevo).
                    com.cglabs.lifemusic.ui.guia.GuiaOverlay()
                    // Corazones flotantes del corazon del reproductor (pulsacion larga).
                    com.cglabs.lifemusic.ui.component.CorazonesFlotantesOverlay()

                }
            }
        }
    }

    private fun handleDeepLinkIntent(intent: Intent, navController: NavHostController) {
        var uri = intent.data
        if (uri == null) {
            val extraText = intent.extras?.getString(Intent.EXTRA_TEXT)
            if (extraText != null) {
                val urlRegex = "(https?://[^\\s]+)".toRegex()
                val match = urlRegex.find(extraText)
                if (match != null) {
                    uri = match.value.toUri()
                }
            }
        }
        if (uri == null) return

        // 1.3.1: el QR de Life Music TV abre la app con el codigo del TV.
        com.cglabs.lifemusic.cast.EnlaceTvPendiente.desdeUri(uri)?.let { codigo ->
            intent.data = null
            com.cglabs.lifemusic.cast.EnlaceTvPendiente.codigo.value = codigo
            return
        }

        // 2.1.1 · El link del Aguinaldo (lifemusic.app/i/CODIGO): guarda el codigo para la invitacion y abre el concurso.
        com.cglabs.lifemusic.aguinaldo.Aguinaldo.codigoDeEnlace(uri)?.let { codigo ->
            intent.data = null
            com.cglabs.lifemusic.aguinaldo.Aguinaldo.codigoPendiente.value = codigo
            navController.navigate("aguinaldo")
            return
        }

        // 2.0: el QR de una banda (lifemusic.app/banda/CODIGO) abre «Entrar a una banda» con el codigo.
        com.cglabs.lifemusic.bandas.Bandas.codigoDeEnlace(uri)?.let { codigo ->
            intent.data = null
            navController.navigate("bandas/entrar?codigo=$codigo")
            return
        }

        intent.data = null
        intent.removeExtra(Intent.EXTRA_TEXT)
        val coroutineScope = lifecycle.coroutineScope

        val listenCode = uri.getQueryParameter("code")
            ?: uri.getQueryParameter("room")
            ?: uri.pathSegments.getOrNull(1)
        val isListenLink = uri.pathSegments.firstOrNull() == "listen" || uri.host?.equals("listen", ignoreCase = true) == true
        if (!listenCode.isNullOrBlank() && isListenLink) {
            val username = dataStore.get(ListenTogetherUsernameKey, "").ifBlank { "Guest" }
            listenTogetherManager.joinRoom(listenCode, username)
            return
        }

        when (val path = uri.pathSegments.firstOrNull()) {
            "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                if (playlistId.startsWith("OLAK5uy_")) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube.albumSongs(playlistId).onSuccess { songs ->
                            songs.firstOrNull()?.album?.id?.let { browseId ->
                                withContext(Dispatchers.Main) {
                                    navController.navigate("album/$browseId")
                                }
                            }
                        }.onFailure { reportException(it) }
                    }
                } else {
                    navController.navigate("online_playlist/$playlistId")
                }
            }

            "browse" -> uri.lastPathSegment?.let { browseId ->
                navController.navigate("album/$browseId")
            }

            "channel", "c" -> uri.lastPathSegment?.let { artistId ->
                navController.navigate("artist/$artistId")
            }

            "search" -> {
                uri.getQueryParameter("q")?.let {
                    navController.navigate("search/${URLEncoder.encode(it, "UTF-8")}")
                }
            }

            else -> {
                val videoId = when {
                    path == "watch" -> uri.getQueryParameter("v")
                    uri.host == "youtu.be" || uri.host == "share.echomusic.fun" -> uri.pathSegments.firstOrNull()
                    else -> null
                }

                val playlistId = uri.getQueryParameter("list")

                if (videoId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube.queue(listOf(videoId), playlistId).onSuccess { queue ->
                            withContext(Dispatchers.Main) {
                                var attempts = 0
                                while (playerConnection == null && attempts < 20) {
                                    delay(100)
                                    attempts++
                                }
                                playerConnection?.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = queue.firstOrNull()?.id, playlistId = playlistId),
                                        queue.firstOrNull()?.toMediaMetadata()
                                    )
                                )
                            }
                        }.onFailure {
                            reportException(it)
                        }
                    }
                } else if (playlistId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube.queue(null, playlistId).onSuccess { queue ->
                            val firstItem = queue.firstOrNull()
                            withContext(Dispatchers.Main) {
                                var attempts = 0
                                while (playerConnection == null && attempts < 20) {
                                    delay(100)
                                    attempts++
                                }
                                playerConnection?.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = firstItem?.id, playlistId = playlistId),
                                        firstItem?.toMediaMetadata()
                                    )
                                )
                            }
                        }.onFailure {
                            reportException(it)
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            window.statusBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            window.navigationBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }
    private fun handleRecognitionIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (intent.action != ACTION_RECOGNITION) return
        val autoStart = intent.getBooleanExtra(EXTRA_AUTO_START_RECOGNITION, false)

        intent.removeExtra(EXTRA_AUTO_START_RECOGNITION)
        navController.navigate(if (autoStart) "recognition?autoStart=true" else "recognition") {
            launchSingleTop = true
        }
    }

    private fun handleRutaIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        // 2.2.0 · Aviso: solo por aqui (onNewIntent o el intent pendiente), no por el oyente de intents nuevos, que
        // tambien recibe cada intent; si no, un enlace web se abriria dos veces.
        if (intent.action == ACTION_AVISO) {
            intent.getStringExtra(EXTRA_ENLACE_AVISO)?.let { abrirEnlaceDeAviso(it, navController) }
            return
        }
        val ruta = rutaDeAccion(intent.action) ?: return
        navController.navigate(ruta) { launchSingleTop = true }
    }

    /**
     * El enlace de un aviso: una pantalla de la app o una pagina de lifemusic.app. Se vuelve a revisar, porque esta
     * actividad la puede abrir cualquier app con ACTION_AVISO: nada de llevar a otra web.
     */
    private fun abrirEnlaceDeAviso(enlace: String, navController: NavHostController) {
        val seguro = com.cglabs.lifemusic.comunidad.AvisosApp.enlaceSeguro(enlace) ?: return
        if (seguro.startsWith("https://")) {
            com.cglabs.lifemusic.comunidad.AvisosApp.abrirWeb(this, seguro)
            return
        }
        com.cglabs.lifemusic.comunidad.AvisosApp.rutaDePantalla(seguro, playerConnection?.isPlaying?.value == true)
            ?.let { navController.navigate(it) { launchSingleTop = true } }
    }

    private fun handleAssistantSearchIntent(
        intent: Intent,
        navController: NavHostController,
    ) {
        if (intent.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
            val query = intent.getStringExtra(android.app.SearchManager.QUERY) ?: return
            navController.navigate("search/${URLEncoder.encode(query, "UTF-8")}")
        }
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalRingtoneViewModel = compositionLocalOf<RingtoneViewModel> { error("No RingtoneViewModel provided") }

val LocalPlayerConnection = staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }

val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalListenTogetherManager = staticCompositionLocalOf<com.cglabs.lifemusic.listentogether.ListenTogetherManager?> { null }
val LocalIsPlayerExpanded = compositionLocalOf { false }

/**
 * 2.3.0 · El estado de la barra del título (cuánto se ha recogido al bajar). La Biblioteca lo usa para que sus
 * píldoras y el interruptor suban pegados a la barra y no quede un hueco cuando la barra se esconde.
 */
@OptIn(ExperimentalMaterial3Api::class)
val LocalEstadoBarraDeArriba = compositionLocalOf<androidx.compose.material3.TopAppBarState?> { null }
