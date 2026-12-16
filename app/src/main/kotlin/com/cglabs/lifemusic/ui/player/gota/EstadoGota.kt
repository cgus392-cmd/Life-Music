/*
 * Life Music — el movimiento del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.channels.Channel
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** De donde cae la gota: de la manija de arriba, o del lado hacia donde va la persona. */
enum class Entrada { ARRIBA, DERECHA, IZQUIERDA }

/** Los numeros de un cuadro, los que lee el shader. Se reutiliza: nada se crea por cuadro. */
internal class CuadroGota {
    var esc = 1f
    var forma = 1f
    var org = 0f
    var fase = 0f
    var comba = 0f
    var hay = false
    val gota = FloatArray(3)
    var estira = 0f
    val dir = floatArrayOf(0f, 1f)
    val sat = FloatArray(9)
    var vida = 1f
    var foco = 1f
    var lente = 0f
    var disp = 0f
    var luz = 0.62f
    val olas = FloatArray(24)
    val aro = FloatArray(6)
    var aura = 0f
}

/** La caida y el nacimiento, en funcion del tiempo y nada mas (afinada cuadro a cuadro el 24-11). */
internal object CaidaGota {
    /** Lo que tarda en caer; al llegar toca el agua. */
    const val CAE = 0.34f

    /** Cuando ya no queda nada moviendose. */
    const val FIN = 3.4f

    /** Reabrir la misma cancion no repite la caida: emerge desde aqui, ya enderezandose. */
    const val EMERGE = CAE + 0.20f

    fun mezcla(a: Float, b: Float, k: Float) = a + (b - a) * k

    fun suave(a: Float, b: Float, x: Float): Float {
        val k = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return k * k * (3f - 2f * k)
    }

    /** Un resorte que va de 0 a 1 con amortiguacion [z] y frecuencia [w]. */
    fun resorte(t: Float, z: Float, w: Float): Float {
        if (t <= 0f) return 0f
        val wd = w * sqrt(1f - z * z)
        return 1f - exp(-z * w * t) * (cos(wd * t) + z * w / wd * sin(wd * t))
    }

    private val salpicaduras = arrayOf(
        floatArrayOf(-0.34f, 0.66f, 0.62f, 0.024f),
        floatArrayOf(0.10f, 0.82f, 0.74f, 0.031f),
        floatArrayOf(0.40f, 0.60f, 0.56f, 0.019f),
    )

    private fun origenX(entrada: Entrada, lado: Float) = when (entrada) {
        Entrada.ARRIBA -> 0f
        Entrada.DERECHA -> lado * 0.86f
        Entrada.IZQUIERDA -> -lado * 0.86f
    }

    private fun origenY(entrada: Entrada, lado: Float, alturaDeCaida: Float) =
        if (entrada == Entrada.ARRIBA) -alturaDeCaida else -lado * 0.30f

    /** Mientras llega la caratula: la gota se va formando, de puro vidrio, colgada de donde va a caer. */
    fun esperar(t: Float, lado: Float, entrada: Entrada, alturaDeCaida: Float, q: CuadroGota) {
        val crece = suave(0f, 0.5f, t)
        val respira = 0.5f + 0.5f * sin(t * 3.4f)
        q.hay = false
        q.gota[0] = origenX(entrada, lado) * 0.97f
        q.gota[1] = origenY(entrada, lado, alturaDeCaida) + lado * (0.045f + 0.030f * respira) * crece
        q.gota[2] = lado * (0.050f + 0.014f * respira) * crece
        q.estira = 0.30f + 0.32f * respira
        q.dir[0] = 0f
        q.dir[1] = 1f
        q.vida = 0f
        q.foco = -1f
        q.forma = 0f
        q.lente = 1f
        q.disp = 0.4f
        q.luz = 1f
        q.aura = 0f
        for (i in 0..1) q.aro[i * 3 + 1] = 0f
        for (i in 0..2) q.sat[i * 3 + 2] = 0f
    }

    fun calcular(t: Float, lado: Float, entrada: Entrada, alturaDeCaida: Float, q: CuadroGota) {
        val k = (t / CAE).coerceIn(0f, 1f)
        val cae = k * k * (1.35f - 0.35f * k)
        val ox = origenX(entrada, lado)
        val oy = origenY(entrada, lado, alturaDeCaida)
        val gx = ox * (1f - mezcla(k, cae, 0.35f))
        val gy = oy * (1f - cae)
        q.hay = t >= CAE
        val u = t - CAE
        q.gota[0] = gx
        q.gota[1] = gy
        q.gota[2] = if (q.hay) 0f else lado * 0.118f * suave(0f, 0.12f, t)
        q.estira = if (q.hay) 0f else 0.85f * suave(0.05f, CAE, t)
        val largo = hypot(gx, gy)
        if (entrada == Entrada.ARRIBA || largo < 1f) {
            q.dir[0] = 0f
            q.dir[1] = 1f
        } else {
            q.dir[0] = -gx / largo
            q.dir[1] = -gy / largo
        }
        q.esc = if (q.hay) mezcla(0.235f, 1f, resorte(u, 0.56f, 9.6f)) else 0.235f
        q.forma = if (q.hay) resorte(u - 0.07f, 0.70f, 8.6f).coerceIn(0f, 1f) else 0f
        q.org = if (q.hay) 0.085f * exp(-u * 4f) * suave(0f, 0.05f, u) else 0f
        q.fase = u * 8f
        q.comba = if (q.hay) -0.13f * exp(-u * 4.6f) * sin(u * 13f + 0.4f) * suave(0.1f, 0.3f, u) else 0f
        q.vida = if (q.hay) mezcla(0.80f, 1f, suave(0f, 0.16f, u)) else mezcla(0.35f, 0.80f, suave(0.04f, CAE, t))
        // La imagen de una gota esta de cabeza: al caer pasa por el foco (0) y se endereza.
        q.foco = mezcla(-1f, 1f, suave(0.03f, 0.16f, u))
        q.lente = if (q.hay) exp(-u * 1.9f) else 1f
        q.disp = if (q.hay) exp(-u * 1.5f) else 0.8f
        q.luz = mezcla(1f, 0.62f, suave(0.2f, 1.4f, u))
        q.aura = 0.10f * suave(0f, 0.5f, u)
        for (i in 0..1) {
            val w = u - 0.17f * i
            q.aro[i * 3] = if (w > 0f) lado * (0.10f + 1.18f * (1f - exp(-w * 2.1f))) else 0f
            q.aro[i * 3 + 1] = if (w > 0f) exp(-w * 2.35f) * (if (i == 0) 1f else 0.5f) * suave(0f, 0.06f, w) else 0f
            q.aro[i * 3 + 2] = lado * mezcla(0.030f, 0.060f, w.coerceIn(0f, 1f))
        }
        salpicaduras.forEachIndexed { i, (x, alto, dura, r) ->
            val w = u - 0.03f - 0.02f * i
            if (w <= 0f || w > dura) {
                q.sat[i * 3 + 2] = 0f
            } else {
                val f = w / dura
                q.sat[i * 3] = x * lado * (0.35f + 0.65f * f)
                q.sat[i * 3 + 1] = (mezcla(-0.10f, -0.47f, f) - (alto - 0.30f) * sin(f * Math.PI.toFloat())) * lado
                q.sat[i * 3 + 2] = r * lado * suave(0f, 0.12f, f) * (1f - 0.25f * f)
            }
        }
    }
}

/** Una onda en la superficie: del nacimiento, del bombo o del dedo. */
private class Ola {
    var x = 0f
    var y = 0f
    var naceNs = 0L
    var fuerza = 0f
    var alcance = 0.62f
    var rapidez = 2.6f
    var caida = 3.4f
    var delCompas = false
    val viva get() = fuerza > 0f
}

@Stable
class EstadoGota internal constructor(nivelInicial: NivelGota, private val quieto: Boolean) {
    /** Lo que este telefono aguanta. Puede bajar con Gota abierta: lo mide [VigiaDeCuadros], o lo pide el calor. */
    var nivel by mutableStateOf(nivelInicial)
        internal set

    /** Sin shader: el nivel ligero ([NivelGota]). */
    val sencillo: Boolean get() = nivel == NivelGota.LIGERO

    /** Sube en cada cuadro que cambio algo. Se lee solo al pintar. */
    var cuadro by mutableIntStateOf(0)
        private set

    var portada by mutableStateOf<PortadaGota?>(null)
        private set

    /** La portada que manda en el fondo (cambia apenas llega la cancion, antes de que caiga la gota). */
    var fondo by mutableStateOf<PortadaGota?>(null)
        private set

    /** Donde va la caratula, en pixeles del reproductor, y la manija de donde cae la gota. */
    var centro by mutableStateOf(Offset.Zero)
    var lado by mutableFloatStateOf(0f)
    var alturaDeCaida by mutableFloatStateOf(0f)

    /** Lo que la persona arrastra de lado, en pixeles. */
    var arrastre by mutableFloatStateOf(0f)

    /** Se esta viendo el canvas: el agua descansa (CG, 24-11: no gastar la GPU en las dos cosas). */
    @Volatile var hayCanvas = false

    /** El tocadiscos del Mixed Editor ocupa el lugar de la caratula: el agua no se pinta debajo. */
    var tapada by mutableStateOf(false)

    /** Gota abierta del todo y a la vista: solo asi cuentan los cuadros que se atrasan. */
    @Volatile var aLaVista = false

    /** Los cuadros se atrasan de verdad: hay que bajar un nivel. Lo pone [rememberEstadoGota]. */
    internal var alAtrasarse: (() -> Unit)? = null
    private val vigia = VigiaDeCuadros()
    private var pintadoNs = 0L

    /** La caratula ya esta en su sitio y nadie la esta moviendo: se puede poner el canvas encima. */
    var asentada by mutableStateOf(false)
        private set

    internal val q = CuadroGota()
    private val olas = Array(6) { Ola() }
    private var proximaOla = 0
    private val despertador = Channel<Unit>(Channel.CONFLATED)

    private var inicioNs = 0L
    private var entrada = Entrada.ARRIBA
    private var saleNs = 0L
    private var enCola: PortadaGota? = null
    private var entradaEnCola = Entrada.ARRIBA
    private var esperaNs = 0L

    /** La siguiente cancion entra por aqui; los botones y el gesto lo dicen, y si nadie dice nada, por la derecha. */
    @Volatile var proximaEntrada = Entrada.DERECHA

    private var hundeA = 0f
    private var hunde = 0f
    private var calmaA = 0f
    private var calma = 0f
    private var antesNs = 0L

    // ─── Lo que pasa ───────────────────────────────────────────────────────

    /** Cambio la cancion y su caratula apenas se esta buscando: la de ahora se sume ya, sin quedarse de mentira. */
    fun anunciar(id: String) {
        if (quieto || portada == null || portada?.id == id || saleNs != 0L || esperaNs != 0L) return
        saleNs = System.nanoTime()
        enCola = null
        entradaEnCola = proximaEntrada
        proximaEntrada = Entrada.DERECHA
        despertar()
    }

    /** Llego la caratula de la cancion que suena. La misma no cambia nada; otra hace salir la actual y cae la nueva. */
    fun poner(nueva: PortadaGota) {
        val ahora = System.nanoTime()
        if (esperaNs != 0L) {
            esperaNs = 0L
            fondo = nueva
            portada = nueva
            caer(ahora - 90_000_000L, entradaEnCola)
            despertar()
            return
        }
        if (saleNs != 0L) {
            fondo = nueva
            enCola = nueva
            despertar()
            return
        }
        if (portada?.id == nueva.id) {
            portada = nueva
            fondo = nueva
            despertar()
            return
        }
        val primera = portada == null
        fondo = nueva
        if (primera || quieto) {
            portada = nueva
            saleNs = 0L
            caer(ahora, if (primera) Entrada.ARRIBA else proximaEntrada)
        } else {
            enCola = nueva
            entradaEnCola = proximaEntrada
            saleNs = ahora
        }
        proximaEntrada = Entrada.DERECHA
        despertar()
    }

    /** Se abrio el reproductor: la misma cancion emerge, sin volver a caer. */
    fun emerger() {
        if (portada == null || quieto) return
        val ahora = System.nanoTime()
        if (saleNs != 0L || esperaNs != 0L || (ahora - inicioNs) / 1e9f < CaidaGota.FIN) return
        inicioNs = ahora - (CaidaGota.EMERGE * 1e9).toLong()
        ola(0f, 0f, 0.42f, ahora + 40_000_000L, alcance = 0.74f, rapidez = 2.0f, caida = 2.6f)
        despertar()
    }

    private fun caer(ahora: Long, desde: Entrada) {
        entrada = desde
        inicioNs = if (quieto) ahora - (CaidaGota.FIN * 1e9).toLong() else ahora
        if (quieto) return
        val toca = inicioNs + (CaidaGota.CAE * 1e9).toLong()
        for (i in 0..2) ola(0f, 0f, 1f - 0.28f * i, toca + i * 150_000_000L, alcance = 0.78f, rapidez = 1.9f, caida = 2.4f)
    }

    /** El dedo toco el agua (posicion respecto al centro de la caratula). */
    fun tocar(x: Float, y: Float) {
        if (quieto || sencillo || hayCanvas) return
        ola(x, y, 0.62f, System.nanoTime())
        despertar()
    }

    /** Una linea nueva de letra sale del agua: deja una onda suave en el borde de abajo. */
    fun salpicarLetra() {
        if (quieto || sencillo || hayCanvas || lado <= 0f) return
        ola(0f, lado * 0.46f, 0.20f, System.nanoTime() + 60_000_000L, alcance = 0.50f, rapidez = 2.2f, caida = 3.2f)
        despertar()
    }

    /** Un golpe del compas, con la hora en que se va a oir. Fuerza negativa: se salto el audio, los pendientes sobran. */
    fun golpe(cuandoNs: Long, fuerza: Float) {
        if (fuerza < 0f) {
            val ahora = System.nanoTime()
            olas.forEach { if (it.delCompas && it.naceNs > ahora) { it.fuerza = 0f; it.delCompas = false } }
            return
        }
        if (quieto || sencillo || hayCanvas) return
        ola(0f, 0f, FUERZA_MAXIMA * (0.30f + 0.70f * fuerza), cuandoNs, delCompas = true)
        despertar()
    }

    /** Con la letra abierta la caratula se hunde hasta volverse gota; en pausa el agua se calma. */
    fun hundir(si: Boolean) { hundeA = if (si) 1f else 0f; despertar() }
    fun calmar(si: Boolean) { calmaA = if (si) 1f else 0f; despertar() }

    private fun ola(
        x: Float, y: Float, fuerza: Float, cuando: Long,
        alcance: Float = 0.62f, rapidez: Float = 2.6f, caida: Float = 3.4f, delCompas: Boolean = false,
    ) {
        olas[proximaOla].also {
            it.x = x; it.y = y; it.fuerza = fuerza; it.naceNs = cuando
            it.alcance = alcance; it.rapidez = rapidez; it.caida = caida; it.delCompas = delCompas
        }
        proximaOla = (proximaOla + 1) % olas.size
    }

    // ─── El reloj ──────────────────────────────────────────────────────────

    fun despertar() { despertador.trySend(Unit) }
    suspend fun esperar() { despertador.receive() }

    /** Un cuadro. Devuelve false cuando ya no se mueve nada y se puede dormir. */
    fun paso(ahora: Long): Boolean {
        val vigilar = aLaVista && !sencillo && !hayCanvas && !tapada && hundeA == 0f
        if (!vigilar) vigia.pausa() else if (vigia.cuadro(ahora)) alAtrasarse?.invoke()
        // En el nivel medio el agua va a 60 cuadros aunque la pantalla sea de 120: la mitad del trabajo y se ve igual.
        if (nivel == NivelGota.MEDIO && ahora - pintadoNs in 0L..10_000_000L) return true
        pintadoNs = ahora
        val sigue = avanzar(ahora)
        if (!sigue) vigia.pausa()
        return sigue
    }

    private fun avanzar(ahora: Long): Boolean {
        val dt = if (antesNs == 0L) 0.016f else ((ahora - antesNs) / 1e9f).coerceIn(0f, 0.05f)
        antesNs = ahora
        val l = lado
        if (l <= 0f || portada == null) return false

        hunde = acercar(hunde, hundeA, dt * 8.5f)
        calma = acercar(calma, calmaA, dt * 6.5f)

        if (saleNs != 0L && (ahora - saleNs) / 1e9f >= SALE_S) {
            val lista = enCola
            enCola = null
            saleNs = 0L
            arrastre = 0f
            if (lista != null) {
                portada = lista
                caer(ahora, entradaEnCola)
            } else {
                esperaNs = ahora
            }
        }
        val t = (ahora - inicioNs) / 1e9f
        if (esperaNs != 0L) {
            CaidaGota.esperar((ahora - esperaNs) / 1e9f, l, entradaEnCola, alturaDeCaida, q)
        } else {
            CaidaGota.calcular(t, l, entrada, alturaDeCaida, q)
        }

        // La que se va se encoge hasta ser gota y se sume.
        if (saleNs != 0L) {
            val k = CaidaGota.suave(0f, 1f, (ahora - saleNs) / 1e9f / SALE_S)
            q.esc *= 1f - 0.94f * k
            q.forma *= 1f - k
            q.lente = maxOf(q.lente, k)
            q.disp = maxOf(q.disp, k * 0.8f)
            q.org = 0.06f * k
            q.aura *= 1f - k
        }
        if (hunde > 0.001f) {
            q.esc *= 1f - 0.96f * hunde
            q.forma *= 1f - hunde
            q.lente = maxOf(q.lente, hunde)
            q.aura *= 1f - hunde
            q.hay = q.hay && hunde < 0.985f
            if (hunde > 0.5f) q.gota[2] = 0f
        }
        q.esc *= CaidaGota.mezcla(1f, 0.945f, calma)
        q.comba += -0.16f * (abs(arrastre) / l).coerceAtMost(0.5f)

        var algo = t < CaidaGota.FIN || saleNs != 0L || esperaNs != 0L || abs(hunde - hundeA) > 0.002f || abs(calma - calmaA) > 0.002f
        olas.forEachIndexed { i, o ->
            val w = (ahora - o.naceNs) / 1e9f
            val f = if (o.viva && w > 0f) o.fuerza * exp(-w * o.caida) * CaidaGota.suave(0f, 0.05f, w) else 0f
            if (o.viva && w > 0.3f && f < 0.006f) o.fuerza = 0f
            q.olas[i * 4] = o.x
            q.olas[i * 4 + 1] = o.y
            q.olas[i * 4 + 2] = l * (0.05f + o.alcance * (1f - exp(-maxOf(w, 0f) * o.rapidez)))
            q.olas[i * 4 + 3] = f
            algo = algo || o.viva
        }
        // El golpe tambien se ve en la luz del borde: los avisados por adelantado esperan su hora cada uno.
        var golpe = 0f
        for (o in olas) {
            val w = (ahora - o.naceNs) / 1e9f
            if (o.delCompas && o.viva && w in 0f..1.2f) golpe = maxOf(golpe, o.fuerza / FUERZA_MAXIMA * exp(-w * 5.2f))
        }
        q.luz += 0.34f * golpe
        q.aura += 0.07f * golpe
        val lista = saleNs == 0L && esperaNs == 0L && hunde < 0.01f && (t > 1.35f || quieto)
        if (lista != asentada) asentada = lista
        cuadro++
        return algo
    }

    private fun acercar(a: Float, b: Float, k: Float): Float {
        val r = a + (b - a) * (1f - exp(-k))
        return if (abs(b - r) < 0.0015f) b else r
    }

    private companion object {
        const val SALE_S = 0.20f
        const val FUERZA_MAXIMA = 0.32f
    }
}
