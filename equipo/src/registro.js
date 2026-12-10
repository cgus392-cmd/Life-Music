/* 2.2.0 · Registro en linea y estadisticas de uso (ficha docs/versiones/2.2.0/ficha-tecnica.md §5 y §6; CG 04-12 y 07-12).
   La app manda una «señal de vida» al abrirse y cada 15 minutos mientras esta abierta o sonando, SOLO si la persona
   prendio «Estadisticas de uso». El nombre viaja solo si ademas prendio «Aparecer con mi nombre» y no es menor de
   edad. Nunca la cancion, la busqueda, la ubicacion exacta ni la cuenta de Google o Spotify.

   Una sola tuberia para las dos cosas: la señal trae los totales DEL DIA (minutos, funciones usadas, cuantas veces se
   compartio algo). El servidor guarda una fila por telefono (instalaciones) y, al cambiar el dia, pasa el dia anterior
   a uso_dia. Asi cada señal es UNA escritura.

   Cuidar el cupo gratis (leccion del 06-12, el cupo de D1 es de toda la cuenta):
   - Por telefono, maximo una escritura cada 10 minutos (salvo que cambie el dia o el nombre).
   - Tope del dia para todas las señales juntas (TOPE_DIA). Se cuenta en memoria y se guarda cada 25.
   - La respuesta le dice a la app cuando volver («proxima», en segundos): si el dia se llena, vuelve mas tarde.
   - La Sala lee los totales que deja el Cron cada hora; «en linea ahora» sale de un indice. */

import { enColombia, texto } from "./logica.js";

export const INTERVALO_S = 15 * 60;
export const MIN_ENTRE_ESCRITURAS = 10 * 60000;
export const EN_LINEA_MS = 15 * 60000;
export const TOPE_DIA = 50000;
export const DIAS_USO = 90;
export const MESES_INSTALACION = 12;
const DIA_MS = 86400000;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
const VERSION = /^\d{1,2}\.\d{1,2}\.\d{1,3}([-.][0-9a-z]{1,12}){0,3}$/i;
const CLAVE = /^[a-z0-9]+(-[a-z0-9]+){0,3}$/;
export const PANTALLAS_APP = ["inicio", "buscar", "biblioteca", "reproductor", "letras", "mixed-editor", "bandas", "tv", "aguinaldo", "dj", "gota", "descargas", "ajustes", "otra"];
export const COMPARTIDO = ["cancion", "lista", "album", "artista", "enlace"];

/** {clave: numero} con claves cortas y numeros enteros pequeños; lo demas se descarta. */
export function contadores(o, permitidas = null, max = 30) {
  if (!o || typeof o !== "object" || Array.isArray(o)) return {};
  const r = {};
  for (const [k, v] of Object.entries(o).slice(0, max)) {
    if (!CLAVE.test(k) || k.length > 24 || (permitidas && !permitidas.includes(k))) continue;
    if (Number.isInteger(v) && v > 0 && v <= 10000) r[k] = v;
  }
  return r;
}

/** Revisa la señal. Devuelve { error } o { senal } lista para guardar. */
export function validarSenal(c, ahora) {
  if (!c || typeof c !== "object") return { error: "cuerpo" };
  if (typeof c.instalacion !== "string" || !UUID.test(c.instalacion)) return { error: "instalacion" };
  if (typeof c.version !== "string" || !VERSION.test(c.version)) return { error: "version" };
  if (!Number.isInteger(c.codigo) || c.codigo < 1 || c.codigo > 9999) return { error: "codigo" };
  const p = c.permiso;
  // Sin el sí a «Estadísticas de uso» la app no debe mandar nada; si llega, no se guarda.
  if (!p || typeof p !== "object" || p.estadisticas !== true || !Number.isInteger(p.version) || p.version < 1) return { error: "sin-permiso" };
  const menor = c.menor === true;
  const nombre = p.nombre === true && !menor ? texto(c.nombre, 40) : null;
  const permisoEn = Number.isInteger(p.en) && p.en > Date.parse("2026-12-01") && p.en <= ahora + DIA_MS ? p.en : ahora;
  const minutos = (v) => (Number.isInteger(v) && v >= 0 ? Math.min(v, 1440) : 0);
  return {
    senal: {
      instalacion: c.instalacion, version: c.version, codigo: c.codigo,
      modelo: texto(c.modelo, 80), android: typeof c.android === "string" && /^\d{1,2}(\.\d{1,2}){0,2}$/.test(c.android) ? c.android : null,
      sdk: Number.isInteger(c.sdk) && c.sdk >= 21 && c.sdk <= 60 ? c.sdk : null,
      idioma: typeof c.idioma === "string" && /^[a-z]{2}(-[A-Z]{2})?$/.test(c.idioma) ? c.idioma : null,
      pantalla: PANTALLAS_APP.includes(c.pantalla) ? c.pantalla : null,
      sonando: c.sonando === true ? 1 : 0,
      nombre, permisoVersion: p.version, permisoEn,
      dia: enColombia(ahora).fecha,
      minutosApp: minutos(c.minutosApp), minutosEscucha: minutos(c.minutosEscucha),
      funciones: JSON.stringify(contadores(c.funciones)),
      compartido: JSON.stringify(contadores(c.compartido, COMPARTIDO)),
    },
  };
}

/** «Anónimo · 4F2A»: lo que se ve en la Sala cuando la persona no dio su nombre. */
export const etiquetaAnonima = (instalacion) => `Anónimo · ${instalacion.slice(0, 4).toUpperCase()}`;

/** Cuando volver, segun cuanto se ha gastado del tope del dia. */
export function proximaSenal(gastado, tope = TOPE_DIA) {
  if (gastado >= tope) return 3600;
  if (gastado >= tope * 0.8) return 1800;
  return INTERVALO_S;
}

// ── Gasto del dia (aproximado, en memoria de cada copia del Worker) ──
const GASTO = { dia: "", pendientes: 0, total: 0, leido: 0 };
async function gastoDeHoy(U, dia, ahora) {
  if (GASTO.dia !== dia) Object.assign(GASTO, { dia, pendientes: 0, total: 0, leido: 0 });
  if (ahora - GASTO.leido > 60000) {
    const r = await U.prepare("select n from senal_cupo where clave = '*' and dia = ?").bind(dia).first();
    GASTO.total = Math.max(GASTO.total, r ? r.n : 0);
    GASTO.leido = ahora;
  }
  return GASTO.total + GASTO.pendientes;
}
function anotarGasto(U, dia, n, ec) {
  GASTO.pendientes += n;
  if (GASTO.pendientes < 25) return;
  const lote = GASTO.pendientes;
  GASTO.pendientes = 0;
  GASTO.total += lote;
  ec.waitUntil(
    U.prepare("insert into senal_cupo (clave, dia, n) values ('*', ?1, ?2) on conflict (clave, dia) do update set n = n + ?2").bind(dia, lote).run().catch(() => {}),
  );
}

const json = (cuerpo, estado = 200) =>
  new Response(JSON.stringify(cuerpo), { status: estado, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "x-content-type-options": "nosniff" } });

async function leerJson(req, max = 8192) {
  if (!/^application\/json\b/i.test(req.headers.get("content-type") || "")) return { error: "tipo" };
  if (+(req.headers.get("content-length") || 0) > max) return { error: "grande" };
  const t = await req.text();
  if (t.length > max) return { error: "grande" };
  try {
    const o = JSON.parse(t);
    return o && typeof o === "object" && !Array.isArray(o) ? { o } : { error: "cuerpo" };
  } catch {
    return { error: "cuerpo" };
  }
}

/** POST /equipo/api/app/senal — la señal de vida. */
export async function recibirSenal(ctx) {
  const { req, env, ec } = ctx;
  const U = env.USO;
  if (!U) return json({ ok: false, error: "sin-uso", proxima: 3600 }, 503);
  const l = await leerJson(req);
  if (l.error) return json({ ok: false, error: l.error }, l.error === "grande" ? 413 : 400);
  const v = validarSenal(l.o, ctx.ahora);
  if (v.error) return json({ ok: false, error: v.error }, v.error === "sin-permiso" ? 403 : 400);
  const s = v.senal;
  const gastado = await gastoDeHoy(U, s.dia, ctx.ahora);
  if (gastado >= TOPE_DIA) return json({ ok: false, error: "lleno", proxima: proximaSenal(gastado) }, 503);
  const pais = (req.cf && typeof req.cf.country === "string" && /^[A-Z]{2}$/.test(req.cf.country) ? req.cf.country : null);

  const [archivo, fila] = await U.batch([
    // Si la fila trae los totales de otro dia, ese dia pasa a uso_dia (una vez: la llave es telefono + dia).
    U.prepare(
      `insert or ignore into uso_dia (instalacion, dia, minutos_app, minutos_escucha, funciones, compartido, version)
       select instalacion, dia, minutos_app, minutos_escucha, funciones, compartido, version from instalaciones
       where instalacion = ?1 and dia <> ?2 and (minutos_app > 0 or minutos_escucha > 0)`,
    ).bind(s.instalacion, s.dia),
    U.prepare(
      `insert into instalaciones (instalacion, creada, visto, nombre, permiso_version, permiso_en, version, codigo, modelo, android, sdk,
         idioma, pais, pantalla, sonando, dia, minutos_app, minutos_escucha, funciones, compartido)
       values (?1, ?2, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15, ?16, ?17, ?18, ?19)
       on conflict (instalacion) do update set
         visto = excluded.visto, nombre = excluded.nombre, permiso_version = excluded.permiso_version, permiso_en = excluded.permiso_en,
         version = excluded.version, codigo = excluded.codigo, modelo = excluded.modelo, android = excluded.android, sdk = excluded.sdk,
         idioma = excluded.idioma, pais = coalesce(excluded.pais, instalaciones.pais), pantalla = excluded.pantalla, sonando = excluded.sonando,
         minutos_app = case when instalaciones.dia = excluded.dia then max(instalaciones.minutos_app, excluded.minutos_app) else excluded.minutos_app end,
         minutos_escucha = case when instalaciones.dia = excluded.dia then max(instalaciones.minutos_escucha, excluded.minutos_escucha) else excluded.minutos_escucha end,
         funciones = excluded.funciones, compartido = excluded.compartido, dia = excluded.dia
       where instalaciones.visto < ?20 or instalaciones.dia <> excluded.dia or instalaciones.nombre is not excluded.nombre`,
    ).bind(
      s.instalacion, ctx.ahora, s.nombre, s.permisoVersion, s.permisoEn, s.version, s.codigo, s.modelo, s.android, s.sdk,
      s.idioma, pais, s.pantalla, s.sonando, s.dia, s.minutosApp, s.minutosEscucha, s.funciones, s.compartido, ctx.ahora - MIN_ENTRE_ESCRITURAS,
    ),
  ]);
  const escritas = (archivo.meta.changes || 0) + (fila.meta.changes || 0);
  if (escritas) anotarGasto(U, s.dia, escritas, ec);
  return json({ ok: true, guardada: (fila.meta.changes || 0) > 0, proxima: proximaSenal(gastado + escritas) });
}

/** POST /equipo/api/app/borrar — «Borrar mis datos»: todo lo de ese numero de instalacion (uso, registro y fallas). */
export async function borrarInstalacion(ctx) {
  const U = ctx.env.USO;
  if (!U) return json({ ok: false, error: "sin-uso" }, 503);
  const l = await leerJson(ctx.req, 1024);
  if (l.error) return json({ ok: false, error: l.error }, 400);
  const id = l.o.instalacion;
  if (typeof id !== "string" || !UUID.test(id)) return json({ ok: false, error: "instalacion" }, 400);
  await borrarTodo(U, id);
  return json({ ok: true });
}
const borrarTodo = (U, id) =>
  U.batch([
    U.prepare("delete from instalaciones where instalacion = ?").bind(id),
    U.prepare("delete from uso_dia where instalacion = ?").bind(id),
    U.prepare("delete from fallas where instalacion = ?").bind(id),
  ]);

// ── Sala (solo el dueño) ─────────────────────────────────────────────────────

const inicioDelDia = (ahora) => Date.parse(`${enColombia(ahora).fecha}T00:00:00-05:00`);
const COLUMNAS = "instalacion, creada, visto, nombre, version, codigo, modelo, android, pais, pantalla, sonando, dia, minutos_app, minutos_escucha, funciones";
function vista(f, ahora) {
  const hoy = f.dia === enColombia(ahora).fecha;
  return {
    id: f.instalacion,
    nombre: f.nombre,
    etiqueta: f.nombre || etiquetaAnonima(f.instalacion),
    enLinea: ahora - f.visto < EN_LINEA_MS,
    creada: f.creada, visto: f.visto, version: f.version, codigo: f.codigo, modelo: f.modelo, android: f.android, pais: f.pais,
    pantalla: ahora - f.visto < EN_LINEA_MS ? f.pantalla : null,
    sonando: ahora - f.visto < EN_LINEA_MS && f.sonando === 1,
    minutosHoy: hoy ? f.minutos_app : 0,
    escuchaHoy: hoy ? f.minutos_escucha : 0,
    funcionesHoy: hoy ? JSON.parse(f.funciones || "{}") : {},
  };
}

/** Rutas: /personas-app (lista y resumen), /personas-app/:id (ficha) y /personas-app/:id/borrar. */
export async function rutasDeRegistro(ctx, { yo, m, r0, r1, r2, H }) {
  if (r0 !== "personas-app") return null;
  const { respuesta, error, anotar } = H;
  const U = ctx.env.USO;
  if (!U) return error(ctx, "sin-uso", 503);
  const ahora = ctx.ahora;

  if (m === "GET" && !r1) {
    const q = ctx.url.searchParams;
    const filtro = ["en-linea", "hoy", "semana", "con-nombre"].includes(q.get("filtro") || "") ? q.get("filtro") : "hoy";
    const desde = filtro === "en-linea" ? ahora - EN_LINEA_MS : filtro === "hoy" ? inicioDelDia(ahora) : ahora - 7 * DIA_MS;
    const conNombre = filtro === "con-nombre" ? " and nombre is not null" : "";
    const [lista, enLinea, resumen] = await Promise.all([
      U.prepare(`select ${COLUMNAS} from instalaciones where visto >= ?${conNombre} order by visto desc limit 200`).bind(desde).all(),
      U.prepare("select count(*) as n, sum(sonando) as sonando from instalaciones where visto >= ?").bind(ahora - EN_LINEA_MS).first(),
      U.prepare("select valor, hecho_en from uso_resumen where clave = 'resumen'").first(),
    ]);
    return respuesta(ctx, {
      ok: true,
      filtro,
      enLinea: { n: enLinea ? enLinea.n : 0, sonando: (enLinea && enLinea.sonando) || 0 },
      resumen: resumen ? { ...JSON.parse(resumen.valor), hechoEn: resumen.hecho_en } : null,
      personas: lista.results.map((f) => vista(f, ahora)),
      tope: 200,
    });
  }
  if (m === "GET" && UUID.test(r1 || "") && !r2) {
    const f = await U.prepare(`select ${COLUMNAS}, permiso_version, permiso_en from instalaciones where instalacion = ?`).bind(r1).first();
    if (!f) return error(ctx, "no-existe", 404);
    const [dias, fallas] = await Promise.all([
      U.prepare("select dia, minutos_app, minutos_escucha, funciones, compartido, version from uso_dia where instalacion = ? order by dia desc limit 30").bind(r1).all(),
      U.prepare("select count(*) as n from fallas where instalacion = ?").bind(r1).first(),
    ]);
    return respuesta(ctx, {
      ok: true,
      persona: { ...vista(f, ahora), permisoVersion: f.permiso_version, permisoEn: f.permiso_en },
      dias: dias.results.map((d) => ({ dia: d.dia, minutosApp: d.minutos_app, minutosEscucha: d.minutos_escucha, funciones: JSON.parse(d.funciones || "{}"), compartido: JSON.parse(d.compartido || "{}"), version: d.version })),
      fallas: fallas ? fallas.n : 0,
    });
  }
  if (m === "POST" && UUID.test(r1 || "") && r2 === "borrar") {
    const f = await U.prepare("select nombre from instalaciones where instalacion = ?").bind(r1).first();
    await borrarTodo(U, r1);
    await anotar(ctx, yo.id, "registro", `CG borró los datos de uso de ${f && f.nombre ? f.nombre : etiquetaAnonima(r1)} (lo pidió la persona).`);
    return respuesta(ctx, { ok: true });
  }
  return null;
}

// ── Cron ─────────────────────────────────────────────────────────────────────

/** Cada hora: los totales que lee la Sala (activas hoy, en la semana, con nombre, versiones, paises, lo mas usado). */
export async function resumirUso(env, ahora) {
  const U = env.USO;
  if (!U) return;
  const semana = ahora - 7 * DIA_MS;
  const hoy = enColombia(ahora).fecha;
  const [base, versiones, paises, filasHoy] = await Promise.all([
    U.prepare("select count(*) as semana, sum(visto >= ?1) as hoy, sum(nombre is not null) as con_nombre from instalaciones where visto >= ?2").bind(inicioDelDia(ahora), semana).first(),
    U.prepare("select version, count(*) as n from instalaciones where visto >= ? group by version order by n desc limit 8").bind(semana).all(),
    U.prepare("select coalesce(pais, '—') as pais, count(*) as n from instalaciones where visto >= ? group by pais order by n desc limit 8").bind(semana).all(),
    U.prepare("select minutos_app, minutos_escucha, funciones, compartido from instalaciones where dia = ?").bind(hoy).all(),
  ]);
  const suma = (filas, campo) => {
    const t = {};
    for (const f of filas) for (const [k, v] of Object.entries(JSON.parse(f[campo] || "{}"))) t[k] = (t[k] || 0) + v;
    return Object.entries(t).sort((a, b) => b[1] - a[1]).slice(0, 12).map(([clave, n]) => ({ clave, n }));
  };
  const valor = {
    hoy: (base && base.hoy) || 0,
    semana: (base && base.semana) || 0,
    conNombre: (base && base.con_nombre) || 0,
    minutosHoy: filasHoy.results.reduce((a, f) => a + f.minutos_app, 0),
    escuchaHoy: filasHoy.results.reduce((a, f) => a + f.minutos_escucha, 0),
    versiones: versiones.results,
    paises: paises.results,
    funcionesHoy: suma(filasHoy.results, "funciones"),
    compartidoHoy: suma(filasHoy.results, "compartido"),
  };
  await U.prepare("insert or replace into uso_resumen (clave, valor, hecho_en) values ('resumen', ?, ?)").bind(JSON.stringify(valor), ahora).run();
}

/** Cada dia a las 3 a. m.: uso de mas de 90 dias, telefonos que no vuelven en 12 meses y cupos viejos. */
export async function limpiarUso(env, ahora) {
  const U = env.USO;
  if (!U) return;
  await U.batch([
    U.prepare("delete from uso_dia where dia < ?").bind(enColombia(ahora - DIAS_USO * DIA_MS).fecha),
    U.prepare("delete from instalaciones where visto < ?").bind(ahora - MESES_INSTALACION * 30 * DIA_MS),
    U.prepare("delete from senal_cupo where dia < ?").bind(enColombia(ahora - 2 * DIA_MS).fecha),
  ]);
}
