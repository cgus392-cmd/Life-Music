// Concurso navideño: la logica pura. Correr con `node --test test/` desde comunidad/.
import test from "node:test";
import assert from "node:assert/strict";
import {
  apodoValido, censurar, clasificados, cuantosPasan, diaEnColombia, diasValidos, etapaDelDia, etapaEn, etapasHasta, generarCodigo,
  invitacionActiva, ordenOculto, ordenar, puntosDeEscucha, tablaOculta,
} from "../src/concurso.js";

const ETAPAS = [
  { id: "inscripcion", desde: "2026-11-16T00:00:00-05:00", hasta: "2026-11-18T00:00:00-05:00", pasan: null },
  { id: "ronda1", desde: "2026-11-18T00:00:00-05:00", hasta: "2026-11-22T00:00:00-05:00", pasan: 8 },
  { id: "semifinal", desde: "2026-11-22T00:00:00-05:00", hasta: "2026-11-26T00:00:00-05:00", pasan: 4 },
  { id: "final", desde: "2026-11-26T00:00:00-05:00", hasta: "2026-11-30T00:00:00-05:00", pasan: 3 },
];

test("el publico solo ve la inicial, siempre con el mismo largo", () => {
  assert.equal(censurar("Cami_42"), "C•••••");
  assert.equal(censurar("ñoño"), "Ñ•••••");
  assert.equal(censurar("  ab"), "A•••••");
  assert.equal(censurar(""), "?•••••");
  assert.equal(censurar(null), "?•••••");
  assert.equal(censurar("Jo").length, censurar("Josefina Martinez").length);
});

test("la etapa en curso respeta la hora de Colombia", () => {
  assert.equal(etapaEn(ETAPAS, Date.parse("2026-11-17T23:59:00-05:00")).id, "inscripcion");
  assert.equal(etapaEn(ETAPAS, Date.parse("2026-11-18T00:00:00-05:00")).id, "ronda1");
  assert.equal(etapaEn(ETAPAS, Date.parse("2026-11-29T23:00:00-05:00")).id, "final");
  assert.equal(etapaEn(ETAPAS, Date.parse("2026-11-30T00:00:00-05:00")), null);
  assert.equal(etapaEn(ETAPAS, Date.parse("2026-11-15T12:00:00-05:00")), null);
  // A las 11 p. m. de Colombia ya es otro dia en UTC: el dia es el de aca.
  assert.equal(diaEnColombia(Date.parse("2026-11-20T23:30:00-05:00")), "2026-11-20");
});

test("lo escuchado en la inscripcion suma para la ronda 1", () => {
  assert.equal(etapaDelDia(ETAPAS, "2026-11-16"), "ronda1");
  assert.equal(etapaDelDia(ETAPAS, "2026-11-21"), "ronda1");
  assert.equal(etapaDelDia(ETAPAS, "2026-11-22"), "semifinal");
  assert.equal(etapaDelDia(ETAPAS, "2026-12-01"), null);
});

test("escuchar: 1 punto cada 10 minutos, tope de 30 al dia y sin contar dos veces", () => {
  assert.equal(puntosDeEscucha(0, 25), 10); // 5 luces cada 10 min (CG, 05-12)
  assert.equal(puntosDeEscucha(25, 39), 5); // de 2 a 3 bloques
  assert.equal(puntosDeEscucha(39, 39), 0); // el mismo reporte otra vez no suma
  assert.equal(puntosDeEscucha(290, 900), 5); // del bloque 29 al tope de 30 (5 horas)
  assert.equal(puntosDeEscucha(300, 1440), 0);
  assert.equal(puntosDeEscucha(100, 50), 0); // nunca resta
});

test("un invitado cuenta con 30 minutos en 2 dias distintos", () => {
  assert.equal(invitacionActiva(45, ["2026-11-18"]), false);
  assert.equal(invitacionActiva(20, ["2026-11-18", "2026-11-19"]), false);
  assert.equal(invitacionActiva(30, ["2026-11-18", "2026-11-19"]), true);
  assert.equal(invitacionActiva(60, ["2026-11-18", "2026-11-18"]), false);
});

test("pasan los N mejores; con el mismo puntaje, quien llego primero", () => {
  const filas = [
    { id: "a", puntos: 50, ultimo: "2026-11-20 10:00:00" },
    { id: "b", puntos: 80, ultimo: "2026-11-21 09:00:00" },
    { id: "c", puntos: 50, ultimo: "2026-11-19 08:00:00" },
    { id: "d", puntos: 10, ultimo: "2026-11-18 08:00:00" },
  ];
  assert.deepEqual(ordenar(filas).map((f) => f.id), ["b", "c", "a", "d"]);
  assert.deepEqual(clasificados(filas, 2), ["b", "c"]);
});

test("cuantos pasan: el numero fijo o la mitad de arriba con tope de 8", () => {
  assert.equal(cuantosPasan(8, 20), 8);
  assert.equal(cuantosPasan(8, 5), 5);
  assert.equal(cuantosPasan(null, 10), 5);
  assert.equal(cuantosPasan(null, 30), 8);
});

test("codigos, apodos y reportes de minutos", () => {
  let i = 0;
  const codigo = generarCodigo(() => i++ * 7);
  assert.match(codigo, /^[2-9A-HJ-NP-Z]{6}$/);
  assert.equal(apodoValido("Cami_42"), true);
  assert.equal(apodoValido("Ñoño Pérez"), true);
  assert.equal(apodoValido("x"), false);
  assert.equal(apodoValido("<script>"), false);
  assert.deepEqual(diasValidos({ "2026-11-18": 40, "ayer": 10, "2026-11-19": 5000, "2026-11-20": 3.5 }), [["2026-11-18", 40]]);
});

test("las luces se acumulan de ronda en ronda (CG, 03-12)", () => {
  assert.deepEqual(etapasHasta("ronda1"), ["ronda1"]);
  assert.deepEqual(etapasHasta("semifinal"), ["ronda1", "semifinal"]);
  assert.deepEqual(etapasHasta("final"), ["ronda1", "semifinal", "final"]);
});

test("en la semifinal y la final la tabla va oculta, y su orden no dice nada de las luces", () => {
  assert.equal(tablaOculta("inscripcion"), false);
  assert.equal(tablaOculta("ronda1"), false);
  assert.equal(tablaOculta("semifinal"), true);
  assert.equal(tablaOculta("final"), true);
  const filas = [
    { id: "z", apodo: "beto", puntos: 900 },
    { id: "a", apodo: "Ana", puntos: 10 },
    { id: "m", apodo: "Bea", puntos: 500 },
  ];
  assert.deepEqual(ordenOculto(filas).map((f) => f.id), ["a", "m", "z"]);
  assert.deepEqual(ordenOculto([...filas].reverse()).map((f) => f.id), ["a", "m", "z"]);
});
