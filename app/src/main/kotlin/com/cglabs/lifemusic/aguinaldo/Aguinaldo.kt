package com.cglabs.lifemusic.aguinaldo

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.datastore.preferences.core.edit
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.comunidad.ComunidadApi
import com.cglabs.lifemusic.constants.AguinaldoApodoKey
import com.cglabs.lifemusic.constants.AguinaldoCodigoKey
import com.cglabs.lifemusic.constants.AguinaldoIdKey
import com.cglabs.lifemusic.constants.AguinaldoInvitacionKey
import com.cglabs.lifemusic.constants.AguinaldoNuevoKey
import com.cglabs.lifemusic.constants.AguinaldoSecretoKey
import com.cglabs.lifemusic.constants.AguinaldoUltimoEnvioKey
import com.cglabs.lifemusic.db.MusicDatabase
import com.cglabs.lifemusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Una etapa del Aguinaldo: inscripcion, ronda 1, semifinal o final. Fechas en milisegundos. */
data class EtapaAguinaldo(val id: String, val desde: Long, val hasta: Long, val pasan: Int?)

/** Una fila del arbol: solo apodo y luces. */
data class FilaAguinaldo(val puesto: Int, val apodo: String, val luces: Int)

/** Lo publico del Aguinaldo. */
data class EstadoAguinaldo(
    /** Las luces de la comunidad (el mayor entre descargas y el numero que sube CG). Nunca se dice «descargas». */
    val luces: Int,
    val metaLuces: Int,
    val etapas: List<EtapaAguinaldo>,
    /** "antes", "inscripcion", "ronda1", "semifinal", "final" o "terminado". */
    val actual: String,
    val tabla: List<FilaAguinaldo>,
    val participantes: Int,
    val ganadores: List<FilaAguinaldo>,
)

/** Un invitado de la persona, sin nombre: si ya prendio su luz o cuanto le falta. */
data class InvitadoAguinaldo(val activo: Boolean, val minutos: Int, val dias: Int)

/** Lo de la persona inscrita. */
data class MiAguinaldo(
    val apodo: String,
    val codigo: String,
    val link: String,
    val descalificado: Boolean,
    val etapa: String,
    val sigue: Boolean,
    val puesto: Int?,
    val luces: Int,
    val activos: Int,
    val espera: Int,
    val invitados: List<InvitadoAguinaldo>,
    val misiones: Set<String>,
)

/** Resultado de inscribirse: el codigo o el motivo con nombre que da el servidor. null = sin red. */
data class InscripcionAguinaldo(val ok: Boolean, val codigo: String? = null, val error: String? = null)

/**
 * 2.1.1 · El Aguinaldo de Life Music (concurso navideño, 16 al 29 de noviembre). «Cada amigo que invitas prende una
 * luz». Bases y plan: docs/versiones/2.1.1/concurso-navideno.md. Maqueta: Brand/maquetas/2026-11-14-aguinaldo.
 *
 * El servidor es el Worker lifemusic-comunidad (rutas /concurso/...): el decide etapas, puntos y quien pasa. La app
 * solo inscribe, manda los minutos escuchados por dia, avisa las misiones y confirma invitaciones.
 */
/** Una playlist de la mision navideña: su id de YouTube Music, su nombre y de que va. */
data class PlaylistNavidena(val id: String, val nombre: String, val estilo: String)

object Aguinaldo {
    val ZONA: ZoneId = ZoneId.of("America/Bogota")
    // Reanudado por CG el 30-11: del 2 al 10 de diciembre. Solo valen sin red; con red manda el servidor.
    val INICIO: LocalDate = LocalDate.of(2026, 12, 2)
    val FIN: LocalDate = LocalDate.of(2026, 12, 10)
    const val LINK = "https://lifemusic.app/i/"
    // El saldo (CG, 01-12): 6.000 pesos por cada amigo que confirma el codigo, hasta 200.000 por persona.
    // Regla nueva (CG, 02-12): lo cobra todo el que junte 5 amigos o mas, llegue o no a la final, al terminar el
    // concurso. La misma cuenta que la Sala (web/equipo/equipo.js) y las bases (web/aguinaldo).
    const val SALDO_POR_AMIGO = 6_000
    const val SALDO_TOPE = 200_000
    const val SALDO_MINIMO_AMIGOS = 5
    fun saldo(activos: Int): Int = (activos.coerceAtLeast(0) * SALDO_POR_AMIGO).coerceAtMost(SALDO_TOPE)
    const val MISION_MEZCLA = "mezcla"
    const val MISION_BANDA = "banda"
    const val MISION_LETRA = "letra"
    const val MISION_NAVIDENA = "navidena"
    const val MISION_CALIFICAR = "calificar"

    /**
     * La mision navideña (CG, 01-12): escuchar canciones de estas playlists. Son las mas escuchadas de YouTube Music
     * (las RDCLAK son las oficiales de YouTube Music; la de parranda es de la comunidad, con 11 millones de vistas),
     * buscadas el 01-12-2026. Cuenta cualquier cancion de ellas, la pongas desde la playlist o desde donde sea.
     */
    val PLAYLISTS_NAVIDENAS = listOf(
        PlaylistNavidena("RDCLAK5uy_mMQEbpd9MFKL22ORxd4kzgKWcXTDnCxNE", "Fiesta Navideña", "Para la fiesta, en español"),
        PlaylistNavidena("RDCLAK5uy_n9YD4tLR8JkS5pwQOOHnsBYY1OvB06D3E", "Navidad Tropical", "Salsa y merengue para bailar"),
        PlaylistNavidena("PL8_l3esVYBzV6k-MkUNQWg6zVCSr8FNKQ", "Clásicos de la parranda decembrina", "La de diciembre en Colombia"),
        PlaylistNavidena("RDCLAK5uy_l-R6UY6WVClzY3sAXA1BD5-pXNgUq0In0", "Éxitos Navideños en Español", "Villancicos y clásicos"),
        PlaylistNavidena("RDCLAK5uy_kOeihDkxwRjMxrIyvzrY3K-iUiWeaxZhY", "Éxitos Navideños", "Los hits en inglés"),
        PlaylistNavidena("RDCLAK5uy_l39bpxtMK-nGlOep-fF0yW_rFTdG0P5Ig", "Navidad clásica", "Los de siempre, en inglés"),
    )
    /** Canciones distintas de esas playlists, escuchadas en un mismo dia, para cumplir la mision. */
    const val NAVIDENAS_PARA_MISION = 5
    private const val NAVIDENA_MINIMO_MS = 30_000L
    @Volatile private var cancionesNavidenas: Set<String>? = null
    @Volatile private var navidenaEnviadaEl: LocalDate? = null

    private const val TAG = "LifeMusicAguinaldo"
    private const val ENTRE_ENVIOS_MS = 2 * 60_000L
    private val CODIGO = Regex("[2-9A-HJ-NP-Z]{6}")
    private val HOSTS = setOf("lifemusic.app", "www.lifemusic.app", "lifemusic.pages.dev")
    private val JSON = "application/json; charset=utf-8".toMediaType()
    private val candado = Mutex()

    /** El codigo que llego por el enlace lifemusic.app/i/CODIGO (lo muestra la invitacion del primer arranque). */
    val codigoPendiente = MutableStateFlow<String?>(null)

    // ─── Fechas ────────────────────────────────────────────────────────────

    /**
     * Lo ultimo que dijo el servidor: si hay una etapa en curso y desde que dia cuenta la escucha. Manda el servidor,
     * porque CG corrige las fechas sin tocar la app (p. ej. el ensayo de los probadores, que abrio el 14-11). Mientras
     * no se sepa (sin red), valen las fechas fijas.
     */
    private val abiertoEnServidor = MutableStateFlow<Boolean?>(null)
    @Volatile private var inicioEnServidor: LocalDate? = null

    /** Del 16 al 29 de noviembre, en Colombia, o lo que diga el servidor. Fuera de eso no se manda nada. */
    fun enCurso(hoy: LocalDate = LocalDate.now(ZONA)): Boolean =
        abiertoEnServidor.value ?: (!hoy.isBefore(INICIO) && !hoy.isAfter(FIN))

    /** Si no se sabe todavia, le pregunta al servidor (una vez por arranque basta: estado() lo deja anotado). */
    private suspend fun enCursoSegunServidor(): Boolean {
        if (abiertoEnServidor.value == null) estado()
        return enCurso()
    }

    /**
     * El bombillo de Inicio: con una etapa abierta, y tambien en los [CUENTA_REGRESIVA_MS] antes de empezar, para que
     * quien actualiza vea cuanto falta (CG, 30-11). Lo decide el servidor: con las fechas en 2099 (pausa) no sale.
     */
    private val bombillo = MutableStateFlow(false)
    val bombilloVisible: StateFlow<Boolean> = bombillo
    fun visible(): Boolean = bombillo.value
    private const val CUENTA_REGRESIVA_MS = 3 * 24 * 60 * 60_000L
    @Volatile private var ultimaConsulta = 0L

    /** Al mostrar Inicio: le pregunta al servidor si hace mas de 10 minutos que no se sabe nada. */
    suspend fun alVerInicio() {
        if (System.currentTimeMillis() - ultimaConsulta > 10 * 60_000L) estado()
    }

    // ─── Enlaces y codigos ─────────────────────────────────────────────────

    /** lifemusic.app/i/CODIGO -> CODIGO; cualquier otro enlace -> null. */
    fun codigoDeEnlace(uri: Uri): String? {
        if (uri.host?.lowercase() !in HOSTS || uri.pathSegments.firstOrNull() != "i") return null
        return uri.pathSegments.getOrNull(1)?.uppercase()?.takeIf { CODIGO.matches(it) }
    }

    /** Del portapapeles: el enlace completo, o el codigo solo. Nada mas, para no confundir otra palabra. */
    fun codigoDeTexto(texto: String?): String? {
        val t = texto?.trim() ?: return null
        Regex("lifemusic\\.app/i/([2-9A-Za-z]{6})").find(t)?.let { m ->
            return m.groupValues[1].uppercase().takeIf { CODIGO.matches(it) }
        }
        return t.uppercase().takeIf { t.length == 6 && CODIGO.matches(it) }
    }

    // ─── Identidad de este telefono ────────────────────────────────────────

    /** Huella del aparato (sha256): un telefono, un participante y un invitado. Nunca sale el ANDROID_ID. */
    @SuppressLint("HardwareIds")
    fun aparato(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        return sha256("lifemusic-aguinaldo:" + androidId + ":" + context.packageName)
    }

    private fun sha256(texto: String): String =
        MessageDigest.getInstance("SHA-256").digest(texto.toByteArray()).joinToString("") { "%02x".format(it) }

    private suspend fun credenciales(context: Context): Pair<String, String> {
        val p = context.dataStore.data.first()
        val id = p[AguinaldoIdKey]
        val secreto = p[AguinaldoSecretoKey]
        if (id != null && secreto != null) return id to secreto
        val nuevoId = UUID.randomUUID().toString()
        val nuevoSecreto = ByteArray(32).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        context.dataStore.edit {
            it[AguinaldoIdKey] = nuevoId
            it[AguinaldoSecretoKey] = nuevoSecreto
        }
        return nuevoId to nuevoSecreto
    }

    /** El codigo propio si la persona ya se inscribio. */
    fun codigo(context: Context): Flow<String?> = context.dataStore.data.map { it[AguinaldoCodigoKey] }

    /** La primera vez que se abre la app en este telefono (instalacion nueva): podra confirmar una invitacion. */
    suspend fun marcarInstalacionNueva(context: Context) {
        context.dataStore.edit { it[AguinaldoNuevoKey] = true }
    }

    /** Si hay que preguntar «¿Te invito alguien?»: instalacion nueva, sin decidir y con el concurso en curso. */
    fun debePreguntar(context: Context): Flow<Boolean> = combine(context.dataStore.data, abiertoEnServidor) { p, _ ->
        p[AguinaldoNuevoKey] == true && p[AguinaldoInvitacionKey].isNullOrEmpty() && p[AguinaldoCodigoKey] == null && enCurso()
    }

    // ─── Servidor ──────────────────────────────────────────────────────────

    private val cliente by lazy {
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    }

    private suspend fun pedir(ruta: String, cuerpo: JSONObject? = null): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(ComunidadApi.SERVIDOR + ruta)
                .header("Accept", "application/json")
                .header("User-Agent", "LifeMusic/${BuildConfig.VERSION_NAME}")
                .apply { if (cuerpo != null) post(cuerpo.toString().toRequestBody(JSON)) }
                .build()
            cliente.newCall(req).execute().use { resp ->
                val texto = resp.body.string()
                if (!texto.trimStart().startsWith("{")) return@withContext null
                JSONObject(texto)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "%s fallo", ruta)
            null
        }
    }

    private fun filas(j: JSONObject?, clave: String): List<FilaAguinaldo> {
        val a = j?.optJSONArray(clave) ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { FilaAguinaldo(it.optInt("puesto"), it.optString("apodo"), it.optInt("puntos")) }
        }
    }

    suspend fun estado(): EstadoAguinaldo? {
        val j = pedir("/concurso/estado") ?: return null
        if (!j.has("etapas")) return null
        val e = j.optJSONArray("etapas")
        val etapas = (0 until (e?.length() ?: 0)).mapNotNull { i ->
            val o = e!!.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                EtapaAguinaldo(
                    id = o.optString("id"),
                    desde = java.time.OffsetDateTime.parse(o.optString("desde")).toInstant().toEpochMilli(),
                    hasta = java.time.OffsetDateTime.parse(o.optString("hasta")).toInstant().toEpochMilli(),
                    pasan = if (o.isNull("pasan")) null else o.optInt("pasan"),
                )
            }.getOrNull()
        }
        val actual = j.optString("actual", "antes")
        abiertoEnServidor.value = etapas.any { it.id == actual }
        ultimaConsulta = System.currentTimeMillis()
        val primera = etapas.minByOrNull { it.desde }?.desde
        bombillo.value = etapas.any { it.id == actual } ||
            (actual == "antes" && primera != null && primera - ultimaConsulta in 0..CUENTA_REGRESIVA_MS)
        inicioEnServidor = etapas.minByOrNull { it.desde }?.let { java.time.Instant.ofEpochMilli(it.desde).atZone(ZONA).toLocalDate() }
        return EstadoAguinaldo(
            luces = j.optInt("luces"),
            metaLuces = j.optInt("metaLuces", 10_000),
            etapas = etapas,
            actual = actual,
            tabla = filas(j, "tabla"),
            participantes = j.optInt("participantes"),
            ganadores = filas(j, "ganadores"),
        )
    }

    suspend fun inscribirse(context: Context, apodo: String, nombre: String, correo: String): InscripcionAguinaldo? {
        val (id, secreto) = credenciales(context)
        val j = pedir(
            "/concurso/inscribirse",
            JSONObject().put("id", id).put("secreto", secreto).put("apodo", apodo.trim()).put("nombre", nombre.trim())
                .put("correo", correo.trim()).put("mayor", true).put("acepta", true).put("aparato", aparato(context)),
        ) ?: return null
        val codigo = j.optString("codigo").takeIf { it.isNotEmpty() }
        if (j.optBoolean("ok") && codigo != null) {
            context.dataStore.edit {
                it[AguinaldoCodigoKey] = codigo
                it[AguinaldoApodoKey] = apodo.trim()
            }
            return InscripcionAguinaldo(true, codigo)
        }
        return InscripcionAguinaldo(false, error = j.optString("error").ifEmpty { "error" })
    }

    suspend fun miEstado(context: Context): MiAguinaldo? {
        val p = context.dataStore.data.first()
        val id = p[AguinaldoIdKey] ?: return null
        val secreto = p[AguinaldoSecretoKey] ?: return null
        if (p[AguinaldoCodigoKey] == null) return null
        val j = pedir("/concurso/mi-estado", JSONObject().put("id", id).put("secreto", secreto)) ?: return null
        if (!j.optBoolean("ok")) {
            // El servidor ya no la conoce (p. ej. se borraron los datos del ensayo): que pueda inscribirse de nuevo.
            if (j.optString("error") == "no-inscrito") context.dataStore.edit {
                it.remove(AguinaldoCodigoKey)
                it.remove(AguinaldoApodoKey)
            }
            return null
        }
        val inv = j.optJSONObject("invitados")
        val lista = j.optJSONArray("invitadosLista")
        val mis = j.optJSONArray("misiones")
        return MiAguinaldo(
            apodo = j.optString("apodo"),
            codigo = j.optString("codigo"),
            link = j.optString("link"),
            descalificado = j.optBoolean("descalificado"),
            etapa = j.optString("etapa", "ronda1"),
            sigue = j.optBoolean("sigue", true),
            puesto = if (j.isNull("puesto")) null else j.optInt("puesto"),
            luces = j.optInt("puntos"),
            activos = inv?.optInt("activos") ?: 0,
            espera = inv?.optInt("espera") ?: 0,
            invitados = (0 until (lista?.length() ?: 0)).mapNotNull { i ->
                lista!!.optJSONObject(i)?.let { InvitadoAguinaldo(it.optBoolean("activo"), it.optInt("minutos"), it.optInt("dias")) }
            },
            misiones = (0 until (mis?.length() ?: 0)).map { mis!!.optString(it) }.toSet(),
        )
    }

    /** El telefono invitado confirma el codigo. Devuelve null si salio bien, o el motivo. */
    suspend fun confirmarInvitacion(context: Context, codigo: String): String? {
        val nuevo = context.dataStore.data.first()[AguinaldoNuevoKey] == true
        val j = pedir(
            "/concurso/invitacion",
            JSONObject().put("aparato", aparato(context)).put("codigo", codigo.uppercase()).put("nuevo", nuevo),
        ) ?: return "red"
        if (j.optBoolean("ok") || j.optString("error") == "ya-invitado") {
            context.dataStore.edit { it[AguinaldoInvitacionKey] = "confirmada:" + codigo.uppercase() }
            return null
        }
        return j.optString("error").ifEmpty { "error" }
    }

    suspend fun rechazarInvitacion(context: Context) {
        context.dataStore.edit { it[AguinaldoInvitacionKey] = "no" }
    }

    /** Una mision cumplida (mezclar, Banda, letra, mezcla navidena, calificar). Solo si la persona esta inscrita. */
    suspend fun mision(context: Context, tipo: String) {
        runCatching {
            if (!enCursoSegunServidor()) return
            val p = context.dataStore.data.first()
            val id = p[AguinaldoIdKey] ?: return
            val secreto = p[AguinaldoSecretoKey] ?: return
            if (p[AguinaldoCodigoKey] == null) return
            pedir("/concurso/evento", JSONObject().put("id", id).put("secreto", secreto).put("tipo", tipo))
        }
    }

    /** Las canciones de las playlists navideñas (la primera pagina de cada una), pedidas una vez por arranque. */
    private suspend fun cancionesNavidenas(): Set<String> {
        cancionesNavidenas?.let { return it }
        val ids = HashSet<String>()
        for (lista in PLAYLISTS_NAVIDENAS) {
            com.music.innertube.YouTube.playlist(lista.id).getOrNull()?.songs?.forEach { ids.add(it.id) }
        }
        if (ids.isNotEmpty()) cancionesNavidenas = ids
        return ids
    }

    /** Cuantas canciones navideñas distintas lleva hoy (30 s o mas cada una). Para la pantalla y para la mision. */
    suspend fun navidenasDeHoy(database: MusicDatabase): Int {
        val hoy = LocalDate.now(ZONA)
        val desde = hoy.atStartOfDay(ZONA).toInstant().toEpochMilli()
        val hasta = hoy.plusDays(1).atStartOfDay(ZONA).toInstant().toEpochMilli() - 1
        val navidenas = cancionesNavidenas()
        if (navidenas.isEmpty()) return 0
        return database.cancionesEscuchadasEntre(desde, hasta, NAVIDENA_MINIMO_MS).count { it in navidenas }
    }

    /** Con [NAVIDENAS_PARA_MISION] canciones navideñas en el dia, avisa la mision (el servidor la cuenta una vez por ronda). */
    private suspend fun revisarNavidena(context: Context, database: MusicDatabase) {
        val hoy = LocalDate.now(ZONA)
        if (navidenaEnviadaEl == hoy) return
        if (navidenasDeHoy(database) >= NAVIDENAS_PARA_MISION) {
            mision(context, MISION_NAVIDENA)
            navidenaEnviadaEl = hoy
        }
    }

    /** Minutos escuchados por dia (dia de Colombia), desde el primer dia del concurso (segun el servidor) hasta hoy. */
    suspend fun minutosPorDia(database: MusicDatabase): Map<String, Int> {
        val hoy = LocalDate.now(ZONA)
        val ultimo = if (hoy.isAfter(FIN)) FIN else hoy
        val resultado = LinkedHashMap<String, Int>()
        var dia = maxOf(inicioEnServidor ?: INICIO, ultimo.minusDays(6))
        while (!dia.isAfter(ultimo)) {
            val desde = dia.atStartOfDay(ZONA).toInstant().toEpochMilli()
            val hasta = dia.plusDays(1).atStartOfDay(ZONA).toInstant().toEpochMilli() - 1
            val ms = database.getTotalPlayTimeInRange(desde, hasta).first() ?: 0L
            resultado[dia.toString()] = (ms / 60_000L).toInt().coerceIn(0, 1440)
            dia = dia.plusDays(1)
        }
        return resultado
    }

    /**
     * Manda los minutos por dia de quien esta inscrito, para sus luces. Como mucho cada 2 minutos (o ya, con [forzar]).
     * Nunca rompe nada si falla.
     */
    suspend fun sincronizar(context: Context, database: MusicDatabase, forzar: Boolean = false) {
        runCatching {
            if (!enCursoSegunServidor()) return
            candado.withLock {
                val p = context.dataStore.data.first()
                // Desde el 30-11 la luz del amigo se prende al confirmar el codigo: un telefono invitado ya no manda
                // sus minutos. Solo manda quien esta inscrito (asi lo dice la politica de privacidad).
                val inscrito = p[AguinaldoCodigoKey] != null
                if (!inscrito) return
                val ahora = System.currentTimeMillis()
                if (!forzar && ahora - (p[AguinaldoUltimoEnvioKey] ?: 0L) < ENTRE_ENVIOS_MS) return
                val dias = JSONObject()
                minutosPorDia(database).forEach { (d, m) -> if (m > 0) dias.put(d, m) }
                if (dias.length() == 0) return
                val cuerpo = JSONObject().put("aparato", aparato(context)).put("dias", dias)
                if (inscrito) cuerpo.put("id", p[AguinaldoIdKey]).put("secreto", p[AguinaldoSecretoKey])
                if (pedir("/concurso/escucha", cuerpo)?.optBoolean("ok") == true) {
                    context.dataStore.edit { it[AguinaldoUltimoEnvioKey] = ahora }
                }
                revisarNavidena(context, database)
            }
        }.onFailure { Timber.tag(TAG).w(it, "sincronizar") }
    }
}
