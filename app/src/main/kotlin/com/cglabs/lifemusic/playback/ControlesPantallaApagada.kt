package com.cglabs.lifemusic.playback

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.view.KeyEvent
import androidx.core.content.IntentCompat
import androidx.media3.common.Player
import timber.log.Timber

/**
 * 2.3.0 · Con la pantalla apagada, mantener volumen + pasa a la siguiente y
 * volumen − a la anterior. Un toque corto sigue siendo volumen.
 *
 * Adaptado de Echo `ScreenOffVolumeKeyController` (commit `a35b079e`).
 * Aquí nace apagado: mientras está prendido, Android deja de entregar la tecla
 * de silencio. Tampoco toma el mando si hay Bluetooth, carro o un teclado con
 * tecla de silencio, porque esa sesión se queda con los botones de afuera.
 */
internal class ControlesPantallaApagada(
    context: Context,
    private val audioManager: AudioManager,
    private val estaSonando: () -> Boolean,
    private val alSeguir: () -> Unit,
    private val alPausar: () -> Unit,
    private val alSiguiente: () -> Unit,
    private val alAnterior: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val powerManager = requireNotNull(appContext.getSystemService(PowerManager::class.java))
    private val handler = Handler(Looper.getMainLooper())
    private val inputManager = appContext.getSystemService(InputManager::class.java)
    private val uiModeManager = appContext.getSystemService(android.app.UiModeManager::class.java)

    private var enabled = false
    private var userEnabled = false
    private var pressedDirection = 0
    private var longPressTriggered = false
    private var longPressRunnable: Runnable? = null
    private var stalePressRunnable: Runnable? = null
    private var lastPlayWhenReady = false
    private var lastPlaybackState = Player.STATE_IDLE

    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = reevaluate()
        override fun onInputDeviceRemoved(deviceId: Int) = reevaluate()
        override fun onInputDeviceChanged(deviceId: Int) = reevaluate()
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = reevaluate()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = reevaluate()
    }

    init {
        inputManager?.registerInputDeviceListener(inputDeviceListener, handler)
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, handler)
    }

    private val volumeProvider = object : VolumeProvider(VOLUME_CONTROL_RELATIVE, 100, 50) {
        override fun onAdjustVolume(direction: Int) =
            handleVolumeAdjustment(direction, isFromHardwareVolumeKey())
    }

    private val mediaSession = MediaSession(appContext, "LifeMusicPantallaApagada").apply {
        setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
        setCallback(object : MediaSession.Callback() {
            override fun onPlay() = alSeguir()
            override fun onPause() = alPausar()
            override fun onSkipToNext() = alSiguiente()
            override fun onSkipToPrevious() = alAnterior()
            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                val key = IntentCompat.getParcelableExtra(mediaButtonIntent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    ?: return super.onMediaButtonEvent(mediaButtonIntent)
                if (key.action != KeyEvent.ACTION_DOWN || key.repeatCount != 0) {
                    return key.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || key.keyCode == KeyEvent.KEYCODE_HEADSETHOOK
                }
                when (key.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY -> alSeguir()
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> alPausar()
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
                        if (estaSonando()) alPausar() else alSeguir()
                    }
                    KeyEvent.KEYCODE_MEDIA_NEXT -> alSiguiente()
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> alAnterior()
                    else -> return super.onMediaButtonEvent(mediaButtonIntent)
                }
                return true
            }
        }, handler)
    }

    fun setUserEnabled(value: Boolean) {
        if (userEnabled == value) return
        userEnabled = value
        reevaluate()
    }

    fun update(playWhenReady: Boolean, playbackState: Int) {
        lastPlayWhenReady = playWhenReady
        lastPlaybackState = playbackState
        val playbackActive = playWhenReady &&
            (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_READY)
        if (!playWhenReady) cancelPendingPress()
        val shouldIntercept = debeTomarVolumenConPantallaApagada(
            suena = playbackActive,
            pantallaPrendida = powerManager.isInteractive,
            personaLoPrendio = userEnabled,
            hayTeclaDeSilencioExterna = hayTeclaDeSilencioExterna(),
            hayBluetoothOCarro = hayBluetoothOCarro(),
        )
        if (shouldIntercept) {
            val estado = if (playbackState == Player.STATE_BUFFERING) {
                PlaybackState.STATE_BUFFERING
            } else {
                PlaybackState.STATE_PLAYING
            }
            if (!enabled) {
                enabled = true
                mediaSession.setPlaybackToRemote(volumeProvider)
                mediaSession.setPlaybackState(estadoDeReproduccion(estado))
                mediaSession.isActive = true
                Timber.tag(TAG).d("Volumen con pantalla apagada: prendido")
            } else {
                mediaSession.setPlaybackState(estadoDeReproduccion(estado))
            }
        } else if (enabled) {
            enabled = false
            cancelPendingPress()
            mediaSession.setPlaybackState(estadoDeReproduccion(PlaybackState.STATE_NONE))
            mediaSession.isActive = false
            mediaSession.setPlaybackToLocal(
                AudioAttributes.Builder().setLegacyStreamType(AudioManager.STREAM_MUSIC).build()
            )
            Timber.tag(TAG).d("Volumen con pantalla apagada: apagado")
        }
    }

    private fun estadoDeReproduccion(estado: Int): PlaybackState =
        PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS
            )
            .setState(estado, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
            .build()

    fun release() {
        runCatching { inputManager?.unregisterInputDeviceListener(inputDeviceListener) }
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
        enabled = false
        cancelPendingPress()
        handler.removeCallbacksAndMessages(null)
        runCatching {
            mediaSession.isActive = false
            mediaSession.release()
        }
    }

    private fun reevaluate() = update(lastPlayWhenReady, lastPlaybackState)

    private fun hayTeclaDeSilencioExterna(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val manager = inputManager ?: return false
        return runCatching {
            manager.inputDeviceIds.any { id ->
                val device = manager.getInputDevice(id) ?: return@any false
                device.isExternal && device.hasKeys(KeyEvent.KEYCODE_VOLUME_MUTE).firstOrNull() == true
            }
        }.getOrDefault(false)
    }

    private fun hayBluetoothOCarro(): Boolean {
        if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_CAR) return true
        return runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device ->
                device.isSink && esSalidaBluetooth(device.type)
            }
        }.getOrDefault(false)
    }

    private fun isFromHardwareVolumeKey(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return true
        return runCatching { mediaSession.currentControllerInfo.uid == Process.SYSTEM_UID }.getOrDefault(true)
    }

    private fun handleVolumeAdjustment(direction: Int, fromHardwareKey: Boolean) {
        if (!enabled) return
        if (direction == 0) {
            finishPress()
            return
        }
        if (direction != AudioManager.ADJUST_RAISE && direction != AudioManager.ADJUST_LOWER) return
        if (!fromHardwareKey) {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            return
        }
        if (pressedDirection != 0) {
            if (direction == pressedDirection) scheduleStalePressReset()
            return
        }
        pressedDirection = direction
        longPressTriggered = false
        val runnable = Runnable {
            if (enabled && pressedDirection == direction && !longPressTriggered) {
                longPressTriggered = true
                if (direction == AudioManager.ADJUST_RAISE) {
                    Timber.tag(TAG).d("Mantener volumen arriba: siguiente")
                    alSiguiente()
                } else {
                    Timber.tag(TAG).d("Mantener volumen abajo: anterior")
                    alAnterior()
                }
            }
        }
        longPressRunnable = runnable
        handler.postDelayed(runnable, LONG_PRESS_TIMEOUT_MS)
        scheduleStalePressReset()
    }

    private fun scheduleStalePressReset() {
        stalePressRunnable?.let(handler::removeCallbacks)
        val runnable = Runnable {
            stalePressRunnable = null
            if (pressedDirection != 0) cancelPendingPress()
        }
        stalePressRunnable = runnable
        handler.postDelayed(runnable, STALE_PRESS_TIMEOUT_MS)
    }

    private fun finishPress() {
        if (pressedDirection == 0) return
        longPressRunnable?.let(handler::removeCallbacks)
        longPressRunnable = null
        stalePressRunnable?.let(handler::removeCallbacks)
        stalePressRunnable = null
        if (!longPressTriggered) {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, pressedDirection, AudioManager.FLAG_SHOW_UI)
        }
        pressedDirection = 0
        longPressTriggered = false
    }

    private fun cancelPendingPress() {
        longPressRunnable?.let(handler::removeCallbacks)
        longPressRunnable = null
        stalePressRunnable?.let(handler::removeCallbacks)
        stalePressRunnable = null
        pressedDirection = 0
        longPressTriggered = false
    }

    companion object {
        private const val TAG = "PantallaApagada"
        private const val LONG_PRESS_TIMEOUT_MS = 500L
        private const val STALE_PRESS_TIMEOUT_MS = 5_000L
    }
}

internal fun esSalidaBluetooth(type: Int, sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
    if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true
    if (sdkInt >= Build.VERSION_CODES.P && type == AudioDeviceInfo.TYPE_HEARING_AID) return true
    if (sdkInt >= Build.VERSION_CODES.S &&
        (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
    ) return true
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU && type == AudioDeviceInfo.TYPE_BLE_BROADCAST) return true
    return false
}

internal fun debeTomarVolumenConPantallaApagada(
    suena: Boolean,
    pantallaPrendida: Boolean,
    personaLoPrendio: Boolean,
    hayTeclaDeSilencioExterna: Boolean,
    hayBluetoothOCarro: Boolean,
): Boolean = suena && !pantallaPrendida && personaLoPrendio && !hayTeclaDeSilencioExterna && !hayBluetoothOCarro
