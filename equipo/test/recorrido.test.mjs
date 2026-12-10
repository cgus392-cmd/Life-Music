// Pruebas del recorrido guiado de la Sala (10-12): `node --test equipo/test`.
import { test } from "node:test";
import assert from "node:assert/strict";
import { leerRecorrido, estadoRecorrido, PARADA } from "../src/logica.js";

test("las paradas aceptan secciones, cuenta, buscador y paradas de adentro", () => {
  for (const p of ["hoja", "mi-pago", "tus-datos", "incidencias-equipo", "cuenta", "buscador", "hoja:toma", "hoja:marcar"]) {
    assert.ok(PARADA.test(p), p);
  }
  for (const p of ["", "Hoja", "hoja:", ":marcar", "a b", "hoja:marcar:otra", "x".repeat(13), "<script>"]) {
    assert.ok(!PARADA.test(p), p);
  }
});

test("leer el cuerpo: lo válido pasa, sin repetidos", () => {
  assert.deepEqual(leerRecorrido({ vistas: ["hoja", "hoja", "cuenta"], fin: "visto" }), {
    vistas: ["hoja", "cuenta"], pausa: null, fin: "visto", retomar: false,
  });
  assert.deepEqual(leerRecorrido({ pausa: "mi-pago" }), { vistas: [], pausa: "mi-pago", fin: null, retomar: false });
  assert.deepEqual(leerRecorrido({ retomar: true }), { vistas: [], pausa: null, fin: null, retomar: true });
});

test("leer el cuerpo: lo que no tiene forma se rechaza", () => {
  assert.equal(leerRecorrido(null), null);
  assert.equal(leerRecorrido({ vistas: "hoja" }), null);
  assert.equal(leerRecorrido({ vistas: ["Hoja"] }), null);
  assert.equal(leerRecorrido({ vistas: ["pausa"] }), null, "las filas especiales no se marcan como vistas");
  assert.equal(leerRecorrido({ vistas: Array.from({ length: 25 }, (_, i) => `p${"abcdefghijklmnopqrstuvwxyz"[i]}`) }), null);
  assert.equal(leerRecorrido({ pausa: "retomado" }), null);
  assert.equal(leerRecorrido({ fin: "a-medias" }), null);
});

test("el estado: vistas en orden, la pausa solo si no se retomó", () => {
  assert.deepEqual(estadoRecorrido([]), { vistas: [], pausa: null, retomado: false });
  assert.deepEqual(
    estadoRecorrido([{ parada: "hoja" }, { parada: "pausa", donde: "mi-pago" }, { parada: "cuenta" }]),
    { vistas: ["cuenta", "hoja"], pausa: "mi-pago", retomado: false },
  );
  assert.deepEqual(
    estadoRecorrido([{ parada: "pausa", donde: "mi-pago" }, { parada: "retomado" }]),
    { vistas: [], pausa: null, retomado: true },
  );
});
