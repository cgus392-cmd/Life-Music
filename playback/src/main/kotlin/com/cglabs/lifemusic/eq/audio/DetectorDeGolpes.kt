/*
 * Life Music — el compas de lo que suena, para que el agua del reproductor «Gota» caiga con la musica.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.eq.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Sigue el compas de la musica mientras pasa por el procesador de audio. No avisa con cualquier subida de graves (asi se
 * movia «loca», CG 24-11): busca el tempo y la fase en los ultimos segundos y solo avisa en los tiempos del compas donde
 * de verdad hubo un golpe, con la hora en que se va a OIR. Como el audio se procesa un poco antes de sonar, el aviso
 * llega a tiempo y se puede ajustar al pico exacto.
 *
 * Sin estado compartido: se usa desde el hilo de audio. [bpmSugerido] es el tempo ya analizado de la cancion, si lo hay.
 */
class DetectorDeGolpes(private val alGolpe: (cuandoNs: Long, fuerza: Float, bpm: Float) -> Unit) {
    @Volatile var bpmSugerido: Float = 0f

    private var frecuencia = 44_100
    private var pasosPorSegundo = 44_100f / PASO
    private var pasoNs = PASO * 1e9 / 44_100

    // Paso bajo de segundo orden (Butterworth) a 110 Hz: deja el bombo y el bajo, no la voz.
    private var b0 = 0f; private var b1 = 0f; private var b2 = 0f; private var a1 = 0f; private var a2 = 0f
    private var z1 = 0f; private var z2 = 0f

    private var enPaso = 0
    private var sumaBajos = 0f
    private var sumaTodo = 0f
    private val bajosAntes = FloatArray(3)
    private val todoAntes = FloatArray(3)

    private val novedad = FloatArray(N)
    private var n = 0L
    private var baseNs = 0.0
    private var hayBase = false

    private var periodo = 0f
    private var fase = 0.0
    private var seguro = false
    private var dudasPeriodo = 0
    private var dudasFase = 0
    private var proximo = 0.0
    private var pico = 0f

    private val x = FloatArray(VENTANA)
    private val puntaje = FloatArray(400)

    init { configurar(44_100) }

    fun configurar(sampleRate: Int) {
        frecuencia = sampleRate
        pasosPorSegundo = sampleRate.toFloat() / PASO
        pasoNs = PASO * 1e9 / sampleRate
        val w = 2.0 * PI * CORTE_HZ / sampleRate
        val alfa = sin(w) / sqrt(2.0)
        val a0 = 1.0 + alfa
        b0 = ((1.0 - cos(w)) / 2.0 / a0).toFloat()
        b1 = ((1.0 - cos(w)) / a0).toFloat()
        b2 = b0
        a1 = (-2.0 * cos(w) / a0).toFloat()
        a2 = ((1.0 - alfa) / a0).toFloat()
        vaciar()
    }

    /** Se salto o cambio el audio: lo oido hasta ahora ya no dice nada del compas. */
    fun vaciar() {
        z1 = 0f; z2 = 0f
        enPaso = 0; sumaBajos = 0f; sumaTodo = 0f
        bajosAntes.fill(0f); todoAntes.fill(0f)
        novedad.fill(0f)
        n = 0L; hayBase = false
        periodo = 0f; seguro = false; dudasPeriodo = 0; dudasFase = 0; proximo = 0.0; pico = 0f
    }

    /** Una muestra mono, -1..1. Devuelve true cuando se completo un paso y hay que llamar a [cerrarPaso]. */
    fun muestra(mono: Float): Boolean {
        val y = b0 * mono + z1
        z1 = b1 * mono - a1 * y + z2
        z2 = b2 * mono - a2 * y
        sumaBajos += y * y
        sumaTodo += mono * mono
        return ++enPaso >= PASO
    }

    /** [seOyeEnNs]: en que instante (reloj de System.nanoTime) se oira el final de este paso. */
    fun cerrarPaso(seOyeEnNs: Long) {
        val lb = ln(1f + 900f * sumaBajos / PASO)
        val lt = ln(1f + 300f * sumaTodo / PASO)
        enPaso = 0; sumaBajos = 0f; sumaTodo = 0f
        val nov = 0.74f * (lb - bajosAntes.average().toFloat()).coerceAtLeast(0f) + 0.26f * (lt - todoAntes.average().toFloat()).coerceAtLeast(0f)
        bajosAntes[2] = bajosAntes[1]; bajosAntes[1] = bajosAntes[0]; bajosAntes[0] = lb
        todoAntes[2] = todoAntes[1]; todoAntes[1] = todoAntes[0]; todoAntes[0] = lt
        novedad[(n % N).toInt()] = if (n < 4) 0f else nov

        // El paso n se oye en base + n * pasoNs. La base se suaviza: la cuenta del reproductor tiembla unos milisegundos.
        val medida = seOyeEnNs - n * pasoNs
        if (!hayBase || abs(medida - baseNs) > 140e6) { baseNs = medida; hayBase = true } else baseNs += (medida - baseNs) * 0.04
        n++

        if (n > 3.2f * pasosPorSegundo && n % CADA == 0L) estimar()
        if (seguro) emitir()
    }

    private fun en(i: Long): Float = if (i < 0 || i < n - N || i >= n) 0f else novedad[(i % N).toInt()]

    private fun estimar() {
        val w = minOf(n, VENTANA.toLong()).toInt()
        var media = 0f
        for (i in 0 until w) { x[i] = en(n - w + i); media += x[i] }
        media /= w
        if (media < 1e-4f) { seguro = false; return }
        for (i in 0 until w) x[i] -= media

        val lagMin = (60f / BPM_MAX * pasosPorSegundo).toInt()
        val lagMax = ceil(60f / BPM_MIN * pasosPorSegundo).toInt().coerceAtMost(puntaje.size - 2)
        fun ac(lag: Int): Float {
            if (lag >= w - 8) return 0f
            var s = 0f
            for (i in lag until w) s += x[i] * x[i - lag]
            return s / (w - lag)
        }
        var desde = lagMin
        var hasta = lagMax
        val sugerido = bpmSugerido
        if (sugerido > 40f) {
            var lag = 60f / sugerido * pasosPorSegundo
            while (lag < lagMin) lag *= 2f
            while (lag > lagMax) lag /= 2f
            desde = (lag * 0.95f).toInt().coerceAtLeast(lagMin)
            hasta = (lag * 1.05f).roundToInt().coerceAtMost(lagMax)
        }
        var mejor = -1
        for (lag in desde..hasta) {
            val bpm = 60f * pasosPorSegundo / lag
            val lejos = ln(bpm / 104f) / ln(2f) / 0.62f
            val gusto = if (sugerido > 40f) 1f else exp(-0.5f * lejos * lejos)
            puntaje[lag] = (ac(lag) + 0.6f * ac(lag * 2) + 0.4f * ac(lag * 4)) * gusto
            if (mejor < 0 || puntaje[lag] > puntaje[mejor]) mejor = lag
        }
        if (mejor < 0 || puntaje[mejor] <= 0f) { seguro = false; return }
        var lag = mejor.toFloat()
        if (mejor in (desde + 1) until hasta) {
            val a = puntaje[mejor - 1]; val b = puntaje[mejor]; val c = puntaje[mejor + 1]
            val den = a - 2f * b + c
            if (abs(den) > 1e-9f) lag += (0.5f * (a - c) / den).coerceIn(-0.5f, 0.5f)
        }
        if (periodo <= 0f) periodo = lag
        else if (abs(lag - periodo) / periodo < 0.04f) { periodo += (lag - periodo) * 0.22f; dudasPeriodo = 0 }
        else if (++dudasPeriodo >= 4) { periodo = lag; dudasPeriodo = 0; dudasFase = 99 }

        // La fase: en que punto del periodo caen los golpes, pesando mas lo reciente.
        var sMejor = 0f
        var sMedia = 0f
        var fMejor = 0
        val largo = periodo.roundToInt().coerceAtLeast(1)
        for (f in 0 until largo) {
            var s = 0f
            var peso = 1f
            var k = 0
            while (true) {
                val p = (n - 1) - f - (k * periodo).roundToInt()
                if (p < n - w) break
                s += maxOf(en(p), en(p - 1), en(p + 1)) * peso
                peso *= 0.93f
                k++
            }
            sMedia += s
            if (s > sMejor) { sMejor = s; fMejor = f }
        }
        sMedia /= largo
        val confianza = if (sMedia > 0f) sMejor / sMedia else 0f
        val nueva = (n - 1 - fMejor).toDouble()
        if (!seguro || dudasFase >= 3) {
            if (confianza < CONFIANZA_ENTRA) { seguro = false; return }
            fase = nueva
            dudasFase = 0
            if (!seguro) proximo = fase + periodo
            seguro = true
        } else {
            if (confianza < CONFIANZA_SALE) { seguro = false; return }
            var error = (nueva - fase) % periodo
            if (error > periodo / 2) error -= periodo
            if (error < -periodo / 2) error += periodo
            if (abs(error) < periodo * 0.18f) { fase += error * 0.30; dudasFase = 0 } else dudasFase++
        }
    }

    private fun emitir() {
        val v = VENTANA_S * pasosPorSegundo
        while (n - 1 >= proximo + v) {
            val desde = (proximo - v).toLong()
            val hasta = (proximo + v).toLong()
            var iMejor = desde
            var mejor = 0f
            for (i in desde..hasta) { val q = en(i); if (q > mejor) { mejor = q; iMejor = i } }
            pico = maxOf(pico * 0.965f, mejor)
            if (pico > 0.02f && mejor >= 0.34f * pico) {
                // Un pelo antes del pico: ahi empieza el golpe.
                alGolpe((baseNs + (iMejor - 1) * pasoNs).toLong(), (mejor / pico).coerceIn(0f, 1f), 60f * pasosPorSegundo / periodo)
            }
            val k = ceil((proximo + periodo * 0.5 - fase) / periodo)
            proximo = fase + k * periodo
        }
    }

    private companion object {
        /** Muestras por paso: unos 5,8 ms a 44,1 kHz. */
        const val PASO = 256
        const val N = 2_048
        const val VENTANA = 1_100
        /** Cada cuantos pasos se vuelve a estimar: medio segundo. */
        const val CADA = 86L
        const val CORTE_HZ = 110.0
        const val BPM_MIN = 68f
        const val BPM_MAX = 165f
        const val VENTANA_S = 0.065f
        const val CONFIANZA_ENTRA = 1.75f
        const val CONFIANZA_SALE = 1.45f
    }
}
