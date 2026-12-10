// Pruebas del reporte de fallas (2.2.0): `node --test equipo/test/fallas.test.mjs`.
import { test } from "node:test";
import assert from "node:assert/strict";
import { limpiarTexto, validarFalla, marcos, tipoDe, firmaDe, versionAlMenos } from "../src/fallas.js";

const AHORA = Date.parse("2026-12-07T20:00:00-05:00");
const PILA = `java.lang.IllegalStateException: no hay cancion
\tat a.b.c.d(Unknown Source:12)
\tat a.b.c.e(Unknown Source:3)
\tat androidx.compose.runtime.f.g(Unknown Source:1)
\tat android.os.Handler.dispatchMessage(Handler.java:106)
\tat android.os.Looper.loop(Looper.java:230)`;
const reporte = (extra = {}) => ({
  instalacion: "3f2a9c1e-7b4d-4e8a-9c2b-1d5e6f7a8b9c", version: "2.2.0", codigo: 40, modelo: "samsung SM-S931B",
  android: "16", sdk: 36, pantalla: "reproductor", memoriaLibreMb: 812, ocurrio: AHORA - 60000, automatico: true,
  error: "java.lang.IllegalStateException: no hay cancion", pila: PILA, ...extra,
});

test("limpia correos, enlaces, rutas y claves; deja nombres de clase", () => {
  assert.equal(limpiarTexto("falló para ana.perez+1@gmail.com"), "falló para [correo]");
  assert.equal(limpiarTexto("GET https://rr3.googlevideo.com/videoplayback?id=123&sig=abc"), "GET https://rr3.googlevideo.com/[…]");
  assert.equal(limpiarTexto("open failed: /storage/emulated/0/Music/mi canción.mp3"), "open failed: [archivo] canción.mp3");
  assert.equal(limpiarTexto("at /data/user/0/com.cglabs.lifemusic/files/x"), "at [archivo]");
  assert.equal(limpiarTexto("Authorization: Bearer eyJhbGciOi.abc"), "Authorization: [oculto] [oculto]");
  assert.equal(limpiarTexto("con Bearer eyJhbGciOi.abc"), "con Bearer [oculto]");
  assert.equal(limpiarTexto("cookie=SAPISID123; x"), "cookie=[oculto]; x");
  assert.equal(limpiarTexto("sesion a3f9c2e1b7d4a3f9c2e1b7d4a3f9c2e1b7d4"), "sesion [clave]");
  assert.equal(limpiarTexto("android.app.ForegroundServiceStartNotAllowedException"), "android.app.ForegroundServiceStartNotAllowedException");
  assert.equal(limpiarTexto("Duplicate key com.cglabs.Algo"), "Duplicate key com.cglabs.Algo");
  assert.equal(limpiarTexto("content://media/external/audio/123"), "[enlace]");
});

test("un reporte bien formado pasa limpio", () => {
  const { falla, error } = validarFalla(reporte({ error: "x.Y: falló con ana@x.co\nsegunda linea" }), AHORA);
  assert.equal(error, undefined);
  assert.equal(falla.error, "x.Y: falló con [correo]");
  assert.equal(falla.automatico, 1);
  assert.equal(falla.memoria, 812);
  assert.equal(validarFalla(reporte({ version: "2.2.0-prueba.4" }), AHORA).falla.version, "2.2.0-prueba.4");
});

test("lo que no cuadra se rechaza o se deja vacío", () => {
  assert.equal(validarFalla(null, AHORA).error, "cuerpo");
  assert.equal(validarFalla(reporte({ instalacion: "abc" }), AHORA).error, "instalacion");
  assert.equal(validarFalla(reporte({ version: "dos" }), AHORA).error, "version");
  assert.equal(validarFalla(reporte({ codigo: 0 }), AHORA).error, "codigo");
  assert.equal(validarFalla(reporte({ error: "  " }), AHORA).error, "error");
  assert.equal(validarFalla(reporte({ pila: 5 }), AHORA).error, "pila");
  const f = validarFalla(reporte({ android: "dieciseis", sdk: 99, pantalla: "<b>", memoriaLibreMb: -1, ocurrio: AHORA - 40 * 86400000, automatico: "si" }), AHORA).falla;
  assert.deepEqual([f.android, f.sdk, f.pantalla, f.memoria, f.ocurrio, f.automatico], [null, null, null, null, null, 0]);
  assert.equal(validarFalla(reporte({ pila: "x".repeat(40000) }), AHORA).falla.pila.length, 24 * 1024);
});

test("firma: misma version y mismos marcos, misma firma; otra version, otra", async () => {
  assert.deepEqual(marcos(PILA, 2), ["a.b.c.d", "a.b.c.e"]);
  assert.equal(tipoDe("java.lang.IllegalStateException: no hay cancion"), "java.lang.IllegalStateException");
  const a = await firmaDe(validarFalla(reporte(), AHORA).falla);
  const b = await firmaDe(validarFalla(reporte({ error: "java.lang.IllegalStateException: otro texto", pila: PILA.replace(":12", ":99") }), AHORA).falla);
  const c = await firmaDe(validarFalla(reporte({ codigo: 41 }), AHORA).falla);
  assert.match(a, /^[0-9a-f]{24}$/);
  assert.equal(a, b);
  assert.notEqual(a, c);
});

test("versiones: igual o más nueva", () => {
  assert.equal(versionAlMenos("2.2.1", "2.2.0"), true);
  assert.equal(versionAlMenos("2.2.0", "2.2.0"), true);
  assert.equal(versionAlMenos("2.1.9", "2.2.0"), false);
  assert.equal(versionAlMenos("2.10.0", "2.9.3"), true);
  assert.equal(versionAlMenos("2.2.0-prueba.4", "2.2.0"), true);
});
