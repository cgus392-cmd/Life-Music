package com.cglabs.lifemusic.utils

import java.io.File

/**
 * 2.1.1 · Bloque 1 del blindaje de los «me gusta» (14-11-2026, docs/versiones/2.1.1/sync-me-gusta.md).
 *
 * La bandeja guarda en el telefono cada «me gusta» o «ya no me gusta» que la persona toca, hasta que YouTube lo
 * confirma, y 30 minutos mas despues. Sirve para dos cosas:
 *  - que un envio que falla no se pierda (se reintenta, tambien despues de cerrar la app);
 *  - que la sincronizacion no pise lo que la persona acaba de hacer («respeto»): si YouTube todavia no lo refleja,
 *    la app no le quita el «me gusta» ni le vuelve a poner el que quito.
 *
 * Una linea por cancion: id|1 o 0|tocadoEn|confirmadoEn o 0|intentos. Solo el ultimo cambio de cada cancion.
 */
internal class BandejaMeGusta(carpeta: File) {
    data class Cambio(
        val id: String,
        val meGusta: Boolean,
        val tocadoEn: Long,
        val confirmadoEn: Long?,
        val intentos: Int,
    )

    private val archivo = File(carpeta, "sync/me_gusta_bandeja.txt")
    private val cambios = LinkedHashMap<String, Cambio>()

    init {
        runCatching {
            if (archivo.exists()) {
                archivo.readLines().forEach { linea ->
                    val p = linea.split('|')
                    if (p.size >= 5 && p[0].isNotBlank()) {
                        cambios[p[0]] = Cambio(
                            id = p[0],
                            meGusta = p[1] == "1",
                            tocadoEn = p[2].toLongOrNull() ?: 0L,
                            confirmadoEn = p[3].toLongOrNull()?.takeIf { it > 0L },
                            intentos = p[4].toIntOrNull() ?: 0,
                        )
                    }
                }
            }
        }
    }

    @Synchronized
    fun anotar(id: String, meGusta: Boolean, ahora: Long) {
        cambios.remove(id)
        cambios[id] = Cambio(id, meGusta, ahora, confirmadoEn = null, intentos = 0)
        guardar()
    }

    /** Lo que la persona quiere hoy de esa cancion, si todavia falta que YouTube lo confirme. */
    @Synchronized
    fun pendiente(id: String): Cambio? = cambios[id]?.takeIf { it.confirmadoEn == null }

    @Synchronized
    fun pendientes(): List<Cambio> = cambios.values.filter { it.confirmadoEn == null }

    /** YouTube acepto [meGusta]. Si entre tanto la persona cambio de idea, no se confirma (falta subir lo nuevo). */
    @Synchronized
    fun confirmar(id: String, meGusta: Boolean, ahora: Long): Boolean {
        val c = cambios[id] ?: return false
        if (c.meGusta != meGusta || c.confirmadoEn != null) return false
        cambios[id] = c.copy(confirmadoEn = ahora)
        guardar()
        return true
    }

    @Synchronized
    fun fallo(id: String): Int {
        val c = cambios[id] ?: return 0
        val n = c.intentos + 1
        cambios[id] = c.copy(intentos = n)
        guardar()
        return n
    }

    /**
     * Si la sincronizacion debe dejar quieta esa cancion: el cambio esta pendiente, o se confirmo hace menos de
     * [RESPETO_MS]. Devuelve lo que la persona quiere (true = me gusta), o null si se puede sincronizar normal.
     */
    @Synchronized
    fun respeto(id: String, ahora: Long): Boolean? {
        val c = cambios[id] ?: return null
        val vigente = c.confirmadoEn == null || ahora - c.confirmadoEn < RESPETO_MS
        return if (vigente) c.meGusta else null
    }

    /** Quita lo confirmado hace mas de [RESPETO_MS]: ya no hace falta recordarlo. */
    @Synchronized
    fun limpiar(ahora: Long) {
        val antes = cambios.size
        cambios.values.removeAll { it.confirmadoEn != null && ahora - it.confirmadoEn >= RESPETO_MS }
        if (cambios.size != antes) guardar()
    }

    @Synchronized
    fun tamano(): Int = cambios.size

    private fun guardar() {
        runCatching {
            archivo.parentFile?.mkdirs()
            archivo.writeText(
                cambios.values.joinToString("\n") {
                    "${it.id}|${if (it.meGusta) 1 else 0}|${it.tocadoEn}|${it.confirmadoEn ?: 0}|${it.intentos}"
                },
            )
        }
    }

    companion object {
        const val RESPETO_MS = 30 * 60_000L

        /** Espera antes de cada reintento: 15 s, 1 min, 5 min y luego cada 15 min. */
        fun esperaDeReintento(intentos: Int): Long = when (intentos) {
            1 -> 15_000L
            2 -> 60_000L
            3 -> 5 * 60_000L
            else -> 15 * 60_000L
        }
    }
}
