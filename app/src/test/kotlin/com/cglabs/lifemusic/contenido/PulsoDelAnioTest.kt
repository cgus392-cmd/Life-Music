package com.cglabs.lifemusic.contenido

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** 2.3.0 · Doce meses, y el pico es la canción que más sonó en ese mes. */
class PulsoDelAnioTest {
    @Test
    fun elMesMasAltoLlevaLaCancionQueMasSono() {
        val marzo = LocalDateTime.of(2026, 3, 4, 12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val escuchas = listOf(
            PulsoDelAnio.Escucha(marzo, 1_000, "a", "Corta"),
            PulsoDelAnio.Escucha(marzo + 1_000, 5_000, "b", "Larga"),
        )
        val pulso = PulsoDelAnio.armar(escuchas, 2026, ZoneOffset.UTC)
        assertEquals(12, pulso.size)
        assertEquals(6_000, pulso[2].milis)
        assertEquals("b", pulso[2].cancionId)
        assertEquals("Larga", pulso[2].titulo)
        assertNull(pulso[0].cancionId)
        assertEquals("En marzo escuché más «Larga».", PulsoDelAnio.frase(pulso[2], "marzo"))
    }

    @Test
    fun unaEscuchaDeMadrugadaDelUnoDeEneroNoCaeEnDiciembre() {
        // Así la guarda la app: la hora del teléfono escrita como UTC (Converters.dateToTimestamp).
        val madrugada = LocalDateTime.of(2027, 1, 1, 2, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val pulso2026 = PulsoDelAnio.armar(listOf(PulsoDelAnio.Escucha(madrugada, 9_000, "a", "Año nuevo")), 2026)
        assertEquals(0L, pulso2026[11].milis)
        val (desde, hasta) = PulsoDelAnio.rango(2027)
        assertTrue(madrugada in desde until hasta)
    }

    @Test
    fun elAroSaleTodoDiciembreConAlMenosUnaHora() {
        val hora = PulsoDelAnio.MINIMO_PARA_EL_ARO_MS
        assertTrue(PulsoDelAnio.aroListo(LocalDate.of(2026, 12, 1), milisDelAnio = hora))
        assertTrue(PulsoDelAnio.aroListo(LocalDate.of(2026, 12, 31), milisDelAnio = hora))
        assertFalse(PulsoDelAnio.aroListo(LocalDate.of(2026, 12, 14), milisDelAnio = hora - 1))
        assertFalse(PulsoDelAnio.aroListo(LocalDate.of(2026, 11, 30), milisDelAnio = hora))
        assertFalse(PulsoDelAnio.aroListo(LocalDate.of(2027, 1, 1), milisDelAnio = hora))
    }

    @Test
    fun elResumenDiceDeQueParteDelDiaEresYCuantoEscuchaste() {
        val hora = 60L * 60 * 1000
        fun a(mes: Int, dia: Int, h: Int) = LocalDateTime.of(2026, mes, dia, h, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val escuchas = listOf(
            PulsoDelAnio.Escucha(a(3, 4, 21), 2 * hora, "a", "Noche uno"),
            PulsoDelAnio.Escucha(a(3, 5, 23), hora, "b", "Noche dos"),
            PulsoDelAnio.Escucha(a(5, 1, 9), hora, "a", "Noche uno"),
            // Del año anterior: no cuenta.
            PulsoDelAnio.Escucha(LocalDateTime.of(2025, 12, 31, 20, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), hora, "c", "Viejo"),
        )
        val resumen = PulsoDelAnio.resumir(escuchas, 2026, hoy = LocalDate.of(2026, 1, 10))
        assertEquals(4 * hora, resumen.totalMs)
        assertEquals(2, resumen.cancionesDistintas)
        assertEquals(4 * hora / 10, resumen.promedioDiarioMs)
        assertEquals(3, resumen.mesMasFuerte)
        assertEquals(PulsoDelAnio.Franja.NOCHE, resumen.franjaFuerte)
        assertEquals(75, resumen.porcentajeFranja)
        assertEquals(listOf(PulsoDelAnio.Franja.MADRUGADA, PulsoDelAnio.Franja.MANANA, PulsoDelAnio.Franja.TARDE, PulsoDelAnio.Franja.NOCHE), resumen.franjas.keys.toList())
    }

    @Test
    fun unAnioSinEscuchaNoInventaNada() {
        val resumen = PulsoDelAnio.resumir(emptyList(), 2026, hoy = LocalDate.of(2026, 12, 14))
        assertEquals(0L, resumen.totalMs)
        assertNull(resumen.mesMasFuerte)
        assertNull(resumen.franjaFuerte)
        assertEquals(0, resumen.porcentajeFranja)
        assertEquals(12, resumen.mesesVividos)
    }

    @Test
    fun elAnioEnCursoVaHastaElMesDeHoy() {
        assertEquals(5, PulsoDelAnio.mesesVividos(2026, LocalDate.of(2026, 5, 20)))
        assertEquals(12, PulsoDelAnio.mesesVividos(2025, LocalDate.of(2026, 5, 20)))
        assertEquals(365, PulsoDelAnio.diasVividos(2025, LocalDate.of(2026, 5, 20)))
        assertEquals(PulsoDelAnio.Franja.MADRUGADA, PulsoDelAnio.franjaDeLaHora(5))
        assertEquals(PulsoDelAnio.Franja.MANANA, PulsoDelAnio.franjaDeLaHora(6))
        assertEquals(PulsoDelAnio.Franja.NOCHE, PulsoDelAnio.franjaDeLaHora(18))
    }
}
