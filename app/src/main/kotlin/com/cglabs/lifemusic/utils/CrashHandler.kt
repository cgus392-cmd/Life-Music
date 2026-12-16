

package com.cglabs.lifemusic.utils

import android.content.Context
import android.content.Intent
import android.os.Build
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.ui.screens.CrashActivity
import timber.log.Timber
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class CrashHandler private constructor(
    private val applicationContext: Context
) : Thread.UncaughtExceptionHandler {

    private val defaultHandler: Thread.UncaughtExceptionHandler? =
        Thread.getDefaultUncaughtExceptionHandler()

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && throwable is android.app.ForegroundServiceStartNotAllowedException) {
            Timber.e(throwable, "Suppressed ForegroundServiceStartNotAllowedException in CrashHandler")
            if (thread == android.os.Looper.getMainLooper().thread) {
                while (true) {
                    try {
                        android.os.Looper.loop()
                    } catch (e: Throwable) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                            Timber.e(e, "Suppressed another ForegroundServiceStartNotAllowedException in CrashHandler")
                        } else {
                            uncaughtException(thread, e)
                            break
                        }
                    }
                }
                return
            }
            return
        }

        // 14-12 · Parche de Echo 1690396c (#926): si la conexión se cae a mitad de una petición en un hilo de fondo
        // (cambio de wifi a datos, o el sistema cortando la red), esa petición ya falló y el resto de la app sigue bien.
        // No hay por qué cerrar la app.
        if (thread != android.os.Looper.getMainLooper().thread && esFallaDeRed(throwable)) {
            Timber.w(throwable, "Falla de red sin atrapar en el hilo ${thread.name}: no se cierra la app")
            return
        }

        try {
            val crashLog = buildCrashLog(throwable)
            Timber.e(throwable, "App crashed")
            // 2.2.0 · El reporte para CG LABS, limpio y en un archivo: la pantalla de la falla lo manda (sola o con
            // su boton) y, si no sale, se manda al abrir la app otra vez (comunidad/ReporteDeFallas.kt).
            val reporte = if (BuildConfig.ES_CARRO) null else com.cglabs.lifemusic.comunidad.ReporteDeFallas.guardar(applicationContext, throwable)

            val intent = Intent(applicationContext, CrashActivity::class.java).apply {
                putExtra(EXTRA_CRASH_LOG, crashLog)
                reporte?.let { putExtra(EXTRA_REPORTE, it.absolutePath) }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            applicationContext.startActivity(intent)
            
            
            android.os.Process.killProcess(android.os.Process.myPid())
            exitProcess(1)
        } catch (e: Exception) {
            
            Timber.e(e, "Error handling crash")
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    /** ¿La falla, o alguna de sus causas, es de la conexión? Recorre la cadena sin quedarse en un ciclo. */
    private fun esFallaDeRed(throwable: Throwable): Boolean {
        val vistas = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Throwable, Boolean>())
        var actual: Throwable? = throwable
        while (actual != null && vistas.add(actual)) {
            if (
                actual is java.net.SocketException ||
                actual is java.net.SocketTimeoutException ||
                actual is java.net.UnknownHostException ||
                actual is javax.net.ssl.SSLException
            ) {
                return true
            }
            actual = actual.cause
        }
        return false
    }

    private fun buildCrashLog(throwable: Throwable): String {
        val stackTrace = StringWriter().apply {
            throwable.printStackTrace(PrintWriter(this))
        }.toString()

        return buildString {
            appendLine("Life Music Crash Report")
            appendLine("=".repeat(50))
            appendLine()
            appendLine("Manufacturer: ${Build.MANUFACTURER}")
            appendLine("Device: ${Build.MODEL}")
            appendLine("Android version: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine()
            appendLine("=".repeat(50))
            appendLine("Stacktrace:")
            appendLine("=".repeat(50))
            appendLine()
            append(stackTrace)
        }
    }

    companion object {
        const val EXTRA_CRASH_LOG = "crash_log"
        const val EXTRA_REPORTE = "reporte_falla"

        fun install(context: Context) {
            val handler = CrashHandler(context.applicationContext)
            Thread.setDefaultUncaughtExceptionHandler(handler)
            Timber.d("CrashHandler installed")
        }
    }
}
