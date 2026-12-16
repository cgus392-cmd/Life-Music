package com.cglabs.lifemusic.eq.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.cglabs.lifemusic.eq.data.FilterType
import com.cglabs.lifemusic.eq.data.ParametricEQ
import com.cglabs.lifemusic.eq.data.ParametricEQBand
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The processor is driven as ExoPlayer drives it (configure, then flush); its output runs the
 * limiter's look-ahead (5 ms) behind the input.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class CustomEqualizerAudioProcessorTest {

  private lateinit var processor: CustomEqualizerAudioProcessor

  @Before
  fun setUp() {
    processor = CustomEqualizerAudioProcessor()
  }

  private fun start(rate: Int, channels: Int) {
    processor.configure(AudioProcessor.AudioFormat(rate, channels, C.ENCODING_PCM_16BIT))
    processor.flush()
  }

  /** [input] through the processor, the look-ahead dropped: the output aligned with the input. */
  private fun run(input: ShortArray, rate: Int, channels: Int): ShortArray {
    val lag = (rate * 0.005).toInt() * channels
    val padded = input + ShortArray(lag)
    val out = ArrayList<Short>()
    var i = 0
    while (i < padded.size) {
      val n = minOf(1_024 * channels, padded.size - i)
      val buf = ByteBuffer.allocateDirect(n * 2).order(ByteOrder.nativeOrder())
      for (k in 0 until n) buf.putShort(padded[i + k])
      buf.flip()
      processor.queueInput(buf)
      val o = processor.getOutput()
      while (o.remaining() >= 2) out += o.getShort()
      i += n
    }
    return out.drop(lag).take(input.size).toShortArray()
  }

  @Test
  fun testBypassWhenDisabled() {
    start(44100, 2)
    assertFalse(processor.isEnabled())
    val input = ShortArray(2_000) { if (it % 2 == 0) 1234 else -5678 }
    val output = run(input, 44100, 2)
    assertTrue(input.contentEquals(output))
  }

  @Test
  fun testPreampGainScaling() {
    start(44100, 1)
    // 6 dB preamp is approximately 2.0x linear gain
    processor.applyProfile(ParametricEQ(preamp = 6.0206, bands = emptyList()))
    assertTrue(processor.isEnabled())
    val output = run(ShortArray(4_000) { 1000 }, 44100, 1)
    val outSample = output[3_000].toInt()
    assertTrue("Expected ~2000, got $outSample", outSample in 1990..2010)
  }

  @Test
  fun testProfileSetBeforeConfigureIsKept() {
    val eq =
      ParametricEQ(
        preamp = 0.0,
        bands = listOf(ParametricEQBand(frequency = 1000.0, gain = 3.0, q = 1.41, filterType = FilterType.PK, enabled = true)),
      )
    processor.applyProfile(eq)
    start(48000, 2)
    assertTrue(processor.isEnabled())
  }

  @Test
  fun testDisableRestoresBypass() {
    start(44100, 2)
    processor.applyProfile(ParametricEQ(preamp = -6.0, bands = emptyList()))
    assertTrue(processor.isEnabled())
    processor.disable()
    assertFalse(processor.isEnabled())
    val input = ShortArray(2_000) { 3000 }
    assertTrue(input.contentEquals(run(input, 44100, 2)))
  }

  @Test
  fun aBigBoostIsLimitedInsteadOfClipping() {
    start(48000, 1)
    processor.applyProfile(ParametricEQ(preamp = 12.0, bands = emptyList()))
    // A loud 220 Hz tone: x4 would clip on most of every cycle.
    val input = ShortArray(48_000) { (0.8 * 32767 * sin(2 * PI * 220 * it / 48_000)).toInt().toShort() }
    val output = run(input, 48000, 1)
    val clipped = output.drop(4_800).count { abs(it.toInt()) >= 32767 }
    assertTrue("$clipped clipped samples", clipped < 48_000 / 100)
    assertTrue(output.drop(4_800).maxOf { abs(it.toInt()) } > 30_000)
  }

  @Test
  fun queueEndOfStreamIsIdempotentAndTerminatesInFiniteSteps() {
    start(48000, 2)
    var steps = 0
    while (!processor.isEnded && steps < 10) {
      processor.queueEndOfStream()
      processor.queueInput(AudioProcessor.EMPTY_BUFFER)
      processor.output
      steps++
    }
    assertTrue(processor.isEnded)
    assertTrue(steps in 1..2)
    processor.flush()
    assertFalse(processor.isEnded)
  }

  private fun tono(hz: Double, amplitud: Double, n: Int = 48_000) =
    ShortArray(n) { (amplitud * 32767 * sin(2 * PI * hz * it / 48_000)).toInt().toShort() }

  private fun nivel(s: ShortArray, desde: Int = 12_000): Double {
    var suma = 0.0
    for (i in desde until s.size) suma += s[i].toDouble() * s[i]
    return kotlin.math.sqrt(suma / (s.size - desde))
  }

  private fun graves(db: Double) = ParametricEQ(preamp = 0.0, bands = listOf(31.0, 62.0, 125.0).map { ParametricEQBand(it, db) })

  /** Con los graves a +12 se oyen mas graves que medios: el margen baja todo por igual, no los graves. */
  @Test
  fun subirLosGravesLosSubeFrenteALoDemas() {
    start(48000, 1)
    processor.applyProfile(graves(12.0))
    val bajo = nivel(run(tono(62.0, 0.1), 48000, 1))
    processor.flush()
    val medio = nivel(run(tono(3_000.0, 0.1), 48000, 1))
    val diferencia = 20 * kotlin.math.log10(bajo / medio)
    assertTrue("diferencia $diferencia dB", diferencia > 11.0)
  }

  /** Una cancion fuerte con los graves a +12: ni recorta ni se aplasta contra el limitador. */
  @Test
  fun losGravesAlMaximoNoRecortan() {
    start(48000, 1)
    processor.applyProfile(graves(12.0))
    val salida = run(tono(62.0, 0.9), 48000, 1).drop(4_800)
    val pegadas = salida.count { abs(it.toInt()) >= 32767 }
    assertTrue("$pegadas muestras pegadas al techo", pegadas < salida.size / 100)
  }

  /** Bajar bandas no necesita margen: lo que no se toca sale con el mismo volumen. */
  @Test
  fun recortarBandasNoBajaElVolumen() {
    start(48000, 1)
    processor.applyProfile(graves(-12.0))
    val entrada = tono(5_000.0, 0.3)
    val cambio = 20 * kotlin.math.log10(nivel(run(entrada, 48000, 1)) / nivel(entrada))
    assertTrue("cambio $cambio dB", abs(cambio) < 0.3)
  }

  /** Cambiar de ajuste con la musica sonando: el paso entre muestras no da un salto que se oiga como un clic. */
  @Test
  fun cambiarDeAjusteNoChasquea() {
    start(48000, 1)
    processor.applyProfile(ParametricEQ(0.0, listOf(ParametricEQBand(200.0, 6.0))))
    val entrada = tono(200.0, 0.3, 24_000)
    val antes = run(entrada, 48000, 1)
    processor.applyProfile(ParametricEQ(0.0, listOf(ParametricEQBand(200.0, -6.0))))
    val despues = run(entrada, 48000, 1)
    fun salto(s: ShortArray) = (4_800 until s.size).maxOf { abs(s[it] - s[it - 1]) }
    // Se mira solo el tramo del cambio, que va detras del retardo del limitador.
    val enElCambio = (1 until 3_000).maxOf { abs(despues[it] - despues[it - 1]) }
    assertTrue("salto $enElCambio frente a ${salto(antes)}", enElCambio <= salto(antes) * 1.25)
  }
}
