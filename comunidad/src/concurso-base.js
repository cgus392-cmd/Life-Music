/* Concurso navideño (2.1.1) · las rutas que usan la base D1. Bloque B2, 14-11-2026.
   La logica pura (y probada) esta en concurso.js. Las rutas se describen alli arriba.
   `h` trae las utilidades de index.js: json, sha256, leerCuerpo, texto, UUID y CORREO. */

import {
  MISIONES, ORDEN, PUNTOS, apodoValido, censurar, clasificados, diaEnColombia, diasValidos, etapaDePuntos, etapaDelDia,
  etapaEn, etapasHasta, generarCodigo, invitacionActiva, ordenOculto, ordenar, puntosDeEscucha, tablaOculta,
} from "./concurso.js";

const HEX64 = /^[0-9a-f]{64}$/;
const CODIGO = /^[2-9A-HJ-NP-Z]{6}$/;
const LINK = "https://lifemusic.app/i/";
const RELEASES = "https://api.github.com/repos/cgus392-cmd/Life-Music/releases?per_page=40";

/** Descargas de todos los APK en GitHub, guardadas 10 minutos (sin clave, GitHub deja 60 consultas por hora). */
async function descargasDeGitHub() {
  const llave = new Request("https://lifemusic-comunidad.cache/descargas");
  const cache = typeof caches !== "undefined" ? caches.default : null;
  const guardado = cache && (await cache.match(llave));
  if (guardado) return (await guardado.json()).total;
  try {
    const r = await fetch(RELEASES, {
      signal: AbortSignal.timeout(6000),
      headers: { "user-agent": "lifemusic-comunidad", accept: "application/vnd.github+json" },
    });
    if (!r.ok) return 0;
    const total = (await r.json()).reduce((s, rel) => s + (rel.assets || []).reduce((x, a) => x + (a.download_count || 0), 0), 0);
    if (cache) await cache.put(llave, new Response(JSON.stringify({ total }), { headers: { "cache-control": "max-age=600" } }));
    return total;
  } catch {
    return 0;
  }
}

/**
 * Las luces de la comunidad (la guirnalda de la portada): el mayor entre las descargas reales y el numero que CG sube
 * a mano desde la Sala (config 'aguinaldo_luces'). Se muestran como «luces», nunca como «descargas».
 */
async function lucesDeLaComunidad(env) {
  const cfg = await env.DB.prepare("select clave, valor from config where clave in ('aguinaldo_luces', 'aguinaldo_meta')").all();
  const v = Object.fromEntries(cfg.results.map((f) => [f.clave, parseInt(f.valor, 10) || 0]));
  return { luces: Math.max(v.aguinaldo_luces || 0, await descargasDeGitHub()), meta: v.aguinaldo_meta || 10000 };
}

async function etapas(env) {
  const { results } = await env.DB.prepare("select id, orden, desde, hasta, pasan from nav_etapas order by orden").all();
  return results;
}

async function participante(env, h, c) {
  const id = typeof c.id === "string" ? c.id.toLowerCase() : "";
  if (!h.UUID.test(id) || typeof c.secreto !== "string") return null;
  return env.DB.prepare("select * from nav_participantes where id = ?1 and secreto_hash = ?2")
    .bind(id, await h.sha256(c.secreto)).first();
}

/**
 * Las luces de cada participante (sin descalificados) en una etapa, con el momento de su ultimo punto. Desde el 03-12
 * (CG) son ACUMULADAS: las de esa etapa mas las de las anteriores. Cada punto sigue guardado con su etapa.
 */
// 06-12: esta tabla se leía en CADA consulta de la app (9.300 veces al día, unos 6 millones de filas) y se acabó el
// cupo diario gratis de D1 (5 millones): el concurso quedó caído. Ahora se guarda en la memoria del Worker: 2 minutos
// la de la etapa en curso y 15 la de una etapa que ya terminó (en la semifinal y la final se pide también la de las
// rondas anteriores, para saber quién sigue). Sin Cache API: en workers.dev no guarda nada.
const TABLAS = new Map();
const VIDA_TABLA = 2 * 60_000;
const VIDA_TABLA_VIEJA = 15 * 60_000;

async function tablaDe(env, etapa, vieja = false) {
  const ahora = Date.now();
  const guardada = TABLAS.get(etapa);
  if (guardada && guardada.vence > ahora) return guardada.filas;
  const [a, b = a, c = b] = etapasHasta(etapa);
  const { results } = await env.DB.prepare(
    `select p.id, p.apodo, coalesce(sum(n.puntos), 0) as puntos, coalesce(max(n.creado_en), p.inscrito_en) as ultimo
       from nav_participantes p left join nav_puntos n on n.participante = p.id and n.etapa in (?1, ?2, ?3)
      where p.descalificado = 0 and p.padrino = 0 group by p.id`,
  ).bind(a, b, c).all();
  TABLAS.set(etapa, { filas: results, vence: ahora + (vieja ? VIDA_TABLA_VIEJA : VIDA_TABLA) });
  return results;
}

/** Quienes compiten en una etapa: null = todos (ronda 1); si no, los que pasaron de las anteriores. */
async function enCarrera(env, lista, etapa) {
  let vivos = null;
  for (const e of ORDEN) {
    if (e === etapa) break;
    let filas = await tablaDe(env, e, true); // una ronda anterior: ya terminó
    if (vivos) filas = filas.filter((f) => vivos.has(f.id));
    const def = lista.find((x) => x.id === e);
    vivos = new Set(clasificados(filas, def ? def.pasan : null));
  }
  return vivos;
}

const sigue = (vivos, id) => !vivos || vivos.has(id);

/** La etapa de puntos en este momento, o null fuera del concurso. */
function etapaActual(lista, ahora = Date.now()) {
  const e = etapaEn(lista, ahora);
  return e ? etapaDePuntos(e.id) : null;
}

async function estadoPublico(env) {
  const lista = await etapas(env);
  const ahora = Date.now();
  const e = etapaEn(lista, ahora);
  const termino = lista.length > 0 && ahora >= Date.parse(lista[lista.length - 1].hasta);
  const etapa = e ? etapaDePuntos(e.id) : termino ? "final" : "ronda1";
  let filas = await tablaDe(env, etapa);
  const vivos = e || termino ? await enCarrera(env, lista, etapa) : null;
  if (vivos) filas = filas.filter((f) => vivos.has(f.id));
  // Semifinal y final (CG, 03-12): la tabla se oculta. La «tabla» va vacia (asi la app 2.1.1 no muestra puestos ni
  // luces) y «enCarrera» trae solo las iniciales de quienes siguen, en un orden que no dice nada de sus luces.
  const oculta = !!e && tablaOculta(e.id);
  // Anonimato (CG, 30-11): el publico ve la lista y los puntos, pero de cada quien solo la inicial.
  const tabla = oculta ? [] : ordenar(filas).slice(0, 50).map((f, i) => ({ puesto: i + 1, apodo: censurar(f.apodo), puntos: f.puntos }));
  const enCarreraPublico = oculta ? ordenOculto(filas).slice(0, 50).map((f, i) => ({ lugar: i + 1, apodo: censurar(f.apodo) })) : [];
  const n = await env.DB.prepare("select count(*) as n from nav_participantes where descalificado = 0 and padrino = 0").first();
  // Los padrinos de luces (iPhone, 01-12): solo la inicial y cuantas luces prendieron sus amigos.
  const { results: deLosPadrinos } = await env.DB.prepare(
    `select p.apodo, (select count(*) from nav_invitaciones i where i.codigo = p.codigo and i.anulada = 0 and i.activa_en is not null) as luces
       from nav_participantes p where p.padrino = 1 and p.descalificado = 0 order by luces desc, p.inscrito_en limit 30`,
  ).all();
  const comunidad = await lucesDeLaComunidad(env);
  return {
    luces: comunidad.luces,
    metaLuces: comunidad.meta,
    etapas: lista.map(({ id, desde, hasta, pasan }) => ({ id, desde, hasta, pasan })),
    actual: e ? e.id : termino ? "terminado" : "antes",
    tablaDe: etapa,
    oculta,
    tabla,
    enCarrera: enCarreraPublico,
    participantes: n ? n.n : 0,
    ganadores: termino ? tabla.slice(0, 3) : [],
    padrinos: deLosPadrinos.map((f) => ({ apodo: censurar(f.apodo), luces: f.luces })),
  };
}

async function inscribirse(request, env, h) {
  const c = await h.leerCuerpo(request);
  if (!c) return h.json({ ok: false, error: "cuerpo" }, 400);
  const id = typeof c.id === "string" ? c.id.toLowerCase() : "";
  if (!h.UUID.test(id) || typeof c.secreto !== "string" || c.secreto.length < 32 || c.secreto.length > 128) {
    return h.json({ ok: false, error: "id" }, 400);
  }
  const apodo = typeof c.apodo === "string" ? c.apodo.trim() : "";
  if (!apodoValido(apodo)) return h.json({ ok: false, error: "apodo" }, 400);
  const nombre = h.texto(c.nombre, 60);
  if (!nombre || nombre.length < 2) return h.json({ ok: false, error: "nombre" }, 400);
  const correo = h.texto(c.correo, 120)?.toLowerCase();
  if (!correo || !h.CORREO.test(correo)) return h.json({ ok: false, error: "correo" }, 400);
  if (c.acepta !== true) return h.json({ ok: false, error: "bases" }, 400);
  if (c.mayor !== true) return h.json({ ok: false, error: "edad" }, 400);
  const aparato = typeof c.aparato === "string" ? c.aparato.toLowerCase() : "";
  if (!HEX64.test(aparato)) return h.json({ ok: false, error: "aparato" }, 400);

  // Ya inscrito desde este telefono: se le devuelve su codigo.
  const ya = await participante(env, h, c);
  if (ya) return h.json({ ok: true, codigo: ya.codigo, link: LINK + ya.codigo, yaEstabas: true });

  // Se puede entrar en la inscripcion y durante la ronda 1; despues ya no.
  const e = etapaEn(await etapas(env), Date.now());
  if (!e || !["inscripcion", "ronda1"].includes(e.id)) return h.json({ ok: false, error: "cerrado" }, 409);

  const huella = await h.sha256("aparato:" + aparato);
  const otro = await env.DB.prepare("select 1 from nav_participantes where aparato_hash = ?1").bind(huella).first();
  if (otro) return h.json({ ok: false, error: "aparato-inscrito" }, 409);
  const mismo = await env.DB.prepare("select 1 from nav_participantes where lower(apodo) = lower(?1)").bind(apodo).first();
  if (mismo) return h.json({ ok: false, error: "apodo-tomado" }, 409);

  for (let intento = 0; intento < 5; intento++) {
    const codigo = generarCodigo();
    const r = await env.DB.prepare(
      `insert or ignore into nav_participantes (id, secreto_hash, codigo, apodo, nombre, correo, mayor_de_edad, aparato_hash)
       values (?1, ?2, ?3, ?4, ?5, ?6, 1, ?7)`,
    ).bind(id, await h.sha256(c.secreto), codigo, apodo, nombre, correo, huella).run();
    if (r.meta && r.meta.changes > 0) return h.json({ ok: true, codigo, link: LINK + codigo });
  }
  return h.json({ ok: false, error: "reintenta" }, 503);
}

async function miEstado(request, env, h) {
  const c = await h.leerCuerpo(request);
  if (!c) return h.json({ ok: false, error: "cuerpo" }, 400);
  const p = await participante(env, h, c);
  if (!p) return h.json({ ok: false, error: "no-inscrito" }, 404);
  const lista = await etapas(env);
  const ahora = Date.now();
  const e = etapaEn(lista, ahora);
  // Terminado el concurso, lo que vale es la final (antes caia en la ronda 1 y decia que todos seguian).
  const termino = lista.length > 0 && ahora >= Date.parse(lista[lista.length - 1].hasta);
  const etapa = e ? etapaDePuntos(e.id) : termino ? "final" : "ronda1";
  const oculta = !!e && tablaOculta(e.id);
  const vivos = await enCarrera(env, lista, etapa);
  const filas = (await tablaDe(env, etapa)).filter((f) => sigue(vivos, f.id));
  const puesto = ordenar(filas).findIndex((f) => f.id === p.id) + 1;
  // Con la tabla oculta no hay puesto: solo su lugar en la lista de «enCarrera», para que la app marque su luz.
  const lugar = ordenOculto(filas).findIndex((f) => f.id === p.id) + 1;
  const mios = await env.DB.prepare("select etapa, coalesce(sum(puntos), 0) as puntos from nav_puntos where participante = ?1 group by etapa")
    .bind(p.id).all();
  const inv = await env.DB.prepare(
    `select sum(case when activa_en is not null then 1 else 0 end) as activos,
            sum(case when activa_en is null then 1 else 0 end) as espera
       from nav_invitaciones where codigo = ?1 and anulada = 0`,
  ).bind(p.codigo).first();
  const porEtapa = Object.fromEntries(mios.results.map((r) => [r.etapa, r.puntos]));
  // Cada invitado, sin nombre (la app solo pinta su bombillo): cuanto lleva para el anillo de «en camino».
  const deInvitados = await env.DB.prepare(
    `select i.activa_en as activa, coalesce(sum(e.minutos), 0) as minutos, count(e.dia) as dias
       from nav_invitaciones i left join nav_escucha e on e.participante = 'inv:' || i.aparato_hash and e.minutos > 0
      where i.codigo = ?1 and i.anulada = 0 group by i.aparato_hash order by i.confirmada_en`,
  ).bind(p.codigo).all();
  // Las misiones ya cumplidas en esta ronda (calificar cuenta en cualquier ronda).
  const hechas = await env.DB.prepare(
    "select distinct tipo from nav_puntos where participante = ?1 and ((etapa = ?2 and tipo in ('mezcla','banda','letra','navidena')) or tipo = 'calificar')",
  ).bind(p.id, etapa).all();
  return h.json({
    invitadosLista: deInvitados.results.map((r) => ({ activo: !!r.activa, minutos: Math.min(r.minutos, 30), dias: Math.min(r.dias, 2) })),
    misiones: hechas.results.map((r) => r.tipo),
    ok: true,
    apodo: p.apodo,
    codigo: p.codigo,
    link: LINK + p.codigo,
    descalificado: p.descalificado === 1,
    etapa,
    sigue: p.descalificado === 0 && sigue(vivos, p.id),
    oculta,
    puesto: !oculta && puesto > 0 ? puesto : null,
    lugar: oculta && lugar > 0 ? lugar : null,
    // Sus luces acumuladas (CG, 03-12): las propias se ven siempre, tambien con la tabla oculta.
    puntos: etapasHasta(etapa).reduce((s, x) => s + (porEtapa[x] || 0), 0),
    porEtapa,
    invitados: { activos: (inv && inv.activos) || 0, espera: (inv && inv.espera) || 0 },
  });
}

async function invitacion(request, env, h) {
  const c = await h.leerCuerpo(request);
  if (!c) return h.json({ ok: false, error: "cuerpo" }, 400);
  const aparato = typeof c.aparato === "string" ? c.aparato.toLowerCase() : "";
  const codigo = typeof c.codigo === "string" ? c.codigo.trim().toUpperCase() : "";
  if (!HEX64.test(aparato) || !CODIGO.test(codigo)) return h.json({ ok: false, error: "datos" }, 400);
  // Solo un telefono que abre Life Music por primera vez puede ser invitado.
  if (c.nuevo !== true) return h.json({ ok: false, error: "no-nuevo" }, 409);
  const lista = await etapas(env);
  const etapa = etapaActual(lista);
  if (!etapa) return h.json({ ok: false, error: "cerrado" }, 409);
  const quien = await env.DB.prepare("select id, aparato_hash, descalificado, padrino from nav_participantes where codigo = ?1").bind(codigo).first();
  if (!quien || quien.descalificado === 1) return h.json({ ok: false, error: "codigo" }, 404);
  const huella = await h.sha256("aparato:" + aparato);
  if (huella === quien.aparato_hash) return h.json({ ok: false, error: "propio" }, 409);
  const participa = await env.DB.prepare("select 1 from nav_participantes where aparato_hash = ?1").bind(huella).first();
  if (participa) return h.json({ ok: false, error: "ya-participa" }, 409);
  // CG, 05-12: tope de amigos por participante, para el presupuesto del saldo. Los numeros viven en la base (config):
  // 'aguinaldo_tope_amigos' cuenta todos los amigos hasta la ronda 1 (CG: 5) y 'aguinaldo_tope_amigos_final' los de
  // cada ronda final, semifinal y final por separado (CG: 3). Sin la clave o en 0, sin tope. Lo ya ganado se respeta:
  // solo frena los nuevos. Los padrinos no cobran saldo: sin tope. Un telefono frenado puede confirmar otro codigo.
  if (quien.padrino !== 1) {
    const { results: topes } = await env.DB.prepare(
      "select clave, valor from config where clave in ('aguinaldo_tope_amigos', 'aguinaldo_tope_amigos_final')",
    ).all();
    const leer = (k) => parseInt((topes.find((x) => x.clave === k) || {}).valor, 10) || 0;
    const final = tablaOculta(etapa); // semifinal o final
    const tope = leer(final ? "aguinaldo_tope_amigos_final" : "aguinaldo_tope_amigos");
    if (tope > 0) {
      const e = final ? lista.find((x) => x.id === etapa) : null;
      // confirmada_en se guarda en UTC como «AAAA-MM-DD HH:MM:SS»; las etapas, con su hora de Colombia.
      const desde = e ? new Date(Date.parse(e.desde)).toISOString().slice(0, 19).replace("T", " ") : "0000";
      const ya = await env.DB.prepare("select count(*) as n from nav_invitaciones where codigo = ?1 and anulada = 0 and confirmada_en >= ?2")
        .bind(codigo, desde).first();
      if (ya && ya.n >= tope) return h.json({ ok: false, error: "tope" }, 409);
    }
  }
  const r = await env.DB.prepare("insert or ignore into nav_invitaciones (aparato_hash, codigo) values (?1, ?2)").bind(huella, codigo).run();
  if (!(r.meta && r.meta.changes > 0)) return h.json({ ok: false, error: "ya-invitado" }, 409);
  // CG, 30-11: con el codigo basta. La luz se prende al confirmar en un telefono nuevo; ya no hacen falta 30 minutos
  // escuchados en 2 dias. Lo demas del antitrampa sigue: telefono nuevo, uno por aparato, no a uno mismo.
  await env.DB.prepare("update nav_invitaciones set activa_en = datetime('now') where aparato_hash = ?1 and activa_en is null")
    .bind(huella).run();
  // Un padrino (iPhone, 01-12) prende la luz pero no compite: sin puntos para la tabla de premios.
  let luzPrendida = quien.padrino === 1;
  if (quien.padrino !== 1 && sigue(await enCarrera(env, lista, etapa), quien.id)) {
    await env.DB.prepare("insert into nav_puntos (participante, etapa, tipo, puntos, detalle) values (?1, ?2, 'invitado', ?3, ?4)")
      .bind(quien.id, etapa, PUNTOS.invitado, huella.slice(0, 12)).run();
    luzPrendida = true;
  }
  return h.json({ ok: true, luzPrendida });
}

async function escucha(request, env, h) {
  const c = await h.leerCuerpo(request);
  if (!c) return h.json({ ok: false, error: "cuerpo" }, 400);
  const aparato = typeof c.aparato === "string" ? c.aparato.toLowerCase() : "";
  if (!HEX64.test(aparato)) return h.json({ ok: false, error: "aparato" }, 400);
  const hoy = diaEnColombia(Date.now());
  const dias = diasValidos(c.dias).filter(([d]) => d <= hoy);
  const lista = await etapas(env);
  const huella = await h.sha256("aparato:" + aparato);
  let sumados = 0;

  // 1. Un participante: sus puntos por escuchar, en la etapa de cada dia.
  const p = c.id ? await participante(env, h, c) : null;
  if (p && p.descalificado === 0) {
    const vivosPor = {};
    for (const [dia, minutos] of dias) {
      const etapa = etapaDelDia(lista, dia);
      if (!etapa) continue;
      if (!(etapa in vivosPor)) vivosPor[etapa] = await enCarrera(env, lista, etapa);
      if (!sigue(vivosPor[etapa], p.id)) continue;
      const antes = await env.DB.prepare("select minutos from nav_escucha where participante = ?1 and dia = ?2").bind(p.id, dia).first();
      const prev = antes ? antes.minutos : 0;
      if (minutos <= prev) continue;
      await env.DB.prepare(
        "insert into nav_escucha (participante, dia, minutos) values (?1, ?2, ?3) on conflict (participante, dia) do update set minutos = excluded.minutos",
      ).bind(p.id, dia, minutos).run();
      const pts = puntosDeEscucha(prev, minutos);
      if (pts > 0) {
        await env.DB.prepare("insert into nav_puntos (participante, etapa, tipo, puntos, detalle) values (?1, ?2, 'escucha', ?3, ?4)")
          .bind(p.id, etapa, pts, dia).run();
        sumados += pts;
      }
    }
  }

  // 2. Un telefono invitado: desde el 30-11 la invitacion se activa al confirmar el codigo (ver invitacion()). Esto queda
  //    solo para invitaciones viejas que se confirmaron antes del cambio y aun esperan sus 30 minutos.
  const inv = await env.DB.prepare("select codigo, activa_en, anulada from nav_invitaciones where aparato_hash = ?1").bind(huella).first();
  let activada = false;
  if (inv && !inv.activa_en && inv.anulada === 0) {
    const clave = "inv:" + huella;
    for (const [dia, minutos] of dias) {
      await env.DB.prepare(
        "insert into nav_escucha (participante, dia, minutos) values (?1, ?2, ?3) on conflict (participante, dia) do update set minutos = max(minutos, excluded.minutos)",
      ).bind(clave, dia, minutos).run();
    }
    const { results } = await env.DB.prepare("select dia, minutos from nav_escucha where participante = ?1 and minutos > 0").bind(clave).all();
    const total = results.reduce((s, r) => s + r.minutos, 0);
    if (invitacionActiva(total, results.map((r) => r.dia))) {
      const r = await env.DB.prepare(
        "update nav_invitaciones set activa_en = datetime('now'), minutos = ?2, dias = ?3 where aparato_hash = ?1 and activa_en is null",
      ).bind(huella, total, results.map((x) => x.dia).join(",")).run();
      const etapa = etapaActual(lista);
      const quien = await env.DB.prepare("select id, descalificado from nav_participantes where codigo = ?1").bind(inv.codigo).first();
      if (r.meta && r.meta.changes > 0 && etapa && quien && quien.descalificado === 0 && sigue(await enCarrera(env, lista, etapa), quien.id)) {
        await env.DB.prepare("insert into nav_puntos (participante, etapa, tipo, puntos, detalle) values (?1, ?2, 'invitado', ?3, ?4)")
          .bind(quien.id, etapa, PUNTOS.invitado, huella.slice(0, 12)).run();
        activada = true;
      }
    }
  }
  return h.json({ ok: true, sumados, invitacionActivada: activada });
}

async function evento(request, env, h) {
  const c = await h.leerCuerpo(request);
  if (!c) return h.json({ ok: false, error: "cuerpo" }, 400);
  const tipo = typeof c.tipo === "string" ? c.tipo : "";
  if (!MISIONES.includes(tipo)) return h.json({ ok: false, error: "tipo" }, 400);
  const p = await participante(env, h, c);
  if (!p || p.descalificado === 1) return h.json({ ok: false, error: "no-inscrito" }, 404);
  const lista = await etapas(env);
  const etapa = etapaActual(lista);
  if (!etapa) return h.json({ ok: false, error: "cerrado" }, 409);
  if (!sigue(await enCarrera(env, lista, etapa), p.id)) return h.json({ ok: false, error: "fuera" }, 409);
  // Calificar cuenta una sola vez en todo el concurso; las demas, una por ronda (el indice unico lo asegura).
  if (tipo === "calificar") {
    const ya = await env.DB.prepare("select 1 from nav_puntos where participante = ?1 and tipo = 'calificar'").bind(p.id).first();
    if (ya) return h.json({ ok: true, sumados: 0 });
  }
  const r = await env.DB.prepare("insert or ignore into nav_puntos (participante, etapa, tipo, puntos) values (?1, ?2, ?3, ?4)")
    .bind(p.id, etapa, tipo, PUNTOS[tipo]).run();
  return h.json({ ok: true, sumados: r.meta && r.meta.changes > 0 ? PUNTOS[tipo] : 0 });
}

/** Para la pagina lifemusic.app/i/CODIGO: el apodo de quien invita. */
async function quienInvita(env, h, codigo) {
  const c = (codigo || "").trim().toUpperCase();
  if (!CODIGO.test(c)) return h.json({ ok: false, error: "codigo" }, 400);
  const p = await env.DB.prepare("select apodo from nav_participantes where codigo = ?1 and descalificado = 0").bind(c).first();
  return p ? h.json({ ok: true, apodo: p.apodo }, 200, { "cache-control": "public, max-age=300" }) : h.json({ ok: false, error: "codigo" }, 404);
}

/**
 * Padrinos de luces (CG, 01-12): quien tiene iPhone se inscribe desde la web (lifemusic.app/aguinaldo) con apodo, nombre,
 * correo y mayoria de edad, y recibe su link. Sus amigos con Android prenden luces con su codigo; el no compite por
 * premios ni suma escuchando. No tiene telefono con la app: su «aparato» es una huella del propio id, para la tabla.
 * El navegador guarda id y secreto para ver despues sus luces (/concurso/mi-estado). Un correo, un padrino.
 */
export async function inscribirPadrino(c, env, h) {
  const apodo = typeof c.apodo === "string" ? c.apodo.trim() : "";
  if (!apodoValido(apodo)) return h.json({ ok: false, error: "apodo" }, 400);
  const nombre = h.texto(c.nombre, 60);
  if (!nombre || nombre.length < 2) return h.json({ ok: false, error: "nombre" }, 400);
  const correo = h.texto(c.correo, 120)?.toLowerCase();
  if (!correo || !h.CORREO.test(correo)) return h.json({ ok: false, error: "correo" }, 400);
  if (c.acepta !== true) return h.json({ ok: false, error: "bases" }, 400);
  if (c.mayor !== true) return h.json({ ok: false, error: "edad" }, 400);
  // Mientras dure el concurso (desde la inscripcion hasta la final).
  if (!etapaEn(await etapas(env), Date.now())) return h.json({ ok: false, error: "cerrado" }, 409);
  const yaCorreo = await env.DB.prepare("select 1 from nav_participantes where padrino = 1 and lower(correo) = ?1").bind(correo).first();
  if (yaCorreo) return h.json({ ok: false, error: "correo-inscrito" }, 409);
  const mismo = await env.DB.prepare("select 1 from nav_participantes where lower(apodo) = lower(?1)").bind(apodo).first();
  if (mismo) return h.json({ ok: false, error: "apodo-tomado" }, 409);
  const id = crypto.randomUUID();
  const secreto = [...crypto.getRandomValues(new Uint8Array(24))].map((b) => b.toString(16).padStart(2, "0")).join("");
  for (let intento = 0; intento < 5; intento++) {
    const codigo = generarCodigo();
    const r = await env.DB.prepare(
      `insert or ignore into nav_participantes (id, secreto_hash, codigo, apodo, nombre, correo, mayor_de_edad, aparato_hash, padrino)
       values (?1, ?2, ?3, ?4, ?5, ?6, 1, ?7, 1)`,
    ).bind(id, await h.sha256(secreto), codigo, apodo, nombre, correo, await h.sha256("padrino:" + id)).run();
    if (r.meta && r.meta.changes > 0) return h.json({ ok: true, padrino: true, codigo, link: LINK + codigo, id, secreto });
  }
  return h.json({ ok: false, error: "reintenta" }, 503);
}

/** Las rutas del concurso. Devuelve null si la ruta no es suya. Las escrituras ya llegan filtradas (solo la app). */
export async function rutasDelConcurso(request, env, h, ruta, url) {
  if (!ruta.startsWith("/concurso/")) return null;
  if (request.method === "GET") {
    if (ruta === "/concurso/estado") return h.json(await estadoPublico(env), 200, { "cache-control": "public, max-age=30" });
    if (ruta === "/concurso/invita") return quienInvita(env, h, url.searchParams.get("codigo"));
    return null;
  }
  if (request.method === "POST") {
    if (ruta === "/concurso/inscribirse") return inscribirse(request, env, h);
    if (ruta === "/concurso/mi-estado") return miEstado(request, env, h);
    if (ruta === "/concurso/invitacion") return invitacion(request, env, h);
    if (ruta === "/concurso/escucha") return escucha(request, env, h);
    if (ruta === "/concurso/evento") return evento(request, env, h);
  }
  return null;
}
