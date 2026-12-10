/* 2.2.0 · Reporte de fallas (ficha docs/versiones/2.2.0/ficha-tecnica.md §4; probadores 24-11, CG 04-12).
   Cuando la app se cierra sola, el reporte llega a la Sala: con el boton «Enviar a CG LABS» o solo, si la persona
   prendio «Enviar fallos solos». Vive en la base aparte lifemusic-uso (binding USO), que se puede vaciar sin tocar
   la Sala.

   Cuidados:
   - El servidor vuelve a limpiar todo lo que llega: correos, enlaces con datos, rutas de archivos, claves largas.
   - Cupos: 5 reportes por telefono al dia, 20 por conexion y 1.500 en total al dia. Un error que tumbe la app en
     miles de telefonos no puede gastarse el cupo gratis de D1, que es de toda la cuenta (leccion del 06-12).
   - Se agrupan por «firma» (version + tipo de error + los primeros marcos). De cada grupo se guardan hasta 50
     ejemplos; el resto solo suma al contador.
   - Se borran a los 90 dias (Cron diario). Las pilas de la version publicada vienen ofuscadas por R8: se leen con
     el mapping de esa version (retrace), que queda en el PC de CG, nunca en el servidor. */

import { enColombia, texto } from "./logica.js";

export const MAX_REPORTE = 32 * 1024;
export const MAX_PILA = 24 * 1024;
export const CUPO_TELEFONO = 5;
export const CUPO_CONEXION = 20;
export const CUPO_DIA = 1500;
export const EJEMPLOS_POR_GRUPO = 50;
export const DIAS_GUARDADO = 90;
const DIA_MS = 86400000;

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
const VERSION = /^\d{1,2}\.\d{1,2}\.\d{1,3}([-.][0-9a-z]{1,12}){0,3}$/i;

/** Quita lo que no debe guardarse aunque la app ya lo haya quitado. */
export function limpiarTexto(t) {
  return String(t)
    .replace(/[\w.+-]+@[\w-]+(\.[\w-]+)+/g, "[correo]")
    .replace(/\b(https?|content|file):\/\/[^\s"'<>)]+/gi, (u) => {
      const m = /^(https?):\/\/([^/?#\s]+)/i.exec(u);
      return m ? `${m[1]}://${m[2].replace(/^[^@]*@/, "")}/[…]` : "[enlace]";
    })
    .replace(/(\/(data|storage|sdcard|mnt)\/[^\s:"')]+)/g, "[archivo]")
    .replace(/\b(bearer)\s+[^\s,;]+/gi, "$1 [oculto]")
    .replace(/\b(token|cookie|authorization|api[_-]?key|secret|password|clave)(\s*[:=]\s*)[^\s,;&]+/gi, "$1$2[oculto]")
    // Claves largas: 32+ letras y numeros mezclados. Un nombre de clase largo (solo letras) se queda.
    .replace(/[A-Za-z0-9_-]{32,}/g, (s) => (/\d/.test(s) && /[a-z]/i.test(s) ? "[clave]" : s));
}

/** Revisa el reporte que manda la app. Devuelve { error } o { falla } limpio. */
export function validarFalla(c, ahora) {
  if (!c || typeof c !== "object") return { error: "cuerpo" };
  if (typeof c.instalacion !== "string" || !UUID.test(c.instalacion)) return { error: "instalacion" };
  if (typeof c.version !== "string" || !VERSION.test(c.version)) return { error: "version" };
  if (!Number.isInteger(c.codigo) || c.codigo < 1 || c.codigo > 9999) return { error: "codigo" };
  if (typeof c.error !== "string" || !c.error.trim()) return { error: "error" };
  if (c.pila !== undefined && typeof c.pila !== "string") return { error: "pila" };
  const modelo = texto(c.modelo, 80);
  const android = typeof c.android === "string" && /^\d{1,2}(\.\d{1,2}){0,2}$/.test(c.android) ? c.android : null;
  const sdk = Number.isInteger(c.sdk) && c.sdk >= 21 && c.sdk <= 60 ? c.sdk : null;
  const pantalla = typeof c.pantalla === "string" && /^[a-z0-9_-]{1,40}$/i.test(c.pantalla) ? c.pantalla : null;
  const memoria = Number.isInteger(c.memoriaLibreMb) && c.memoriaLibreMb >= 0 && c.memoriaLibreMb <= 65536 ? c.memoriaLibreMb : null;
  const ocurrio = Number.isInteger(c.ocurrio) && c.ocurrio > ahora - 30 * DIA_MS && c.ocurrio < ahora + DIA_MS ? c.ocurrio : null;
  const primera = limpiarTexto(c.error.trim().split(/\r?\n/)[0]).slice(0, 300);
  const pila = limpiarTexto(String(c.pila || "").replace(/\r\n/g, "\n")).slice(0, MAX_PILA);
  return {
    falla: {
      instalacion: c.instalacion, version: c.version, codigo: c.codigo, modelo, android, sdk, pantalla, memoria, ocurrio,
      automatico: c.automatico === true ? 1 : 0, error: primera, pila,
    },
  };
}

/** Los primeros marcos de la pila, sin numero de linea (los «at …»). */
export function marcos(pila, n = 4) {
  return String(pila)
    .split("\n")
    .map((l) => /^\s*at\s+([^\s(]+)/.exec(l))
    .filter(Boolean)
    .slice(0, n)
    .map((m) => m[1]);
}

/** El tipo de error: lo que va antes de «:» en la primera linea (p. ej. java.lang.IllegalStateException). */
export const tipoDe = (error) => String(error).split(":")[0].trim().slice(0, 200);

/** La firma agrupa el mismo error de la misma version. Con R8 los nombres cambian de version a version. */
export async function firmaDe(f) {
  const base = `${f.codigo}|${tipoDe(f.error)}|${marcos(f.pila).join("|")}`;
  const h = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(base));
  return [...new Uint8Array(h)].slice(0, 12).map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** ¿La version a es igual o mas nueva que b? («2.2.1» frente a «2.2.0»; lo que va despues del guion no cuenta). */
export function versionAlMenos(a, b) {
  const p = (v) => String(v).split(/[-+]/)[0].split(".").map((x) => parseInt(x, 10) || 0);
  const x = p(a), y = p(b);
  for (let i = 0; i < 3; i++) if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) > (y[i] || 0);
  return true;
}

// ── Rutas ────────────────────────────────────────────────────────────────────

const json = (cuerpo, estado = 200) =>
  new Response(JSON.stringify(cuerpo), { status: estado, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "x-content-type-options": "nosniff" } });

/** POST /equipo/api/app/fallas — publico (lo manda la app). Nunca devuelve detalles de lo guardado. */
export async function recibirFalla(ctx, { huella }) {
  const { req, env } = ctx;
  const U = env.USO;
  if (!U) return json({ ok: false, error: "sin-uso" }, 503);
  if (!/^application\/json\b/i.test(req.headers.get("content-type") || "")) return json({ ok: false, error: "tipo" }, 415);
  const largo = +(req.headers.get("content-length") || 0);
  if (largo > MAX_REPORTE) return json({ ok: false, error: "grande" }, 413);
  const t = await req.text();
  if (t.length > MAX_REPORTE) return json({ ok: false, error: "grande" }, 413);
  let c;
  try {
    c = JSON.parse(t);
  } catch {
    return json({ ok: false, error: "cuerpo" }, 400);
  }
  const v = validarFalla(c, ctx.ahora);
  if (v.error) return json({ ok: false, error: v.error }, 400);
  const f = v.falla;
  const dia = enColombia(ctx.ahora).fecha;
  const ip = req.headers.get("cf-connecting-ip") || "local";
  const conexion = `ip:${(await huella(ctx.env, "falla-ip", ip)).slice(0, 16)}`;

  const { results: cupos } = await U.prepare("select clave, n from fallas_cupo where dia = ?1 and clave in (?2, ?3, '*')").bind(dia, f.instalacion, conexion).all();
  const n = (k) => (cupos.find((x) => x.clave === k) || { n: 0 }).n;
  if (n(f.instalacion) >= CUPO_TELEFONO || n(conexion) >= CUPO_CONEXION) return json({ ok: false, error: "cupo" }, 429);
  if (n("*") >= CUPO_DIA) return json({ ok: false, error: "lleno" }, 503);

  const firma = await firmaDe(f);
  const grupo = await U.prepare("select veces, resuelta_en from fallas_grupos where firma = ?").bind(firma).first();
  const sube = (clave) => U.prepare("insert into fallas_cupo (clave, dia, n) values (?, ?, 1) on conflict (clave, dia) do update set n = n + 1").bind(clave, dia);
  const lotes = [sube(f.instalacion), sube(conexion), sube("*")];
  // Si estaba resuelta y vuelve en esa version o una mas nueva, se reabre.
  const reabre = grupo && grupo.resuelta_en && versionAlMenos(f.version, grupo.resuelta_en) ? 1 : 0;
  lotes.push(
    U.prepare(
      `insert into fallas_grupos (firma, error, donde, codigo, version, veces, primera, ultima)
       values (?1, ?2, ?3, ?4, ?5, 1, ?6, ?6)
       on conflict (firma) do update set veces = veces + 1, ultima = ?6,
         resuelta_en = case when ?7 = 1 then null else resuelta_en end,
         resuelta_cuando = case when ?7 = 1 then null else resuelta_cuando end,
         reabierta = case when ?7 = 1 then 1 else reabierta end`,
    ).bind(firma, f.error, marcos(f.pila, 1)[0] || null, f.codigo, f.version, ctx.ahora, reabre),
  );
  if (!grupo || grupo.veces < EJEMPLOS_POR_GRUPO) {
    lotes.push(
      U.prepare(
        `insert into fallas (firma, instalacion, recibida, ocurrio, version, codigo, modelo, android, sdk, pantalla, memoria, automatico, pila)
         values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      ).bind(firma, f.instalacion, ctx.ahora, f.ocurrio, f.version, f.codigo, f.modelo, f.android, f.sdk, f.pantalla, f.memoria, f.automatico, f.pila),
    );
  }
  await U.batch(lotes);
  return json({ ok: true });
}

/** Rutas del dueño: /fallas, /fallas/:firma y /fallas/:firma/resuelta. Devuelve null si la ruta no es de aqui. */
export async function rutasDeFallas(ctx, { yo, m, r0, r1, r2, H }) {
  if (r0 !== "fallas") return null;
  const { respuesta, error, leerCuerpo, anotar } = H;
  const U = ctx.env.USO;
  if (!U) return error(ctx, "sin-uso", 503);
  const FIRMA = /^[0-9a-f]{24}$/;

  if (m === "GET" && !r1) {
    const { results } = await U.prepare(
      `select firma, error, donde, codigo, version, veces, primera, ultima, resuelta_en, resuelta_cuando, reabierta
       from fallas_grupos order by resuelta_en is not null, ultima desc limit 200`,
    ).all();
    const hoy = await U.prepare("select n from fallas_cupo where clave = '*' and dia = ?").bind(enColombia(ctx.ahora).fecha).first();
    return respuesta(ctx, { ok: true, grupos: results.map((g) => ({ ...g, reabierta: g.reabierta === 1 })), hoy: hoy ? hoy.n : 0, cupoDia: CUPO_DIA, dias: DIAS_GUARDADO });
  }
  if (m === "GET" && FIRMA.test(r1 || "") && !r2) {
    const grupo = await U.prepare("select * from fallas_grupos where firma = ?").bind(r1).first();
    if (!grupo) return error(ctx, "no-existe", 404);
    const [ejemplos, telefonos, modelos] = await Promise.all([
      U.prepare("select id, recibida, ocurrio, version, modelo, android, sdk, pantalla, memoria, automatico, pila from fallas where firma = ? order by recibida desc limit 20").bind(r1).all(),
      U.prepare("select count(distinct instalacion) as n from fallas where firma = ?").bind(r1).first(),
      U.prepare("select modelo, android, count(*) as n from fallas where firma = ? group by modelo, android order by n desc limit 10").bind(r1).all(),
    ]);
    return respuesta(ctx, {
      ok: true,
      grupo: { ...grupo, reabierta: grupo.reabierta === 1 },
      ejemplos: ejemplos.results.map((e) => ({ ...e, automatico: e.automatico === 1 })),
      telefonos: telefonos ? telefonos.n : 0,
      modelos: modelos.results,
      tope: EJEMPLOS_POR_GRUPO,
    });
  }
  if (m === "POST" && FIRMA.test(r1 || "") && r2 === "resuelta") {
    const c = await leerCuerpo(ctx);
    if (!c) return error(ctx, "cuerpo");
    if (c.reabrir === true) {
      const r = await U.prepare("update fallas_grupos set resuelta_en = null, resuelta_cuando = null where firma = ?").bind(r1).run();
      if (!r.meta.changes) return error(ctx, "no-existe", 404);
      await anotar(ctx, yo.id, "falla", "CG reabrió una falla.");
      return respuesta(ctx, { ok: true });
    }
    if (typeof c.version !== "string" || !VERSION.test(c.version.trim())) return error(ctx, "version");
    const r = await U.prepare("update fallas_grupos set resuelta_en = ?, resuelta_cuando = ?, reabierta = 0 where firma = ?").bind(c.version.trim(), ctx.ahora, r1).run();
    if (!r.meta.changes) return error(ctx, "no-existe", 404);
    await anotar(ctx, yo.id, "falla", `CG marcó una falla como resuelta en la ${c.version.trim()}.`);
    return respuesta(ctx, { ok: true });
  }
  return null;
}

/** Cron diario: borra reportes de mas de 90 dias, grupos sin reportes y cupos viejos. */
export async function limpiarFallas(env, ahora) {
  const U = env.USO;
  if (!U) return;
  const corte = ahora - DIAS_GUARDADO * DIA_MS;
  const ayer = enColombia(ahora - 2 * DIA_MS).fecha;
  await U.batch([
    U.prepare("delete from fallas where recibida < ?").bind(corte),
    U.prepare("delete from fallas_grupos where ultima < ?").bind(corte),
    U.prepare("delete from fallas_cupo where dia < ?").bind(ayer),
  ]);
}
