/*
 * Life Music — cuanto aguanta este telefono, para toda la app.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.component

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.cglabs.lifemusic.nova.NovaCapacidad
import com.cglabs.lifemusic.utils.ModoLigero
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/**
 * 2.2.0 · Optimizacion (pedido de CG, 10-12): la app se adapta al telefono, no solo el reproductor Gota.
 * Tres niveles que de lejos se ven igual; cambia lo que cuesta dibujarlos.
 */
enum class NivelTelefono {
    /** Todo: el cristal liquido con desenfoque, lente y borde. */
    COMPLETO,

    /** El cristal con desenfoque y borde, sin la lente (el shader AGSL, lo mas caro). */
    MEDIO,

    /** El cristal sin grabar el fondo: el mismo tinte, mas cubierto, y su borde de luz. */
    LIGERO;

    fun bajar(): NivelTelefono = when (this) {
        COMPLETO -> MEDIO
        MEDIO, LIGERO -> LIGERO
    }
}

/**
 * El nivel del telefono, en vivo. La base sale de la misma medida de gama que usan Estudio, Nova y Gota
 * ([NovaCapacidad.aguante]); encima, mientras dure, baja un nivel con el ahorro de bateria o si el telefono
 * se calienta, y baja del todo si se calienta mucho. Cuando pasa, vuelve solo.
 */
object MedidaTelefono {
    private const val ETIQUETA = "LifeMusicNivel"

    private val estado = MutableStateFlow(NivelTelefono.COMPLETO)
    val nivel: StateFlow<NivelTelefono> = estado.asStateFlow()

    @Volatile
    private var base: NivelTelefono? = null

    @Volatile
    private var iniciado = false

    /**
     * El nivel del telefono sin contar calor ni bateria. Para probar uno en cualquier telefono, sin compilar:
     * `adb shell setprop log.tag.LifeMusicNivel V` (completo), `D` (medio), `W` (ligero); `I` vuelve a lo
     * automatico. Se lee al abrir la app.
     */
    fun base(contexto: Context): NivelTelefono = base ?: calcularBase(contexto).also { base = it }

    private fun calcularBase(contexto: Context): NivelTelefono {
        val forzado = when {
            Log.isLoggable(ETIQUETA, Log.VERBOSE) -> NivelTelefono.COMPLETO
            Log.isLoggable(ETIQUETA, Log.DEBUG) -> NivelTelefono.MEDIO
            !Log.isLoggable(ETIQUETA, Log.INFO) -> NivelTelefono.LIGERO
            else -> null
        }
        if (forzado != null) return forzado
        if (ModoLigero.esGamaBaja(contexto)) return NivelTelefono.LIGERO
        // Gama alta con memoria de sobra (S25: 0,78); la gama alta justa (0,66) y la media (0,52) van en medio.
        return if (NovaCapacidad.aguante(NovaCapacidad.telefono(contexto)) >= 0.7f) NivelTelefono.COMPLETO else NivelTelefono.MEDIO
    }

    /** Una vez, al abrir la app: mide y se queda escuchando la bateria y la temperatura. */
    fun iniciar(contexto: Context) {
        if (iniciado) return
        iniciado = true
        val app = contexto.applicationContext
        val energia = app.getSystemService(PowerManager::class.java) ?: return
        recalcular(app, energia)
        ContextCompat.registerReceiver(
            app,
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) = recalcular(app, energia)
            },
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            energia.addThermalStatusListener(ContextCompat.getMainExecutor(app)) { recalcular(app, energia) }
        }
    }

    private fun recalcular(contexto: Context, energia: PowerManager) {
        var n = base(contexto)
        if (energia.isPowerSaveMode) n = n.bajar()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val calor = energia.currentThermalStatus
            n = when {
                calor >= PowerManager.THERMAL_STATUS_SEVERE -> NivelTelefono.LIGERO
                calor >= PowerManager.THERMAL_STATUS_MODERATE -> n.bajar()
                else -> n
            }
        }
        if (n != estado.value) Timber.tag(ETIQUETA).i("Nivel del telefono: %s (base %s)", n, base)
        estado.value = n
    }
}
