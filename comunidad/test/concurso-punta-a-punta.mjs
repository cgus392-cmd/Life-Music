// Prueba de punta a punta del Concurso navideño. Se corre con el Worker local: `npx wrangler dev --local --port 8799` (desde comunidad/,
// con schema.sql y concurso-navideno.sql aplicados con --local, las fechas de nav_etapas movidas a hoy y las tablas nav_* vacías).
// Luego: node test/concurso-punta-a-punta.mjs
import { createHash, randomUUID } from "node:crypto";
const B = "http://127.0.0.1:8799";
const post = async (r, cuerpo) => (await fetch(B + r, { method: "POST", body: JSON.stringify(cuerpo) })).json();
const get = async (r) => (await fetch(B + r)).json();
const hex = (s) => createHash("sha256").update(s).digest("hex");
let fallas = 0;
const ok = (cond, nombre, extra = "") => { console.log((cond ? "✔ " : "✖ ") + nombre + (cond ? "" : "  → " + JSON.stringify(extra))); if (!cond) fallas++; };
const hoy = new Date(Date.now() - 5 * 3600000).toISOString().slice(0, 10);
const ayer = new Date(Date.now() - 29 * 3600000).toISOString().slice(0, 10);

function persona(apodo) {
  return { id: randomUUID(), secreto: hex(randomUUID()), apodo, nombre: apodo + " Prueba", correo: apodo.toLowerCase() + "@ejemplo.com", mayor: true, acepta: true, aparato: hex("tel-" + apodo) };
}
const ana = persona("Ana"), beto = persona("Beto"), caro = persona("Caro");

const ra = await post("/concurso/inscribirse", ana);
ok(ra.ok && /^[2-9A-HJ-NP-Z]{6}$/.test(ra.codigo) && ra.link.endsWith(ra.codigo), "Ana se inscribe y recibe su codigo y su link", ra);
ok((await post("/concurso/inscribirse", ana)).yaEstabas === true, "inscribirse otra vez devuelve el mismo codigo");
ok((await post("/concurso/inscribirse", { ...persona("Ana"), aparato: hex("otro") })).error === "apodo-tomado", "el apodo no se repite");
ok((await post("/concurso/inscribirse", { ...persona("Dani"), aparato: ana.aparato })).error === "aparato-inscrito", "un telefono, un participante");
ok((await post("/concurso/inscribirse", { ...persona("Eva"), mayor: false })).error === "edad", "hay que ser mayor de edad");
const rb = await post("/concurso/inscribirse", beto);
await post("/concurso/inscribirse", caro);

ok((await get("/concurso/invita?codigo=" + ra.codigo)).apodo === "Ana", "la pagina de invitacion sabe quien invita");

// Invitaciones de Ana
const nuevo1 = hex("nuevo-1"), nuevo2 = hex("nuevo-2");
const conf = await post("/concurso/invitacion", { aparato: nuevo1, codigo: ra.codigo, nuevo: true });
ok(conf.ok && conf.luzPrendida === true, "un telefono nuevo confirma el codigo de Ana y su luz se prende de una (CG, 30-11)", conf);
ok((await post("/concurso/invitacion", { aparato: nuevo1, codigo: rb.codigo, nuevo: true })).error === "ya-invitado", "un telefono solo cuenta una vez");
ok((await post("/concurso/invitacion", { aparato: ana.aparato, codigo: ra.codigo, nuevo: true })).error === "propio", "no te puedes invitar a ti mismo");
ok((await post("/concurso/invitacion", { aparato: beto.aparato, codigo: ra.codigo, nuevo: true })).error === "ya-participa", "un participante no cuenta como invitado");
ok((await post("/concurso/invitacion", { aparato: nuevo2, codigo: ra.codigo, nuevo: false })).error === "no-nuevo", "solo cuenta un telefono que abre la app por primera vez");

// El invitado escucha: ya estaba activo desde que confirmo el codigo; escuchar no vuelve a pagar
let r = await post("/concurso/escucha", { aparato: nuevo1, dias: { [ayer]: 15, [hoy]: 20 } });
ok(r.ok && r.invitacionActivada === false, "la invitacion no se paga dos veces", r);

// Escucha de los participantes
r = await post("/concurso/escucha", { id: beto.id, secreto: beto.secreto, aparato: beto.aparato, dias: { [hoy]: 95 } });
ok(r.sumados === 9, "Beto: 95 minutos = 9 puntos", r);
r = await post("/concurso/escucha", { id: beto.id, secreto: beto.secreto, aparato: beto.aparato, dias: { [hoy]: 95 } });
ok(r.sumados === 0, "el mismo reporte no suma dos veces", r);
r = await post("/concurso/escucha", { id: beto.id, secreto: beto.secreto, aparato: beto.aparato, dias: { [hoy]: 1000 } });
ok(r.sumados === 21, "tope de 30 puntos al dia", r);
r = await post("/concurso/escucha", { id: caro.id, secreto: "malo", aparato: caro.aparato, dias: { [hoy]: 100 } });
ok(r.sumados === 0, "con el secreto equivocado no suma", r);

// Misiones
r = await post("/concurso/evento", { id: caro.id, secreto: caro.secreto, tipo: "mezcla" });
ok(r.sumados === 15, "Caro mezcla una lista: 15", r);
r = await post("/concurso/evento", { id: caro.id, secreto: caro.secreto, tipo: "mezcla" });
ok(r.sumados === 0, "la misma mision no suma dos veces en la ronda", r);
r = await post("/concurso/evento", { id: caro.id, secreto: caro.secreto, tipo: "calificar" });
ok(r.sumados === 10, "calificar: 10", r);
r = await post("/concurso/evento", { id: caro.id, secreto: caro.secreto, tipo: "trampa" });
ok(r.error === "tipo", "una mision que no existe se rechaza", r);

// Estados
const ea = await post("/concurso/mi-estado", { id: ana.id, secreto: ana.secreto });
ok(ea.puntos === 50 && ea.invitados.activos === 1 && ea.sigue, "Ana: 50 puntos por su invitado activo", ea);
const e = await get("/concurso/estado");
ok(e.participantes === 3 && e.tabla[0].apodo === "A•••••" && e.tabla[0].puntos === 50 && e.tabla[1].apodo === "B•••••", "la tabla publica, solo con la inicial: A 50, B 30, C 25", e.tabla);
ok(!JSON.stringify(e).includes("Ana") && !JSON.stringify(e).includes("Beto"), "la tabla publica no muestra apodos completos");
ok(!JSON.stringify(e).includes("@"), "la tabla publica no muestra correos");

// Desde el navegador (con Origin) no se puede escribir
const conOrigen = await (await fetch(B + "/concurso/evento", { method: "POST", headers: { origin: "https://lifemusic.app" }, body: "{}" })).json();
ok(conOrigen.error === "solo-app", "las escrituras solo desde la app", conOrigen);

// Padrinos de luces (iPhone, 01-12): se inscriben desde la web, prenden luces y no compiten
const web = async (r, cuerpo) => (await fetch(B + r, { method: "POST", headers: { origin: "https://lifemusic.app", "content-type": "application/json" }, body: JSON.stringify(cuerpo) })).json();
const pad = await web("/concurso/padrino", { apodo: "Iris", nombre: "Iris Prueba", correo: "iris@ejemplo.co", mayor: true, acepta: true, espera: 3000 });
ok(pad.ok && pad.padrino && /^[2-9A-HJ-NP-Z]{6}$/.test(pad.codigo) && pad.secreto, "un padrino de iPhone se inscribe desde la web y recibe su link", pad);
ok((await web("/concurso/padrino", { apodo: "Iris2", nombre: "Iris", correo: "iris@ejemplo.co", mayor: true, acepta: true, espera: 3000 })).error === "correo-inscrito", "un correo, un padrino");
ok((await web("/concurso/padrino", { apodo: "Robo", nombre: "Robo", correo: "r@ejemplo.co", mayor: true, acepta: true, espera: 100 })).error === "rapido", "un robot que llena al instante no entra");
const amigo = hex("nuevo-iphone-1");
const luz = await post("/concurso/invitacion", { aparato: amigo, codigo: pad.codigo, nuevo: true });
ok(luz.ok && luz.luzPrendida === true, "un amigo con Android confirma el codigo del padrino y prende su luz", luz);
const ep = await web("/concurso/mi-estado", { id: pad.id, secreto: pad.secreto });
ok(ep.ok && ep.invitados.activos === 1 && ep.puesto === null, "el padrino ve su luz desde la web y no tiene puesto", ep);
const e2 = await get("/concurso/estado");
ok(e2.participantes === 3 && !e2.tabla.some((f) => f.apodo === "I•••••"), "el padrino no entra en la tabla de premios", e2.tabla);
ok(e2.padrinos.length === 1 && e2.padrinos[0].apodo === "I•••••" && e2.padrinos[0].luces === 1, "la lista de padrinos, solo con la inicial", e2.padrinos);

console.log(fallas ? `\n${fallas} fallas` : "\nTodo bien");
process.exit(fallas ? 1 : 0);
