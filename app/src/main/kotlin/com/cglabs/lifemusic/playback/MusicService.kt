

@file:Suppress("DEPRECATION")

package com.cglabs.lifemusic.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.SQLException
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.net.ConnectivityManager
import android.os.Binder
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.cglabs.lifemusic.ActividadPrincipal
import com.cglabs.lifemusic.MainActivity
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.AudioNormalizationKey
import com.cglabs.lifemusic.constants.AudioOffload
import com.cglabs.lifemusic.constants.AudioQualityKey
import com.cglabs.lifemusic.constants.AutoDownloadOnLikeKey
import com.cglabs.lifemusic.constants.AutoLoadMoreKey
import com.cglabs.lifemusic.constants.AutoSkipNextOnErrorKey
import com.cglabs.lifemusic.constants.AutomixCierreEntradaDefault
import com.cglabs.lifemusic.constants.AutomixCierreEntradaKey
import com.cglabs.lifemusic.constants.AutomixCrossfadeKey
import com.cglabs.lifemusic.constants.AutomixEstilo
import com.cglabs.lifemusic.constants.AutomixEstiloKey
import com.cglabs.lifemusic.constants.AutomixModo
import com.cglabs.lifemusic.constants.AutomixModoKey
import com.cglabs.lifemusic.playback.audio.Riser
import com.cglabs.lifemusic.playback.audio.ReglaDeRadio
import com.cglabs.lifemusic.constants.MixedLargoKey
import com.cglabs.lifemusic.constants.CrossfadeDurationKey
import com.cglabs.lifemusic.constants.CrossfadeEnabledKey
import com.cglabs.lifemusic.constants.CrossfadeGaplessKey
import com.cglabs.lifemusic.constants.FundidoAlElegirKey
import com.cglabs.lifemusic.constants.DisableLoadMoreWhenRepeatAllKey
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.cglabs.lifemusic.constants.DiscordActivityNameKey
import com.cglabs.lifemusic.constants.DiscordActivityTypeKey
import com.cglabs.lifemusic.constants.DiscordTokenKey
import com.cglabs.lifemusic.constants.EnableDiscordRPCKey
import com.cglabs.lifemusic.constants.EnableLastFMScrobblingKey
import com.cglabs.lifemusic.constants.HideExplicitKey
import com.cglabs.lifemusic.constants.HideVideoSongsKey
import com.cglabs.lifemusic.constants.HistoryDuration
import com.cglabs.lifemusic.constants.LastFMSessionKey
import com.cglabs.lifemusic.constants.LastFMUseNowPlaying
import com.cglabs.lifemusic.constants.LastFMUseSendLikes
import com.cglabs.lifemusic.constants.MediaSessionConstants.CommandToggleLike
import com.cglabs.lifemusic.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.cglabs.lifemusic.constants.MediaSessionConstants.CommandToggleShuffle
import com.cglabs.lifemusic.constants.MediaSessionConstants.CommandToggleStartRadio
import com.cglabs.lifemusic.constants.PauseListenHistoryKey
import com.cglabs.lifemusic.constants.CambiarConVolumenKey
import com.cglabs.lifemusic.constants.NoVaConmigoAlbumesKey
import com.cglabs.lifemusic.constants.NoVaConmigoArtistasKey
import com.cglabs.lifemusic.constants.NoVaConmigoCancionesKey
import com.cglabs.lifemusic.constants.PauseOnMute
import com.cglabs.lifemusic.contenido.NoVaConmigo
import com.cglabs.lifemusic.constants.PersistentQueueKey
import com.cglabs.lifemusic.constants.PersistentShuffleAcrossQueuesKey
import com.cglabs.lifemusic.constants.PlayerVolumeKey

import com.cglabs.lifemusic.constants.RememberShuffleAndRepeatKey
import com.cglabs.lifemusic.constants.RepeatModeKey
import com.cglabs.lifemusic.constants.ResumeOnBluetoothConnectKey
import com.cglabs.lifemusic.constants.ScrobbleDelayPercentKey
import com.cglabs.lifemusic.constants.ScrobbleDelaySecondsKey
import com.cglabs.lifemusic.constants.ScrobbleMinSongDurationKey
import com.cglabs.lifemusic.constants.KaraokeVocalReductionKey
import com.cglabs.lifemusic.constants.KaraokeVocalStrengthKey
import com.cglabs.lifemusic.constants.ShowLyricsKey
import com.cglabs.lifemusic.constants.ShuffleModeKey
import com.cglabs.lifemusic.constants.ShufflePlaylistFirstKey
import com.cglabs.lifemusic.constants.PreloadLyricsEnabledKey
import com.cglabs.lifemusic.constants.PreloadNextSongEnabledKey
import com.cglabs.lifemusic.constants.PreloadNextSongLimitKey
import com.cglabs.lifemusic.constants.PreventDuplicateTracksInQueueKey
import com.cglabs.lifemusic.constants.SimilarContent
import com.cglabs.lifemusic.constants.SkipSilenceInstantKey
import com.cglabs.lifemusic.constants.EnvolventeAmplitudKey
import com.cglabs.lifemusic.constants.EnvolventeCrossfeedKey
import com.cglabs.lifemusic.constants.EnvolventeEnabledKey
import com.cglabs.lifemusic.constants.EnvolventePreset
import com.cglabs.lifemusic.constants.EnvolventeSalaKey
import com.cglabs.lifemusic.constants.EnvolventeTamano
import com.cglabs.lifemusic.constants.EnvolventeTamanoKey
import com.cglabs.lifemusic.constants.Orbita8dEnabledKey
import com.cglabs.lifemusic.constants.Orbita8dProfundidadKey
import com.cglabs.lifemusic.constants.Orbita8dSegundosKey
import com.cglabs.lifemusic.constants.SkipSilenceKey
import com.cglabs.lifemusic.constants.IpVersionKey
import com.music.innertube.models.IpVersion
import okhttp3.Dns
import java.net.InetAddress
import java.net.Inet4Address
import java.net.Inet6Address
import com.cglabs.lifemusic.db.MusicDatabase
import com.cglabs.lifemusic.db.entities.Event
import com.cglabs.lifemusic.db.entities.FormatEntity
import com.cglabs.lifemusic.db.entities.LyricsEntity
import com.cglabs.lifemusic.db.entities.RelatedSongMap
import com.cglabs.lifemusic.db.entities.Song
import com.cglabs.lifemusic.di.DownloadCache
import com.cglabs.lifemusic.di.PlayerCache
import com.cglabs.lifemusic.eq.EqualizerService
import com.cglabs.lifemusic.eq.audio.LevelMeterAudioProcessor
import com.cglabs.lifemusic.eq.audio.SurroundAudioProcessor
import com.cglabs.lifemusic.eq.audio.TransitionFilterAudioProcessor
import com.cglabs.lifemusic.playback.audio.ConduccionAutomix
import com.cglabs.lifemusic.playback.audio.FundidoAlElegir
import com.cglabs.lifemusic.playback.audio.EstiloTransicion
import com.cglabs.lifemusic.playback.audio.NivelTransicion
import com.cglabs.lifemusic.eq.audio.VocalReducerAudioProcessor
import com.cglabs.lifemusic.eq.audio.CustomEqualizerAudioProcessor
import com.cglabs.lifemusic.eq.data.EQProfileRepository
import com.cglabs.lifemusic.extensions.SilentHandler
import com.cglabs.lifemusic.extensions.collect
import com.cglabs.lifemusic.extensions.collectLatest
import com.cglabs.lifemusic.extensions.currentMetadata
import com.cglabs.lifemusic.extensions.findNextMediaItemById
import com.cglabs.lifemusic.extensions.mediaItems
import com.cglabs.lifemusic.extensions.metadata
import com.cglabs.lifemusic.extensions.setOffloadEnabled
import com.cglabs.lifemusic.extensions.toEnum
import com.cglabs.lifemusic.extensions.playbackSeedUri
import com.cglabs.lifemusic.extensions.toMediaItem
import com.cglabs.lifemusic.playback.toPersistQueue
import com.cglabs.lifemusic.playback.toQueue
import com.cglabs.lifemusic.appcore.updater.downloadmanager.UpdateNotificationProvider
import com.cglabs.lifemusic.lyrics.LyricsHelper
import com.cglabs.lifemusic.models.PersistPlayerState
import com.cglabs.lifemusic.models.PersistQueue
import com.cglabs.lifemusic.models.toMediaMetadata
import com.cglabs.lifemusic.db.entities.BeatInfoEntity
import com.cglabs.lifemusic.playback.audio.BeatAnalyzer
import com.cglabs.lifemusic.playback.audio.DetectorDeGolpes
import com.cglabs.lifemusic.playback.audio.SilenceDetectorAudioProcessor
import com.cglabs.lifemusic.playback.queues.EmptyQueue
import com.cglabs.lifemusic.playback.queues.Queue
import com.cglabs.lifemusic.playback.queues.YouTubeQueue
import com.cglabs.lifemusic.playback.queues.filterExplicit
import com.cglabs.lifemusic.playback.queues.filterVideoSongs
import com.cglabs.lifemusic.playback.queues.paginaConAlgo
import com.cglabs.lifemusic.utils.CoilBitmapLoader
import com.cglabs.lifemusic.ui.screens.settings.DiscordPresenceManager
import com.cglabs.lifemusic.utils.NetworkConnectivityObserver
import com.cglabs.lifemusic.utils.ScrobbleManager

import com.cglabs.lifemusic.utils.YTPlayerUtils
import com.cglabs.lifemusic.utils.dataStore
import com.cglabs.lifemusic.utils.get
import com.cglabs.lifemusic.utils.reportException
import com.cglabs.lifemusic.widget.LifeMusicWidgetManager
import com.cglabs.lifemusic.widget.MusicWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import com.cglabs.lifemusic.utils.isLocalMediaId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.seconds

private const val INSTANT_SILENCE_SKIP_STEP_MS = 15_000L
private const val INSTANT_SILENCE_SKIP_SETTLE_MS = 350L

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@androidx.annotation.OptIn(UnstableApi::class)
@AndroidEntryPoint
class MusicService :
    MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: com.cglabs.lifemusic.lyrics.LyricsHelper

    @Inject
    lateinit var syncUtils: com.cglabs.lifemusic.utils.SyncUtils

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    lateinit var equalizerService: EqualizerService

    @Inject
    lateinit var eqProfileRepository: EQProfileRepository

    @Inject
    lateinit var widgetManager: com.cglabs.lifemusic.widget.LifeMusicWidgetManager

    @Inject
    lateinit var listenTogetherManager: com.cglabs.lifemusic.listentogether.ListenTogetherManager
    

    private lateinit var audioManager: AudioManager
    private var controlesPantallaApagada: ControlesPantallaApagada? = null
    // Wi-Fi Lock: Prevents modern Wi-Fi 6/7 routers from putting the Wi-Fi chip into
    // low-power sleep mode while music is actively streaming in the background.
    // Without this, the router's power-saving protocol (Target Wake Time) causes
    // packet delays, leading to audio buffering or playback stopping after the screen turns off.
    private var wifiLock: android.net.wifi.WifiManager.WifiLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
    private var wasPlayingBeforeAudioFocusLoss = false
    private var hasAudioFocus = false
    private var reentrantFocusGain = false
    private var wasPlayingBeforeVolumeMute = false
    private var isPausedByVolumeMute = false
    var preferredDeviceId: Int? = null 
        private set

    private var crossfadeEnabled = false
    private var crossfadeDuration = 5000f
    private var crossfadeGapless = true
    private var crossfadeTriggerJob: Job? = null

    private var automixEnabled = false
    private var activeAutomixPlan: AutomixPlan? = null

    /** A secondary player buffered ahead of the trigger so the blend doesn't cold-start. */
    private data class PrebufferedTransition(
        val player: ExoPlayer,
        val plan: AutomixPlan?,
        val targetMediaId: String,
    )
    private var prebuffered: PrebufferedTransition? = null
    private val analysisDataSourceFactory by lazy { createDataSourceFactory() }
    private val beatAnalysisJobs = java.util.Collections.synchronizedMap(mutableMapOf<String, BeatAnalysisHandle>())
    private val immediateBeatAnalysisMutex = kotlinx.coroutines.sync.Mutex()
    private val lookaheadBeatAnalysisMutex = kotlinx.coroutines.sync.Mutex()

    private enum class BeatAnalysisPriority {
        IMMEDIATE,
        LOOKAHEAD,
    }

    private data class BeatAnalysisHandle(
        val priority: BeatAnalysisPriority,
        val job: Job,
    )

    // Single generous budget for both priorities: a lookahead fetch can be promoted to
    // immediate mid-download (see maybeAnalyzeBeat), so it must not have been started on a
    // shorter deadline that expires right when the track finally needs its beat data.
    private fun beatAnalysisTimeoutMs(priority: BeatAnalysisPriority): Long = 45_000L

    private data class AutomixPair(
        val currentId: String,
        val nextId: String,
    )

    /** Beat-aligned transition computed from cached BeatInfoEntity of both tracks. */
    private data class AutomixPlan(
        val currentId: String,
        val nextId: String,
        val triggerTimeMs: Long,
        val incomingStartMs: Long,
        val tempoRatio: Float,
        /** Harmonic correction on the incoming track's pitch, capped at ±3 semitones. */
        val pitchRatio: Float = 1f,
        /** DJ blend length: 16 beats of the outgoing track, clamped to sane bounds. */
        val overlapMs: Long,
        /** Cuanto se atrevio el planificador con este par. */
        val nivel: NivelTransicion = NivelTransicion.AL_BEAT,
        /** Como se ejecuta: lo elige el material, no el usuario. */
        val estilo: EstiloTransicion = EstiloTransicion.BLEND,
        /** 2.1.0 · Tempo y rejilla de las dos, para la rampa y para mantener la fase durante la mezcla. */
        val outBpm: Float = 0f,
        val inBpm: Float = 0f,
        val outFirstBeatMs: Long = 0L,
        val inFirstBeatMs: Long = 0L,
        /** Cuantos compases dura, para el aviso del reproductor. */
        val compases: Int = 0,
        /** 2.1.x · El riser suena solo si la persona eligio «Subida»; el Auto que cae en filtro no lo lleva. */
        val conRiser: Boolean = false,
    )

    private data class AutomixPlanResult(
        val plan: AutomixPlan?,
        val pairAnalyzed: Boolean,
    )

    /** Live state of the automix engine, surfaced in the player debug overlay. */
    data class AutomixDebugInfo(
        val status: String,
        val outBpm: Float? = null,
        val outConfidence: Float? = null,
        val outMixOutMs: Long? = null,
        val inBpm: Float? = null,
        val inConfidence: Float? = null,
        val inMixInMs: Long? = null,
        val triggerTimeMs: Long? = null,
        val incomingStartMs: Long? = null,
        val tempoRatio: Float? = null,
        val estilo: String? = null,
        /** 2.1.0 · Compases de la transicion planeada, para el aviso «Mixed Editor · Subida de 8 compases». */
        val compases: Int? = null,
        /** 2.1.x · Cuanto dura la mezcla planeada, para la vista de las ondas. */
        val overlapMs: Long? = null,
    )

    val automixDebugInfo = MutableStateFlow<AutomixDebugInfo?>(null)

    /**
     * 2.1.0 · Tocadiscos del Mixed Editor: la transicion que esta sonando, para que la pantalla siga el golpe
     * (el golpe 9 de la coreografia es [inicioMs]). Se deja puesta al terminar: la pantalla sabe por la hora
     * cuando acabo, y la siguiente transicion la reemplaza.
     */
    data class TransicionEnCurso(
        val inicioMs: Long,
        val golpeMs: Float,
        val deId: String?,
        val deArte: String?,
        val aId: String?,
        val aArte: String?,
        val conPlan: Boolean,
        /** 2.1.x · Para la vista de mezcla: cuanto dura y desde donde suena cada una. */
        val duracionMs: Long = 0L,
        val salienteDesdeMs: Long = 0L,
        val entranteDesdeMs: Long = 0L,
    )

    val transicionEnCurso = MutableStateFlow<TransicionEnCurso?>(null)

    // ── 2.1.x · Automix v2: el mapa de cada cancion (ondas, secciones y puntos de mezcla) ──
    private val intentosDeMapa = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val mapasEnMemoria = android.util.LruCache<String, com.cglabs.lifemusic.playback.audio.MapaDeCancion>(8)

    /** El ultimo id con mapa nuevo: la pantalla vuelve a mirar cuando cambia. */
    val mapaNuevo = MutableStateFlow<String?>(null)

    private fun archivoDeMapa(id: String) =
        java.io.File(filesDir, "mapas/" + id.replace(Regex("[^A-Za-z0-9_-]"), "_").takeLast(100) + ".mapa")

    /** El mapa guardado de una cancion, o null si todavia no se escucho entera (o su comienzo). Leer fuera del hilo principal. */
    fun mapaDe(id: String): com.cglabs.lifemusic.playback.audio.MapaDeCancion? {
        mapasEnMemoria.get(id)?.let { return it }
        val mapa = com.cglabs.lifemusic.playback.audio.MapaDeCancion.leer(archivoDeMapa(id)) ?: return null
        mapasEnMemoria.put(id, mapa)
        return mapa
    }

    private fun guardarMapa(id: String, mapa: com.cglabs.lifemusic.playback.audio.MapaDeCancion) {
        runCatching { mapa.guardar(archivoDeMapa(id)) }
        mapasEnMemoria.put(id, mapa)
        android.util.Log.i(
            "LifeMusicMapa",
            "$id: ${mapa.compases.size} compases, ${mapa.duracionMs / 1000} s, secciones=" +
                mapa.secciones.joinToString { "${it.tipo.name.lowercase()}@${it.desde}" } +
                " puntos=" + mapa.puntos.joinToString { "${it.tipo.name.lowercase()}/${it.motivo.name.lowercase()}@${it.ms / 1000}s" },
        )
        mapaNuevo.value = id
    }

    /** 2.1.x · La mesa: puntos elegidos a mano, por cancion. La proxima mezcla de esa cancion los usa. */
    /** 2.1.x · Canciones cuya letra ya se intento mejorar en esta sesion (una vez cada una). */
    private val letrasReintentadas = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    /** Una letra guardada que vale la pena volver a buscar: vacia, no encontrada o sin sincronizar. */
    private fun letraMejorable(letra: String): Boolean = runCatching {
        letra.isBlank() || letra == LyricsEntity.LYRICS_NOT_FOUND ||
            com.cglabs.lifemusic.lyrics.EleccionDeLetra.sincronia(letra) == com.cglabs.lifemusic.lyrics.EleccionDeLetra.Sincronia.NINGUNA
    }.getOrDefault(false)

    /** Si la nueva es de verdad mejor que la guardada, con el mismo puntaje que elige entre proveedores. */
    private fun letraMejor(nueva: String, vieja: String, m: com.cglabs.lifemusic.models.MediaMetadata): Boolean {
        if (nueva.isBlank() || nueva == LyricsEntity.LYRICS_NOT_FOUND) return false
        if (vieja.isBlank() || vieja == LyricsEntity.LYRICS_NOT_FOUND) return true
        val artistas = m.artists.joinToString { it.name }
        fun puntaje(letra: String) = com.cglabs.lifemusic.lyrics.EleccionDeLetra.evaluar(
            com.cglabs.lifemusic.lyrics.EleccionDeLetra.Candidata("", letra, 0), m.title, artistas, m.duration,
        ).puntaje
        return runCatching { puntaje(nueva) > puntaje(vieja) }.getOrDefault(false)
    }

    private val entradaElegida = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val salidaElegida = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** La mesa pide el mapa de una cancion que todavia no tiene. */
    fun escucharParaLaMesa(id: String) = maybeAnalyzeBeat(id, BeatAnalysisPriority.IMMEDIATE)

    fun elegirEntrada(id: String, ms: Long) {
        entradaElegida[id] = ms
        android.util.Log.i("LifeMusicMapa", "$id: entrada elegida en la mesa en ${ms / 1000} s")
        replanificarMezcla()
    }

    fun elegirSalida(id: String, ms: Long) {
        salidaElegida[id] = ms
        android.util.Log.i("LifeMusicMapa", "$id: salida elegida en la mesa en ${ms / 1000} s")
        replanificarMezcla()
    }

    private fun anotarTransicion(saliente: Player, entrante: Player, conPlan: Boolean) {
        val bpm = automixDebugInfo.value?.outBpm?.takeIf { it > 0f }
        val de = saliente.currentMediaItem
        val a = entrante.currentMediaItem
        transicionEnCurso.value = TransicionEnCurso(
            inicioMs = android.os.SystemClock.elapsedRealtime(),
            golpeMs = bpm?.let { 60_000f / it } ?: 600f,
            deId = de?.mediaId,
            deArte = de?.let { com.cglabs.lifemusic.ui.player.tocadiscos.Tocadiscos.arte(it) },
            aId = a?.mediaId,
            aArte = a?.let { com.cglabs.lifemusic.ui.player.tocadiscos.Tocadiscos.arte(it) },
            conPlan = conPlan,
            duracionMs = activeAutomixPlan?.overlapMs ?: crossfadeDuration.toLong(),
            salienteDesdeMs = saliente.currentPosition,
            entranteDesdeMs = entrante.currentPosition,
        )
    }

    /**
     * Progreso del reto de la semana, en vivo. Los eventos de escucha solo se
     * escriben al ACABAR cada cancion, asi que ademas de lo que ya cuenta la
     * base ([minutosHoy], [minutosTotal]) se llevan los segundos de la cancion
     * en curso, que se sumaran cuando termine. Es lo que hace que el usuario
     * vea subir sus minutos mientras escucha, y no solo al reabrir la pantalla.
     */

    /** Lo que el usuario pidio para el envolvente, ya en 0..1; todo a cero = apagado. */
    data class EnvolventeParams(
        val amplitud: Float = 0f,
        val crossfeed: Float = 0f,
        val sala: Float = 0f,
        val tamano: SurroundAudioProcessor.Sala = SurroundAudioProcessor.Sala.MEDIA,
        /** El 8D va aparte: se puede prender sin el envolvente. */
        val orbita: Float = 0f,
        val segundosPorVuelta: Float = SurroundAudioProcessor.VUELTA_NORMAL_S,
    ) {
        fun aplicar(p: SurroundAudioProcessor) {
            p.setParams(amplitud, crossfeed, sala, tamano)
            p.setOrbita(orbita, segundosPorVuelta)
        }
    }

    /** Lo que suena ahora, 0..1, para el fondo del modo ambiente (ver LevelMeterAudioProcessor). */
    data class NivelAudio(val nivel: Float = 0f, val graves: Float = 0f)
    val nivelAudio = MutableStateFlow(NivelAudio())
    @Volatile private var midiendoNivel = false


    /**
     * Copia el audio de una cancion a un fichero, para el clip: de la cache del
     * reproductor si es de YouTube (misma fuente que el analizador de ritmo),
     * o del propio fichero si es local. Tope de 40 MB: sobra para cualquier
     * cancion en Opus/AAC.
     */
    suspend fun copiarAudioParaClip(mediaId: String, destino: java.io.File): Boolean = withContext(Dispatchers.IO) {
        try {
            if (mediaId.isLocalMediaId()) {
                contentResolver.openInputStream(android.net.Uri.parse(mediaId))?.use { entrada ->
                    destino.outputStream().use { entrada.copyTo(it) }
                } ?: return@withContext false
                return@withContext true
            }
            val fuente = analysisDataSourceFactory.createDataSource()
            try {
                // La misma URI semilla que usa el reproductor: asi pasa por las caches
                // (descarga y reproduccion) y solo baja lo que falte.
                fuente.open(DataSpec.Builder().setUri(playbackSeedUri(mediaId).toUri()).setKey(mediaId).build())
                destino.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (total < 40L * 1024 * 1024) {
                        val n = fuente.read(buf, 0, buf.size)
                        if (n == C.RESULT_END_OF_INPUT) break
                        out.write(buf, 0, n)
                        total += n
                    }
                }
            } catch (e: Exception) {
                // Si la descarga se corta a medias nos quedamos con lo que llego;
                // el renderizador decide si el tramo alcanza.
                android.util.Log.w("LifeMusicClip", "copiarAudioParaClip se corto en ${destino.length()} bytes", e)
            } finally {
                runCatching { fuente.close() }
            }
            destino.length() > 64 * 1024
        } catch (e: Exception) {
            android.util.Log.w("LifeMusicClip", "copiarAudioParaClip fallo", e)
            false
        }
    }
    // 2.1.x · El compas para el reproductor «Gota» (DetectorDeGolpes): solo mientras esta abierto y sonando aqui.
    /** Un golpe: cuando se oye y que tan fuerte es. Fuerza -1 = se salto el audio, los pendientes ya no valen. */
    class Golpe(val cuandoNs: Long, val fuerza: Float)
    val golpes = kotlinx.coroutines.flow.MutableSharedFlow<Golpe>(
        extraBufferCapacity = 48,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    @Volatile private var oyendoGolpes = false
    @Volatile private var tempoSugerido = 0f
    private var golpesContados = 0

    fun oirGolpes(activo: Boolean) {
        oyendoGolpes = activo
        playerMeters.values.forEach { it.golpesActivo = activo }
    }

    /** El tempo ya analizado de la cancion (el del Mixed Editor), para no irse al doble o a la mitad. */
    suspend fun sugerirTempoDe(id: String) {
        val bpm = withContext(Dispatchers.IO) {
            mapaDe(id)?.bpm?.takeIf { it > 40f }
                ?: database.beatInfo(id)?.vigente()?.takeIf { it.bpm > 40f && it.confidence > 0.5f }?.bpm ?: 0f
        }
        tempoSugerido = bpm
        playerMeters.values.forEach { it.bpmSugerido = bpm }
    }

    /** El modo ambiente lo enciende al entrar y lo apaga al salir; apagado no cuesta nada. */
    fun medirNivel(activo: Boolean) {
        midiendoNivel = activo
        playerMeters.values.forEach { it.activo = activo }
        if (!activo) nivelAudio.value = NivelAudio()
    }
    data class ProgresoReto(
        val minutosHoy: Int = 0,
        val minutosTotal: Int = 0,
        val segundosEnCurso: Int = 0,
        val reproduciendo: Boolean = false,
    )

    val progresoReto = MutableStateFlow(ProgresoReto())

    /** Relee de la base lo que cuenta el reto. Barato: siete sumas. */
    fun refrescarProgresoReto(reiniciarEnCurso: Boolean = false) {
        if (!com.cglabs.lifemusic.concurso.Concurso.visible()) return
        scope.launch {
            val porDia = withContext(Dispatchers.IO) { com.cglabs.lifemusic.concurso.Concurso.minutosPorDia(database) }
            val actual = progresoReto.value
            progresoReto.value = actual.copy(
                minutosHoy = com.cglabs.lifemusic.concurso.Concurso.minutosHoy(porDia),
                minutosTotal = com.cglabs.lifemusic.concurso.Concurso.totalContado(porDia),
                segundosEnCurso = if (reiniciarEnCurso) 0 else actual.segundosEnCurso,
                reproduciendo = player.isPlaying,
            )
        }
    }

    /** Estilo de la transicion en curso, o null fuera de una. Lo lee la voz de Life Line. */
    val automixEstilo = MutableStateFlow<EstiloTransicion?>(null)

    /**
     * Resultado de una transicion ya ocurrida: si fue al beat o un fundido plano,
     * y por que. Es lo que falta para mejorar Automix con datos y no a ciegas:
     * el motor decide bien cuando tiene analisis de las dos pistas, y lo que se
     * nota es cuantas veces NO lo tiene. Se guardan las ultimas 50, en el
     * telefono, sin salir de el.
     */
    data class TransicionAutomix(val enMs: Long, val alBeat: Boolean, val motivo: String)

    val transicionesAutomix = MutableStateFlow<List<TransicionAutomix>>(emptyList())

    private fun registrarTransicion(alBeat: Boolean, estilo: EstiloTransicion?) {
        val motivo = if (alBeat) (estilo?.name?.lowercase() ?: "beat")
        else automixDebugInfo.value?.status?.removePrefix("fallback: ")?.ifBlank { null } ?: "sin plan"
        val lista = (transicionesAutomix.value + TransicionAutomix(System.currentTimeMillis(), alBeat, motivo))
            .takeLast(MAX_TRANSICIONES)
        transicionesAutomix.value = lista
        scope.launch(Dispatchers.IO) {
            runCatching {
                filesDir.resolve(TRANSICIONES_FILE).writeText(
                    lista.joinToString("\n") { "${it.enMs}|${if (it.alBeat) 1 else 0}|${it.motivo}" }
                )
            }
        }
    }

    private fun cargarTransiciones() {
        runCatching {
            val f = filesDir.resolve(TRANSICIONES_FILE)
            if (!f.exists()) return
            transicionesAutomix.value = f.readLines().mapNotNull { linea ->
                val t = linea.split('|', limit = 3)
                if (t.size < 3) null else TransicionAutomix(t[0].toLong(), t[1] == "1", t[2])
            }.takeLast(MAX_TRANSICIONES)
        }
    }

    private val secondaryPlayerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            Timber.tag(TAG).e(error, "Secondary player error")
            secondaryPlayer?.stop()
            secondaryPlayer?.clearMediaItems()
            secondaryPlayer = null
        }
    }

    private var scope = CoroutineScope(Dispatchers.Main) + Job()

    private val binder = MusicBinder()

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    private lateinit var connectivityManager: ConnectivityManager
    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(false)

    private lateinit var audioQuality: com.cglabs.lifemusic.constants.AudioQuality
    private lateinit var ipVersion: IpVersion

    private var currentQueue: Queue = EmptyQueue

    /** 15-12 · La carga de la página siguiente de la cola, y de cuál cola es. Nunca hay dos a la vez. */
    private var cargaDeMas: Job? = null
    private var colaDeLaCarga: Queue? = null
    var queueTitle: String? = null

    val currentMediaMetadata = MutableStateFlow<com.cglabs.lifemusic.models.MediaMetadata?>(null)
    private val currentSong =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                database.song(mediaMetadata?.id)
            }.stateIn(scope, SharingStarted.Lazily, null)
    private val currentFormat =
        currentMediaMetadata.flatMapLatest { mediaMetadata ->
            database.format(mediaMetadata?.id)
        }

    lateinit var playerVolume: MutableStateFlow<Float>
    val isMuted = MutableStateFlow(false)

    private fun restorePlayerVolume(volume: Float): Float =
        if (volume.isNaN() || volume <= 0f) 1f else volume.coerceAtMost(1f)

    fun toggleMute() {
        val newMutedState = !isMuted.value
        isMuted.value = newMutedState
        
        player.volume = if (newMutedState) 0f else playerVolume.value * duckNova
    }

    fun setMuted(muted: Boolean) {
        isMuted.value = muted
        
        
        player.volume = if (muted) 0f else playerVolume.value * duckNova
    }

    fun setPreferredAudioDevice(deviceId: Int?) { 
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val deviceInfo = devices.find { it.id == deviceId }
            player.setPreferredAudioDevice(deviceInfo)
            preferredDeviceId = deviceId
        }
    }


    lateinit var sleepTimer: SleepTimer

    @Inject
    @PlayerCache
    lateinit var playerCache: SimpleCache

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    lateinit var player: ExoPlayer
        private set
    private var secondaryPlayer: ExoPlayer? = null
    private var fadingPlayer: ExoPlayer? = null
    val isCrossfading = MutableStateFlow(false)

    /**
     * 2.1.0 · Mixed Editor: se esta mezclando esta sesion (el boton «Mezclar»). Prende la mezcla
     * al compas del Automix sin tocar los Ajustes de la persona; se apaga al cerrar la app o con
     * [dejarDeMezclar].
     */
    val mixedEditor = MutableStateFlow(false)

    fun dejarDeMezclar() {
        mixedEditor.value = false
    }

    /**
     * 2.1.0 · Mixed Editor: los golpes, el BPM y la tonalidad de cada cancion antes de mezclar.
     * Lee lo ya guardado y analiza lo que falta, de una en una (es lo que hace el Automix cuando
     * le toca a cada cancion, adelantado). [alTerminar] avisa por cada una, con o sin datos.
     */
    suspend fun analizarParaMezcla(ids: List<String>, alTerminar: (String, BeatInfoEntity?) -> Unit) {
        for (id in ids) {
            val inicio = android.os.SystemClock.elapsedRealtime()
            val guardada = withContext(Dispatchers.IO) { database.beatInfo(id)?.vigente() }
            // 2.1.0 · Sin el tempo del final o del comienzo (filas de antes) tambien se vuelve a escuchar.
            if (guardada == null || guardada.bpm <= 0f || guardada.bpmSalida == null || guardada.bpmEntrada == null) {
                maybeAnalyzeBeat(id, BeatAnalysisPriority.IMMEDIATE)
                val trabajo = synchronized(beatAnalysisJobs) { beatAnalysisJobs[id]?.job }
                trabajo?.join()
            }
            val info = withContext(Dispatchers.IO) { database.beatInfo(id) }
            android.util.Log.i(
                "LifeMusicMixed",
                "$id: " + (if (guardada != null && guardada.bpm > 0f) "ya analizada" else "analizada ahora") +
                    " en ${android.os.SystemClock.elapsedRealtime() - inicio} ms, bpm=${info?.bpm} confianza=${info?.confidence} tono=${info?.keyPitchClass}",
            )
            alTerminar(id, info)
        }
    }
    val isAutomixing = MutableStateFlow(false)
    private var crossfadeJob: Job? = null

    /** 2.1.1 · La persona salto en plena mezcla: al cerrar el fundido se vuelve a planear la siguiente. */
    private var mezclaCortadaPorSalto = false

    private lateinit var mediaSession: MediaLibrarySession

    
    private val playerInitialized = MutableStateFlow(false)
    val isPlayerReady: kotlinx.coroutines.flow.StateFlow<Boolean> = playerInitialized.asStateFlow()

    
    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow = _playerFlow.asStateFlow()

    private val playerSilenceProcessors = HashMap<Player, SilenceDetectorAudioProcessor>()

    /**
     * Procesador de reduccion de voz del modo karaoke. Publico porque la pantalla
     * de karaoke necesita preguntarle si la grabacion que suena es mono, y eso
     * solo lo sabe quien ve las muestras.
     */
    var vocalReducer: VocalReducerAudioProcessor? = null
        private set
    private val playerFilters = HashMap<Player, TransitionFilterAudioProcessor>()
    // Un envolvente por plato: los dos del Automix suenan igual de anchos.
    private val playerSurround = HashMap<Player, SurroundAudioProcessor>()
    // Medidor de nivel por plato; solo mide mientras el modo ambiente mira.
    private val playerMeters = HashMap<Player, LevelMeterAudioProcessor>()
    @Volatile private var envolventeActual: EnvolventeParams = EnvolventeParams()


    private val instantSilenceSkipEnabled = MutableStateFlow(false)

    private var isAudioEffectSessionOpened = false
    private var loudnessEnhancer: LoudnessEnhancer? = null
    // Holds the outgoing track's enhancer alive through the crossfade so its normalization
    // isn't stripped mid-fade (which would make a heavily-cut track jump louder as it fades).
    private var fadingLoudnessEnhancer: LoudnessEnhancer? = null
    private var lastPresenceToken: String? = null


    private var lastPlaybackSpeed = 1.0f
    private var discordUpdateJob: kotlinx.coroutines.Job? = null

    private var scrobbleManager: ScrobbleManager? = null

    private var listenBrainzEnabled = false
    private var listenBrainzToken = ""
    private var listenBrainzCurrentStartTs: Long = 0L
    private var listenBrainzCurrentMediaId: String? = null

    // Cached playback preferences kept in sync with DataStore.
    private var cachedRepeatMode: Int = REPEAT_MODE_OFF
    private var cachedShuffleEnabled: Boolean = false
    private var cachedPreloadEnabled: Boolean = true
    private var cachedPreloadLimit: Int = 1
    private var cachedPreloadLyrics: Boolean = true

    val automixItems = MutableStateFlow<List<MediaItem>>(emptyList())

    
    private var originalQueueSize: Int = 0

    private var consecutivePlaybackErr = 0
    private var retryJob: Job? = null
    private var retryCount = 0
    private var silenceSkipJob: Job? = null

    
    private val songUrlCache = HashMap<String, Pair<String, Long>>()

    
    private val bypassCacheForQualityChange = mutableSetOf<String>()

    
    private var currentMediaIdRetryCount = mutableMapOf<String, Int>()
    private val MAX_RETRY_PER_SONG = 3
    private val RETRY_DELAY_MS = 1000L

    
    private val recentlyFailedSongs = mutableSetOf<String>()
    private var failedSongsClearJob: Job? = null

    
    var castConnectionHandler: CastConnectionHandler? = null
        private set

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    refrescarControlesPantallaApagada()
                    if (!player.isPlaying) {
                        scope.launch(Dispatchers.IO) {
                            DiscordPresenceManager.stop()
                        }
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    refrescarControlesPantallaApagada()
                    if (player.isPlaying) {
                        scope.launch {
                            currentSong.value?.let { song ->
                                ensurePresenceManager()
                            }
                        }
                    }
                }
            }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            super.onAudioDevicesAdded(addedDevices)
            val hasBluetooth = addedDevices?.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            } == true

            if (hasBluetooth) {
                if (dataStore.get(ResumeOnBluetoothConnectKey, false)) {
                    if (player.playbackState == Player.STATE_READY && !player.isPlaying) {
                        player.play()
                    }
                }
            }
        }
    }

    override fun startForegroundService(service: Intent): android.content.ComponentName? {
        return try {
            super.startForegroundService(service)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                Timber.e(e, "Suppressed ForegroundServiceStartNotAllowedException in MusicService")
                null
            } else {
                throw e
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        instancia = java.lang.ref.WeakReference(this)

        
        // Workaround for ForegroundServiceStartNotAllowedException
        setListener(object : Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                Timber.tag(TAG).e("ForegroundServiceStartNotAllowedException caught by MediaSessionService listener")
                reportException(Exception("ForegroundServiceStartNotAllowedException caught by MediaSessionService listener"))
            }
        })
        
        playerInitialized.value = false

        scrobbleManager = ScrobbleManager(scope)

        scope.launch {
            dataStore.data.map { (try { it[EnableLastFMScrobblingKey] } catch(e: Exception) { null }) ?: false }.distinctUntilChanged().collect {
                scrobbleManager?.enableScrobbling = it
            }
        }
        scope.launch {
            dataStore.data.map { (try { it[LastFMUseNowPlaying] } catch(e: Exception) { null }) ?: false }.distinctUntilChanged().collect {
                scrobbleManager?.useNowPlaying = it
            }
        }
        scope.launch {
            dataStore.data.map { (try { it[LastFMUseSendLikes] } catch(e: Exception) { null }) ?: false }.distinctUntilChanged().collect {
                scrobbleManager?.useSendLikes = it
            }
        }
        scope.launch {
            dataStore.data.map { (try { it[LastFMSessionKey] } catch(e: Exception) { null }) }.distinctUntilChanged().collect { sessionKey ->
                com.cglabs.lifemusic.utils.lastfm.LastFM.sessionKey = sessionKey
            }
        }        
        

        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.music_player),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            val pending = PendingIntent.getActivity(
                this,
                0,
                Intent(this, ActividadPrincipal.clase),
                PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.music_player))
                .setContentText("")
                .setSmallIcon(R.drawable.ic_stat_lifemusic)  
                .setContentIntent(pending)
                .setOngoing(true)
                .build()
            startForeground(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to create foreground notification")
            reportException(e)
        }

        setMediaNotificationProvider(
            UpdateNotificationProvider(
                this,
                { NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.music_player
            )
                .apply {
                    setSmallIcon(R.drawable.ic_stat_lifemusic)
                },
        )
        player = createExoPlayer()
        _playerFlow.value = player
        player.addListener(this@MusicService)
        sleepTimer = SleepTimer(scope, player)
        player.addListener(sleepTimer)
        playerInitialized.value = true
        Timber.tag(TAG).d("Player successfully initialized")

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        controlesPantallaApagada = ControlesPantallaApagada(
            context = this,
            audioManager = audioManager,
            estaSonando = {
                player.playWhenReady &&
                    (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)
            },
            alSeguir = { player.play() },
            alPausar = { player.pause() },
            alSiguiente = { player.seekToNextMediaItem() },
            alAnterior = { player.seekToPreviousMediaItem() },
        )
        scope.launch {
            dataStore.data
                .map { it[CambiarConVolumenKey] ?: false }
                .distinctUntilChanged()
                .collect {
                    controlesPantallaApagada?.setUserEnabled(it)
                    refrescarControlesPantallaApagada()
                }
        }
        abandonAudioFocus()
        setupAudioFocusRequest()

        mediaLibrarySessionCallback.apply {
            toggleLike = ::toggleLike
            toggleStartRadio = ::toggleStartRadio
            toggleLibrary = ::toggleLibrary
        }
        mediaSession =
            MediaLibrarySession
                .Builder(this, player, mediaLibrarySessionCallback)
                .setSessionActivity(
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, ActividadPrincipal.clase),
                        PendingIntent.FLAG_IMMUTABLE,
                    ),
                ).setBitmapLoader(CoilBitmapLoader(this, scope))
                .build()
        player.repeatMode = dataStore.get(RepeatModeKey, REPEAT_MODE_OFF)

        
        if (dataStore.get(RememberShuffleAndRepeatKey, true)) {
            player.shuffleModeEnabled = dataStore.get(ShuffleModeKey, false)
        }

        
        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({ controllerFuture.get() }, MoreExecutors.directExecutor())

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        val screenStateFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenStateReceiver, screenStateFilter)

        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)

        audioQuality = dataStore.get(AudioQualityKey).toEnum(com.cglabs.lifemusic.constants.AudioQuality.AUTO)
        ipVersion = dataStore.get(IpVersionKey).toEnum(IpVersion.AUTO)
        playerVolume = MutableStateFlow(restorePlayerVolume(dataStore.get(PlayerVolumeKey, 1f)))

        
        initializeCast()

        
        scope.launch {
            // Aqui se saltaba al mismo punto de la cancion para que el cambio entrara. Desde la 2.3.0 el
            // ecualizador pasa de un ajuste a otro con un fundido de 30 ms: mover una banda ya no corta.
            eqProfileRepository.activeProfile.collect { profile ->
                if (profile != null) equalizerService.applyProfile(profile) else equalizerService.disable()
            }
        }

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected
                if (isConnected && waitingForNetworkConnection.value) {
                    triggerRetry()
                }
                
                if (isConnected && player.isPlaying) {
                    val mediaId = player.currentMetadata?.id
                    if (mediaId != null) {
                        database.song(mediaId).first()?.let { song ->
                            ensurePresenceManager()
                        }
                    }
                }
            }
        }

        
        scope.launch {
            dataStore.data
                .map { 
                    val listenBrainz = it[com.cglabs.lifemusic.constants.ListenBrainzEnabledKey] ?: false
                    val dataSaver = it[com.cglabs.lifemusic.constants.DataSaverEnabledKey] ?: false
                    if (dataSaver) false else listenBrainz
                }
                .distinctUntilChanged()
                .collect { listenBrainzEnabled = it }
        }

        scope.launch {
            dataStore.data
                .map { it[com.cglabs.lifemusic.constants.ListenBrainzTokenKey] ?: "" }
                .distinctUntilChanged()
                .collect { listenBrainzToken = it }
        }

        // 2.0 · Nova (vista previa): vive aqui para hablar tambien con la pantalla apagada.
        nova = com.cglabs.lifemusic.nova.NovaLocutor(this, novaScope, mezclaNova)
        novaScope.launch {
            dataStore.data
                .map { it[com.cglabs.lifemusic.constants.NovaActivaKey] ?: false }
                .distinctUntilChanged()
                .collect {
                    nova?.activar(it)
                    if (!it) com.cglabs.lifemusic.nova.NovaSesion.apagar()
                }
        }
        // Personalizar: como le dice a la persona (o el primer nombre de la cuenta) y su propio nombre.
        novaScope.launch {
            dataStore.data
                .map {
                    Triple(
                        it[com.cglabs.lifemusic.constants.AccountNameKey],
                        it[com.cglabs.lifemusic.constants.NovaComoTeDiceKey],
                        it[com.cglabs.lifemusic.constants.NovaNombreKey],
                    )
                }
                .distinctUntilChanged()
                .collect { (cuenta, comoTeDice, nombreDJ) ->
                    nova?.nombre = comoTeDice?.trim()?.takeIf { it.isNotEmpty() }?.take(24)
                        ?: com.cglabs.lifemusic.nova.NovaFrases.primerNombre(cuenta)
                    nova?.nombreDJ = nombreDJ?.trim()?.takeIf { it.isNotEmpty() }?.take(20) ?: "Nova"
                }
        }
        // Cada cuantas canciones habla: tambien el largo de cada bloque.
        novaScope.launch {
            dataStore.data
                .map { (it[com.cglabs.lifemusic.constants.NovaCadaKey] ?: 1).coerceIn(1, 8) }
                .distinctUntilChanged()
                .collect { nova?.cada = it }
        }
        // El estilo de Nova: como lo dice.
        novaScope.launch {
            dataStore.data
                .map { com.cglabs.lifemusic.nova.NovaFrases.estilo(it[com.cglabs.lifemusic.constants.NovaEstiloKey]) }
                .distinctUntilChanged()
                .collect { nova?.estilo = it }
        }
        novaScope.launch {
            dataStore.data
                .map { it[com.cglabs.lifemusic.constants.NovaSoloSubtitulosKey] ?: false }
                .distinctUntilChanged()
                .collect { nova?.soloSubtitulos = it }
        }
        novaScope.launch {
            dataStore.data
                .map { com.cglabs.lifemusic.nova.RitmoNova.de(it[com.cglabs.lifemusic.constants.NovaRitmoKey]) }
                .distinctUntilChanged()
                .collect { nova?.ritmo = it }
        }
        novaScope.launch {
            dataStore.data
                .map { com.cglabs.lifemusic.nova.EntradaNova.de(it[com.cglabs.lifemusic.constants.NovaEntradaKey]) }
                .distinctUntilChanged()
                .collect { nova?.entrada = it }
        }
        novaScope.launch {
            dataStore.data
                .map { it[com.cglabs.lifemusic.constants.NovaRegionKey] ?: "latam" }
                .distinctUntilChanged()
                .collect { nova?.region(it) }
        }
        // La voz HD elegida (o vacio: la del telefono).
        novaScope.launch {
            dataStore.data
                .map { it[com.cglabs.lifemusic.constants.NovaVozHDKey] ?: "" }
                .distinctUntilChanged()
                .collect { nova?.elegirVoz(it) }
        }
        novaScope.launch { currentMediaMetadata.collect { nova?.sonando(it) } }
        // Si le das «me gusta» a lo que suena con Nova al aire, ella sonrie y da un saltito.
        novaScope.launch {
            var antes: Pair<String?, Boolean>? = null
            currentSong.collect { cancion ->
                val ahora = cancion?.id to (cancion?.song?.liked == true)
                val previo = antes
                antes = ahora
                if (previo != null && previo.first == ahora.first && !previo.second && ahora.second &&
                    com.cglabs.lifemusic.nova.NovaSesion.alAire.value
                ) {
                    com.cglabs.lifemusic.nova.NovaSesion.gesto(com.cglabs.lifemusic.nova.NovaSesion.Gesto.ALEGRE)
                }
            }
        }

        var isFirstQualityEmit = true
        scope.launch {
            dataStore.data
                .map { 
                    val qualityStr = (try { it[AudioQualityKey] } catch(e: Exception) { null })
                    val quality = qualityStr?.let { value ->
                        com.cglabs.lifemusic.constants.AudioQuality.entries.find { enumVal -> enumVal.name == value }
                    } ?: com.cglabs.lifemusic.constants.AudioQuality.AUTO
                    val dataSaver = it[com.cglabs.lifemusic.constants.DataSaverEnabledKey] ?: false
                    // Ahorro de datos: la baja, siempre (antes no podia bajar: solo habia una).
                    if (dataSaver) com.cglabs.lifemusic.constants.AudioQuality.LOW else quality
                }
                .distinctUntilChanged()
                .collect { newQuality ->
                    val oldQuality = audioQuality
                    audioQuality = newQuality

                    
                    if (isFirstQualityEmit) {
                        isFirstQualityEmit = false
                        Timber.tag("MusicService").i("QUALITY INIT: $newQuality")
                        return@collect
                    }

                    Timber.tag("MusicService").i("QUALITY CHANGED: $oldQuality -> $newQuality")

                    Timber.tag("MusicService").i("QUALITY CHANGED: $oldQuality -> $newQuality. Will take effect starting from the next song.")
                    descartarPrecargadas()
                }
        }

        
        scope.launch {
            dataStore.data
                .map { (try { it[IpVersionKey] } catch(e: Exception) { null })?.toEnum(IpVersion.AUTO) ?: IpVersion.AUTO }
                .distinctUntilChanged()
                .collect { newIpVersion ->
                    val oldIpVersion = ipVersion
                    ipVersion = newIpVersion

                    if (isFirstQualityEmit) return@collect

                    Timber.tag("MusicService").i("IP VERSION CHANGED: $oldIpVersion -> $newIpVersion")

                    
                    val mediaId = player.currentMediaItem?.mediaId ?: return@collect
                    val currentPosition = player.currentPosition
                    val currentIndex = player.currentMediaItemIndex
                    val wasPlaying = player.isPlaying

                    
                    songUrlCache.remove("${mediaId}_${audioQuality.name}")

                    
                    player.stop()
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()
                    if (wasPlaying) {
                        player.play()
                    }
                }
        }

        combine(playerVolume, isMuted) { volume, muted ->
            if (muted) 0f else volume
        }.collectLatest(scope) {
            player.volume = it * duckNova
        }

        // Reto de la semana: contador en vivo. Cada segundo que suena algo se
        // suma a la cancion en curso; cada veinte segundos se relee la base. Y
        // cada diez minutos, si suena algo y el usuario participa, se mandan
        // los minutos (ademas del envio al acabar cada cancion). El repositorio
        // calla si no hay registro, asi que esto no cuesta nada a quien no juega.
        scope.launch {
            refrescarProgresoReto()
            var tic = 0
            while (isActive) {
                delay(1_000)
                if (!com.cglabs.lifemusic.concurso.Concurso.visible()) continue
                val actual = progresoReto.value
                // Fuera de la ventana (antes del inicio o pasada la medianoche
                // del ultimo dia, hora de Bogota) el contador en vivo se para
                // en seco: el servidor ya no acepta esos minutos y la pantalla
                // no debe seguir sumando lo que no cuenta.
                if (!com.cglabs.lifemusic.concurso.Concurso.enVentana()) {
                    if (actual.reproduciendo || actual.segundosEnCurso != 0) {
                        progresoReto.value = actual.copy(segundosEnCurso = 0, reproduciendo = false)
                    }
                    continue
                }
                val sonando = player.isPlaying
                if (sonando) {
                    progresoReto.value = actual.copy(segundosEnCurso = actual.segundosEnCurso + 1, reproduciendo = true)
                } else if (actual.reproduciendo) {
                    progresoReto.value = actual.copy(reproduciendo = false)
                }
                tic++
                if (tic % 20 == 0) refrescarProgresoReto()
                if (tic % 600 == 0 && sonando) {
                    // 2.1.1 · El Aguinaldo: los minutos de hoy (ya con su propio limite de 2 min entre envios).
                    com.cglabs.lifemusic.aguinaldo.Aguinaldo.sincronizar(this@MusicService, database)
                    try {
                        com.cglabs.lifemusic.concurso.ConcursoRepository.sincronizar(this@MusicService, database)
                    } catch (e: Exception) {
                        Timber.tag(TAG).d(e, "Envio del reto fallido")
                    }
                }
            }
        }



        currentSong.debounce(1000).collect(scope) { song ->
            updateNotification()
            updateWidgetUI(player.isPlaying)
        }

        // Letra de la cancion EN CURSO, traida en segundo plano al cambiar de
        // pista. El preload de mas abajo solo cubre las SIGUIENTES de la cola, y
        // ademas se salta las que aun no estan en la base local, asi que no
        // sirve para esto.
        //
        // Ojo con ShowLyricsKey: se lee aqui y no lo escribe nadie en todo el
        // proyecto —el panel de letras usa un rememberSaveable local, no la
        // preferencia—, de modo que esta rama nunca llegaba a ejecutarse. Se
        // conserva por si algun dia se engancha, pero quien manda de hecho es
        // LifeLineEnabledKey: Life Line necesita la letra nada mas empezar la
        // cancion, sin que nadie abra nada.
        //
        // El ahorro de datos sigue teniendo la ultima palabra.
        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { 
                val showLyrics = (try { it[ShowLyricsKey] } catch(e: Exception) { null }) ?: false
                val lifeLine = (try { it[com.cglabs.lifemusic.constants.LifeLineEnabledKey] } catch(e: Exception) { null }) ?: true
                val dataSaver = it[com.cglabs.lifemusic.constants.DataSaverEnabledKey] ?: false
                if (dataSaver) false else (showLyrics || lifeLine)
            }.distinctUntilChanged(),
        ) { mediaMetadata, necesitaLetra ->
            mediaMetadata to necesitaLetra
        }.collectLatest(scope) { (mediaMetadata, necesitaLetra) ->
            if (necesitaLetra && mediaMetadata != null) {
                // withContext(IO) es obligatorio aqui: 'scope' es
                // CoroutineScope(Dispatchers.Main), asi que sin esto la consulta
                // a la base y las peticiones a los cinco proveedores de letra
                // corren en el HILO PRINCIPAL. Con proveedores lentos o caidos
                // —paxsenix responde 403 ahora mismo— la interfaz se congela en
                // cada cambio de cancion y se queda pintada la letra anterior.
                //
                // El bloque estuvo siempre en Main; no se notaba porque colgaba
                // de ShowLyricsKey, que no escribe nadie, y nunca se ejecutaba.
                withContext(Dispatchers.IO) {
                    val existente = database.lyrics(mediaMetadata.id).first()
                    // 2.1.x · Una letra guardada sin sincronizar (o ninguna) que no eligio la persona se vuelve a
                    // buscar una vez por sesion: antes la primera eleccion, mala o no, quedaba para siempre.
                    val reintentar = existente != null && mediaMetadata.id !in letrasReintentadas &&
                        letraMejorable(existente.lyrics) &&
                        !com.cglabs.lifemusic.lyrics.EleccionAMano.esAMano(this@MusicService, mediaMetadata.id)
                    if (existente == null || reintentar) {
                        letrasReintentadas += mediaMetadata.id
                        val lyricsWithProvider = lyricsHelper.getLyrics(mediaMetadata)
                        val nueva = lyricsWithProvider.lyrics.orEmpty()
                        if (existente == null || letraMejor(nueva, existente.lyrics, mediaMetadata)) {
                            database.query {
                                upsert(
                                    LyricsEntity(
                                        id = mediaMetadata.id,
                                        lyrics = nueva,
                                        provider = lyricsWithProvider.providerName,
                                    ),
                                )
                            }
                            if (existente != null) android.util.Log.i("LifeMusicLetra", "mejorada ${mediaMetadata.id} con ${lyricsWithProvider.providerName}")
                        }
                    }
                }
            }
        }

        // Karaoke: la preferencia manda y el procesador obedece. La fuerza entra
        // suavizada muestra a muestra, asi que mover el control mientras suena no
        // chasquea.
        dataStore.data
            .map {
                val activo = (try { it[KaraokeVocalReductionKey] } catch (e: Exception) { null }) ?: false
                val fuerza = (try { it[KaraokeVocalStrengthKey] } catch (e: Exception) { null }) ?: 85
                if (activo) (fuerza.coerceIn(0, 100) / 100f) else 0f
            }
            .combine(equalizerService.comparando) { fuerza, original -> if (original) 0f else fuerza }
            .distinctUntilChanged()
            .collect(scope) { fuerza -> vocalReducer?.setStrength(fuerza) }

        // Sonido envolvente: cuatro cifras y un interruptor, y el 8D con el suyo.
        // Apagado, todo va a cero y el procesador deja pasar el buffer bit a bit.
        dataStore.data
            .map {
                val activo = (try { it[EnvolventeEnabledKey] } catch (e: Exception) { null }) ?: false
                val orbitaActiva = (try { it[Orbita8dEnabledKey] } catch (e: Exception) { null }) ?: false
                val sala = if (!activo) EnvolventeParams() else EnvolventeParams(
                    amplitud = ((try { it[EnvolventeAmplitudKey] } catch (e: Exception) { null }) ?: EnvolventePreset.SALA.amplitud) / 100f,
                    crossfeed = ((try { it[EnvolventeCrossfeedKey] } catch (e: Exception) { null }) ?: EnvolventePreset.SALA.crossfeed) / 100f,
                    sala = ((try { it[EnvolventeSalaKey] } catch (e: Exception) { null }) ?: EnvolventePreset.SALA.sala) / 100f,
                    tamano = when (try { it[EnvolventeTamanoKey] } catch (e: Exception) { null }) {
                        EnvolventeTamano.PEQUENA.name -> SurroundAudioProcessor.Sala.PEQUENA
                        EnvolventeTamano.GRANDE.name -> SurroundAudioProcessor.Sala.GRANDE
                        EnvolventeTamano.PLACA.name -> SurroundAudioProcessor.Sala.PLACA
                        EnvolventeTamano.CATEDRAL.name -> SurroundAudioProcessor.Sala.CATEDRAL
                        else -> SurroundAudioProcessor.Sala.MEDIA
                    },
                )
                if (!orbitaActiva) sala else sala.copy(
                    orbita = ((try { it[Orbita8dProfundidadKey] } catch (e: Exception) { null }) ?: 75) / 100f,
                    segundosPorVuelta = ((try { it[Orbita8dSegundosKey] } catch (e: Exception) { null }) ?: 7).toFloat(),
                )
            }
            // Audio Lab: mientras se mantiene presionado «oir el original», todo a cero.
            .combine(equalizerService.comparando) { params, original -> if (original) EnvolventeParams() else params }
            .distinctUntilChanged()
            .collect(scope) { params ->
                envolventeActual = params
                playerSurround.values.forEach { params.aplicar(it) }
            }

        dataStore.data
            .map { ((try { it[SkipSilenceKey] } catch(e: Exception) { null }) ?: false) to ((try { it[SkipSilenceInstantKey] } catch(e: Exception) { null }) ?: false) }
            .distinctUntilChanged()
            .collectLatest(scope) { (skipSilence, instantSkip) ->
                player.skipSilenceEnabled = skipSilence
                secondaryPlayer?.skipSilenceEnabled = skipSilence

                val enableInstant = skipSilence && instantSkip
                instantSilenceSkipEnabled.value = enableInstant

                playerSilenceProcessors.values.forEach { processor ->
                    processor.instantModeEnabled = enableInstant
                    if (!enableInstant) {
                        processor.resetTracking()
                    }
                }

                if (!enableInstant) {
                    silenceSkipJob?.cancel()
                }
            }

        combine(
            currentFormat,
            dataStore.data
                .map { (try { it[AudioNormalizationKey] } catch(e: Exception) { null }) ?: true }
                .distinctUntilChanged(),
        ) { format, normalizeAudio ->
            format to normalizeAudio
        }.collectLatest(scope) { (format, normalizeAudio) -> setupLoudnessEnhancer()}

        combine(
            dataStore.data.map { (try { it[AudioOffload] } catch(e: Exception) { null }) ?: false },
            dataStore.data.map { (try { it[CrossfadeEnabledKey] } catch(e: Exception) { null }) ?: false }
        ) { offloadPref, crossfadeEnabled ->
             
             if (crossfadeEnabled) false else offloadPref
        }.distinctUntilChanged()
        .collectLatest(scope) { useOffload ->
             player.setOffloadEnabled(useOffload)
             secondaryPlayer?.setOffloadEnabled(useOffload)
        }



        combine(
            dataStore.data.map { prefs ->
                Triple(
                    prefs[CrossfadeEnabledKey] ?: false,
                    prefs[CrossfadeDurationKey] ?: 5f,
                    prefs[CrossfadeGaplessKey] ?: true
                )
            },
            listenTogetherManager.roomState,
            mixedEditor,
        ) { (enabled, duration, gapless), roomState, mezclando ->
            // 2.1.0 · El Mixed Editor prende la mezcla aunque en Ajustes este apagada.
            Triple((enabled || mezclando) && roomState == null, duration, gapless)
        }
            .distinctUntilChanged()
            .collect(scope) { (enabled, duration, gapless) ->
                crossfadeEnabled = enabled
                crossfadeDuration = duration * 1000f
                crossfadeGapless = gapless
                if (enabled) {
                    prepareAutomixForCurrentPair()
                    scheduleCrossfade()
                } else {
                    crossfadeTriggerJob?.cancel()
                    crossfadeTriggerJob = null
                    automixDebugInfo.value = null
                }
            }

        combine(
            dataStore.data.map { (try { it[AutomixCrossfadeKey] } catch(e: Exception) { null }) ?: false },
            mixedEditor,
        ) { ajuste, mezclando -> ajuste || mezclando }
            .distinctUntilChanged()
            .collect(scope) {
                automixEnabled = it
                if (it) {
                    prepareAutomixForCurrentPair()
                    scheduleCrossfade()
                } else {
                    crossfadeTriggerJob?.cancel()
                    crossfadeTriggerJob = null
                    activeAutomixPlan = null
                    automixDebugInfo.value = null
                    scheduleCrossfade()
                }
            }

        // 15-12 · «Esto no va conmigo» mientras suena una radio. La primera lista solo se anota: no hubo cambio.
        var apartadasAntes: NoVaConmigo.Lista? = null
        dataStore.data
            .map { prefs ->
                NoVaConmigo.Lista(
                    canciones = (try { prefs[NoVaConmigoCancionesKey] } catch (e: Exception) { null }).orEmpty(),
                    artistas = (try { prefs[NoVaConmigoArtistasKey] } catch (e: Exception) { null }).orEmpty(),
                    albumes = (try { prefs[NoVaConmigoAlbumesKey] } catch (e: Exception) { null }).orEmpty(),
                )
            }
            .distinctUntilChanged()
            .collect(scope) { ahora ->
                val antes = apartadasAntes
                apartadasAntes = ahora
                if (antes != null) sacarDeLaRadio(antes, ahora)
            }

        // Keep cached preferences in sync so Player.Listener callbacks can read
        // them without blocking the main thread.
        dataStore.data
            .map { (try { it[RepeatModeKey] } catch(e: Exception) { null }) ?: REPEAT_MODE_OFF }
            .distinctUntilChanged()
            .collect(scope) { cachedRepeatMode = it }

        dataStore.data
            .map { (try { it[ShuffleModeKey] } catch(e: Exception) { null }) ?: false }
            .distinctUntilChanged()
            .collect(scope) { cachedShuffleEnabled = it }

        dataStore.data
            .map { 
                val preload = (try { it[PreloadNextSongEnabledKey] } catch(e: Exception) { null }) ?: true
                val dataSaver = it[com.cglabs.lifemusic.constants.DataSaverEnabledKey] ?: false
                if (dataSaver) false else preload
            }
            .distinctUntilChanged()
            .collect(scope) { cachedPreloadEnabled = it }

        dataStore.data
            .map { (try { it[PreloadNextSongLimitKey] } catch(e: Exception) { null }) ?: 1 }
            .distinctUntilChanged()
            .collect(scope) { cachedPreloadLimit = it }

        dataStore.data
            .map { (try { it[PreloadLyricsEnabledKey] } catch(e: Exception) { null }) ?: true }
            .distinctUntilChanged()
            .collect(scope) { cachedPreloadLyrics = it }


        if (dataStore.get(PersistentQueueKey, true)) {
            val queueFile = filesDir.resolve(PERSISTENT_QUEUE_FILE)
            if (queueFile.exists()) {
                runCatching {
                    queueFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistQueue
                        }
                    }
                }.onSuccess { queue ->
                    runCatching {
                        
                        val restoredQueue = queue.toQueue()
                        
                        scope.launch {
                            playerInitialized.first { it }
                            if (isActive) {
                                playQueue(
                                    queue = restoredQueue,
                                    playWhenReady = false,
                                )
                            }
                        }
                    }.onFailure { error ->
                        Timber.tag(TAG).w(error, "Failed to restore persisted queue, clearing data")
                        clearPersistedQueueFiles()
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read persisted queue, clearing data")
                    clearPersistedQueueFiles()
                }
            }

            cargarTransiciones()
            val automixFile = filesDir.resolve(PERSISTENT_AUTOMIX_FILE)
            if (automixFile.exists()) {
                runCatching {
                    automixFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistQueue
                        }
                    }
                }.onSuccess { queue ->
                    runCatching {
                        automixItems.value = sinLoQueNoVa(queue.items.map { it.toMediaItem() })
                    }.onFailure { error ->
                        Timber.tag(TAG).w(error, "Failed to restore automix queue, clearing data")
                        clearPersistedQueueFiles()
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read automix queue, clearing data")
                    clearPersistedQueueFiles()
                }
            }

            
            val playerStateFile = filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE)
            if (playerStateFile.exists()) {
                runCatching {
                    playerStateFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistPlayerState
                        }
                    }
                }.onSuccess { playerState ->
                    
                    scope.launch {
                        delay(1000) 
                        
                        
                        
                        playerVolume.value = restorePlayerVolume(playerState.volume)

                        
                        if (playerState.currentMediaItemIndex < player.mediaItemCount) {
                            player.seekTo(playerState.currentMediaItemIndex, playerState.currentPosition)
                        }
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read player state, clearing data")
                    clearPersistedQueueFiles()
                }
            }
        }

        
        scope.launch {
            while (isActive) {
                delay(30.seconds)
                if (dataStore.get(PersistentQueueKey, true)) {
                    saveQueueToDisk()
                }
            }
        }

        
        scope.launch {
            while (isActive) {
                delay(10.seconds)
                if (dataStore.get(PersistentQueueKey, true) && player.isPlaying) {
                    saveQueueToDisk()
                }
            }
        }
    }

    private fun createExoPlayer(): ExoPlayer {
        val eqProcessor = CustomEqualizerAudioProcessor()
        equalizerService.addAudioProcessor(eqProcessor)

        val filtro = TransitionFilterAudioProcessor()

        val envolvente = SurroundAudioProcessor()
        envolventeActual.aplicar(envolvente)

        // La mesa de sonido del carro (graves, agudos, 10 bandas y limitador). En el
        // telefono no existe: devuelve NOT_SET y la cadena la salta.
        val mesa = com.cglabs.lifemusic.eq.audio.MesaDeSonidoAudioProcessor(habilitado = com.cglabs.lifemusic.BuildConfig.ES_CARRO)

        val medidor = LevelMeterAudioProcessor()
        medidor.activo = midiendoNivel
        medidor.alMedir = { n, g -> nivelAudio.value = NivelAudio(n, g) }
        medidor.golpesActivo = oyendoGolpes
        medidor.bpmSugerido = tempoSugerido
        medidor.alGolpe = { ns, f, bpm ->
            // En un fundido hay dos reproductores: solo cuenta el que manda.
            if (runCatching { playerMeters[player] === medidor }.getOrDefault(false)) {
                golpes.tryEmit(Golpe(ns, f))
                if (f >= 0f && ++golpesContados % 16 == 1) {
                    android.util.Log.i(
                        "LifeMusicGota",
                        "compas ${"%.1f".format(bpm)} bpm (analizado ${"%.1f".format(tempoSugerido)}), fuerza ${"%.2f".format(f)}, " +
                            "avisado ${(ns - System.nanoTime()) / 1_000_000} ms antes de oirse",
                    )
                }
            }
        }

        val vocalProcessor = VocalReducerAudioProcessor()
        vocalReducer = vocalProcessor

        val silenceProcessor = SilenceDetectorAudioProcessor { handleLongSilenceDetected() }

        
        runBlocking {
            val skipSilence = dataStore.get(SkipSilenceKey, false)
            val instantSkip = dataStore.get(SkipSilenceInstantKey, false)
            silenceProcessor.instantModeEnabled = skipSilence && instantSkip
        }

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory(eqProcessor, silenceProcessor, filtro, vocalProcessor, envolvente, mesa, medidor))
            .setLoadControl(
                DefaultLoadControl.Builder()
                    // Tras un corte (rebuffer) se espera a tener 4 s y no 2: con señal
                    // irregular, reanudar con 2 s hacia cortes seguidos de medio segundo,
                    // que se sienten peor que una pausa un poco mas larga.
                    .setBufferDurationsMs(50_000, 50_000, 750, 4_000)
                    .build()
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                false,
            )
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .setDeviceVolumeControlEnabled(true)
            .build()

        playerSilenceProcessors[player] = silenceProcessor
        playerFilters[player] = filtro
        playerSurround[player] = envolvente
        playerMeters[player] = medidor

        player.apply {
                runBlocking {
                    val offload = dataStore.get(AudioOffload, false)
                    val crossfade = dataStore.get(CrossfadeEnabledKey, false)
                    setOffloadEnabled(if (crossfade) false else offload)
                    skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
                }
                addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))


            }
        // Ojo: aqui NO se publica en _playerFlow. Esta fabrica tambien crea el
        // reproductor secundario del crossfade, y publicarlo hacia que la interfaz
        // se colgara de el: mostraba la siguiente cancion antes de tiempo y, si el
        // usuario saltaba mientras existia, releasePrebuffered() lo vaciaba y la
        // pantalla del reproductor se quedaba sin cancion (controles fuera,
        // caratula clavada) hasta el siguiente crossfade. Heredado de Echo.
        // Solo se publica el principal: al arrancar y en performCrossfadeSwap.
        return player
    }

    private fun setupAudioFocusRequest() {
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { focusChange ->
                handleAudioFocusChange(focusChange)
            }
            .setAcceptsDelayedFocusGain(true)
            .build()
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {

            AudioManager.AUDIOFOCUS_GAIN,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                hasAudioFocus = true

                if (wasPlayingBeforeAudioFocusLoss && !player.isPlaying && !reentrantFocusGain) {
                    reentrantFocusGain = true
                    scope.launch {
                        delay(300)
                        if (hasAudioFocus && wasPlayingBeforeAudioFocusLoss && !player.isPlaying) {
                            
                            if (castConnectionHandler?.isCasting?.value != true) {
                                player.play()
                            }
                            wasPlayingBeforeAudioFocusLoss = false
                        }
                        reentrantFocusGain = false
                    }
                }

                player.volume = if (isMuted.value) 0f else playerVolume.value * duckNova
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                abandonAudioFocus()
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.volume = if (isMuted.value) 0f else (playerVolume.value * 0.2f)
                }
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK -> {
                hasAudioFocus = true
                player.volume = if (isMuted.value) 0f else playerVolume.value * duckNova
                lastAudioFocusState = focusChange
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true

        audioFocusRequest?.let { request ->
            val result = audioManager.requestAudioFocus(request)
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            return hasAudioFocus
        }
        return false
    }

    private fun abandonAudioFocus() {
        if (hasAudioFocus) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
                hasAudioFocus = false
            }
        }
    }

    /**
     * Acquires a high-performance Wi-Fi lock when playback starts.
     *
     * WIFI_MODE_FULL_HIGH_PERF tells the system to keep the Wi-Fi chip fully
     * active with minimal latency — disabling power-saving sleep cycles.
     * This is called every time [player.isPlaying] becomes true.
     */
    private fun acquireWifiLock() {
        if (wifiLock == null) {
            val wifiManager = applicationContext.getSystemService(android.net.wifi.WifiManager::class.java)
            wifiLock = wifiManager?.createWifiLock(
                android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF,
                "echo_music:wifi_lock"
            )
        }
        if (wifiLock?.isHeld == false) {
            wifiLock?.acquire()
            Timber.tag(TAG).d("Wi-Fi lock acquired")
        }
    }

    /**
     * Releases the Wi-Fi lock when playback is paused, stopped, or the service is destroyed.
     *
     * Releasing the lock allows the device to return to normal Wi-Fi power-saving
     * behaviour, preserving battery when music is not playing.
     */
    private fun releaseWifiLock() {
        if (wifiLock?.isHeld == true) {
            wifiLock?.release()
            Timber.tag(TAG).d("Wi-Fi lock released")
        }
    }

    private fun clearPersistedQueueFiles() {
        runCatching { filesDir.resolve(PERSISTENT_QUEUE_FILE).delete() }
        runCatching { filesDir.resolve(PERSISTENT_AUTOMIX_FILE).delete() }
        runCatching { filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).delete() }
    }

    fun hasAudioFocusForPlayback(): Boolean {
        return hasAudioFocus
    }

    private fun waitOnNetworkError() {
        if (waitingForNetworkConnection.value) return

        
        if (retryCount >= MAX_RETRY_COUNT) {
            Timber.tag(TAG).w("Max retry count ($MAX_RETRY_COUNT) reached, stopping playback")
            stopOnError()
            retryCount = 0
            return
        }

        waitingForNetworkConnection.value = true

        
        retryJob?.cancel()
        retryJob = scope.launch {
            
            val delayMs = minOf(3000L * (1 shl retryCount), 30000L)
            Timber.tag(TAG).d("Waiting ${delayMs}ms before retry attempt ${retryCount + 1}/$MAX_RETRY_COUNT")
            delay(delayMs)

            if (isNetworkConnected.value && waitingForNetworkConnection.value) {
                retryCount++
                triggerRetry()
            }
        }
    }

    private fun triggerRetry() {
        waitingForNetworkConnection.value = false
        retryJob?.cancel()

        if (player.currentMediaItem != null) {
            
            
            if (retryCount > 3) {
                Timber.tag(TAG).d("Retry count > 3, attempting to refresh stream URL")
                val currentPosition = player.currentPosition
                player.seekTo(player.currentMediaItemIndex, currentPosition)
            }
            player.prepare()
            
            
        }
    }

    private fun skipOnError() {
        
        consecutivePlaybackErr += 2
        val nextWindowIndex = player.nextMediaItemIndex

        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR && nextWindowIndex != C.INDEX_UNSET) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            
            if (castConnectionHandler?.isCasting?.value != true) {
                player.play()
            }
            return
        }

        player.pause()
        consecutivePlaybackErr = 0
    }

    private fun stopOnError() {
        player.pause()
    }

    private fun updateNotification() {
        mediaSession.setCustomLayout(
            listOf(
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            if (currentSong.value?.song?.liked ==
                                true
                            ) {
                                R.string.action_remove_like
                            } else {
                                R.string.action_like
                            },
                        ),
                    )
                    .setIconResId(if (currentSong.value?.song?.liked == true) R.drawable.ic_heart else R.drawable.ic_heart_outline)
                    .setSessionCommand(CommandToggleLike)
                    .setEnabled(currentSong.value != null)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            when (player.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> throw IllegalStateException()
                            },
                        ),
                    ).setIconResId(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> throw IllegalStateException()
                        },
                    ).setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(getString(if (player.shuffleModeEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on))
                    .setIconResId(if (player.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(R.string.start_radio))
                    .setIconResId(R.drawable.radio)
                    .setSessionCommand(CommandToggleStartRadio)
                    .setEnabled(currentSong.value != null)
                    .build(),
            ),
        )
    }

    private suspend fun recoverSong(
        mediaId: String,
        playbackData: YTPlayerUtils.PlaybackData? = null,
        isOfflinePlayback: Boolean = false
    ) {
        val song = database.song(mediaId).first()
        val mediaMetadata = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(mediaId)?.metadata
        } ?: return
        val duration = song?.song?.duration?.takeIf { it != -1 }
            ?: mediaMetadata.duration.takeIf { it != -1 }
            ?: if (isOfflinePlayback) -1 else (playbackData?.videoDetails ?: YTPlayerUtils.playerResponseForMetadata(mediaId, null)
                .getOrNull()?.videoDetails)?.lengthSeconds?.toInt()
            ?: -1
        database.query {
            if (song == null) insert(mediaMetadata.copy(duration = duration))
            else {
                var updatedSong = song.song
                if (song.song.duration == -1) {
                    updatedSong = updatedSong.copy(duration = duration)
                }
                
                if (song.song.isVideo != mediaMetadata.isVideoSong) {
                    updatedSong = updatedSong.copy(isVideo = mediaMetadata.isVideoSong)
                }
                if (updatedSong != song.song) {
                    update(updatedSong)
                }
            }
        }
        if (!isOfflinePlayback && !database.hasRelatedSongs(mediaId)) {
            val relatedEndpoint =
                YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()?.relatedEndpoint
                    ?: return
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull() ?: return
            database.query {
                relatedPage.songs
                    .map(SongItem::toMediaMetadata)
                    .onEach(::insert)
                    .map {
                        RelatedSongMap(
                            songId = mediaId,
                            relatedSongId = it.id
                        )
                    }
                    .forEach(::insert)
            }
        }
    }

    // Fundido al elegir otra cancion (1.3.1): bajar, cambiar, subir. Ver
    // FundidoAlElegir y docs/versiones/1.3.1/fundido.md. La generacion dice quien
    // manda: un fundido cancelado por otro mas nuevo no toca el volumen al salir.
    private var fundidoJob: Job? = null
    private var fundidoGeneracion = 0

    // 2.0 · Nova (vista previa): cuanto baja la musica mientras habla (1 = nada).
    // Se multiplica donde se fija el volumen, asi no pelea con el foco de audio,
    // el silencio ni el volumen de la persona. Ficha: docs/versiones/2.0/nova.md.
    private var duckNova = 1f

    /** Lo que baja la musica mientras Nova sintoniza (encender, estacion, cambiar de onda). */
    private val NIVEL_SINTONIZANDO = 0.35f
    private var nova: com.cglabs.lifemusic.nova.NovaLocutor? = null
    private val novaJob = kotlinx.coroutines.SupervisorJob()
    private val novaScope = CoroutineScope(Dispatchers.Main + novaJob)

    /** Cuando la persona salto o adelanto por ultima vez: una mezcla que termina justo despues no es «natural». */
    private var saltoDeLaPersonaMs = 0L

    private val mezclaNova = object : com.cglabs.lifemusic.nova.NovaLocutor.Mezcla {
        override fun puedeHablar(): Boolean =
            playerInitialized.value && player.isPlaying && !isCrossfading.value &&
                fundidoJob?.isActive != true && !isMuted.value &&
                castConnectionHandler?.isCasting?.value != true &&
                lastAudioFocusState != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK

        override fun sigueSonando(): Boolean = playerInitialized.value && player.isPlaying

        override fun posicionMs(): Long? =
            if (playerInitialized.value) player.currentPosition else null

        override fun idSonando(): String? =
            if (playerInitialized.value) player.currentMediaItem?.mediaId else null

        override suspend fun llevarA(nivel: Float, ms: Long) = llevarDuckNova(nivel, ms)

        override fun devolver() {
            duckNova = 1f
            if (fundidoJob?.isActive != true && !isCrossfading.value) {
                runCatching { player.volume = volumenObjetivo() }
            }
        }

        override fun restanteMs(): Long? {
            if (!playerInitialized.value) return null
            val duracion = player.duration
            if (duracion == C.TIME_UNSET || duracion <= 0L) return null
            return duracion - player.currentPosition
        }

        override fun siguiente(): com.cglabs.lifemusic.models.MediaMetadata? {
            if (!playerInitialized.value) return null
            val i = player.nextMediaItemIndex
            if (i == C.INDEX_UNSET || i >= player.mediaItemCount) return null
            return player.getMediaItemAt(i).metadata
        }

        override suspend fun primeraLetraMs(id: String): Long? = withContext(Dispatchers.IO) {
            val crudo = database.lyrics(id).first()?.lyrics?.trim()
            if (crudo.isNullOrEmpty() || crudo == com.cglabs.lifemusic.db.entities.LyricsEntity.LYRICS_NOT_FOUND) return@withContext null
            runCatching { com.cglabs.lifemusic.lyrics.LyricsUtils.parseLyrics(crudo) }.getOrNull()
                ?.firstOrNull { it.time > 0L && it.text.isNotBlank() }?.time
        }

        override fun mezclaActiva(): Boolean = crossfadeEnabled

        override fun transmitiendo(): Boolean = castConnectionHandler?.isCasting?.value == true

        override fun retener(): Boolean {
            if (!playerInitialized.value || !player.isPlaying || player.currentPosition > 2_000L) return false
            player.pause()
            return true
        }

        override fun soltarRetencion() {
            if (playerInitialized.value && !player.isPlaying) player.play()
        }

        override suspend fun hechos(id: String): com.cglabs.lifemusic.nova.NovaFrases.Hechos? =
            withContext(Dispatchers.IO) {
                runCatching {
                    val ultima = database.novaUltimaVez(id)
                    // La base guarda la hora local como si fuera UTC (Converters): se compara igual.
                    val ahora = java.time.LocalDateTime.now().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                    com.cglabs.lifemusic.nova.NovaFrases.Hechos(
                        meGusta = database.novaMeGusta(id) == true,
                        veces = database.novaVeces(id),
                        diasDesdeLaUltima = ultima?.let { (ahora - it) / 86_400_000L },
                    )
                }.getOrNull()
            }

        override fun porQueNoHabla(): String = buildList {
            if (!playerInitialized.value) add("reproductor sin iniciar")
            else if (!player.isPlaying) add("no suena (estado=${player.playbackState}, playWhenReady=${player.playWhenReady})")
            if (isCrossfading.value) add("mezclando")
            if (fundidoJob?.isActive == true) add("fundido en curso")
            if (isMuted.value) add("silencio")
            if (castConnectionHandler?.isCasting?.value == true) add("transmitiendo")
            if (lastAudioFocusState == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) add("otra app pidio bajar")
        }.ifEmpty { listOf("se acabo la espera") }.joinToString(", ")
    }

    /** Cuantas veces se cambio la lista del reproductor: para saber que la cancion elegida ya entro. */
    private var cambiosDeLista = 0

    override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) cambiosDeLista++
    }

    /** El volumen al que vuelve un fundido: el del usuario, o el 20 % si otra app pidio bajar. */
    private fun volumenObjetivo(): Float =
        if (lastAudioFocusState == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) volumenNominal() * 0.2f
        else volumenNominal()

    /**
     * Elegir una cancion nueva (busqueda, album, lista, inicio, carro). Si suena
     * algo, la que suena baja, se cambia con el volumen en cero y la nueva sube
     * cuando de verdad suena. [conFundido] en falso: escuchar juntos, que no puede
     * perder los 0,4 s de bajar.
     */
    fun playQueue(
        queue: Queue,
        playWhenReady: Boolean = true,
        conFundido: Boolean = true,
    ) {
        nova?.callar()
        duckNova = 1f
        if (queue !is com.cglabs.lifemusic.nova.NovaQueue) com.cglabs.lifemusic.nova.NovaSesion.apagar()
        val generacion = ++fundidoGeneracion
        val enCurso = fundidoJob?.isActive == true
        fundidoJob?.cancel()
        fundidoJob = null

        val aplica = conFundido && scope.isActive && playerInitialized.value &&
            FundidoAlElegir.aplica(
                activo = dataStore.get(FundidoAlElegirKey, true),
                // Si otro fundido iba a medias (la anterior ya bajando), este sigue desde ahi.
                sonando = enCurso || player.isPlaying,
                transmitiendo = castConnectionHandler?.isCasting?.value == true,
                enTransicion = isCrossfading.value,
                silenciado = isMuted.value,
                playWhenReady = playWhenReady,
            )
        if (!aplica) {
            // El fundido anterior se cancelo y nadie lo reemplaza: el volumen vuelve ya.
            if (enCurso) runCatching { player.volume = volumenObjetivo() }
            playQueueYa(queue, playWhenReady)
            return
        }

        val jugador = player
        fundidoJob = scope.launch {
            var etapa = "bajar"
            try {
                // Bajar, desde donde este: si otro fundido ya la habia bajado a medias,
                // tarda solo lo que le falta.
                val objetivo = volumenObjetivo().coerceAtLeast(0.01f)
                val desde = runCatching { jugador.volume }.getOrDefault(0f)
                val msBajar = (FundidoAlElegir.BAJAR_MS * (desde / objetivo)).toLong()
                    .coerceIn(0L, FundidoAlElegir.BAJAR_MS)
                android.util.Log.i("LifeMusicFundido", "empieza desde=$desde bajar=${msBajar}ms")
                rampaDeVolumen(jugador, msBajar) { p -> desde * FundidoAlElegir.bajada(p) }
                if (player !== jugador) return@launch
                jugador.volume = 0f

                // Cambiar, con el volumen en cero: el playQueue de siempre.
                etapa = "esperar"
                val listaAntes = cambiosDeLista
                val carga = playQueueYa(queue, playWhenReady)

                // Esperar a que la elegida suene de verdad. Sin cambio de lista y con la
                // carga ya terminada, no hubo cambio (fallo la red): vuelve la de antes.
                val limite = android.os.SystemClock.elapsedRealtime() + FundidoAlElegir.ESPERA_MAXIMA_MS
                while (isActive && player === jugador) {
                    val entro = cambiosDeLista != listaAntes
                    if (entro && jugador.isPlaying) break
                    if (!entro && carga?.isActive != true) { etapa = "sin cambio"; return@launch }
                    if (entro && (!jugador.playWhenReady || jugador.playerError != null)) { etapa = "pausa o error"; return@launch }
                    if (android.os.SystemClock.elapsedRealtime() > limite) { etapa = "espera agotada"; return@launch }
                    delay(50)
                }
                if (player !== jugador) return@launch

                // Subir. El objetivo se relee en cada paso: si mueves el volumen, se respeta.
                etapa = "subir"
                rampaDeVolumen(jugador, FundidoAlElegir.SUBIR_MS) { p -> volumenObjetivo() * FundidoAlElegir.subida(p) }
                etapa = "listo"
            } finally {
                // Red de seguridad: nunca queda mudo. Solo si nadie tomo el relevo.
                if (fundidoGeneracion == generacion) {
                    runCatching { player.volume = volumenObjetivo() }
                    fundidoJob = null
                }
                android.util.Log.i("LifeMusicFundido", "termina etapa=$etapa relevo=${fundidoGeneracion != generacion}")
            }
        }
    }

    private suspend fun rampaDeVolumen(jugador: ExoPlayer, ms: Long, ganancia: (Float) -> Float) {
        if (ms <= 0L) return
        val pasos = FundidoAlElegir.pasos(ms)
        val espera = ms / pasos
        for (i in 1..pasos) {
            if (player !== jugador) return
            try {
                jugador.volume = ganancia(i / pasos.toFloat())
            } catch (e: Exception) {
                return
            }
            delay(espera)
        }
    }

    /**
     * 2.0 · Nova: canciones que se cortaron por encenderla o cambiar de onda. No
     * cuentan como salto: la persona no las rechazo, cambio de estacion.
     */
    private val sinSenalNova: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** 2.0 · Personalizar: una muestra de la voz con el nombre y el acento elegidos. */
    fun probarVozNova(region: String? = null, vozHD: String? = null, estilo: String? = null, ritmo: String? = null) {
        // Lo recien tocado se aplica ya: la preferencia tarda un instante en llegar.
        region?.let { nova?.region(it) }
        vozHD?.let { nova?.elegirVoz(it) }
        estilo?.let { nova?.estilo = com.cglabs.lifemusic.nova.NovaFrases.estilo(it) }
        ritmo?.let { nova?.ritmo = com.cglabs.lifemusic.nova.RitmoNova.de(it) }
        nova?.probarVoz()
    }

    /** 2.0 · Tocar el subtitulo de Nova repite lo ultimo que dijo. */
    fun repetirNova() {
        nova?.repetir()
    }

    /** 2.0 · Encender, sintonizar o cambiar de onda: el ultimo toque manda. */
    private var novaArranque: Job? = null

    /**
     * 2.0 · Nova al aire desde la cabina. Primero arma el bloque y prepara su
     * frase (Nova piensa y lo que sonaba sigue sonando); recien con la frase lista
     * arranca la musica, y Nova habla sobre el primer segundo. Asi no suena tarde
     * en telefonos lentos (pedido de CG, 15-10). Con tope: si la voz no alcanza,
     * la musica arranca igual y esa vez Nova no habla.
     */
    fun encenderNova(desde: com.cglabs.lifemusic.nova.NovaBloque? = null) {
        if (playerInitialized.value) player.currentMediaItem?.mediaId?.let { sinSenalNova += it }
        com.cglabs.lifemusic.nova.NovaSesion.empezar(desde)
        novaArranque?.cancel()
        novaArranque = scope.launch {
            val items = sintonizando {
                withContext(Dispatchers.IO) { com.cglabs.lifemusic.nova.NovaSesion.siguienteBloque(database) }
            }
            if (items.isEmpty()) {
                com.cglabs.lifemusic.nova.NovaSesion.apagar()
                volverDeSintonizar()
                avisarEstacionVacia()
                return@launch
            }
            val anuncio = sintonizando {
                items.first().metadata?.let { nova?.prepararAnuncio(alEncender = true, primera = it) }
            }
            // playQueue devuelve el volumen con su propio fundido.
            playQueue(com.cglabs.lifemusic.nova.NovaQueue(database, inicial = items))
            anuncio?.let { nova?.decirAnuncio(it) }
        }
    }

    /**
     * 2.0 · Sintonizar una estacion desde el dial de la cabina. Si Nova estaba
     * apagada, la enciende ahi; si la estacion no tiene canciones, lo avisa.
     */
    fun sintonizar(bloque: com.cglabs.lifemusic.nova.NovaBloque) {
        if (!com.cglabs.lifemusic.nova.NovaSesion.alAire.value) {
            encenderNova(desde = bloque)
            return
        }
        novaArranque?.cancel()
        novaArranque = scope.launch {
            val items = sintonizando {
                withContext(Dispatchers.IO) { com.cglabs.lifemusic.nova.NovaSesion.bloqueElegido(database, bloque) }
            }
            if (items.isEmpty()) {
                volverDeSintonizar()
                avisarEstacionVacia()
                return@launch
            }
            ponerBloqueConAnuncio(items)
        }
    }

    /** 2.0 · Nova sale del aire; la musica que suena sigue. */
    fun apagarNova() {
        novaArranque?.cancel()
        com.cglabs.lifemusic.nova.NovaSesion.apagar()
        com.cglabs.lifemusic.nova.NovaSesion.sintonizar(false)
        nova?.callar()
        mezclaNova.devolver()
    }

    /**
     * 2.0 · Cambiar de onda: el bloque siguiente reemplaza lo que venia. Mientras
     * Nova prepara su frase, la que suena sigue; con la frase lista, salta y la dice.
     */
    fun cambiarDeOnda() {
        if (!com.cglabs.lifemusic.nova.NovaSesion.alAire.value) return
        novaArranque?.cancel()
        novaArranque = scope.launch {
            val items = sintonizando {
                withContext(Dispatchers.IO) { com.cglabs.lifemusic.nova.NovaSesion.siguienteBloque(database) }
            }
            if (items.isEmpty()) {
                volverDeSintonizar()
                return@launch
            }
            ponerBloqueConAnuncio(items)
        }
    }

    /**
     * Prepara la frase del bloque (la musica ya bajo, «Sintonizando…») y, ya lista,
     * salta a el y la dice. Si la voz no alcanzo, salta igual y la musica vuelve a
     * su volumen: el cambio sigue siendo la respuesta a tu toque.
     */
    private suspend fun ponerBloqueConAnuncio(items: List<MediaItem>) {
        val anuncio = sintonizando {
            items.first().metadata?.let { nova?.prepararAnuncio(alEncender = false, primera = it) }
        }
        if (!playerInitialized.value) return
        val indice = player.currentMediaItemIndex
        if (indice + 1 < player.mediaItemCount) player.removeMediaItems(indice + 1, player.mediaItemCount)
        player.addMediaItems(items)
        player.currentMediaItem?.mediaId?.let { sinSenalNova += it }
        player.seekToNextMediaItem()
        anuncio?.let { nova?.decirAnuncio(it) }
        // Sin voz (solo subtitulos, o la voz no alcanzo) nadie mas sube la musica: se sube aqui.
        if (anuncio?.archivo == null) volverDeSintonizar()
    }

    /**
     * 2.0 · Al tocar encender, una estacion o «Cambiar de onda», lo que suena baja
     * enseguida y la cabina dice «Sintonizando…»: se nota que Nova te escucho, y el
     * cambio llega como respuesta al toque (CG, 15-10: «se adelanto sola»).
     */
    private suspend fun <T> sintonizando(paso: suspend () -> T): T {
        com.cglabs.lifemusic.nova.NovaSesion.sintonizar(true)
        if (playerInitialized.value && player.isPlaying && duckNova > NIVEL_SINTONIZANDO) {
            llevarDuckNova(NIVEL_SINTONIZANDO, 350)
        }
        try {
            return paso()
        } finally {
            com.cglabs.lifemusic.nova.NovaSesion.sintonizar(false)
        }
    }

    /** La musica vuelve suave a su volumen cuando Nova no llega a hablar. */
    private suspend fun volverDeSintonizar() {
        if (duckNova < 1f) llevarDuckNova(1f, 600)
    }

    private fun avisarEstacionVacia() {
        com.cglabs.lifemusic.nova.NovaSesion.gesto(com.cglabs.lifemusic.nova.NovaSesion.Gesto.NIEGA)
        android.widget.Toast.makeText(this, R.string.nova_estacion_vacia, android.widget.Toast.LENGTH_SHORT).show()
    }

    /** Nova: lleva la musica de su nivel actual a [nivel] en [ms] (coseno al bajar, seno al subir). */
    private suspend fun llevarDuckNova(nivel: Float, ms: Long) {
        val jugador = player
        val desde = duckNova
        rampaDeVolumen(jugador, ms) { p ->
            duckNova = if (nivel < desde) nivel + (desde - nivel) * FundidoAlElegir.bajada(p)
            else desde + (nivel - desde) * FundidoAlElegir.subida(p)
            volumenObjetivo() * duckNova
        }
        duckNova = nivel
        if (player === jugador) runCatching { jugador.volume = volumenObjetivo() * nivel }
    }

    /** El playQueue de siempre, sin fundido. Devuelve la carga de la cola, si la lanzo. */
    private fun playQueueYa(
        queue: Queue,
        playWhenReady: Boolean = true,
    ): Job? {
        if (!scope.isActive) scope = CoroutineScope(Dispatchers.Main) + Job()


        if (!playerInitialized.value) {
            Timber.tag(TAG).w("playQueue called before player initialization, queuing request")
            scope.launch {
                playerInitialized.first { it }
                playQueueYa(queue, playWhenReady)
            }
            return null
        }

        currentQueue = queue
        queueTitle = null
        val persistShuffleAcrossQueues = dataStore.get(PersistentShuffleAcrossQueuesKey, false)
        val previousShuffleEnabled = player.shuffleModeEnabled
        if (!persistShuffleAcrossQueues) {
            player.shuffleModeEnabled = false
        }
        
        originalQueueSize = 0
        if (queue.preloadItem != null) {
            player.setMediaItem(queue.preloadItem!!.toMediaItem())
            player.prepare()
            player.playWhenReady = playWhenReady
        }
        return scope.launch(SilentHandler) {
            val initialStatus =
                withContext(Dispatchers.IO) {
                    queue.getInitialStatus()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.cglabs.lifemusic.constants.DataSaverEnabledKey, false))
                        .let { estado ->
                            if (!queue.esRadioCompleta) return@let estado
                            val apartadas = loApartado()
                            estado.sinLoApartado { apartadas.cabe(it) }
                        }
                }
            if (queue.preloadItem != null && player.playbackState == STATE_IDLE) return@launch
            if (initialStatus.title != null) {
                queueTitle = initialStatus.title
            }
            if (initialStatus.items.isEmpty()) return@launch
            
            originalQueueSize = initialStatus.items.size
            if (queue.preloadItem != null) {
                val safeIndex = initialStatus.mediaItemIndex.coerceIn(0, (initialStatus.items.size - 1).coerceAtLeast(0))
                player.addMediaItems(
                    0,
                    initialStatus.items.subList(0, safeIndex)
                )
                player.addMediaItems(
                    initialStatus.items.subList(
                        (safeIndex + 1).coerceAtMost(initialStatus.items.size),
                        initialStatus.items.size
                    )
                )
                resyncCastQueueIfCasting()
            } else {
                val safeIndex = initialStatus.mediaItemIndex.coerceIn(0, (initialStatus.items.size - 1).coerceAtLeast(0))
                player.setMediaItems(
                    initialStatus.items,
                    safeIndex,
                    initialStatus.position,
                )
                player.prepare()
                player.playWhenReady = playWhenReady
            }

            
            if (player.shuffleModeEnabled) {
                val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
            }
            // 15-12 · Si lo apartado dejó la radio corta, la página siguiente se pide ya y no al cambiar de canción.
            if (queue.esRadioCompleta && currentQueue === queue) traerMasSiFalta()
        }
    }

    /**
     * Re-load the Cast queue from the local player when casting.
     * Called after the full radio queue has been loaded into the player.
     */
    private fun resyncCastQueueIfCasting() {
        if (castConnectionHandler?.isCasting?.value == true) {
            castConnectionHandler?.loadCurrentMedia()
        }
    }

    fun startRadioSeamlessly() {
        
        if (!playerInitialized.value) {
            Timber.tag(TAG).w("startRadioSeamlessly called before player initialization")
            return
        }

        val currentMediaMetadata = player.currentMetadata ?: return

        val currentIndex = player.currentMediaItemIndex
        val currentMediaId = currentMediaMetadata.id

        scope.launch(SilentHandler) {
            
            val radioQueue = YouTubeQueue(
                endpoint = WatchEndpoint(
                    videoId = currentMediaId
                )
            )

            try {
                val initialStatus = withContext(Dispatchers.IO) {
                    val apartadas = loApartado()
                    radioQueue.getInitialStatus()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.cglabs.lifemusic.constants.DataSaverEnabledKey, false))
                        .sinLoApartado { apartadas.cabe(it) }
                }

                if (initialStatus.title != null) {
                    queueTitle = initialStatus.title
                }

                
                // 15-12 · Lo que queda antes de la actual sigue en la cola: la radio no lo repite, salvo que no traiga más.
                val yaEstan = idsDeLaCola(currentIndex + 1)
                val radioItems = initialStatus.items.filterNot { it.mediaId in yaEstan }
                    .ifEmpty { initialStatus.items.filter { it.mediaId != currentMediaId } }

                if (radioItems.isNotEmpty()) {
                    val itemCount = player.mediaItemCount

                    if (itemCount > currentIndex + 1) {
                        player.removeMediaItems(currentIndex + 1, itemCount)
                    }

                    player.addMediaItems(currentIndex + 1, radioItems)
                    if (player.shuffleModeEnabled) {
                        val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                        applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                    }
                }

                currentQueue = radioQueue
                traerMasSiFalta()
            } catch (e: Exception) {
                
                try {
                    val nextResult = withContext(Dispatchers.IO) {
                        YouTube.next(WatchEndpoint(videoId = currentMediaId)).getOrNull()
                    }
                    nextResult?.relatedEndpoint?.let { relatedEndpoint ->
                        val relatedPage = withContext(Dispatchers.IO) {
                            YouTube.related(relatedEndpoint).getOrNull()
                        }
                        relatedPage?.songs?.let { songs ->
                            val radioItems = sinLoQueNoVa(
                                songs
                                    .filter { it.id != currentMediaId }
                                    .map { it.toMediaItem() }
                                    .filterExplicit(dataStore.get(HideExplicitKey, false))
                                    .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.cglabs.lifemusic.constants.DataSaverEnabledKey, false))
                            )

                            if (radioItems.isNotEmpty()) {
                                val itemCount = player.mediaItemCount
                                if (itemCount > currentIndex + 1) {
                                    player.removeMediaItems(currentIndex + 1, itemCount)
                                }
                                player.addMediaItems(currentIndex + 1, radioItems)
                                if (player.shuffleModeEnabled) {
                                    val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                                    applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    
                }
            }
        }
    }

    fun getAutomixAlbum(albumId: String) {
        scope.launch(SilentHandler) {
            YouTube
                .album(albumId)
                .onSuccess {
                    getAutomix(it.album.playlistId)
                }
        }
    }

    fun getAutomix(playlistId: String) {
        if (dataStore.get(SimilarContent, true) &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)) {
            scope.launch(SilentHandler) {
                try {
                    
                    YouTube.next(WatchEndpoint(playlistId = playlistId))
                        .onSuccess { firstResult ->
                            YouTube.next(WatchEndpoint(playlistId = firstResult.endpoint.playlistId))
                                .onSuccess { secondResult ->
                                    automixItems.value = sinLoQueNoVa(secondResult.items.map { song ->
                                        song.toMediaItem()
                                    })
                                }
                                .onFailure {
                                    
                                    if (firstResult.items.isNotEmpty()) {
                                        automixItems.value = sinLoQueNoVa(firstResult.items.map { song ->
                                            song.toMediaItem()
                                        })
                                    }
                                }
                        }
                        .onFailure {
                            
                            val currentSong = player.currentMetadata
                            if (currentSong != null) {
                                
                                YouTube.next(WatchEndpoint(
                                    videoId = currentSong.id
                                )).onSuccess { radioResult ->
                                    val filteredItems = radioResult.items
                                        .filter { it.id != currentSong.id }
                                        .map { it.toMediaItem() }
                                    if (filteredItems.isNotEmpty()) {
                                        automixItems.value = sinLoQueNoVa(filteredItems)
                                    }
                                }.onFailure {
                                    
                                    YouTube.next(WatchEndpoint(videoId = currentSong.id)).getOrNull()?.relatedEndpoint?.let { relatedEndpoint ->
                                        YouTube.related(relatedEndpoint).onSuccess { relatedPage ->
                                            val relatedItems = relatedPage.songs
                                                .filter { it.id != currentSong.id }
                                                .map { it.toMediaItem() }
                                            if (relatedItems.isNotEmpty()) {
                                                automixItems.value = sinLoQueNoVa(relatedItems)

                                            }
                                        }
                                    }
                                }
                            }
                        }
                } catch (_: Exception) {
                    
                }
            }
        }
    }

    fun addToQueueAutomix(
        item: MediaItem,
        position: Int,
    ) {
        automixItems.value =
            automixItems.value.toMutableList().apply {
                removeAt(position)
            }
        addToQueue(listOf(item))
    }

    fun playNextAutomix(
        item: MediaItem,
        position: Int,
    ) {
        automixItems.value =
            automixItems.value.toMutableList().apply {
                removeAt(position)
            }
        playNext(listOf(item))
    }

    fun clearAutomix() {
        automixItems.value = emptyList()
    }

    fun playNext(items: List<MediaItem>) {
        val isCasting = castConnectionHandler?.isCasting?.value == true
        Timber.d("CastFlow.playNext: items=${items.size}, isCasting=$isCasting, playerItemCount=${player.mediaItemCount}")
        
        if ((player.mediaItemCount == 0 || player.playbackState == STATE_IDLE) && !isCasting) {
            Timber.d("CastFlow.playNext: empty queue, setting items directly")
            player.setMediaItems(items)
            player.prepare()
            player.play()
            return
        }

        
        if (dataStore.get(PreventDuplicateTracksInQueueKey, false)) {
            val itemIds = items.map { it.mediaId }.toSet()
            val indicesToRemove = mutableListOf<Int>()
            val currentIndex = player.currentMediaItemIndex

            for (i in 0 until player.mediaItemCount) {
                if (i != currentIndex && player.getMediaItemAt(i).mediaId in itemIds) {
                    indicesToRemove.add(i)
                }
            }

            
            indicesToRemove.sortedDescending().forEach { index ->
                player.removeMediaItem(index)
            }
        }

        val insertIndex = player.currentMediaItemIndex + 1
        val shuffleEnabled = player.shuffleModeEnabled

        player.addMediaItems(insertIndex, items)
        player.prepare()

        // Sync new items to Cast queue after current item
        if (isCasting) {
            Timber.d("CastFlow.playNext: dispatching insertItemsAfterCurrent to Cast")
            scope.launch {
                castConnectionHandler?.insertItemsAfterCurrent(items)
            }
        }

        if (shuffleEnabled) {
            
            val timeline = player.currentTimeline
            if (!timeline.isEmpty) {
                val size = timeline.windowCount
                val currentIndex = player.currentMediaItemIndex

                
                val newIndices = (insertIndex until (insertIndex + items.size)).toSet()

                
                val orderAfter = mutableListOf<Int>()
                var idx = currentIndex
                while (true) {
                    idx = timeline.getNextWindowIndex(idx, Player.REPEAT_MODE_OFF, true)
                    if (idx == C.INDEX_UNSET) break
                    if (idx != currentIndex) orderAfter.add(idx)
                }

                val prevList = mutableListOf<Int>()
                var pIdx = currentIndex
                while (true) {
                    pIdx = timeline.getPreviousWindowIndex(pIdx, Player.REPEAT_MODE_OFF, true)
                    if (pIdx == C.INDEX_UNSET) break
                    if (pIdx != currentIndex) prevList.add(pIdx)
                }
                prevList.reverse() 

                val existingOrder = (prevList + orderAfter).filter { it != currentIndex && it !in newIndices }

                
                val nextBlock = (insertIndex until (insertIndex + items.size)).toList()
                val finalOrder = IntArray(size)
                var pos = 0
                finalOrder[pos++] = currentIndex
                nextBlock.forEach { if (it in 0 until size) finalOrder[pos++] = it }
                existingOrder.forEach { if (pos < size) finalOrder[pos++] = it }

                
                if (pos < size) {
                    for (i in 0 until size) {
                        if (!finalOrder.contains(i)) {
                            finalOrder[pos++] = i
                            if (pos == size) break
                        }
                    }
                }

                player.setShuffleOrder(DefaultShuffleOrder(finalOrder, System.currentTimeMillis()))
            }
        }
    }

    fun addToQueue(items: List<MediaItem>) {
        val isCasting = castConnectionHandler?.isCasting?.value == true
        Timber.d("CastFlow.addToQueue: items=${items.size}, isCasting=$isCasting, playerItemCount=${player.mediaItemCount}")
        
        if (dataStore.get(PreventDuplicateTracksInQueueKey, false)) {
            val itemIds = items.map { it.mediaId }.toSet()
            val indicesToRemove = mutableListOf<Int>()
            val currentIndex = player.currentMediaItemIndex

            for (i in 0 until player.mediaItemCount) {
                if (i != currentIndex && player.getMediaItemAt(i).mediaId in itemIds) {
                    indicesToRemove.add(i)
                }
            }

            
            indicesToRemove.sortedDescending().forEach { index ->
                player.removeMediaItem(index)
            }
        }

        // Suppress onTimelineChanged Cast sync — we handle it directly below
        player.addMediaItems(items)

        // Sync new items to end of Cast queue
        if (isCasting) {
            Timber.d("CastFlow.addToQueue: dispatching appendItemsToCastQueue to Cast")
            scope.launch {
                castConnectionHandler?.appendItemsToCastQueue(items)
            }
        }

        if (player.shuffleModeEnabled) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
        player.prepare()
    }

    fun toggleLibrary() {
        scope.launch {
            val songToToggle = currentSong.first()
            songToToggle?.let {
                val isInLibrary = it.song.inLibrary != null
                val token = if (isInLibrary) it.song.libraryRemoveToken else it.song.libraryAddToken

                
                token?.let { feedbackToken ->
                    YouTube.feedback(listOf(feedbackToken))
                }

                
                database.query {
                    update(it.song.toggleLibrary())
                }
                currentMediaMetadata.value = player.currentMetadata
            }
        }
    }

    fun toggleLike() {
        scope.launch {
            val songToToggle = currentSong.first()
            songToToggle?.let {
                val song = it.song.toggleLike()
                database.query {
                    update(song)
                    syncUtils.likeSong(song)

                    
                    if (dataStore.get(AutoDownloadOnLikeKey, false) && song.liked) {
                        
                        val downloadRequest =
                            androidx.media3.exoplayer.offline.DownloadRequest
                                .Builder(song.id, song.id.toUri())
                                .setCustomCacheKey(song.id)
                                .setData(song.title.toByteArray())
                                .build()
                        androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                            this@MusicService,
                            ExoDownloadService::class.java,
                            downloadRequest,
                            false
                        )
                    }
                }
                currentMediaMetadata.value = player.currentMetadata
            }
        }
    }

    fun toggleStartRadio() {
        startRadioSeamlessly()
    }

    private fun setupLoudnessEnhancer() {
        val audioSessionId = player.audioSessionId

        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) {
            Timber.tag(TAG).w("setupLoudnessEnhancer: invalid audioSessionId ($audioSessionId), cannot create effect yet")
            return
        }

        
        if (loudnessEnhancer == null) {
            try {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId)
                Timber.tag(TAG).d("LoudnessEnhancer created for sessionId=$audioSessionId")
            } catch (e: Exception) {
                reportException(e)
                loudnessEnhancer = null
                return
            }
        }

        scope.launch {
            try {
                val currentMediaId = withContext(Dispatchers.Main) {
                    player.currentMediaItem?.mediaId
                }

                val normalizeAudio = withContext(Dispatchers.IO) {
                    dataStore.data.map { (try { it[AudioNormalizationKey] } catch(e: Exception) { null }) ?: true }.first()
                }

                if (normalizeAudio && currentMediaId != null) {
                    val format = withContext(Dispatchers.IO) {
                        database.format(currentMediaId).first()
                    }

                    Timber.tag(TAG).d("Audio normalization enabled: $normalizeAudio")
                    Timber.tag(TAG).d("Format loudnessDb: ${format?.loudnessDb}, perceptualLoudnessDb: ${format?.perceptualLoudnessDb}")

                    
                    val loudness = format?.loudnessDb ?: format?.perceptualLoudnessDb

                    withContext(Dispatchers.Main) {
                        if (loudness != null) {
                            val loudnessDb = loudness.toFloat()
                            val targetGain = (-loudnessDb * 100).toInt()
                            val clampedGain = targetGain.coerceIn(MIN_GAIN_MB, MAX_GAIN_MB)

                            Timber.tag(TAG).d("Calculated raw normalization gain: $targetGain mB (from loudness: $loudnessDb)")

                            try {
                                loudnessEnhancer?.setTargetGain(clampedGain)
                                loudnessEnhancer?.enabled = true
                                Timber.tag(TAG).i("LoudnessEnhancer gain applied: $clampedGain mB")
                            } catch (e: Exception) {
                                Timber.tag(TAG).e(e, "Failed to apply loudness enhancement")
                                reportException(e)
                                releaseLoudnessEnhancer()
                            }
                        } else {
                            loudnessEnhancer?.enabled = false
                            Timber.tag(TAG).w("Normalization enabled but no loudness data available - no normalization applied")
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        loudnessEnhancer?.enabled = false
                        Timber.tag(TAG).d("setupLoudnessEnhancer: normalization disabled or mediaId unavailable")
                    }
                }
            } catch (e: Exception) {
                reportException(e)
                releaseLoudnessEnhancer()
            }
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.release()
            Timber.tag(TAG).d("LoudnessEnhancer released")
        } catch (e: Exception) {
            reportException(e)
            Timber.tag(TAG).e(e, "Error releasing LoudnessEnhancer: ${e.message}")
        } finally {
            loudnessEnhancer = null
        }
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = true
        setupLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            },
        )
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        releaseLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            },
        )
    }

    private var previousMediaItemIndex = C.INDEX_UNSET

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        // Rastro de cada cambio de pista (queda en release: hay un defecto de
        // posicion arrastrada que solo se ve en el telefono de CG).
        android.util.Log.i(
            "LifeMusicPista",
            "cambio motivo=$reason id=${mediaItem?.mediaId} pos=${player.currentPosition} idx=${player.currentMediaItemIndex} " +
                "estado=${player.playbackState} crossfade=${isCrossfading.value} cast=${castConnectionHandler?.isCasting?.value} jugador=${System.identityHashCode(player)}",
        )
        // Stale plan belongs to the previous track; planner re-arms when the new one is READY.
        if (!isCrossfading.value) automixDebugInfo.value = null
        prepareAutomixForCurrentPair()

        // 2.0 · Nova: lo que suena ahora, y si la anterior termino sola, le toca.
        nova?.sonando(player.currentMetadata)
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && !isCrossfading.value) nova?.cambioNatural()

        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            if (cachedRepeatMode == REPEAT_MODE_ONE &&
                previousMediaItemIndex != C.INDEX_UNSET &&
                previousMediaItemIndex != player.currentMediaItemIndex) {

                player.seekTo(previousMediaItemIndex, 0)
            }
        }
        previousMediaItemIndex = player.currentMediaItemIndex

        lastPlaybackSpeed = -1.0f 

        preloadUpcomingItems()
        setupLoudnessEnhancer()

        discordUpdateJob?.cancel()

        scrobbleManager?.onSongStop()
        checkAndSubmitListenBrainzFinished()

        if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
            scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
            player.currentMediaItem?.mediaId?.let { mediaId ->
                if (listenBrainzCurrentMediaId != mediaId) {
                    listenBrainzCurrentMediaId = mediaId
                    listenBrainzCurrentStartTs = System.currentTimeMillis()
                }
                checkAndSubmitListenBrainzPlayingNow(mediaId)
            }
        }

        
        
        if (castConnectionHandler?.isCasting?.value == true &&
            castConnectionHandler?.isSyncingFromCast != true &&
            mediaItem != null) {
            val metadata = mediaItem.metadata
            if (metadata != null) {
                Timber.d("CastFlow.onMediaItemTransition: mediaId=${metadata.id}, reason=$reason")
                val navigated = castConnectionHandler?.navigateToMediaIfInQueue(metadata.id) ?: false
                Timber.d("CastFlow.onMediaItemTransition: navigated=$navigated")
                if (!navigated) {
                    Timber.d("CastFlow.onMediaItemTransition: item not in Cast queue, calling loadMedia")
                    castConnectionHandler?.loadMedia(metadata)
                }
            }
        }

        
        if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) traerMasSiFalta()


        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    /** Pide la página siguiente de la cola si quedan cinco canciones o menos. Solo en el hilo principal. */
    private fun traerMasSiFalta() {
        if (!dataStore.get(AutoLoadMoreKey, true) ||
            player.mediaItemCount - player.currentMediaItemIndex > 5 ||
            !currentQueue.hasNextPage() ||
            (dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL) ||
            // 15-12 · Como en Echo: si esta cola ya está trayendo su página, no se pide otra vez. Al saltar rápido se
            // pedía la misma dos veces y sus canciones quedaban repetidas.
            (cargaDeMas?.isActive == true && colaDeLaCarga === currentQueue)
        ) return

        cargaDeMas?.cancel()
        val cola = currentQueue
        colaDeLaCarga = cola
        cargaDeMas = scope.launch(SilentHandler) {
            val mediaItems = paginaConAlgo(
                intentos = if (cola.sinRepetidas) PAGINAS_SIN_NADA else 1,
                hayMas = { currentQueue === cola && cola.hasNextPage() },
            ) {
                val pagina = withContext(Dispatchers.IO) {
                    cola.nextPage()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false) || dataStore.get(com.cglabs.lifemusic.constants.DataSaverEnabledKey, false))
                        .let { if (cola.sinRepetidas) sinLoQueNoVa(it) else it }
                }
                if (cola.sinRepetidas) {
                    val yaEstan = idsDeLaCola()
                    pagina.filterNot { it.mediaId in yaEstan }
                } else {
                    pagina
                }
            }
            // Mientras llegaba la página pudieron poner otra cola: estas canciones ya no son de aquí.
            if (currentQueue !== cola) return@launch
            if (player.playbackState != STATE_IDLE && mediaItems.isNotEmpty()) {
                player.addMediaItems(mediaItems)
                if (player.shuffleModeEnabled) {
                    val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                    applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                }
            }
        }
    }

    /** Los ids de las primeras [cuantas] canciones de la cola (todas, si no se dice). Solo en el hilo principal. */
    private fun idsDeLaCola(cuantas: Int = player.mediaItemCount): Set<String> =
        (0 until cuantas.coerceAtMost(player.mediaItemCount)).mapTo(HashSet()) { player.getMediaItemAt(it).mediaId }

    /** Cuando fue el ultimo salto o adelanto: el «cargando» que le sigue no es un corte de red. */
    private var ultimoSaltoMs = 0L

    /**
     * Olvida las direcciones ya resueltas de las proximas canciones (menos la que
     * suena) y las vuelve a precargar: para que un cambio de calidad —elegido o por
     * cortes en Automatica— se note desde la siguiente cancion y no tres despues.
     */
    private fun descartarPrecargadas() {
        val currentMediaId = player.currentMediaItem?.mediaId
        val currentCachedEntry = currentMediaId?.let { mediaId ->
            songUrlCache.filter { it.key.startsWith("${mediaId}_") }
        }
        songUrlCache.clear()
        if (currentCachedEntry != null) {
            songUrlCache.putAll(currentCachedEntry)
        }
        preloadUpcomingItems()
    }

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        // Un corte de verdad: vuelve a «cargando» mientras suena, pasado el arranque
        // y sin que nadie haya saltado ni adelantado. En Automatica, las siguientes
        // canciones bajan un escalon de calidad (ver YTPlayerUtils.registrarCorte).
        if (playbackState == Player.STATE_BUFFERING && player.playWhenReady &&
            player.currentPosition > 3_000 &&
            android.os.SystemClock.elapsedRealtime() - ultimoSaltoMs > 3_000 &&
            audioQuality == com.cglabs.lifemusic.constants.AudioQuality.AUTO
        ) {
            if (YTPlayerUtils.registrarCorte()) descartarPrecargadas()
        }

        if (playbackState == Player.STATE_ENDED) {
            if (cachedRepeatMode == REPEAT_MODE_ALL && player.mediaItemCount > 0) {
                player.seekTo(0, 0)
                player.prepare()
                player.play()
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true) && !isSilenceSkipping) {
            saveQueueToDisk()
        }

        if (playbackState == Player.STATE_READY) {
            consecutivePlaybackErr = 0
            retryCount = 0
            waitingForNetworkConnection.value = false
            retryJob?.cancel()

            
            player.currentMediaItem?.mediaId?.let { mediaId ->
                resetRetryCount(mediaId)
                Timber.tag(TAG).d("Playback successful for $mediaId, reset retry count")
            }
            scheduleCrossfade()
            prepareAutomixForCurrentPair()
        }

        if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
            scrobbleManager?.onSongStop()
            checkAndSubmitListenBrainzFinished()
        }
        refrescarControlesPantallaApagada()
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        
        if (playWhenReady && castConnectionHandler?.isCasting?.value == true) {
            player.pause()
            return
        }

        if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
            if (playWhenReady) {
                isPausedByVolumeMute = false
            }

            if (!playWhenReady && !isPausedByVolumeMute) {
                wasPlayingBeforeVolumeMute = false
            }
        }

        if (playWhenReady) {
            setupLoudnessEnhancer()
        }
        refrescarControlesPantallaApagada()
    }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        // 2.2.0 · Para la señal de vida: si algo esta sonando (minutos de escucha del dia).
        if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) com.cglabs.lifemusic.comunidad.SenalDeVida.sonando = player.isPlaying
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                EVENT_TIMELINE_CHANGED,
                EVENT_POSITION_DISCONTINUITY
            )
        ) {
            prepareAutomixForCurrentPair()
            scheduleCrossfade()
            val isBufferingOrReady =
                player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY
            if (isBufferingOrReady && player.playWhenReady) {
                val focusGranted = requestAudioFocus()
                if (focusGranted) {
                    openAudioEffectSession()
                }
            } else {
                closeAudioEffectSession()
            }
        }
        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = player.currentMetadata
        }

        
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
            updateWidgetUI(player.isPlaying)
            if (player.isPlaying) {
                startWidgetUpdates()
                acquireWifiLock()
            } else {
                stopWidgetUpdates()
                releaseWifiLock()
            }
            if (!player.isPlaying && !events.containsAny(Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                scope.launch {
                    DiscordPresenceManager.stop()
                }
            }
        }

        
        if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED) && player.isPlaying) {
            val mediaId = player.currentMetadata?.id
            if (mediaId != null) {
                scope.launch {
                    
                    database.song(mediaId).first()?.let { song ->
                        ensurePresenceManager()
                    }
                }
            }
        }

        
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
            scrobbleManager?.onPlayerStateChanged(player.isPlaying, player.currentMetadata, duration = player.duration)
            
            if (player.isPlaying) {
                player.currentMediaItem?.mediaId?.let { mediaId ->
                    if (listenBrainzCurrentMediaId != mediaId) {
                        checkAndSubmitListenBrainzFinished()
                        listenBrainzCurrentMediaId = mediaId
                        listenBrainzCurrentStartTs = System.currentTimeMillis()
                        scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
                    }
                    checkAndSubmitListenBrainzPlayingNow(mediaId)
                }
            }
        }

    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        if (shuffleModeEnabled) {
            
            if (player.mediaItemCount == 0) return

            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            val currentIndex = player.currentMediaItemIndex
            val totalCount = player.mediaItemCount

            applyShuffleOrder(currentIndex, totalCount, shufflePlaylistFirst)
        }

        
        if (dataStore.get(RememberShuffleAndRepeatKey, true)) {
            scope.launch {
                dataStore.edit { settings ->
                    settings[ShuffleModeKey] = shuffleModeEnabled
                }
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }

        
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    
    private fun applyShuffleOrder(
        currentIndex: Int,
        totalCount: Int,
        shufflePlaylistFirst: Boolean
    ) {
        if (totalCount == 0) return

        if (shufflePlaylistFirst && originalQueueSize > 0 && originalQueueSize < totalCount) {
            
            val originalIndices = (0 until originalQueueSize).filter { it != currentIndex }.toMutableList()
            val addedIndices = (originalQueueSize until totalCount).filter { it != currentIndex }.toMutableList()

            originalIndices.shuffle()
            addedIndices.shuffle()

            val shuffledIndices = IntArray(totalCount)
            var pos = 0
            shuffledIndices[pos++] = currentIndex

            if (currentIndex < originalQueueSize) {
                originalIndices.forEach { shuffledIndices[pos++] = it }
                addedIndices.forEach { shuffledIndices[pos++] = it }
            } else {
                (0 until originalQueueSize).shuffled().forEach { shuffledIndices[pos++] = it }
                addedIndices.forEach { shuffledIndices[pos++] = it }
            }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        } else {
            val shuffledIndices = IntArray(totalCount) { it }
            shuffledIndices.shuffle()
            
            val currentItemIndexInShuffled = shuffledIndices.indexOf(currentIndex)
            if (currentItemIndexInShuffled != -1) { 
                val temp = shuffledIndices[0]
                shuffledIndices[0] = shuffledIndices[currentItemIndexInShuffled]
                shuffledIndices[currentItemIndexInShuffled] = temp
            }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        super.onPlaybackParametersChanged(playbackParameters)
        if (playbackParameters.speed != lastPlaybackSpeed) {
            lastPlaybackSpeed = playbackParameters.speed
            discordUpdateJob?.cancel()

            
            discordUpdateJob = scope.launch {
                delay(1000)
                if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    currentSong.value?.let { song ->
                        ensurePresenceManager()
                    }
                }
            }
        }
    }

    
    private fun getHttpResponseCode(error: PlaybackException): Int? {
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException) {
                return cause.responseCode
            }
            cause = cause.cause
        }
        return null
    }

    
    private fun isExpiredUrlError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 403
    }

    
    private fun isRangeNotSatisfiableError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 416
    }

    
    private fun isPageReloadError(error: PlaybackException): Boolean {
        val errorMessage = error.message?.lowercase() ?: ""
        val causeMessage = error.cause?.message?.lowercase() ?: ""
        val innerCauseMessage = error.cause?.cause?.message?.lowercase() ?: ""

        val reloadKeywords = listOf(
            "page needs to be reloaded",
            "pagina deve essere ricaricata",
            "la pagina deve essere ricaricata",
            "page must be reloaded",
            "reload",
            "ricaricata"
        )

        return reloadKeywords.any { keyword ->
            errorMessage.contains(keyword) ||
            causeMessage.contains(keyword) ||
            innerCauseMessage.contains(keyword)
        }
    }

    private fun isNetworkRelatedError(error: PlaybackException): Boolean {
        
        if (isExpiredUrlError(error) || isRangeNotSatisfiableError(error) || isPageReloadError(error)) {
            return false
        }
        return error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
                error.cause is java.net.ConnectException ||
                error.cause is java.net.UnknownHostException ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
    }

    
    private fun isAudioRendererError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK
    }

    private fun isCacheOrStreamCorruptionError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)

        
        if (!playerInitialized.value) {
            Timber.tag(TAG).e(error, "Player error occurred but player not initialized")
            return
        }

        val mediaId = player.currentMediaItem?.mediaId
        Timber.tag(TAG).w(error, "Player error occurred for $mediaId: errorCode=${error.errorCode}, message=${error.message}")
        val isFallbackError = error.message?.contains("fallback", ignoreCase = true) == true
        if (!isFallbackError) {
            reportException(error)
        }

        
        if (mediaId != null && hasExceededRetryLimit(mediaId)) {
            Timber.tag(TAG).w("Song $mediaId has exceeded retry limit, skipping")
            markSongAsFailed(mediaId)
            handleFinalFailure()
            return
        }

        
        if (mediaId != null) {
            performAggressiveCacheClear(mediaId)
        }

        
        when {
            isAudioRendererError(error) -> {
                Timber.tag(TAG).d("AudioTrack error detected (${error.errorCode}), performing safe recovery")
                handleAudioRendererError(mediaId)
                return
            }
            isRangeNotSatisfiableError(error) -> {
                Timber.tag(TAG).d("Range Not Satisfiable (416) detected, performing strict recovery")
                handleRangeNotSatisfiableError(mediaId)
                return
            }
            isCacheOrStreamCorruptionError(error) -> {
                Timber.tag(TAG).d("Cache or stream corruption detected, clearing cache and refreshing URL")
                handleExpiredUrlError(mediaId)
                return
            }
            isPageReloadError(error) -> {
                Timber.tag(TAG).d("Page reload error detected, performing strict recovery")
                handlePageReloadError(mediaId)
                return
            }
            isExpiredUrlError(error) -> {
                Timber.tag(TAG).d("Expired URL (403) detected, refreshing stream URL")
                handleExpiredUrlError(mediaId)
                return
            }

            !isNetworkConnected.value -> {
                Timber.tag(TAG).d("Network disconnected, waiting for connection")
                waitOnNetworkError()
                return
            }
            isNetworkRelatedError(error) -> {
                Timber.tag(TAG).d("Network-related error detected, handling as generic IO error")
                handleGenericIOError(mediaId)
                return
            }
        }

        
        if (error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS) {
            Timber.tag(TAG).d("IO error detected (${error.errorCode}), attempting recovery")
            handleGenericIOError(mediaId)
            return
        }

        
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            Timber.tag(TAG).d("Auto-skipping to next track due to unrecoverable error")
            skipOnError()
        } else {
            Timber.tag(TAG).d("Stopping playback due to unrecoverable error")
            stopOnError()
        }
    }

    
    private fun performAggressiveCacheClear(mediaId: String) {
        Timber.tag(TAG).d("Performing aggressive cache clear for $mediaId")

        
        songUrlCache.remove("${mediaId}_${audioQuality.name}")

        
        try {
            playerCache.removeResource(mediaId)
            Timber.tag(TAG).d("Cleared player cache for $mediaId")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear player cache for $mediaId")
        }

        
        try {
            YTPlayerUtils.forceRefreshForVideo(mediaId)
            Timber.tag(TAG).d("Cleared decryption caches for $mediaId")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear decryption caches for $mediaId")
        }
    }

    
    private fun hasExceededRetryLimit(mediaId: String): Boolean {
        val currentRetries = currentMediaIdRetryCount[mediaId] ?: 0
        return currentRetries >= MAX_RETRY_PER_SONG
    }

    
    private fun incrementRetryCount(mediaId: String) {
        val currentRetries = currentMediaIdRetryCount[mediaId] ?: 0
        currentMediaIdRetryCount[mediaId] = currentRetries + 1
        Timber.tag(TAG).d("Retry count for $mediaId: ${currentRetries + 1}/$MAX_RETRY_PER_SONG")
    }

    
    private fun resetRetryCount(mediaId: String) {
        currentMediaIdRetryCount.remove(mediaId)
        recentlyFailedSongs.remove(mediaId)
    }

    
    private fun markSongAsFailed(mediaId: String) {
        recentlyFailedSongs.add(mediaId)
        currentMediaIdRetryCount.remove(mediaId)

        
        failedSongsClearJob?.cancel()
        failedSongsClearJob = scope.launch {
            delay(5 * 60 * 1000L) 
            recentlyFailedSongs.clear()
            Timber.tag(TAG).d("Cleared recently failed songs list")
        }
    }

    
    private fun handleAudioRendererError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            try {
                
                val wasPlaying = player.playWhenReady
                player.pause()
                Timber.tag(TAG).d("Paused playback due to AudioTrack error")

                
                
                delay(RETRY_DELAY_MS * 3) 

                
                if (!playerInitialized.value) {
                    Timber.tag(TAG).w("Player no longer initialized, aborting AudioTrack recovery")
                    return@launch
                }

                val currentIndex = player.currentMediaItemIndex
                if (currentIndex != C.INDEX_UNSET) {
                    
                    val currentPosition = player.currentPosition
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()

                    Timber.tag(TAG).d("Retrying playback for $mediaId after AudioTrack error")

                    
                    if (wasPlaying) {
                        delay(500) 
                        if (hasAudioFocus && playerInitialized.value) {
                            if (castConnectionHandler?.isCasting?.value != true) {
                                player.play()
                            }
                        }
                    }
                } else {
                    Timber.tag(TAG).w("Invalid media item index during AudioTrack recovery")
                    handleFinalFailure()
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error during AudioTrack error recovery")
                handleFinalFailure()
            }
        }
    }

    
    private fun handleRangeNotSatisfiableError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            
            performAggressiveCacheClear(mediaId)


            
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, 0)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after 416 error (from position 0)")
        }
    }

    
    private fun handlePageReloadError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            Timber.tag(TAG).d("Handling page reload error for $mediaId")

            
            performAggressiveCacheClear(mediaId)

            
            val currentPosition = player.currentPosition
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, currentPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after page reload error")
        }
    }

    
    private fun handleExpiredUrlError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        
        songUrlCache.remove("${mediaId}_${audioQuality.name}")
        Timber.tag(TAG).d("Cleared cached URL for $mediaId")

        
        try {
            YTPlayerUtils.forceRefreshForVideo(mediaId)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear decryption caches")
        }

        retryJob?.cancel()
        retryJob = scope.launch {

            
            val currentPosition = player.currentPosition
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, currentPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after 403 error")
        }
    }

    
    private fun handleGenericIOError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            performAggressiveCacheClear(mediaId)


            val currentPosition = player.currentPosition
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, currentPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after generic IO error")
        }
    }

    
    private fun handleFinalFailure() {
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            Timber.tag(TAG).d("All recovery attempts exhausted, auto-skipping to next track")
            skipOnError()
        } else {
            Timber.tag(TAG).d("All recovery attempts exhausted, stopping playback")
            stopOnError()
        }
    }

    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
        super.onDeviceVolumeChanged(volume, muted)
        val pauseOnMute = dataStore.get(PauseOnMute, false)

        if ((volume == 0 || muted) && pauseOnMute) {
            if (player.isPlaying) {
                wasPlayingBeforeVolumeMute = true
                isPausedByVolumeMute = true
                player.pause()
            }
        } else if (volume > 0 && !muted && pauseOnMute) {
            if (wasPlayingBeforeVolumeMute && !player.isPlaying && castConnectionHandler?.isCasting?.value != true) {
                wasPlayingBeforeVolumeMute = false
                isPausedByVolumeMute = false
                player.play()
            }
        }
    }

    /**
     * El cliente que baja el sonido. Uno solo para el reproductor y para la precarga
     * del sonido ([precargarInicio]): asi comparten las conexiones abiertas con el
     * servidor del audio y la cancion siguiente no tiene que abrir una nueva.
     */
    private val clienteDeSonido: OkHttpClient by lazy {
        OkHttpClient
            .Builder()
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    val addresses = Dns.SYSTEM.lookup(hostname)
                    return when (this@MusicService.ipVersion) {
                        IpVersion.IPV4 -> addresses.filter { it is Inet4Address }.ifEmpty { addresses }
                        IpVersion.IPV6 -> addresses.filter { it is Inet6Address }.ifEmpty { addresses }
                        IpVersion.AUTO -> addresses
                    }
                }
            })
            .proxy(YouTube.proxy)
            .proxyAuthenticator { _, response ->
                YouTube.proxyAuth?.let { auth ->
                    response.request.newBuilder()
                        .header("Proxy-Authorization", auth)
                        .build()
                } ?: response.request
            }
            .build()
    }

    private fun createCacheDataSource(): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(
                CacheDataSource
                    .Factory()
                    .setCache(playerCache)
                    .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(clienteDeSonido))
            ).setCacheWriteDataSinkFactory(null)
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    /**
     * Precarga del sonido (2.2.0, optimizacion): baja los primeros segundos de la
     * cancion siguiente a la cache del reproductor, con la misma clave (el id) que usa
     * el reproductor. Antes solo se dejaba lista la direccion y el sonido empezaba de
     * cero al llegar a ella: con red lenta, eso era lo que tardaba.
     *
     * Es seguro por lo mismo que la cache normal: si la direccion guardada se pierde
     * o vence, el reproductor borra este pedazo («ghost cache») y vuelve a pedir.
     */
    private suspend fun precargarInicio(mediaId: String, streamUrl: String) {
        val bytes = if (runCatching { connectivityManager.isActiveNetworkMetered }.getOrDefault(true)) {
            PRECARGA_SONIDO_DATOS
        } else {
            PRECARGA_SONIDO_WIFI
        }
        // Si ya hay algo de esta cancion en la cache (de antes, quiza con otra calidad), no se
        // toca: mezclar pedazos de dos formatos dañaria el sonido. Eso lo maneja el reproductor.
        if (playerCache.getCachedSpans(mediaId).isNotEmpty()) return
        val fuente = CacheDataSource.Factory()
            .setCache(playerCache)
            .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(clienteDeSonido))
            .createDataSource()
        val pedazo = DataSpec.Builder()
            .setUri(streamUrl.toUri())
            .setKey(mediaId)
            .setPosition(0)
            .setLength(bytes)
            .build()
        val escritor = androidx.media3.datasource.cache.CacheWriter(fuente, pedazo, null, null)
        val trabajo = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]
        val alCancelar = trabajo?.invokeOnCompletion { escritor.cancel() }
        try {
            escritor.cache()
            Timber.tag(TAG).d("Precargados %d KB de sonido de %s", bytes / 1024, mediaId)
        } catch (e: Exception) {
            // Precargar es un extra: si falla, la cancion se baja como siempre al llegar.
            Timber.tag(TAG).d("Sin precarga de sonido para %s: %s", mediaId, e.javaClass.simpleName)
        } finally {
            alCancelar?.dispose()
        }
    }

    
    private var isSilenceSkipping = false

    private fun handleLongSilenceDetected() {
        if (!instantSilenceSkipEnabled.value) return
        if (silenceSkipJob?.isActive == true) return

        silenceSkipJob = scope.launch {
            
            delay(200)
            performInstantSilenceSkip()
        }
    }

    private suspend fun performInstantSilenceSkip() {
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
        if (duration <= INSTANT_SILENCE_SKIP_STEP_MS) return

        isSilenceSkipping = true
        try {
            var hops = 0
            val silenceProcessor = playerSilenceProcessors[player] ?: return
            while (coroutineContext.isActive && instantSilenceSkipEnabled.value && silenceProcessor.isCurrentlySilent()) {
                val current = player.currentPosition
                val target = (current + INSTANT_SILENCE_SKIP_STEP_MS).coerceAtMost(duration - 500)

                if (target <= current) break

                
                silenceProcessor.resetTracking()
                player.seekTo(target)
                hops++

                if (hops >= 80 || target >= duration - 500) break

                delay(INSTANT_SILENCE_SKIP_SETTLE_MS)
            }
            if (hops > 0) {
                Timber.tag(TAG).d("Silence skip: jumped $hops times")
            }
        } finally {
            isSilenceSkipping = false
        }
    }

    private fun updateListenBrainz(title: String, artistNames: String, releaseName: String, durationMs: Long, isFinished: Boolean, startMs: Long = 0, endMs: Long = 0, positionMs: Long = 0) {
        val cleanToken = listenBrainzToken.trim()
        if (!listenBrainzEnabled || cleanToken.isBlank()) return
        scope.launch {
            if (isFinished) {
                com.cglabs.lifemusic.ui.screens.settings.ListenBrainzManager.submitFinished(
                    context = this@MusicService,
                    token = cleanToken,
                    title = title,
                    artistNames = artistNames,
                    releaseName = releaseName,
                    durationMs = durationMs,
                    startMs = startMs,
                    endMs = endMs
                )
            } else {
                com.cglabs.lifemusic.ui.screens.settings.ListenBrainzManager.submitPlayingNow(
                    context = this@MusicService,
                    token = cleanToken,
                    title = title,
                    artistNames = artistNames,
                    releaseName = releaseName,
                    durationMs = durationMs,
                    positionMs = positionMs
                )
            }
        }
    }

    private fun currentPresenceSong(): Song? {
        val mediaId = player.currentMediaItem?.mediaId ?: return null
        return runBlocking(Dispatchers.IO) { database.song(mediaId).firstOrNull() }
    }

    private fun ensurePresenceManager() {
        if (DiscordPresenceManager.lastRpcStartTime != null && lastPresenceToken != null) {
            if (dataStore.get(EnableDiscordRPCKey, true) && dataStore.get(DiscordTokenKey, "").isNotBlank()) {
                DiscordPresenceManager.restart()
            }
            return
        }

        scope.launch {
            if (!dataStore.get(EnableDiscordRPCKey, true)) {
                if (DiscordPresenceManager.lastRpcStartTime != null) {
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
                return@launch
            }

            val key = dataStore.get(DiscordTokenKey, "")
            if (key.isBlank()) {
                if (DiscordPresenceManager.lastRpcStartTime != null) {
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
                return@launch
            }

            if (DiscordPresenceManager.lastRpcStartTime != null && lastPresenceToken == key) {
                return@launch
            }

            try {
                DiscordPresenceManager.stop()
                DiscordPresenceManager.start(
                    context = this@MusicService,
                    token = key,
                    songProvider = { currentPresenceSong() },
                    positionProvider = { player.currentPosition },
                    isPausedProvider = { !player.isPlaying }
                )
                lastPresenceToken = key
            } catch (ex: Exception) {
                Timber.tag(TAG).e(ex, "Failed to start presence manager")
            }
        }
    }

    private fun createDataSourceFactory(): DataSource.Factory {
        return ResolvingDataSource.Factory(
            DefaultDataSource.Factory(this, createCacheDataSource())
        ) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")
            if (mediaId.isLocalMediaId()) {
                val localUri = android.net.Uri.parse(mediaId)
                try {
                    contentResolver.openFileDescriptor(localUri, "r")?.close()
                } catch (e: java.io.FileNotFoundException) {
                    throw androidx.media3.common.PlaybackException("Local file deleted", e, androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
                }
                return@Factory dataSpec
            }


            
            var shouldBypassCache = bypassCacheForQualityChange.contains(mediaId)
            
            val dbFormat = runBlocking(Dispatchers.IO) { database.format(mediaId).firstOrNull() }
            
            val cachedLength = androidx.media3.datasource.cache.ContentMetadata.getContentLength(downloadCache.getContentMetadata(mediaId))
                .takeIf { it != androidx.media3.common.C.LENGTH_UNSET.toLong() } ?: dbFormat?.contentLength ?: -1L
            val isFullyDownloaded = cachedLength > 0 && downloadCache.isCached(mediaId, 0, cachedLength)

            val activeQualityInCache = songUrlCache.keys.find { it.startsWith("${mediaId}_") }?.substringAfter("_")?.let {
                runCatching { com.cglabs.lifemusic.constants.AudioQuality.valueOf(it) }.getOrNull()
            }
            val lockedQuality = activeQualityInCache ?: audioQuality

            // 14-12 · Parche de Echo d4b1f6c4 (#974): los bytes de YouTube se guardan con el id de la canción, sin
            // importar la calidad, así que al cambiarla se seguía oyendo la vieja. Si la marca no coincide, se botan.
            if (!isFullyDownloaded && !mediaId.isLocalMediaId()) {
                marcarCalidadDelCache(mediaId, lockedQuality.name)
            }

            if (!shouldBypassCache) {
                if (isFullyDownloaded) {
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                    return@Factory dataSpec
                }

                if (downloadCache.isCached(
                        mediaId,
                        dataSpec.position,
                        if (dataSpec.length >= 0) dataSpec.length else 1
                    )
                ) {
                    songUrlCache["${mediaId}_${lockedQuality.name}"]?.takeIf { it.second > System.currentTimeMillis() }?.let {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                        return@Factory dataSpec.withUri(it.first.toUri())
                    }
                    // Fall through to fetch real URL since it's only partially downloaded
                }

                if (playerCache.isCached(mediaId, dataSpec.position, CHUNK_LENGTH)) {
                    songUrlCache["${mediaId}_${lockedQuality.name}"]?.takeIf { it.second > System.currentTimeMillis() }?.let {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                        return@Factory dataSpec.withUri(it.first.toUri())
                    }
                    Timber.tag(TAG).w("Ghost cache entry for $mediaId, re-fetching")
                    playerCache.removeResource(mediaId)
                }

                songUrlCache["${mediaId}_${lockedQuality.name}"]?.takeIf { it.second > System.currentTimeMillis() }?.let {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId, isOfflinePlayback = true) }
                        return@Factory dataSpec.withUri(it.first.toUri())
                }
            } else {
                Timber.tag("MusicService").i("BYPASSING CACHE for $mediaId due to quality change")
            }

            Timber.tag("MusicService").i("FETCHING STREAM: $mediaId | quality=$lockedQuality")
            val playbackData = runBlocking(Dispatchers.IO) {
                val dbSong = database.song(mediaId).firstOrNull()
                val knownArtist = dbSong?.artists?.joinToString { it.name }?.replace(" - Topic", "")
                val knownTitle = dbSong?.song?.title
                val knownDuration = dbSong?.song?.duration?.let { if (it > 0) it * 1000L else null }

                YTPlayerUtils.playerResponseForPlayback(
                    videoId = mediaId,
                    audioQuality = lockedQuality,
                    connectivityManager = connectivityManager
                )
            }.getOrElse { throwable ->
                when (throwable) {
                    is PlaybackException -> throw throwable

                    is java.net.ConnectException, is java.net.UnknownHostException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        )
                    }

                    is java.net.SocketTimeoutException -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                        )
                    }

                    else -> throw PlaybackException(
                        getString(R.string.error_unknown),
                        throwable,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
            }

            val nonNullPlayback = requireNotNull(playbackData) {
                getString(R.string.error_unknown)
            }
            run {
                val format = nonNullPlayback.format
                
                var targetCacheKey = mediaId
                
                if (dbFormat != null && shouldBypassCache) {
                    Timber.tag(TAG).i("Bypassed cache. Using custom cache key to prevent intercept.")
                    targetCacheKey = "${mediaId}_diff"
                }

                val loudnessDb = nonNullPlayback.audioConfig?.loudnessDb
                val perceptualLoudnessDb = nonNullPlayback.audioConfig?.perceptualLoudnessDb

                Timber.tag(TAG).d("Storing format for $mediaId with loudnessDb: $loudnessDb, perceptualLoudnessDb: $perceptualLoudnessDb")
                if (loudnessDb == null && perceptualLoudnessDb == null) {
                    Timber.tag(TAG).w("No loudness data available from YouTube for video: $mediaId")
                }

                if (!isFullyDownloaded || targetCacheKey == mediaId) {
                    database.query {
                        upsert(
                            FormatEntity(
                                id = mediaId,
                                itag = format.itag,
                                mimeType = format.mimeType.split(";")[0],
                                codecs = format.mimeType.substringAfter("codecs=", "\"\"").substringBefore(";").removeSurrounding("\"").takeIf { it.isNotEmpty() } ?: "unknown",
                                bitrate = format.bitrate,
                                sampleRate = format.audioSampleRate,
                                contentLength = format.contentLength ?: 0L,
                                loudnessDb = loudnessDb,
                                perceptualLoudnessDb = perceptualLoudnessDb,
                                playbackUrl = nonNullPlayback.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                            )
                        )
                    }
                }
                scope.launch(Dispatchers.IO) { recoverSong(mediaId, nonNullPlayback) }

                
                if (bypassCacheForQualityChange.remove(mediaId)) {
                    Timber.tag("MusicService").d("Cleared bypass cache flag for $mediaId after fresh fetch")
                }

                val streamUrl = nonNullPlayback.streamUrl

                songUrlCache["${mediaId}_${lockedQuality.name}"] =
                    streamUrl to System.currentTimeMillis() + (nonNullPlayback.streamExpiresInSeconds * 1000L)
                
                return@Factory dataSpec.buildUpon().setKey(targetCacheKey).setUri(streamUrl.toUri()).build()
            }
        }
    }

    private fun createMediaSourceFactory() =
        DefaultMediaSourceFactory(
            createDataSourceFactory(),
            androidx.media3.extractor.DefaultExtractorsFactory()
        )

    private fun createRenderersFactory(
        eqProcessor: CustomEqualizerAudioProcessor,
        silenceProcessor: SilenceDetectorAudioProcessor,
        filtro: TransitionFilterAudioProcessor,
        vocalProcessor: VocalReducerAudioProcessor,
        envolvente: SurroundAudioProcessor,
        mesa: com.cglabs.lifemusic.eq.audio.MesaDeSonidoAudioProcessor,
        medidor: LevelMeterAudioProcessor,
    ) =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): androidx.media3.exoplayer.audio.AudioSink = SinkConReloj(DefaultAudioSink
                .Builder(this@MusicService)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(

                        arrayOf(
                            // El primero de la cadena a proposito: la cancelacion
                            // de centro necesita el estereo tal cual viene. Si el
                            // ecualizador del usuario tocara antes el balance de
                            // los canales, la voz dejaria de estar exactamente en
                            // el centro y la resta ya no la cancelaria limpia.
                            vocalProcessor,
                            eqProcessor,
                            // El filtro de transicion sustituye al low-shelf del
                            // proyecto de origen: un paso alto de 24 dB/oct hace de
                            // corte de graves de verdad, y el paso bajo permite el
                            // barrido cuando los tempos no casan.
                            filtro,
                            silenceProcessor,
                            // El envolvente va despues del detector de silencio para
                            // que la cola de la sala no le tape un final real.
                            envolvente,
                            // La mesa del carro va al final: su limitador tiene
                            // que ser lo ultimo que toca el audio.
                            mesa,
                            // El ultimo: mide lo que de verdad va a sonar.
                            medidor,
                        ),
                        SilenceSkippingAudioProcessor(2_000_000, 20_000, 256),
                        SonicAudioProcessor(),
                    ),
                ).build(), medidor)
        }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats,
    ) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        val historyDurationMs = dataStore[HistoryDuration]?.times(1000f) ?: 30000f

        if (playbackStats.totalPlayTimeMs >= historyDurationMs &&
            !dataStore.get(PauseListenHistoryKey, false)
        ) {
            database.query {
                incrementTotalPlayTime(mediaItem.mediaId, playbackStats.totalPlayTimeMs)
                try {
                    insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playbackStats.totalPlayTimeMs,
                        ),
                    )
                } catch (_: SQLException) {
                }
            }
        }

        // 2.0 · Nova aprende de lo que saltas: cada cancion que termina de sonar,
        // con cuanto sono. Aunque Nova este apagada (decision de CG), solo en el
        // telefono y respetando «Pausar historial». Ficha: docs/versiones/2.0/nova.md.
        if (!sinSenalNova.remove(mediaItem.mediaId) && !dataStore.get(PauseListenHistoryKey, false)) {
            val duracionMs = (mediaItem.metadata?.duration ?: -1) * 1000L
            val escuchadoMs = playbackStats.totalPlayTimeMs
            com.cglabs.lifemusic.nova.NovaSenales.tipo(escuchadoMs, duracionMs)?.let { tipo ->
                database.query {
                    try {
                        insert(
                            com.cglabs.lifemusic.db.entities.SenalNova(
                                songId = mediaItem.mediaId,
                                fecha = System.currentTimeMillis(),
                                tipo = tipo,
                                escuchadoMs = escuchadoMs,
                                duracionMs = duracionMs,
                            ),
                        )
                    } catch (_: SQLException) {
                    }
                }
                android.util.Log.i(
                    "LifeMusicNova",
                    "senal ${if (tipo == com.cglabs.lifemusic.db.entities.SenalNova.SALTO) "salto" else "escuchada"} " +
                        "${escuchadoMs / 1000}/${duracionMs / 1000} s",
                )
            }
        }

        // Reto de la semana: la cancion acaba de contar (o no, si duro menos de
        // 30 s). Se relee la base en cuanto el evento este escrito y se manda
        // al servidor, con su propio intervalo minimo.
        if (com.cglabs.lifemusic.concurso.Concurso.visible()) {
            scope.launch {
                delay(1_500)
                refrescarProgresoReto(reiniciarEnCurso = true)
                com.cglabs.lifemusic.aguinaldo.Aguinaldo.sincronizar(this@MusicService, database)
                try {
                    com.cglabs.lifemusic.concurso.ConcursoRepository.sincronizar(this@MusicService, database)
                } catch (e: Exception) {
                    Timber.tag(TAG).d(e, "Envio del reto fallido")
                }
            }
        }

        if (playbackStats.totalPlayTimeMs >= historyDurationMs) {
            CoroutineScope(Dispatchers.IO).launch {
                val playbackUrl = database.format(mediaItem.mediaId).first()?.playbackUrl
                    ?: YTPlayerUtils.playerResponseForMetadata(mediaItem.mediaId, null)
                        .getOrNull()?.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                playbackUrl?.let {
                    YouTube.registerPlayback(null, playbackUrl)
                        .onFailure {
                            reportException(it)
                        }
                }
            }
        }
    }

    private fun saveQueueToDisk() {
        if (player.mediaItemCount == 0) {
            Timber.tag(TAG).d("Skipping queue save - no media items")
            return
        }

        try {
            
            val persistQueue = currentQueue.toPersistQueue(
                title = queueTitle,
                items = player.mediaItems.mapNotNull { it.metadata },
                mediaItemIndex = player.currentMediaItemIndex,
                position = player.currentPosition
            )

            val persistAutomix =
                PersistQueue(
                    title = "automix",
                    items = automixItems.value.mapNotNull { it.metadata },
                    mediaItemIndex = 0,
                    position = 0,
                )

            
            val persistPlayerState = PersistPlayerState(
                playWhenReady = player.playWhenReady,
                repeatMode = player.repeatMode,
                shuffleModeEnabled = player.shuffleModeEnabled,
                volume = restorePlayerVolume(playerVolume.value),
                currentPosition = player.currentPosition,
                currentMediaItemIndex = player.currentMediaItemIndex,
                playbackState = player.playbackState
            )

            runCatching {
                filesDir.resolve(PERSISTENT_QUEUE_FILE).outputStream().use { fos ->
                    ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(persistQueue)
                    }
                }
                Timber.tag(TAG).d("Queue saved successfully")
            }.onFailure {
                Timber.tag(TAG).e(it, "Failed to save queue")
                reportException(it)
            }

            runCatching {
            filesDir.resolve(PERSISTENT_AUTOMIX_FILE).outputStream().use { fos ->
                ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(persistAutomix)
                    }
                }
                Timber.tag(TAG).d("Automix saved successfully")
            }.onFailure {
                Timber.tag(TAG).e(it, "Failed to save automix")
                reportException(it)
            }

            runCatching {
                filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).outputStream().use { fos ->
                    ObjectOutputStream(fos).use { oos ->
                        oos.writeObject(persistPlayerState)
                    }
                }
                Timber.tag(TAG).d("Player state saved successfully")
            }.onFailure {
                Timber.tag(TAG).e(it, "Failed to save player state")
                reportException(it)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during queue save operation")
            reportException(e)
        }
    }

    private fun refrescarControlesPantallaApagada() {
        val controles = controlesPantallaApagada ?: return
        if (!::player.isInitialized) return
        controles.update(player.playWhenReady, player.playbackState)
    }

    /** 2.3.0 · Ni el Automix ni la radio vuelven a poner lo que la persona apartó. */
    private fun sinLoQueNoVa(items: List<MediaItem>): List<MediaItem> {
        val lista = loApartado()
        return if (lista.estaVacia()) items else items.filter { lista.cabe(it) }
    }

    private fun loApartado() = NoVaConmigo.Lista(
        canciones = dataStore.get(NoVaConmigoCancionesKey, emptySet()),
        artistas = dataStore.get(NoVaConmigoArtistasKey, emptySet()),
        albumes = dataStore.get(NoVaConmigoAlbumesKey, emptySet()),
    )

    private fun NoVaConmigo.Lista.cabe(item: MediaItem): Boolean {
        val meta = item.metadata
        return cabe(
            cancionId = meta?.id ?: item.mediaId,
            artistaIds = meta?.artists?.mapNotNull { it.id }?.toSet() ?: emptySet(),
            albumId = meta?.album?.id,
        )
    }

    /**
     * 15-12 · Lo que se acaba de apartar sale de una vez de las sugerencias y de la radio que está sonando. Una lista o
     * un álbum que puso la persona no se toca, ni la cola de otro en «Escuchar juntos».
     */
    private suspend fun sacarDeLaRadio(antes: NoVaConmigo.Lista, ahora: NoVaConmigo.Lista) {
        fun sobra(item: MediaItem) = antes.cabe(item) && !ahora.cabe(item)

        automixItems.value = automixItems.value.filterNot(::sobra)
        // En plena mezcla hay dos reproductores con la misma cola: se espera a que quede uno.
        isCrossfading.first { !it }
        val cola = currentQueue
        if (!playerInitialized.value || !cola.sinRepetidas) return
        if (listenTogetherManager.isInRoom && !listenTogetherManager.isHost) return

        val sobran = NoVaConmigo.puestosQueSobran(
            total = player.mediaItemCount,
            actual = player.currentMediaItemIndex,
            propias = if (cola.esRadioCompleta) 0 else originalQueueSize,
        ) { sobra(player.getMediaItemAt(it)) }
        sobran.forEach { player.removeMediaItem(it) }

        // El gesto aparta y pasa a la siguiente. Si esa también era del artista apartado, apenas empezó: se salta.
        val actual = player.currentMediaItem
        if (cola.esRadioCompleta && actual != null && sobra(actual) &&
            player.currentPosition < RECIEN_PUESTA_MS && player.hasNextMediaItem()
        ) {
            player.seekToNextMediaItem()
        }
        if (sobran.isEmpty()) return
        scheduleCrossfade() // La mezcla ya preparada llevaba la cola de antes.
        preloadUpcomingItems()
        traerMasSiFalta()
        if (dataStore.get(PersistentQueueKey, true)) saveQueueToDisk()
    }

    override fun onDestroy() {
        controlesPantallaApagada?.release()
        controlesPantallaApagada = null
        isRunning = false
        instancia = null
        nova?.apagar()
        novaJob.cancel()
        releasePrebuffered()

        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: Exception) {
            
        }
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        castConnectionHandler?.release()
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
        DiscordPresenceManager.stop()
        connectivityObserver.unregister()
        releaseWifiLock()
        abandonAudioFocus()
        releaseLoudnessEnhancer()
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed releasing fading enhancer on destroy")
        } finally {
            fadingLoudnessEnhancer = null
        }
        mediaSession.release()
        player.removeListener(this)
        player.removeListener(sleepTimer)
        playerSilenceProcessors.remove(player)
        
        
        
        player.release()
        discordUpdateJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = super.onBind(intent) ?: binder

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)

        // Keep background playback alive when the user dismisses the UI while a song is
        // actually playing. If playback is paused/stopped, however, there is no reason to
        // retain the foreground service or its MediaSession notification.
        if (::player.isInitialized && !player.isPlaying) {
            Timber.tag(TAG).d("App task removed while playback is inactive; stopping service")

            // Stop the playback engine first so Media3 cannot promote the service again and
            // recreate the notification after it has been dismissed.
            player.stop()

            // Remove both the foreground-service notification and any notification last
            // published by Media3's notification provider.
            stopForeground(STOP_FOREGROUND_REMOVE)
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)

            // onDestroy() releases the MediaLibrarySession, player, audio focus and other
            // resources. Releasing the session there also removes Android's media controls.
            stopSelf()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            MusicWidgetReceiver.ACTION_PLAY_PAUSE -> {
                if (player.isPlaying) player.pause() else player.play()
                updateWidgetUI(player.isPlaying)
            }
            com.cglabs.lifemusic.widget.PlaylistWidgetReceiver.ACTION_MEZCLAR -> {
                // Widget Tu musica: las que te gustan, barajadas. Sin ninguna, se abre la app.
                scope.launch {
                    val canciones = withContext(Dispatchers.IO) {
                        database.likedSongs(com.cglabs.lifemusic.constants.SongSortType.CREATE_DATE, true).first()
                    }
                    if (canciones.isEmpty()) {
                        runCatching { com.cglabs.lifemusic.widget.LifeMusicWidgetManager.abrirApp(this@MusicService).send() }
                    } else {
                        playQueue(
                            com.cglabs.lifemusic.playback.queues.ListQueue(
                                title = getString(R.string.widget_mezclar_me_gusta),
                                items = canciones.shuffled().map { it.toMediaItem() },
                            )
                        )
                    }
                }
            }
            MusicWidgetReceiver.ACTION_LIKE -> {
                toggleLike()
            }
            MusicWidgetReceiver.ACTION_NEXT -> {
                player.seekToNext()
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_PREVIOUS -> {
                player.seekToPrevious()
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_UPDATE_WIDGET -> {
                updateWidgetUI(player.isPlaying)
            }
            "com.cglabs.lifemusic.ACTION_CLEAR_SONG_CACHE" -> {
                val songId = intent.getStringExtra("songId")
                if (songId != null) {
                    songUrlCache.keys.filter { it.startsWith("${songId}_") }.forEach {
                        songUrlCache.remove(it)
                    }
                }
            }
        }

        return super.onStartCommand(intent, flags, startId)
    }

    
    private fun updateWidgetUI(isPlaying: Boolean) {
        scope.launch {
            try {
                val songData = currentSong.value
                val song = songData?.song
                val songTitle = song?.title ?: getString(R.string.no_song_playing)
                val artistName = songData?.artists?.joinToString(", ") { it.name } ?: getString(R.string.tap_to_open)
                val isLiked = songData?.song?.liked == true

                widgetManager.updateWidgets(
                    title = songTitle,
                    artist = artistName,
                    artworkUri = song?.thumbnailUrl,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = if (player.duration != C.TIME_UNSET) player.duration else 0,
                    currentPosition = player.currentPosition
                )
            } catch (e: Exception) {
                
            }
        }
    }

    private var widgetUpdateJob: Job? = null

    private fun startWidgetUpdates() {
        widgetUpdateJob?.cancel()
        // Antes: el widget entero (con la caratula) cada 200 ms, 5 veces por segundo.
        // Ahora solo la barra, cada 2 s y como actualizacion parcial de un numero; el
        // resto se repinta cuando cambia algo (cancion, play/pausa, me gusta).
        widgetUpdateJob = scope.launch {
            while (isActive) {
                if (player.isPlaying) {
                    widgetManager.actualizarProgreso(
                        player.currentPosition,
                        if (player.duration != C.TIME_UNSET) player.duration else 0,
                    )
                }
                delay(2_000)
            }
        }
    }

    private fun stopWidgetUpdates() {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = null
    }

    private fun shareSong() {
        val songData = currentSong.value
        val songId = songData?.song?.id ?: return

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=$songId")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(Intent.createChooser(shareIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    
    suspend fun getStreamUrl(mediaId: String): String? {
        // La URL que ya resolvio el reproductor local (o la precarga de la
        // siguiente) sirve tal cual: el TV comparte la IP publica del telefono.
        // Se ahorra la ida al servidor, que era casi todo el retraso al cambiar
        // de cancion transmitiendo (~4 s). Con un minuto de margen de caducidad.
        val clave = "${mediaId}_${audioQuality.name}"
        songUrlCache[clave]?.takeIf { it.second > System.currentTimeMillis() + 60_000L }?.let { return it.first }
        return withContext(Dispatchers.IO) {
            try {
                val playbackData = YTPlayerUtils.playerResponseForPlayback(
                    videoId = mediaId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                ).getOrNull()
                playbackData?.let {
                    songUrlCache[clave] = it.streamUrl to System.currentTimeMillis() + it.streamExpiresInSeconds * 1000L
                }
                playbackData?.streamUrl
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to get stream URL for Cast")
                null
            }
        }
    }

    
    private fun initializeCast() {
        if (dataStore.get(com.cglabs.lifemusic.constants.EnableGoogleCastKey, true)) {
            try {
                castConnectionHandler = CastConnectionHandler(this, scope, this)
                if (castConnectionHandler?.initialize() != true) {
                    castConnectionHandler?.release()
                    castConnectionHandler = null
                    timber.log.Timber.w("Google Cast not available on this device")
                } else {
                    timber.log.Timber.d("Google Cast initialized")
                }
            } catch (e: RuntimeException) {
                timber.log.Timber.e(e, "Google Play Services not available for Cast")
                castConnectionHandler?.release()
                castConnectionHandler = null
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to initialize Google Cast")
                castConnectionHandler?.release()
                castConnectionHandler = null
            }
        }
    }


    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        android.util.Log.i(
            "LifeMusicPista",
            "salto motivo=$reason de=${oldPosition.mediaItemIndex}@${oldPosition.positionMs} a=${newPosition.mediaItemIndex}@${newPosition.positionMs} jugador=${System.identityHashCode(player)}",
        )
        ultimoSaltoMs = android.os.SystemClock.elapsedRealtime()
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            saltoDeLaPersonaMs = ultimoSaltoMs
            nova?.callar()
            // 2.1.1 · Prueba.4 (reporte de los probadores, 14-11): si la persona salta o adelanta en plena mezcla,
            // la mezcla se corta ya. Antes el fundido seguia con la cancion nueva hasta acabar: arrancaba bajita, la
            // saliente seguia sonando detras y la pastilla, las ondas y el tocadiscos quedaban pegados o palpitando.
            if (isCrossfading.value && fadingPlayer != null && crossfadeJob?.isActive == true) {
                cortarMezclaPorSalto()
                return
            }
            prepareAutomixForCurrentPair()
            scheduleCrossfade()
        }
    }

    /** Se corta la mezcla en curso: el final del fundido deja todo en su sitio y vuelve a planear la siguiente. */
    private fun cortarMezclaPorSalto() {
        android.util.Log.i("LifeMusicMixed", "la persona salto en plena mezcla: se corta")
        mezclaCortadaPorSalto = true
        transicionEnCurso.value = null
        automixDebugInfo.value = null
        crossfadeJob?.cancel()
    }

    private fun currentAutomixPair(): AutomixPair? {
        val currentId = player.currentMediaItem?.mediaId ?: return null
        val repeatOne = cachedRepeatMode == REPEAT_MODE_ONE
        val nextId = if (repeatOne) {
            currentId
        } else {
            val nextIndex = player.nextMediaItemIndex
            if (nextIndex == C.INDEX_UNSET) return null
            player.getMediaItemAt(nextIndex).mediaId
        }
        return AutomixPair(currentId, nextId)
    }

    private fun prepareAutomixForCurrentPair() {
        if (!automixEnabled || !crossfadeEnabled || isCrossfading.value) return
        val pair = currentAutomixPair() ?: return
        maybeAnalyzeBeat(pair.currentId, BeatAnalysisPriority.IMMEDIATE)
        if (pair.nextId != pair.currentId) {
            maybeAnalyzeBeat(pair.nextId, BeatAnalysisPriority.IMMEDIATE)
        }
    }

    private fun isAutomixPlanCurrent(plan: AutomixPlan): Boolean {
        val pair = currentAutomixPair() ?: return false
        return pair.currentId == plan.currentId && pair.nextId == plan.nextId
    }

    private fun scheduleCrossfade() {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        releasePrebuffered()
        if (!crossfadeEnabled || player.duration == C.TIME_UNSET || player.duration <= crossfadeDuration) return
        if (crossfadeGapless && isNextItemGapless()) return
        if (!player.hasNextMediaItem() && player.repeatMode != REPEAT_MODE_ONE) return

        val baseTriggerTime = player.duration - crossfadeDuration.toLong()
        if (baseTriggerTime - player.currentPosition <= 0) return

        val targetMediaId = player.currentMediaItem?.mediaId
        val trackDuration = player.duration

        crossfadeTriggerJob = scope.launch {
            if (!automixEnabled) automixDebugInfo.value = null
            // Plan first: it enqueues analysis for current+next, which must not wait
            // behind slower far-queue lookahead fetches.
            val planResult = if (automixEnabled) {
                computeAutomixPlan(baseTriggerTime, trackDuration)
            } else {
                AutomixPlanResult(plan = null, pairAnalyzed = false)
            }
            val plan = planResult.plan
            if (automixEnabled && planResult.pairAnalyzed) analyzeUpcomingTracks()
            // Sin plan —saliente sin analisis o con confianza baja— el fundido plano
            // se programaba contra la duracion del fichero. Si el analisis al menos
            // sabe donde acaba la musica, que acabe ahi: en generos con cola larga la
            // diferencia es mezclar con la cancion o mezclar con su silencio.
            val triggerTime = plan?.triggerTimeMs ?: run {
                val contentEnd = targetMediaId?.let { id ->
                    withContext(Dispatchers.IO) { database.beatInfo(id) }
                        ?.contentEndMs?.takeIf { it > 0 && it < trackDuration }
                }
                if (contentEnd != null) (contentEnd - crossfadeDuration.toLong()).coerceAtLeast(player.currentPosition + 1000)
                else baseTriggerTime
            }
            if (triggerTime - player.currentPosition <= 0) return@launch

            // Poll playback position instead of a wall-clock delay: position freezes on
            // pause, so the trigger can't misfire while paused and get lost.
            var prebufferStarted = false
            var reescuchada = false
            while (isActive) {
                if (player.currentMediaItem?.mediaId != targetMediaId) return@launch
                val remaining = triggerTime - player.currentPosition
                if (remaining <= 0) break
                // 2.1.x · YouTube entrega la cancion a velocidad de reproduccion: bajarla entera para analizarla tarda
                // minutos. Cuando el reproductor ya tiene el final en cache, volver a escucharla es instantaneo, y llega
                // antes de la mezcla con el tempo del final y el mapa.
                if (!reescuchada && targetMediaId != null && trackDuration > 0 && player.bufferedPosition >= trackDuration - 1_500L) {
                    reescuchada = true
                    val id = targetMediaId
                    scope.launch {
                        val fila = withContext(Dispatchers.IO) { database.beatInfo(id) }
                        if (fila == null || fila.bpmSalida == null || !archivoDeMapa(id).exists()) {
                            android.util.Log.i("LifeMusicMapa", "$id: el final ya esta en cache, se vuelve a escuchar")
                            maybeAnalyzeBeat(id, BeatAnalysisPriority.IMMEDIATE)
                        }
                    }
                }
                if (!prebufferStarted && remaining <= PREBUFFER_LEAD_MS) {
                    prebufferStarted = true
                    prebufferSecondaryPlayer(plan)
                }
                delay(minOf(remaining, 250L))
            }
            if (isActive && player.isPlaying && player.currentMediaItem?.mediaId == targetMediaId && !sleepTimer.pauseWhenSongEnd) {
                if (plan != null && !isAutomixPlanCurrent(plan)) {
                    scheduleCrossfade()
                    return@launch
                }
                startCrossfade(plan)
            }
        }
    }

    /**
     * Builds a beat-aligned transition from cached beat analysis of the outgoing and
     * incoming tracks. Returns null (plain crossfade fallback) when either track lacks
     * usable analysis; kicks off lazy analysis in that case so a later transition can align.
     */
    private suspend fun computeAutomixPlan(baseTriggerTime: Long, trackDuration: Long): AutomixPlanResult {
        val pair = currentAutomixPair() ?: return AutomixPlanResult(plan = null, pairAnalyzed = false)
        val currentId = pair.currentId
        val nextId = pair.nextId

        val (outBeat, inBeat) = withContext(Dispatchers.IO) {
            database.beatInfo(currentId)?.vigente()?.paraSalir() to database.beatInfo(nextId)?.vigente()?.paraEntrar()
        }
        if (outBeat == null) maybeAnalyzeBeat(currentId, BeatAnalysisPriority.IMMEDIATE)
        if (inBeat == null && nextId != currentId) maybeAnalyzeBeat(nextId, BeatAnalysisPriority.IMMEDIATE)
        // 2.1.0 · Filas sin el tempo del final o del comienzo: se mezcla con lo que hay y se reanaliza para la proxima.
        if (outBeat != null && outBeat.bpmSalida == null) maybeAnalyzeBeat(currentId, BeatAnalysisPriority.IMMEDIATE)
        if (inBeat != null && inBeat.bpmEntrada == null && nextId != currentId) maybeAnalyzeBeat(nextId, BeatAnalysisPriority.IMMEDIATE)
        val partialDebug = AutomixDebugInfo(
            status = "",
            outBpm = outBeat?.bpm, outConfidence = outBeat?.confidence, outMixOutMs = outBeat?.mixOutPointMs,
            inBpm = inBeat?.bpm, inConfidence = inBeat?.confidence, inMixInMs = inBeat?.mixInPointMs,
        )
        // Sin rejilla de la SALIENTE no hay nada a lo que anclar: fundido plano.
        // La entrante es otra historia, mas abajo.
        if (outBeat == null) {
            Timber.tag(TAG).d("Automix fallback: outgoing beat info missing")
            automixDebugInfo.value = partialDebug.copy(status = "fallback: analysis pending (current)")
            return AutomixPlanResult(plan = null, pairAnalyzed = false)
        }
        if (outBeat.confidence < 0.3f || outBeat.bpm <= 0f) {
            Timber.tag(TAG).d("Automix fallback: outgoing low confidence (%.2f/%.0fbpm)", outBeat.confidence, outBeat.bpm)
            automixDebugInfo.value = partialDebug.copy(status = "fallback: low confidence (current)")
            return AutomixPlanResult(plan = null, pairAnalyzed = true)
        }
        // Antes, si la entrante faltaba o era poco fiable, se tiraba el plan entero y
        // se caia a fundido plano: todo o nada. Ahora se degrada: no se estira el
        // tempo ni se alinea el beat, pero SI se ancla la salida a frase de la
        // saliente y se conduce un barrido de filtro. Sigue sonando a DJ.
        val entranteFiable = inBeat != null && inBeat.confidence >= 0.3f && inBeat.bpm > 0f

        // Lo que el usuario decidio en Ajustes: cuanto se recorta y con que estilo.
        val modo = dataStore.get(AutomixModoKey).toEnum(AutomixModo.CANCION_COMPLETA)
        val estiloPedido = dataStore.get(AutomixEstiloKey).toEnum(AutomixEstilo.AUTOMATICO)

        val periodMs = (60_000f / outBeat.bpm).toDouble()

        // DJ blend: 16 beats of the outgoing track (4 bars), 6-16s bounds. Un cierre
        // es otra cosa: nadie suena debajo, asi que 16 beats de graves apagandose
        // se hacen eternos. 8 beats, 3-6 s: lo que tarda un DJ en cerrar un filtro.
        // 2.1.0 · Mixed Editor: el corte dura lo que un parpadeo, el eco seis golpes (el ultimo de la saliente y la cola),
        // y los que se superponen, los compases que eligio el usuario (4, 8 o 16) o los 16 golpes de siempre.
        // 2.1.x · Prueba.21: las mezclas largas por frases son cosa del Mixed Editor. Fuera de el, el largo elegido
        // en la hoja no cuenta y manda la regla de la radio (ReglaDeRadio).
        val largoPedido = if (mixedEditor.value) dataStore.get(MixedLargoKey) ?: 0 else 0
        val conLargoPropio = estiloPedido == AutomixEstilo.CIERRE || estiloPedido == AutomixEstilo.CORTE ||
            estiloPedido == AutomixEstilo.ECO
        val porRadio = modo == AutomixModo.CANCION_COMPLETA && !conLargoPropio && largoPedido !in listOf(4, 8, 16)
        val perfil = ReglaDeRadio.perfil(outBeat.confidence, inBeat?.confidence)

        // Dynamic mix-out: start the transition where the song's body ends (outro begins)
        // rather than a fixed distance from the end. Sentinel <= 0 means "no outro found".
        // La transicion tiene que TERMINAR donde acaba la musica, no donde acaba el
        // fichero. En una salsa o un vallenato la diferencia son 20 o 30 segundos de
        // fade y silencio, y sin esto el filtro actuaba sobre nada.
        val contentEnd = outBeat.contentEndMs?.takeIf { it > 0 && it <= trackDuration } ?: trackDuration
        // La radio: se superpone solo la cola de la saliente (ya se apaga) con la intro de la entrante (aun no canta).
        val colaMs = ReglaDeRadio.cola(contentEnd, outBeat.mixOutPointMs)
        val introMs = ReglaDeRadio.intro(inBeat != null, inBeat?.contentStartMs, inBeat?.mixInPointMs)

        val overlapMs = when {
            estiloPedido == AutomixEstilo.CIERRE -> (8 * periodMs).toLong().coerceIn(3_000L, 6_000L)
            estiloPedido == AutomixEstilo.CORTE -> CORTE_MS
            estiloPedido == AutomixEstilo.ECO -> (6 * periodMs).toLong().coerceIn(2_500L, 7_000L)
            largoPedido in listOf(4, 8, 16) -> (largoPedido * 4 * periodMs).toLong().coerceIn(3_000L, 48_000L)
            porRadio -> ReglaDeRadio.superposicion(colaMs, introMs, perfil)
            else -> (16 * periodMs).toLong().coerceIn(6_000L, 16_000L)
        }
        val minimoMs = when {
            estiloPedido == AutomixEstilo.CORTE -> CORTE_MS
            porRadio -> ReglaDeRadio.MINIMO_MS
            else -> 3_000L
        }
        val latestTrigger = contentEnd - overlapMs
        // Salir en el outro es cosa de DJ. En «cancion completa» la salsa se lleva
        // su mambo entero y la transicion ocupa solo los ultimos compases audibles.
        val mixOut = outBeat.mixOutPointMs?.takeIf { it > 0 && modo == AutomixModo.DJ }
        val effectiveTrigger = mixOut?.coerceAtMost(latestTrigger) ?: latestTrigger

        // Snap the fade start onto an 8-beat phrase boundary of the outgoing track's grid.
        // Anchor past the current position so re-planning late (pause/seek near the end)
        // still lands on the next musical boundary instead of giving up.
        val phraseMs = periodMs * 8
        var triggerTime: Long
        if (porRadio) {
            // La radio: la mezcla termina donde se acaba la musica de la saliente, con el arranque en su compas mas
            // cercano. Si se replanea tarde (pausa, salto), arranca en cuanto se pueda.
            triggerTime = ReglaDeRadio.arranque(contentEnd, overlapMs, outBeat.firstBeatOffsetMs, periodMs)
                .coerceAtLeast(player.currentPosition + 1000)
        } else {
            val anchor = maxOf(effectiveTrigger, player.currentPosition + 1000)
            val k = ((anchor - outBeat.firstBeatOffsetMs) / phraseMs).toLong()
            triggerTime = (outBeat.firstBeatOffsetMs + k * phraseMs).toLong()
            if (triggerTime < anchor) triggerTime = (outBeat.firstBeatOffsetMs + (k + 1) * phraseMs).toLong()
            // Ajustar hacia delante puede empujar el fundido mas alla de donde se oye
            // musica. Si pasa, se prefiere la frase ANTERIOR mientras siga por delante de
            // la posicion actual: mejor entrar un poco antes que mezclar con silencio.
            if (triggerTime + overlapMs > contentEnd) {
                val previa = (triggerTime - phraseMs).toLong()
                if (previa > player.currentPosition + 1000) triggerTime = previa
            }
        }
        // Phrase-snapping can push triggerTime past latestTrigger by up to ~1 phrase.
        // The outgoing player keeps its own playlist and keeps advancing in real time
        // during the fade, so the full overlap must fit before its natural end or it
        // auto-advances on its own mid-fade — playing the next track a second time (or
        // wrapping to track 1 on repeat-all). Rather than discarding the whole plan for
        // a few seconds of overshoot, shrink the overlap to whatever room is actually
        // left; only fall back if that leaves too little room to blend at all.
        // 2.1.x · Si en la mesa se eligio por donde sale, se respeta (si todavia esta por delante).
        var salidaDeLaMesa = false
        salidaElegida[currentId]?.let { elegida ->
            if (elegida > player.currentPosition + 1_000L && elegida < trackDuration - minimoMs) {
                triggerTime = elegida
                salidaDeLaMesa = true
            }
        }
        val roomMs = trackDuration - 500 - triggerTime
        // En la radio la mezcla termina con la musica: el ajuste al compas la alarga o la acorta un poco.
        val overlapPlaneado = if (porRadio && !salidaDeLaMesa) (contentEnd - triggerTime).coerceAtLeast(minimoMs) else overlapMs
        val effectiveOverlapMs = overlapPlaneado.coerceAtMost(roomMs)
        if (effectiveOverlapMs < minimoMs || triggerTime >= trackDuration - minimoMs) {
            Timber.tag(TAG).d("Automix fallback: trigger %d out of range (pos=%d dur=%d overlap=%d)", triggerTime, player.currentPosition, trackDuration, overlapMs)
            automixDebugInfo.value = partialDebug.copy(status = "fallback: trigger out of range")
            return AutomixPlanResult(plan = null, pairAnalyzed = true)
        }

        // Tres niveles en vez de dos, y el estilo lo decide la distancia de tempo:
        //   <= 4 %  AL_BEAT + BLEND   estirar es transparente; los graves cambian de mano
        //   <= 8 %  AL_BEAT + FILTRO  se estira aun, pero el filtro tapa la deriva
        //   >  8 %  ASISTIDO + FILTRO sin estirar; el barrido hace la transicion
        // El 4 % sale de BitChord (MAX_STRETCH_DEVIATION); el 8 % era el tope de Echo
        // y se conserva como limite de estiramiento.
        // 2.1.x · Prueba.21: el tope de estiramiento baja del 8 % al 5 % (Kim et al., ISMIR 2020: el 86 % de los DJ
        // estira menos del 5 %). En la radio, ademas, solo con golpe claro en las dos y 4 compases de mezcla.
        val nivel: NivelTransicion
        val estiloAutomatico: EstiloTransicion
        var tempoRatio = 1f
        if (entranteFiable) {
            tempoRatio = outBeat.bpm / inBeat!!.bpm
            while (tempoRatio > 1.5f) tempoRatio /= 2f
            while (tempoRatio < 0.667f) tempoRatio *= 2f
        }
        val desvio = kotlin.math.abs(tempoRatio - 1f)
        if (porRadio) {
            val alGolpe = entranteFiable && ReglaDeRadio.alGolpe(desvio, perfil, effectiveOverlapMs, periodMs)
            nivel = when {
                alGolpe -> NivelTransicion.AL_BEAT
                perfil == ReglaDeRadio.Perfil.RITMICO -> NivelTransicion.ASISTIDO
                else -> NivelTransicion.PLANO
            }
            estiloAutomatico = ReglaDeRadio.estilo(perfil, alGolpe)
            if (!alGolpe) tempoRatio = 1f
        } else if (entranteFiable) {
            when {
                desvio <= 0.04f -> { nivel = NivelTransicion.AL_BEAT; estiloAutomatico = EstiloTransicion.BLEND }
                desvio <= ReglaDeRadio.ESTIRAR_HASTA -> { nivel = NivelTransicion.AL_BEAT; estiloAutomatico = EstiloTransicion.FILTRO }
                else -> { nivel = NivelTransicion.ASISTIDO; estiloAutomatico = EstiloTransicion.FILTRO; tempoRatio = 1f }
            }
        } else {
            nivel = NivelTransicion.ASISTIDO
            estiloAutomatico = EstiloTransicion.FILTRO
        }
        // El nivel (estirar o no, alinear o no) lo sigue decidiendo el material; el
        // estilo lo puede fijar el usuario. Un blend forzado con tempos lejanos no
        // se estira: cambian de mano los graves y ya.
        val estilo = when (estiloPedido) {
            AutomixEstilo.AUTOMATICO -> estiloAutomatico
            AutomixEstilo.BLEND -> EstiloTransicion.BLEND
            AutomixEstilo.FILTRO -> EstiloTransicion.FILTRO
            AutomixEstilo.PLANO -> EstiloTransicion.PLANO
            AutomixEstilo.CIERRE -> EstiloTransicion.CIERRE
            AutomixEstilo.CORTE -> EstiloTransicion.CORTE
            AutomixEstilo.ECO -> EstiloTransicion.ECO
        }
        // Solo se estira lo que suena encima: en un corte, un eco o un cierre la entrante entra sola, a su tempo.
        if (estilo == EstiloTransicion.CORTE || estilo == EstiloTransicion.ECO || estilo == EstiloTransicion.CIERRE) {
            tempoRatio = 1f
        }

        // Harmonic correction: compare keys via their relative-major pitch class (a minor
        // key's relative major sits 3 semitones up), then pitch-shift the incoming track
        // the minimal circular distance to align. Skip when either key is unknown, when
        // they already match, or when the shift would be large enough to sound worse than
        // the clash it's fixing (>3 semitones).
        var pitchRatio = 1f
        val outKeyClass = outBeat.keyPitchClass
        val inKeyClass = inBeat?.keyPitchClass
        if (outKeyClass != null && inKeyClass != null) {
            val outEffective = if (outBeat.keyIsMinor == true) (outKeyClass + 3) % 12 else outKeyClass
            val inEffective = if (inBeat?.keyIsMinor == true) (inKeyClass + 3) % 12 else inKeyClass
            var semitoneShift = (outEffective - inEffective) % 12
            if (semitoneShift > 6) semitoneShift -= 12
            if (semitoneShift < -6) semitoneShift += 12
            if (semitoneShift != 0 && kotlin.math.abs(semitoneShift) <= 3) {
                pitchRatio = Math.pow(2.0, semitoneShift / 12.0).toFloat()
            }
        }

        // Donde arranca la entrante.
        //  - DJ: pasada la intro, en su propia rejilla de 8 beats.
        //  - Cancion completa: en el primer bloque audible —solo se salta el silencio
        //    digital de la subida— y, si hay rejilla, en el beat siguiente para que
        //    los golpes caigan juntos. Nunca una frase entera: eso es lo que se
        //    comia 14 s de acordeon.
        val incomingStart = when (modo) {
            AutomixModo.DJ -> if (entranteFiable) {
                val inPeriodMs = (60_000f / inBeat!!.bpm).toDouble()
                val rawStart = inBeat.mixInPointMs?.takeIf { it > 0 } ?: inBeat.firstBeatOffsetMs
                val inPhraseMs = inPeriodMs * 8
                val inK = kotlin.math.ceil((rawStart - inBeat.firstBeatOffsetMs) / inPhraseMs).toLong().coerceAtLeast(0)
                (inBeat.firstBeatOffsetMs + inK * inPhraseMs).toLong()
            } else {
                // Sin rejilla fiable no hay frase a la que ajustar: se entra donde el
                // analisis parcial diga, o al principio.
                inBeat?.mixInPointMs?.takeIf { it > 0 } ?: 0L
            }
            AutomixModo.CANCION_COMPLETA -> {
                val audible = inBeat?.contentStartMs?.takeIf { it > 0 } ?: 0L
                // En un cierre no suenan a la vez: ajustar al beat solo se comeria
                // hasta un golpe de la intro para nada.
                if (entranteFiable && nivel == NivelTransicion.AL_BEAT && estilo != EstiloTransicion.CIERRE) {
                    val inPeriodMs = (60_000f / inBeat!!.bpm).toDouble()
                    val inK = kotlin.math.ceil((audible - inBeat.firstBeatOffsetMs) / inPeriodMs).toLong().coerceAtLeast(0)
                    (inBeat.firstBeatOffsetMs + inK * inPeriodMs).toLong()
                } else audible
            }
        }

        val plan = AutomixPlan(
            currentId = currentId,
            nextId = nextId,
            triggerTimeMs = triggerTime,
            incomingStartMs = entradaElegida[nextId] ?: incomingStart,
            tempoRatio = tempoRatio,
            pitchRatio = pitchRatio,
            overlapMs = effectiveOverlapMs,
            nivel = nivel,
            estilo = estilo,
            outBpm = outBeat.bpm,
            inBpm = inBeat?.bpm ?: 0f,
            outFirstBeatMs = outBeat.firstBeatOffsetMs,
            inFirstBeatMs = inBeat?.firstBeatOffsetMs ?: 0L,
            compases = (effectiveOverlapMs / (4 * periodMs)).roundToInt(),
            conRiser = estiloPedido == AutomixEstilo.FILTRO,
        )
        Timber.tag(TAG).d(
            "Automix plan: trigger=%dms incomingStart=%dms tempoRatio=%.3f pitchRatio=%.3f overlap=%dms",
            plan.triggerTimeMs, plan.incomingStartMs, plan.tempoRatio, plan.pitchRatio, plan.overlapMs
        )
        // 2.1.x · Para afinar con datos: de donde salio cada mezcla.
        android.util.Log.i(
            "LifeMusicMezcla",
            "plan ${if (porRadio) "radio" else "frases"} perfil=${perfil.name.lowercase()} cola=${colaMs ?: "?"} " +
                "intro=${introMs ?: "?"} mezcla=${plan.overlapMs} ms arranca=${plan.triggerTimeMs} fin=$contentEnd " +
                "entra=${plan.incomingStartMs} desvio=${"%.3f".format(desvio)} nivel=${nivel.name.lowercase()} " +
                "estilo=${estilo.name.lowercase()} conf=${"%.2f".format(outBeat.confidence)}/${inBeat?.confidence?.let { "%.2f".format(it) } ?: "?"}",
        )
        automixDebugInfo.value = partialDebug.copy(
            status = "plan ready: ${nivel.name.lowercase()} / ${estilo.name.lowercase()} / ${modo.name.lowercase()}",
            estilo = if (estilo == EstiloTransicion.FILTRO && !plan.conRiser) "bajos" else estilo.name.lowercase(),
            compases = plan.compases,
            overlapMs = plan.overlapMs,
            triggerTimeMs = plan.triggerTimeMs,
            incomingStartMs = plan.incomingStartMs,
            tempoRatio = plan.tempoRatio,
        )
        return AutomixPlanResult(plan = plan, pairAnalyzed = true)
    }

    /**
     * Queue lookahead: analyze the next few upcoming tracks while the current one plays,
     * so beat data is ready by the time their transition is planned.
     */
    private fun analyzeUpcomingTracks() {
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return
        // Skip the immediate next item: the transition planner already enqueues it
        // (with priority over this far-queue lookahead).
        var index = timeline.getNextWindowIndex(
            player.currentMediaItemIndex, REPEAT_MODE_OFF, player.shuffleModeEnabled
        )
        if (index == C.INDEX_UNSET) return
        repeat(2) {
            index = timeline.getNextWindowIndex(index, REPEAT_MODE_OFF, player.shuffleModeEnabled)
            if (index == C.INDEX_UNSET) return
            maybeAnalyzeBeat(player.getMediaItemAt(index).mediaId, BeatAnalysisPriority.LOOKAHEAD)
        }
    }

    /**
     * Una fuente de lectura de [mediaId] por la misma cadena que el reproductor
     * (descargas y cache primero, red si falta, la URL resuelta y renovada por el
     * servicio). La usa el servidor local que le entrega el audio a un TV por
     * DLNA: asi suenan tambien las descargadas y lo que ya esta en cache, y el
     * TV nunca necesita pedirle nada a YouTube por su cuenta. Una por peticion
     * (no son seguras entre hilos). Null para archivos locales del telefono.
     */
    fun fuenteParaServir(mediaId: String): Pair<DataSource, android.net.Uri>? {
        if (mediaId.isLocalMediaId()) return null
        return analysisDataSourceFactory.createDataSource() to playbackSeedUri(mediaId).toUri()
    }

    /**
     * La version AAC (audio/mp4) de [mediaId] y su tamaño (-1 si no se sabe), para
     * reproductores DLNA que no aceptan Opus/WebM. Aparte de la cache del
     * reproductor, que guarda el formato que el eligio.
     */
    suspend fun urlAacParaDlna(mediaId: String): Pair<String, Long>? = withContext(Dispatchers.IO) {
        runCatching {
            val d = YTPlayerUtils.playerResponseForPlayback(
                videoId = mediaId,
                audioQuality = audioQuality,
                connectivityManager = connectivityManager,
                preferirAac = true,
            ).getOrNull() ?: return@runCatching null
            if (!d.format.mimeType.startsWith("audio/mp4")) return@runCatching null
            d.streamUrl to (d.format.contentLength ?: -1L)
        }.getOrNull()
    }

    /**
     * Tempo de una cancion para quien lo necesite fuera de Automix (el receptor
     * de Cast late con el). Si ya esta analizada, vuelve al instante; si no, la
     * analiza ahora —baja el audio por la cadena de reproduccion, cache primero—
     * y espera el resultado. Null si no se pudo o el tempo no es fiable.
     */
    suspend fun tempoDe(mediaId: String): BeatInfoEntity? {
        fun guardado() = database.beatInfo(mediaId)?.vigente()?.takeIf { it.bpm > 40f && it.confidence >= 0.4f }
        withContext(Dispatchers.IO) { guardado() }?.let { return it }
        if (withContext(Dispatchers.IO) { database.beatInfo(mediaId)?.vigente() } != null) return null // ya se intento: sin tempo
        maybeAnalyzeBeat(mediaId, BeatAnalysisPriority.IMMEDIATE)
        synchronized(beatAnalysisJobs) { beatAnalysisJobs[mediaId]?.job }?.join()
        return withContext(Dispatchers.IO) { guardado() }
    }

    /**
     * Golpes reales de una cancion (22-10, pedido de CG): el tema Escenario del TV solo salta con ellos. Se
     * miden una vez por cancion y quedan en memoria (las 30 ultimas); de a una para no bajar dos canciones a la vez.
     * Null si no se pudo medir en 45 s.
     */
    private val golpesMedidos = object : LinkedHashMap<String, DetectorDeGolpes.Golpes>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DetectorDeGolpes.Golpes>?) = size > 30
    }
    private val golpesMutex = kotlinx.coroutines.sync.Mutex()
    suspend fun golpesDe(mediaId: String): DetectorDeGolpes.Golpes? = golpesMutex.withLock {
        synchronized(golpesMedidos) { golpesMedidos[mediaId] }?.let { return@withLock it }
        val inicio = android.os.SystemClock.elapsedRealtime()
        val vencido = { android.os.SystemClock.elapsedRealtime() - inicio > 45_000 }
        val golpes = withContext(Dispatchers.IO) {
            if (mediaId.isLocalMediaId()) DetectorDeGolpes.deUri(this@MusicService, android.net.Uri.parse(mediaId), vencido)
            else DetectorDeGolpes.deStream(analysisDataSourceFactory, mediaId, cacheDir, playbackSeedUri(mediaId).toUri(), vencido)
        }
        Timber.tag(TAG).d("Golpes de %s: %s en %d ms", mediaId, golpes?.ms?.size ?: "sin resultado", android.os.SystemClock.elapsedRealtime() - inicio)
        if (golpes != null) synchronized(golpesMedidos) { golpesMedidos[mediaId] = golpes }
        golpes
    }

    /**
     * Lazy per-track beat analysis; fetches audio through the playback data-source chain
     * (cache-first, network otherwise) and stores the result permanently. Serialized so
     * lookahead doesn't stack up parallel downloads.
     */
    private fun maybeAnalyzeBeat(
        mediaId: String,
        priority: BeatAnalysisPriority = BeatAnalysisPriority.IMMEDIATE,
    ) {
        synchronized(beatAnalysisJobs) {
            val existing = beatAnalysisJobs[mediaId]
            if (existing != null) {
                // A fetch is already running for this track. Never cancel-and-restart it:
                // that throws away the bytes already downloaded (often megabytes) right when
                // the track is about to be needed. Promote its priority in place instead so
                // the in-flight download finishes and its result is reused.
                if (priority == BeatAnalysisPriority.IMMEDIATE &&
                    existing.priority == BeatAnalysisPriority.LOOKAHEAD
                ) {
                    Timber.tag(TAG).d("Beat analysis priority promoted in place for %s", mediaId)
                    beatAnalysisJobs[mediaId] = existing.copy(priority = BeatAnalysisPriority.IMMEDIATE)
                }
                return
            }

            val job = scope.launch(Dispatchers.IO) {
                val mutex = when (priority) {
                    BeatAnalysisPriority.IMMEDIATE -> immediateBeatAnalysisMutex
                    BeatAnalysisPriority.LOOKAHEAD -> lookaheadBeatAnalysisMutex
                }
                mutex.withLock {
                    try {
                        runBeatAnalysis(mediaId, priority)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        Timber.tag(TAG).d("Beat analysis cancelled for %s (%s)", mediaId, priority)
                        throw e
                    } catch (e: Exception) {
                        Timber.tag(TAG).w(e, "Beat analysis failed for $mediaId")
                    } finally {
                        synchronized(beatAnalysisJobs) {
                            val current = beatAnalysisJobs[mediaId]
                            if (current?.job == coroutineContext[Job]) {
                                beatAnalysisJobs.remove(mediaId)
                            }
                        }
                    }
                }
            }
            beatAnalysisJobs[mediaId] = BeatAnalysisHandle(priority, job)
        }
    }

    private suspend fun runBeatAnalysis(mediaId: String, priority: BeatAnalysisPriority) {
        val existing = database.beatInfo(mediaId)
        // Se salta si ya esta analizada con todo. Una fila con bpm pero sin mixOut o
        // sin contentEnd es de una version anterior del analizador: se reanaliza una
        // vez y ya. Asi las canciones ya analizadas ganan el fin de contenido solas.
        val incompleta = existing != null && existing.bpm > 0f &&
            (existing.mixOutPointMs == null || existing.contentEndMs == null || existing.contentStartMs == null ||
                existing.bpmSalida == null)
        // 2.1.0 · Lo analizado antes del arreglo del dembow puede tener el tempo a 4/3: se reanaliza una vez.
        val vieja = existing != null && existing.analyzedAt < TEMPO_VIGENTE_DESDE
        // 2.1.x · Sin mapa todavia (dos intentos por sesion, para no bajar la cancion una y otra vez).
        val sinMapa = !archivoDeMapa(mediaId).exists() && (intentosDeMapa[mediaId] ?: 0) < 2
        if (existing != null && !incompleta && !vieja && !sinMapa) return
        intentosDeMapa.merge(mediaId, 1, Int::plus)
        Timber.tag(TAG).d("Beat analysis starting for %s (%s)", mediaId, priority)

        val result: BeatAnalyzer.Result?
        val dataComplete: Boolean
        val startedAt = android.os.SystemClock.elapsedRealtime()
        val analysisContext = coroutineContext
        fun timedOutOrCancelled(): Boolean =
            !analysisContext.isActive ||
                android.os.SystemClock.elapsedRealtime() - startedAt > beatAnalysisTimeoutMs(priority)
        if (mediaId.isLocalMediaId()) {
            result = BeatAnalyzer.analyzeUri(
                this@MusicService,
                android.net.Uri.parse(mediaId),
                shouldCancel = ::timedOutOrCancelled,
            )
            dataComplete = true
            BeatAnalyzer.construirMapa(result?.bpm ?: 0f, result?.firstBeatOffsetMs ?: 0L, ::timedOutOrCancelled) { extractor ->
                extractor.setDataSource(this@MusicService, android.net.Uri.parse(mediaId), null)
            }?.let { guardarMapa(mediaId, it) }
        } else {
            val fetched = BeatAnalyzer.analyzeStream(
                analysisDataSourceFactory,
                mediaId,
                cacheDir,
                uri = playbackSeedUri(mediaId).toUri(),
                // Con el tiempo justo para analizar lo bajado: si YouTube la entrega lento, se analiza el comienzo.
                shouldCancel = {
                    !analysisContext.isActive ||
                        android.os.SystemClock.elapsedRealtime() - startedAt > beatAnalysisTimeoutMs(priority) + 15_000L
                },
                cortarDescarga = { android.os.SystemClock.elapsedRealtime() - startedAt > beatAnalysisTimeoutMs(priority) - 12_000L },
                rejillaDeRespaldo = existing?.takeIf { it.bpm > 0f }?.let { it.bpm to it.firstBeatOffsetMs },
            )
                ?: run {
                    Timber.tag(TAG).d("Beat analysis skipped for %s: fetch failed", mediaId)
                    return // retry on a later transition
                }
            result = fetched.result
            dataComplete = fetched.complete
            fetched.mapa?.let { guardarMapa(mediaId, it) }
        }
        Timber.tag(TAG).d(
            "Beat analysis done for %s: %s", mediaId,
            result?.let { "bpm=%.1f conf=%.2f mixIn=%s mixOut=%s".format(it.bpm, it.confidence, it.mixInPointMs, it.mixOutPointMs) } ?: "failed (complete=$dataComplete)"
        )
        if (result == null && !dataComplete) return // partial data; retry when fully cached

        val entity = result?.let {
            BeatInfoEntity(
                mediaId, it.bpm, it.firstBeatOffsetMs, it.confidence,
                mixInPointMs = it.mixInPointMs ?: -1L, // -1 sentinel: scanned, none found
                mixOutPointMs = it.mixOutPointMs ?: -1L,
                keyPitchClass = it.keyPitchClass,
                keyIsMinor = it.keyIsMinor,
                contentEndMs = it.contentEndMs ?: -1L,
                contentStartMs = it.contentStartMs ?: -1L,
                bpmSalida = it.bpmSalida ?: -1f,
                primerGolpeSalidaMs = it.primerGolpeSalidaMs,
                bpmEntrada = it.bpmEntrada ?: -1f,
                primerGolpeEntradaMs = it.primerGolpeEntradaMs,
            )
        } ?: BeatInfoEntity(
            mediaId, 0f, 0L, 0f, mixInPointMs = -1L, mixOutPointMs = -1L, contentEndMs = -1L, contentStartMs = -1L,
            bpmSalida = -1f, bpmEntrada = -1f,
        )
        withContext(Dispatchers.IO) { database.upsert(entity) }

        // Fresh data may unlock a beat-aligned plan for the ongoing transition:
        // re-arm the scheduler if this track is the current or next item.
        withContext(Dispatchers.Main) {
            val currentId = player.currentMediaItem?.mediaId
            val nextIndex = player.nextMediaItemIndex
            val nextId = if (nextIndex != C.INDEX_UNSET) player.getMediaItemAt(nextIndex).mediaId else null
            if (mediaId == currentId || mediaId == nextId) scheduleCrossfade()
        }
    }

    private fun isNextItemGapless(): Boolean {
        val current = player.currentMediaItem?.mediaMetadata ?: return false
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) return false
        val next = player.getMediaItemAt(nextIndex).mediaMetadata
        return current.albumTitle != null && current.albumTitle == next.albumTitle
    }

    private fun releasePrebuffered() {
        val pb = prebuffered ?: return
        prebuffered = null
        playerFilters.remove(pb.player)
        playerSurround.remove(pb.player)
        playerMeters.remove(pb.player)
        playerSilenceProcessors.remove(pb.player)
        try {
            pb.player.removeListener(secondaryPlayerListener)
            pb.player.stop()
            pb.player.clearMediaItems()
            pb.player.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed to release prebuffered crossfade player")
        }
    }

    /**
     * Builds and prepares the secondary player ahead of the actual trigger, muted and not
     * yet playing, so the blend doesn't have to cold-start a fresh decode/buffer right when
     * it needs to be audible. Adopted by [startCrossfade] if it's still valid by then.
     */
    private fun prebufferSecondaryPlayer(plan: AutomixPlan?) {
        if (isCrossfading.value || secondaryPlayer != null || prebuffered != null) return

        val savedRepeatMode = cachedRepeatMode
        val savedShuffleEnabled = cachedShuffleEnabled
        val targetIndex = if (savedRepeatMode == REPEAT_MODE_ONE) {
            player.currentMediaItemIndex
        } else {
            player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET) return
        val targetMediaId = player.getMediaItemAt(targetIndex).mediaId

        val secPlayer = createExoPlayer()
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = mutableListOf<MediaItem>()
        for (i in 0 until itemCount) items.add(player.getMediaItemAt(i))
        secPlayer.setMediaItems(items)

        secPlayer.seekTo(targetIndex, plan?.incomingStartMs ?: 0)
        if (plan != null) {
            val base = try { player.playbackParameters } catch (e: Exception) { PlaybackParameters.DEFAULT }
            secPlayer.playbackParameters = PlaybackParameters(base.speed * velocidadDeEntrada(plan), base.pitch)
        }
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = savedShuffleEnabled
        secPlayer.prepare() // playWhenReady left false: buffers ahead without playing.

        prebuffered = PrebufferedTransition(secPlayer, plan, targetMediaId)
    }

    /**
     * 2.1.0 · A que velocidad arranca la entrante: estirada al tempo de la saliente si la pareja va al golpe y el estilo
     * las superpone. Sin cambiar el tono: lo hace Sonic, que ya viene en ExoPlayer.
     */
    /**
     * 2.1.0 · La rejilla con la que se mezcla: la del final para la que sale y la del comienzo para la que entra, si
     * se pudieron medir. El resto del planificador no cambia: lee bpm y firstBeatOffsetMs como siempre.
     */
    private fun BeatInfoEntity.paraSalir(): BeatInfoEntity {
        val b = bpmSalida?.takeIf { it > 0f } ?: return this
        return copy(bpm = b, firstBeatOffsetMs = primerGolpeSalidaMs ?: firstBeatOffsetMs)
    }

    private fun BeatInfoEntity.paraEntrar(): BeatInfoEntity {
        val b = bpmEntrada?.takeIf { it > 0f } ?: return this
        return copy(bpm = b, firstBeatOffsetMs = primerGolpeEntradaMs ?: firstBeatOffsetMs)
    }

    /** 2.1.0 · Null si el analisis es de antes del arreglo del dembow (su tempo puede estar a 4/3). */
    private fun BeatInfoEntity.vigente(): BeatInfoEntity? = takeIf { it.analyzedAt >= TEMPO_VIGENTE_DESDE }

    private fun velocidadDeEntrada(plan: AutomixPlan?): Float {
        if (plan == null || plan.nivel != NivelTransicion.AL_BEAT) return 1f
        // 2.1.x · Prueba.21: tope del 5 % (antes 8 %).
        return plan.tempoRatio.takeIf { kotlin.math.abs(it - 1f) <= ReglaDeRadio.ESTIRAR_HASTA + 0.001f } ?: 1f
    }

    /** 2.1.0 · Mixed Editor: el usuario cambio el estilo o el largo; la proxima transicion se vuelve a planear. */
    fun replanificarMezcla() {
        if (!isCrossfading.value) scheduleCrossfade()
    }

    private fun startCrossfade(plan: AutomixPlan? = null) {
        if (isCrossfading.value) return
        // A mitad de un fundido al elegir, la que suena ya se va: mezclarla con la
        // siguiente de la cola dejaria el volumen a medias. La nueva re-arma el suyo.
        if (fundidoJob?.isActive == true) return

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val savedShuffleEnabled = runBlocking { dataStore.get(ShuffleModeKey, false) }

        val targetIndex = if (savedRepeatMode == REPEAT_MODE_ONE) {
            player.currentMediaItemIndex
        } else {
            player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET) return
        val targetMediaId = player.getMediaItemAt(targetIndex).mediaId

        activeAutomixPlan = plan

        val pb = prebuffered
        val secPlayer: ExoPlayer
        if (pb != null && pb.targetMediaId == targetMediaId) {
            // Already buffered ahead of time — adopt it instead of cold-starting a new one.
            secPlayer = pb.player
            activeAutomixPlan = pb.plan
            prebuffered = null
        } else {
            releasePrebuffered() // stale — buffered for a track that's no longer next.

            secPlayer = createExoPlayer()
            secPlayer.addListener(secondaryPlayerListener)

            val itemCount = player.mediaItemCount
            val items = mutableListOf<MediaItem>()
            for (i in 0 until itemCount) items.add(player.getMediaItemAt(i))
            secPlayer.setMediaItems(items)

            // Beat-aligned: start the incoming track on its first downbeat.
            secPlayer.seekTo(targetIndex, plan?.incomingStartMs ?: 0)
            if (plan != null) {
                val base = try { player.playbackParameters } catch (e: Exception) { PlaybackParameters.DEFAULT }
                secPlayer.playbackParameters = PlaybackParameters(base.speed * velocidadDeEntrada(plan), base.pitch)
            }
            secPlayer.volume = 0f
            secPlayer.repeatMode = savedRepeatMode
            secPlayer.shuffleModeEnabled = savedShuffleEnabled
            secPlayer.prepare()
        }

        secondaryPlayer = secPlayer
        val planActivo = activeAutomixPlan
        if (planActivo?.estilo == EstiloTransicion.CIERRE) {
            // La entrante espera en pausa, ya preparada en su primer instante audible.
            secPlayer.playWhenReady = false
            cerrarYArrancar(planActivo, savedShuffleEnabled)
            return
        }
        secPlayer.playWhenReady = true

        performCrossfadeSwap()
        reaplicarOrdenAleatorio(savedShuffleEnabled)
    }

    private fun reaplicarOrdenAleatorio(aleatorio: Boolean) {
        if (aleatorio) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
    }

    /**
     * Estilo CIERRE, en dos tiempos. Primero la saliente se cierra —filtro hasta
     * el suelo de cierre, ganancia a cero— con la entrante preparada y en pausa;
     * cuando el cierre va por [AutomixCierreEntradaKey], la entrante arranca por
     * su principio y sube limpia debajo hasta estar entera justo cuando la
     * saliente calla. El reproductor principal sigue siendo la saliente mientras
     * dura, asi que notificacion, pausa y barra cuentan la verdad; pausar la
     * saliente pausa tambien a la entrante. Al acabar, el relevo: se cambia de
     * reproductor sin tocar ganancias, porque ya estan donde deben. Si el usuario
     * cambia de pista o rebobina a mitad del cierre, se deshace y no hay relevo.
     */
    private fun cerrarYArrancar(plan: AutomixPlan, aleatorio: Boolean) {
        val saliente = player
        val entrante = secondaryPlayer ?: return
        isCrossfading.value = true
        android.util.Log.i("LifeMusicMixed", "transicion empieza mezcla=${mixedEditor.value}")
        anotarTransicion(saliente, entrante, conPlan = true)
        isAutomixing.value = true
        automixEstilo.value = EstiloTransicion.CIERRE
        registrarTransicion(alBeat = true, estilo = EstiloTransicion.CIERRE)
        automixDebugInfo.value = automixDebugInfo.value?.copy(status = "closing")

        crossfadeJob = scope.launch {
            val filtro = playerFilters[saliente]
            val duration = plan.overlapMs
            val steps = (duration / 15L).toInt().coerceIn(50, 800)
            val stepTime = duration / steps
            val startVolume = volumenNominal()
            val entradaEn = dataStore.get(AutomixCierreEntradaKey, AutomixCierreEntradaDefault).coerceIn(0f, 1f)
            var entranteEnMarcha = false
            var deshacer = false
            try {
                for (i in 0..steps) {
                    if (!isActive) break
                    if (!saliente.isPlaying) {
                        // Pausa: la entrante, si ya sonaba, se para con la saliente y
                        // vuelve con ella. Nadie sigue sonando detras de un «pausado».
                        if (entranteEnMarcha) entrante.playWhenReady = false
                        while (!saliente.isPlaying && isActive) delay(100)
                        if (entranteEnMarcha && isActive) entrante.playWhenReady = true
                    }
                    // Si el usuario adelanto y la saliente se acaba antes de que el
                    // cierre termine, se releva ya: mejor que dejar que el reproductor
                    // principal avance solo con la entrante todavia esperando.
                    val duracion = saliente.duration
                    if (duracion != C.TIME_UNSET && saliente.currentPosition >= duracion - 400) break
                    if (saliente.currentMediaItem?.mediaId != plan.currentId ||
                        saliente.currentPosition < plan.triggerTimeMs - 1500 ||
                        secondaryPlayer !== entrante
                    ) {
                        deshacer = true
                        break
                    }
                    val progress = i / steps.toFloat()
                    try {
                        saliente.volume = startVolume * ConduccionAutomix.gananciaDeCierre(progress)
                    } catch (e: Exception) { deshacer = true; break }
                    val cortes = ConduccionAutomix.cortes(EstiloTransicion.CIERRE, progress)
                    filtro?.setCutoffs(cortes.salienteLowPassHz, cortes.salienteHighPassHz)
                    if (progress >= entradaEn) {
                        if (!entranteEnMarcha) {
                            entrante.playWhenReady = true
                            entranteEnMarcha = true
                        }
                        try {
                            entrante.volume = startVolume * ConduccionAutomix.entradaDeCierre(progress, entradaEn)
                        } catch (e: Exception) { deshacer = true; break }
                    }
                    delay(stepTime)
                }
            } finally {
                if (deshacer || !isActive || secondaryPlayer !== entrante) {
                    try { saliente.volume = startVolume } catch (e: Exception) { }
                    filtro?.open()
                    soltarSecundario(entrante)
                    automixEstilo.value = null
                    isCrossfading.value = false
                    isAutomixing.value = false
                    activeAutomixPlan = null
                    automixDebugInfo.value = automixDebugInfo.value?.copy(status = "closing undone")
                    scheduleCrossfade()
                } else {
                    try { entrante.volume = startVolume } catch (e: Exception) { }
                    if (!entranteEnMarcha) entrante.playWhenReady = true
                    performCrossfadeSwap(relevo = true)
                    reaplicarOrdenAleatorio(aleatorio)
                }
            }
        }
    }

    private fun soltarSecundario(jugador: ExoPlayer) {
        playerFilters.remove(jugador)
        playerSilenceProcessors.remove(jugador)
        try {
            jugador.removeListener(secondaryPlayerListener)
            jugador.stop()
            jugador.clearMediaItems()
            jugador.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed to release secondary player after undone close")
        }
        if (secondaryPlayer === jugador) secondaryPlayer = null
    }

    /**
     * [relevo]: segundo tiempo de un cierre. La saliente ya callo, la entrante ya
     * suena a su volumen y la transicion quedo registrada; aqui solo se cambia de
     * reproductor y se limpia tras [RELEVO_MS], sin tocar ganancias ni filtros.
     */
    private fun performCrossfadeSwap(relevo: Boolean = false) {
        isCrossfading.value = true
        android.util.Log.i("LifeMusicMixed", "transicion empieza mezcla=${mixedEditor.value}")
        if (!relevo) secondaryPlayer?.let { anotarTransicion(player, it, conPlan = activeAutomixPlan != null) }
        isAutomixing.value = activeAutomixPlan != null
        if (!relevo) {
            automixEstilo.value = activeAutomixPlan?.estilo ?: EstiloTransicion.PLANO
            registrarTransicion(alBeat = activeAutomixPlan != null, estilo = activeAutomixPlan?.estilo)
        }
        if (activeAutomixPlan != null) {
            automixDebugInfo.value = automixDebugInfo.value?.copy(status = "automixing now")
        }
        val nextPlayer = secondaryPlayer ?: return
        val currentPlayer = player

        fadingPlayer = currentPlayer
        player = nextPlayer
        _playerFlow.value = player
        secondaryPlayer = null

        // The outgoing player keeps its full playlist and keeps advancing in real time
        // while it fades out. If it reaches its own natural end before cleanupCrossfade
        // stops it (trigger-time math off, or the fade loop lagging behind due to a
        // scheduling hiccup), it would auto-advance on its own — playing the next track
        // a second time, or wrapping to track 1 on repeat-all. Truncate its playlist so
        // it has nowhere to advance to; worst case it just stops.
        try {
            val idx = currentPlayer.currentMediaItemIndex
            if (idx != C.INDEX_UNSET && idx + 1 < currentPlayer.mediaItemCount) {
                currentPlayer.removeMediaItems(idx + 1, currentPlayer.mediaItemCount)
            }
            currentPlayer.repeatMode = REPEAT_MODE_OFF
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed to truncate fading player's playlist")
        }

        fadingPlayer?.removeListener(this)
        fadingPlayer?.removeListener(sleepTimer)

        
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isCrossfading.value && fadingPlayer != null) {
                    try {
                        if (isPlaying) {
                            fadingPlayer?.play()
                        } else {
                            fadingPlayer?.pause()
                        }
                    } catch (e: Exception) {
                        Timber.tag(TAG).e(e, "Error syncing fadingPlayer play state")
                    }
                } else {
                    player.removeListener(this)
                }
            }
        })

        nextPlayer.removeListener(secondaryPlayerListener)
        nextPlayer.addListener(this)
        nextPlayer.addListener(sleepTimer)

        sleepTimer.player = player

        try {
            (mediaSession as MediaSession).player = player
        } catch (e: Exception) {
            timber.log.Timber.e(e, "Failed to swap player in MediaSession")
        }

        // The crossfade swap moves playback to a brand-new ExoPlayer with its own
        // audio session id, but this player's listener was attached after the
        // seek/prepare already happened, so no EVENT_MEDIA_ITEM_TRANSITION fires for
        // it. Without this, the LoudnessEnhancer and system-EQ session stay bound to
        // the outgoing (soon-to-be-released) session, so the incoming track plays
        // without normalization/EQ.
        currentMediaMetadata.value = player.currentMetadata
        val oldSessionId = fadingPlayer?.audioSessionId
        // Keep the current enhancer (still bound to the outgoing session) alive and attached
        // through the fade instead of releasing it, so the outgoing track stays normalized
        // while it fades out. A fresh enhancer for the incoming session is created below.
        // cleanupCrossfade releases this once the fade is done.
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed releasing stale fading enhancer")
        }
        fadingLoudnessEnhancer = loudnessEnhancer
        loudnessEnhancer = null
        if (isAudioEffectSessionOpened) {
            if (oldSessionId != null && oldSessionId != C.AUDIO_SESSION_ID_UNSET && oldSessionId > 0) {
                sendBroadcast(
                    Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, oldSessionId)
                        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    },
                )
            }
            isAudioEffectSessionOpened = false
            openAudioEffectSession()
        } else {
            setupLoudnessEnhancer()
        }

        crossfadeJob = scope.launch {
            val djPlan = activeAutomixPlan
            val duration = if (relevo) RELEVO_MS else djPlan?.overlapMs ?: crossfadeDuration.toLong()
            // Fine-grained ramp: aim for ~15ms per volume step so each gain increment is
            // below the threshold of audibility. Coarse steps (the old 100ms) make the fade
            // a stepped "zipper"/click; at 15ms the ramp sounds continuous. Volume writes are
            // near-free, so the extra steps cost nothing meaningful.
            val steps = (duration / 15L).toInt().coerceIn(50, 800)
            val stepTime = duration / steps
            // En un relevo la saliente ya esta a cero —se la bajo el cierre—, asi
            // que su volumen no sirve de referencia: el objetivo es el nominal.
            val startVolume = if (relevo) volumenNominal()
            else try { fadingPlayer?.volume ?: 1f } catch (e: Exception) { 1f }

            // Filtros de transicion por plato: los cortes los decide el estilo del plan
            val filtroSaliente = fadingPlayer?.let { playerFilters[it] }
            val filtroEntrante = playerFilters[player]
            val estilo = if (relevo) EstiloTransicion.PLANO else djPlan?.estilo ?: EstiloTransicion.PLANO

            // Equal-power curve: sin/cos gains keep combined signal energy ~constant
            // through the blend, so linearly summing two tracks doesn't dip in
            // perceived loudness at the midpoint the way linear/smoothstep gain does.
            fun equalPowerIn(edge0: Float, edge1: Float, x: Float): Float {
                val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
                return kotlin.math.sin(t * (Math.PI / 2.0).toFloat())
            }
            fun equalPowerOut(edge0: Float, edge1: Float, x: Float): Float {
                val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
                return kotlin.math.cos(t * (Math.PI / 2.0).toFloat())
            }

            // 2.1.0 · Tempo: la entrante arranco estirada al tempo de la saliente; en la rampa las dos van juntas al
            // tempo de la entrante (velSaliente * bpmSaliente = velEntrante * bpmEntrante siempre) y la fase se corrige
            // con toques minimos de velocidad. Asi se oia el AutoMix de Apple con Bad Bunny y Tego (09-11).
            val baseVel = try { fadingPlayer?.playbackParameters?.speed ?: 1f } catch (e: Exception) { 1f }
            val basePitch = try { fadingPlayer?.playbackParameters?.pitch ?: 1f } catch (e: Exception) { 1f }
            val razon = if (relevo) 1f else velocidadDeEntrada(djPlan)
            val alGolpe = !relevo && djPlan != null && djPlan.nivel == NivelTransicion.AL_BEAT &&
                djPlan.inBpm > 0f && (estilo == EstiloTransicion.BLEND || estilo == EstiloTransicion.FILTRO || estilo == EstiloTransicion.PLANO)
            val golpeEntranteMs = djPlan?.let { p -> if (p.inBpm > 0f) 60_000f / p.inBpm else 60_000f / p.outBpm.coerceAtLeast(1f) } ?: 500f
            var correccion = 0f
            var ultimaVelA = -1f
            var ultimaVelB = -1f
            var peorDesfaseMs = 0f
            var ultimoRegistro = 0L
            var ultimoLog = 0L
            // Eco: la saliente suena un golpe mas y luego queda solo su eco.
            val corteEco = if (estilo == EstiloTransicion.ECO) (golpeEntranteMs / duration).coerceIn(0.05f, 0.5f) else 0f
            var ecoCortado = false
            if (estilo == EstiloTransicion.ECO) {
                filtroSaliente?.setEco(
                    retardoMs = golpeEntranteMs * ConduccionAutomix.ECO_RETARDO_GOLPES,
                    realimentacion = ConduccionAutomix.ECO_REALIMENTACION,
                    envio = 1f, seco = 1f, mojado = ConduccionAutomix.ECO_MOJADO,
                )
            }
            // Subida: el riser termina justo cuando la entrante ya esta entera (al 60 % del fundido).
            val riser = if (estilo == EstiloTransicion.FILTRO && !relevo && djPlan?.conRiser == true) {
                val largo = minOf((8 * golpeEntranteMs).toLong(), (duration * 0.55f).toLong()).coerceAtLeast(1_500L)
                runCatching { Riser(largo, 0.32f * startVolume) }.getOrNull()?.let { it to (0.6f - largo.toFloat() / duration).coerceAtLeast(0f) }
            } else {
                null
            }
            var riserSonando = false
            if (!relevo) {
                android.util.Log.i(
                    "LifeMusicMezcla",
                    "empieza ${estilo.name.lowercase()} ${djPlan?.compases ?: 0} compases, $duration ms, " +
                        "saliente ${djPlan?.outBpm} BPM, entrante ${djPlan?.inBpm} BPM, estirar x$razon, al golpe=$alGolpe",
                )
            }

            try {
                for (i in 0..steps) {
                    if (!isActive) break

                    if (!player.isPlaying && riserSonando) riser?.first?.pausar()
                    while (!player.isPlaying && isActive) {
                        delay(100)
                    }
                    if (riserSonando) riser?.first?.sonar()

                    val progress = i / steps.toFloat()

                    // Tempo y fase, cada ~180 ms.
                    if (razon != 1f || alGolpe) {
                        val ahora = android.os.SystemClock.elapsedRealtime()
                        if (i == 0 || ahora - ultimoRegistro >= 180L || i == steps) {
                            val rampa = ConduccionAutomix.rampaDeTempo(progress)
                            val velB = razon + (1f - razon) * rampa
                            val velA = velB / razon
                            var desfaseMs = 0f
                            if (alGolpe && djPlan != null && i > 0) {
                                val periodoA = 60_000.0 / djPlan.outBpm
                                // La rejilla de la entrante se lee con el tempo normalizado (por si se detecto al doble o la mitad).
                                val periodoB = 60_000.0 / (djPlan.outBpm / djPlan.tempoRatio.coerceAtLeast(0.1f))
                                val fA = ((fadingPlayer?.currentPosition ?: 0L) - djPlan.outFirstBeatMs) / periodoA
                                val fB = (player.currentPosition - djPlan.inFirstBeatMs) / periodoB
                                var d = ((fA - kotlin.math.floor(fA)) - (fB - kotlin.math.floor(fB))).toFloat()
                                if (d > 0.5f) d -= 1f
                                if (d < -0.5f) d += 1f
                                desfaseMs = d * golpeEntranteMs
                                if (progress < 0.85f) correccion = 0.5f * correccion + 0.5f * ConduccionAutomix.correccionDeFase(d)
                                if (kotlin.math.abs(desfaseMs) > kotlin.math.abs(peorDesfaseMs) && progress in 0.1f..0.7f) peorDesfaseMs = desfaseMs
                            }
                            val vB = baseVel * velB * (1f + correccion)
                            val vA = baseVel * velA
                            try {
                                if (kotlin.math.abs(vB - ultimaVelB) > 0.0015f) {
                                    player.playbackParameters = PlaybackParameters(vB, basePitch)
                                    ultimaVelB = vB
                                }
                                if (kotlin.math.abs(vA - ultimaVelA) > 0.0015f) {
                                    fadingPlayer?.playbackParameters = PlaybackParameters(vA, basePitch)
                                    ultimaVelA = vA
                                }
                            } catch (e: Exception) { }
                            if (ahora - ultimoLog >= 1_000L || i == 0) {
                                ultimoLog = ahora
                                android.util.Log.i(
                                    "LifeMusicMezcla",
                                    "p=${"%.2f".format(progress)} velSale=${"%.3f".format(vA)} velEntra=${"%.3f".format(vB)} " +
                                        "desfase=${desfaseMs.roundToInt()} ms correccion=${"%.1f".format(correccion * 100)}%",
                                )
                            }
                            ultimoRegistro = ahora
                        }
                    }

                    // Subida: el riser.
                    if (riser != null && !riserSonando && progress >= riser.second) {
                        riser.first.sonar()
                        riserSonando = true
                    }
                    // Fade-out then fade-in with a gentle dip: the outgoing track drops away
                    // over the first ~60% of the blend, the incoming rises over the last ~60%,
                    // so they overlap only through the middle where both sit well below full.
                    // Old track leaves, new one arrives — no sudden level match, no boost.
                    // Both curves are cosine/sine eased, so the ramp stays click-free.
                    // En un relevo las ganancias ya estan donde deben: saliente muda,
                    // entrante entera. No se tocan.
                    val fadeOut = when {
                        relevo -> 0f
                        estilo == EstiloTransicion.CORTE -> ConduccionAutomix.corteSaliente(progress)
                        // En el eco la saliente no se baja de volumen: el procesador apaga la pista y deja el eco.
                        estilo == EstiloTransicion.ECO -> 1f
                        else -> equalPowerOut(0f, 0.6f, progress)
                    }
                    val fadeIn = when {
                        relevo -> 1f
                        estilo == EstiloTransicion.CORTE -> ConduccionAutomix.corteEntrante(progress)
                        estilo == EstiloTransicion.ECO -> equalPowerIn(0f, corteEco, progress)
                        else -> equalPowerIn(0.4f, 1f, progress)
                    }
                    if (estilo == EstiloTransicion.ECO && !ecoCortado && progress >= corteEco) {
                        // El golpe: la pista se calla y deja de alimentar el eco; las repeticiones siguen solas.
                        filtroSaliente?.setEco(
                            retardoMs = golpeEntranteMs * ConduccionAutomix.ECO_RETARDO_GOLPES,
                            realimentacion = ConduccionAutomix.ECO_REALIMENTACION,
                            envio = 0f, seco = 0f, mojado = ConduccionAutomix.ECO_MOJADO,
                        )
                        ecoCortado = true
                    }

                    try {
                        player.volume = startVolume * fadeIn
                        fadingPlayer?.volume = startVolume * fadeOut
                    } catch (e: Exception) { break }

                    // Los cortes los decide el estilo, no el plan a mano: BLEND cambia
                    // los graves de mano en un beat; FILTRO cierra la saliente y abre la
                    // entrante; PLANO deja los filtros abiertos. Mismo progreso que las
                    // ganancias, asi que una pausa aparca el filtro donde aparca el fundido.
                    val cortes = ConduccionAutomix.cortes(estilo, progress)
                    filtroSaliente?.setCutoffs(cortes.salienteLowPassHz, cortes.salienteHighPassHz)
                    filtroEntrante?.setCutoffs(cortes.entranteLowPassHz, cortes.entranteHighPassHz)

                    delay(stepTime)
                }
            } finally {
                try {
                    fadingPlayer?.volume = 0f
                    player.volume = startVolume
                } catch (e: Exception) {
                    Timber.tag(TAG).d(e, "Crossfade volume reset skipped, player likely released")
                }
                // 2.1.0 · La entrante queda a su velocidad de siempre (la del usuario), sin el estiramiento ni la correccion.
                if (razon != 1f || alGolpe) {
                    try { player.playbackParameters = PlaybackParameters(baseVel, basePitch) } catch (e: Exception) { }
                    if (!relevo) {
                        android.util.Log.i("LifeMusicMezcla", "termina: peor desfase ${peorDesfaseMs.roundToInt()} ms")
                    }
                }
                riser?.first?.soltar()
                filtroSaliente?.apagarEco()
                filtroSaliente?.open()
                filtroEntrante?.open()
                automixEstilo.value = null
                cleanupCrossfade()
                activeAutomixPlan = null
                if (mezclaCortadaPorSalto) {
                    mezclaCortadaPorSalto = false
                    prepareAutomixForCurrentPair()
                    scheduleCrossfade()
                }
            }
        }
    }

    private fun cleanupCrossfade() {
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Failed releasing fading enhancer")
        } finally {
            fadingLoudnessEnhancer = null
        }
        fadingPlayer?.let { playerFilters.remove(it) }
        fadingPlayer?.stop()
        fadingPlayer?.clearMediaItems()
        fadingPlayer?.release()
        fadingPlayer = null
        isCrossfading.value = false
        isAutomixing.value = false
        // Red de seguridad: ninguna transicion puede dejar al reproductor principal
        // mudo. Si no esta silenciado y quedo a cero, vuelve al volumen del usuario.
        // El flujo de volumen solo reaplica cuando cambia, asi que un cero olvidado
        // aqui seria un silencio hasta reiniciar la app.
        try {
            if (!isMuted.value && player.volume <= 0f) player.volume = playerVolume.value
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "Volume safety net skipped")
        }
        // 2.0 · Nova: la mezcla termino. Si nadie salto en medio, fue un cambio natural.
        nova?.sonando(player.currentMetadata)
        if (android.os.SystemClock.elapsedRealtime() - saltoDeLaPersonaMs > 2_000) nova?.cambioNatural()
        sleepTimer.notifySongTransition()
    }

    /** Volumen que el usuario espera oir: el suyo, o cero si silencio. */
    private fun volumenNominal(): Float = if (isMuted.value) 0f else playerVolume.value

    companion object {
        /** 15-12 · Páginas seguidas de una radio que se piden si lo apartado o lo repetido las deja vacías. */
        private const val PAGINAS_SIN_NADA = 3

        /** 15-12 · Hasta aquí una canción apenas empezó. */
        private const val RECIEN_PUESTA_MS = 3_000L

        const val ROOT = "root"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"
        const val YOUTUBE_PLAYLIST = "youtube_playlist"
        const val SEARCH = "search"
        const val SHUFFLE_ACTION = "__shuffle__"

        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 512 * 1024L

        /** Sonido que se precarga de la cancion siguiente: ~25 s con Wi-Fi, ~12 s con datos. */
        const val PRECARGA_SONIDO_WIFI = CHUNK_LENGTH
        const val PRECARGA_SONIDO_DATOS = CHUNK_LENGTH / 2

        /** Cuanto espera la precarga a que suene la cancion actual antes de seguir sin el sonido. */
        const val ESPERA_PARA_PRECARGAR_MS = 30_000L
        const val PERSISTENT_QUEUE_FILE = "persistent_queue.data"
        const val PERSISTENT_AUTOMIX_FILE = "persistent_automix.data"
        const val TRANSICIONES_FILE = "automix_transiciones.txt"
        const val MAX_TRANSICIONES = 50
        /** How far ahead of the crossfade trigger to start buffering the incoming track. */
        const val PREBUFFER_LEAD_MS = 3000L

        /** 2.1.0 · «Corte en el golpe»: lo que dura el cambio, unos milisegundos para que no truene. */
        const val CORTE_MS = 260L

        /**
         * 2.1.0 · Desde cuando vale un analisis de tempo: el detector se arreglo el 09-11-2026 (el dembow se leia a
         * 4/3 del tempo). Lo analizado antes se vuelve a analizar una vez.
         */
        const val TEMPO_VIGENTE_DESDE = 1_794_281_000_000L
        /** Gracia del relevo tras un cierre antes de soltar la saliente, ya muda. */
        const val RELEVO_MS = 250L
        const val PERSISTENT_PLAYER_STATE_FILE = "persistent_player_state.data"
        const val MAX_CONSECUTIVE_ERR = 5
        const val MAX_RETRY_COUNT = 10
        
        private const val MAX_GAIN_MB = 300 
        private const val MIN_GAIN_MB = -1500 

        private const val TAG = "MusicService"

        @Volatile
        var isRunning = false
            private set

        /** 14-12 · El servicio que está andando, sujeto con una referencia débil para no retenerlo. */
        @Volatile
        private var instancia: java.lang.ref.WeakReference<MusicService>? = null

        /**
         * 14-12 · Parche de Echo eb06f492: ¿un botón de música puede poner algo? Solo si el servicio anda y tiene cola.
         * Si no, Media3 arrancaría el servicio en primer plano esperando una reanudación que nunca llega (ANR).
         * Se llama en el hilo principal: el reproductor vive ahí.
         */
        fun puedeAtenderBotonDeMusica(): Boolean {
            if (!isRunning) return false
            val servicio = instancia?.get() ?: return false
            return runCatching { servicio.player.mediaItemCount > 0 }.getOrDefault(false)
        }

        /** 14-12 · La marca de calidad que se le pone a los bytes guardados de una canción de YouTube. */
        private const val CLAVE_CALIDAD_DEL_CACHE = "life-calidad"

        /**
         * 14-12 · Parche de Echo d4b1f6c4: los bytes guardados sobran si se guardaron en otra calidad. Los de antes de
         * esta marca (sin marca) se quedan: no se sabe su calidad.
         */
        internal fun cacheDeOtraCalidad(guardada: String?, quiere: String): Boolean =
            guardada != null && guardada != quiere
    }

    /**
     * 14-12 · Parche de Echo d4b1f6c4, a nuestra manera (aquí no existe su `claimPlayerCache`). Bota los bytes de otra
     * calidad y marca los nuevos. Los bytes viejos sin marca no reciben la de ahora, porque no se sabe en qué calidad
     * se bajaron; los que se bajen después de vaciar sí la llevan.
     */
    private fun marcarCalidadDelCache(mediaId: String, calidad: String) {
        runCatching {
            val guardada = playerCache.getContentMetadata(mediaId).get(CLAVE_CALIDAD_DEL_CACHE, null as String?)
            if (cacheDeOtraCalidad(guardada, calidad) && playerCache.getCachedSpans(mediaId).isNotEmpty()) {
                Timber.tag(TAG).i("Se bota el cache $guardada de $mediaId: la calidad ahora es $calidad")
                playerCache.removeResource(mediaId)
            }
            if (guardada != calidad && (guardada != null || playerCache.getCachedSpans(mediaId).isEmpty())) {
                playerCache.applyContentMetadataMutations(
                    mediaId,
                    androidx.media3.datasource.cache.ContentMetadataMutations().set(CLAVE_CALIDAD_DEL_CACHE, calidad),
                )
            }
        }.onFailure { Timber.tag(TAG).w(it, "No se pudo marcar la calidad del cache de $mediaId") }
    }

    private var preloadJob: kotlinx.coroutines.Job? = null

    private fun preloadUpcomingItems() {
        val preloadEnabled = cachedPreloadEnabled
        if (!preloadEnabled) return

        val preloadLimit = cachedPreloadLimit
        val preloadLyrics = cachedPreloadLyrics

        if (proximasIds(preloadLimit).isEmpty()) return

        preloadJob?.cancel()
        preloadJob = scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            // 2.2.0: primero que suene la que toca. Con red lenta, precargar la siguiente al
            // mismo tiempo le quitaba ancho de banda a la que se acababa de tocar. Y las
            // siguientes se miran despues de esperar: al tocar una lista, la cola se arma en
            // dos pasos y al principio la «siguiente» era la misma que iba a sonar.
            val sonando = esperarQueSuene()
            val upcomingMediaIds = withContext(Dispatchers.Main) { proximasIds(preloadLimit) }
            for (mediaId in upcomingMediaIds) {
                if (mediaId == sonando) continue

                val isFullyDownloaded = downloadCache.getCachedSpans(mediaId).isNotEmpty()
                if (!mediaId.isLocalMediaId() && !songUrlCache.containsKey("${mediaId}_${audioQuality.name}") && !isFullyDownloaded) {
                    Timber.tag(TAG).d("Preloading stream for $mediaId")
                    kotlin.runCatching {
                        val dbSong = database.song(mediaId).firstOrNull()
                        val knownArtist = dbSong?.artists?.joinToString(separator = ", ") { artist -> artist.name }?.replace(" - Topic", "")
                        
                        val playbackData = com.cglabs.lifemusic.utils.YTPlayerUtils.playerResponseForPlayback(
                            videoId = mediaId,
                            audioQuality = audioQuality,
                            connectivityManager = connectivityManager
                        )

                        playbackData.getOrNull()?.streamUrl?.let { streamUrl ->
                            songUrlCache["${mediaId}_${audioQuality.name}"] = Pair(streamUrl, System.currentTimeMillis() + 1000 * 60 * 60)
                            Timber.tag(TAG).d("Preloaded stream for $mediaId")
                            // El sonido solo si la musica esta andando: en pausa no hace falta gastar datos.
                            if (sonando != null) precargarInicio(mediaId, streamUrl)
                        }
                    }
                }

                if (preloadLyrics) {
                    val dbLyrics = database.lyrics(mediaId).firstOrNull()
                    if (dbLyrics == null) {
                        Timber.tag(TAG).d("Preloading lyrics for $mediaId")
                        val dbSong = database.song(mediaId).firstOrNull()
                        if (dbSong != null) {
                            kotlin.runCatching {
                                val metadata = com.cglabs.lifemusic.models.MediaMetadata(
                                    id = dbSong.song.id,
                                    title = dbSong.song.title,
                                    artists = dbSong.artists.map { artist -> com.cglabs.lifemusic.models.MediaMetadata.Artist(artist.id, artist.name) },
                                    duration = dbSong.song.duration,
                                    thumbnailUrl = dbSong.thumbnailUrl
                                )
                                val lyricsResult = lyricsHelper.getLyrics(metadata)
                                database.query {
                                    upsert(com.cglabs.lifemusic.db.entities.LyricsEntity(id = mediaId, lyrics = lyricsResult.lyrics ?: ""))
                                }
                                Timber.tag(TAG).d("Preloaded lyrics for $mediaId")
                            }
                        }
                    }
                }
            }
        }
    }

    /** Los ids de las [limite] canciones que siguen a la actual en la cola (hilo principal). */
    private fun proximasIds(limite: Int): List<String> {
        val actual = player.currentMediaItemIndex
        if (actual == androidx.media3.common.C.INDEX_UNSET) return emptyList()
        val cuantas = kotlin.math.min(limite, player.mediaItemCount - actual - 1)
        return (1..cuantas).map { player.getMediaItemAt(actual + it).mediaId }
    }

    /**
     * Espera (hasta [ESPERA_PARA_PRECARGAR_MS]) a que la cancion actual este sonando y
     * devuelve su id; null si no llego a sonar (en pausa, o la red no da).
     */
    private suspend fun esperarQueSuene(): String? =
        kotlinx.coroutines.withTimeoutOrNull(ESPERA_PARA_PRECARGAR_MS) {
            var id: String? = null
            while (id == null) {
                id = withContext(Dispatchers.Main) {
                    if (player.isPlaying) player.currentMediaItem?.mediaId else null
                }
                if (id == null) delay(500)
            }
            id
        }

    private fun checkAndSubmitListenBrainzFinished() {
        listenBrainzCurrentMediaId?.let { mediaId ->
            val startTs = listenBrainzCurrentStartTs
            if (startTs > 0) {
                scope.launch {
                    val mediaMetadata = player.mediaItems.find { it.mediaId == mediaId }?.metadata
                    val dbSong = if (mediaMetadata == null) database.song(mediaId).firstOrNull() else null
                    
                    val title = mediaMetadata?.title ?: dbSong?.song?.title ?: return@launch
                    val artistNames = mediaMetadata?.artists?.joinToString(" & ") { it.name } 
                        ?: dbSong?.artists?.joinToString(" & ") { it.name } ?: ""
                    val releaseName = mediaMetadata?.album?.title ?: dbSong?.album?.title ?: ""
                    val durationMs = mediaMetadata?.duration?.takeIf { it != -1 }?.times(1000L) 
                        ?: dbSong?.song?.duration?.takeIf { it != -1 }?.times(1000L) ?: 0L

                    updateListenBrainz(title, artistNames, releaseName, durationMs, isFinished = true, startMs = startTs, endMs = System.currentTimeMillis())
                }
            }
        }
        listenBrainzCurrentStartTs = 0L
        listenBrainzCurrentMediaId = null
    }

    private fun checkAndSubmitListenBrainzPlayingNow(mediaId: String) {
        scope.launch {
            val mediaMetadata = player.mediaItems.find { it.mediaId == mediaId }?.metadata
            val dbSong = if (mediaMetadata == null) database.song(mediaId).firstOrNull() else null
            
            val title = mediaMetadata?.title ?: dbSong?.song?.title ?: return@launch
            val artistNames = mediaMetadata?.artists?.joinToString(" & ") { it.name } 
                ?: dbSong?.artists?.joinToString(" & ") { it.name } ?: ""
            val releaseName = mediaMetadata?.album?.title ?: dbSong?.album?.title ?: ""
            val durationMs = mediaMetadata?.duration?.takeIf { it != -1 }?.times(1000L) 
                ?: dbSong?.song?.duration?.takeIf { it != -1 }?.times(1000L) ?: 0L

            updateListenBrainz(title, artistNames, releaseName, durationMs, isFinished = false)
        }
    }
}
