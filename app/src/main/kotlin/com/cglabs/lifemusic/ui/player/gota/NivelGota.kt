/*
 * Life Music — cuanto del reproductor «Gota» aguanta cada telefono.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.content.Context
import android.os.Build
import android.util.Log
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.nova.NovaCapacidad
import com.cglabs.lifemusic.ui.component.MedidaTelefono
import com.cglabs.lifemusic.ui.component.NivelTelefono

/**
 * Gota se ajusta sola al telefono, sin que la persona toque nada. Los tres niveles se ven iguales de lejos; cambia lo que
 * cuesta.
 *
 * 2.3.0 · Un Redmi Note 14 4G (6 GB, 8 nucleos) salia como gama media y pintaba el agua con el shader: la memoria y los
 * nucleos no dicen nada de la parte grafica. Ahora son dos pasos: [segun] arranca prudente, y mientras Gota esta a la
 * vista [VigiaDeCuadros] mide los cuadros de verdad y, si se atrasan, baja un nivel y se queda ahi ([recordar]).
 */
enum class NivelGota {
    /** Todo: el agua con refraccion, el cristal que la dobla al pasarle por debajo y la letra con desenfoque. */
    COMPLETO,

    /** El agua con refraccion, pero el cristal solo muestrea el fondo, la barra se estira ya hecha y la letra va nitida. */
    MEDIO,

    /** Sin shader: imagenes y formas simples, y el cristal sin desenfoque (un fondo ya borroso no gana nada con mas). */
    LIGERO;

    fun bajar(): NivelGota = if (this == COMPLETO) MEDIO else LIGERO

    /** El mas liviano de los dos. */
    fun oMasLiviano(otro: NivelGota): NivelGota = if (otro.ordinal > ordinal) otro else this

    companion object {
        private const val ETIQUETA = "LifeMusicGota"
        private const val GUARDADO = "gota_nivel"

        /** Con menos de esto (los de 6 GB marcan unos 5,6) y sin clase de rendimiento declarada, sin shader. */
        private const val MEMORIA_JUSTA_GB = 6.5f

        /** Con menos de esto y sin clase declarada (los de 8 GB marcan unos 7,5), se empieza en el medio. */
        private const val MEMORIA_DE_SOBRA_GB = 10f

        /**
         * Para probar un nivel en cualquier telefono, sin compilar otra vez:
         * `adb shell setprop log.tag.LifeMusicGota V` (completo), `D` (medio), `W` (ligero); `I` vuelve a lo automatico.
         * Se lee al abrir la app. Forzado, ni la medicion ni el calor lo mueven.
         */
        fun forzado(): NivelGota? = when {
            // El agua y el fondo con refraccion son shaders AGSL: antes de Android 13 no existen.
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> LIGERO
            Log.isLoggable(ETIQUETA, Log.VERBOSE) -> COMPLETO
            Log.isLoggable(ETIQUETA, Log.DEBUG) -> MEDIO
            !Log.isLoggable(ETIQUETA, Log.INFO) -> LIGERO
            else -> null
        }

        /** Con el que se empieza: lo que se sabe del telefono y, si ya se midio en esta version, lo que se midio. */
        fun de(contexto: Context): NivelGota {
            forzado()?.let { return it }
            val sabido = segun(NovaCapacidad.telefono(contexto), deLaApp(MedidaTelefono.base(contexto)))
            return medido(contexto)?.let { sabido.oMasLiviano(it) } ?: sabido
        }

        fun deLaApp(nivel: NivelTelefono): NivelGota = when (nivel) {
            NivelTelefono.COMPLETO -> COMPLETO
            NivelTelefono.MEDIO -> MEDIO
            NivelTelefono.LIGERO -> LIGERO
        }

        /**
         * La clase de rendimiento es lo unico que habla de la parte grafica, y casi nadie la declara (ni el S25). Sin
         * ella la memoria solo sirve para desconfiar: 6 GB va sin shader, 8 GB empieza en el medio, y de ahi para
         * arriba manda la medida general de la app.
         */
        internal fun segun(t: NovaCapacidad.Telefono, general: NivelGota): NivelGota {
            if (t.claseRendimiento >= Build.VERSION_CODES.R) return general
            return when {
                t.memoriaGb < MEMORIA_JUSTA_GB -> LIGERO
                t.memoriaGb < MEMORIA_DE_SOBRA_GB -> general.oMasLiviano(MEDIO)
                else -> general
            }
        }

        private fun preferencias(contexto: Context) =
            contexto.applicationContext.getSharedPreferences(GUARDADO, Context.MODE_PRIVATE)

        /** Lo medido vale para la version que lo midio: con cada actualizacion se vuelve a intentar. */
        private fun medido(contexto: Context): NivelGota? {
            val p = preferencias(contexto)
            if (p.getInt("version", -1) != BuildConfig.VERSION_CODE) return null
            return entries.getOrNull(p.getInt("nivel", -1))
        }

        internal fun recordar(contexto: Context, nivel: NivelGota) {
            Log.i(ETIQUETA, "Los cuadros se atrasan: Gota baja a $nivel (${NovaCapacidad.describir(contexto)})")
            preferencias(contexto).edit()
                .putInt("version", BuildConfig.VERSION_CODE)
                .putInt("nivel", nivel.ordinal)
                .apply()
        }
    }
}

/**
 * Cuenta los cuadros que llegan tarde mientras el agua se mueve. No se fia de un mal momento: hacen falta dos tandas
 * malas, y una buena entre medias borra la anterior. Solo numeros, sin Android, para poder probarlo.
 */
internal class VigiaDeCuadros(private val tanda: Int = 40) {
    private var antesNs = 0L
    private var vistos = 0
    private var tarde = 0
    private var tandasMalas = 0

    /** El reloj se durmio o Gota no esta a la vista: el hueco que viene no es un atraso. */
    fun pausa() { antesNs = 0L }

    /** Un cuadro a la hora [ahoraNs]. Devuelve true cuando ya es seguro que el telefono no da con este nivel. */
    fun cuadro(ahoraNs: Long): Boolean {
        val antes = antesNs
        antesNs = ahoraNs
        if (antes == 0L) return false
        val ms = (ahoraNs - antes) / 1_000_000f
        // Un hueco tan largo no es dibujar lento: es otra app encima o el telefono ocupado en otra cosa.
        if (ms > 400f) return false
        vistos++
        if (ms > TARDE_MS) tarde++
        if (vistos < tanda) return false
        val mala = tarde * 4 >= vistos
        vistos = 0
        tarde = 0
        tandasMalas = if (mala) tandasMalas + 1 else 0
        if (tandasMalas < 2) return false
        tandasMalas = 0
        return true
    }

    private companion object {
        /** Por debajo de unos 40 cuadros por segundo el ojo ya lo nota. */
        const val TARDE_MS = 24f
    }
}
