package com.cglabs.lifemusic.comunidad

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.cglabs.lifemusic.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * 2.2.0 · Reporte de fallas (ficha docs/versiones/2.2.0/ficha-tecnica.md §4). Cuando la app se cierra sola:
 * 1. El CrashHandler llama a [guardar] con la app cayendose: arma el reporte, limpio, y lo deja en un archivo. Sin red.
 * 2. La pantalla de la falla (CrashActivity, en su propio proceso) lo manda sola si «Enviar fallos solos» estaba
 *    prendido; si no, con el boton «Enviar a CG LABS».
 * 3. Lo que no salio (sin red, cupo lleno) se manda al abrir la app otra vez, si el permiso sigue prendido.
 *
 * Va: version, modelo, Android, la parte de la app, memoria libre, el error y la pila. Nunca la cuenta, canciones,
 * busquedas ni ubicacion. Las pilas de la version publicada van ofuscadas por R8 y se leen en el PC de CG con el
 * mapping de esa version.
 */
object ReporteDeFallas {
    private const val TAG = "LifeMusicFallas"
    private const val CARPETA = "fallas-pendientes"
    private const val ENVIANDO = ".enviando"

    /** Marca interna del archivo: la persona tenia prendido «Enviar fallos solos». No viaja al servidor. */
    private const val SOLO = "_solo"

    /** Como mucho estos reportes esperando: un error que se repite al abrir no llena el telefono. */
    private const val MAX_PENDIENTES = 5
    private const val MAX_PILA = 24 * 1024
    private const val TREINTA_DIAS_MS = 30L * 24 * 3600 * 1000

    private fun carpeta(context: Context) = File(context.filesDir, CARPETA)

    /** Con la app cayendose (CrashHandler): deja el reporte en un archivo y devuelve cual, o null si no pudo. */
    fun guardar(context: Context, t: Throwable): File? = try {
        val pila = StringWriter().also { t.printStackTrace(PrintWriter(it)) }.toString()
        val ahora = System.currentTimeMillis()
        val j = JSONObject()
            .put("version", BuildConfig.VERSION_NAME)
            .put("codigo", BuildConfig.VERSION_CODE)
            .put("modelo", "${Build.MANUFACTURER} ${Build.MODEL}".take(80))
            .put("android", Build.VERSION.RELEASE)
            .put("sdk", Build.VERSION.SDK_INT)
            .put("ocurrio", ahora)
            .put("error", DatosApp.limpiar(t.toString().lineSequence().firstOrNull().orEmpty()).take(300))
            .put("pila", DatosApp.limpiar(pila).take(MAX_PILA))
            .put(SOLO, DatosApp.puedeMandar && DatosApp.permisos.fallas)
        DatosApp.instalacion?.let { j.put("instalacion", it) }
        DatosApp.pantalla?.let { j.put("pantalla", it) }
        memoriaLibreMb(context)?.let { j.put("memoriaLibreMb", it) }

        val dir = carpeta(context).apply { mkdirs() }
        // Si ya hay muchos esperando, se van los mas viejos.
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(MAX_PENDIENTES - 1)?.forEach { it.delete() }
        File(dir, "$ahora.json").apply { writeText(j.toString()) }
    } catch (e: Throwable) {
        null
    }

    private fun memoriaLibreMb(context: Context): Int? = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        (mi.availMem / (1024 * 1024)).toInt()
    }.getOrNull()

    /** ¿La persona tenia prendido «Enviar fallos solos» cuando paso? (lo lee la pantalla de la falla). */
    fun saleSolo(archivo: File): Boolean = runCatching { JSONObject(archivo.readText()).optBoolean(SOLO) }.getOrDefault(false)

    /**
     * Manda un reporte. [automatico]: sin que la persona tocara el boton. Lo reclama renombrandolo, para que no salga
     * dos veces (la pantalla de la falla y el arranque de la app podrian intentarlo a la vez).
     */
    suspend fun enviar(archivo: File, automatico: Boolean): Boolean = withContext(Dispatchers.IO) {
        val reclamado = File(archivo.parentFile, archivo.name + ENVIANDO)
        if (!archivo.renameTo(reclamado)) return@withContext false
        val j = runCatching { JSONObject(reclamado.readText()) }.getOrNull()
        if (j == null) {
            reclamado.delete()
            return@withContext false
        }
        j.remove(SOLO)
        j.put("automatico", automatico)
        if (!j.has("instalacion")) {
            // La app se cayo antes de leer su numero: se completa ahora (en la pantalla de la falla no se sabe).
            val id = DatosApp.instalacion
            if (id == null) {
                reclamado.renameTo(archivo)
                return@withContext false
            }
            j.put("instalacion", id)
        }
        val codigo = DatosApp.mandar("/fallas", j)?.codigo
        when {
            codigo != null && codigo in 200..299 -> {
                reclamado.delete()
                Timber.tag(TAG).d("Falla enviada")
                true
            }
            // El servidor no lo acepta tal cual: insistir no sirve.
            codigo == 400 || codigo == 413 || codigo == 415 -> {
                reclamado.delete()
                false
            }
            // Sin red, cupo del dia o servidor lleno: queda para despues.
            else -> {
                reclamado.renameTo(archivo)
                false
            }
        }
    }

    /** Al abrir la app: manda lo que quedo, si la persona ya vio el permiso y «Enviar fallos solos» sigue prendido. */
    suspend fun enviarPendientes(context: Context) = withContext(Dispatchers.IO) {
        val dir = carpeta(context)
        val ahora = System.currentTimeMillis()
        // Uno que quedo a medio mandar (la app se cerro en el envio) vuelve a la fila.
        dir.listFiles { f -> f.name.endsWith(ENVIANDO) && ahora - f.lastModified() > 10 * 60_000L }
            ?.forEach { it.renameTo(File(dir, it.name.removeSuffix(ENVIANDO))) }
        val pendientes = dir.listFiles { f -> f.name.endsWith(".json") }?.sortedBy { it.lastModified() }.orEmpty()
        pendientes.filter { ahora - it.lastModified() > TREINTA_DIAS_MS }.forEach { it.delete() }
        if (!DatosApp.puedeMandar || !DatosApp.permisos.fallas) return@withContext
        for (f in pendientes) if (f.exists()) enviar(f, automatico = true)
    }

    /** «Borrar mis datos»: tambien lo que estaba esperando en el telefono. */
    fun borrarPendientes(context: Context) {
        carpeta(context).listFiles()?.forEach { it.delete() }
    }
}
