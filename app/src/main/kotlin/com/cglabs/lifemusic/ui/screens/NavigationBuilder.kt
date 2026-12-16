

package com.cglabs.lifemusic.ui.screens

import android.app.Activity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.cglabs.lifemusic.constants.DarkModeKey
import com.cglabs.lifemusic.constants.PureBlackKey
import com.cglabs.lifemusic.ui.screens.artist.ArtistAlbumsScreen
import com.cglabs.lifemusic.ui.screens.artist.ArtistItemsScreen
import com.cglabs.lifemusic.ui.screens.artist.ArtistScreen
import com.cglabs.lifemusic.ui.screens.artist.ArtistSongsScreen
import com.cglabs.lifemusic.ui.screens.equalizer.EqScreen
import com.cglabs.lifemusic.ui.screens.library.LibraryScreen
import com.cglabs.lifemusic.ui.screens.library.LocalSongScreen
import com.cglabs.lifemusic.ui.screens.playlist.AutoPlaylistScreen
import com.cglabs.lifemusic.ui.screens.playlist.CachePlaylistScreen
import com.cglabs.lifemusic.ui.screens.playlist.LocalPlaylistScreen
import com.cglabs.lifemusic.ui.screens.playlist.OnlinePlaylistScreen
import com.cglabs.lifemusic.ui.screens.playlist.TopPlaylistScreen
import com.cglabs.lifemusic.ui.screens.search.OnlineSearchResult
import com.cglabs.lifemusic.ui.screens.search.SearchScreen
import com.cglabs.lifemusic.ui.screens.settings.AboutScreen
import com.cglabs.lifemusic.ui.screens.settings.AppearanceSettings
import com.cglabs.lifemusic.ui.screens.settings.GlassEffectSettings
import com.cglabs.lifemusic.ui.screens.settings.BackupAndRestore
import com.cglabs.lifemusic.ui.screens.settings.ContentSettings
import com.cglabs.lifemusic.ui.screens.settings.UptimeScreen
import com.cglabs.lifemusic.ui.screens.settings.DarkMode
import com.cglabs.lifemusic.ui.screens.settings.PlayerSettings
import com.cglabs.lifemusic.ui.screens.settings.PrivacySettings
import com.cglabs.lifemusic.ui.screens.settings.RomanizationSettings
import com.cglabs.lifemusic.ui.screens.settings.SettingsScreen
import com.cglabs.lifemusic.ui.screens.settings.AccountSettingsScreen
import com.cglabs.lifemusic.ui.screens.settings.StorageSettings
import com.cglabs.lifemusic.ui.screens.settings.ThemeScreen
import com.cglabs.lifemusic.ui.screens.settings.AiSettings

import com.cglabs.lifemusic.ui.screens.settings.integrations.ListenTogetherSettings
import com.cglabs.lifemusic.ui.screens.recognition.RecognitionScreen
import com.cglabs.lifemusic.ui.screens.recognition.RecognitionHistoryScreen
import com.cglabs.lifemusic.ui.screens.settings.UpdateSettings
import com.cglabs.lifemusic.appcore.updater.UpdateScreen
import com.cglabs.lifemusic.utils.rememberEnumPreference
import com.cglabs.lifemusic.utils.rememberPreference
import com.cglabs.lifemusic.appcore.changelog.ChangelogScreen
import com.cglabs.lifemusic.appcore.commitscreen.CommitScreen
import com.cglabs.lifemusic.ui.screens.equalizer.axion.AxionEqScreen
import com.cglabs.lifemusic.ui.screens.ambient.AmbientModeScreen

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    activity: Activity,
    snackbarHostState: SnackbarHostState
) {
    composable(Screens.Home.route) {
        // 15-12 · El mismo HomeViewModel de la actividad (el de la foto de la barra de arriba). Con uno propio, el
        // Inicio se cargaba dos veces: YouTube, la radio del carrusel y todas las listas de la cuenta.
        HomeScreen(
            navController = navController,
            snackbarHostState = snackbarHostState,
            viewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(activity as androidx.activity.ComponentActivity),
        )
    }

    composable(Screens.Search.route) {
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
        val isSystemInDarkTheme = isSystemInDarkTheme()
        val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        }
        val pureBlack = remember(pureBlackEnabled, useDarkTheme) {
            pureBlackEnabled && useDarkTheme
        }
        SearchScreen(
            navController = navController,
            pureBlack = pureBlack
        )
    }

    composable(Screens.Library.route) {
        LibraryScreen(navController)
    }

    composable(Screens.ListenTogether.route) {
        ListenTogetherScreen(navController, showTopBar = false)
    }

    composable(
        route = "listen_together_from_topbar",
    ) {
        ListenTogetherScreen(navController, showTopBar = true)
    }

    composable("listen_together/chat") {
        CommentTogetherScreen(navController)
    }

    composable("history") {
        HistoryScreen(navController)
    }

    composable("ambient_mode") {
        AmbientModeScreen(navController)
    }

    composable("karaoke") {
        KaraokeScreen(navController)
    }

    composable("local_songs") {
        LocalSongScreen(navController)
    }

    composable("stats") {
        StatsScreen(navController)
    }

    // 14-12 · Bloque 2c-1: la pantalla del pulso del año (la abre «Ver mi pulso» y Estadísticas).
    composable("pulso") {
        PulsoDelAnioPantalla(navController)
    }

    // 2.0 · Estudio: se entra desde el menu de la foto (detras de EstudioActivoKey).
    composable("estudio") {
        com.cglabs.lifemusic.ui.screens.estudio.EstudioScreen(navController)
    }
    // 2.1.0 · Mixed Editor: «Analizando canciones…» antes de mezclar.
    composable("mixed/analizando") {
        com.cglabs.lifemusic.ui.screens.mixed.MixedAnalizandoScreen(navController)
    }
    // 2.1.x · La mesa del Mixed Editor: las ondas con los puntos sugeridos.
    composable("mixed/mesa") {
        com.cglabs.lifemusic.ui.screens.mixed.MesaScreen(navController)
    }

    composable("estudio/modelos") {
        com.cglabs.lifemusic.ui.screens.estudio.EstudioModelosScreen(navController)
    }

    // 2.0 · El recorrido de bienvenida: una vez por version (Recorrido.hayPara), tambien al instalar.
    composable("recorrido") {
        com.cglabs.lifemusic.ui.screens.recorrido.RecorridoScreen(navController)
    }

    // 2.0 · Bandas (beta): desde el menu de la foto, la tarjeta del Inicio y el QR lifemusic.app/banda/CODIGO.
    composable("bandas") {
        com.cglabs.lifemusic.ui.screens.bandas.BandasScreen(navController)
    }

    composable("bandas/nueva") {
        com.cglabs.lifemusic.ui.screens.bandas.NuevaBandaScreen(navController)
    }

    composable(
        route = "bandas/entrar?codigo={codigo}",
        arguments = listOf(navArgument("codigo") { type = NavType.StringType; nullable = true; defaultValue = null }),
    ) { entrada ->
        com.cglabs.lifemusic.ui.screens.bandas.EntrarBandaScreen(navController, entrada.arguments?.getString("codigo"))
    }

    composable("banda/{codigo}") { entrada ->
        com.cglabs.lifemusic.ui.screens.bandas.BandaScreen(navController, entrada.arguments?.getString("codigo").orEmpty())
    }

    composable("banda/{codigo}/invitar") { entrada ->
        com.cglabs.lifemusic.ui.screens.bandas.InvitarBandaScreen(navController, entrada.arguments?.getString("codigo").orEmpty())
    }

    composable("banda/{codigo}/envivo") { entrada ->
        com.cglabs.lifemusic.ui.screens.bandas.EnVivoScreen(navController, entrada.arguments?.getString("codigo").orEmpty())
    }

    // 2.1.1 · El Aguinaldo de Life Music (concurso navideño).
    composable("aguinaldo") {
        com.cglabs.lifemusic.aguinaldo.AguinaldoScreen(navController)
    }

    composable("concurso") {
        com.cglabs.lifemusic.concurso.ConcursoScreen(navController, scrollBehavior)
    }

    // 1.3.1: prerregistro del nuevo concurso (la copa de Inicio).
    composable("prerregistro") {
        com.cglabs.lifemusic.comunidad.PrerregistroScreen(navController, scrollBehavior)
    }

    composable("mood_and_genres") {
        MoodAndGenresScreen(navController, scrollBehavior)
    }

    composable("account") {
        AccountScreen(navController, scrollBehavior)
    }

    composable("new_release") {
        NewReleaseScreen(navController, scrollBehavior)
    }

    composable("charts_screen") {
        ChartsScreen(navController)
    }

    composable(
        route = "browse/{browseId}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
            }
        )
    ) {
        BrowseScreen(
            navController,
            scrollBehavior,
            it.arguments?.getString("browseId")
        )
    }

    composable(
        route = "search/{query}",
        arguments = listOf(
            navArgument("query") {
                type = NavType.StringType
            },
        ),
        enterTransition = {
            fadeIn(tween(250))
        },
        exitTransition = {
            if (targetState.destination.route?.startsWith("search/") == true) {
                fadeOut(tween(200))
            } else {
                fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            if (initialState.destination.route?.startsWith("search/") == true) {
                fadeIn(tween(250))
            } else {
                fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            fadeOut(tween(200))
        },
    ) {
        OnlineSearchResult(navController)
    }

    composable(
        route = "album/{albumId}",
        arguments = listOf(
            navArgument("albumId") {
                type = NavType.StringType
            },
        ),
    ) {
        AlbumScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}/songs",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}/albums",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            }
        )
    ) {
        ArtistAlbumsScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}/items?browseId={browseId}?params={params}",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        ArtistItemsScreen(navController, scrollBehavior)
    }

    composable(
        route = "online_playlist/{playlistId}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }

    // 2.3.0 · Una lista de Spotify abierta desde la Biblioteca («liked» = Me gusta).
    composable(
        route = "spotify_playlist/{playlistId}?title={title}&cover={cover}",
        arguments = listOf(
            navArgument("playlistId") { type = NavType.StringType },
            navArgument("title") {
                type = NavType.StringType
                defaultValue = ""
            },
            navArgument("cover") {
                type = NavType.StringType
                defaultValue = ""
            },
        ),
    ) {
        com.cglabs.lifemusic.ui.screens.playlist.ListaDeSpotifyScreen(navController, scrollBehavior)
    }

    composable(
        route = "local_playlist/{playlistId}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        LocalPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "auto_playlist/{playlist}",
        arguments = listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
    ) {
        AutoPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "cache_playlist/{playlist}",
        arguments = listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "top_playlist/{top}",
        arguments = listOf(
            navArgument("top") {
                type = NavType.StringType
            },
        ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        YouTubeBrowseScreen(navController)
    }

    composable("settings") {
        // 15-12 · Ajustes B: la tarjeta de la cuenta usa el HomeViewModel de la actividad, el mismo de la foto de la
        // barra de arriba, para no cargar el Inicio otra vez.
        val cuenta: com.cglabs.lifemusic.viewmodels.HomeViewModel =
            androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(activity as androidx.activity.ComponentActivity)
        val nombreDeLaCuenta by cuenta.accountName.collectAsState()
        val fotoDeLaCuenta by cuenta.accountImageUrl.collectAsState()
        SettingsScreen(navController, scrollBehavior, nombreDeLaCuenta = nombreDeLaCuenta, fotoDeLaCuenta = fotoDeLaCuenta)
    }


    composable(
        route = "settings/update?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
       UpdateSettings(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable(
        route = "settings/account?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        AccountSettingsScreen(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable(
        route = "settings/appearance?highlightKey={highlightKey}&seccion={seccion}",
        arguments = listOf(
            navArgument("highlightKey") { type = NavType.StringType; nullable = true },
            navArgument("seccion") { type = NavType.StringType; nullable = true },
        )
    ) { backStackEntry ->
        AppearanceSettings(navController, scrollBehavior, activity, snackbarHostState, highlightKey = backStackEntry.arguments?.getString("highlightKey"), seccion = backStackEntry.arguments?.getString("seccion"))
    }

    composable("settings/appearance/theme") {
        ThemeScreen(navController)
    }

    composable("settings/appearance/liquidglass") {
        GlassEffectSettings(navController, scrollBehavior)
    }

    composable(
        route = "settings/content?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        ContentSettings(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable("uptime") {
        UptimeScreen(navController, scrollBehavior)
    }

    composable("settings/content/romanization") {
        RomanizationSettings(navController, scrollBehavior)
    }

    composable(
        route = "settings/ai?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        AiSettings(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }
    

    composable(
        route = "settings/player?highlightKey={highlightKey}&seccion={seccion}",
        arguments = listOf(
            navArgument("highlightKey") { type = NavType.StringType; nullable = true },
            navArgument("seccion") { type = NavType.StringType; nullable = true },
        )
    ) { backStackEntry ->
        PlayerSettings(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"), seccion = backStackEntry.arguments?.getString("seccion"))
    }

    composable(
        route = "settings/storage?autoOpenExportPicker={autoOpenExportPicker}&highlightKey={highlightKey}",
        arguments = listOf(
            navArgument("autoOpenExportPicker") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("highlightKey") { type = NavType.StringType; nullable = true }
        )
    ) { backStackEntry ->
        val autoOpenExportPicker =
            backStackEntry.arguments?.getBoolean("autoOpenExportPicker") ?: false
        StorageSettings(
            navController = navController,
            scrollBehavior = scrollBehavior,
            autoOpenExportPicker = autoOpenExportPicker,
            highlightKey = backStackEntry.arguments?.getString("highlightKey")
        )
    }

    composable(
        route = "settings/audio_lab?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        com.cglabs.lifemusic.ui.screens.equalizer.AudioLabScreen(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable("settings/equalizer") {
        AxionEqScreen(onBackClick = { navController.navigateUp() })
    }

    composable(
        route = "settings/privacy?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        PrivacySettings(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable(
        route = "settings/backup_restore?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        BackupAndRestore(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable("settings/discord") {
        com.cglabs.lifemusic.ui.screens.settings.DiscordSettings(navController, scrollBehavior)
    }

    composable("settings/lastfm") {
        com.cglabs.lifemusic.ui.screens.settings.LastFMSettingsScreen(navController)
    }

    composable("settings/discord/experimental") {
        com.cglabs.lifemusic.ui.screens.settings.DiscordExperimental(navController)
    }

    composable("settings/spotify_import") {
        SpotifyImportScreen(navController)
    }

    composable(route = "settings/integrations/listen_together") {
        ListenTogetherSettings(navController, scrollBehavior)
    }

    composable(
        route = "settings/about?highlightKey={highlightKey}",
        arguments = listOf(navArgument("highlightKey") { type = NavType.StringType; nullable = true })
    ) { backStackEntry ->
        AboutScreen(navController, scrollBehavior, highlightKey = backStackEntry.arguments?.getString("highlightKey"))
    }

    composable("update") {
        UpdateScreen(navController)
    }

    composable("login") {
        LoginScreen(navController)
    }

    dialog("equalizer") {
        EqScreen(navController = navController)
    }

    composable("recognition") {
        RecognitionScreen(navController)
    }

    composable("recognition_history") {
        RecognitionHistoryScreen(navController)
    }
    composable("settings/changelog") {
        ChangelogScreen(navController,scrollBehavior)
    }
    composable("settings/commits") {
        CommitScreen(navController, scrollBehavior)
    }
}
