#!/usr/bin/env node
// Pone al día un frente de la Sala de control y deja el avance en su historial (Sala nueva, bloque 3, 04-12-2026).
// Lo corre cada sesión al cerrar una tanda. Usa la sesión de wrangler de CG: no hay claves nuevas y nadie ve un secreto.
//
//   node equipo/avance.mjs <frente> --avance "Qué se hizo" [--detalle "…"] [--estado en-marcha|espera-cg|en-pausa|lista]
//                          [--espera "Qué espera y de quién"] [--version "2.1.3"] [--progreso 0-100] [--sesion "Life Music · …"]
//                          [--remoto]
//
// Sin --remoto escribe en la base local (para probar). Con --remoto escribe en la de la Sala de verdad.
// Frentes: app, tv, carro, web, diseno (los que haya en la tabla «frentes»).
import { execSync } from "node:child_process";
import { randomBytes } from "node:crypto";
import { mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const ESTADOS = ["en-marcha", "espera-cg", "en-pausa", "lista"];
const AQUI = dirname(fileURLToPath(import.meta.url));

function salir(mensaje) {
  console.error(`avance: ${mensaje}`);
  process.exit(1);
}

const [frente, ...resto] = process.argv.slice(2);
if (!frente || frente.startsWith("--") || !/^[a-z0-9-]{1,32}$/.test(frente)) salir("falta el frente (app, tv, carro, web, diseno…).");

const opciones = {};
for (let i = 0; i < resto.length; i++) {
  const clave = resto[i];
  if (clave === "--remoto") {
    opciones.remoto = true;
    continue;
  }
  if (!clave.startsWith("--") || resto[i + 1] === undefined) salir(`no entiendo «${clave}».`);
  opciones[clave.slice(2)] = resto[++i];
}

const conocidas = ["avance", "detalle", "estado", "espera", "version", "progreso", "sesion", "remoto"];
for (const k of Object.keys(opciones)) if (!conocidas.includes(k)) salir(`opción desconocida --${k}.`);
if (!opciones.avance || opciones.avance.trim().length < 3) salir("falta --avance (qué se hizo).");
if (opciones.estado && !ESTADOS.includes(opciones.estado)) salir(`--estado debe ser uno de: ${ESTADOS.join(", ")}.`);
if (opciones.progreso !== undefined && !/^(100|[1-9]?\d)$/.test(opciones.progreso)) salir("--progreso va de 0 a 100.");
if (opciones.estado === "espera-cg" && !opciones.espera) salir("con --estado espera-cg hace falta --espera (qué espera de CG).");

// Texto a SQL: una sola línea, sin caracteres de control, comillas duplicadas y con tope de largo.
const txt = (v, max) => (v === undefined ? null : `'${String(v).replace(/[\u0000-\u001f]/g, " ").trim().slice(0, max).replaceAll("'", "''")}'`);
const ahora = Date.now();

const cambios = [`avance = ${txt(opciones.avance, 300)}`, `actualizado_en = ${ahora}`];
if (opciones.estado) cambios.push(`estado = '${opciones.estado}'`);
// Al salir de «espera a CG» se limpia la espera; si llega una nueva, se pone.
if (opciones.espera !== undefined) cambios.push(`espera = ${txt(opciones.espera, 300)}`);
else if (opciones.estado && opciones.estado !== "espera-cg") cambios.push("espera = null");
if (opciones.version !== undefined) cambios.push(`version = ${txt(opciones.version, 40)}`);
if (opciones.progreso !== undefined) cambios.push(`progreso = ${Number(opciones.progreso)}`);
if (opciones.sesion !== undefined) cambios.push(`sesion = ${txt(opciones.sesion, 80)}`);

const id = randomBytes(12).toString("hex");
const sql = [
  `update frentes set ${cambios.join(", ")} where id = '${frente}';`,
  `insert into avances (id, frente, titulo, detalle, hecho_en) select '${id}', '${frente}', ${txt(opciones.avance, 300)}, ${txt(opciones.detalle, 600) ?? "null"}, ${ahora} where exists (select 1 from frentes where id = '${frente}');`,
  `select id, estado, version, progreso, avance from frentes where id = '${frente}';`,
].join("\n");

const carpeta = mkdtempSync(join(tmpdir(), "avance-"));
const archivo = join(carpeta, "avance.sql");
writeFileSync(archivo, sql, "utf8");
try {
  // Una sola orden armada aquí: lo único variable es la ruta del archivo temporal (lo que escribió la persona va
  // dentro del archivo, nunca en la línea de comandos).
  const salida = execSync(`npx wrangler d1 execute lifemusic-equipo ${opciones.remoto ? "--remote" : "--local"} --json --file "${archivo}"`, {
    cwd: AQUI,
    encoding: "utf8",
    stdio: ["ignore", "pipe", "inherit"],
  });
  const resultados = JSON.parse(salida);
  const fila = resultados.at(-1)?.results?.[0];
  if (!fila) salir(`no existe el frente «${frente}».`);
  console.log(`avance: ${frente} al día (${opciones.remoto ? "Sala de verdad" : "base local"}) · ${fila.estado} · ${fila.version ?? "sin versión"} · ${fila.progreso} %`);
} finally {
  rmSync(carpeta, { recursive: true, force: true });
}
