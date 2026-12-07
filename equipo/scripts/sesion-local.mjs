// Abre una sesión de PRUEBA en la D1 LOCAL (wrangler dev) para probar la Sala nueva sin pasar por el pase.
// Uso: node equipo/scripts/sesion-local.mjs duenio|supervisor
// Solo toca la base local (--local, fijo). Nunca la de producción. El token queda en
// equipo/.wrangler/sesion-local-<rol>.txt (ignorado por git) y vence en 24 horas.
import { execFileSync } from "node:child_process";
import { createHmac, randomBytes, randomUUID } from "node:crypto";
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const aqui = join(dirname(fileURLToPath(import.meta.url)), "..");
const rol = process.argv[2];
if (!["duenio", "supervisor", "operaciones"].includes(rol)) {
  console.error("Uso: node equipo/scripts/sesion-local.mjs duenio|supervisor|operaciones");
  process.exit(1);
}

const vars = Object.fromEntries(
  readFileSync(join(aqui, ".dev.vars"), "utf8")
    .split(/\r?\n/)
    .filter((l) => l.includes("="))
    .map((l) => [l.slice(0, l.indexOf("=")).trim(), l.slice(l.indexOf("=") + 1).trim().replace(/^"|"$/g, "")]),
);
if (!vars.PIMIENTA) throw new Error("Falta PIMIENTA en equipo/.dev.vars");

const d1 = (sql) => {
  // Con shell (npx es un .cmd en Windows) hay que poner comillas: el SQL solo usa comillas simples.
  const salida = execFileSync("npx", ["wrangler", "d1", "execute", "lifemusic-equipo", "--local", "--json", "--command", `"${sql}"`], {
    cwd: aqui,
    encoding: "utf8",
    shell: true,
    stdio: ["ignore", "pipe", "ignore"],
  });
  return JSON.parse(salida.slice(salida.indexOf("[")))[0].results;
};

// Opcional: el comienzo del nombre, para elegir a una persona (`node scripts/sesion-local.mjs supervisor Marta`).
const nombre = (process.argv[3] || "").replace(/[^\p{L} ]/gu, "");
const filtro = nombre ? ` and nombre like '${nombre}%'` : "";
const persona = d1(`select id from personas where rol = '${rol}' and estado = 'activa'${filtro} order by id limit 1`)[0];
if (!persona) throw new Error(`No hay ninguna persona activa con rol ${rol} en la base local.`);

const token = randomBytes(32).toString("hex");
const huella = createHmac("sha256", vars.PIMIENTA).update(`sesion:${token}`).digest("hex");
const ahora = Date.now();
d1(
  `insert into sesiones (id, persona_id, huella, aparato, creada_en, vista_en, vence_en) values ('${randomUUID()}', '${persona.id}', '${huella}', 'Prueba local', ${ahora}, ${ahora}, ${ahora + 86400000})`,
);

const archivo = join(aqui, ".wrangler", `sesion-local-${rol}.txt`);
writeFileSync(archivo, token);
console.log(`Sesión local de ${rol} abierta por 24 horas. Token en ${archivo}`);
