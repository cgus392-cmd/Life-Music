/*
 * Life Music — el agua del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import org.intellij.lang.annotations.Language

/*
 * 2.1.x · Reproductor «Gota» (pedido de CG, 24-11). La cancion cae como una gota con la caratula adentro, de cabeza
 * como se ve por una gota de verdad; al tocar el agua suelta el aro, la imagen pasa por el foco y se endereza. Despues
 * la caratula queda como la superficie del agua: el bombo y el dedo la mueven.
 *
 * La forma es un solo campo de distancias (cuerpo + gota que cae + salpicaduras unidas como agua). Todo sale
 * premultiplicado y transparente donde no hay efecto, para ir encima del fondo que sea.
 */

@Language("AGSL")
private const val FONDO = """
uniform shader uFondo;
uniform float2 uTam;
float azar(float2 p) { return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))); }
float3 fondo(float2 xy) {
    float3 c = uFondo.eval(clamp(xy, float2(0.5), uTam - 0.5)).rgb;
    float v = xy.y / uTam.y;
    c *= mix(1.0, 0.50, smoothstep(0.30, 1.0, v));
    c *= mix(0.86, 1.0, smoothstep(0.0, 0.16, v));
    return c;
}
"""

/** El fondo quieto: los colores de la caratula, con un tramado de medio paso para que el degradado no se vea a franjas. */
@Language("AGSL")
internal const val SHADER_FONDO = FONDO + """
uniform float uAlfa;
half4 main(float2 xy) {
    float3 c = fondo(xy) + (azar(xy) - 0.5) / 255.0 * 1.6;
    return half4(half3(clamp(c, 0.0, 1.0) * uAlfa), half(uAlfa));
}
"""

@Language("AGSL")
internal const val SHADER_AGUA = FONDO + """
uniform shader uPortada;
uniform float uPortadaTam;
uniform float2 uCentro;
uniform float uLado;
uniform float uRadio;
uniform float uEsc;
uniform float uForma;
uniform float uOrg;
uniform float uFase;
uniform float uComba;
uniform float uHay;
uniform float3 uGota;
uniform float uEstira;
uniform float2 uDir;
uniform float3 uSat[3];
uniform float uVida;
uniform float uFoco;
uniform float uLente;
uniform float uDisp;
uniform float uLuz;
uniform float4 uOla[6];
uniform float3 uAro[2];
uniform float3 uTinteA;
uniform float3 uTinteB;
uniform float uAura;
uniform float uTodo;

float unir(float a, float b, float k) {
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}
float caja(float2 p, float h, float r) {
    float2 b = abs(p) - float2(h - r);
    return length(max(b, float2(0.0))) + min(max(b.x, b.y), 0.0) - r;
}
float cuerpo(float2 p) {
    float h = uLado * 0.5 * uEsc;
    float2 q = p;
    q.x *= 1.0 + uComba * (1.0 - min(1.0, p.y * p.y / (h * h)));
    q.y *= 1.0 + uComba * 0.7 * (1.0 - min(1.0, p.x * p.x / (h * h)));
    float d = caja(q, h, min(uRadio * mix(1.0, 1.9, 1.0 - uForma), h));
    if (uForma < 0.999) {
        float a = atan(p.y, p.x);
        float r = h * 1.03 * (1.0 + uOrg * (0.55 * sin(3.0 * a + uFase * 1.7) + 0.30 * sin(5.0 * a - uFase * 1.1) + 0.15 * sin(2.0 * a + uFase * 2.3)));
        d = mix(length(p) - r, d, uForma);
    }
    return d;
}
float escena(float2 p) {
    float d = 100000.0;
    if (uHay > 0.5) { d = cuerpo(p); }
    if (uGota.z > 0.5) {
        float2 g = p - uGota.xy;
        float l = dot(g, uDir);
        float2 t = g - uDir * l;
        float k = l < 0.0 ? 1.0 + uEstira : 1.0;
        float ancho = 1.0 - 0.42 * uEstira * smoothstep(0.0, 1.0, max(-l, 0.0) / (uGota.z * (1.0 + uEstira)));
        float dg = (length(float2(l / k, length(t) / max(ancho, 0.2))) - uGota.z) * min(ancho, 1.0);
        d = unir(d, dg, uGota.z * 0.9);
    }
    for (int i = 0; i < 3; i++) {
        if (uSat[i].z > 0.4) { d = unir(d, length(p - uSat[i].xy) - uSat[i].z, uSat[i].z * 2.2); }
    }
    return d;
}
float2 olas(float2 p) {
    float2 s = float2(0.0);
    float an = uLado * 0.085;
    for (int i = 0; i < 6; i++) {
        if (uOla[i].w > 0.002) {
            float2 q = p - uOla[i].xy;
            float r = length(q) + 0.001;
            float e = (r - uOla[i].z) / an;
            s += q / r * (cos(e * 2.6) * exp(-e * e * 0.9)) * uOla[i].w;
        }
    }
    return s;
}
float3 tinte(float2 n) { return mix(uTinteB, uTinteA, 0.5 + 0.5 * dot(n, float2(0.5525, -0.8337))); }
float3 portada(float2 p) {
    float2 uv = clamp(p / uLado * uFoco + 0.5, float2(0.002), float2(0.998));
    return uPortada.eval(uv * uPortadaTam).rgb;
}

half4 main(float2 xy) {
    float2 p = xy - uCentro;
    float2 L = float2(-0.5026, -0.8645);
    float d = escena(p);
    float rr = length(p) + 0.001;
    float h0 = uLado * 0.5;

    // Afuera: los aros doblan el fondo, la caratula deja su sombra y un resplandor de sus colores.
    float2 desp = float2(0.0);
    float3 luz = float3(0.0);
    float velo = 0.0;
    for (int i = 0; i < 2; i++) {
        if (uAro[i].y > 0.004) {
            float forma = smoothstep(h0 * 0.75, h0 * 1.70, uAro[i].x);
            float da = mix(rr, caja(p, h0, uRadio * 3.2) + h0, forma) - uAro[i].x;
            float s = uAro[i].z;
            float e = da / s;
            float g = exp(-e * e);
            float2 dir = p / rr;
            desp += dir * (-e * g) * s * 1.5 * uAro[i].y;
            velo = max(velo, g * min(uAro[i].y * 1.6, 1.0));
            float w = 1.35;
            float3 linea = float3(exp(-((da - 2.0) / w) * ((da - 2.0) / w)), exp(-(da / w) * (da / w)), exp(-((da + 2.0) / w) * ((da + 2.0) / w)));
            float lado = dot(dir, L);
            float cara = 0.35 + 0.65 * pow(0.5 - 0.5 * lado, 1.4) + 0.35 * pow(0.5 + 0.5 * lado, 2.0);
            luz += linea * mix(float3(1.0), tinte(dir) * 1.5, 0.62) * cara * uAro[i].y;
            luz += tinte(dir) * g * 0.05 * uAro[i].y;
        }
    }
    float sombra = 0.0;
    if (uHay > 0.5) {
        sombra = 0.42 * clamp(uVida * 1.2, 0.0, 1.0) * exp(-max(cuerpo(p - float2(0.0, uLado * 0.035)), 0.0) / (uLado * 0.075));
        luz += mix(uTinteA, uTinteB, 0.5) * uAura * exp(-pow(max(d, 0.0) / (uLado * 0.24), 1.15));
    }
    float3 rgb = fondo(xy + desp) * (1.0 - sombra) * velo;
    float a = velo + (1.0 - velo) * sombra;
    rgb += luz;
    a = max(a, max(luz.r, max(luz.g, luz.b)));

    // Adentro: agua con la caratula.
    if (d < 1.5) {
        float e1 = 1.5;
        float2 n = float2(escena(p + float2(e1, 0.0)) - escena(p - float2(e1, 0.0)), escena(p + float2(0.0, e1)) - escena(p - float2(0.0, e1)));
        n = n / (length(n) + 0.0001);
        float cayendo = uHay < 0.5 ? 1.0 : 0.0;
        float ancho = cayendo > 0.5 ? uGota.z * 1.2 : mix(uLado * 0.028, uLado * 0.16, uLente);
        float borde = clamp(1.0 + d / ancho, 0.0, 1.0);
        float curva = 1.0 - sqrt(max(1.0 - borde * borde, 0.0));
        float2 s = olas(p);
        float2 ref = -n * curva * ancho * mix(0.32, 1.25, uLente) + s * uLado * 0.030;
        float2 q = cayendo > 0.5 ? (p - uGota.xy) * (uLado * 0.47 / uGota.z) : p * mix(1.0 / max(uEsc, 0.2), 1.0, smoothstep(0.6, 1.0, uEsc));
        float k = 0.10 + uDisp * 0.55;
        float3 c = portada(q + ref);
        if (uDisp > 0.01 || curva > 0.01) {
            c.r = portada(q + ref * (1.0 + k)).r;
            c.b = portada(q + ref * (1.0 - k)).b;
        }
        if (uVida < 0.999) { c = mix(fondo(xy + ref * 1.6) * 1.10 + 0.045, c, uVida); }
        c += dot(s, L) * 0.30 * mix(float3(1.0), tinte(p / rr), 0.35);
        float f = (d + 1.6) / 1.9;
        float nl = dot(n, L);
        float cara = 0.18 + 0.82 * pow(max(nl, 0.0), 1.6) + 0.46 * pow(max(-nl, 0.0), 2.2);
        c += exp(-f * f) * cara * mix(float3(1.0), tinte(n) * 1.35, 0.45) * uLuz;
        c += curva * 0.10 * max(nl, 0.0) * uLente;
        c *= 1.0 - 0.16 * curva * max(-nl, 0.0) * uLente;
        if (cayendo > 0.5 || uForma < 0.8) {
            float2 b = (cayendo > 0.5 ? (p - uGota.xy) / uGota.z : p / (h0 * uEsc)) - float2(-0.36, -0.46);
            c += exp(-dot(b, b) * 16.0) * 0.55 * (1.0 - smoothstep(0.25, 0.8, uForma));
        }
        float m = 1.0 - smoothstep(-0.9, 0.9, d);
        rgb = mix(rgb, clamp(c, 0.0, 1.0), m);
        a = mix(a, 1.0, m);
    }
    a = clamp(a, 0.0, 1.0);
    rgb = clamp(rgb + (azar(xy) - 0.5) / 255.0 * step(0.02, a), 0.0, 1.0);
    return half4(half3(min(rgb, float3(a))) * half(uTodo), half(a * uTodo));
}
"""

/** El shader del agua con sus entradas ya puestas; se arma una vez y solo cambian los numeros. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class PintorDeAgua {
    val shader = RuntimeShader(SHADER_AGUA)
    private var portadaPuesta: PortadaGota? = null
    private var ancho = 0f
    private var alto = 0f

    fun entradas(portada: PortadaGota, ancho: Float, alto: Float) {
        if (portada === portadaPuesta && ancho == this.ancho && alto == this.alto) return
        portadaPuesta = portada
        this.ancho = ancho
        this.alto = alto
        shader.setInputShader("uPortada", pincel(portada.nitida))
        shader.setInputShader("uFondo", pincelDeFondo(portada, ancho, alto))
        shader.setFloatUniform("uPortadaTam", portada.nitida.width.toFloat())
        shader.setFloatUniform("uTam", ancho, alto)
        shader.setFloatUniform("uTinteA", portada.tinteA)
        shader.setFloatUniform("uTinteB", portada.tinteB)
    }

    fun numeros(q: CuadroGota, cx: Float, cy: Float, lado: Float, radio: Float, todo: Float) = shader.run {
        setFloatUniform("uCentro", cx, cy)
        setFloatUniform("uLado", lado)
        setFloatUniform("uRadio", radio)
        setFloatUniform("uEsc", q.esc)
        setFloatUniform("uForma", q.forma)
        setFloatUniform("uOrg", q.org)
        setFloatUniform("uFase", q.fase)
        setFloatUniform("uComba", q.comba)
        setFloatUniform("uHay", if (q.hay) 1f else 0f)
        setFloatUniform("uGota", q.gota)
        setFloatUniform("uEstira", q.estira)
        setFloatUniform("uDir", q.dir)
        setFloatUniform("uSat", q.sat)
        setFloatUniform("uVida", q.vida)
        setFloatUniform("uFoco", q.foco)
        setFloatUniform("uLente", q.lente)
        setFloatUniform("uDisp", q.disp)
        setFloatUniform("uLuz", q.luz)
        setFloatUniform("uOla", q.olas)
        setFloatUniform("uAro", q.aro)
        setFloatUniform("uAura", q.aura)
        setFloatUniform("uTodo", todo)
    }

    companion object {
        private fun pincel(b: android.graphics.Bitmap) = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            .apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }

        /** El fondo borroso, estirado a toda la pantalla (es tan suave que el estiron no se nota). */
        fun pincelDeFondo(portada: PortadaGota, ancho: Float, alto: Float) = pincel(portada.fondo).apply {
            setLocalMatrix(Matrix().apply { setScale(ancho / portada.fondo.width, alto / portada.fondo.height) })
        }
    }
}
