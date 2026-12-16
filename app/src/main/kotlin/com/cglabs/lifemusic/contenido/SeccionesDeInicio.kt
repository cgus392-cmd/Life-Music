package com.cglabs.lifemusic.contenido

import com.cglabs.lifemusic.models.SimilarRecommendation
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterVideoSongs
import com.music.innertube.models.filterYoutubeShorts
import com.music.innertube.pages.HomePage

/**
 * 15-12 · Qué secciones de YouTube Music entran al Inicio y con qué. Portado de Echo (2f289c67 y dadb6325): no van
 * «Volver a escuchar» ni las estaciones en vivo. Ver docs/investigacion/2026-12-15-recomendaciones-echo.md, punto 5.
 */
object SeccionesDeInicio {
    private val VOLVER_A_ESCUCHAR = setOf("volver a escuchar", "listen again")

    /** Lo que se muestra de una página de YouTube Music, según los ajustes de contenido. */
    fun utiles(
        secciones: List<HomePage.Section>,
        nombreDeLaCuenta: String,
        ocultarExplicitas: Boolean,
        ocultarVideos: Boolean,
        ocultarShorts: Boolean,
    ): List<HomePage.Section> =
        secciones
            .filterNot { it.esEstacionEnVivo || esVolverAEscuchar(it, nombreDeLaCuenta) }
            .mapNotNull { seccion ->
                seccion.items
                    .filterExplicit(ocultarExplicitas)
                    .filterVideoSongs(ocultarVideos)
                    .filterYoutubeShorts(ocultarShorts)
                    .takeIf { it.isNotEmpty() }
                    ?.let { seccion.copy(items = it) }
            }

    /**
     * «Volver a escuchar» trae el nombre de la cuenta encima del título, y así se reconoce en cualquier idioma. El
     * título en español e inglés queda de respaldo, por si el nombre guardado no coincide.
     */
    fun esVolverAEscuchar(seccion: HomePage.Section, nombreDeLaCuenta: String): Boolean {
        val etiqueta = seccion.label?.trim().orEmpty()
        val nombre = nombreDeLaCuenta.trim()
        return (nombre.isNotEmpty() && etiqueta.equals(nombre, ignoreCase = true)) ||
            seccion.title.trim().lowercase() in VOLVER_A_ESCUCHAR
    }

    /** Las secciones sin lo apartado con «Esto no va conmigo»; la que queda vacía no sale. */
    fun sinLoApartado(secciones: List<HomePage.Section>, apartadas: NoVaConmigo.Lista): List<HomePage.Section> =
        if (apartadas.estaVacia()) {
            secciones
        } else {
            secciones.mapNotNull { seccion ->
                seccion.items.filter { apartadas.cabe(it) }.takeIf { it.isNotEmpty() }?.let { seccion.copy(items = it) }
            }
        }

    /** «Parecido a…»: si apartaste a quien da el título, la fila entera sobra. */
    fun parecidosSinLoApartado(
        filas: List<SimilarRecommendation>,
        apartadas: NoVaConmigo.Lista,
    ): List<SimilarRecommendation> =
        if (apartadas.estaVacia()) {
            filas
        } else {
            filas.filter { apartadas.cabe(it.title) }.mapNotNull { fila ->
                fila.items.filter { apartadas.cabe(it) }.takeIf { it.isNotEmpty() }?.let { fila.copy(items = it) }
            }
        }
}
