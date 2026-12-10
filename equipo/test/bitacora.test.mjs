// Pruebas de la bitacora en paginas (bloque 6): `node --test equipo/test/bitacora.test.mjs`.
import { test } from "node:test";
import assert from "node:assert/strict";
import { GRUPOS_BITACORA, POR_PAGINA, consultaBitacora, paginaDe } from "../src/bitacora.js";

const CG = { duenio: true, yoId: "00000000-0000-4000-8000-000000000001" };
const MARTA = { duenio: false, yoId: "00000000-0000-4000-8000-000000000005" };
const OTRA = "00000000-0000-4000-8000-000000000004";
const q = (texto) => new URLSearchParams(texto);

test("sin filtros, CG lee todo desde lo más nuevo, una fila de más para saber si sigue", () => {
  const c = consultaBitacora(q(""), CG);
  assert.equal(c.error, undefined);
  assert.doesNotMatch(c.sql, / where /);
  assert.match(c.sql, /order by b\.id desc limit 51$/);
  assert.deepEqual(c.valores, []);
});

test("la persona del equipo solo ve lo suyo, aunque pida a otra en la URL", () => {
  const c = consultaBitacora(q(`persona=${OTRA}`), MARTA);
  assert.match(c.sql, /where b\.persona_id = \?/);
  assert.deepEqual(c.valores, [MARTA.yoId]);
  assert.doesNotMatch(c.sql, /persona_id = \? and b\.persona_id/);
});

test("CG filtra por persona, por grupo y pagina con el cursor", () => {
  const c = consultaBitacora(q(`antes=120&persona=${OTRA}&grupo=legal`), CG);
  assert.match(c.sql, /where b\.id < \? and b\.persona_id = \? and b\.accion in \(\?, \?, \?, \?, \?, \?\)/);
  assert.deepEqual(c.valores, [120, OTRA, ...GRUPOS_BITACORA.legal]);
});

test("lo que no cuadra se rechaza: cursor, persona y grupo", () => {
  assert.equal(consultaBitacora(q("antes=abc"), CG).error, "antes");
  assert.equal(consultaBitacora(q("antes=0"), CG).error, "antes");
  assert.equal(consultaBitacora(q("antes=1.5"), CG).error, "antes");
  assert.equal(consultaBitacora(q("persona=1 or 1=1"), CG).error, "persona");
  assert.equal(consultaBitacora(q("grupo=constructor"), CG).error, "grupo");
  assert.equal(consultaBitacora(q("grupo=todo"), CG).error, "grupo");
});

test("ningún valor del usuario entra en el texto de la consulta", () => {
  const c = consultaBitacora(q(`antes=99&persona=${OTRA}&grupo=entradas`), CG);
  assert.doesNotMatch(c.sql, /99|0000-4000|pase-impreso/);
});

test("cada acción está en un solo grupo", () => {
  const todas = Object.values(GRUPOS_BITACORA).flat();
  assert.equal(new Set(todas).size, todas.length);
});

test("la página corta la fila de más y dice desde dónde sigue", () => {
  const filas = (n) => Array.from({ length: n }, (_, k) => ({ id: 1000 - k }));
  assert.deepEqual(paginaDe(filas(3)), { filas: filas(3), siguiente: null });
  const llena = paginaDe(filas(POR_PAGINA + 1));
  assert.equal(llena.filas.length, POR_PAGINA);
  assert.equal(llena.siguiente, 1000 - (POR_PAGINA - 1));
  assert.equal(paginaDe(filas(POR_PAGINA)).siguiente, null);
});
