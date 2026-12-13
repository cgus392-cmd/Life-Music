package com.cglabs.lifemusic.comunidad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2.2.0 · Canal de avisos: como lee la app el paquete del servidor (equipo/src/avisos.js, paqueteApp), que enlaces
 * acepta, a quien le toca cada aviso y a donde lleva cada pantalla.
 */
class AvisosTest {
    private val ahora = 1_800_000_000_000L
    private val hora = 3_600_000L

    private fun aviso(
        id: String = "a1",
        enlace: String? = "\"pantalla:aguinaldo\"",
        para: String = "todos",
        desde: Long = ahora - hora,
        hasta: Long = ahora + hora,
        tipo: String = "concurso",
        extra: String = "",
    ) = """{"id":"$id","titulo":"Se viene la final","texto":"El 9 de diciembre a las 6 a. m.","tipo":"$tipo","enlace":$enlace,
        "desde":$desde,"hasta":$hasta,"para":"$para","notificar":true$extra}"""

    private fun paquete(vararg avisos: String, textos: String = "{}") = """{"v":1,"hora":$ahora,"avisos":[${avisos.joinToString(",")}],"textos":$textos}"""

    @Test
    fun leeElPaqueteDelServidor() {
        val p = AvisosApp.leerPaquete(paquete(aviso(), textos = """{"aguinaldo-tope-amigos":"Tu amigo ya llegó al tope de esta ronda."}"""))!!
        assertEquals(ahora, p.hora)
        val a = p.avisos.single()
        assertEquals("a1", a.id)
        assertEquals("Se viene la final", a.titulo)
        assertEquals("concurso", a.tipo)
        assertEquals("pantalla:aguinaldo", a.enlace)
        assertTrue(a.notificar)
        assertEquals("Tu amigo ya llegó al tope de esta ronda.", p.textos["aguinaldo-tope-amigos"])
    }

    @Test
    fun loRaroSeDescartaSinRomper() {
        assertNull(AvisosApp.leerPaquete("<html>"))
        assertNull(AvisosApp.leerPaquete("""{"v":2,"avisos":[]}"""))
        // Sin id, sin titulo o con fechas al reves: ese aviso no; los demas si.
        val p = AvisosApp.leerPaquete(
            paquete(
                """{"titulo":"x","texto":"y","desde":1,"hasta":2}""",
                aviso(id = "malas-fechas", desde = ahora, hasta = ahora - 1),
                aviso(id = "bueno", tipo = "inventado", enlace = "null"),
                textos = """{"vacio":"  ","nulo":null,"ok":"Hola"}""",
            ),
        )!!
        assertEquals(listOf("bueno"), p.avisos.map { it.id })
        assertEquals("novedad", p.avisos.single().tipo)
        assertNull(p.avisos.single().enlace)
        assertEquals(mapOf("ok" to "Hola"), p.textos)
    }

    @Test
    fun soloEnlacesDeLaAppODeLifeMusic() {
        assertEquals("pantalla:bandas", AvisosApp.enlaceSeguro("pantalla:bandas"))
        assertNull(AvisosApp.enlaceSeguro("pantalla:secreta"))
        assertEquals("https://lifemusic.app/aguinaldo", AvisosApp.enlaceSeguro("https://lifemusic.app/aguinaldo"))
        assertEquals("https://www.lifemusic.app", AvisosApp.enlaceSeguro("https://www.lifemusic.app"))
        assertNull(AvisosApp.enlaceSeguro("http://lifemusic.app/aguinaldo"))
        assertNull(AvisosApp.enlaceSeguro("https://lifemusic.app.otro.com/x"))
        assertNull(AvisosApp.enlaceSeguro("https://evil.com/?lifemusic.app"))
        assertNull(AvisosApp.enlaceSeguro("javascript:alert(1)"))
        // Un enlace raro en el paquete: el aviso se queda, sin enlace.
        assertNull(AvisosApp.leerPaquete(paquete(aviso(enlace = "\"https://otra.com\"")))!!.avisos.single().enlace)
    }

    @Test
    fun aQuienLeToca() {
        assertTrue(AvisosApp.esPara("todos", 40, enConcurso = false))
        assertTrue(AvisosApp.esPara("concurso", 40, enConcurso = true))
        assertFalse(AvisosApp.esPara("concurso", 40, enConcurso = false))
        assertTrue(AvisosApp.esPara("desde:40", 40, enConcurso = false))
        assertFalse(AvisosApp.esPara("desde:41", 40, enConcurso = false))
        assertFalse(AvisosApp.esPara("desde:x", 40, enConcurso = false))
        assertFalse(AvisosApp.esPara("algo-nuevo", 40, enConcurso = true))
    }

    @Test
    fun laAppMiraLasFechasConSuReloj() {
        val a = AvisosApp.leerPaquete(paquete(aviso()))!!.avisos.single()
        assertTrue(AvisosApp.vigente(a, ahora))
        assertFalse(AvisosApp.vigente(a, ahora - 2 * hora))
        assertFalse(AvisosApp.vigente(a, ahora + hora))
    }

    @Test
    fun loCerradoSeOlvidaAlVencer() {
        val marcas = setOf("a1|${ahora + hora}", "viejo|${ahora - 1}", "raro")
        assertEquals(setOf("a1", "viejo", "raro"), AvisosApp.ids(marcas))
        assertEquals(setOf("a1|${ahora + hora}"), AvisosApp.sinVencidos(marcas, ahora))
        assertEquals(emptySet<String>(), AvisosApp.sinVencidos(null, ahora))
    }

    @Test
    fun cadaPantallaTieneSuRutaYSuBoton() {
        assertEquals("aguinaldo", AvisosApp.rutaDePantalla("pantalla:aguinaldo", sonando = false))
        assertEquals("update", AvisosApp.rutaDePantalla("pantalla:actualizar", sonando = false))
        assertEquals("settings", AvisosApp.rutaDePantalla("pantalla:ajustes", sonando = false))
        assertEquals("mixed/mesa", AvisosApp.rutaDePantalla("pantalla:mixed-editor", sonando = true))
        assertEquals("library", AvisosApp.rutaDePantalla("pantalla:mixed-editor", sonando = false))
        for (p in AvisosApp.PANTALLAS) {
            assertTrue(p, AvisosApp.rutaDePantalla("pantalla:$p", sonando = false) != null)
            assertTrue(p, AvisosApp.textoDelBoton("pantalla:$p") != null)
        }
        assertEquals("Abrir", AvisosApp.textoDelBoton("https://lifemusic.app/aguinaldo"))
        assertNull(AvisosApp.textoDelBoton(null))
    }
}
