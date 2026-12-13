package com.cglabs.lifemusic.comunidad

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.MainActivity
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.AguinaldoCodigoKey
import com.cglabs.lifemusic.constants.AvisosCerradosKey
import com.cglabs.lifemusic.constants.AvisosNotificadosKey
import com.cglabs.lifemusic.constants.AvisosPaqueteKey
import com.cglabs.lifemusic.constants.AvisosUltimaLecturaKey
import com.cglabs.lifemusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.TimeUnit

/** Un aviso del equipo, escrito por CG en la Sala. [enlace]: «pantalla:<nombre>», https://lifemusic.app/… o null. */
data class AvisoApp(
    val id: String,
    val titulo: String,
    val texto: String,
    /** novedad, evento, concurso o actualizacion. */
    val tipo: String,
    val enlace: String?,
    val desde: Long,
    val hasta: Long,
    /** «todos», «concurso» (quien se inscribio en el Aguinaldo) o «desde:<versionCode>». */
    val para: String,
    val notificar: Boolean,
)

/** Lo que da el servidor: los avisos vigentes, del mas nuevo al mas viejo, y los textos remotos. */
data class PaqueteAvisos(val hora: Long, val avisos: List<AvisoApp>, val textos: Map<String, String>)

/**
 * 2.2.0 · Canal de avisos (ficha docs/versiones/2.2.0/ficha-tecnica.md §3, pedido de CG del 04-12). CG escribe un
 * aviso en la Sala (lifemusic.app/equipo/avisos) y la app lo muestra sin sacar APK: una tarjeta arriba en Inicio, que
 * se cierra con la X y no vuelve, y si CG lo pide, UNA notificacion en el canal «Avisos de Life Music».
 *
 * La app solo LEE un JSON publico con cache de 5 minutos en el borde de Cloudflare (equipo/src/avisos.js): no manda
 * nada de nadie, por eso no necesita el permiso de la 2.2.0. Lee al ver Inicio (como mucho cada 15 minutos) y en su
 * propio trabajo de fondo cada 6 horas. No va dentro del comprobador de actualizaciones porque ese se apaga si la
 * persona desactiva «Buscar actualizaciones», y con el los avisos.
 *
 * El mismo paquete trae los «textos remotos»: frases de la app que CG cambia desde la Sala ([texto], [textoRemoto]).
 */
object AvisosApp {
    private const val TAG = "LifeMusicAvisos"
    const val CANAL = "avisos"
    /** Al ver Inicio no se pregunta mas seguido que esto: el servidor tiene 5 minutos de cache. */
    private const val ENTRE_LECTURAS_MS = 15 * 60_000L
    private const val MAX_AVISOS = 20
    private const val MAX_PAQUETE = 64_000
    /** Si llegan varios avisos nuevos a la vez, no mas de estas notificaciones. */
    private const val MAX_NOTIFICACIONES = 3
    private val TIPOS = setOf("novedad", "evento", "concurso", "actualizacion")
    private val HOSTS = setOf("lifemusic.app", "www.lifemusic.app")

    /** Las pantallas a las que puede llevar un aviso. Los mismos nombres que en la Sala (equipo/src/avisos.js). */
    val PANTALLAS = setOf("aguinaldo", "actualizar", "bandas", "mixed-editor", "ajustes")

    private val paquete = MutableStateFlow<PaqueteAvisos?>(null)
    private val textosRemotos = MutableStateFlow<Map<String, String>>(emptyMap())
    val textos: StateFlow<Map<String, String>> = textosRemotos
    private val candado = Mutex()
    @Volatile private var cargado = false

    private val cliente by lazy {
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    }

    // ─── Textos remotos ────────────────────────────────────────────────────

    /** El texto que CG puso en la Sala para [clave], o el de siempre si no hay (o si todavia no se sabe). */
    fun texto(clave: String, deSiempre: String): String = textosRemotos.value[clave]?.takeIf { it.isNotBlank() } ?: deSiempre

    /** Igual que [texto], pero se actualiza solo en pantalla si llega el paquete mientras se ve. */
    @Composable
    fun textoRemoto(clave: String, deSiempre: String): String {
        val t by textos.collectAsState()
        return t[clave]?.takeIf { it.isNotBlank() } ?: deSiempre
    }

    // ─── Lo que se ve ──────────────────────────────────────────────────────

    /** Los avisos que esta persona deberia ver ahora en Inicio: vigentes, para ella y sin cerrar. */
    fun visibles(context: Context): Flow<List<AvisoApp>> = combine(paquete, context.dataStore.data) { p, prefs ->
        val ahora = System.currentTimeMillis()
        val cerrados = ids(prefs[AvisosCerradosKey])
        p?.avisos.orEmpty().filter { it.id !in cerrados && paraEstaPersona(it, ahora, prefs) }
    }

    /** La X de la tarjeta: ese aviso no vuelve (ni su notificacion, si no habia salido). */
    suspend fun cerrar(context: Context, aviso: AvisoApp) {
        context.dataStore.edit {
            it[AvisosCerradosKey] = it[AvisosCerradosKey].orEmpty() + marca(aviso)
            it[AvisosNotificadosKey] = it[AvisosNotificadosKey].orEmpty() + marca(aviso)
        }
    }

    /** Al ver Inicio: carga lo guardado y, si hace mas de [ENTRE_LECTURAS_MS], pregunta al servidor. */
    suspend fun alVerInicio(context: Context) {
        cargarGuardado(context)
        val ultima = context.dataStore.data.first()[AvisosUltimaLecturaKey] ?: 0L
        if (System.currentTimeMillis() - ultima > ENTRE_LECTURAS_MS) leer(context, enPrimerPlano = true)
    }

    /** Al arrancar la app: lo ultimo que se supo, para que los textos remotos esten desde el principio, aun sin red. */
    suspend fun cargarGuardado(context: Context) {
        if (cargado) return
        cargado = true
        val guardado = context.dataStore.data.first()[AvisosPaqueteKey] ?: return
        if (paquete.value == null) leerPaquete(guardado)?.let(::poner)
    }

    // ─── Servidor ──────────────────────────────────────────────────────────

    /**
     * Pregunta al servidor y guarda el paquete. Con la app abierta ([enPrimerPlano]) los avisos nuevos se dan por
     * vistos sin notificar, porque ya salen en Inicio; desde el trabajo de fondo se notifican. Sin red, no pasa nada:
     * se queda lo guardado. Devuelve si pudo leer.
     */
    suspend fun leer(context: Context, enPrimerPlano: Boolean): Boolean = candado.withLock {
        val texto = bajar() ?: return false
        val p = leerPaquete(texto) ?: return false
        val ahora = System.currentTimeMillis()
        val prefs = context.dataStore.edit {
            it[AvisosPaqueteKey] = texto
            it[AvisosUltimaLecturaKey] = ahora
            it[AvisosCerradosKey] = sinVencidos(it[AvisosCerradosKey], ahora)
            it[AvisosNotificadosKey] = sinVencidos(it[AvisosNotificadosKey], ahora)
        }
        poner(p)
        cargado = true

        val yaAvisados = ids(prefs[AvisosNotificadosKey]) + ids(prefs[AvisosCerradosKey])
        val nuevos = p.avisos.filter { it.notificar && it.id !in yaAvisados && paraEstaPersona(it, ahora, prefs) }
        if (nuevos.isNotEmpty()) {
            if (!enPrimerPlano) nuevos.take(MAX_NOTIFICACIONES).forEach { notificar(context, it) }
            context.dataStore.edit { it[AvisosNotificadosKey] = it[AvisosNotificadosKey].orEmpty() + nuevos.map(::marca) }
        }
        true
    }

    private suspend fun bajar(): String? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(BuildConfig.AVISOS_URL)
                .header("Accept", "application/json")
                .header("User-Agent", "LifeMusic/${BuildConfig.VERSION_NAME}")
                .build()
            cliente.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                resp.body.string().takeIf { it.length <= MAX_PAQUETE && it.trimStart().startsWith("{") }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "no se pudo leer")
            null
        }
    }

    private fun poner(p: PaqueteAvisos) {
        paquete.value = p
        textosRemotos.value = p.textos
    }

    // ─── Reglas (puras, con pruebas en ComunidadTest) ──────────────────────

    /** Lee el JSON del servidor. Lo que no cuadre se descarta sin romper; un aviso con un enlace raro pierde el enlace. */
    fun leerPaquete(texto: String): PaqueteAvisos? = try {
        val j = JSONObject(texto)
        if (j.optInt("v") != 1) {
            null
        } else {
            val a = j.optJSONArray("avisos")
            val avisos = (0 until minOf(a?.length() ?: 0, MAX_AVISOS)).mapNotNull { i ->
                val o = a!!.optJSONObject(i) ?: return@mapNotNull null
                val id = if (o.isNull("id")) "" else o.optString("id")
                val titulo = if (o.isNull("titulo")) "" else o.optString("titulo").trim()
                val cuerpo = if (o.isNull("texto")) "" else o.optString("texto").trim()
                val desde = o.optLong("desde")
                val hasta = o.optLong("hasta")
                if (id.isEmpty() || id.length > 64 || titulo.isEmpty() || cuerpo.isEmpty() || hasta <= desde) return@mapNotNull null
                AvisoApp(
                    id = id,
                    titulo = titulo.take(60),
                    texto = cuerpo.take(280),
                    tipo = o.optString("tipo").takeIf { it in TIPOS } ?: "novedad",
                    enlace = if (o.isNull("enlace")) null else enlaceSeguro(o.optString("enlace")),
                    desde = desde,
                    hasta = hasta,
                    para = if (o.isNull("para")) "todos" else o.optString("para"),
                    notificar = o.optBoolean("notificar", false),
                )
            }
            val t = j.optJSONObject("textos")
            val textos = buildMap {
                t?.keys()?.forEach { k ->
                    if (!t.isNull(k)) t.optString(k).takeIf { it.isNotBlank() && it.length <= 400 }?.let { put(k, it) }
                }
            }
            PaqueteAvisos(j.optLong("hora"), avisos, textos)
        }
    } catch (e: Exception) {
        null
    }

    /** La app vuelve a revisar el enlace: solo una pantalla conocida o https://lifemusic.app. Si no, sin enlace. */
    fun enlaceSeguro(v: String?): String? {
        val t = v?.trim().orEmpty()
        if (t.startsWith("pantalla:")) return t.takeIf { it.removePrefix("pantalla:") in PANTALLAS }
        if (!t.startsWith("https://") || t.length > 300) return null
        val host = t.removePrefix("https://").substringBefore('/').substringBefore('?').substringBefore('#').lowercase()
        return t.takeIf { host in HOSTS }
    }

    /** «todos», «concurso» (inscrita en el Aguinaldo) o «desde:N» (esta app es la N o mas nueva). Lo demas, no. */
    fun esPara(para: String, versionCode: Int, enConcurso: Boolean): Boolean = when {
        para == "todos" -> true
        para == "concurso" -> enConcurso
        para.startsWith("desde:") -> para.removePrefix("desde:").toIntOrNull()?.let { versionCode >= it } ?: false
        else -> false
    }

    /** El paquete puede tener horas: la app vuelve a mirar las fechas con su propio reloj. */
    fun vigente(a: AvisoApp, ahora: Long): Boolean = ahora >= a.desde && ahora < a.hasta

    private fun paraEstaPersona(a: AvisoApp, ahora: Long, prefs: Preferences): Boolean =
        vigente(a, ahora) && esPara(a.para, BuildConfig.VERSION_CODE, prefs[AguinaldoCodigoKey] != null)

    private fun marca(a: AvisoApp) = "${a.id}|${a.hasta}"

    fun ids(marcas: Set<String>?): Set<String> = marcas.orEmpty().mapTo(HashSet()) { it.substringBefore('|') }

    /** Se olvida lo vencido, para que la lista no crezca para siempre. */
    fun sinVencidos(marcas: Set<String>?, ahora: Long): Set<String> =
        marcas.orEmpty().filterTo(HashSet()) { (it.substringAfter('|', "").toLongOrNull() ?: 0L) > ahora }

    // ─── Abrir ─────────────────────────────────────────────────────────────

    /**
     * A que ruta de la app lleva «pantalla:<nombre>». El Mixed Editor no tiene pantalla propia: con algo sonando se
     * abre su mesa; si no, la Biblioteca, que es donde se elige que mezclar.
     */
    fun rutaDePantalla(enlace: String, sonando: Boolean): String? = when (enlace.removePrefix("pantalla:")) {
        "aguinaldo" -> "aguinaldo"
        "actualizar" -> "update"
        "bandas" -> "bandas"
        "mixed-editor" -> if (sonando) "mixed/mesa" else "library"
        "ajustes" -> "settings"
        else -> null
    }

    /** El texto del boton de la tarjeta, el mismo de la vista previa de la Sala. null = sin boton. */
    fun textoDelBoton(enlace: String?): String? = when {
        enlace == null -> null
        enlace.startsWith("https://") -> "Abrir"
        else -> when (enlace.removePrefix("pantalla:")) {
            "aguinaldo" -> "El Aguinaldo"
            "actualizar" -> "Actualizar la app"
            "bandas" -> "Bandas"
            "mixed-editor" -> "Mixed Editor"
            "ajustes" -> "Ajustes"
            else -> null
        }
    }

    /** Abre un enlace web de un aviso. Los de lifemusic.app/i/… o /banda/… los vuelve a recibir la app. */
    fun abrirWeb(context: Context, enlace: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Timber.tag(TAG).w(it, "no se pudo abrir %s", enlace) }
    }

    // ─── Notificacion ──────────────────────────────────────────────────────

    private fun notificar(context: Context, a: AvisoApp) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CANAL, context.getString(R.string.avisos_canal), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.avisos_canal_descripcion)
                },
            )
        }
        // Al tocarla abre la app; si el aviso trae enlace, va ahi (MainActivity.ACTION_AVISO).
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_AVISO
            putExtra(MainActivity.EXTRA_ENLACE_AVISO, a.enlace)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val numero = 2_000 + (a.id.hashCode() and 0x7fff)
        val pendiente = PendingIntent.getActivity(context, numero, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_stat_lifemusic)
            .setContentTitle(a.titulo)
            .setContentText(a.texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(a.texto))
            .setContentIntent(pendiente)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(numero, notificacion) }
    }
}

/** Lee los avisos cada 6 horas, aunque la app no se abra, para que la notificacion llegue a tiempo. */
class LectorDeAvisos(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // Si la app esta abierta (p. ej. la primera vuelta, que corre enseguida al programarse), el aviso ya sale en
        // Inicio: no se notifica encima.
        val abierta = withContext(Dispatchers.Main) {
            ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        // Sin red o con el servidor caido no se reintenta enseguida: la proxima vuelta es en 6 horas, o al abrir.
        AvisosApp.leer(applicationContext, enPrimerPlano = abierta)
        return Result.success()
    }

    companion object {
        private const val NOMBRE = "leer_avisos"

        /** Idempotente: si ya esta programado, no le reinicia el reloj. */
        fun programar(context: Context) {
            val peticion = PeriodicWorkRequestBuilder<LectorDeAvisos>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.UPDATE, peticion)
        }
    }
}
