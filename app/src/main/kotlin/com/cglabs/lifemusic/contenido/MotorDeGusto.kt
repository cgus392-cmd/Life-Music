package com.cglabs.lifemusic.contenido

import com.cglabs.lifemusic.db.MusicDatabase
import com.cglabs.lifemusic.db.entities.PlaylistEntity
import com.cglabs.lifemusic.db.entities.PlaylistSongMap
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.math.ln

/**
 * 13-12 · El gusto se arma con lo que ya sonó en este teléfono.
 * Misma idea que LocalTasteEngine de Echo: tiempo de escucha, me gusta
 * y la hora del día. Aquí la fuente es la tabla de eventos, que es la que
 * Life Music ya tiene.
 */
object MotorDeGusto {
    private const val TOPE = 25
    private const val DIA = 86_400_000L

    suspend fun armar(base: MusicDatabase): String? {
        val ahora = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
        val desde = ahora - 30 * DIA
        val escuchadas = base.mostPlayedSongs(desde, limit = 40, toTimeStamp = ahora).first()
        if (escuchadas.isEmpty()) return null
        val momento = momento(LocalTime.now().hour)
        val ordenadas = escuchadas
            .distinctBy { it.id }
            .sortedByDescending { cancion ->
                val minutos = (cancion.song.totalPlayTime.coerceAtLeast(0L) / 60_000.0)
                var nota = ln(1.0 + minutos).toFloat() * 2f
                if (cancion.song.liked) nota += 5f
                if (momento == "noche" && cancion.song.liked) nota *= 1.3f
                nota
            }
            .take(TOPE)
        val lista = PlaylistEntity(
            name = "Mezcla de tu gusto ($momento)",
            bookmarkedAt = LocalDateTime.now(),
            isLocal = true,
            isEditable = true,
        )
        base.insert(lista)
        ordenadas.forEachIndexed { indice, cancion ->
            base.insert(PlaylistSongMap(playlistId = lista.id, songId = cancion.id, position = indice))
        }
        return lista.id
    }

    private fun momento(hora: Int): String = when (hora) {
        in 6..11 -> "mañana"
        in 12..17 -> "tarde"
        in 18..21 -> "noche"
        else -> "madrugada"
    }
}
