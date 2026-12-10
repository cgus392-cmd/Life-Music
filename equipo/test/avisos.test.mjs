// Pruebas del canal de avisos (2.2.0): `node --test equipo/test`.
import { test } from "node:test";
import assert from "node:assert/strict";
import { enlaceValido, paraValido, validarAviso, estadoAviso, paqueteApp } from "../src/avisos.js";

const AHORA = Date.parse("2026-12-07T15:00:00-05:00");
const H = 3600000;
const base = (extra = {}) => ({ titulo: "Llegó la final", texto: "Desde mañana a las 6:00 a. m.", tipo: "concurso", hasta: AHORA + 48 * H, ...extra });

test("enlaces: solo lifemusic.app por https o una pantalla conocida", () => {
  assert.equal(enlaceValido(""), "");
  assert.equal(enlaceValido(undefined), "");
  assert.equal(enlaceValido("https://lifemusic.app/aguinaldo"), "https://lifemusic.app/aguinaldo");
  assert.equal(enlaceValido("https://www.lifemusic.app/"), "https://www.lifemusic.app/");
  assert.equal(enlaceValido("pantalla:aguinaldo"), "pantalla:aguinaldo");
  assert.equal(enlaceValido("pantalla:cualquiera"), null);
  assert.equal(enlaceValido("http://lifemusic.app/"), null);
  assert.equal(enlaceValido("https://lifemusic.app.otro.com/"), null);
  assert.equal(enlaceValido("https://evil.com/?lifemusic.app"), null);
  assert.equal(enlaceValido("https://u:p@lifemusic.app/"), null);
  assert.equal(enlaceValido("javascript:alert(1)"), null);
  assert.equal(enlaceValido(42), null);
});

test("para: todos, concurso o desde una version", () => {
  assert.equal(paraValido(undefined), "todos");
  assert.equal(paraValido("concurso"), "concurso");
  assert.equal(paraValido("desde:38"), "desde:38");
  assert.equal(paraValido("desde:038"), "desde:38");
  assert.equal(paraValido("desde:0"), null);
  assert.equal(paraValido("algunos"), null);
});

test("un aviso bien escrito pasa y arranca ya si no dice desde", () => {
  const { aviso, error } = validarAviso(base({ notificar: true }), AHORA);
  assert.equal(error, undefined);
  assert.equal(aviso.desde, AHORA);
  assert.equal(aviso.para, "todos");
  assert.equal(aviso.enlace, null);
  assert.equal(aviso.notificar, 1);
  assert.equal(validarAviso(base({ notificar: "si" }), AHORA).aviso.notificar, 0);
});

test("los errores dicen que campo falla", () => {
  assert.equal(validarAviso(null, AHORA).error, "cuerpo");
  assert.equal(validarAviso(base({ titulo: "x".repeat(61) }), AHORA).error, "titulo");
  assert.equal(validarAviso(base({ titulo: "dos\nlineas" }), AHORA).error, "titulo");
  assert.equal(validarAviso(base({ texto: "" }), AHORA).error, "texto");
  assert.equal(validarAviso(base({ texto: "x".repeat(281) }), AHORA).error, "texto");
  assert.equal(validarAviso(base({ tipo: "promo" }), AHORA).error, "tipo");
  assert.equal(validarAviso(base({ enlace: "https://otro.com" }), AHORA).error, "enlace");
  assert.equal(validarAviso(base({ para: "x" }), AHORA).error, "para");
  assert.equal(validarAviso(base({ hasta: "mañana" }), AHORA).error, "fechas");
  assert.equal(validarAviso(base({ desde: AHORA - 2 * H }), AHORA).error, "desde");
  assert.equal(validarAviso(base({ desde: AHORA + 61 * 24 * H }), AHORA).error, "desde");
  assert.equal(validarAviso(base({ hasta: AHORA - H }), AHORA).error, "hasta");
  assert.equal(validarAviso(base({ desde: AHORA + 5 * H, hasta: AHORA + 4 * H }), AHORA).error, "hasta");
  assert.equal(validarAviso(base({ hasta: AHORA + 91 * 24 * H }), AHORA).error, "hasta");
  // el texto puede tener varias lineas
  assert.equal(validarAviso(base({ texto: "Uno\nDos" }), AHORA).aviso.texto, "Uno\nDos");
});

test("estado de un aviso en el tiempo", () => {
  const a = { desde: AHORA, hasta: AHORA + H, retirado_en: null };
  assert.equal(estadoAviso(a, AHORA - 1), "programado");
  assert.equal(estadoAviso(a, AHORA), "vigente");
  assert.equal(estadoAviso(a, AHORA + H), "vencido");
  assert.equal(estadoAviso({ ...a, retirado_en: AHORA }, AHORA), "retirado");
});

test("la app recibe solo lo vigente, lo mas nuevo primero, con los textos remotos", () => {
  const fila = (id, desde, hasta, extra = {}) => ({ id, titulo: id, texto: "t", tipo: "novedad", enlace: null, desde, hasta, para: "todos", notificar: 0, retirado_en: null, ...extra });
  const p = paqueteApp(
    [fila("viejo", AHORA - 2 * H, AHORA + H), fila("nuevo", AHORA - H, AHORA + H, { notificar: 1 }), fila("futuro", AHORA + H, AHORA + 2 * H), fila("retirado", AHORA - H, AHORA + H, { retirado_en: AHORA })],
    [{ clave: "aguinaldo-tope-amigos", texto: "Ya invitaste a 5 amigos en esta ronda." }],
    AHORA,
  );
  assert.equal(p.v, 1);
  assert.deepEqual(p.avisos.map((a) => a.id), ["nuevo", "viejo"]);
  assert.equal(p.avisos[0].notificar, true);
  assert.equal("retirado_en" in p.avisos[0], false);
  assert.deepEqual(p.textos, { "aguinaldo-tope-amigos": "Ya invitaste a 5 amigos en esta ronda." });
});
