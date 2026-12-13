package com.cglabs.lifemusic.comunidad

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.constants.UsoDelDiaKey
import com.cglabs.lifemusic.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import timber.log.Timber
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * 2.2.0 · Estadisticas de uso y registro en linea (ficha docs/versiones/2.2.0/ficha-tecnica.md §5 y §6). Una sola
 * «señal de vida» para las dos cosas, a equipo/src/registro.js:
 * - al abrir la app y cada 15 minutos mientras esta abierta o sonando (el servidor puede pedir mas espacio con
 *   «proxima»), solo si la persona ya vio el permiso y dejo prendido «Estadisticas de uso»;
 * - con los totales DEL DIA (hora de Colombia, como el servidor): minutos con la app abierta, minutos sonando y
 *   cuantas veces entro a cada parte de la app. El nombre, solo con su interruptor.
 * Nunca la cancion, la busqueda, la ubicacion ni la cuenta. Corre calladito: sin avisos ni explicaciones (CG, 10-12).
 */
object SenalDeVida {
    private const val TAG = "LifeMusicSenal"
    private val ZONA: ZoneId = ZoneId.of("America/Bogota")
    private const val CADA_MS = 15 * 60_000L
    /** El servidor guarda como mucho una vez cada 10 minutos por telefono: antes no vale la pena mandar. */
    private const val MIN_ENTRE_ENVIOS_MS = 10 * 60_000L

    /** Lo pone el MusicService (onEvents): si algo esta sonando. */
    @Volatile var sonando = false

    @Volatile private var abierta = false
    @Volatile private var ultimoEnvio = 0L
    @Volatile private var proximoEnvio = 0L
    private var iniciada = false

    // Los totales del dia. Se guardan en el telefono cada minuto para no perderlos si la app se cierra.
    private val candado = Mutex()
    private var dia = ""
    private var minutosApp = 0
    private var minutosEscucha = 0
    private val funciones = mutableMapOf<String, Int>()
    private val compartido = mutableMapOf<String, Int>()
    @Volatile private var pantallaAnterior: String? = null

    private val permitido: Boolean get() = DatosApp.puedeMandar && DatosApp.permisos.estadisticas

    /** Desde App.onCreate (hilo principal). */
    fun iniciar(context: Context, scope: CoroutineScope) {
        if (iniciada) return
        iniciada = true
        val app = context.applicationContext
        ProcessLifecycleOwner.get().lifecycle.addObserver(LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_START -> {
                    abierta = true
                    scope.launch(Dispatchers.IO) { enviarSiToca(alAbrir = true) }
                }
                Lifecycle.Event.ON_STOP -> {
                    abierta = false
                    scope.launch(Dispatchers.IO) { guardar(app) }
                }
                else -> Unit
            }
        })
        scope.launch(Dispatchers.IO) {
            runCatching { cargar(app) }
            // El dia arranca ya: si no, el primer minuto lo «cambiaria» y borraria las entradas contadas antes.
            candado.withLock { cambiarDiaSiHace() }
            while (isActive) {
                delay(60_000L)
                if ((!abierta && !sonando) || !permitido) continue
                runCatching {
                    candado.withLock {
                        cambiarDiaSiHace()
                        if (abierta) minutosApp++
                        if (sonando) minutosEscucha++
                    }
                    guardar(app)
                    enviarSiToca(alAbrir = false)
                }.onFailure { Timber.tag(TAG).w(it, "Señal") }
            }
        }
    }

    /** La parte de la app que se esta usando (una de PANTALLAS_APP del servidor). Cuenta una entrada al cambiar. */
    fun enPantalla(pantalla: String) {
        DatosApp.pantalla = pantalla
        if (pantalla == pantallaAnterior) return
        pantallaAnterior = pantalla
        if (!permitido) return
        synchronized(funciones) { funciones[pantalla] = (funciones[pantalla] ?: 0) + 1 }
    }

    /** Se compartio algo: «cancion», «lista», «album», «artista» o «enlace». */
    fun compartio(tipo: String) {
        if (!permitido) return
        synchronized(compartido) { compartido[tipo] = (compartido[tipo] ?: 0) + 1 }
    }

    /** De la ruta de navegacion a la parte de la app. */
    fun pantallaDe(ruta: String?): String {
        val r = ruta.orEmpty()
        return when {
            r == "home" -> "inicio"
            r.startsWith("search") -> "buscar"
            r.startsWith("library") || r == "local_songs" || r == "history" || r.startsWith("auto_playlist") ||
                r.startsWith("local_playlist") || r.startsWith("online_playlist") -> "biblioteca"
            r.startsWith("mixed") -> "mixed-editor"
            r.startsWith("banda") || r.startsWith("listen_together") -> "bandas"
            r == "aguinaldo" || r == "concurso" -> "aguinaldo"
            r.startsWith("settings") -> "ajustes"
            else -> "otra"
        }
    }

    private suspend fun enviarSiToca(alAbrir: Boolean) {
        if (!permitido) return
        val id = DatosApp.instalacion ?: return
        val ahora = System.currentTimeMillis()
        if (ahora - ultimoEnvio < MIN_ENTRE_ENVIOS_MS) return
        if (!alAbrir && ahora < proximoEnvio) return
        ultimoEnvio = ahora
        proximoEnvio = ahora + CADA_MS
        val r = DatosApp.mandar("/senal", candado.withLock { armar(id) }) ?: return
        val proxima = r.cuerpo?.optInt("proxima", 0) ?: 0
        if (proxima > 0) proximoEnvio = ahora + maxOf(proxima * 1000L, MIN_ENTRE_ENVIOS_MS)
        Timber.tag(TAG).d("Señal: ${r.codigo}")
    }

    /** El paquete tal cual se manda (lo muestra «Ver qué se envía» en Ajustes → Privacidad). */
    suspend fun paqueteDeMuestra(): String = candado.withLock {
        cambiarDiaSiHace()
        armar(DatosApp.instalacion ?: "").toString(2)
    }

    private fun armar(id: String): JSONObject {
        val p = DatosApp.permisos
        val j = JSONObject()
            .put("instalacion", id)
            .put("version", BuildConfig.VERSION_NAME)
            .put("codigo", BuildConfig.VERSION_CODE)
            .put("permiso", JSONObject().put("estadisticas", true).put("nombre", p.nombre).put("version", p.vista).put("en", p.en))
            .put("modelo", "${Build.MANUFACTURER} ${Build.MODEL}".take(80))
            .put("android", Build.VERSION.RELEASE)
            .put("sdk", Build.VERSION.SDK_INT)
            .put("sonando", sonando)
            .put("minutosApp", minutosApp)
            .put("minutosEscucha", minutosEscucha)
            .put("funciones", JSONObject(synchronized(funciones) { funciones.toMap() }))
            .put("compartido", JSONObject(synchronized(compartido) { compartido.toMap() }))
        idioma()?.let { j.put("idioma", it) }
        DatosApp.pantalla?.let { j.put("pantalla", it) }
        if (p.nombre) DatosApp.nombre?.let { j.put("nombre", it) }
        return j
    }

    /** «es» o «es-CO», como lo acepta el servidor. */
    private fun idioma(): String? {
        val l = Locale.getDefault()
        val lengua = l.language.takeIf { it.length == 2 } ?: return null
        val pais = l.country.takeIf { it.length == 2 && it.all(Char::isUpperCase) }
        return if (pais != null) "$lengua-$pais" else lengua
    }

    private fun cambiarDiaSiHace() {
        val hoy = LocalDate.now(ZONA).toString()
        if (dia == hoy) return
        dia = hoy
        minutosApp = 0
        minutosEscucha = 0
        synchronized(funciones) { funciones.clear() }
        synchronized(compartido) { compartido.clear() }
    }

    private suspend fun cargar(context: Context) {
        val texto = context.dataStore.data.first()[UsoDelDiaKey] ?: return
        val j = runCatching { JSONObject(texto) }.getOrNull() ?: return
        if (j.optString("dia") != LocalDate.now(ZONA).toString()) return
        candado.withLock {
            dia = j.optString("dia")
            minutosApp = j.optInt("app")
            minutosEscucha = j.optInt("escucha")
            synchronized(funciones) { leer(j.optJSONObject("funciones"), funciones) }
            synchronized(compartido) { leer(j.optJSONObject("compartido"), compartido) }
        }
    }

    private fun leer(o: JSONObject?, m: MutableMap<String, Int>) {
        if (o == null) return
        for (k in o.keys()) m[k] = o.optInt(k)
    }

    private suspend fun guardar(context: Context) {
        if (dia.isEmpty()) return
        val texto = candado.withLock {
            JSONObject()
                .put("dia", dia)
                .put("app", minutosApp)
                .put("escucha", minutosEscucha)
                .put("funciones", JSONObject(synchronized(funciones) { funciones.toMap() }))
                .put("compartido", JSONObject(synchronized(compartido) { compartido.toMap() }))
                .toString()
        }
        runCatching { context.dataStore.edit { it[UsoDelDiaKey] = texto } }
    }

    /** «Borrar mis datos»: tambien los totales del dia que estaban en el telefono. */
    suspend fun olvidarDia(context: Context) {
        candado.withLock {
            dia = ""
            cambiarDiaSiHace()
        }
        runCatching { context.dataStore.edit { it.remove(UsoDelDiaKey) } }
    }
}
