package com.cglabs.lifemusic.contenido

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** 2.3.0 · Créditos leídos de la descripción oficial, sin inventar. */
class FichaDeCancionTest {
    @Test
    fun leeSelloFechaAutoresYProductor() {
        val texto = """
            Provided to YouTube by Costa Norte
            Marea alta · Valentina
            ℗ 2024 Discos del Puerto
            Released on: 2024-03-14
            Composer: Ana Ruiz
            Lyricist: Ana Ruiz, Mateo Pérez
            Producer: Luis Peña
            Associated Performer: Coro del Puerto
        """.trimIndent()
        val c = FichaDeCancion.leerCreditos(texto, listOf("Valentina"))
        assertEquals(listOf("Valentina", "Coro del Puerto"), c.interpreta)
        assertEquals("Costa Norte", c.sello)
        assertEquals("2024-03-14", c.salio)
        assertEquals(listOf("Ana Ruiz", "Mateo Pérez"), c.compuso)
        assertEquals(listOf("Luis Peña"), c.produjo)
        assertTrue(FichaDeCancion.tieneCreditos(c))
    }

    @Test
    fun compositorYProductorEnLaMismaLineaCuentaEnLosDos() {
        val c = FichaDeCancion.leerCreditos("Composer, Producer: Tainy · MAG", listOf("Bad Bunny"))
        assertEquals(listOf("Tainy", "MAG"), c.compuso)
        assertEquals(listOf("Tainy", "MAG"), c.produjo)
    }

    @Test
    fun sinProvidedByElSelloSaleDelFonograma() {
        val c = FichaDeCancion.leerCreditos("℗ 2025 Rimas Entertainment LLC", listOf("Bad Bunny"))
        assertEquals("Rimas Entertainment LLC", c.sello)
    }

    @Test
    fun sinDescripcionNoInventaCreditos() {
        val c = FichaDeCancion.leerCreditos(null, listOf("Valentina"))
        assertFalse(FichaDeCancion.tieneCreditos(c))
        assertEquals(listOf("Valentina"), c.interpreta)
        assertTrue(c.compuso.isEmpty())
    }

    @Test
    fun laFechaSeDiceComoSeHabla() {
        assertEquals("14 de marzo de 2024", FichaDeCancion.fechaBonita("2024-03-14", Locale.forLanguageTag("es-CO")))
        assertEquals("March 14, 2024", FichaDeCancion.fechaBonita("2024-03-14", Locale.US))
        assertEquals("marzo de 2024", FichaDeCancion.fechaBonita("marzo de 2024", Locale.forLanguageTag("es")))
    }

    @Test
    fun limpiaTituloYArtistaParaBuscar() {
        assertEquals("Regalo De Dios", FichaDeCancion.tituloLimpio("Regalo De Dios (Video Oficial)"))
        assertEquals("NUEVAYoL", FichaDeCancion.tituloLimpio("NUEVAYoL [Remastered]"))
        assertEquals("Hay Amores", FichaDeCancion.tituloLimpio("Hay Amores - Letra"))
        assertEquals("Bad Bunny", FichaDeCancion.artistaLimpio("Bad Bunny - Topic"))
    }

    @Test
    fun reconoceArticulosDeMusicaYNombresSinTildes() {
        assertTrue(FichaDeCancion.hablaDeMusica("cantante colombiano de vallenato"))
        assertFalse(FichaDeCancion.hablaDeMusica("pintor y escultor del siglo XIX"))
        assertTrue(FichaDeCancion.nombra("Es una canción de Julión Álvarez y su Norteño Banda", "julion alvarez"))
        assertFalse(FichaDeCancion.nombra("Es una canción de otra banda", "Julión Álvarez"))
    }
}
