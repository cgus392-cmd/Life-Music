/* 2.2.0 · Canal de avisos (ficha docs/versiones/2.2.0/ficha-tecnica.md §3, pedido de CG del 04-12).
   CG escribe un aviso en la Sala y la app lo muestra (tarjeta en Inicio y, si se pide, una notificacion), sin APK.

   - La app lee GET /equipo/api/app/avisos: publico, sin sesion, y con la cache del borde de Cloudflare 5 minutos
     (en lifemusic.app la Cache API si funciona). Con miles de telefonos, la base casi no se toca. Leccion del 06-12:
     el cupo gratis de D1 es de toda la cuenta, asi que nada que la app pida seguido llega a la base sin cache.
   - El paquete es el mismo para todos; el filtro «para» (todos / concurso / desde una version) lo aplica la app.
   - Trae tambien los «textos remotos»: mensajes de la app que CG cambia sin APK (p. ej. el del tope de amigos).
   - No guarda ni recibe datos de nadie: la app solo lee. */

import { texto } from "./logica.js";

export const TIPOS_AVISO = ["novedad", "evento", "concurso", "actualizacion"];
/** Pantallas de la app a las que puede llevar un aviso (la app las conoce por este nombre). */
export const PANTALLAS = ["aguinaldo", "actualizar", "bandas", "mixed-editor", "ajustes"];
export const MAX_TITULO = 60;
export const MAX_TEXTO = 280;
export const MAX_TEXTO_APP = 400;
export const VIDA_CACHE_S = 300;
const MAX_DURACION = 90 * 86400000;
const CLAVE_TEXTO = /^[a-z0-9]+(-[a-z0-9]+){0,5}$/;

/** Un enlace solo puede llevar a lifemusic.app (https) o a una pantalla de la app («pantalla:aguinaldo»). */
export function enlaceValido(v) {
  if (v === undefined || v === null || v === "") return "";
  if (typeof v !== "string") return null;
  const t = v.trim();
  if (t.startsWith("pantalla:")) return PANTALLAS.includes(t.slice(9)) ? t : null;
  let u;
  try {
    u = new URL(t);
  } catch {
    return null;
  }
  if (u.protocol !== "https:" || !/^(www\.)?lifemusic\.app$/.test(u.hostname) || u.username || u.password || u.port) return null;
  return t.length <= 300 ? u.href : null;
}

/** «todos», «concurso» o «desde:<versionCode>» (por ejemplo desde:38). */
export function paraValido(v) {
  if (v === undefined || v === null || v === "") return "todos";
  if (v === "todos" || v === "concurso") return v;
  const m = typeof v === "string" && /^desde:(\d{1,4})$/.exec(v);
  return m && +m[1] >= 1 ? `desde:${+m[1]}` : null;
}

/** Revisa lo que manda la Sala. Devuelve { error } o { aviso } listo para guardar (sin id ni fecha de creacion). */
export function validarAviso(c, ahora) {
  if (!c || typeof c !== "object") return { error: "cuerpo" };
  const titulo = texto(c.titulo, MAX_TITULO);
  if (!titulo) return { error: "titulo" };
  const cuerpo = texto(c.texto, MAX_TEXTO, { multilinea: true });
  if (!cuerpo) return { error: "texto" };
  if (!TIPOS_AVISO.includes(c.tipo)) return { error: "tipo" };
  const enlace = enlaceValido(c.enlace);
  if (enlace === null) return { error: "enlace" };
  const para = paraValido(c.para);
  if (para === null) return { error: "para" };
  const desde = c.desde === undefined || c.desde === null ? ahora : c.desde;
  const hasta = c.hasta;
  if (!Number.isInteger(desde) || !Number.isInteger(hasta)) return { error: "fechas" };
  // Desde: no antes de una hora atras (para no «publicar en el pasado») ni a mas de 60 dias.
  if (desde < ahora - 3600000 || desde > ahora + 60 * 86400000) return { error: "desde" };
  if (hasta <= desde || hasta <= ahora || hasta - desde > MAX_DURACION) return { error: "hasta" };
  return { aviso: { titulo, texto: cuerpo, tipo: c.tipo, enlace: enlace || null, desde, hasta, para, notificar: c.notificar === true ? 1 : 0 } };
}

/** Programado, vigente, vencido o retirado (para la Sala). */
export function estadoAviso(a, ahora) {
  if (a.retirado_en) return "retirado";
  if (ahora < a.desde) return "programado";
  if (ahora >= a.hasta) return "vencido";
  return "vigente";
}

/** Lo que recibe la app. Solo avisos vigentes, del mas nuevo al mas viejo, y los textos remotos. */
export function paqueteApp(filas, textos, ahora) {
  return {
    v: 1,
    hora: ahora,
    avisos: filas
      .filter((a) => estadoAviso(a, ahora) === "vigente")
      .sort((x, y) => y.desde - x.desde)
      .map((a) => ({ id: a.id, titulo: a.titulo, texto: a.texto, tipo: a.tipo, enlace: a.enlace || null, desde: a.desde, hasta: a.hasta, para: a.para, notificar: a.notificar === 1 })),
    textos: Object.fromEntries(textos.map((t) => [t.clave, t.texto])),
  };
}

/** GET /equipo/api/app/avisos — publico y con cache de 5 minutos en el borde. */
export async function avisosDeLaApp(ctx) {
  const { req, env, ec } = ctx;
  const cache = typeof caches !== "undefined" ? caches.default : null;
  const llave = new Request(new URL("/equipo/api/app/avisos", ctx.url).href, { method: "GET" });
  if (cache) {
    const guardada = await cache.match(llave);
    if (guardada) return guardada;
  }
  let cuerpo;
  try {
    const [avisos, textos] = await Promise.all([
      env.DB.prepare("select id, titulo, texto, tipo, enlace, desde, hasta, para, notificar, retirado_en from avisos where retirado_en is null and hasta > ?1 and desde <= ?1 order by desde desc limit 20")
        .bind(ctx.ahora).all(),
      env.DB.prepare("select clave, texto from textos_app order by clave").all(),
    ]);
    cuerpo = paqueteApp(avisos.results, textos.results, ctx.ahora);
  } catch (e) {
    // Sin la migracion o con la base caida: la app sigue igual, sin avisos. Cache corta para no insistir.
    console.error("avisos:", e && e.stack ? e.stack : e);
    return new Response(JSON.stringify({ v: 1, hora: ctx.ahora, avisos: [], textos: {} }), {
      status: 200,
      headers: { "content-type": "application/json; charset=utf-8", "cache-control": "public, max-age=60", "x-content-type-options": "nosniff" },
    });
  }
  const resp = new Response(JSON.stringify(cuerpo), {
    status: 200,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": `public, max-age=${VIDA_CACHE_S}`,
      "x-content-type-options": "nosniff",
      "x-robots-tag": "noindex, nofollow",
    },
  });
  if (cache && req.method === "GET") ec.waitUntil(cache.put(llave, resp.clone()));
  return resp;
}

/** Borra la copia de este centro de datos para que CG vea el cambio enseguida (los demas tardan hasta 5 minutos). */
async function soltarCache(ctx) {
  if (typeof caches === "undefined") return;
  await caches.default.delete(new Request(new URL("/equipo/api/app/avisos", ctx.url).href, { method: "GET" })).catch(() => {});
}

/** Rutas del dueño: /avisos y /textos-app. Devuelve null si la ruta no es de aqui. */
export async function rutasDeAvisos(ctx, { yo, m, r0, r1, r2, H }) {
  const { env } = ctx;
  const db = env.DB;
  const { respuesta, error, leerCuerpo, anotar, nuevoId, ID } = H;

  if (r0 === "avisos") {
    if (m === "GET" && !r1) {
      const [avisos, textos] = await Promise.all([
        db.prepare("select id, titulo, texto, tipo, enlace, desde, hasta, para, notificar, creado_en, retirado_en from avisos order by creado_en desc limit 50").all(),
        db.prepare("select clave, texto, cambiado_en from textos_app order by clave").all(),
      ]);
      return respuesta(ctx, {
        ok: true,
        avisos: avisos.results.map((a) => ({ ...a, notificar: a.notificar === 1, estado: estadoAviso(a, ctx.ahora) })),
        textos: textos.results,
        tipos: TIPOS_AVISO,
        pantallas: PANTALLAS,
        vidaCache: VIDA_CACHE_S,
      });
    }
    if (m === "POST" && !r1) {
      const v = validarAviso(await leerCuerpo(ctx), ctx.ahora);
      if (v.error) return error(ctx, v.error);
      const a = v.aviso;
      const id = nuevoId();
      await db.prepare("insert into avisos (id, titulo, texto, tipo, enlace, desde, hasta, para, notificar, creado_en) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")
        .bind(id, a.titulo, a.texto, a.tipo, a.enlace, a.desde, a.hasta, a.para, a.notificar, ctx.ahora).run();
      await anotar(ctx, yo.id, "aviso", `CG publicó el aviso «${a.titulo}».`);
      await soltarCache(ctx);
      return respuesta(ctx, { ok: true, id });
    }
    if (m === "POST" && ID.test(r1 || "") && r2 === "retirar") {
      const r = await db.prepare("update avisos set retirado_en = ? where id = ? and retirado_en is null").bind(ctx.ahora, r1).run();
      if (!r.meta.changes) return error(ctx, "no-existe", 404);
      const fila = await db.prepare("select titulo from avisos where id = ?").bind(r1).first();
      await anotar(ctx, yo.id, "aviso", `CG retiró el aviso «${fila ? fila.titulo : r1}».`);
      await soltarCache(ctx);
      return respuesta(ctx, { ok: true });
    }
    return null;
  }

  // Textos remotos: un texto vacio borra la clave (la app vuelve a su texto de fabrica).
  if (r0 === "textos-app" && m === "POST" && !r1) {
    const c = await leerCuerpo(ctx);
    const clave = c && typeof c.clave === "string" ? c.clave.trim() : "";
    if (!CLAVE_TEXTO.test(clave) || clave.length > 40) return error(ctx, "clave");
    const t = texto(c.texto, MAX_TEXTO_APP, { multilinea: true, vacio: true });
    if (t === null) return error(ctx, "texto");
    if (t === "") await db.prepare("delete from textos_app where clave = ?").bind(clave).run();
    else await db.prepare("insert or replace into textos_app (clave, texto, cambiado_en) values (?, ?, ?)").bind(clave, t, ctx.ahora).run();
    await anotar(ctx, yo.id, "texto-app", t === "" ? `CG devolvió «${clave}» a su texto de fábrica.` : `CG cambió el texto «${clave}» de la app.`);
    await soltarCache(ctx);
    return respuesta(ctx, { ok: true });
  }
  return null;
}
