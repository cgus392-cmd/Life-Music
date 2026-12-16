package com.cglabs.lifemusic.contenido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * 2.3.0 · El año en doce latidos. Cada mes es más alto si se escuchó más.
 * Nada de esto sale del teléfono: solo se pinta, y la frase se comparte si la persona lo pide.
 */
object PulsoDelAnio {
    data class Escucha(val instanteMs: Long, val milis: Long, val cancionId: String, val titulo: String)

    data class Latido(val mes: Int, val milis: Long, val cancionId: String?, val titulo: String?)

    /**
     * Las escuchas se guardan con la hora del teléfono (`LocalDateTime.now()`) escrita como si fuera UTC
     * (`Converters.dateToTimestamp`). Por eso se leen y se cortan por meses en UTC: con la zona del teléfono, en
     * Colombia todo se corría 5 horas y una escucha del 1 de enero a la madrugada caía en diciembre.
     */
    val ZONA_GUARDADA: ZoneId = ZoneOffset.UTC

    /** Lo mínimo escuchado en el año para que el aro salga: una hora. Con menos no hay pulso que contar. */
    const val MINIMO_PARA_EL_ARO_MS = 60L * 60 * 1000

    /** Del 1 de enero de [anio] al 1 de enero siguiente, en la escala en que están guardadas las escuchas. */
    fun rango(anio: Int): Pair<Long, Long> =
        LocalDate.of(anio, 1, 1).atStartOfDay(ZONA_GUARDADA).toInstant().toEpochMilli() to
            LocalDate.of(anio + 1, 1, 1).atStartOfDay(ZONA_GUARDADA).toInstant().toEpochMilli()

    /**
     * El aro de la foto (tanda 2, A): sale en diciembre, cuando el año ya tiene pulso (al menos una hora escuchada).
     * 14-12 · CG: ya no se va al tocar «Ver mi pulso»; se queda todo diciembre y se dibuja cada vez que se abre la app.
     */
    fun aroListo(hoy: LocalDate, milisDelAnio: Long): Boolean =
        hoy.monthValue == 12 && milisDelAnio >= MINIMO_PARA_EL_ARO_MS

    fun armar(escuchas: List<Escucha>, anio: Int, zona: ZoneId = ZONA_GUARDADA): List<Latido> {
        val porMes = (1..12).associateWith { mutableListOf<Escucha>() }
        escuchas.forEach { escucha ->
            val fecha = Instant.ofEpochMilli(escucha.instanteMs).atZone(zona)
            if (fecha.year == anio) porMes.getValue(fecha.monthValue) += escucha
        }
        return (1..12).map { mes ->
            val delMes = porMes.getValue(mes)
            val top = delMes
                .groupBy { it.cancionId }
                .maxByOrNull { (_, partes) -> partes.sumOf { it.milis } }
                ?.value
                ?.firstOrNull()
            Latido(mes, delMes.sumOf { it.milis }, top?.cancionId, top?.titulo)
        }
    }

    fun frase(latido: Latido, nombreMes: String): String =
        if (latido.titulo.isNullOrBlank()) "En $nombreMes no hay escucha guardada."
        else "En $nombreMes escuché más «${latido.titulo}»."

    /** 14-12 · Las cuatro partes del día, para el dato «Eres de noche» (idea del «Sound Status» de Echo). */
    enum class Franja { MADRUGADA, MANANA, TARDE, NOCHE }

    fun franjaDeLaHora(hora: Int): Franja = when (hora) {
        in 0..5 -> Franja.MADRUGADA
        in 6..11 -> Franja.MANANA
        in 12..17 -> Franja.TARDE
        else -> Franja.NOCHE
    }

    /** La pantalla del pulso en números. Todo sale de las escuchas del teléfono; nada se inventa. */
    data class Resumen(
        val totalMs: Long,
        val cancionesDistintas: Int,
        val promedioDiarioMs: Long,
        /** 1 a 12; null si el año no tiene escucha. */
        val mesMasFuerte: Int?,
        /** Las cuatro franjas, en orden de la madrugada a la noche. */
        val franjas: Map<Franja, Long>,
        val franjaFuerte: Franja?,
        /** Qué parte del año sonó en la franja fuerte, de 0 a 100. */
        val porcentajeFranja: Int,
        val latidos: List<Latido>,
        /** Hasta qué mes va el año: 12 si ya pasó, el mes de hoy si es el año en curso. */
        val mesesVividos: Int,
    )

    fun mesesVividos(anio: Int, hoy: LocalDate): Int = when {
        anio < hoy.year -> 12
        anio == hoy.year -> hoy.monthValue
        else -> 0
    }

    fun diasVividos(anio: Int, hoy: LocalDate): Int = when {
        anio < hoy.year -> java.time.Year.of(anio).length()
        anio == hoy.year -> hoy.dayOfYear
        else -> 0
    }

    fun resumir(escuchas: List<Escucha>, anio: Int, hoy: LocalDate, zona: ZoneId = ZONA_GUARDADA): Resumen {
        val delAnio = escuchas.filter { Instant.ofEpochMilli(it.instanteMs).atZone(zona).year == anio }
        val total = delAnio.sumOf { it.milis }
        val porFranja = Franja.entries.associateWith { 0L }.toMutableMap()
        delAnio.forEach { escucha ->
            val franja = franjaDeLaHora(Instant.ofEpochMilli(escucha.instanteMs).atZone(zona).hour)
            porFranja[franja] = porFranja.getValue(franja) + escucha.milis
        }
        val fuerte = porFranja.entries.maxByOrNull { it.value }?.takeIf { it.value > 0 }
        val latidos = armar(delAnio, anio, zona)
        return Resumen(
            totalMs = total,
            cancionesDistintas = delAnio.mapTo(HashSet()) { it.cancionId }.size,
            promedioDiarioMs = total / diasVividos(anio, hoy).coerceAtLeast(1),
            mesMasFuerte = latidos.maxByOrNull { it.milis }?.takeIf { it.milis > 0 }?.mes,
            franjas = Franja.entries.associateWith { porFranja.getValue(it) },
            franjaFuerte = fuerte?.key,
            porcentajeFranja = if (total > 0 && fuerte != null) Math.round(fuerte.value * 100.0 / total).toInt() else 0,
            latidos = latidos,
            mesesVividos = mesesVividos(anio, hoy),
        )
    }
}
