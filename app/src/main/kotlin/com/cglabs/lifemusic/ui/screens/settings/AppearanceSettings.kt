

package com.cglabs.lifemusic.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.border
import androidx.core.content.edit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.CanvasThumbnailAnimationKey
import com.cglabs.lifemusic.constants.ChipSortTypeKey
import com.cglabs.lifemusic.constants.CropAlbumArtKey
import com.cglabs.lifemusic.constants.DefaultOpenTabKey
import com.cglabs.lifemusic.constants.DensityScale
import com.cglabs.lifemusic.constants.DensityScaleKey
import com.cglabs.lifemusic.constants.DynamicThemeKey
import com.cglabs.lifemusic.constants.EnableDynamicIconKey
import com.cglabs.lifemusic.constants.EnableHighRefreshRateKey
import com.cglabs.lifemusic.constants.EnableHapticsKey
import com.cglabs.lifemusic.constants.EnableLyricsThumbnailPlayPauseKey
import com.cglabs.lifemusic.constants.GridItemSize
import com.cglabs.lifemusic.constants.GridItemsSizeKey
import com.cglabs.lifemusic.constants.HidePlayerThumbnailKey
import com.cglabs.lifemusic.constants.LibraryFilter
import com.cglabs.lifemusic.constants.ListenTogetherInTopBarKey
import com.cglabs.lifemusic.constants.LyricsAnimationStyle
import com.cglabs.lifemusic.constants.LyricsAnimationStyleKey
import com.cglabs.lifemusic.constants.LyricsStandardBlurKey
import com.cglabs.lifemusic.constants.LyricsTextPositionKey
import com.cglabs.lifemusic.constants.LyricsTextSizeKey
import com.cglabs.lifemusic.constants.PlayerBackgroundStyle
import androidx.compose.foundation.layout.fillMaxSize
import com.cglabs.lifemusic.constants.PlayerBackgroundStyleDefault
import com.cglabs.lifemusic.constants.PlayerBackgroundStyleKey
import com.cglabs.lifemusic.constants.PlayerButtonsStyle
import com.cglabs.lifemusic.constants.PlayerButtonsStyleKey

import com.cglabs.lifemusic.constants.RotatingThumbnailKey
import com.cglabs.lifemusic.constants.SelectedThemeColorKey
import com.cglabs.lifemusic.constants.ShowCachedPlaylistKey
import com.cglabs.lifemusic.constants.ShowExportedPlaylistKey
import com.cglabs.lifemusic.constants.ShowDownloadedPlaylistKey
import com.cglabs.lifemusic.constants.ShowLikedPlaylistKey
import com.cglabs.lifemusic.constants.ShowTopPlaylistKey
import com.cglabs.lifemusic.constants.ShowUploadedPlaylistKey
import com.cglabs.lifemusic.constants.SliderStyle
import com.cglabs.lifemusic.constants.SliderStyleKey
import com.cglabs.lifemusic.constants.SquigglySliderKey
import com.cglabs.lifemusic.constants.SwipeSensitivityKey
import com.cglabs.lifemusic.constants.SwipeThumbnailKey
import com.cglabs.lifemusic.constants.SwipeLyricsKey
import com.cglabs.lifemusic.constants.SwipeToRemoveSongKey
import com.cglabs.lifemusic.constants.SwipeToSongKey
import com.cglabs.lifemusic.constants.ThumbnailCornerRadiusKey

import com.cglabs.lifemusic.constants.UseNewPlayerDesignDefault
import com.cglabs.lifemusic.constants.UseNewPlayerDesignKey
import com.cglabs.lifemusic.ui.component.ThumbnailCornerRadiusModal
import com.cglabs.lifemusic.ui.component.DefaultDialog
import com.cglabs.lifemusic.ui.component.EnumDialog
import com.cglabs.lifemusic.ui.component.IconButton
import com.cglabs.lifemusic.ui.component.Material3SettingsGroup
import com.cglabs.lifemusic.ui.component.Material3SettingsItem
import com.cglabs.lifemusic.ui.component.PlayerSliderTrack
import com.cglabs.lifemusic.ui.component.SquigglySlider
import com.cglabs.lifemusic.ui.component.WavySlider
import com.cglabs.lifemusic.ui.theme.DefaultThemeColor
import com.cglabs.lifemusic.ui.theme.PlayerSliderColors
import com.cglabs.lifemusic.ui.utils.backToMain
import com.cglabs.lifemusic.utils.IconUtils
import com.cglabs.lifemusic.utils.rememberEnumPreference
import com.cglabs.lifemusic.utils.rememberPreference
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.cglabs.lifemusic.constants.LyricsClickKey
import com.cglabs.lifemusic.constants.BrandTitleAlternateKey
import com.cglabs.lifemusic.constants.AmbienteCanvasKey
import com.cglabs.lifemusic.constants.AmbienteControlesEstilo
import com.cglabs.lifemusic.constants.AmbienteControlesEstiloKey
import com.cglabs.lifemusic.constants.AmbienteControlesKey
import com.cglabs.lifemusic.constants.AmbienteControlesSegundosDefault
import com.cglabs.lifemusic.constants.AmbienteControlesSegundosKey
import com.cglabs.lifemusic.constants.AmbienteIndicadorVolumen
import com.cglabs.lifemusic.constants.AmbienteIndicadorVolumenKey
import com.cglabs.lifemusic.constants.AmbienteFondoReactivoKey
import com.cglabs.lifemusic.constants.AmbienteReposoKey
import com.cglabs.lifemusic.constants.AmbienteReposoLetraKey
import com.cglabs.lifemusic.constants.AmbienteReposoRelojKey
import com.cglabs.lifemusic.constants.AmbienteReposoSegundosDefault
import com.cglabs.lifemusic.constants.AmbienteReposoSegundosKey
import com.cglabs.lifemusic.constants.AmbienteZonaVolumen
import com.cglabs.lifemusic.constants.AmbienteZonaVolumenKey
import com.cglabs.lifemusic.constants.GreetingEnabledKey
import com.cglabs.lifemusic.constants.LifeLineCustomColorKey
import com.cglabs.lifemusic.constants.LifeLineEnabledKey
import com.cglabs.lifemusic.constants.LifeLineHighlight
import com.cglabs.lifemusic.constants.LifeLineHighlightKey
import com.cglabs.lifemusic.constants.LifeLineTranslationKey
import com.cglabs.lifemusic.ui.component.ColorPickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import com.cglabs.lifemusic.constants.AppleMusicLyricsBlurKey
import com.cglabs.lifemusic.constants.LyricsGlowEffectKey
import com.cglabs.lifemusic.constants.LyricsLineSpacingKey
import com.cglabs.lifemusic.constants.LyricsScrollKey
import com.cglabs.lifemusic.constants.HideStatusBarOnFullscreenKey
import com.cglabs.lifemusic.constants.MiniPlayerBackgroundStyleKey
import com.cglabs.lifemusic.constants.ShowCommentButtonKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    activity: Activity,
    snackbarHostState: SnackbarHostState,
highlightKey: String? = null, seccion: String? = null) {
    val scrollState = androidx.compose.foundation.rememberScrollState()
    // Con la busqueda (highlightKey) se ve todo, asi el resaltado siempre encuentra su opcion.
    val ver: (String) -> Boolean = { highlightKey != null || seccion == it }

    val (dynamicTheme, onDynamicThemeChange) = rememberPreference(
        DynamicThemeKey,
        defaultValue = true
    )
    val (enableLegacyIcon, onEnableLegacyIconChange) = rememberPreference(
        com.cglabs.lifemusic.constants.EnableLegacyIconKey,
        defaultValue = false
    )
    val (iconoGuardado, alCambiarIcono) = rememberPreference(com.cglabs.lifemusic.constants.IconoAppKey, defaultValue = "carbon")
    val iconoActual = IconoDeLaApp.de(iconoGuardado)
    var verSelectorDeIcono by remember { mutableStateOf(false) }
    if (verSelectorDeIcono) {
        SelectorDeIcono(
            actual = iconoActual,
            alElegir = { alCambiarIcono(it.clave); onEnableLegacyIconChange(false) },
            alCerrar = { verSelectorDeIcono = false },
        )
    }
    val (enableHighRefreshRate, onEnableHighRefreshRateChange) = rememberPreference(
        com.cglabs.lifemusic.constants.EnableHighRefreshRateKey,
        defaultValue = true
    )
    val (enableHaptics, onEnableHapticsChange) = rememberPreference(
        com.cglabs.lifemusic.constants.EnableHapticsKey,
        defaultValue = false
    )
    val (selectedThemeColorInt) = rememberPreference(
        SelectedThemeColorKey,
        defaultValue = DefaultThemeColor.toArgb()
    )
    
    val isUsingCustomColor = selectedThemeColorInt != DefaultThemeColor.toArgb()
    val coroutineScope = rememberCoroutineScope()

    fun handleIconChange(legacyEnabled: Boolean) {
        onEnableLegacyIconChange(legacyEnabled)
        IconUtils.setIcon(activity, false, legacyEnabled)
        coroutineScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Icon updated, restart to apply",
                actionLabel = "Restart"
            )
            if (result == SnackbarResult.ActionPerformed) {
                val packageManager = activity.packageManager
                val intent = packageManager.getLaunchIntentForPackage(activity.packageName)
                val componentName = intent?.component
                val mainIntent = Intent.makeRestartActivityTask(componentName)
                activity.startActivity(mainIntent)
                Runtime.getRuntime().exit(0)
            }
        }
    }


    val (useNewPlayerDesign, onUseNewPlayerDesignChange) = rememberPreference(
        UseNewPlayerDesignKey,
        defaultValue = UseNewPlayerDesignDefault
    )
    val (reproductorGota, onReproductorGotaChange) = rememberPreference(com.cglabs.lifemusic.constants.ReproductorGotaKey, defaultValue = false)
    val (showCodecOnPlayer, onShowCodecOnPlayerChange) = rememberPreference(
        com.cglabs.lifemusic.constants.ShowCodecOnPlayerKey,
        defaultValue = false
    )
    val (hidePlayerSlider, onHidePlayerSliderChange) = rememberPreference(
        com.cglabs.lifemusic.constants.HidePlayerSliderKey,
        defaultValue = false
    )
    val (hidePlayerThumbnail, onHidePlayerThumbnailChange) = rememberPreference(
        HidePlayerThumbnailKey,
        defaultValue = false
    )
    val (cropAlbumArt, onCropAlbumArtChange) = rememberPreference(
        CropAlbumArtKey,
        defaultValue = false
    )
    val (playerBackground, onPlayerBackgroundChange) =
        rememberEnumPreference(
            PlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyleDefault,
        )
    val (miniPlayerBackground, onMiniPlayerBackgroundChange) =
        rememberEnumPreference(
            MiniPlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyle.DEFAULT,
        )

    val (defaultOpenTab, onDefaultOpenTabChange) = rememberEnumPreference(
        DefaultOpenTabKey,
        defaultValue = NavigationTab.HOME
    )
    val (playerButtonsStyle, onPlayerButtonsStyleChange) = rememberEnumPreference(
        PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )
    val (lyricsPosition, onLyricsPositionChange) = rememberEnumPreference(
        LyricsTextPositionKey,
        defaultValue = LyricsPosition.LEFT
    )
    val (lyricsClick, onLyricsClickChange) = rememberPreference(LyricsClickKey, defaultValue = true)

    // --- Life Line: la linea de letra viva en el reproductor ---
    val (brandTitleAlternate, onBrandTitleAlternateChange) =
        rememberPreference(BrandTitleAlternateKey, defaultValue = true)
    val (greetingEnabled, onGreetingEnabledChange) =
        rememberPreference(GreetingEnabledKey, defaultValue = true)
    val (auroraActiva, onAuroraActivaChange) =
        rememberPreference(com.cglabs.lifemusic.constants.AuroraActivaKey, defaultValue = true)
    val (estudioActivo, onEstudioActivoChange) =
        rememberPreference(com.cglabs.lifemusic.constants.EstudioActivoKey, defaultValue = true)
    val (lifeLineEnabled, onLifeLineEnabledChange) =
        rememberPreference(LifeLineEnabledKey, defaultValue = true)
    val (lifeLineHighlight, onLifeLineHighlightChange) =
        rememberEnumPreference(LifeLineHighlightKey, defaultValue = LifeLineHighlight.DYNAMIC)
    val (lifeLineTranslation, onLifeLineTranslationChange) =
        rememberPreference(LifeLineTranslationKey, defaultValue = false)
    val (lifeLineCustomColor, onLifeLineCustomColorChange) =
        rememberPreference(LifeLineCustomColorKey, defaultValue = Color.White.toArgb())
    var showLifeLineHighlightDialog by rememberSaveable { mutableStateOf(false) }
    val (ambienteCanvas, onAmbienteCanvasChange) =
        rememberPreference(AmbienteCanvasKey, defaultValue = true)
    val (ambienteZonaVolumen, onAmbienteZonaVolumenChange) =
        rememberEnumPreference(AmbienteZonaVolumenKey, defaultValue = AmbienteZonaVolumen.DERECHA)
    val (ambienteControles, onAmbienteControlesChange) =
        rememberPreference(AmbienteControlesKey, defaultValue = true)
    val (ambienteControlesEstilo, onAmbienteControlesEstiloChange) =
        rememberEnumPreference(AmbienteControlesEstiloKey, defaultValue = AmbienteControlesEstilo.CORTE)
    val (ambienteControlesSegundos, onAmbienteControlesSegundosChange) =
        rememberPreference(AmbienteControlesSegundosKey, defaultValue = AmbienteControlesSegundosDefault)
    val (ambienteIndicadorVolumen, onAmbienteIndicadorVolumenChange) =
        rememberEnumPreference(AmbienteIndicadorVolumenKey, defaultValue = AmbienteIndicadorVolumen.DESLIZANTE)
    var showAmbienteZonaDialog by rememberSaveable { mutableStateOf(false) }
    var showAmbienteIndicadorDialog by rememberSaveable { mutableStateOf(false) }
    val (ambienteFondoReactivo, onAmbienteFondoReactivoChange) =
        rememberPreference(AmbienteFondoReactivoKey, defaultValue = true)
    val (ambienteReposo, onAmbienteReposoChange) =
        rememberPreference(AmbienteReposoKey, defaultValue = true)
    val (ambienteReposoSegundos, onAmbienteReposoSegundosChange) =
        rememberPreference(AmbienteReposoSegundosKey, defaultValue = AmbienteReposoSegundosDefault)
    val (ambienteReposoLetra, onAmbienteReposoLetraChange) =
        rememberPreference(AmbienteReposoLetraKey, defaultValue = true)
    val (ambienteReposoReloj, onAmbienteReposoRelojChange) =
        rememberPreference(AmbienteReposoRelojKey, defaultValue = true)
    var showAmbienteEstiloDialog by rememberSaveable { mutableStateOf(false) }
    var showLifeLineCustomColorDialog by rememberSaveable { mutableStateOf(false) }
    val (lyricsScroll, onLyricsScrollChange) = rememberPreference(
        LyricsScrollKey,
        defaultValue = true
    )
    val (lyricsAnimationStyle, onLyricsAnimationStyleChange) = rememberEnumPreference(
        LyricsAnimationStyleKey,
        defaultValue = LyricsAnimationStyle.echomusic_1
    )
    val (lyricsTextSize, onLyricsTextSizeChange) = rememberPreference(LyricsTextSizeKey, defaultValue = 24f)
    val (lyricsLineSpacing, onLyricsLineSpacingChange) = rememberPreference(LyricsLineSpacingKey, defaultValue = 1.3f)
    val (lyricsGlowEffect, onLyricsGlowEffectChange) = rememberPreference(LyricsGlowEffectKey, defaultValue = false)
    val (appleMusicLyricsBlur, onAppleMusicLyricsBlurChange) = rememberPreference(AppleMusicLyricsBlurKey, defaultValue = true)
    val (lyricsStandardBlur, onLyricsStandardBlurChange) = rememberPreference(LyricsStandardBlurKey, defaultValue = false)
    val (swipeLyrics, onSwipeLyricsChange) = rememberPreference(SwipeLyricsKey, defaultValue = false)
    val (enableLyricsThumbnailPlayPause, onEnableLyricsThumbnailPlayPauseChange) = rememberPreference(EnableLyricsThumbnailPlayPauseKey, defaultValue = false)
    val (hideStatusBarOnFullscreen, onHideStatusBarOnFullscreenChange) = rememberPreference(HideStatusBarOnFullscreenKey, defaultValue = false)

    val (sliderStyle, onSliderStyleChange) = rememberEnumPreference(
        SliderStyleKey,
        defaultValue = SliderStyle.SLIM
    )
    val (squigglySlider, onSquigglySliderChange) = rememberPreference(
        SquigglySliderKey,
        defaultValue = false
    )
    val (swipeThumbnail, onSwipeThumbnailChange) = rememberPreference(
        SwipeThumbnailKey,
        defaultValue = true
    )
    val (swipeSensitivity, onSwipeSensitivityChange) = rememberPreference(
        SwipeSensitivityKey,
        defaultValue = 0.73f
    )
    val (canvasThumbnailAnimation, onCanvasThumbnailAnimationChange) = rememberPreference(
        CanvasThumbnailAnimationKey,
        defaultValue = true
    )
    val (rotatingThumbnail, onRotatingThumbnailChange) = rememberPreference(
        RotatingThumbnailKey,
        defaultValue = false
    )
    val (gridItemSize, onGridItemSizeChange) = rememberEnumPreference(
        GridItemsSizeKey,
        // Grande, como en todas las pantallas que la usan (Inicio, Biblioteca, Buscar...): aqui decia pequena sin serlo.
        defaultValue = GridItemSize.BIG
    )

    
    val context = activity as Context
    val sharedPreferences = remember { context.getSharedPreferences("echomusic_settings", Context.MODE_PRIVATE) }
    val prefDensityScale = remember(sharedPreferences) {
        sharedPreferences.getFloat("density_scale_factor", 1.0f)
    }
    val (densityScale, setDensityScale) = rememberPreference(DensityScaleKey, defaultValue = prefDensityScale)
    var showRestartDialog by rememberSaveable { mutableStateOf(false) }
    var showDensityScaleDialog by rememberSaveable { mutableStateOf(false) }

    val onDensityScaleChange: (Float) -> Unit = { newScale ->
        setDensityScale(newScale)
        
        sharedPreferences.edit {
            putFloat("density_scale_factor", newScale)
        }
        showRestartDialog = true
    }

    val (listenTogetherInTopBar, onListenTogetherInTopBarChange) = rememberPreference(
        ListenTogetherInTopBarKey,
        defaultValue = true
    )

    val (swipeToSong, onSwipeToSongChange) = rememberPreference(
        SwipeToSongKey,
        defaultValue = true
    )

    val (swipeToRemoveSong, onSwipeToRemoveSongChange) = rememberPreference(
        SwipeToRemoveSongKey,
        defaultValue = false
    )

    val (showLikedPlaylist, onShowLikedPlaylistChange) = rememberPreference(
        ShowLikedPlaylistKey,
        defaultValue = true
    )
    val (showDownloadedPlaylist, onShowDownloadedPlaylistChange) = rememberPreference(
        ShowDownloadedPlaylistKey,
        defaultValue = true
    )
    val (showExportedPlaylist, onShowExportedPlaylistChange) = rememberPreference(
        ShowExportedPlaylistKey,
        defaultValue = true
    )
    val (showTopPlaylist, onShowTopPlaylistChange) = rememberPreference(
        ShowTopPlaylistKey,
        defaultValue = true
    )
    val (showCachedPlaylist, onShowCachedPlaylistChange) = rememberPreference(
        ShowCachedPlaylistKey,
        defaultValue = true
    )
    val (showCommentButton, onShowCommentButtonChange) = rememberPreference(
        ShowCommentButtonKey,
        defaultValue = false
    )

    val availableBackgroundStyles = PlayerBackgroundStyle.entries.filter {
        it != PlayerBackgroundStyle.BLUR || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }

    val availableMiniPlayerBackgroundStyles = availableBackgroundStyles.filter { 
        it != PlayerBackgroundStyle.APPLE_MUSIC && it != PlayerBackgroundStyle.GRADIENT
    }



    val (defaultChip, onDefaultChipChange) = rememberEnumPreference(
        key = ChipSortTypeKey,
        defaultValue = LibraryFilter.LIBRARY
    )

    var showSliderOptionDialog by rememberSaveable {
        mutableStateOf(false)
    }



    var showPlayerBackgroundDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showMiniPlayerBackgroundDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showPlayerButtonsStyleDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showLyricsPositionDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showLyricsAnimationStyleDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showLyricsTextSizeDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showLyricsLineSpacingDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showLifeLineCustomColorDialog) {
        ColorPickerDialog(
            initialColor = Color(lifeLineCustomColor),
            title = stringResource(R.string.life_line_custom_color),
            onDismiss = { showLifeLineCustomColorDialog = false },
            onConfirm = { color ->
                onLifeLineCustomColorChange(color.toArgb())
                showLifeLineCustomColorDialog = false
            },
            // El blanco es el valor de fabrica de LifeLineCustomColorKey.
            defaultColor = Color.White,
        )
    }



    if (showAmbienteEstiloDialog) {
        EnumDialog(
            onDismiss = { showAmbienteEstiloDialog = false },
            onSelect = {
                onAmbienteControlesEstiloChange(it)
                showAmbienteEstiloDialog = false
            },
            title = stringResource(R.string.ambient_controls_style),
            current = ambienteControlesEstilo,
            values = AmbienteControlesEstilo.values().toList(),
            valueText = {
                when (it) {
                    AmbienteControlesEstilo.CORTE -> stringResource(R.string.ambient_controls_style_cut)
                    AmbienteControlesEstilo.SUAVE -> stringResource(R.string.ambient_controls_style_soft)
                    AmbienteControlesEstilo.LIMPIO -> stringResource(R.string.ambient_controls_style_clean)
                }
            }
        )
    }

    if (showAmbienteIndicadorDialog) {
        EnumDialog(
            onDismiss = { showAmbienteIndicadorDialog = false },
            onSelect = {
                onAmbienteIndicadorVolumenChange(it)
                showAmbienteIndicadorDialog = false
            },
            title = stringResource(R.string.ambient_volume_indicator),
            current = ambienteIndicadorVolumen,
            values = AmbienteIndicadorVolumen.values().toList(),
            valueText = { nombreIndicador(it) }
        )
    }
    if (showAmbienteZonaDialog) {
        EnumDialog(
            onDismiss = { showAmbienteZonaDialog = false },
            onSelect = {
                onAmbienteZonaVolumenChange(it)
                showAmbienteZonaDialog = false
            },
            title = stringResource(R.string.ambient_volume_zone),
            current = ambienteZonaVolumen,
            values = AmbienteZonaVolumen.values().toList(),
            valueText = {
                when (it) {
                    AmbienteZonaVolumen.DERECHA -> stringResource(R.string.ambient_volume_zone_right)
                    AmbienteZonaVolumen.IZQUIERDA -> stringResource(R.string.ambient_volume_zone_left)
                    AmbienteZonaVolumen.DESACTIVADA -> stringResource(R.string.ambient_volume_zone_off)
                }
            }
        )
    }
    if (showLifeLineHighlightDialog) {
        EnumDialog(
            onDismiss = { showLifeLineHighlightDialog = false },
            onSelect = {
                onLifeLineHighlightChange(it)
                showLifeLineHighlightDialog = false
            },
            title = stringResource(R.string.life_line_highlight),
            current = lifeLineHighlight,
            values = LifeLineHighlight.values().toList(),
            valueText = {
                when (it) {
                    LifeLineHighlight.DYNAMIC -> stringResource(R.string.life_line_highlight_dynamic)
                    LifeLineHighlight.WHITE -> stringResource(R.string.life_line_highlight_white)
                    LifeLineHighlight.ACCENT_EDGE -> stringResource(R.string.life_line_highlight_edge)
                    LifeLineHighlight.CUSTOM -> stringResource(R.string.life_line_highlight_custom)
                }
            }
        )
    }

    if (showLyricsPositionDialog) {
        EnumDialog(
            onDismiss = { showLyricsPositionDialog = false },
            onSelect = {
                onLyricsPositionChange(it)
                showLyricsPositionDialog = false
            },
            title = stringResource(R.string.lyrics_text_position),
            current = lyricsPosition,
            values = LyricsPosition.values().toList(),
            valueText = {
                when (it) {
                    LyricsPosition.LEFT -> stringResource(R.string.left)
                    LyricsPosition.CENTER -> stringResource(R.string.center)
                    LyricsPosition.RIGHT -> stringResource(R.string.right)
                }
            }
        )
    }

    if (showLyricsAnimationStyleDialog) {
        EnumDialog(
            onDismiss = { showLyricsAnimationStyleDialog = false },
            onSelect = {
                onLyricsAnimationStyleChange(it)
                showLyricsAnimationStyleDialog = false
            },
            title = stringResource(R.string.lyrics_animation_style),
            current = lyricsAnimationStyle,
            values = LyricsAnimationStyle.values().toList(),
            valueText = {
                when (it) {
                    LyricsAnimationStyle.NONE -> stringResource(R.string.none)
                    LyricsAnimationStyle.FADE -> stringResource(R.string.fade)
                    LyricsAnimationStyle.GLOW -> stringResource(R.string.glow)
                    LyricsAnimationStyle.SLIDE -> stringResource(R.string.slide)
                    LyricsAnimationStyle.KARAOKE -> stringResource(R.string.karaoke)
                    LyricsAnimationStyle.APPLE -> stringResource(R.string.apple_music_style)
                    LyricsAnimationStyle.APPLE_V2 -> stringResource(R.string.apple_music_style_letter)
                    LyricsAnimationStyle.echomusic_1 -> stringResource(R.string.echomusic_1)
                    LyricsAnimationStyle.LYRICS_V2 -> stringResource(R.string.lyrics_v2_fluid)
                    LyricsAnimationStyle.METRO_LYRICS -> stringResource(R.string.lyrics_animation_metro)
                }
            }
        )
    }

    if (showLyricsTextSizeDialog) {
        var tempTextSize by remember { mutableFloatStateOf(lyricsTextSize) }
        
        DefaultDialog(
            onDismiss = { 
                tempTextSize = lyricsTextSize
                showLyricsTextSizeDialog = false 
            },
            buttons = {
                TextButton(
                    onClick = { 
                        tempTextSize = 24f
                    }
                ) {
                    Text(stringResource(R.string.reset))
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                TextButton(
                    onClick = { 
                        tempTextSize = lyricsTextSize
                        showLyricsTextSizeDialog = false 
                    }
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = { 
                        onLyricsTextSizeChange(tempTextSize)
                        showLyricsTextSizeDialog = false 
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.lyrics_text_size),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                    text = "${tempTextSize.roundToInt()} sp",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Slider(
                    value = tempTextSize,
                    onValueChange = { tempTextSize = it },
                    valueRange = 16f..36f,
                    steps = 19,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showLyricsLineSpacingDialog) {
        var tempLineSpacing by remember { mutableFloatStateOf(lyricsLineSpacing) }
        
        DefaultDialog(
            onDismiss = { 
                tempLineSpacing = lyricsLineSpacing
                showLyricsLineSpacingDialog = false 
            },
            buttons = {
                TextButton(
                    onClick = { 
                        tempLineSpacing = 1.3f
                    }
                ) {
                    Text(stringResource(R.string.reset))
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                TextButton(
                    onClick = { 
                        tempLineSpacing = lyricsLineSpacing
                        showLyricsLineSpacingDialog = false 
                    }
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = { 
                        onLyricsLineSpacingChange(tempLineSpacing)
                        showLyricsLineSpacingDialog = false 
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.lyrics_line_spacing),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                    text = "${String.format("%.1f", tempLineSpacing)}x",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Slider(
                    value = tempLineSpacing,
                    onValueChange = { tempLineSpacing = it },
                    valueRange = 1.0f..4.0f,
                    steps = 59,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showPlayerButtonsStyleDialog) {
        EnumDialog(
            onDismiss = { showPlayerButtonsStyleDialog = false },
            onSelect = {
                onPlayerButtonsStyleChange(it)
                showPlayerButtonsStyleDialog = false
            },
            title = stringResource(R.string.player_buttons_style),
            current = playerButtonsStyle,
            values = PlayerButtonsStyle.values().toList(),
            valueText = {
                when (it) {
                    PlayerButtonsStyle.DEFAULT -> stringResource(R.string.default_style)
                    PlayerButtonsStyle.PRIMARY -> stringResource(R.string.primary_color_style)
                    PlayerButtonsStyle.TERTIARY -> stringResource(R.string.tertiary_color_style)
                }
            }
        )
    }

    if (showPlayerBackgroundDialog) {
        // 2.1.x · «Gota» es un estilo mas de la lista (null); los demas la apagan.
        EnumDialog<PlayerBackgroundStyle?>(
            onDismiss = { showPlayerBackgroundDialog = false },
            onSelect = {
                onReproductorGotaChange(it == null)
                if (it != null) onPlayerBackgroundChange(it)
                showPlayerBackgroundDialog = false
            },
            title = stringResource(R.string.player_background_style),
            current = if (reproductorGota) null else playerBackground,
            values = listOf<PlayerBackgroundStyle?>(null) + availableBackgroundStyles,
            valueText = {
                when (it) {
                    null -> stringResource(R.string.reproductor_gota)
                    else -> nombreDelFondo(it)
                }
            }
        )
    }

    if (showMiniPlayerBackgroundDialog) {
        EnumDialog(
            onDismiss = { showMiniPlayerBackgroundDialog = false },
            onSelect = {
                onMiniPlayerBackgroundChange(it)
                showMiniPlayerBackgroundDialog = false
            },
            title = stringResource(R.string.miniplayer_background_style),
            current = miniPlayerBackground,
            values = availableMiniPlayerBackgroundStyles,
            valueText = {
                when (it) {
                    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
                    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                    PlayerBackgroundStyle.LIQUID_GLASS -> stringResource(R.string.player_background_liquid_glass)
                    else -> stringResource(R.string.unknown)
                }
            }
        )
    }


    var showDefaultOpenTabDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showDefaultOpenTabDialog) {
        EnumDialog(
            onDismiss = { showDefaultOpenTabDialog = false },
            onSelect = {
                onDefaultOpenTabChange(it)
                showDefaultOpenTabDialog = false
            },
            title = stringResource(R.string.default_open_tab),
            current = defaultOpenTab,
            values = NavigationTab.values().toList(),
            valueText = {
                when (it) {
                    NavigationTab.HOME -> stringResource(R.string.home)
                    NavigationTab.SEARCH -> stringResource(R.string.search)
                    NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                }
            }
        )
    }

    var showDefaultChipDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showDefaultChipDialog) {
        EnumDialog(
            onDismiss = { showDefaultChipDialog = false },
            onSelect = {
                onDefaultChipChange(it)
                showDefaultChipDialog = false
            },
            title = stringResource(R.string.default_lib_chips),
            current = defaultChip,
            values = LibraryFilter.values().toList(),
            valueText = {
                when (it) {
                    LibraryFilter.SONGS -> stringResource(R.string.songs)
                    LibraryFilter.ARTISTS -> stringResource(R.string.artists)
                    LibraryFilter.ALBUMS -> stringResource(R.string.albums)
                    LibraryFilter.PLAYLISTS -> stringResource(R.string.playlists)
                    LibraryFilter.LIBRARY -> stringResource(R.string.filter_library)
                    LibraryFilter.LOCAL -> stringResource(R.string.filter_local)
                }
            }
        )
    }

    var showGridSizeDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showGridSizeDialog) {
        EnumDialog(
            onDismiss = { showGridSizeDialog = false },
            onSelect = {
                onGridItemSizeChange(it)
                showGridSizeDialog = false
            },
            title = stringResource(R.string.grid_cell_size),
            current = gridItemSize,
            values = GridItemSize.values().toList(),
            valueText = {
                when (it) {
                    GridItemSize.BIG -> stringResource(R.string.big)
                    GridItemSize.SMALL -> stringResource(R.string.small)
                }
            }
        )
    }

    if (showRestartDialog) {
        DefaultDialog(
            onDismiss = { showRestartDialog = false },
            buttons = {
                TextButton(
                    onClick = { showRestartDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = {
                        showRestartDialog = false
                        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        context.startActivity(intent)
                        Runtime.getRuntime().exit(0)
                    }
                ) {
                    Text(text = stringResource(R.string.restart))
                }
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.restart_required),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = stringResource(R.string.density_restart_message),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    if (showDensityScaleDialog) {
        DefaultDialog(
            onDismiss = { showDensityScaleDialog = false },
            buttons = {
                TextButton(
                    onClick = { showDensityScaleDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            }
        ) {
            Column {
                DensityScale.entries.forEach { scale ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDensityScaleChange(scale.value)
                                showDensityScaleDialog = false
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = scale.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (densityScale == scale.value) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSliderOptionDialog) {
        DefaultDialog(
            buttons = {
                TextButton(
                    onClick = { showSliderOptionDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            },
            onDismiss = {
                showSliderOptionDialog = false
            }
        ) {
            val sliderPreviewColors = PlayerSliderColors.getSliderColors(
                MaterialTheme.colorScheme.primary,
                PlayerBackgroundStyle.DEFAULT,
                isSystemInDarkTheme()
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.DEFAULT && !squigglySlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.DEFAULT)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.35f
                        Slider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                                    
                            onValueChange = {  },
                            colors = sliderPreviewColors,
                            enabled = false,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Bar",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.WAVY && !squigglySlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.WAVY)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.5f
                        WavySlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                                    
                            onValueChange = {  },
                            colors = sliderPreviewColors,
                            modifier = Modifier.weight(1f),
                            isPlaying = true,
                            enabled = false
                        )
                        Text(
                            text = stringResource(R.string.wavy),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.SLIM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.SLIM)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.65f
                        Slider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                                    
                            onValueChange = {  },
                            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                            track = { sliderState ->
                                PlayerSliderTrack(
                                    sliderState = sliderState,
                                    colors = sliderPreviewColors
                                )
                            },
                            colors = sliderPreviewColors,
                            enabled = false,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = stringResource(R.string.slim),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.WAVY && squigglySlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.WAVY)
                                onSquigglySliderChange(true)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.5f
                        SquigglySlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                                    
                            onValueChange = {  },
                            modifier = Modifier.weight(1f),
                            enabled = false,
                            colors = sliderPreviewColors,
                            isPlaying = true,
                        )
                        Text(
                            text = stringResource(R.string.squiggly),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Vista previa en vivo (parte 1, 30-11): en la seccion del reproductor queda fija arriba y la lista corre debajo.
    // Los estilos de fondo van a su lado, para ver el cambio al instante; por eso ese renglon sale de la lista.
    val conVistaPrevia = seccion == "reproductor" && highlightKey == null
    // Parte 2 (30-11): en «Tema y colores», el Inicio en pequeno con los cuatro modos al lado y la paleta debajo.
    val conVistaPreviaTema = seccion == "tema" && highlightKey == null
    // Parte 3 (30-11): Inicio y navegacion y Mini reproductor usan el mismo Inicio en pequeno, ya con su parte de abajo.
    val conVistaPreviaInicio = seccion == "inicio" && highlightKey == null
    val conVistaPreviaMini = seccion == "mini" && highlightKey == null
    // Parte 4 (30-11): en «Letras y Life Line», el reproductor con la letra abierta, o cerrada para ver Life Line.
    val conVistaPreviaLetras = seccion == "letras" && highlightKey == null
    var verLifeLine by rememberSaveable { mutableStateOf(false) }
    val conVistaPreviaAmbiente = seccion == "ambiente" && highlightKey == null
    val hayVistaFija = conVistaPrevia || conVistaPreviaTema || conVistaPreviaInicio || conVistaPreviaMini || conVistaPreviaLetras ||
        conVistaPreviaAmbiente
    val (barraFlotante, onBarraFlotanteChange) = rememberPreference(com.cglabs.lifemusic.constants.UseFloatingNavBarKey, defaultValue = false)
    val (modoDelTema, elegirModoDelTema) = rememberModoDelTema()
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
    ) {
    if (conVistaPrevia) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        VistaPreviaDelReproductor(
            navController = navController,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            OpcionDeVistaPrevia(stringResource(R.string.reproductor_gota), elegida = reproductorGota) {
                onReproductorGotaChange(true)
            }
            availableBackgroundStyles.forEach { estilo ->
                OpcionDeVistaPrevia(nombreDelFondo(estilo), elegida = !reproductorGota && playerBackground == estilo) {
                    onReproductorGotaChange(false)
                    onPlayerBackgroundChange(estilo)
                }
            }
        }
    }
    if (conVistaPreviaTema) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        VistaPreviaDeInicio(
            navController = navController,
            snackbarHostState = snackbarHostState,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            listOf(
                ModoDelTema.SISTEMA to R.string.tema_modo_sistema,
                ModoDelTema.CLARO to R.string.tema_modo_claro,
                ModoDelTema.OSCURO to R.string.tema_modo_oscuro,
                ModoDelTema.AMOLED to R.string.tema_modo_amoled,
            ).forEach { (modo, nombre) ->
                OpcionDeVistaPrevia(stringResource(nombre), elegida = modoDelTema == modo) { elegirModoDelTema(modo) }
            }
        }
    }
    if (conVistaPreviaInicio) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        VistaPreviaDeInicio(
            navController = navController,
            snackbarHostState = snackbarHostState,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            EncabezadoDeOpciones(stringResource(R.string.vista_barra_de_abajo))
            OpcionDeVistaPrevia(stringResource(R.string.vista_barra_clasica), elegida = !barraFlotante) { onBarraFlotanteChange(false) }
            OpcionDeVistaPrevia(stringResource(R.string.vista_barra_flotante), elegida = barraFlotante) { onBarraFlotanteChange(true) }
            EncabezadoDeOpciones(stringResource(R.string.grid_cell_size))
            OpcionDeVistaPrevia(stringResource(R.string.big), elegida = gridItemSize == GridItemSize.BIG) { onGridItemSizeChange(GridItemSize.BIG) }
            OpcionDeVistaPrevia(stringResource(R.string.small), elegida = gridItemSize == GridItemSize.SMALL) { onGridItemSizeChange(GridItemSize.SMALL) }
        }
    }
    if (conVistaPreviaLetras) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        VistaPreviaDelReproductor(
            navController = navController,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            letraAbierta = !verLifeLine,
        ) {
            EncabezadoDeOpciones(stringResource(R.string.vista_ver))
            OpcionDeVistaPrevia(stringResource(R.string.lyrics), elegida = !verLifeLine) { verLifeLine = false }
            OpcionDeVistaPrevia(stringResource(R.string.life_line), elegida = verLifeLine) { verLifeLine = true }
            EncabezadoDeOpciones(stringResource(R.string.lyrics_text_position))
            listOf(
                LyricsPosition.LEFT to R.string.left,
                LyricsPosition.CENTER to R.string.center,
                LyricsPosition.RIGHT to R.string.right,
            ).forEach { (posicion, nombre) ->
                OpcionDeVistaPrevia(stringResource(nombre), elegida = lyricsPosition == posicion) {
                    onLyricsPositionChange(posicion)
                    verLifeLine = false
                }
            }
        }
    }
    if (conVistaPreviaAmbiente) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        VistaPreviaDelAmbiente(
            navController = navController,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            Column(Modifier.weight(1f)) {
                EncabezadoDeOpciones(stringResource(R.string.ambient_controls_style))
                AmbienteControlesEstilo.entries.forEach { estilo ->
                    OpcionDeVistaPrevia(
                        stringResource(
                            when (estilo) {
                                AmbienteControlesEstilo.CORTE -> R.string.ambient_controls_style_cut
                                AmbienteControlesEstilo.SUAVE -> R.string.ambient_controls_style_soft
                                AmbienteControlesEstilo.LIMPIO -> R.string.ambient_controls_style_clean
                            }
                        ),
                        elegida = ambienteControlesEstilo == estilo,
                    ) {
                        onAmbienteControlesEstiloChange(estilo)
                        // Elegir un estilo es querer verlos: si estaban apagados, se prenden.
                        if (!ambienteControles) onAmbienteControlesChange(true)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                EncabezadoDeOpciones(stringResource(R.string.ambient_volume_indicator))
                AmbienteIndicadorVolumen.entries.forEach { indicador ->
                    OpcionDeVistaPrevia(nombreIndicador(indicador), elegida = ambienteIndicadorVolumen == indicador) {
                        onAmbienteIndicadorVolumenChange(indicador)
                    }
                }
            }
        }
    }
    if (conVistaPreviaMini) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        VistaPreviaDeInicio(
            navController = navController,
            snackbarHostState = snackbarHostState,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        ) {
            availableMiniPlayerBackgroundStyles.forEach { estilo ->
                OpcionDeVistaPrevia(nombreDelFondo(estilo), elegida = miniPlayerBackground == estilo) { onMiniPlayerBackgroundChange(estilo) }
            }
        }
    }
    Column(
        Modifier
            .weight(1f)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
    ) {
        if (!hayVistaFija) {
            Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        }

        Spacer(modifier = Modifier.height(if (hayVistaFija) 8.dp else 16.dp))

        // Plan del 27-10: sin seccion, la categoria muestra sus subcategorias.
        if (seccion == null && highlightKey == null) {
            IndiceDeAjustes(scrollState, SECCIONES_APARIENCIA) { navController.navigate("settings/appearance?seccion=$it") }
        }
        if (ver("tema")) {
        if (conVistaPreviaTema) {
            // La paleta vivia en otra pantalla (Tema); aqui queda junto a la vista previa (fusionar antes de agregar).
            Text(
                text = stringResource(R.string.color_palette),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
            PaletaDeColores()
            Spacer(Modifier.height(16.dp))
        }
        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.theme),
            items = buildList {






















                // 2.0 · El ícono de la app (CG, 28-10): elegir entre las seis versiones del logo.
                // Reemplaza al interruptor del ícono clásico de la hoja verde.
                add(
                    Material3SettingsItem(
                        isHighlighted = (highlightKey == stringResource(R.string.icono_de_la_app)),
                        icon = painterResource(R.drawable.ic_launcher_mono_pulso),
                        title = { Text(stringResource(R.string.icono_de_la_app)) },
                        description = { Text(stringResource(iconoActual.nombre)) },
                        onClick = { verSelectorDeIcono = true }
                    )
                )
                if (!conVistaPreviaTema) add(
                    Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.theme)),
                        icon = painterResource(R.drawable.palette),
                        title = { Text(stringResource(R.string.theme)) },
                        description = { Text(stringResource(R.string.theme_desc)) },
                        onClick = { navController.navigate("settings/appearance/theme") }
                    )
                )
                                add(
                    Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.enable_high_refresh_rate)),
                        icon = painterResource(R.drawable.speed),
                        title = { Text(stringResource(R.string.enable_high_refresh_rate)) },
                        description = { Text(stringResource(R.string.enable_high_refresh_rate_desc)) },
                        trailingContent = {
                            Switch(
                                checked = enableHighRefreshRate,
                                onCheckedChange = onEnableHighRefreshRateChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (enableHighRefreshRate) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onEnableHighRefreshRateChange(!enableHighRefreshRate) }
                    )
                )
                
                
                if (!isUsingCustomColor) {
                    add(
                        Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.enable_dynamic_theme)),
                            icon = painterResource(R.drawable.palette),
                            title = { Text(stringResource(R.string.enable_dynamic_theme)) },
                            description = { Text(stringResource(R.string.enable_dynamic_theme_desc)) },
                            trailingContent = {
                                Switch(
                                    checked = dynamicTheme,
                                    onCheckedChange = onDynamicThemeChange,
                                    thumbContent = {
                                        Icon(
                                            painter = painterResource(
                                                id = if (dynamicTheme) R.drawable.check else R.drawable.close
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize)
                                        )
                                    }
                                )
                            },
                            onClick = { onDynamicThemeChange(!dynamicTheme) }
                        )
                    )
                }

                // Va en Tema y no en un grupo propio: es identidad de la app, del
                // mismo orden que el color dinamico o el fondo negro.
                add(
                    Material3SettingsItem(
                        isHighlighted = (highlightKey == stringResource(R.string.brand_title_alternate)),
                        icon = painterResource(R.drawable.sparks),
                        title = { Text(stringResource(R.string.brand_title_alternate)) },
                        description = { Text(stringResource(R.string.brand_title_alternate_desc)) },
                        trailingContent = {
                            Switch(
                                checked = brandTitleAlternate,
                                onCheckedChange = onBrandTitleAlternateChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (brandTitleAlternate) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onBrandTitleAlternateChange(!brandTitleAlternate) }
                    )
                )
                // Saludo de entrada: la voz de Life Line en la puerta. Va junto a la
                // marca alterna porque son de la misma familia: cosas propias que se
                // pueden apagar.
                add(
                    Material3SettingsItem(
                        isHighlighted = (highlightKey == stringResource(R.string.greeting_enabled)),
                        icon = painterResource(R.drawable.chat_msg),
                        title = { Text(stringResource(R.string.greeting_enabled)) },
                        description = { Text(stringResource(R.string.greeting_enabled_desc)) },
                        trailingContent = {
                            Switch(
                                checked = greetingEnabled,
                                onCheckedChange = onGreetingEnabledChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (greetingEnabled) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onGreetingEnabledChange(!greetingEnabled) }
                    )
                )
                // 2.0 · Barra Aurora en vista previa: se prende para probarla y se apaga
                // para volver a la barra de siempre.
                add(
                    Material3SettingsItem(
                        isHighlighted = (highlightKey == stringResource(R.string.aurora_activa)),
                        icon = painterResource(R.drawable.gradient),
                        title = { Text(stringResource(R.string.aurora_activa)) },
                        description = { Text(stringResource(R.string.aurora_activa_desc)) },
                        trailingContent = {
                            Switch(
                                checked = auroraActiva,
                                onCheckedChange = onAuroraActivaChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (auroraActiva) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onAuroraActivaChange(!auroraActiva) }
                    )
                )
                // 2.0 · Estudio en vista previa: la fila en el menu de la foto y su pantalla.
                add(
                    Material3SettingsItem(
                        isHighlighted = (highlightKey == stringResource(R.string.estudio_activo)),
                        icon = painterResource(R.drawable.estudio_deslizadores),
                        title = { Text(stringResource(R.string.estudio_activo)) },
                        description = { Text(stringResource(R.string.estudio_activo_desc)) },
                        trailingContent = {
                            Switch(
                                checked = estudioActivo,
                                onCheckedChange = onEstudioActivoChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (estudioActivo) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onEstudioActivoChange(!estudioActivo) }
                    )
                )
            }
        )
        }

        

        Spacer(modifier = Modifier.height(16.dp))

        if (ver("mini") && !conVistaPreviaMini) {
        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(id = R.string.mini_player),
            items = buildList {
                add(
                    Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.miniplayer_background_style)),
                        icon = painterResource(R.drawable.dock_to_top),
                        title = { Text(stringResource(R.string.miniplayer_background_style)) },
                        description = {
                            Text(
                                when (miniPlayerBackground) {
                                    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                                    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                                    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                                    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
                                    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                                    PlayerBackgroundStyle.LIQUID_GLASS -> stringResource(R.string.player_background_liquid_glass)
                                    else -> stringResource(R.string.follow_theme)
                                }
                            )
                        },
                        onClick = { showMiniPlayerBackgroundDialog = true }
                    )
                )
            }
        )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val (thumbnailCornerRadius, onThumbnailCornerRadiusChange) = rememberPreference(
            ThumbnailCornerRadiusKey,
            defaultValue = 3f
        )
        
        var showSensitivityDialog by rememberSaveable { mutableStateOf(false) }
        var showThumbnailCornerRadiusDialog by rememberSaveable { mutableStateOf(false) }

        Spacer(modifier = Modifier.height(16.dp))

        if (ver("reproductor")) {
        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.player),
            items = listOfNotNull(
                Material3SettingsItem(
    isHighlighted = (highlightKey == "Apple Music Inspired"),
                    icon = painterResource(R.drawable.apple_music_me),
                    title = { Text("Apple Music Inspired") },
                    trailingContent = {
                        Switch(
                            checked = !useNewPlayerDesign,
                            onCheckedChange = { isChecked ->
                                onUseNewPlayerDesignChange(!isChecked)
                                if (isChecked) {
                                    onReproductorGotaChange(false)
                                    onPlayerBackgroundChange(PlayerBackgroundStyle.APPLE_MUSIC)
                                }
                            },
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (!useNewPlayerDesign) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { 
                        val newAppleMusicInspired = useNewPlayerDesign
                        onUseNewPlayerDesignChange(!newAppleMusicInspired)
                        if (newAppleMusicInspired) {
                            onReproductorGotaChange(false)
                            onPlayerBackgroundChange(PlayerBackgroundStyle.APPLE_MUSIC)
                        }
                    }
                ),
                if (!useNewPlayerDesign) Material3SettingsItem(
    isHighlighted = (highlightKey == "Hide volume slider"),
                    icon = painterResource(R.drawable.linear_scale),
                    title = { Text("Hide volume slider") },
                    description = { Text("Hide the volume slider on the Apple Music player") },
                    trailingContent = {
                        Switch(
                            checked = hidePlayerSlider,
                            onCheckedChange = onHidePlayerSliderChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (hidePlayerSlider) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onHidePlayerSliderChange(!hidePlayerSlider) }
                ) else null,
                if (!conVistaPrevia) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.player_background_style) || highlightKey == stringResource(R.string.reproductor_gota)),
                    icon = painterResource(R.drawable.gradient),
                    title = { Text(stringResource(R.string.player_background_style)) },
                    description = {
                        Text(
                            if (reproductorGota) stringResource(R.string.reproductor_gota) else nombreDelFondo(playerBackground)
                        )
                    },
                    onClick = { 
                        showPlayerBackgroundDialog = true 
                    }
                ) else null,
                if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.hide_player_thumbnail)),
                    icon = painterResource(R.drawable.hide_image),
                    title = { Text(stringResource(R.string.hide_player_thumbnail)) },
                    description = { Text(stringResource(R.string.hide_player_thumbnail_desc)) },
                    trailingContent = {
                        Switch(
                            checked = hidePlayerThumbnail,
                            onCheckedChange = onHidePlayerThumbnailChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (hidePlayerThumbnail) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onHidePlayerThumbnailChange(!hidePlayerThumbnail) }
                ) else null,
                if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.thumbnail_corner_radius)),
                    icon = painterResource(R.drawable.image),
                    title = { Text(stringResource(R.string.thumbnail_corner_radius)) },
                    description = { Text(stringResource(R.string.thumbnail_corner_radius_desc)) },
                    trailingContent = {
                        Text(
                            text = "${thumbnailCornerRadius.roundToInt()}dp",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showThumbnailCornerRadiusDialog = true }
                ) else null,
                if (playerBackground != PlayerBackgroundStyle.APPLE_MUSIC) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.crop_album_art)),
                    icon = painterResource(R.drawable.crop),
                    title = { Text(stringResource(R.string.crop_album_art)) },
                    description = { Text(stringResource(R.string.crop_album_art_desc)) },
                    trailingContent = {
                        Switch(
                            checked = cropAlbumArt,
                            onCheckedChange = onCropAlbumArtChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (cropAlbumArt) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onCropAlbumArtChange(!cropAlbumArt) }
                ) else null,
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.player_buttons_style)),
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.player_buttons_style)) },
                    description = {
                        Text(
                            when (playerButtonsStyle) {
                                PlayerButtonsStyle.DEFAULT -> stringResource(R.string.default_style)
                                PlayerButtonsStyle.PRIMARY -> stringResource(R.string.primary_color_style)
                                PlayerButtonsStyle.TERTIARY -> stringResource(R.string.tertiary_color_style)
                            }
                        )
                    },
                    onClick = { showPlayerButtonsStyleDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.player_slider_style)),
                    icon = painterResource(R.drawable.sliders),
                    title = { Text(stringResource(R.string.player_slider_style)) },
                    description = {
                        Text(
                            when (sliderStyle) {
                                SliderStyle.DEFAULT -> "Bar"
                                SliderStyle.WAVY -> if (squigglySlider) stringResource(R.string.squiggly) else stringResource(
                                    R.string.wavy
                                )
                                SliderStyle.SLIM -> stringResource(R.string.slim)
                            }
                        )
                    },
                    onClick = { showSliderOptionDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.enable_swipe_thumbnail)),
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.enable_swipe_thumbnail)) },
                    description = { Text(stringResource(R.string.enable_swipe_thumbnail_desc)) },
                    trailingContent = {
                        Switch(
                            checked = swipeThumbnail,
                            onCheckedChange = onSwipeThumbnailChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeThumbnail) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeThumbnailChange(!swipeThumbnail) }
                ),
                // 15-12 · Vuelve aquí: desde el 27-10 solo estaba en Estudio, que lo esconde en gama baja, y
                // justo ahí ModoLigero lo apaga. No había cómo prenderlo.
                Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.echomusic_canvas)),
                    icon = painterResource(R.drawable.ic_canvas),
                    title = { Text(stringResource(R.string.echomusic_canvas)) },
                    description = { Text(stringResource(R.string.echomusic_canvas_desc)) },
                    trailingContent = {
                        Switch(
                            checked = canvasThumbnailAnimation,
                            onCheckedChange = onCanvasThumbnailAnimationChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (canvasThumbnailAnimation) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onCanvasThumbnailAnimationChange(!canvasThumbnailAnimation) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.rotating_thumbnail)),
                    icon = painterResource(R.drawable.image),
                    title = { Text(stringResource(R.string.rotating_thumbnail)) },
                    description = { Text(stringResource(R.string.rotating_thumbnail_desc)) },
                    trailingContent = {
                        Switch(
                            checked = rotatingThumbnail,
                            onCheckedChange = onRotatingThumbnailChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (rotatingThumbnail) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onRotatingThumbnailChange(!rotatingThumbnail) }
                ),
                // Show comment button hidden
                /* Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.show_comment_button)),
                    icon = painterResource(R.drawable.chat_msg),
                    title = { Text(stringResource(R.string.show_comment_button)) },
                    description = { Text(stringResource(R.string.show_comment_button_description)) },
                    trailingContent = {
                        Switch(
                            checked = showCommentButton,
                            onCheckedChange = onShowCommentButtonChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showCommentButton) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowCommentButtonChange(!showCommentButton) }
                ), */
                Material3SettingsItem(
    isHighlighted = (highlightKey == "Show codec on player"),
                    icon = painterResource(R.drawable.info),
                    title = { Text("Show codec on player") },
                    description = { Text("Display audio codec information below the timeline") },
                    trailingContent = {
                        Switch(
                            checked = showCodecOnPlayer,
                            onCheckedChange = onShowCodecOnPlayerChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showCodecOnPlayer) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                ),
                if (swipeThumbnail) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.swipe_sensitivity)),
                    icon = painterResource(R.drawable.tune),
                    title = { Text(stringResource(R.string.swipe_sensitivity)) },
                    description = {
                        Text(
                            stringResource(
                                R.string.sensitivity_percentage,
                                (swipeSensitivity * 100).roundToInt()
                            )
                        )
                    },
                    onClick = { showSensitivityDialog = true }
                ) else null
            )
        )
        }

        if (showSensitivityDialog) {
            var tempSensitivity by remember { mutableFloatStateOf(swipeSensitivity) }

            DefaultDialog(
                onDismiss = {
                    tempSensitivity = swipeSensitivity
                    showSensitivityDialog = false
                },
                buttons = {
                    TextButton(
                        onClick = {
                            tempSensitivity = 0.73f
                        }
                    ) {
                        Text(stringResource(R.string.reset))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(
                        onClick = {
                            tempSensitivity = swipeSensitivity
                            showSensitivityDialog = false
                        }
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    TextButton(
                        onClick = {
                            onSwipeSensitivityChange(tempSensitivity)
                            showSensitivityDialog = false
                        }
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.swipe_sensitivity),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Text(
                        text = stringResource(
                            R.string.sensitivity_percentage,
                            (tempSensitivity * 100).roundToInt()
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Slider(
                        value = tempSensitivity,
                        onValueChange = { tempSensitivity = it },
                        valueRange = 0f..1f,
                                    
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (showThumbnailCornerRadiusDialog) {
            ThumbnailCornerRadiusModal(
                initialRadius = thumbnailCornerRadius,
                onDismiss = { showThumbnailCornerRadiusDialog = false },
                onRadiusSelected = { radius ->
                    onThumbnailCornerRadiusChange(radius)
                    showThumbnailCornerRadiusDialog = false
                }
            )
        }

        

        Spacer(modifier = Modifier.height(16.dp))

        if (ver("letras")) {
        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.lyrics),
            items = listOfNotNull(
                if (!conVistaPreviaLetras) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_text_position)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_text_position)) },
                    description = {
                        Text(
                            when (lyricsPosition) {
                                LyricsPosition.LEFT -> stringResource(R.string.left)
                                LyricsPosition.CENTER -> stringResource(R.string.center)
                                LyricsPosition.RIGHT -> stringResource(R.string.right)
                            }
                        )
                    },
                    onClick = { showLyricsPositionDialog = true }
                ) else null,
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_animation_style)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_animation_style)) },
                    description = {
                        Text(
                            when (lyricsAnimationStyle) {
                                LyricsAnimationStyle.NONE -> stringResource(R.string.none)
                                LyricsAnimationStyle.FADE -> stringResource(R.string.fade)
                                LyricsAnimationStyle.GLOW -> stringResource(R.string.glow)
                                LyricsAnimationStyle.SLIDE -> stringResource(R.string.slide)
                                LyricsAnimationStyle.KARAOKE -> stringResource(R.string.karaoke)
                                LyricsAnimationStyle.echomusic_1 -> stringResource(R.string.echomusic_1)
                                LyricsAnimationStyle.APPLE -> stringResource(R.string.apple_music_style)
                                LyricsAnimationStyle.APPLE_V2 -> stringResource(R.string.apple_music_style_letter)
                                LyricsAnimationStyle.LYRICS_V2 -> stringResource(R.string.lyrics_v2_fluid)
                                LyricsAnimationStyle.METRO_LYRICS -> stringResource(R.string.lyrics_animation_metro)
                            }
                        )
                    },
                    onClick = { showLyricsAnimationStyleDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_glow_effect)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_glow_effect)) },
                    description = { Text(stringResource(R.string.lyrics_glow_effect_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lyricsGlowEffect,
                            onCheckedChange = onLyricsGlowEffectChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsGlowEffect) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsGlowEffectChange(!lyricsGlowEffect) }
                ),
                if (lyricsAnimationStyle == LyricsAnimationStyle.echomusic_1) {
                    Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.apple_music_lyrics_blur)),
                        icon = painterResource(R.drawable.lyrics),
                        title = { Text(stringResource(R.string.apple_music_lyrics_blur)) },
                        description = { Text(stringResource(R.string.apple_music_lyrics_blur_desc)) },
                        trailingContent = {
                            Switch(
                                checked = appleMusicLyricsBlur,
                                onCheckedChange = onAppleMusicLyricsBlurChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (appleMusicLyricsBlur) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onAppleMusicLyricsBlurChange(!appleMusicLyricsBlur) }
                    )
                } else null,
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.standard_lyrics_blur)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.standard_lyrics_blur)) },
                    description = { Text(stringResource(R.string.apple_music_lyrics_blur_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lyricsStandardBlur,
                            onCheckedChange = onLyricsStandardBlurChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsStandardBlur) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsStandardBlurChange(!lyricsStandardBlur) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_text_size)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_text_size)) },
                    description = { Text("${lyricsTextSize.roundToInt()} sp") },
                    onClick = { showLyricsTextSizeDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_line_spacing)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_line_spacing)) },
                    description = { Text("${String.format("%.1f", lyricsLineSpacing)}x") },
                    onClick = { showLyricsLineSpacingDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_click_change)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_click_change)) },
                    description = { Text(stringResource(R.string.lyrics_click_change_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lyricsClick,
                            onCheckedChange = onLyricsClickChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsClick) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsClickChange(!lyricsClick) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_auto_scroll)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_auto_scroll)) },
                    description = { Text(stringResource(R.string.lyrics_auto_scroll_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lyricsScroll,
                            onCheckedChange = onLyricsScrollChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsScroll) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsScrollChange(!lyricsScroll) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_swipe_to_change_song)),
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.lyrics_swipe_to_change_song)) },
                    description = { Text(stringResource(R.string.lyrics_swipe_to_change_song_desc)) },
                    trailingContent = {
                        Switch(
                            checked = swipeLyrics,
                            onCheckedChange = onSwipeLyricsChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeLyrics) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeLyricsChange(!swipeLyrics) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.lyrics_thumbnail_play_pause)),
                    icon = painterResource(R.drawable.play),
                    title = { Text(stringResource(R.string.lyrics_thumbnail_play_pause)) },
                    description = { Text(stringResource(R.string.lyrics_thumbnail_play_pause_desc)) },
                    trailingContent = {
                        Switch(
                            checked = enableLyricsThumbnailPlayPause,
                            onCheckedChange = onEnableLyricsThumbnailPlayPauseChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (enableLyricsThumbnailPlayPause) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onEnableLyricsThumbnailPlayPauseChange(!enableLyricsThumbnailPlayPause) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.hide_status_bar_on_fullscreen)),
                    icon = painterResource(R.drawable.fullscreen),
                    title = { Text(stringResource(R.string.hide_status_bar_on_fullscreen)) },
                    description = { Text(stringResource(R.string.hide_status_bar_on_fullscreen_desc)) },
                    trailingContent = {
                        Switch(
                            checked = hideStatusBarOnFullscreen,
                            onCheckedChange = onHideStatusBarOnFullscreenChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (hideStatusBarOnFullscreen) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onHideStatusBarOnFullscreenChange(!hideStatusBarOnFullscreen) }
                )
            )
        )
        }

        

        Spacer(modifier = Modifier.height(16.dp))

        if (ver("letras")) {
        Material3SettingsGroup(
            scrollState = scrollState,
            title = stringResource(R.string.life_line),
            items = listOfNotNull(
                Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.life_line)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.life_line)) },
                    description = { Text(stringResource(R.string.life_line_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lifeLineEnabled,
                            onCheckedChange = onLifeLineEnabledChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lifeLineEnabled) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLifeLineEnabledChange(!lifeLineEnabled) }
                ),
                if (lifeLineEnabled) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.life_line_highlight)),
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.life_line_highlight)) },
                    description = {
                        Text(
                            when (lifeLineHighlight) {
                                LifeLineHighlight.DYNAMIC -> stringResource(R.string.life_line_highlight_dynamic)
                                LifeLineHighlight.WHITE -> stringResource(R.string.life_line_highlight_white)
                                LifeLineHighlight.ACCENT_EDGE -> stringResource(R.string.life_line_highlight_edge)
                                LifeLineHighlight.CUSTOM -> stringResource(R.string.life_line_highlight_custom)
                            }
                        )
                    },
                    onClick = { showLifeLineHighlightDialog = true }
                ) else null,
                // Solo tiene sentido ofrecer el color cuando el modo elegido es
                // el personalizado: en los demas el tono lo decide el tema o la
                // caratula, y un selector ahi seria un boton que no hace nada.
                if (lifeLineEnabled && lifeLineHighlight == LifeLineHighlight.CUSTOM) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.life_line_custom_color)),
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.life_line_custom_color)) },
                    description = { Text(stringResource(R.string.life_line_custom_color_desc)) },
                    trailingContent = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(lifeLineCustomColor))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                        )
                    },
                    onClick = { showLifeLineCustomColorDialog = true }
                ) else null,
                if (lifeLineEnabled) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.life_line_translation)),
                    icon = painterResource(R.drawable.translate),
                    title = { Text(stringResource(R.string.life_line_translation)) },
                    description = { Text(stringResource(R.string.life_line_translation_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lifeLineTranslation,
                            onCheckedChange = onLifeLineTranslationChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lifeLineTranslation) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLifeLineTranslationChange(!lifeLineTranslation) }
                ) else null,
            )
        )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Modo ambiente: tres decisiones de CG (18-09-2026), cada una con su
        // interruptor. Apagadas, la pantalla vuelve a ser la heredada.
        if (ver("ambiente")) {
        Material3SettingsGroup(
            scrollState = scrollState,
            title = stringResource(R.string.ambient_mode),
            items = listOfNotNull(
                Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_canvas)),
                    icon = painterResource(R.drawable.ic_canvas),
                    title = { Text(stringResource(R.string.ambient_canvas)) },
                    description = { Text(stringResource(R.string.ambient_canvas_desc)) },
                    trailingContent = {
                        Switch(
                            checked = ambienteCanvas,
                            onCheckedChange = onAmbienteCanvasChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (ambienteCanvas) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAmbienteCanvasChange(!ambienteCanvas) }
                ),
                Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_volume_zone)),
                    icon = painterResource(R.drawable.volume_up),
                    title = { Text(stringResource(R.string.ambient_volume_zone)) },
                    description = {
                        Text(
                            when (ambienteZonaVolumen) {
                                AmbienteZonaVolumen.DERECHA -> stringResource(R.string.ambient_volume_zone_right)
                                AmbienteZonaVolumen.IZQUIERDA -> stringResource(R.string.ambient_volume_zone_left)
                                AmbienteZonaVolumen.DESACTIVADA -> stringResource(R.string.ambient_volume_zone_off)
                            }
                        )
                    },
                    onClick = { showAmbienteZonaDialog = true }
                ),
                if (ambienteZonaVolumen != AmbienteZonaVolumen.DESACTIVADA && !conVistaPreviaAmbiente) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_volume_indicator)),
                    icon = painterResource(R.drawable.volume_down),
                    title = { Text(stringResource(R.string.ambient_volume_indicator)) },
                    description = { Text(nombreIndicador(ambienteIndicadorVolumen)) },
                    onClick = { showAmbienteIndicadorDialog = true }
                ) else null,
                Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_controls)),
                    icon = painterResource(R.drawable.play),
                    title = { Text(stringResource(R.string.ambient_controls)) },
                    description = { Text(stringResource(R.string.ambient_controls_desc)) },
                    trailingContent = {
                        Switch(
                            checked = ambienteControles,
                            onCheckedChange = onAmbienteControlesChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (ambienteControles) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAmbienteControlesChange(!ambienteControles) }
                ),
                if (ambienteControles && !conVistaPreviaAmbiente) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_controls_style)),
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.ambient_controls_style)) },
                    description = {
                        Text(
                            when (ambienteControlesEstilo) {
                                AmbienteControlesEstilo.CORTE -> stringResource(R.string.ambient_controls_style_cut)
                                AmbienteControlesEstilo.SUAVE -> stringResource(R.string.ambient_controls_style_soft)
                                AmbienteControlesEstilo.LIMPIO -> stringResource(R.string.ambient_controls_style_clean)
                            }
                        )
                    },
                    onClick = { showAmbienteEstiloDialog = true }
                ) else null,
                if (ambienteControles) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_controls_seconds)),
                    icon = painterResource(R.drawable.linear_scale),
                    title = { Text(stringResource(R.string.ambient_controls_seconds)) },
                    description = {
                        Column {
                            Text(stringResource(R.string.ambient_controls_seconds_value, ambienteControlesSegundos))
                            Slider(
                                value = ambienteControlesSegundos.toFloat(),
                                onValueChange = { onAmbienteControlesSegundosChange(it.roundToInt()) },
                                valueRange = 2f..15f,
                                steps = 12
                            )
                        }
                    }
                ) else null,
                
                Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_rest)),
                    icon = painterResource(R.drawable.timer),
                    title = { Text(stringResource(R.string.ambient_rest)) },
                    description = { Text(stringResource(R.string.ambient_rest_desc)) },
                    trailingContent = {
                        Switch(
                            checked = ambienteReposo,
                            onCheckedChange = onAmbienteReposoChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (ambienteReposo) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAmbienteReposoChange(!ambienteReposo) }
                ),
                if (ambienteReposo) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_rest_seconds)),
                    icon = painterResource(R.drawable.linear_scale),
                    title = { Text(stringResource(R.string.ambient_rest_seconds)) },
                    description = {
                        Column {
                            Text(stringResource(R.string.ambient_rest_seconds_value, ambienteReposoSegundos))
                            Slider(
                                value = ambienteReposoSegundos.toFloat(),
                                onValueChange = { onAmbienteReposoSegundosChange(it.roundToInt()) },
                                valueRange = 15f..300f,
                                steps = 18
                            )
                        }
                    }
                ) else null,
                if (ambienteReposo) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_rest_lyrics)),
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.ambient_rest_lyrics)) },
                    description = { Text(stringResource(R.string.ambient_rest_lyrics_desc)) },
                    trailingContent = {
                        Switch(
                            checked = ambienteReposoLetra,
                            onCheckedChange = onAmbienteReposoLetraChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (ambienteReposoLetra) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAmbienteReposoLetraChange(!ambienteReposoLetra) }
                ) else null,
                if (ambienteReposo) Material3SettingsItem(
                    isHighlighted = (highlightKey == stringResource(R.string.ambient_rest_clock)),
                    icon = painterResource(R.drawable.timer),
                    title = { Text(stringResource(R.string.ambient_rest_clock)) },
                    description = { Text(stringResource(R.string.ambient_rest_clock_desc)) },
                    trailingContent = {
                        Switch(
                            checked = ambienteReposoReloj,
                            onCheckedChange = onAmbienteReposoRelojChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (ambienteReposoReloj) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onAmbienteReposoRelojChange(!ambienteReposoReloj) }
                ) else null,
            )
        )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (ver("inicio")) {
        Material3SettingsGroup(scrollState = scrollState,
            title = stringResource(R.string.misc),
            items = listOfNotNull(
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.default_open_tab)),
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.default_open_tab)) },
                    description = {
                        Text(
                            when (defaultOpenTab) {
                                NavigationTab.HOME -> stringResource(R.string.home)
                                NavigationTab.SEARCH -> stringResource(R.string.search)
                                NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                            }
                        )
                    },
                    onClick = { showDefaultOpenTabDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.default_lib_chips)),
                    icon = painterResource(R.drawable.tab),
                    title = { Text(stringResource(R.string.default_lib_chips)) },
                    description = {
                        Text(
                            when (defaultChip) {
                                LibraryFilter.SONGS -> stringResource(R.string.songs)
                                LibraryFilter.ARTISTS -> stringResource(R.string.artists)
                                LibraryFilter.ALBUMS -> stringResource(R.string.albums)
                                LibraryFilter.PLAYLISTS -> stringResource(R.string.playlists)
                                LibraryFilter.LIBRARY -> stringResource(R.string.filter_library)
                                LibraryFilter.LOCAL -> stringResource(R.string.filter_local)
                            }
                        )
                    },
                    onClick = { showDefaultChipDialog = true }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.swipe_song_to_add)),
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.swipe_song_to_add)) },
                    description = { Text(stringResource(R.string.swipe_song_to_add_desc)) },
                    trailingContent = {
                        Switch(
                            checked = swipeToSong,
                            onCheckedChange = onSwipeToSongChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeToSong) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeToSongChange(!swipeToSong) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.enable_haptics)),
                    icon = painterResource(R.drawable.vibration),
                    title = { Text(stringResource(R.string.enable_haptics)) },
                    description = { Text(stringResource(R.string.enable_haptics_desc)) },
                    trailingContent = {
                        Switch(
                            checked = enableHaptics,
                            onCheckedChange = onEnableHapticsChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (enableHaptics) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onEnableHapticsChange(!enableHaptics) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.swipe_song_to_remove)),
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.swipe_song_to_remove)) },
                    description = { Text(stringResource(R.string.swipe_song_to_remove_desc)) },
                    trailingContent = {
                        Switch(
                            checked = swipeToRemoveSong,
                            onCheckedChange = onSwipeToRemoveSongChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeToRemoveSong) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeToRemoveSongChange(!swipeToRemoveSong) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.listen_together_in_top_bar)),
                    icon = painterResource(R.drawable.group_outlined),
                    title = { Text(stringResource(R.string.listen_together_in_top_bar)) },
                    description = { Text(stringResource(R.string.listen_together_in_top_bar_desc)) },
                    trailingContent = {
                        Switch(
                            checked = listenTogetherInTopBar,
                            onCheckedChange = onListenTogetherInTopBarChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (listenTogetherInTopBar) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onListenTogetherInTopBarChange(!listenTogetherInTopBar) }
                ),
                if (!conVistaPreviaInicio) Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.grid_cell_size)),
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.grid_cell_size)) },
                    description = {
                        Text(
                            when (gridItemSize) {
                                GridItemSize.BIG -> stringResource(R.string.big)
                                GridItemSize.SMALL -> stringResource(R.string.small)
                            }
                        )
                    },
                    onClick = { showGridSizeDialog = true }
                ) else null,
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.display_density)),
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.display_density)) },
                    description = {
                        Text(DensityScale.fromValue(densityScale).label)
                    },
                    onClick = { showDensityScaleDialog = true }
                )
            )
        )
        }

        

        Spacer(modifier = Modifier.height(16.dp))

        if (ver("listas")) {
        Material3SettingsGroup(scrollState = scrollState, 
            title = stringResource(R.string.auto_playlists),
            items = listOf(
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.show_liked_playlist)),
                    icon = painterResource(R.drawable.favorite),
                    title = { Text(stringResource(R.string.show_liked_playlist)) },
                    description = { Text(stringResource(R.string.show_liked_playlist_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showLikedPlaylist,
                            onCheckedChange = onShowLikedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showLikedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowLikedPlaylistChange(!showLikedPlaylist) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.show_downloaded_playlist)),
                    icon = painterResource(R.drawable.offline),
                    title = { Text(stringResource(R.string.show_downloaded_playlist)) },
                    description = { Text(stringResource(R.string.show_downloaded_playlist_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showDownloadedPlaylist,
                            onCheckedChange = onShowDownloadedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showDownloadedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowDownloadedPlaylistChange(!showDownloadedPlaylist) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.action_exported)),
                    icon = painterResource(R.drawable.download),
                    title = { Text(stringResource(R.string.action_exported)) },
                    description = { Text(stringResource(R.string.action_exported_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showExportedPlaylist,
                            onCheckedChange = onShowExportedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showExportedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowExportedPlaylistChange(!showExportedPlaylist) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.show_top_playlist)),
                    icon = painterResource(R.drawable.trending_up),
                    title = { Text(stringResource(R.string.show_top_playlist)) },
                    description = { Text(stringResource(R.string.show_top_playlist_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showTopPlaylist,
                            onCheckedChange = onShowTopPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showTopPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowTopPlaylistChange(!showTopPlaylist) }
                ),
                Material3SettingsItem(
    isHighlighted = (highlightKey == stringResource(R.string.show_cached_playlist)),
                    icon = painterResource(R.drawable.cached),
                    title = { Text(stringResource(R.string.show_cached_playlist)) },
                    description = { Text(stringResource(R.string.show_cached_playlist_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showCachedPlaylist,
                            onCheckedChange = onShowCachedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showCachedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowCachedPlaylistChange(!showCachedPlaylist) }
                )
            )
        )
        }
        Spacer(modifier = Modifier.height(16.dp))
    
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)))
    }
    }

    TopAppBar(
        title = { Text(SECCIONES_APARIENCIA.firstOrNull { it.clave == seccion }?.let { stringResource(it.titulo) } ?: stringResource(R.string.appearance)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        }
    )
}

enum class DarkMode {
    ON,
    OFF,
    AUTO,
}

enum class NavigationTab {
    HOME,
    SEARCH,
    LIBRARY,
}

enum class LyricsPosition {
    LEFT,
    CENTER,
    RIGHT,
}

enum class PlayerTextAlignment {
    SIDED,
    CENTER,
}

@Composable
private fun nombreIndicador(i: AmbienteIndicadorVolumen): String = when (i) {
    AmbienteIndicadorVolumen.DESLIZANTE -> stringResource(R.string.ambient_volume_indicator_slide)
    AmbienteIndicadorVolumen.FIJO -> stringResource(R.string.ambient_volume_indicator_fixed)
    AmbienteIndicadorVolumen.OCULTO -> stringResource(R.string.ambient_volume_indicator_hidden)
}

/** El nombre de cada fondo del reproductor: uno solo para la lista, el dialogo y la vista previa. */
@Composable
private fun nombreDelFondo(estilo: PlayerBackgroundStyle): String = when (estilo) {
    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
    PlayerBackgroundStyle.APPLE_MUSIC -> stringResource(R.string.apple_music)
    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
    PlayerBackgroundStyle.LIQUID_GLASS -> stringResource(R.string.player_background_liquid_glass)
}
