package com.cglabs.lifemusic.contenido

import com.music.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VariedadDeInicioTest {
    private fun cancion(id: String) = SongItem(id = id, title = id, artists = emptyList(), thumbnail = "")

    private fun lista(nombre: String, cuantas: Int) = (1..cuantas).map { cancion("$nombre-$it") }

    @Test
    fun loFijadoVaPrimeroYEnSuOrden() {
        val r = VariedadDeInicio.speedDial(lista("fija", 2), lista("conocida", 3), lista("relacionada", 3))
        assertEquals(
            listOf("fija-1", "fija-2", "conocida-1", "relacionada-1", "conocida-2", "relacionada-2", "conocida-3", "relacionada-3"),
            r.map { it.id },
        )
    }

    @Test
    fun elPrimerCuadroYaNoEsSoloDeLasConocidas() {
        val primero = VariedadDeInicio.speedDial(emptyList(), lista("conocida", 15), lista("relacionada", 20)).take(9)
        assertEquals(5, primero.count { it.id.startsWith("conocida") })
        assertEquals(4, primero.count { it.id.startsWith("relacionada") })
    }

    @Test
    fun noRepiteYNoPasaDelLimite() {
        val repetida = cancion("igual")
        val r = VariedadDeInicio.speedDial(listOf(repetida), listOf(repetida) + lista("c", 30), listOf(repetida) + lista("r", 30))
        assertEquals(27, r.size)
        assertEquals(27, r.map { it.id }.toSet().size)
    }

    @Test
    fun siFaltaUnaFuenteLaOtraLlenaElCuadro() {
        assertEquals(20, VariedadDeInicio.speedDial(emptyList(), emptyList(), lista("r", 20)).size)
        assertEquals(15, VariedadDeInicio.speedDial(emptyList(), lista("c", 15), emptyList()).size)
    }

    @Test
    fun elAleatorioNuncaSacaDelSpeedDialSiHayOtras() {
        val azar = Random(7)
        val nuevas = lista("nueva", 30) + lista("cuadro", 9)
        val biblioteca = lista("mia", 30) + lista("cuadro", 9)
        val fuera = lista("cuadro", 9).map { it.id }.toSet()
        repeat(500) {
            val r = VariedadDeInicio.aleatoria(nuevas, biblioteca, fuera, emptySet(), azar = azar)
            assertTrue(r!!.id !in fuera)
        }
    }

    @Test
    fun elAleatorioTraeMasNuevasQueConocidas() {
        val azar = Random(7)
        val veces = 2000
        val nuevas = (1..veces).count {
            VariedadDeInicio.aleatoria(lista("nueva", 30), lista("mia", 30), emptySet(), emptySet(), azar = azar)!!
                .id.startsWith("nueva")
        }
        assertTrue("salieron $nuevas de $veces", nuevas in 1300..1500)
    }

    @Test
    fun noRepiteLasQueYaSalieronHastaQueSeAcaban() {
        val azar = Random(7)
        val yaSalieron = mutableSetOf<String>()
        repeat(10) {
            val r = VariedadDeInicio.aleatoria(lista("nueva", 5), lista("mia", 5), emptySet(), yaSalieron, azar = azar)
            assertTrue(yaSalieron.add(r!!.id))
        }
        // Ya salieron las diez: ahora sí puede repetir, en vez de quedarse sin respuesta.
        assertTrue(VariedadDeInicio.aleatoria(lista("nueva", 5), lista("mia", 5), emptySet(), yaSalieron, azar = azar) != null)
    }

    @Test
    fun sinNadaUsaElRespaldoYSinRespaldoNoInventa() {
        assertEquals(
            "respaldo-1",
            VariedadDeInicio.aleatoria(emptyList(), emptyList(), emptySet(), emptySet(), lista("respaldo", 1))?.id,
        )
        assertNull(VariedadDeInicio.aleatoria(emptyList(), emptyList(), emptySet(), emptySet()))
    }
}
