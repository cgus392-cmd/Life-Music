package com.cglabs.lifemusic.comunidad

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.constants.AguinaldoApodoKey
import com.cglabs.lifemusic.constants.InstalacionIdKey
import com.cglabs.lifemusic.constants.NombreRegistroKey
import com.cglabs.lifemusic.constants.PermisoDatosEnKey
import com.cglabs.lifemusic.constants.PermisoDatosVersionKey
import com.cglabs.lifemusic.constants.PermisoEstadisticasKey
import com.cglabs.lifemusic.constants.PermisoFallasKey
import com.cglabs.lifemusic.constants.PermisoNombreKey
import com.cglabs.lifemusic.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * 2.2.0 · Lo que la app manda al equipo (ficha docs/versiones/2.2.0/ficha-tecnica.md §2, §4–§6): reporte de fallas,
 * estadisticas de uso y registro en linea. Todo va a nuestro servidor (equipo/src/fallas.js y registro.js), nunca a
 * terceros.
 *
 * - La app se identifica con un numero al azar de instalacion, no con la cuenta ni con el telefono. «Borrar mis datos»
 *   borra todo lo de ese numero en el servidor y crea uno nuevo.
 * - Tres interruptores, prendidos de entrada (decision de CG, 10-12): fallas, estadisticas y nombre. Se apagan con un
 *   toque en la pantalla de permiso y en Ajustes → Privacidad.
 * - Hasta que la persona ve la pantalla de permiso, no sale nada.
 * - Los permisos se copian a memoria: el [com.cglabs.lifemusic.utils.CrashHandler] los lee con la app cayendose, sin
 *   tiempo para esperar a DataStore.
 */
object DatosApp {
    private const val TAG = "LifeMusicDatos"

    /**
     * La pantalla de permiso sale UNA sola vez en la vida de la app (CG, 10-12: ni en cada actualizacion ni en cada
     * seccion; lo de las estadisticas corre calladito). No subir este numero: volveria a mostrarla a todos.
     */
    const val VERSION_PERMISO = 1

    data class Permisos(
        /** La version de la pantalla de permiso que la persona ya vio (0 = nunca). */
        val vista: Int = 0,
        val en: Long = 0,
        val fallas: Boolean = true,
        val estadisticas: Boolean = true,
        val nombre: Boolean = true,
    )

    @Volatile var instalacion: String? = null
        private set

    @Volatile var permisos = Permisos()
        private set

    /** El nombre con que la persona aparece en el registro, si lo hay. */
    @Volatile var nombre: String? = null
        private set

    /** La parte de la app que se esta usando (una de PANTALLAS_APP del servidor): va en la falla y en la señal. */
    @Volatile var pantalla: String? = null

    /** Ya vio la pantalla de permiso: desde ahi se puede mandar lo que cada interruptor deje. */
    val puedeMandar: Boolean get() = permisos.vista >= 1

    /** Hay que mostrar la pantalla de permiso (nunca la vio, o cambio lo que pide). */
    fun faltaPermiso(p: Preferences): Boolean = (p[PermisoDatosVersionKey] ?: 0) < VERSION_PERMISO

    /** https://lifemusic.app/equipo/api/app (o el servidor local en una compilacion debug, ver AVISOS_URL). */
    val base: String get() = BuildConfig.AVISOS_URL.removeSuffix("/avisos")

    private val cliente by lazy {
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    }

    /** Al arrancar la app: crea el numero de instalacion si falta, sigue los permisos y manda las fallas pendientes. */
    fun iniciar(context: Context, scope: CoroutineScope) {
        val app = context.applicationContext
        scope.launch(Dispatchers.IO) {
            runCatching {
                app.dataStore.edit { if (it[InstalacionIdKey].isNullOrBlank()) it[InstalacionIdKey] = UUID.randomUUID().toString() }
                var primera = true
                app.dataStore.data.collect { p ->
                    poner(p)
                    if (primera) {
                        primera = false
                        scope.launch(Dispatchers.IO) { runCatching { ReporteDeFallas.enviarPendientes(app) } }
                    }
                }
            }.onFailure { Timber.tag(TAG).w(it, "No se pudieron leer los permisos") }
        }
    }

    private fun poner(p: Preferences) {
        instalacion = p[InstalacionIdKey]
        permisos = Permisos(
            vista = p[PermisoDatosVersionKey] ?: 0,
            en = p[PermisoDatosEnKey] ?: 0L,
            fallas = p[PermisoFallasKey] ?: true,
            estadisticas = p[PermisoEstadisticasKey] ?: true,
            nombre = p[PermisoNombreKey] ?: true,
        )
        nombre = nombreDe(p)
    }

    /**
     * El nombre para el registro (CG, 10-12): quien se inscribio en el Aguinaldo aparece con su APODO (no con su
     * nombre), sin preguntarle. A quien nunca participo se le pregunta en la pantalla de permiso.
     */
    fun nombreDe(p: Preferences): String? =
        (apodoDe(p) ?: p[NombreRegistroKey]?.takeIf { it.isNotBlank() })?.trim()?.take(40)

    /** El apodo del Aguinaldo: solo existe si la persona se inscribio en el concurso. */
    fun apodoDe(p: Preferences): String? = p[AguinaldoApodoKey]?.takeIf { it.isNotBlank() }?.trim()

    /** Guarda lo que la persona eligio en la pantalla de permiso (o en Ajustes → Privacidad). */
    suspend fun guardarPermisos(context: Context, fallas: Boolean, estadisticas: Boolean, conNombre: Boolean, nombre: String?) {
        context.dataStore.edit {
            it[PermisoFallasKey] = fallas
            it[PermisoEstadisticasKey] = estadisticas
            it[PermisoNombreKey] = conNombre
            it[PermisoDatosVersionKey] = VERSION_PERMISO
            it[PermisoDatosEnKey] = System.currentTimeMillis()
            val n = nombre?.trim()?.take(40)
            if (n != null) it[NombreRegistroKey] = n
        }
    }

    /**
     * «Borrar mis datos»: el servidor borra todo lo de este numero (uso, registro y fallas) y la app estrena uno nuevo.
     * Sin red no se borra nada y devuelve false, para decirselo a la persona.
     */
    suspend fun borrarMisDatos(context: Context): Boolean {
        val id = instalacion ?: return false
        val r = mandar("/borrar", JSONObject().put("instalacion", id))
        if (r == null || r.codigo !in 200..299) return false
        ReporteDeFallas.borrarPendientes(context)
        SenalDeVida.olvidarDia(context)
        context.dataStore.edit { it[InstalacionIdKey] = UUID.randomUUID().toString() }
        return true
    }

    /** Lo que contesta el servidor: el codigo HTTP y, si vino, el JSON. */
    class Respuesta(val codigo: Int, val cuerpo: JSONObject?)

    /** POST de un JSON a una ruta de la app (/fallas, /senal, /borrar). Devuelve la respuesta, o null sin red. */
    suspend fun mandar(ruta: String, cuerpo: JSONObject): Respuesta? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(base + ruta)
                .header("User-Agent", "LifeMusic/${BuildConfig.VERSION_NAME}")
                .post(cuerpo.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            cliente.newCall(req).execute().use { resp ->
                val texto = resp.body?.string()?.take(4096)
                Respuesta(resp.code, texto?.let { runCatching { JSONObject(it) }.getOrNull() })
            }
        } catch (e: Exception) {
            Timber.tag(TAG).d("Sin red para $ruta: ${e.javaClass.simpleName}")
            null
        }
    }

    // ─── Limpieza (la misma que hace el servidor en equipo/src/fallas.js, antes de que nada salga del telefono) ───

    private val CORREO = Regex("""[\w.+-]+@[\w-]+(\.[\w-]+)+""")
    private val ENLACE = Regex("""\b(https?|content|file)://[^\s"'<>)]+""", RegexOption.IGNORE_CASE)
    private val HOST = Regex("""^(https?)://([^/?#\s]+)""", RegexOption.IGNORE_CASE)
    private val USUARIO_EN_HOST = Regex("""^[^@]*@""")
    private val ARCHIVO = Regex("""/(data|storage|sdcard|mnt)/[^\s:"')]+""")
    private val BEARER = Regex("""\b(bearer)\s+[^\s,;]+""", RegexOption.IGNORE_CASE)
    private val SECRETO = Regex(
        """\b(token|cookie|authorization|api[_-]?key|secret|password|clave)(\s*[:=]\s*)[^\s,;&]+""",
        RegexOption.IGNORE_CASE,
    )
    private val LARGA = Regex("""[A-Za-z0-9_-]{32,}""")

    /** Quita correos, enlaces con datos, rutas de archivos y claves. Un nombre de clase largo (solo letras) se queda. */
    fun limpiar(t: String): String {
        var s = CORREO.replace(t, "[correo]")
        s = ENLACE.replace(s) { m ->
            val h = HOST.find(m.value)
            if (h != null) "${h.groupValues[1]}://${USUARIO_EN_HOST.replace(h.groupValues[2], "")}/[…]" else "[enlace]"
        }
        s = ARCHIVO.replace(s, "[archivo]")
        s = BEARER.replace(s) { "${it.groupValues[1]} [oculto]" }
        s = SECRETO.replace(s) { "${it.groupValues[1]}${it.groupValues[2]}[oculto]" }
        s = LARGA.replace(s) { m -> if (m.value.any(Char::isDigit) && m.value.any(Char::isLetter)) "[clave]" else m.value }
        return s
    }
}
