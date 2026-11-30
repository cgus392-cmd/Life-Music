/*
 * Life Music — la caratula del reproductor «Gota» y los colores que salen de ella.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.cglabs.lifemusic.ui.utils.resize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** La direccion de la caratula en tamano grande, como la piden los demas reproductores. */
fun enGrande(url: String): String = url.resize(1200, 1200)

/**
 * Si es la miniatura de un video de YouTube, sus otros tamanos, de mayor a menor. Hay videos sin la grande
 * (maxresdefault da 404) cuya direccion guardada es justo esa: «Lamento Guajiro», de QuillaSalsa Radio (30-11).
 */
private fun otrasDeYoutube(url: String): List<String> {
    val id = Regex("""i\.ytimg\.com/vi(_webp)?/([^/?]+)/""").find(url)?.groupValues?.get(2) ?: return emptyList()
    return listOf("sddefault", "hqdefault").map { "https://i.ytimg.com/vi/$id/$it.jpg" }
}

/** Todo lo que el agua necesita de una caratula, listo para pintar. */
class PortadaGota(
    val id: String,
    /** Cuadrada y en memoria normal, para el shader. */
    val nitida: Bitmap,
    /** Muy pequena y muy borrosa: el fondo. */
    val fondo: Bitmap,
    /** Sus dos colores de luz, 0..1. */
    val tinteA: FloatArray,
    val tinteB: FloatArray,
) {
    companion object {
        private const val LADO = 1000
        private const val LADO_SENCILLO = 640
        private const val FONDO_ANCHO = 72
        private const val FONDO_ALTO = 156

        /** [url] es la direccion tal cual viene; primero se pide en grande y, si esa no existe, la de siempre. */
        suspend fun cargar(contexto: Context, id: String, url: String?, sencillo: Boolean): PortadaGota = withContext(Dispatchers.Default) {
            val lado = if (sencillo) LADO_SENCILLO else LADO
            // Muchos videos de YouTube no tienen la version grande (maxresdefault da 404): sin esto quedaban sin caratula.
            val candidatas = listOfNotNull(url?.let(::enGrande), url) + url?.let(::otrasDeYoutube).orEmpty()
            val original = candidatas.distinct().firstNotNullOfOrNull { direccion ->
                val pedido = ImageRequest.Builder(contexto).data(direccion).size(lado, lado).allowHardware(false).build()
                runCatching { contexto.imageLoader.execute(pedido).image?.toBitmap() }.getOrNull()
                    ?.let { cuadrada(it, deVideo = "i.ytimg.com" in direccion) }
            }
            val nitida = (original ?: deRespaldo(id)).also { it.prepareToDraw() }
            val chica = Bitmap.createScaledBitmap(nitida, 24, 24, true)
            val (a, b) = tintes(chica)
            PortadaGota(id, nitida, borroso(nitida, sombreado = sencillo).also { it.prepareToDraw() }, a, b)
        }

        private fun cuadrada(b: Bitmap, deVideo: Boolean): Bitmap {
            // Las de 4:3 de YouTube traen el video con dos franjas negras: se toma solo lo del medio.
            val conFranjas = deVideo && b.width * 3 == b.height * 4
            val lado = if (conFranjas) b.height * 3 / 4 else minOf(b.width, b.height)
            if (lado == b.width && lado == b.height) return b
            val salida = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
            val x = (b.width - lado) / 2
            val y = (b.height - lado) / 2
            Canvas(salida).drawBitmap(b, Rect(x, y, x + lado, y + lado), Rect(0, 0, lado, lado), Paint(Paint.FILTER_BITMAP_FLAG))
            return salida
        }

        /** Sin caratula: un degradado propio de cada cancion, para que la gota tenga algo adentro. */
        private fun deRespaldo(id: String): Bitmap {
            val tono = ((id.hashCode() % 360) + 360) % 360f
            val b = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            val p = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 512f, 512f,
                    Color.HSVToColor(floatArrayOf(tono, 0.45f, 0.92f)), Color.HSVToColor(floatArrayOf((tono + 48f) % 360f, 0.70f, 0.34f)),
                    Shader.TileMode.CLAMP,
                )
            }
            Canvas(b).drawPaint(p)
            return b
        }

        /** [sombreado]: con la sombra de abajo ya puesta, para pintarlo de una sola vez donde no hay shader. */
        private fun borroso(b: Bitmap, sombreado: Boolean): Bitmap {
            val salida = Bitmap.createBitmap(FONDO_ANCHO, FONDO_ALTO, Bitmap.Config.ARGB_8888)
            val pincel = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.28f) })
            }
            val semilla = Bitmap.createScaledBitmap(b, 48, 48, true)
            Canvas(salida).drawBitmap(semilla, null, RectF(-40f, -40f, FONDO_ANCHO + 40f, FONDO_ALTO + 40f), pincel)
            val px = IntArray(FONDO_ANCHO * FONDO_ALTO)
            salida.getPixels(px, 0, FONDO_ANCHO, 0, 0, FONDO_ANCHO, FONDO_ALTO)
            val otro = IntArray(px.size)
            repeat(3) {
                pasada(px, otro, FONDO_ANCHO, FONDO_ALTO, 13, horizontal = true)
                pasada(otro, px, FONDO_ANCHO, FONDO_ALTO, 13, horizontal = false)
            }
            // Las letras van en blanco: una caratula muy clara baja hasta donde se leen bien.
            var luz = 0f
            px.forEach { luz += (0.2126f * Color.red(it) + 0.7152f * Color.green(it) + 0.0722f * Color.blue(it)) / 255f }
            luz /= px.size
            val k = (if (luz > 0.46f) 0.46f / luz else 1f) * 0.92f
            for (i in px.indices) {
                var s = k
                var grano = 0f
                if (sombreado) {
                    // La misma sombra del shader, y un tramado de medio paso para que no se vea a franjas.
                    val v = (i / FONDO_ANCHO + 0.5f) / FONDO_ALTO
                    s *= CaidaGota.mezcla(1f, 0.50f, CaidaGota.suave(0.30f, 1f, v)) * CaidaGota.mezcla(0.86f, 1f, CaidaGota.suave(0f, 0.16f, v))
                    grano = (i * 7919 % 97) / 97f
                }
                fun canal(c: Int) = (c * s + grano).toInt().coerceIn(0, 255)
                px[i] = Color.rgb(canal(Color.red(px[i])), canal(Color.green(px[i])), canal(Color.blue(px[i])))
            }
            salida.setPixels(px, 0, FONDO_ANCHO, 0, 0, FONDO_ANCHO, FONDO_ALTO)
            return salida
        }

        private fun pasada(de: IntArray, a: IntArray, ancho: Int, alto: Int, radio: Int, horizontal: Boolean) {
            val lineas = if (horizontal) alto else ancho
            val largo = if (horizontal) ancho else alto
            val n = radio * 2 + 1
            for (l in 0 until lineas) {
                var r = 0
                var g = 0
                var b = 0
                fun en(i: Int): Int {
                    val c = i.coerceIn(0, largo - 1)
                    return if (horizontal) l * ancho + c else c * ancho + l
                }
                for (i in -radio..radio) { val p = de[en(i)]; r += Color.red(p); g += Color.green(p); b += Color.blue(p) }
                for (i in 0 until largo) {
                    a[en(i)] = Color.rgb(r / n, g / n, b / n)
                    val sale = de[en(i - radio)]
                    val entra = de[en(i + radio + 1)]
                    r += Color.red(entra) - Color.red(sale)
                    g += Color.green(entra) - Color.green(sale)
                    b += Color.blue(entra) - Color.blue(sale)
                }
            }
        }

        /** El color mas vivo y otro que se le aleje en tono; los dos subidos a luz. */
        private fun tintes(b: Bitmap): Pair<FloatArray, FloatArray> {
            val hsv = FloatArray(3)
            var mejor = floatArrayOf(30f, 0f, 1f)
            var puntos = -1f
            val todos = ArrayList<FloatArray>(b.width * b.height)
            for (y in 0 until b.height) for (x in 0 until b.width) {
                Color.colorToHSV(b.getPixel(x, y), hsv)
                val c = hsv.copyOf()
                todos += c
                val p = c[1] * 0.75f + c[2] * 0.25f
                if (p > puntos) { puntos = p; mejor = c }
            }
            var segundo = mejor
            puntos = -1f
            todos.forEach { c ->
                val lejos = kotlin.math.abs(((c[0] - mejor[0] + 540f) % 360f) - 180f) / 180f
                val p = c[1] * (0.35f + lejos) + c[2] * 0.2f
                if (p > puntos) { puntos = p; segundo = c }
            }
            fun aLuz(c: FloatArray): FloatArray {
                val color = Color.HSVToColor(floatArrayOf(c[0], (c[1] * 0.62f).coerceAtMost(0.62f), 1f))
                return floatArrayOf(Color.red(color) / 255f, Color.green(color) / 255f, Color.blue(color) / 255f)
            }
            return aLuz(mejor) to aLuz(segundo)
        }
    }
}
