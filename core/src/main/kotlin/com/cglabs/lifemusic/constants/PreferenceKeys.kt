

package com.cglabs.lifemusic.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.time.LocalDateTime
import java.time.ZoneOffset

import com.music.innertube.models.IpVersion

val IsFirstRunKey = booleanPreferencesKey("isFirstRun")
val DataSaverEnabledKey = booleanPreferencesKey("dataSaverEnabled")
val SpotifySpDcKey = stringPreferencesKey("spotify_sp_dc")
val SpotifySpKeyKey = stringPreferencesKey("spotify_sp_key")
val SpotifyAccountNameKey = stringPreferencesKey("spotify_account_name")
val SpotifyAccountAvatarUrlKey = stringPreferencesKey("spotify_account_avatar_url")
val SpotifyAccessTokenKey = stringPreferencesKey("spotify_access_token")
val SpotifyAccessTokenExpiresAtKey = longPreferencesKey("spotify_access_token_expires_at")
val EnableDynamicIconKey = booleanPreferencesKey("enableDynamicIcon")
val EnableLegacyIconKey = booleanPreferencesKey("enableLegacyIcon")
val EnableHighRefreshRateKey = booleanPreferencesKey("enableHighRefreshRate")
val EnableHapticsKey = booleanPreferencesKey("enableHaptics")
val DynamicThemeKey = booleanPreferencesKey("dynamicTheme")
val SelectedThemeColorKey = intPreferencesKey("selectedThemeColor")
val DarkModeKey = stringPreferencesKey("darkMode")
val PureBlackKey = booleanPreferencesKey("pureBlack")
val PureBlackMiniPlayerKey = booleanPreferencesKey("pureBlackMiniPlayer")
val MiniPlayerOutlineKey = booleanPreferencesKey("miniPlayerOutline")
val DensityScaleKey = floatPreferencesKey("density_scale_factor")
val CustomDensityScaleKey = floatPreferencesKey("custom_density_scale_value")

enum class DensityScale(val value: Float, val label: String) {
    NATIVE(1.0f, "Native (100%)"),
    SLIGHTLY_COMPACT(0.85f, "Slightly Compact (85%)"),
    COMPACT(0.75f, "Compact (75%)"),
    VERY_COMPACT(0.65f, "Very Compact (65%)"),
    ULTRA_COMPACT(0.55f, "Ultra Compact (55%)");

    companion object {
        fun fromValue(value: Float): DensityScale = entries.find { it.value == value } ?: NATIVE
    }
}

val DefaultOpenTabKey = stringPreferencesKey("defaultOpenTab")
val SlimNavBarKey = booleanPreferencesKey("slimNavBar")
val GridItemsSizeKey = stringPreferencesKey("gridItemSize")
val SliderStyleKey = stringPreferencesKey("sliderStyle")
val SquigglySliderKey = booleanPreferencesKey("squigglySlider")
val SwipeToSongKey = booleanPreferencesKey("SwipeToSong")
val SwipeToRemoveSongKey = booleanPreferencesKey("SwipeToRemoveSong")
val UseNewPlayerDesignKey = booleanPreferencesKey("useNewPlayerDesign")

/**
 * Valor por defecto de [UseNewPlayerDesignKey], declarado una sola vez.
 *
 * Ojo con el sentido: la pantalla de Ajustes lo presenta como «Apple Music
 * Inspired», y ese interruptor esta ENCENDIDO cuando esta clave vale FALSE. El
 * nombre de la clave viene del proyecto de origen y no se cambia para no romper
 * las preferencias ya guardadas; el sentido invertido se documenta aqui y no
 * se vuelve a deducir en cada pantalla.
 *
 * FALSE = Apple Music Inspired encendido de serie, que es lo que CG pidio para
 * toda instalacion nueva. Estaba escrito a mano en cuatro sitios, todos en
 * TRUE: Apple Music Inspired apagado para quien acababa de instalar, y solo
 * encendido para quien lo activaba a mano. Misma leccion que
 * [PlayerBackgroundStyleDefault].
 */
val UseNewPlayerDesignDefault = false

/** 2.1.x · El reproductor «Gota» (24-11): la caratula cae como una gota y el bombo mueve el agua. Apagado de fabrica. */
val ReproductorGotaKey = booleanPreferencesKey("reproductorGota")
val UseNewMiniPlayerDesignKey = booleanPreferencesKey("useNewMiniPlayerDesign")
val ShowCodecOnPlayerKey = booleanPreferencesKey("showCodecOnPlayer")
val HidePlayerSliderKey = booleanPreferencesKey("hidePlayerSlider")
val HidePlayerThumbnailKey = booleanPreferencesKey("hidePlayerThumbnail")
val ThumbnailCornerRadiusKey = floatPreferencesKey("thumbnailCornerRadius")
val CropAlbumArtKey = booleanPreferencesKey("cropAlbumArt")
val SeekExtraSeconds = booleanPreferencesKey("seekExtraSeconds")
val PauseOnMute = booleanPreferencesKey("pauseOnMute")

/** 2.3.0 · Mantener volumen +/− con la pantalla apagada cambia de canción. Apagado: el botón de silencio sigue funcionando. */
val CambiarConVolumenKey = booleanPreferencesKey("cambiarConVolumen")

/** 2.3.0 · «Esto no va conmigo»: cada valor es id + tabulador + nombre visible. */
val NoVaConmigoCancionesKey = stringSetPreferencesKey("noVaConmigoCanciones")
val NoVaConmigoArtistasKey = stringSetPreferencesKey("noVaConmigoArtistas")
val NoVaConmigoAlbumesKey = stringSetPreferencesKey("noVaConmigoAlbumes")
val ResumeOnBluetoothConnectKey = booleanPreferencesKey("resumeOnBluetoothConnect")
val KeepScreenOn = booleanPreferencesKey("keepScreenOn")
val DeveloperModeKey = booleanPreferencesKey("developerMode")

enum class SliderStyle {
    DEFAULT,
    WAVY,
    SLIM
}

const val SYSTEM_DEFAULT = "SYSTEM_DEFAULT"
val AppLanguageKey = stringPreferencesKey("appLanguage")
val ContentLanguageKey = stringPreferencesKey("contentLanguage")
val ContentCountryKey = stringPreferencesKey("contentCountry")
val SuggestionRegionKey = stringPreferencesKey("suggestionRegion")
val EnableKugouKey = booleanPreferencesKey("enableKugou")
val EnableLrcLibKey = booleanPreferencesKey("enableLrclib")
val EnableBetterLyricsKey = booleanPreferencesKey("enableBetterLyrics")
val EnableSimpMusicKey = booleanPreferencesKey("enableSimpMusic")
val EnableYouLyPlusKey = booleanPreferencesKey("enableYouLyPlus")
val EnablePaxsenixKey = booleanPreferencesKey("enablePaxsenix")
val HideExplicitKey = booleanPreferencesKey("hideExplicit")
val SponsorBlockEnabledKey = booleanPreferencesKey("sponsor_block_enabled")
val HideVideoSongsKey = booleanPreferencesKey("hideVideoSongs")
val HideYoutubeShortsKey = booleanPreferencesKey("hideYoutubeShorts")
val ShowArtistDescriptionKey = booleanPreferencesKey("showArtistDescription")
val ShowArtistSubscriberCountKey = booleanPreferencesKey("showArtistSubscriberCount")
val ShowMonthlyListenersKey = booleanPreferencesKey("showMonthlyListeners")
val ShowArtistVideoKey = booleanPreferencesKey("showArtistVideo")
val ShowArtistBackgroundVideoKey = booleanPreferencesKey("showArtistBackgroundVideo")
val ProxyEnabledKey = booleanPreferencesKey("proxyEnabled")
val ProxyUrlKey = stringPreferencesKey("proxyUrl")
val ProxyTypeKey = stringPreferencesKey("proxyType")
val ProxyUsernameKey = stringPreferencesKey("proxyUsername")
val ProxyPasswordKey = stringPreferencesKey("proxyPassword")
val YtmSyncKey = booleanPreferencesKey("ytmSync")
val SelectedYtmPlaylistsKey = stringPreferencesKey("selectedYtmPlaylists")

val ShowAudioFallbackToastKey = booleanPreferencesKey("show_audio_fallback_toast")
val AudioQualityKey = stringPreferencesKey("audioQuality")
val IpVersionKey = stringPreferencesKey("ipVersion")

/**
 * La calidad del audio al reproducir. Echo la habia dejado en una sola opcion
 * (OPUS = siempre la mas alta), sin mirar la red: con datos o con el hotspot del
 * telefono, y sobre todo en un radio de carro, eso alarga la carga y entrecorta.
 * Quien tenga guardado el viejo «OPUS» cae en [AUTO] (toEnum no lo encuentra y
 * usa el valor por defecto), que es lo que de verdad queria: que suene bien.
 */
enum class AudioQuality {
    /** Se adapta a la red: alta con Wi-Fi, normal con datos o hotspot, baja si la conexion va lenta. */
    AUTO,

    /** Opus ~160 kbps (itag 251): la mejor. */
    HIGH,

    /** Opus ~70 kbps (itag 250): en los parlantes de un carro casi no se distingue de la alta. */
    NORMAL,

    /** Opus ~50 kbps (itag 249): para señal floja o para ahorrar datos. */
    LOW,
}

val DownloadQualityKey = stringPreferencesKey("downloadQuality")

enum class DownloadQuality {
    YOUTUBE,
}

val AudioOffload = booleanPreferencesKey("enableOffload")

enum class PlaybackEngine {
    POTOKEN,
    BRAVEPIPE,
    AUTO,
}

val PlaybackEngineKey = stringPreferencesKey("playbackEngine")
val PersistentQueueKey = booleanPreferencesKey("persistentQueue")
val PersistentShuffleAcrossQueuesKey = booleanPreferencesKey("persistentShuffleAcrossQueues")
val RememberShuffleAndRepeatKey = booleanPreferencesKey("rememberShuffleAndRepeat")
val ShuffleModeKey = booleanPreferencesKey("shuffleMode")
val SkipSilenceKey = booleanPreferencesKey("skipSilence")
val SkipSilenceInstantKey = booleanPreferencesKey("skipSilenceInstant")
val AudioNormalizationKey = booleanPreferencesKey("audioNormalization")
val AutoLoadMoreKey = booleanPreferencesKey("autoLoadMore")
val DisableLoadMoreWhenRepeatAllKey = booleanPreferencesKey("disableLoadMoreWhenRepeatAll")
val AutoDownloadOnLikeKey = booleanPreferencesKey("autoDownloadOnLike")
val SimilarContent = booleanPreferencesKey("similarContent")
val AutoSkipNextOnErrorKey = booleanPreferencesKey("autoSkipNextOnError")
val StopMusicOnTaskClearKey = booleanPreferencesKey("stopMusicOnTaskClear")
val ShufflePlaylistFirstKey = booleanPreferencesKey("shufflePlaylistFirst")
val PreventDuplicateTracksInQueueKey = booleanPreferencesKey("preventDuplicateTracksInQueue")
val CrossfadeEnabledKey = booleanPreferencesKey("crossfadeEnabled")
val CrossfadeDurationKey = floatPreferencesKey("crossfadeDuration")
val CrossfadeGaplessKey = booleanPreferencesKey("crossfadeGapless")
val AutomixCrossfadeKey = booleanPreferencesKey("automixCrossfade")
val AutomixDebugOverlayKey = booleanPreferencesKey("automixDebugOverlay")

/** 1.3.1: al elegir otra cancion mientras suena una, la que suena baja y la nueva sube. Encendido de fabrica. */
val FundidoAlElegirKey = booleanPreferencesKey("fundidoAlElegir")

/** 1.3.1, prerregistro del concurso: numero al azar y secreto de este telefono (solo para esto) y si ya esta dentro. */
val PrerregistroIdKey = stringPreferencesKey("prerregistroId")
val PrerregistroSecretoKey = stringPreferencesKey("prerregistroSecreto")
val PrerregistroDentroKey = booleanPreferencesKey("prerregistroDentro")
val PrerregistroNombreKey = stringPreferencesKey("prerregistroNombre")
val PrerregistroCorreoKey = stringPreferencesKey("prerregistroCorreo")

/**
 * 1.3.1, calificacion con estrellas. El id es OTRO numero al azar, distinto del
 * del prerregistro: nunca se puede saber quien puso que estrellas.
 */
val CalificacionIdKey = stringPreferencesKey("calificacionId")
val CalificacionEstrellasKey = intPreferencesKey("calificacionEstrellas")
val CalificacionVersionPreguntadaKey = intPreferencesKey("calificacionVersionPreguntada")
val CalificacionAhoraNoKey = longPreferencesKey("calificacionAhoraNo")

/**
 * Cuanta musica puede recortar Automix en cada extremo de la pista.
 *  - CANCION_COMPLETA: se respeta la intro y la salida; solo se salta el silencio.
 *    Es lo que quiere quien escucha una salsa con su mambo o un disco entero.
 *    Es el defecto: un motor que se come 14 s de acordeon «porque suena flojo»
 *    no esta mezclando, esta editando.
 *  - DJ: entra al cuerpo de la siguiente (salta intros flojas) y sale donde
 *    empieza el outro, como en cabina.
 */
enum class AutomixModo { CANCION_COMPLETA, DJ }
val AutomixModoKey = stringPreferencesKey("automixModo")

/**
 * Estilo de transicion. AUTOMATICO lo decide la distancia de tempo (blend con
 * tempos iguales, barrido de filtro con lejanos); los demas lo fuerzan. CIERRE
 * es el unico sin superposicion: la saliente se cierra con el filtro y la
 * siguiente arranca entera desde su principio.
 */
enum class AutomixEstilo {
    AUTOMATICO, BLEND, FILTRO, PLANO, CIERRE,

    /** 2.1.0 · Mixed Editor «Corte en el golpe»: la saliente se va de tajo en el golpe y la nueva entra entera. */
    CORTE,

    /** 2.1.0 · Mixed Editor «Eco»: la saliente se corta en el golpe y se aleja en eco mientras entra la nueva. */
    ECO,
}
val AutomixEstiloKey = stringPreferencesKey("automixEstilo")

/**
 * 2.1.0 · Mixed Editor: cuanto dura la transicion, en compases (4, 8 o 16). 0 = automatico: 16 golpes, como antes.
 * No aplica a «Corte en el golpe» ni a «Eco», que tienen su propio largo.
 */
val MixedLargoKey = intPreferencesKey("mixedLargoCompases")

/**
 * En un cierre, fraccion del cierre (0..1) a partir de la cual la siguiente
 * empieza a subir, desde su principio. 0 entra con el cierre; 1 espera a que la
 * saliente calle, que deja un hueco y un golpe. Medio, de serie: lo pidio CG
 * de oido. Unico sitio donde vive el defecto.
 */
val AutomixCierreEntradaKey = floatPreferencesKey("automixCierreEntrada")
const val AutomixCierreEntradaDefault = 0.5f

/**
 * Modo ambiente. Tres decisiones de CG (2026-09-18), todas con interruptor:
 *  - El volumen solo se cambia arrastrando dentro de una franja al borde de la
 *    pantalla. Antes cualquier arrastre vertical lo tocaba, y bajar la barra de
 *    notificaciones o un roce bajaban el volumen sin querer.
 *  - La caratula muestra el canvas (video) de la cancion cuando existe.
 *  - Un toque en la caratula asoma controles sencillos que se esconden solos.
 */
enum class AmbienteZonaVolumen { DERECHA, IZQUIERDA, DESACTIVADA }
val AmbienteZonaVolumenKey = stringPreferencesKey("ambienteZonaVolumen")
val AmbienteCanvasKey = booleanPreferencesKey("ambienteCanvas")
val AmbienteControlesKey = booleanPreferencesKey("ambienteControles")

/**
 * Como se dibuja el indicador de la zona de volumen. DESLIZANTE asoma desde el
 * borde al usarlo y se retira solo (lo pidio CG, «como Apple»); FIJO queda
 * siempre tenue; OCULTO no dibuja nada, solo el gesto.
 */
enum class AmbienteIndicadorVolumen { DESLIZANTE, FIJO, OCULTO }
val AmbienteIndicadorVolumenKey = stringPreferencesKey("ambienteIndicadorVolumen")

/** El fondo del modo ambiente late con la musica (medidor de nivel en la cadena de audio). */
val AmbienteFondoReactivoKey = booleanPreferencesKey("ambienteFondoReactivo")

/**
 * Reposo nocturno del modo ambiente: tras unos segundos sin tocar, la pantalla
 * se atenua, la letra se esconde y queda caratula y hora. Un toque despierta.
 */
val AmbienteReposoKey = booleanPreferencesKey("ambienteReposo")
val AmbienteReposoSegundosKey = intPreferencesKey("ambienteReposoSegundos")
const val AmbienteReposoSegundosDefault = 60
val AmbienteReposoLetraKey = booleanPreferencesKey("ambienteReposoLetra")
val AmbienteReposoRelojKey = booleanPreferencesKey("ambienteReposoReloj")

/**
 * Clip: un video corto del modo ambiente (fondo, caratula, letra) para las
 * historias, generado fuera de pantalla, sin grabar nada. Cada eleccion se
 * recuerda. El audio va apagado de serie: Instagram silencia videos con musica
 * con derechos y pone la cancion oficial desde su propia biblioteca.
 */
val ClipDuracionKey = intPreferencesKey("clipDuracion")
const val ClipDuracionDefault = 15
val ClipVerticalKey = booleanPreferencesKey("clipVertical")
val ClipLetraKey = booleanPreferencesKey("clipLetra")
val ClipAudioKey = booleanPreferencesKey("clipAudio")
val ClipCaratulaLateKey = booleanPreferencesKey("clipCaratulaLate")
val ClipFondoLateKey = booleanPreferencesKey("clipFondoLate")
/** Como se hace el clip: [ClipModo]. Solo desde el modo ambiente se ofrece la grabacion. */
val ClipModoKey = stringPreferencesKey("clipModo")
enum class ClipModo {
    /** La tarjeta dibujada fuera de pantalla (fondo, caratula, letra). */
    TARJETA,
    /** Grabacion de lo que se ve en el modo ambiente, tal cual, tras una cuenta atras. */
    AMBIENTE,
}
/** Tope de un clip, en segundos, en los dos modos. */
const val ClipDuracionMaxima = 60
/**
 * Audio en la grabacion del modo ambiente. Encendido de serie, al reves que en
 * la tarjeta: una grabacion sin lo que sonaba no tiene sentido (lo pidio CG).
 */
val ClipGrabacionAudioKey = booleanPreferencesKey("clipGrabacionAudio")

/**
 * Como se dibuja la banda de controles sobre la caratula. CORTE es lo que
 * pidio CG: una banda solida con un filo arriba, como si la portada estuviera
 * cortada. SUAVE es un degradado; LIMPIO, solo los iconos.
 */
enum class AmbienteControlesEstilo { CORTE, SUAVE, LIMPIO }
val AmbienteControlesEstiloKey = stringPreferencesKey("ambienteControlesEstilo")

/** Segundos que la banda sigue visible sin tocarla. */
val AmbienteControlesSegundosKey = intPreferencesKey("ambienteControlesSegundos")
const val AmbienteControlesSegundosDefault = 5

/**
 * Sonido envolvente (experimental). Tres etapas propias en la cadena de audio
 * —amplitud estereo, crossfeed de auriculares y sala— cada una de 0 a 100, y
 * un tamano de sala. Apagado de serie: colorea el sonido y no todo el mundo lo
 * quiere. Los presets escriben las cuatro cifras; tocar un deslizador pasa el
 * preset a PERSONALIZADO. No es Dolby ni se llama asi: es DSP de la casa.
 */
val EnvolventeEnabledKey = booleanPreferencesKey("envolventeEnabled")
val EnvolventeAmplitudKey = intPreferencesKey("envolventeAmplitud")
val EnvolventeCrossfeedKey = intPreferencesKey("envolventeCrossfeed")
val EnvolventeSalaKey = intPreferencesKey("envolventeSala")
val EnvolventeTamanoKey = stringPreferencesKey("envolventeTamano")
val EnvolventePresetKey = stringPreferencesKey("envolventePreset")

/** 8D (Audio Lab, 2.3.0): segundos que tarda una vuelta y que tan lejos llega a cada lado (0..100). */
val Orbita8dEnabledKey = booleanPreferencesKey("orbita8dEnabled")
val Orbita8dSegundosKey = intPreferencesKey("orbita8dSegundos")
val Orbita8dProfundidadKey = intPreferencesKey("orbita8dProfundidad")

enum class EnvolventeTamano { PEQUENA, MEDIA, GRANDE, PLACA, CATEDRAL }

enum class EnvolventePreset(val amplitud: Int, val crossfeed: Int, val sala: Int, val tamano: EnvolventeTamano) {
    /** Auriculares: sobre todo crossfeed, casi sin sala. Quita la «cabeza partida». */
    AURICULARES(25, 70, 15, EnvolventeTamano.PEQUENA),
    /** Estudio: sala pequena y seca, imagen un poco mas ancha. */
    ESTUDIO(35, 40, 30, EnvolventeTamano.PEQUENA),
    /** Sala: el equilibrio. Es el que se escribe la primera vez que se enciende. */
    SALA(45, 40, 55, EnvolventeTamano.MEDIA),
    /** Concierto: ancho y con cola larga. */
    CONCIERTO(60, 30, 80, EnvolventeTamano.GRANDE),
    /** Lo que el usuario haya dejado en los deslizadores. */
    PERSONALIZADO(0, 0, 0, EnvolventeTamano.MEDIA),
}

/**
 * Reto de la semana (concurso de minutos). Todo opt-in: sin registro no hay
 * ninguna llamada de red. El id y el secreto se generan en el telefono al
 * registrarse; el servidor solo conoce el hash del secreto.
 */
val ConcursoIdKey = stringPreferencesKey("concursoId")
val ConcursoSecretoKey = stringPreferencesKey("concursoSecreto")
val ConcursoApodoKey = stringPreferencesKey("concursoApodo")
/** Ultimo total confirmado por el servidor, y puesto. -1 = aun no se sabe. */
val ConcursoMinutosKey = intPreferencesKey("concursoMinutos")
val ConcursoPuestoKey = intPreferencesKey("concursoPuesto")
val ConcursoParticipantesKey = intPreferencesKey("concursoParticipantes")
val ConcursoUltimoEnvioKey = longPreferencesKey("concursoUltimoEnvio")
/** El usuario dijo «no participar»: no se le vuelve a insistir. */
val ConcursoRechazadoKey = booleanPreferencesKey("concursoRechazado")
/** Recordatorio diario del reto a las 8 de la noche (solo inscritos). */
val ConcursoRecordatorioKey = booleanPreferencesKey("concursoRecordatorio")
/** Anuncio del ganador, leido del servidor (concurso_estado) cuando CG lo publica. */
val ConcursoGanadorKey = stringPreferencesKey("concursoGanador")
val ConcursoAnuncioKey = stringPreferencesKey("concursoAnuncio")
/** Apodo del ganador ya notificado, para avisar una sola vez. */
val ConcursoAnuncioNotificadoKey = stringPreferencesKey("concursoAnuncioNotificado")


val MaxImageCacheSizeKey = intPreferencesKey("maxImageCacheSize")
val MaxSongCacheSizeKey = intPreferencesKey("maxSongCacheSize")
val ExportDirectoryUriKey = stringPreferencesKey("exportDirectoryUri")
val ExportingSongIdsKey = stringPreferencesKey("exportingSongIds")
val ExportedSongIdsKey = stringPreferencesKey("exportedSongIds")
val EnableExportAsMp3Key = booleanPreferencesKey("enableExportAsMp3")

val PauseListenHistoryKey = booleanPreferencesKey("pauseListenHistory")
val PauseSearchHistoryKey = booleanPreferencesKey("pauseSearchHistory")
val DisableScreenshotKey = booleanPreferencesKey("disableScreenshot")




val EnableGoogleCastKey = booleanPreferencesKey("enableGoogleCast")
/** Tema del receptor de Cast en el TV: "ambiente", "cristal", "escenario"… (TEMAS en web/cast/receptor.js). */
val CastTemaKey = stringPreferencesKey("castTema")
/** Foto del tema pro Tocadiscos en el TV: 1 (de cerca) o 2 (plano abierto); PLACAS_TD en receptor.js. */
val CastTocadiscosVersionKey = intPreferencesKey("castTocadiscosVersion")
/** TV con navegador ya enlazados (lifemusic.pages.dev/tv): JSON [{token, nombre}], el mas reciente primero. */
val CastTvsWebKey = stringPreferencesKey("castTvsWeb")
/** 1.3.2: numero al azar de este telefono ante el relevo del TV (una sola sesion por TV). */
val CastDispositivoWebKey = stringPreferencesKey("castDispositivoWeb")


val ListenTogetherServerUrlKey = stringPreferencesKey("listenTogetherServerUrl")
val ListenTogetherUsernameKey = stringPreferencesKey("listenTogetherUsername")
val EnableListenTogetherKey = booleanPreferencesKey("enableListenTogether")
val ListenTogetherAutoApprovalKey = booleanPreferencesKey("listenTogetherAutoApproval")
val ListenTogetherSyncVolumeKey = booleanPreferencesKey("listenTogetherSyncVolume")
val ListenTogetherSmartResyncKey = booleanPreferencesKey("listenTogetherSmartResync")
val ListenTogetherBlockedUsersKey = stringPreferencesKey("listenTogetherBlockedUsers")
val ListenTogetherInTopBarKey = booleanPreferencesKey("listenTogetherInTopBar")

val ListenTogetherSessionTokenKey = stringPreferencesKey("listenTogetherSessionToken")
val ListenTogetherRoomCodeKey = stringPreferencesKey("listenTogetherRoomCode")
val ListenTogetherUserIdKey = stringPreferencesKey("listenTogetherUserId")
val ListenTogetherIsHostKey = booleanPreferencesKey("listenTogetherIsHost")
val ListenTogetherSessionTimestampKey = longPreferencesKey("listenTogetherSessionTimestamp")

val LastFMSessionKey = stringPreferencesKey("lastfmSession")
val LastFMUsernameKey = stringPreferencesKey("lastfmUsername")
val EnableLastFMScrobblingKey = booleanPreferencesKey("lastfmScrobblingEnable")
val LastFMUseNowPlaying = booleanPreferencesKey("lastfmUseNowPlaying")

val LastFMUseSendLikes = booleanPreferencesKey("lastfmUseSendLikes")

val ScrobbleDelayPercentKey = floatPreferencesKey("scrobbleDelayPercent")
val ScrobbleMinSongDurationKey = intPreferencesKey("scrobbleMinSongDuration")
val ScrobbleDelaySecondsKey = intPreferencesKey("scrobbleDelaySeconds")

val ChipSortTypeKey = stringPreferencesKey("chipSortType")
val SongSortTypeKey = stringPreferencesKey("songSortType")
val SongSortDescendingKey = booleanPreferencesKey("songSortDescending")
val PlaylistSongSortTypeKey = stringPreferencesKey("playlistSongSortType")
val PlaylistSongSortDescendingKey = booleanPreferencesKey("playlistSongSortDescending")
val AutoPlaylistSongSortTypeKey = stringPreferencesKey("autoPlaylistSongSortType")
val AutoPlaylistSongSortDescendingKey = booleanPreferencesKey("autoPlaylistSongSortDescending")
val ArtistSortTypeKey = stringPreferencesKey("artistSortType")
val ArtistSortDescendingKey = booleanPreferencesKey("artistSortDescending")
val AlbumSortTypeKey = stringPreferencesKey("albumSortType")
val AlbumSortDescendingKey = booleanPreferencesKey("albumSortDescending")
val PlaylistSortTypeKey = stringPreferencesKey("playlistSortType")
val PlaylistSortDescendingKey = booleanPreferencesKey("playlistSortDescending")
val AddToPlaylistSortTypeKey = stringPreferencesKey("addToPlaylistSortType")
val AddToPlaylistSortDescendingKey = booleanPreferencesKey("addToPlaylistSortDescending")
val ArtistSongSortTypeKey = stringPreferencesKey("artistSongSortType")
val ArtistSongSortDescendingKey = booleanPreferencesKey("artistSongSortDescending")
val MixSortTypeKey = stringPreferencesKey("mixSortType")
val MixSortDescendingKey = booleanPreferencesKey("albumSortDescending")

val LocalSongsMinDurationSecondsKey = intPreferencesKey("local_songs_min_duration_seconds")
val LocalSongsExcludedFoldersKey = stringSetPreferencesKey("local_songs_excluded_folders")
val LocalStorageDirsKey = stringSetPreferencesKey("local_storage_dirs")
val DiscordTokenKey = stringPreferencesKey("discord_token")
val DiscordRefreshTokenKey = stringPreferencesKey("discord_refresh_token")
val DiscordTokenExpiresAtKey = longPreferencesKey("discord_token_expires_at")
val DiscordNameKey = stringPreferencesKey("discord_name")
val DiscordUsernameKey = stringPreferencesKey("discord_username")
val DiscordAvatarUrlKey = stringPreferencesKey("discord_avatar_url")
val EnableDiscordRPCKey = booleanPreferencesKey("enable_discord_rpc")
val DiscordShowWhenPausedKey = booleanPreferencesKey("discord_show_when_paused")
val DiscordPresenceStatusKey = stringPreferencesKey("discord_presence_status")
val DiscordActivityTypeKey = stringPreferencesKey("discord_activity_type")
val DiscordActivityNameKey = stringPreferencesKey("discord_activity_name")
val DiscordActivityDetailsKey = stringPreferencesKey("discord_activity_details")
val DiscordActivityStateKey = stringPreferencesKey("discord_activity_state")
val DiscordActivityPlatformKey = stringPreferencesKey("discord_activity_platform")
val DiscordLargeImageTypeKey = stringPreferencesKey("discord_large_image_type")
val DiscordLargeImageCustomUrlKey = stringPreferencesKey("discord_large_image_custom_url")

val DiscordSmallImageTypeKey = stringPreferencesKey("discord_small_image_type")
val DiscordSmallImageCustomUrlKey = stringPreferencesKey("discord_small_image_custom_url")
val DiscordActivityButton1EnabledKey = booleanPreferencesKey("discord_activity_button1_enabled")
val DiscordActivityButton1LabelKey = stringPreferencesKey("discord_activity_button1_label")
val DiscordActivityButton1UrlSourceKey = stringPreferencesKey("discord_activity_button1_url_source")
val DiscordActivityButton1CustomUrlKey = stringPreferencesKey("discord_activity_button1_custom_url")
val DiscordActivityButton2EnabledKey = booleanPreferencesKey("discord_activity_button2_enabled")
val DiscordActivityButton2LabelKey = stringPreferencesKey("discord_activity_button2_label")
val DiscordActivityButton2UrlSourceKey = stringPreferencesKey("discord_activity_button2_url_source")
val DiscordActivityButton2CustomUrlKey = stringPreferencesKey("discord_activity_button2_custom_url")
val LocalSongsSortTypeKey = stringPreferencesKey("local_songs_sort_type")
val LocalSongsSortDescendingKey = booleanPreferencesKey("local_songs_sort_descending")

val SongFilterKey = stringPreferencesKey("songFilter")
val ArtistFilterKey = stringPreferencesKey("artistFilter")
val AlbumFilterKey = stringPreferencesKey("albumFilter")

val LastLikeSongSyncKey = longPreferencesKey("last_like_song_sync")
val LastLibSongSyncKey = longPreferencesKey("last_library_song_sync")
val LastAlbumSyncKey = longPreferencesKey("last_album_sync")
val LastArtistSyncKey = longPreferencesKey("last_artist_sync")
val LastPlaylistSyncKey = longPreferencesKey("last_playlist_sync")
val LastFullSyncKey = longPreferencesKey("last_full_sync")



const val SYNC_COOLDOWN = 30 * 60L

val ArtistViewTypeKey = stringPreferencesKey("artistViewType")
val AlbumViewTypeKey = stringPreferencesKey("albumViewType")
val PlaylistViewTypeKey = stringPreferencesKey("playlistViewType")

val PlaylistEditLockKey = booleanPreferencesKey("playlistEditLock")
val QuickPicksKey = stringPreferencesKey("discover")
val PreferredLyricsProviderKey = stringPreferencesKey("lyricsProvider")
val LyricsProviderOrderKey = stringPreferencesKey("lyricsProviderOrder")
val QueueEditLockKey = booleanPreferencesKey("queueEditLockV2")
val RandomizeHomeOrderKey = booleanPreferencesKey("randomizeHomeOrder")
val AlbumCanvasEnabledKey = booleanPreferencesKey("albumCanvasEnabled")

val ShowLikedPlaylistKey = booleanPreferencesKey("show_liked_playlist")
val ShowDownloadedPlaylistKey = booleanPreferencesKey("show_downloaded_playlist")
val ShowExportedPlaylistKey = booleanPreferencesKey("show_exported_playlist")
val ShowTopPlaylistKey = booleanPreferencesKey("show_top_playlist")
val ShowCachedPlaylistKey = booleanPreferencesKey("show_cached_playlist")
val ShowUploadedPlaylistKey = booleanPreferencesKey("show_uploaded_playlist")
val EnablePlayerSwipeKey = booleanPreferencesKey("enable_player_swipe")
val ShowSpeedDialKey = booleanPreferencesKey("showSpeedDial")
val ShowCommentButtonKey = booleanPreferencesKey("show_comment_button")

enum class LibraryViewType {
    LIST,
    GRID,
    ;

    fun toggle() =
        when (this) {
            LIST -> GRID
            GRID -> LIST
        }
}

enum class SongFilter {
    LIBRARY,
    LIKED,
    DOWNLOADED,
    UPLOADED,
    EXPORTED
}

enum class ArtistFilter {
    LIBRARY,
    LIKED
}

enum class AlbumFilter {
    LIBRARY,
    LIKED,
    UPLOADED
}

enum class SongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class PlaylistSongSortType {
    CUSTOM,
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class AutoPlaylistSongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class ArtistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    PLAY_TIME,
}

enum class ArtistSongSortType {
    CREATE_DATE,
    NAME,
    PLAY_TIME,
}

enum class AlbumSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    YEAR,
    SONG_COUNT,
    LENGTH,
    PLAY_TIME,
}

enum class PlaylistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    LAST_UPDATED,
}

enum class MixSortType {
    CREATE_DATE,
    NAME,
    LAST_UPDATED,
}

enum class GridItemSize {
    BIG,
    SMALL,
}

enum class MyTopFilter {
    ALL_TIME,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun toTimeMillis(): Long =
        when (this) {
            DAY ->
                LocalDateTime
                    .now()
                    .minusDays(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            WEEK ->
                LocalDateTime
                    .now()
                    .minusWeeks(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            MONTH ->
                LocalDateTime
                    .now()
                    .minusMonths(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            YEAR ->
                LocalDateTime
                    .now()
                    .minusMonths(12)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            ALL_TIME -> 0
        }
}

enum class QuickPicks {
    QUICK_PICKS,
    LAST_LISTEN,
}

enum class PreferredLyricsProvider {
    LRCLIB,
    KUGOU,
    BETTER_LYRICS,
    SIMPMUSIC,
    YOULYPLUS,
    PAXSENIX,
    UNISON
}

enum class PlayerButtonsStyle {
    DEFAULT,
    PRIMARY,
    TERTIARY
}

enum class PlayerBackgroundStyle {
    DEFAULT,
    GRADIENT,
    BLUR,
    GLOW_ANIMATED,
    APPLE_MUSIC,
    LIVE_MESH,
    LIQUID_GLASS,
}

/**
 * Fondo del reproductor por defecto.
 *
 * Se declara aqui y no en cada pantalla porque el valor estaba escrito a mano en
 * CUATRO sitios —Player, Thumbnail, Lyrics y la propia pantalla de Ajustes— y
 * basta con cambiar tres para que Ajustes muestre una cosa y el reproductor
 * pinte otra. Un defecto repetido no es un defecto: son cuatro esperando a
 * separarse.
 */
val PlayerBackgroundStyleDefault = PlayerBackgroundStyle.APPLE_MUSIC

val TopSize = stringPreferencesKey("topSize")
val HistoryDuration = floatPreferencesKey("historyDuration")

val PlayerButtonsStyleKey = stringPreferencesKey("player_buttons_style")
val PlayerBackgroundStyleKey = stringPreferencesKey("playerBackgroundStyle")
val MiniPlayerBackgroundStyleKey = stringPreferencesKey("miniPlayerBackgroundStyle")
val ShowLyricsKey = booleanPreferencesKey("showLyrics")
val SwipeLyricsKey = booleanPreferencesKey("swipeLyrics")
val EnableLyricsThumbnailPlayPauseKey = booleanPreferencesKey("enableLyricsThumbnailPlayPause")
val LyricsTextPositionKey = stringPreferencesKey("lyricsTextPosition")
val LyricsClickKey = booleanPreferencesKey("lyricsClick")
val LyricsScrollKey = booleanPreferencesKey("lyricsScrollKey")
val LyricsRomanizeJapaneseKey = booleanPreferencesKey("lyricsRomanizeJapanese")
val LyricsRomanizeKoreanKey = booleanPreferencesKey("lyricsRomanizeKorean")
val LyricsRomanizeChineseKey = booleanPreferencesKey("lyricsRomanizeChinese")
val LyricsRomanizeRussianKey = booleanPreferencesKey("lyricsRomanizeRussian")
val LyricsRomanizeUkrainianKey = booleanPreferencesKey("lyricsRomanizeUkrainian")
val LyricsRomanizeSerbianKey = booleanPreferencesKey("lyricsRomanizeSerbian")
val LyricsRomanizeBulgarianKey = booleanPreferencesKey("lyricsRomanizeBulgarian")
val LyricsRomanizeBelarusianKey = booleanPreferencesKey("lyricsRomanizeBelarusian")
val LyricsRomanizeKyrgyzKey = booleanPreferencesKey("lyricsRomanizeKyrgyz")
val LyricsRomanizeMacedonianKey = booleanPreferencesKey("lyricsRomanizeMacedonian")
val LyricsRomanizeHindiKey = booleanPreferencesKey("lyricsRomanizeHindi")
val LyricsRomanizePunjabiKey = booleanPreferencesKey("lyricsRomanizePunjabi")
val LyricsRomanizeAsMainKey = booleanPreferencesKey("lyricsRomanizeAsMain")
val LyricsRomanizeCyrillicByLineKey = booleanPreferencesKey("lyricsRomanizeCyrillicByLine")
val TranslateLyricsKey = booleanPreferencesKey("translateLyrics")
val OpenRouterApiKey = stringPreferencesKey("openRouterApiKey")
val AiProviderKey = stringPreferencesKey("aiProvider")
val OpenRouterBaseUrlKey = stringPreferencesKey("openRouterBaseUrl")
val OpenRouterModelKey = stringPreferencesKey("openRouterModel")
val TranslateModeKey = stringPreferencesKey("translateMode")
val TranslateLanguageKey = stringPreferencesKey("translateLanguage")
val AutoTranslateKey = booleanPreferencesKey("autoTranslate")
val AiRecommendationsKey = booleanPreferencesKey("aiRecommendations")
val DeeplApiKey = stringPreferencesKey("deeplApiKey")
val DeeplFormalityKey = stringPreferencesKey("deeplFormality")
val LyricsGlowEffectKey = booleanPreferencesKey("lyricsGlowEffect")
val AppleMusicLyricsBlurKey = booleanPreferencesKey("appleMusicLyricsBlur")
val LyricsStandardBlurKey = booleanPreferencesKey("lyricsStandardBlur")
val HideStatusBarOnFullscreenKey = booleanPreferencesKey("hideStatusBarOnFullscreen")

val LyricsAnimationStyleKey = stringPreferencesKey("lyricsAnimationStyle")
enum class LyricsAnimationStyle {
    NONE,
    FADE,
    GLOW,
    SLIDE,
    KARAOKE,
    APPLE,
    APPLE_V2,
    echomusic_1,
    LYRICS_V2,
    METRO_LYRICS,
}

val LyricsTextSizeKey = floatPreferencesKey("lyricsTextSize")
val LyricsLineSpacingKey = floatPreferencesKey("lyricsLineSpacing")

val PlayerVolumeKey = floatPreferencesKey("playerVolume")
val RepeatModeKey = intPreferencesKey("repeatMode")

val SearchSourceKey = stringPreferencesKey("searchSource")
val SwipeThumbnailKey = booleanPreferencesKey("swipeThumbnail")
val RotatingThumbnailKey = booleanPreferencesKey("rotatingThumbnail")
val CanvasThumbnailAnimationKey = booleanPreferencesKey("canvasThumbnailAnimation")
val SwipeSensitivityKey = floatPreferencesKey("swipeSensitivity")

enum class SearchSource {
    LOCAL,
    ONLINE,
    ;

    fun toggle() =
        when (this) {
            LOCAL -> ONLINE
            ONLINE -> LOCAL
        }
}

val VisitorDataKey = stringPreferencesKey("visitorData")
val DataSyncIdKey = stringPreferencesKey("dataSyncId")
val InnerTubeCookieKey = stringPreferencesKey("innerTubeCookie")
val AccountNameKey = stringPreferencesKey("accountName")
val AccountEmailKey = stringPreferencesKey("accountEmail")
val AccountChannelHandleKey = stringPreferencesKey("accountChannelHandle")
val UseLoginForBrowse = booleanPreferencesKey("useLoginForBrowse")
val LastOpenedVersionCodeKey = intPreferencesKey("lastOpenedVersionCode")

/** 2.3.0 · La pantalla del recorrido en la que va la persona: si la app se cierra, sigue ahí. */
val RecorridoPasoKey = intPreferencesKey("recorridoPaso")

val LanguageCodeToName =
    mapOf(
        "af" to "Afrikaans",
        "az" to "Azərbaycan",
        "id" to "Bahasa Indonesia",
        "ms" to "Bahasa Malaysia",
        "ca" to "Català",
        "cs" to "Čeština",
        "da" to "Dansk",
        "de" to "Deutsch",
        "et" to "Eesti",
        "en-GB" to "English (UK)",
        "en" to "English (US)",
        "es" to "Español (España)",
        "es-419" to "Español (Latinoamérica)",
        "eu" to "Euskara",
        "fil" to "Filipino",
        "fr" to "Français",
        "fr-CA" to "Français (Canada)",
        "gl" to "Galego",
        "hr" to "Hrvatski",
        "zu" to "IsiZulu",
        "is" to "Íslenska",
        "it" to "Italiano",
        "sw" to "Kiswahili",
        "lt" to "Lietuvių",
        "hu" to "Magyar",
        "nl" to "Nederlands",
        "no" to "Norsk",
        "or" to "Odia",
        "uz" to "O‘zbe",
        "pl" to "Polski",
        "pt-PT" to "Português",
        "pt" to "Português (Brasil)",
        "ro" to "Română",
        "sq" to "Shqip",
        "sk" to "Slovenčina",
        "sl" to "Slovenščina",
        "fi" to "Suomi",
        "sv" to "Svenska",
        "bo" to "Tibetan བོད་སྐད།",
        "vi" to "Tiếng Việt",
        "tr" to "Türkçe",
        "bg" to "Български",
        "ky" to "Кыргызча",
        "kk" to "Қазақ Тілі",
        "mk" to "Македонски",
        "mn" to "Монгол",
        "ru" to "Русский",
        "sr" to "Српски",
        "uk" to "Українська",
        "el" to "Ελληνικά",
        "hy" to "Հայերեն",
        "iw" to "עברית",
        "ur" to "اردو",
        "ar" to "العربية",
        "fa" to "فارسی",
        "ne" to "नेपाली",
        "mr" to "मराठी",
        "hi" to "हिन्दी",
        "bn" to "বাংলা",
        "pa" to "ਪੰਜਾਬੀ",
        "gu" to "ગુજરાતી",
        "ta" to "தமிழ்",
        "te" to "తెలుగు",
        "kn" to "ಕನ್ನಡ",
        "ml" to "മലയാളം",
        "si" to "සිංහල",
        "th" to "ภาษาไทย",
        "lo" to "ລາວ",
        "my" to "ဗမာ",
        "ka" to "ქართული",
        "am" to "አማርኛ",
        "km" to "ខ្មែរ",
        "zh-CN" to "中文 (简体)",
        "zh-TW" to "中文 (繁體)",
        "zh-HK" to "中文 (香港)",
        "ja" to "日本語",
        "ko" to "한국어",
    )

val CountryCodeToName =
    mapOf(
        "DZ" to "Algeria",
        "AR" to "Argentina",
        "AU" to "Australia",
        "AT" to "Austria",
        "AZ" to "Azerbaijan",
        "BH" to "Bahrain",
        "BD" to "Bangladesh",
        "BY" to "Belarus",
        "BE" to "Belgium",
        "BO" to "Bolivia",
        "BA" to "Bosnia and Herzegovina",
        "BR" to "Brazil",
        "BG" to "Bulgaria",
        "KH" to "Cambodia",
        "CA" to "Canada",
        "CL" to "Chile",
        "HK" to "Hong Kong",
        "CO" to "Colombia",
        "CR" to "Costa Rica",
        "HR" to "Croatia",
        "CY" to "Cyprus",
        "CZ" to "Czech Republic",
        "DK" to "Denmark",
        "DO" to "Dominican Republic",
        "EC" to "Ecuador",
        "EG" to "Egypt",
        "SV" to "El Salvador",
        "EE" to "Estonia",
        "FI" to "Finland",
        "FR" to "France",
        "GE" to "Georgia",
        "DE" to "Germany",
        "GH" to "Ghana",
        "GR" to "Greece",
        "GT" to "Guatemala",
        "HN" to "Honduras",
        "HU" to "Hungary",
        "IS" to "Iceland",
        "IN" to "India",
        "ID" to "Indonesia",
        "IQ" to "Iraq",
        "IE" to "Ireland",
        "IL" to "Israel",
        "IT" to "Italy",
        "JM" to "Jamaica",
        "JP" to "Japan",
        "JO" to "Jordan",
        "KZ" to "Kazakhstan",
        "KE" to "Kenya",
        "KR" to "South Korea",
        "KW" to "Kuwait",
        "LA" to "Lao",
        "LV" to "Latvia",
        "LB" to "Lebanon",
        "LY" to "Libya",
        "LI" to "Liechtenstein",
        "LT" to "Lithuania",
        "LU" to "Luxembourg",
        "MK" to "Macedonia",
        "MY" to "Malaysia",
        "MT" to "Malta",
        "MX" to "Mexico",
        "ME" to "Montenegro",
        "MA" to "Morocco",
        "NP" to "Nepal",
        "NL" to "Netherlands",
        "NZ" to "New Zealand",
        "NI" to "Nicaragua",
        "NG" to "Nigeria",
        "NO" to "Norway",
        "OM" to "Oman",
        "PK" to "Pakistan",
        "PA" to "Panama",
        "PG" to "Papua New Guinea",
        "PY" to "Paraguay",
        "PE" to "Peru",
        "PH" to "Philippines",
        "PL" to "Poland",
        "PT" to "Portugal",
        "PR" to "Puerto Rico",
        "QA" to "Qatar",
        "RO" to "Romania",
        "RU" to "Russian Federation",
        "SA" to "Saudi Arabia",
        "SN" to "Senegal",
        "RS" to "Serbia",
        "SG" to "Singapore",
        "SK" to "Slovakia",
        "SI" to "Slovenia",
        "ZA" to "South Africa",
        "ES" to "Spain",
        "LK" to "Sri Lanka",
        "SE" to "Sweden",
        "CH" to "Switzerland",
        "TW" to "Taiwan",
        "TZ" to "Tanzania",
        "TH" to "Thailand",
        "TN" to "Tunisia",
        "TR" to "Turkey",
        "UG" to "Uganda",
        "UA" to "Ukraine",
        "AE" to "United Arab Emirates",
        "GB" to "United Kingdom",
        "US" to "United States",
        "UY" to "Uruguay",
        "VE" to "Venezuela (Bolivarian Republic)",
        "VN" to "Vietnam",
        "YE" to "Yemen",
        "ZW" to "Zimbabwe",
    )

val SuggestionRegionSlugToName =
    mapOf(
        "system" to "System Default",
        "us" to "Global (USA)",
        "in" to "India",
        "gb" to "United Kingdom",
        "ca" to "Canada",
        "au" to "Australia",
        "jp" to "Japan",
        "kr" to "South Korea",
        "de" to "Germany",
        "fr" to "France",
        "br" to "Brazil",
        "mx" to "Mexico",
        "ru" to "Russia",
        "it" to "Italy",
        "es" to "Spain",
        "nl" to "Netherlands",
        "se" to "Sweden",
        "no" to "Norway",
        "dk" to "Denmark",
        "fi" to "Finland",
        "pl" to "Poland",
        "tr" to "Turkey",
        "za" to "South Africa",
        "ng" to "Nigeria",
        "id" to "Indonesia",
        "my" to "Malaysia",
        "ph" to "Philippines",
        "th" to "Thailand",
        "vn" to "Vietnam",
        "tw" to "Taiwan",
        "hk" to "Hong Kong",
        "sg" to "Singapore",
        "ar" to "Argentina",
        "co" to "Colombia",
        "cl" to "Chile",
        "pe" to "Peru",
        "eg" to "Egypt",
        "sa" to "Saudi Arabia",
        "ae" to "United Arab Emirates",
        "il" to "Israel"
    )

val SpatialAudioEnabledKey = booleanPreferencesKey("spatial_audio_enabled")
val SpatialAudioStrengthKey = floatPreferencesKey("spatial_audio_strength")
val CrossfeedEnabledKey = booleanPreferencesKey("crossfeed_enabled")
val BassBoostKey = floatPreferencesKey("bass_boost")
val VirtualizerKey = floatPreferencesKey("virtualizer")
val ListenBrainzEnabledKey = booleanPreferencesKey("listenbrainz_enabled")
val ListenBrainzTokenKey = stringPreferencesKey("listenbrainz_token")
val LrcLibLyricsEnabledKey = booleanPreferencesKey("lrclib_lyrics_enabled")
val KuGouLyricsEnabledKey = booleanPreferencesKey("kugou_lyrics_enabled")
val UnisonLyricsEnabledKey = booleanPreferencesKey("unison_lyrics_enabled")
val YouTubeSubtitleLyricsEnabledKey = booleanPreferencesKey("youtube_subtitle_lyrics_enabled")
val PreloadNextSongEnabledKey = booleanPreferencesKey("preload_next_song_enabled")
val PreloadNextSongLimitKey = intPreferencesKey("preload_next_song_limit")
val PreloadLyricsEnabledKey = booleanPreferencesKey("preload_lyrics_enabled")

val LiquidGlassGlobalEnabledKey = booleanPreferencesKey("liquidGlassGlobalEnabled")
val LiquidGlassTextColorKey = intPreferencesKey("liquidGlassTextColor")
val LiquidGlassSurfaceTintColorKey = intPreferencesKey("liquidGlassSurfaceTintColor")
val LiquidGlassSurfaceOpacityKey = floatPreferencesKey("liquidGlassSurfaceOpacity")
val LiquidGlassVibrancyKey = floatPreferencesKey("liquidGlassVibrancy")
val LiquidGlassBlurRadiusKey = floatPreferencesKey("liquidGlassBlurRadius")
val LiquidGlassLensHeightKey = floatPreferencesKey("liquidGlassLensHeight")
val LiquidGlassLensAmountKey = floatPreferencesKey("liquidGlassLensAmount")
val LiquidGlassChromaticAberrationKey = booleanPreferencesKey("liquidGlassChromaticAberration")
val LiquidGlassDepthEffectKey = booleanPreferencesKey("liquidGlassDepthEffect")
val LiquidGlassPlayerEnabledKey = booleanPreferencesKey("liquidGlassPlayerEnabled")
val LiquidGlassMiniPlayerEnabledKey = booleanPreferencesKey("liquidGlassMiniPlayerEnabled")
val LiquidGlassNavBarEnabledKey = booleanPreferencesKey("liquidGlassNavBarEnabled")
val UseFloatingNavBarKey = booleanPreferencesKey("useFloatingNavBar")

// --- Life Line: la linea de letra viva en la vista principal del reproductor ---
val LifeLineEnabledKey = booleanPreferencesKey("lifeLineEnabled")
val LifeLineHighlightKey = stringPreferencesKey("lifeLineHighlight")
val LifeLineCustomColorKey = intPreferencesKey("lifeLineCustomColor")
val LifeLineTranslationKey = booleanPreferencesKey("lifeLineTranslation")

/**
 * Si el titulo de Inicio se releva con el wordmark de CG LABS. Activado por
 * defecto: es identidad de marca, y apagarlo deja el titulo quieto y ya.
 */
val BrandTitleAlternateKey = booleanPreferencesKey("brandTitleAlternate")

/**
 * Saludo de entrada: una frase a pantalla completa al arrancar en frio, antes de
 * Inicio. Es la voz de Life Line saliendo del reproductor. Activado por defecto
 * y con su interruptor en Apariencia, como todo lo propio.
 */
val GreetingEnabledKey = booleanPreferencesKey("greetingEnabled")

/** 2.0 · Barra Aurora: degradado y vidrio en el Inicio. Apagada (por defecto) = la barra de la 1.3.2. */
val AuroraActivaKey = booleanPreferencesKey("auroraActiva")

/** 2.0 · Nova, el DJ con voz (vista previa). Apagada de fábrica. Ficha: docs/versiones/2.0/nova.md. */
val NovaActivaKey = booleanPreferencesKey("novaActiva")

/** 2.x · Karaoke propio: palabra por palabra para letras por línea (beta). Apagado de fábrica. Ficha: docs/versiones/2.0/karaoke.md. */
val KaraokePropioKey = booleanPreferencesKey("karaokePropio")

/** 2.0 · Nova · Personalizar (tanda 5). Vacio = «Nova». */
val NovaNombreKey = stringPreferencesKey("novaNombre")

/** Como le dice Nova a la persona. Vacio = el primer nombre de la cuenta. */
val NovaComoTeDiceKey = stringPreferencesKey("novaComoTeDice")

/** Cada cuantas canciones habla: de 1 (cada cancion, de fabrica: «que se sienta viva») a 8. */
val NovaCadaKey = intPreferencesKey("novaCada")

/** Nova no habla: lo que diria sale solo escrito en Life Line. */
val NovaSoloSubtitulosKey = booleanPreferencesKey("novaSoloSubtitulos")

/** La voz del telefono: «latam» (de fabrica) o «espana». */
val NovaRegionKey = stringPreferencesKey("novaRegion")

/** La voz HD elegida, «id:calidad» (por ejemplo «daniela:liviana»). Vacio = la voz del telefono. */
val NovaVozHDKey = stringPreferencesKey("novaVozHD")

/** La calidad con la que se bajan las voces HD: «liviana» (de fabrica), «media» o «completa». */
val NovaCalidadKey = stringPreferencesKey("novaCalidad")

/** A que ritmo habla Nova: «pausado», «normal» (de fabrica) o «agil». Ver RitmoNova. */
val NovaRitmoKey = stringPreferencesKey("novaRitmo")
/** 2.1.0 · Como entra la musica cuando Nova habla: «encima» de la intro (de fabrica) o «antes». */
val NovaEntradaKey = stringPreferencesKey("novaEntrada")

/**
 * 2.0 · Estudio (ficha docs/versiones/2.0/estudio.md): la fila en el menu de la
 * foto y su pantalla. Apagado de fabrica hasta que CG lo apruebe en el telefono.
 */
val EstudioActivoKey = booleanPreferencesKey("estudioActivo")

/**
 * 2.0 · Golpes reales para el TV (tema Escenario): el telefono analiza la cancion
 * entera y le manda los golpes al receptor. Prendido de fabrica; se apaga en Estudio.
 */
val GolpesTvKey = booleanPreferencesKey("golpesTv")

/** 2.0 · El ícono elegido en Apariencia: «carbon» (de fabrica), «blanco», «gris», «tinta», «coral» o «sobrecoral». */
val IconoAppKey = stringPreferencesKey("iconoApp")

/**
 * Instante del ultimo arranque en frio, en milisegundos. Sirve para que el saludo
 * sepa cuanto hace que no abres —una semana sin entrar merece otra frase— sin
 * necesitar cuenta ni nombre.
 */
val LastColdStartAtKey = longPreferencesKey("lastColdStartAt")

/**
 * Claves estables de las ultimas frases del saludo, separadas por comas
 * («t_1,g_8,n_2»). El saludo no repite ninguna de ellas: abrir la app cinco
 * veces en una tarde tiene que sonar a cinco frases, no a un contestador.
 */
val RecentGreetingsKey = stringPreferencesKey("recentGreetings")

/** Modo karaoke: reduccion de la voz principal por cancelacion de centro en banda. */
val KaraokeVocalReductionKey = booleanPreferencesKey("karaokeVocalReduction")

/**
 * Cuanta voz se quita, de 0 a 100. Por defecto 85 y no 100: el ultimo tramo casi
 * no quita mas voz y en cambio se lleva por delante coros y reverb, con lo que la
 * pista se queda plana. A 85 se nota que hay una mezcla debajo.
 */
val KaraokeVocalStrengthKey = intPreferencesKey("karaokeVocalStrength")

/** Como se pinta la parte ya cantada de la linea. */
enum class LifeLineHighlight {
    /** Acento de Material You: la letra se tine con el tema del sistema. Por defecto. */
    DYNAMIC,

    /** Blanco solido: maximo contraste sobre cualquier caratula. */
    WHITE,

    /** Blanco, pero el filo movil del barrido va en el color de acento. */
    ACCENT_EDGE,

    /** Color elegido por el usuario en Ajustes. */
    CUSTOM,
}

/**
 * Guias interactivas de novedades ya vistas (nombre de cada guia, con la
 * version en que nacio). Cada una se ensena una sola vez, en la pantalla
 * donde esta lo nuevo, y se da por vista al terminarla o saltarla.
 */
val GuiasVistasKey = stringSetPreferencesKey("guiasVistas")

/** 2.1.x · Canciones cuya letra eligio o edito la persona a mano: la eleccion automatica nunca las toca. */
val LetrasElegidasAManoKey = stringSetPreferencesKey("letrasElegidasAMano")

// 2.1.1 · El Aguinaldo de Life Music (concurso navideño). Ficha: docs/versiones/2.1.1/concurso-navideno.md.
/** El id y el secreto de este telefono SOLO para el Aguinaldo: con el secreto, solo este telefono suma. */
val AguinaldoIdKey = stringPreferencesKey("aguinaldoId")
val AguinaldoSecretoKey = stringPreferencesKey("aguinaldoSecreto")
/** El codigo propio (lifemusic.app/i/CODIGO): existe solo si la persona se inscribio. */
val AguinaldoCodigoKey = stringPreferencesKey("aguinaldoCodigo")
val AguinaldoApodoKey = stringPreferencesKey("aguinaldoApodo")
/** Esta instalacion empezo de cero (primer arranque de la app): solo asi puede ser invitada. */
val AguinaldoNuevoKey = booleanPreferencesKey("aguinaldoNuevo")
/** La invitacion: "" sin decidir, "confirmada:CODIGO" o "no" (dijo «No, gracias»). */
val AguinaldoInvitacionKey = stringPreferencesKey("aguinaldoInvitacion")
val AguinaldoUltimoEnvioKey = longPreferencesKey("aguinaldoUltimoEnvio")

// 2.2.0 · Canal de avisos (ficha docs/versiones/2.2.0/ficha-tecnica.md §3): la app solo lee, no manda nada de nadie.
/** El ultimo paquete que dio el servidor (avisos vigentes y textos remotos), tal cual, para mostrarlo sin red. */
val AvisosPaqueteKey = stringPreferencesKey("avisosPaquete")
val AvisosUltimaLecturaKey = longPreferencesKey("avisosUltimaLectura")
/** Avisos cerrados con la X, como «id|hasta»: no vuelven, y se olvidan cuando el aviso vence. */
val AvisosCerradosKey = stringSetPreferencesKey("avisosCerrados")
/** Avisos ya notificados o ya vistos en Inicio, como «id|hasta»: una sola notificacion por aviso. */
val AvisosNotificadosKey = stringSetPreferencesKey("avisosNotificados")

// 2.2.0 · Datos de la app (ficha docs/versiones/2.2.0/ficha-tecnica.md §2, §4–§6): fallas, estadisticas y registro.
/** Numero al azar de esta instalacion (UUID). No es la cuenta ni el telefono; «Borrar mis datos» lo cambia. */
val InstalacionIdKey = stringPreferencesKey("instalacionId")
/** Version de la pantalla de permiso que la persona ya vio (0 = nunca). Hasta verla, la app no manda nada. */
val PermisoDatosVersionKey = intPreferencesKey("permisoDatosVersion")
val PermisoDatosEnKey = longPreferencesKey("permisoDatosEn")
/** Los tres interruptores. Prendidos de entrada (decision de CG, 10-12); se apagan con un toque. */
val PermisoFallasKey = booleanPreferencesKey("permisoFallas")
val PermisoEstadisticasKey = booleanPreferencesKey("permisoEstadisticas")
val PermisoNombreKey = booleanPreferencesKey("permisoNombre")
/** El nombre con que la persona aparece en el registro (de entrada, el apodo del Aguinaldo o el nombre de Bandas). */
val NombreRegistroKey = stringPreferencesKey("nombreRegistro")
/** Los totales del dia para la señal de vida (minutos, partes usadas), en JSON, para no perderlos al cerrar la app. */
val UsoDelDiaKey = stringPreferencesKey("usoDelDia")

/** El estilo de Nova: «calida» (de fabrica), «energica», «breve» o «curiosa». */
val NovaEstiloKey = stringPreferencesKey("novaEstilo")

/** Bandas (2.0, beta; docs/versiones/2.0/bandas.md): apagada de fabrica, se prende en Ajustes. */
val BandasActivaKey = booleanPreferencesKey("bandasActiva")

/** Bandas: quien soy, sin cuentas. El id es publico; el secreto solo sale en la cabecera hacia el relevo. */
val BandasIdKey = stringPreferencesKey("bandasId")
val BandasSecretoKey = stringPreferencesKey("bandasSecreto")
val BandasNombreKey = stringPreferencesKey("bandasNombre")
val BandasColorKey = stringPreferencesKey("bandasColor")

/** Bandas: los codigos de mis bandas y de las que pedi entrar. */
val BandasCodigosKey = stringSetPreferencesKey("bandasCodigos")
