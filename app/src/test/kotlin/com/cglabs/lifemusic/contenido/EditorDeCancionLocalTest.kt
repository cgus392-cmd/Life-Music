package com.cglabs.lifemusic.contenido

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.3.0 · El editor solo abre música local y limpia un .lrc. */
class EditorDeCancionLocalTest {
    @Test
    fun soloMusicaLocalYConTitulo() {
        assertTrue(EditorDeCancionLocal.sePuede(true))
        assertFalse(EditorDeCancionLocal.sePuede(false))
        assertFalse(EditorDeCancionLocal.tituloValido("   "))
        assertTrue(EditorDeCancionLocal.tituloValido("Marea"))
    }

    @Test
    fun guardaLasMarcasDeTiempoComoLasLeeLaApp() {
        // 14-12 · Antes se borraban y la letra quedaba quieta.
        val lrc = "[ar:Marea]\n[ti:Costa]\n[00:12.00] Costa norte\n[0:15] la ola\n[01:02.3]vuelve\n[01:05.120] y se va\n"
        assertTrue(EditorDeCancionLocal.esLrc(lrc))
        assertEquals(
            "[00:12.00] Costa norte\n[00:15.00] la ola\n[01:02.30] vuelve\n[01:05.120] y se va",
            EditorDeCancionLocal.leerLrc(lrc),
        )
    }

    @Test
    fun unaLineaConVariosTiemposLosConservaYLasVaciasSeVan() {
        val lrc = "[00:20.00][01:40.00] Coro\n[00:30.00]\nsin tiempo\n"
        assertEquals("[00:20.00][01:40.00] Coro", EditorDeCancionLocal.leerLrc(lrc))
        // Lo que el lector de la app espera (LyricsUtils.LINE_REGEX).
        val lineaDeLaApp = "((\\[\\d\\d:\\d\\d\\.\\d{2,3}\\] ?)+)(.+)".toRegex()
        assertTrue(lineaDeLaApp.matches(EditorDeCancionLocal.leerLrc(lrc)))
    }

    @Test
    fun laLetraSinTiemposQuedaComoTexto() {
        val letra = "  Costa norte  \n\nla ola\n"
        assertFalse(EditorDeCancionLocal.esLrc(letra))
        assertEquals("Costa norte\nla ola", EditorDeCancionLocal.leerLrc(letra))
    }
}
