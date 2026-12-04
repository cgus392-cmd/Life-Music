/*
 * Life Music — «La plaza de las luces», parte 2: lo vivo encima de la vuelta horneada.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.aguinaldo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Un sitio de la plaza en un cuadro, de 0 a 1 sobre la imagen. [n] es el orden del bombillo, el puesto o la mision. */
internal class Punto(val x: Float, val y: Float, val visible: Boolean, val n: Int)

internal class CuadroMapa(
    val estrella: Punto?,
    val bombillos: List<Punto>,
    val lugares: List<Punto>,
    val regalos: List<Punto>,
    val bolas: List<Punto>,
)

/**
 * Donde queda cada cosa en cada cuadro de la vuelta: lo exporta Blender junto con los renders (vuelta.json de Diseño).
 * «oculto» ya dice que lo tapa el arbol.
 */
internal class MapaVuelta(val ancho: Int, val alto: Int, private val cuadros: List<CuadroMapa>) {
    operator fun get(i: Int): CuadroMapa? = cuadros.getOrNull(i)

    companion object {
        private fun punto(o: JSONObject, n: Int) =
            Punto(o.optDouble("x").toFloat(), o.optDouble("y").toFloat(), !o.optBoolean("oculto", false), n)

        private fun puntos(a: JSONArray?, clave: String?): List<Punto> =
            if (a == null) emptyList() else (0 until a.length()).mapNotNull { i ->
                a.optJSONObject(i)?.let { o -> punto(o, if (clave == null) i else o.optInt(clave, i)) }
            }

        fun leer(archivo: File): MapaVuelta? = runCatching {
            val j = JSONObject(archivo.readText())
            val lista = j.getJSONArray("cuadro")
            MapaVuelta(
                j.optInt("ancho", 1170),
                j.optInt("alto", 2532),
                (0 until lista.length()).map { k ->
                    val c = lista.getJSONObject(k)
                    CuadroMapa(
                        estrella = c.optJSONObject("estrella")?.let { punto(it, 0) },
                        bombillos = puntos(c.optJSONArray("bombillos"), "orden"),
                        lugares = puntos(c.optJSONArray("lugares"), "puesto"),
                        regalos = puntos(c.optJSONArray("regalos"), "mision"),
                        bolas = puntos(c.optJSONArray("bolas"), null),
                    )
                },
            )
        }.getOrNull()
    }
}

/** Lo que cambia con los datos: cuanto va la meta, el letrero de cada lugar, tus amigos y tus misiones cumplidas. */
internal data class Vivo(val progreso: Float, val letreros: Map<Int, Letrero>, val amigos: Int, val misiones: Set<Int>)

internal data class Letrero(val texto: String, val mio: Boolean, val dentro: Boolean)

/** Cuantos caben en la rueda (la zona de pase): la misma cuenta que el servidor (cuantosPasan, comunidad/src/concurso.js). */
internal fun corteDe(e: EstadoAguinaldo): Int {
    val etapa = e.etapas.firstOrNull { it.id == (if (e.actual == "inscripcion") "ronda1" else e.actual) } ?: return 0
    val total = maxOf(e.participantes, e.tabla.size)
    return etapa.pasan?.coerceAtMost(total) ?: minOf(8, ceil(total / 2.0).toInt())
}

/** El orden de los regalos bajo el arbol (el «mision» del JSON): el mismo de las misiones en la hoja. */
private val MISIONES_EN_REGALOS = listOf(
    Aguinaldo.MISION_MEZCLA, Aguinaldo.MISION_BANDA, Aguinaldo.MISION_LETRA, Aguinaldo.MISION_NAVIDENA, Aguinaldo.MISION_CALIFICAR,
)

/** Las lucecitas horneadas son 26: puestos del 1 al 26. */
private const val LUGARES = 26

internal fun vivoDe(e: EstadoAguinaldo?, mio: MiAguinaldo?): Vivo {
    val progreso = if (e == null || e.metaLuces <= 0) 0f else (e.luces.toFloat() / e.metaLuces).coerceIn(0f, 1f)
    if (e == null) return Vivo(progreso, emptyMap(), 0, emptySet())
    val miPuesto = mio?.puesto?.takeIf { e.actual != "terminado" && !mio.descalificado }
    val corte = corteDe(e)
    // Anonimato (CG, 30-11): de los demas solo la inicial, que es lo unico que manda el servidor; tu apodo completo
    // solo lo ves tu.
    val letreros = e.tabla.filter { it.puesto in 1..LUGARES && it.apodo.isNotEmpty() }.associate { f ->
        val mia = f.puesto == miPuesto && mio != null
        val texto = if (mia) mio!!.apodo.take(16) else String(Character.toChars(f.apodo.codePointAt(0))).uppercase()
        f.puesto to Letrero(texto, mia, f.puesto <= corte)
    }
    val hechas = mio?.misiones.orEmpty()
    return Vivo(progreso, letreros, mio?.activos ?: 0, MISIONES_EN_REGALOS.indices.filter { MISIONES_EN_REGALOS[it] in hechas }.toSet())
}

/** Los colores de los bombillos C9 de la guirnalda. */
private val COLORES_C9 = listOf(Color(0xFFFFB547), Color(0xFFF0505A), Color(0xFF41C985), Color(0xFF5AA9FF), Color(0xFFFFE3A8))
private val CORAL = Color(0xFFFF6B57)
private val LUZ_CALIDA = Color(0xFFFFE3A8)
private val AMBAR_LETRERO = Color(0xFFFFD27A)

/**
 * La capa viva, encima del cuadro que se ve:
 * - la guirnalda se prende de abajo hacia arriba con las luces de toda la comunidad (Diseño horneo los bombillos
 *   apagados) y cada bombillo respira a su ritmo;
 * - la estrella brilla mas mientras mas cerca esta la meta;
 * - tus amigos son bolas coral en el arbol y tus misiones cumplidas, regalos con luz;
 * - sobre cada lucecita, su letrero: la inicial, o tu apodo en coral. Lo que tapa el arbol no se dibuja.
 * En el ligero ([quieta]) nada respira: solo se vuelve a dibujar al cambiar de cuadro.
 */
@Composable
internal fun CapaViva(mapa: MapaVuelta, cuadro: Int, vivo: Vivo, quieta: Boolean, modifier: Modifier = Modifier) {
    val c = mapa[cuadro] ?: return
    val medidor = rememberTextMeasurer()
    val textos = remember(vivo) {
        vivo.letreros.mapValues { (_, l) ->
            medidor.measure(
                l.texto,
                TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (l.mio) Color.White else if (l.dentro) AMBAR_LETRERO else Color.White.copy(alpha = 0.92f),
                ),
            )
        }
    }
    val respiro = if (quieta) {
        null
    } else {
        rememberInfiniteTransition(label = "respiro").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "fase",
        )
    }
    Canvas(modifier.fillMaxSize()) {
        // La misma cuenta que ContentScale.Crop centrado: asi cada punto cae sobre su cosa en la imagen.
        val escala = max(size.width / mapa.ancho, size.height / mapa.alto)
        val dx = (size.width - mapa.ancho * escala) / 2f
        val dy = (size.height - mapa.alto * escala) / 2f
        fun en(p: Punto) = Offset(dx + p.x * mapa.ancho * escala, dy + p.y * mapa.alto * escala)
        val f = respiro?.value ?: 0f
        fun latido(semilla: Int, fuerza: Float) = if (respiro == null) 1f else 1f - fuerza + fuerza * (0.5f + 0.5f * sin(f + semilla * 0.9f))

        // La guirnalda.
        val prendidos = (c.bombillos.size * vivo.progreso).roundToInt()
        val radio = 11.dp.toPx()
        val nucleo = 1.7.dp.toPx()
        for (b in c.bombillos) {
            if (!b.visible || b.n >= prendidos) continue
            val color = COLORES_C9[b.n % COLORES_C9.size]
            val a = latido(b.n, 0.35f)
            val centro = en(b)
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = 0.85f * a), color.copy(alpha = 0.28f * a), Color.Transparent), centro, radio),
                radio,
                centro,
            )
            drawCircle(lerp(color, Color.White, 0.65f).copy(alpha = 0.95f * a), nucleo, centro)
        }

        // La estrella.
        c.estrella?.takeIf { it.visible }?.let { s ->
            val centro = en(s)
            val r = (22f + 44f * vivo.progreso).dp.toPx()
            val a = (0.25f + 0.55f * vivo.progreso) * latido(7, 0.2f)
            drawCircle(Brush.radialGradient(listOf(LUZ_CALIDA.copy(alpha = a), LUZ_CALIDA.copy(alpha = a * 0.3f), Color.Transparent), centro, r), r, centro)
        }

        // Tus amigos: una bola coral por cada uno, en los sitios que dejo Diseño.
        val bola = 4.5.dp.toPx()
        c.bolas.take(min(vivo.amigos, c.bolas.size)).forEach { p ->
            if (!p.visible) return@forEach
            val centro = en(p)
            drawCircle(
                Brush.radialGradient(
                    listOf(lerp(CORAL, Color.White, 0.55f), CORAL, lerp(CORAL, Color.Black, 0.45f)),
                    centro + Offset(-bola * 0.35f, -bola * 0.35f),
                    bola * 1.4f,
                ),
                bola,
                centro,
            )
        }

        // Tus misiones cumplidas: el regalo suelta su luz.
        val luzRegalo = 26.dp.toPx()
        for (g in c.regalos) {
            if (!g.visible || g.n !in vivo.misiones) continue
            val centro = en(g)
            val a = 0.55f * latido(g.n + 3, 0.25f)
            drawCircle(Brush.radialGradient(listOf(LUZ_CALIDA.copy(alpha = a), Color.Transparent), centro, luzRegalo), luzRegalo, centro)
        }

        // Los letreros. El tuyo sale aunque el arbol te tape, un poco mas suave.
        val hueco = 7.dp.toPx()
        val alto = 3.dp.toPx()
        val separa = 4.dp.toPx()
        for (l in c.lugares) {
            val letrero = vivo.letreros[l.n] ?: continue
            if (!l.visible && !letrero.mio) continue
            val texto = textos[l.n] ?: continue
            val p = en(l)
            val ancho = texto.size.width + hueco * 2
            val altura = texto.size.height + alto * 2
            val esquina = Offset(p.x - ancho / 2f, p.y - altura - separa)
            val suave = if (l.visible) 1f else 0.6f
            drawRoundRect(
                if (letrero.mio) CORAL.copy(alpha = 0.95f * suave) else Color.Black.copy(alpha = 0.48f * suave),
                esquina,
                Size(ancho, altura),
                CornerRadius(altura / 2f),
            )
            drawText(texto, topLeft = esquina + Offset(hueco, alto), alpha = suave)
        }
    }
}
