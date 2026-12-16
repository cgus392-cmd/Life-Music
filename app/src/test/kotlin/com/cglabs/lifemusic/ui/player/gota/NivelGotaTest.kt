/*
 * Life Music — Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import com.cglabs.lifemusic.nova.NovaCapacidad.Telefono
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NivelGotaTest {
    private fun telefono(clase: Int, gb: Float) = Telefono(claseRendimiento = clase, memoriaGb = gb, nucleos = 8, memoriaBaja = false)

    @Test
    fun `un Redmi Note 14 4G de 6 GB arranca sin shader`() {
        assertEquals(NivelGota.LIGERO, NivelGota.segun(telefono(0, 5.5f), NivelGota.MEDIO))
    }

    @Test
    fun `con 8 GB y sin clase declarada empieza en el medio, no en completo`() {
        assertEquals(NivelGota.MEDIO, NivelGota.segun(telefono(0, 7.6f), NivelGota.COMPLETO))
    }

    @Test
    fun `el S25 se queda completo aunque no declare clase`() {
        assertEquals(NivelGota.COMPLETO, NivelGota.segun(telefono(0, 11.1f), NivelGota.COMPLETO))
    }

    @Test
    fun `si el fabricante declara la clase, manda la medida general`() {
        assertEquals(NivelGota.COMPLETO, NivelGota.segun(telefono(33, 7.4f), NivelGota.COMPLETO))
        assertEquals(NivelGota.MEDIO, NivelGota.segun(telefono(30, 5.6f), NivelGota.MEDIO))
    }

    @Test
    fun `nunca sube lo que la app ya bajo`() {
        assertEquals(NivelGota.LIGERO, NivelGota.segun(telefono(0, 11.1f), NivelGota.LIGERO))
        assertEquals(NivelGota.LIGERO, NivelGota.LIGERO.bajar())
    }

    /** Corre [n] cuadros separados por [ms] y dice si en alguno pidio bajar. */
    private class Reloj(val vigia: VigiaDeCuadros = VigiaDeCuadros()) {
        var ahora = 1_000_000_000L
        fun corre(n: Int, ms: Float): Boolean {
            var pidio = false
            repeat(n) {
                ahora += (ms * 1_000_000f).toLong()
                if (vigia.cuadro(ahora)) pidio = true
            }
            return pidio
        }
    }

    @Test
    fun `a 60 y a 120 cuadros no baja nunca`() {
        assertFalse(Reloj().corre(2_000, 16.67f))
        assertFalse(Reloj().corre(2_000, 8.33f))
    }

    @Test
    fun `a 25 cuadros por segundo baja en menos de cuatro segundos`() {
        assertTrue(Reloj().corre(100, 40f))
    }

    @Test
    fun `un tiron suelto no basta`() {
        val r = Reloj()
        r.corre(10, 16.67f)
        assertFalse(r.corre(30, 50f))
        assertFalse(r.corre(400, 16.67f))
    }

    @Test
    fun `el rato dormido no cuenta como atraso`() {
        val r = Reloj()
        repeat(200) {
            r.vigia.pausa()
            assertFalse(r.corre(1, 900f))
            assertFalse(r.corre(3, 16.67f))
        }
    }
}
