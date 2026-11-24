package com.cglabs.lifemusic.eq.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class DetectorDeGolpesTest {
    private val sr = 44_100

    private fun bombo(s: FloatArray, seg: Double, fuerza: Float = 0.8f) {
        val ini = (seg * sr).toInt()
        for (i in 0 until (0.16 * sr).toInt()) {
            val k = ini + i
            if (k !in s.indices) return
            val t = i.toDouble() / sr
            s[k] += (fuerza * exp(-t * 26) * sin(2 * PI * (54 * t + 40 * (1 - exp(-t * 30)) / 30))).toFloat()
        }
    }

    private fun nota(s: FloatArray, seg: Double, hz: Double, dur: Double, fuerza: Float) {
        val ini = (seg * sr).toInt()
        for (i in 0 until (dur * sr).toInt()) {
            val k = ini + i
            if (k !in s.indices) return
            val t = i.toDouble() / sr
            s[k] += (fuerza * minOf(1.0, t * 60) * exp(-t * 2.2) * sin(2 * PI * hz * t)).toFloat()
        }
    }

    /** Pasa la senal y devuelve (segundo en que se oiria, fuerza). El reloj tiembla como en el telefono. */
    private fun correr(s: FloatArray, sugerido: Float = 0f): List<Pair<Double, Float>> {
        val azar = Random(7)
        val salida = ArrayList<Pair<Double, Float>>()
        val d = DetectorDeGolpes { ns, f, _ -> salida += ns / 1e9 to f }
        d.configurar(sr)
        d.bpmSugerido = sugerido
        for (i in s.indices) {
            if (d.muestra(s[i])) d.cerrarPaso(((i + 1) / sr.toDouble() * 1e9).toLong() + azar.nextLong(-9_000_000, 9_000_000))
        }
        return salida
    }

    private fun errores(golpes: List<Pair<Double, Float>>, reales: List<Double>) =
        golpes.map { g -> reales.minOf { abs(it - g.first) } }

    @Test
    fun bomboRegular_caeConElCompas() {
        for (bpm in listOf(88.0, 100.0, 126.0)) {
            val s = FloatArray(sr * 24)
            val reales = generateSequence(0.4) { it + 60 / bpm }.takeWhile { it < 23.5 }.toList()
            reales.forEach { bombo(s, it) }
            val azar = Random(3)
            for (i in s.indices) s[i] += (azar.nextFloat() - 0.5f) * 0.02f
            val g = correr(s).filter { it.first > 6 }
            assertTrue("$bpm: ${g.size} golpes", g.size >= (16.5 * bpm / 60).toInt())
            val e = errores(g, reales)
            assertTrue("$bpm: error medio ${e.average()}", e.average() < 0.016)
            assertTrue("$bpm: peor ${e.max()}", e.max() < 0.040)
        }
    }

    @Test
    fun notasDeBajoFueraDelCompas_noDisparan() {
        val bpm = 96.0
        val t = 60 / bpm
        val s = FloatArray(sr * 24)
        val reales = generateSequence(0.4) { it + t }.takeWhile { it < 23.5 }.toList()
        val azar = Random(11)
        reales.forEach {
            bombo(s, it)
            // Bajo a contratiempo, como en el regional y la salsa, y una «voz» encima.
            nota(s, it + t * 0.5, 82.0, t * 0.4, 0.16f)
            nota(s, it + t * 0.75, 98.0, t * 0.2, 0.12f)
            nota(s, it + azar.nextDouble(0.0, t), 240.0, 0.4, 0.20f)
        }
        val g = correr(s).filter { it.first > 6 }
        val e = errores(g, reales)
        assertTrue("golpes ${g.size}", g.size >= (16.0 * bpm / 60).toInt())
        assertTrue("fuera de compas: ${e.count { it > 0.07 }} de ${e.size}", e.count { it > 0.07 } <= e.size / 20)
    }

    @Test
    fun elTempoQueDeriva_seSigue() {
        // Una banda en vivo: de 96 a 102 BPM a lo largo de 30 s.
        val s = FloatArray(sr * 30)
        val reales = ArrayList<Double>()
        var seg = 0.4
        while (seg < 29.4) { reales += seg; bombo(s, seg); seg += 60 / (96 + 6 * seg / 30) }
        val g = correr(s).filter { it.first > 7 }
        val e = errores(g, reales)
        assertTrue("golpes ${g.size} de ${reales.count { it > 7 }}", g.size >= reales.count { it > 7 } * 8 / 10)
        assertTrue("peor error ${e.max()}", e.max() < 0.05)
    }

    @Test
    fun sinBombo_calla() {
        val s = FloatArray(sr * 20)
        val bpm = 100.0
        generateSequence(0.4) { it + 60 / bpm }.takeWhile { it < 10.0 }.forEach { bombo(s, it) }
        val azar = Random(5)
        for (i in s.indices) s[i] += (azar.nextFloat() - 0.5f) * 0.004f
        // De los 10 s en adelante no hay golpes: no se inventa ninguno fuerte.
        val g = correr(s).filter { it.first > 10.6 }
        assertEquals("golpes inventados: ${g.size}", 0, g.count { it.second > 0.5f && it.first > 12 })
    }

    @Test
    fun conTempoSugerido_noSeVaAlDoble() {
        val bpm = 78.0
        val s = FloatArray(sr * 24)
        val reales = generateSequence(0.4) { it + 60 / bpm }.takeWhile { it < 23.5 }.toList()
        reales.forEach { bombo(s, it); bombo(s, it + 30 / bpm, 0.25f) }
        val g = correr(s, sugerido = bpm.toFloat()).filter { it.first > 7 }
        val pasos = g.zipWithNext { a, b -> b.first - a.first }
        assertEquals(60 / bpm, pasos.sorted()[pasos.size / 2], 0.03)
    }
}
