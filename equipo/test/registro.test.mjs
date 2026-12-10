// Pruebas del registro en línea (2.2.0): `node --test equipo/test/registro.test.mjs`.
import { test } from "node:test";
import assert from "node:assert/strict";
import { contadores, validarSenal, etiquetaAnonima, proximaSenal, TOPE_DIA, INTERVALO_S } from "../src/registro.js";

const AHORA = Date.parse("2026-12-07T21:00:00-05:00");
const ID = "3f2a9c1e-7b4d-4e8a-9c2b-1d5e6f7a8b9c";
const senal = (extra = {}) => ({
  instalacion: ID, version: "2.2.0", codigo: 40, modelo: "samsung SM-S931B", android: "16", sdk: 36, idioma: "es-CO",
  pantalla: "reproductor", sonando: true, minutosApp: 42, minutosEscucha: 30,
  funciones: { "mixed-editor": 2, bandas: 1 }, compartido: { cancion: 3 },
  permiso: { version: 1, estadisticas: true, nombre: true, en: AHORA - 3600000 }, nombre: "Camilo", menor: false, ...extra,
});

test("sin el sí a Estadísticas no se guarda nada", () => {
  assert.equal(validarSenal(senal({ permiso: undefined }), AHORA).error, "sin-permiso");
  assert.equal(validarSenal(senal({ permiso: { version: 1, estadisticas: false } }), AHORA).error, "sin-permiso");
  assert.equal(validarSenal(senal({ permiso: { estadisticas: true } }), AHORA).error, "sin-permiso");
});

test("el nombre solo con su sí y si no es menor", () => {
  assert.equal(validarSenal(senal(), AHORA).senal.nombre, "Camilo");
  assert.equal(validarSenal(senal({ permiso: { version: 1, estadisticas: true, nombre: false } }), AHORA).senal.nombre, null);
  assert.equal(validarSenal(senal({ menor: true }), AHORA).senal.nombre, null);
  assert.equal(validarSenal(senal({ nombre: "x".repeat(41) }), AHORA).senal.nombre, null);
  assert.equal(validarSenal(senal({ nombre: "dos\nlineas" }), AHORA).senal.nombre, null);
});

test("una señal bien hecha queda lista para guardar", () => {
  const s = validarSenal(senal(), AHORA).senal;
  assert.equal(s.dia, "2026-12-07");
  assert.equal(s.sonando, 1);
  assert.equal(s.pantalla, "reproductor");
  assert.equal(s.permisoVersion, 1);
  assert.equal(s.permisoEn, AHORA - 3600000);
  assert.equal(s.funciones, '{"mixed-editor":2,"bandas":1}');
  assert.equal(s.compartido, '{"cancion":3}');
});

test("lo raro se descarta sin romper", () => {
  const s = validarSenal(senal({ pantalla: "secreta", idioma: "español", minutosApp: 99999, minutosEscucha: -3, sdk: 5, android: "x" }), AHORA).senal;
  assert.deepEqual([s.pantalla, s.idioma, s.minutosApp, s.minutosEscucha, s.sdk, s.android], [null, null, 1440, 0, null, null]);
  assert.equal(validarSenal(senal({ instalacion: "no" }), AHORA).error, "instalacion");
  assert.equal(validarSenal(senal({ version: "?" }), AHORA).error, "version");
  // el permiso con fecha imposible toma la hora de llegada
  assert.equal(validarSenal(senal({ permiso: { version: 1, estadisticas: true, en: 5 } }), AHORA).senal.permisoEn, AHORA);
});

test("contadores: claves cortas, enteros chicos, solo las permitidas", () => {
  assert.deepEqual(contadores({ bandas: 2, "Mixed Editor": 1, tv: 0, dj: -1, gota: 1.5, letras: 20000, ok: 3 }), { bandas: 2, ok: 3 });
  assert.deepEqual(contadores({ cancion: 1, secreto: 4 }, ["cancion"]), { cancion: 1 });
  assert.deepEqual(contadores([1, 2]), {});
  assert.deepEqual(contadores(null), {});
});

test("anónimo y cuándo volver", () => {
  assert.equal(etiquetaAnonima(ID), "Anónimo · 3F2A");
  assert.equal(proximaSenal(0), INTERVALO_S);
  assert.equal(proximaSenal(TOPE_DIA * 0.9), 1800);
  assert.equal(proximaSenal(TOPE_DIA), 3600);
});
