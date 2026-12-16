package com.cglabs.lifemusic.playback.queues

import androidx.media3.common.MediaItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.3.0 · La radio no pone lo que la persona apartó, y no se queda sin canciones por eso. */
class RadioSinLoApartadoTest {
    private fun cola(ids: String, indice: Int, hayElegida: Boolean = true) = Queue.Status(
        title = null,
        items = ids.split(" ").map { MediaItem.Builder().setMediaId(it).build() },
        mediaItemIndex = indice,
        hayElegida = hayElegida,
    )

    private fun Queue.Status.sin(vararg apartadas: String) = sinLoApartado { it.mediaId !in apartadas }

    private fun Queue.Status.ids() = items.joinToString(" ") { it.mediaId }

    @Test
    fun seVaLoApartadoYElIndiceSigueEnLaElegida() {
        val quedo = cola("a b c d", indice = 2).sin("a", "d")
        assertEquals("b c", quedo.ids())
        assertEquals(1, quedo.mediaItemIndex)
    }

    @Test
    fun laQueLaPersonaTocoSeQuedaAunqueLaHayaApartado() {
        val quedo = cola("a b c", indice = 0).sin("a", "b")
        assertEquals("a c", quedo.ids())
        assertEquals(0, quedo.mediaItemIndex)
    }

    @Test
    fun siNadieEligioLaPrimeraTambienSeFiltra() {
        val quedo = cola("a b c", indice = 0, hayElegida = false).sin("a")
        assertEquals("b c", quedo.ids())
        assertEquals(0, quedo.mediaItemIndex)
    }

    @Test
    fun siNoQuedaNadaLaRadioSuenaComoVino() {
        assertEquals("a b", cola("a b", indice = 1, hayElegida = false).sin("a", "b").ids())
    }

    @Test
    fun siUnaPaginaQuedaVaciaPideLaOtra() = runBlocking {
        val paginas = ArrayDeque(listOf(emptyList(), emptyList(), listOf("c"), listOf("d")))
        assertEquals(listOf("c"), paginaConAlgo(3, { paginas.isNotEmpty() }) { paginas.removeFirst() })
        assertEquals(1, paginas.size)
    }

    @Test
    fun paraEnElTopeYCuandoNoHayMas() = runBlocking {
        var pedidas = 0
        assertTrue(paginaConAlgo<String>(3, { true }) { pedidas++; emptyList() }.isEmpty())
        assertEquals(3, pedidas)
        assertTrue(paginaConAlgo<String>(3, { false }) { pedidas++; emptyList() }.isEmpty())
        assertEquals(3, pedidas)
    }
}
