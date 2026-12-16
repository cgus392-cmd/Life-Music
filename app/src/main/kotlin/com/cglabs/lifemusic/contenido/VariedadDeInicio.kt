package com.cglabs.lifemusic.contenido

import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import kotlin.random.Random

/**
 * 15-12 · El Speed dial y el botón aleatorio del Inicio. Esto es nuestro: en Echo los dos siguen como estaban. Ver
 * docs/investigacion/2026-12-15-recomendaciones-echo.md, puntos 2 y 3.
 */
object VariedadDeInicio {
    const val CUADROS = 27

    /** De cada diez toques del aleatorio, unos siete traen algo nuevo y tres algo de tu biblioteca. */
    const val PARTE_NUEVA = 0.7f

    /**
     * Primero lo que la persona fijó, en su orden. Después, una conocida y una relacionada por turnos: antes las
     * conocidas llenaban solas el primer cuadro y las relacionadas casi no se veían.
     */
    fun speedDial(
        fijadas: List<YTItem>,
        conocidas: List<YTItem>,
        relacionadas: List<YTItem>,
        cuadros: Int = CUADROS,
    ): List<YTItem> {
        val porTurnos = buildList {
            for (i in 0 until maxOf(conocidas.size, relacionadas.size)) {
                conocidas.getOrNull(i)?.let { add(it) }
                relacionadas.getOrNull(i)?.let { add(it) }
            }
        }
        return (fijadas + porTurnos).distinctBy { it.id }.take(cuadros.coerceAtLeast(0))
    }

    /**
     * Una canción que no esté en el Speed dial ni haya sonado hace poco ([fuera]), y que el botón no haya dado ya
     * ([yaSalieron]). Si no queda ninguna, primero se permite repetir las que ya salieron y por último el [respaldo].
     */
    fun aleatoria(
        nuevas: List<SongItem>,
        biblioteca: List<SongItem>,
        fuera: Set<String>,
        yaSalieron: Set<String>,
        respaldo: List<SongItem> = emptyList(),
        azar: Random = Random.Default,
    ): SongItem? {
        val nuevasLibres = nuevas.filterNot { it.id in fuera }
        val bibliotecaLibre = biblioteca.filterNot { it.id in fuera }
        return sortear(
            nuevasLibres.filterNot { it.id in yaSalieron },
            bibliotecaLibre.filterNot { it.id in yaSalieron },
            azar,
        )
            ?: sortear(nuevasLibres, bibliotecaLibre, azar)
            ?: respaldo.randomOrNull(azar)
    }

    private fun sortear(nuevas: List<SongItem>, biblioteca: List<SongItem>, azar: Random): SongItem? =
        when {
            nuevas.isEmpty() -> biblioteca.randomOrNull(azar)
            biblioteca.isEmpty() -> nuevas.random(azar)
            azar.nextFloat() < PARTE_NUEVA -> nuevas.random(azar)
            else -> biblioteca.random(azar)
        }
}
