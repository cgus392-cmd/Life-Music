package com.cglabs.lifemusic.eq

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.cglabs.lifemusic.eq.audio.CustomEqualizerAudioProcessor
import com.cglabs.lifemusic.eq.data.ParametricEQ
import com.cglabs.lifemusic.eq.data.SavedEQProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lo que de verdad suena en el ecualizador. Son dos capas que se suman en un solo filtro:
 *  - la **corrección de tus audífonos** (2.3.0, Audio Lab), que los deja parejos;
 *  - **tu ajuste**, las diez bandas o un ajuste listo, que va encima.
 *
 * [comparar] las quita por un momento sin borrar nada, para oír el original. Puede haber varios reproductores a la vez
 * (la mezcla entre canciones): todos llevan siempre lo mismo.
 */
@OptIn(UnstableApi::class)
@Singleton
class EqualizerService @Inject constructor() {

    private val audioProcessors = mutableListOf<CustomEqualizerAudioProcessor>()
    private var ajuste: SavedEQProfile? = null
    private var audifonos: ParametricEQ? = null
    private var puesto: ParametricEQ? = null

    private val _comparando = MutableStateFlow(false)

    /** Cierto mientras se oye el original. El envolvente y el 8D tambien lo miran, en MusicService. */
    val comparando: StateFlow<Boolean> = _comparando.asStateFlow()

    private val _ecualizacion = MutableStateFlow<ParametricEQ?>(null)

    /** Todo lo que se está ecualizando, para dibujarlo. Null si no hay nada; al comparar no cambia. */
    val ecualizacion: StateFlow<ParametricEQ?> = _ecualizacion.asStateFlow()

    @Synchronized
    fun addAudioProcessor(processor: CustomEqualizerAudioProcessor) {
        audioProcessors.add(processor)
        aplicarA(processor, puesto)
        Timber.tag(TAG).d("Audio processor added. Total: ${audioProcessors.size}")
    }

    @Synchronized
    fun removeAudioProcessor(processor: CustomEqualizerAudioProcessor) {
        audioProcessors.remove(processor)
    }

    /** Tu ajuste. */
    @Synchronized
    fun applyProfile(profile: SavedEQProfile): Result<Unit> = runCatching {
        ajuste = profile
        actualizar()
    }

    /** Quita tu ajuste; la corrección de los audífonos sigue, porque se prende y se apaga aparte. */
    @Synchronized
    fun disable() {
        ajuste = null
        actualizar()
    }

    /** La corrección de tus audífonos, o null para quitarla. */
    @Synchronized
    fun corregirAudifonos(correccion: ParametricEQ?) {
        if (audifonos == correccion) return
        audifonos = correccion
        actualizar()
    }

    /** Mientras [oirOriginal] sea cierto, la música sale sin ecualizar. No cambia lo guardado. */
    @Synchronized
    fun comparar(oirOriginal: Boolean) {
        if (_comparando.value == oirOriginal) return
        _comparando.value = oirOriginal
        actualizar()
    }

    fun isInitialized(): Boolean = audioProcessors.isNotEmpty()

    fun isEnabled(): Boolean = _ecualizacion.value != null

    @Synchronized
    fun release() {
        audioProcessors.clear()
    }

    private fun actualizar() {
        _ecualizacion.value = juntar(audifonos, ajuste)
        val suena = if (_comparando.value) null else _ecualizacion.value
        // Al mover una banda el ajuste llega dos veces (directo y por el repositorio): la segunda no repite el fundido.
        if (suena == puesto) return
        puesto = suena
        audioProcessors.forEach { aplicarA(it, suena) }
    }

    private fun aplicarA(processor: CustomEqualizerAudioProcessor, eq: ParametricEQ?) {
        if (eq == null) processor.disable() else processor.applyProfile(eq)
    }

    companion object {
        private const val TAG = "EqualizerService"

        /** Suma las dos capas en un solo filtro. Null si no hay nada que hacer. */
        fun juntar(audifonos: ParametricEQ?, ajuste: SavedEQProfile?): ParametricEQ? {
            if (audifonos == null && ajuste == null) return null
            return ParametricEQ(
                preamp = (audifonos?.preamp ?: 0.0) + (ajuste?.preamp ?: 0.0),
                bands = audifonos?.bands.orEmpty() + ajuste?.bands.orEmpty(),
            )
        }
    }
}
