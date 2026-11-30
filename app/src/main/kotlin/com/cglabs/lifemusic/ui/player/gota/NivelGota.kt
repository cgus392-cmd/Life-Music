/*
 * Life Music — cuanto del reproductor «Gota» aguanta cada telefono.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.content.Context
import android.os.Build
import android.util.Log
import com.cglabs.lifemusic.nova.NovaCapacidad
import com.cglabs.lifemusic.utils.ModoLigero

/**
 * Gota se ajusta sola al telefono, sin que la persona toque nada: se mide una vez con la misma escala de gama que usan
 * Estudio y Nova ([NovaCapacidad.aguante]). Los tres niveles se ven iguales de lejos; cambia lo que cuesta.
 */
enum class NivelGota {
    /** Todo: el agua con refraccion, el cristal que la dobla al pasarle por debajo y la letra con desenfoque. */
    COMPLETO,

    /** El agua con refraccion, pero el cristal solo muestrea el fondo, la barra se estira ya hecha y la letra va nitida. */
    MEDIO,

    /** Sin shader: imagenes y formas simples, y el cristal sin desenfoque (un fondo ya borroso no gana nada con mas). */
    LIGERO;

    companion object {
        private const val ETIQUETA = "LifeMusicGota"

        /**
         * Para probar un nivel en cualquier telefono, sin compilar otra vez:
         * `adb shell setprop log.tag.LifeMusicGota V` (completo), `D` (medio), `W` (ligero); `I` vuelve a lo automatico.
         * Se lee al abrir la app.
         */
        fun de(contexto: Context): NivelGota {
            // El agua y el fondo con refraccion son shaders AGSL: antes de Android 13 no existen.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return LIGERO
            val forzado = when {
                Log.isLoggable(ETIQUETA, Log.VERBOSE) -> COMPLETO
                Log.isLoggable(ETIQUETA, Log.DEBUG) -> MEDIO
                !Log.isLoggable(ETIQUETA, Log.INFO) -> LIGERO
                else -> null
            }
            if (forzado != null) return forzado
            if (ModoLigero.esGamaBaja(contexto)) return LIGERO
            // Gama alta con memoria de sobra (S25: 0,78); la gama alta justa (0,66) y la media (0,52) van en medio.
            return if (NovaCapacidad.aguante(NovaCapacidad.telefono(contexto)) >= 0.7f) COMPLETO else MEDIO
        }
    }
}
