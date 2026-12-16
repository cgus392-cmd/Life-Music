package com.cglabs.lifemusic.playback.queues

import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.pages.NextResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class PaginasDeRadioTest {
    private val radio = WatchEndpoint(videoId = "a")
    private val lista = WatchEndpoint(playlistId = "PLmia")

    private fun cancion(id: String) = SongItem(id = id, title = id, artists = emptyList(), thumbnail = "")

    private fun pagina(ids: String, sigue: String?, indice: Int? = null, endpoint: WatchEndpoint = radio) = NextResult(
        items = ids.split(" ").filter { it.isNotEmpty() }.map(::cancion),
        currentIndex = indice,
        continuation = sigue,
        endpoint = endpoint,
    )

    private fun List<SongItem>.ids() = joinToString(" ") { it.id }

    // Las tres de Echo (RadioQueuePageFilterTest).

    @Test
    fun unaPaginaConRepetidasLasPoneUnaSolaVez() {
        assertEquals("a b", FiltroDeRadio().filtrar(listOf(cancion("a"), cancion("a"), cancion("b"))).ids())
    }

    @Test
    fun lasPaginasSiguientesNoRepitenLoQueYaSalio() {
        val filtro = FiltroDeRadio()
        filtro.filtrar(listOf(cancion("a"), cancion("b")))
        assertEquals("c", filtro.filtrar(listOf(cancion("b"), cancion("c"), cancion("a"))).ids())
        assertTrue(filtro.filtrar(listOf(cancion("a"), cancion("b"), cancion("c"))).isEmpty())
    }

    @Test
    fun otraRadioSiPuedePonerLasMismas() {
        val filtro = FiltroDeRadio()
        filtro.filtrar(listOf(cancion("a")))
        filtro.reiniciar()
        assertEquals("a", filtro.filtrar(listOf(cancion("a"))).ids())
    }

    // Las nuestras.

    @Test
    fun alQuitarRepetidasElIndiceSigueEnLaElegida() = runBlocking {
        val paginas = PaginasDeRadio(radio) { _, _ -> pagina("x x b a c a", sigue = null, indice = 3) }
        val primera = paginas.primera()
        assertEquals("x b a c", primera.canciones.ids())
        assertEquals("a", primera.canciones[primera.indice].id)
    }

    @Test
    fun siUnaPaginaNoTraeNadaNuevoSigueConLaOtra() = runBlocking {
        val paginas = PaginasDeRadio(radio) { _, c ->
            when (c) {
                null -> pagina("a b", sigue = "1")
                "1" -> pagina("b a", sigue = "2")
                else -> pagina("a c", sigue = "3")
            }
        }
        paginas.primera()
        assertEquals("c", paginas.siguiente().ids())
        assertTrue(paginas.hayMas())
    }

    @Test
    fun siYouTubeDaVueltasEnLasMismasPaginasSeDetiene() = runBlocking {
        var pedidos = 0
        val paginas = PaginasDeRadio(radio) { _, c ->
            pedidos++
            pagina("a b", sigue = if (c == "1") "2" else "1")
        }
        paginas.primera()
        assertTrue(paginas.siguiente().isEmpty())
        assertFalse(paginas.hayMas())
        assertEquals(3, pedidos)
    }

    @Test
    fun noPideMasDeCincoPaginasVaciasSeguidas() = runBlocking {
        var pedidos = 0
        val paginas = PaginasDeRadio(radio) { _, _ -> pagina("a", sigue = "${++pedidos}") }
        paginas.primera()
        assertTrue(paginas.siguiente().isEmpty())
        assertEquals(6, pedidos)
    }

    @Test
    fun unCorteDeRedNoAcabaLaRadio() = runBlocking {
        var hayRed = true
        val paginas = PaginasDeRadio(radio) { _, c ->
            if (!hayRed) throw IOException("sin red")
            if (c == null) pagina("a", sigue = "1") else pagina("b", sigue = "2")
        }
        paginas.primera()
        hayRed = false
        try {
            paginas.siguiente()
            fail("debía avisar la falla")
        } catch (_: IOException) {
        }
        assertTrue(paginas.hayMas())
        hayRed = true
        assertEquals("b", paginas.siguiente().ids())
    }

    @Test
    fun siSeCancelaNoReintenta() = runBlocking {
        var pedidos = 0
        val paginas = PaginasDeRadio(radio) { _, _ ->
            pedidos++
            throw CancellationException("otra cola")
        }
        try {
            paginas.primera()
            fail("debía cancelarse")
        } catch (_: CancellationException) {
        }
        assertEquals(1, pedidos)
    }

    @Test
    fun unaListaNormalConservaSusRepetidas() = runBlocking {
        val paginas = PaginasDeRadio(lista) { _, c ->
            if (c == null) pagina("a b a", sigue = "1", indice = 2, endpoint = lista)
            else pagina("a d", sigue = null, endpoint = lista)
        }
        val primera = paginas.primera()
        assertEquals("a b a", primera.canciones.ids())
        assertEquals(2, primera.indice)
        assertEquals("a d", paginas.siguiente().ids())
    }
}
