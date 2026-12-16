package com.cglabs.lifemusic.contenido

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.3.0 · Qué queda fuera cuando la persona dice «esto no va conmigo». */
class NoVaConmigoTest {
    @Test
    fun apartaLaCancionElArtistaYElAlbum() {
        val lista = NoVaConmigo.Lista(
            canciones = setOf(NoVaConmigo.codificar("c1", "Marea")),
            artistas = setOf(NoVaConmigo.codificar("ar1", "Costa")),
            albumes = setOf(NoVaConmigo.codificar("al1", "Norte")),
        )
        assertFalse(lista.cabe("c1", emptySet(), null))
        assertFalse(lista.cabe("otra", setOf("ar1"), null))
        assertFalse(lista.cabe("otra", emptySet(), "al1"))
        assertTrue(lista.cabe("otra", setOf("ar2"), "al2"))
    }

    @Test
    fun agregarReemplazaElMismoIdYQuitarLoSaca() {
        val primero = NoVaConmigo.agregar(emptySet(), "c1", "Marea")
        val renombrado = NoVaConmigo.agregar(primero, "c1", "Marea alta")
        assertEquals(1, renombrado.size)
        assertEquals("Marea alta", NoVaConmigo.decodificar(renombrado.single()).nombre)
        assertTrue(NoVaConmigo.quitar(renombrado, "c1").isEmpty())
    }

    @Test
    fun deLaRadioSeVaLoApartadoDeAtrasHaciaAdelanteYLaQueSuenaSeQueda() {
        val cola = "x a x b x".split(" ")
        val sobra = { i: Int -> cola[i] == "x" }
        assertEquals(listOf(4, 0), NoVaConmigo.puestosQueSobran(total = 5, actual = 2, propias = 0, sobra = sobra))
        assertEquals(listOf(4), NoVaConmigo.puestosQueSobran(total = 5, actual = 2, propias = 3, sobra = sobra))
        assertTrue(NoVaConmigo.puestosQueSobran(total = 2, actual = 0, propias = 5, sobra = sobra).isEmpty())
    }
}
