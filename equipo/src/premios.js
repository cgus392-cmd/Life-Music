/*
 * 11-12-2026 · Los premios del Aguinaldo (pedido de CG): el link privado de cada ganador.
 *
 * CG crea en la Sala un link por ganador (lifemusic.app/premio/#<token>) y se lo manda en el correo. Con ese link, y
 * solo con ese, el ganador ve su premio y deja los datos para la entrega: quien lo recibe, su celular y, según el
 * premio, la dirección (los AirPods), el correo (la tarjeta de regalo) o dónde recibir el dinero (llave Bre-B o cuenta).
 * El dinero es opcional para los otros premios: quien gana se lleva también su saldo por amigos invitados.
 *
 * - El link no se guarda: solo su huella (HMAC con la PIMIENTA). Si CG crea otro, el anterior deja de servir.
 * - Lo sensible va cifrado con la llave de los pagos de apoyo (pagos.js). El ganador nunca vuelve a ver lo que envió:
 *   solo la fecha y los cuatro últimos números, por si alguien más llega a tener el link.
 * - Se borra solo: 30 días después de marcar el premio como entregado, o a los 60 días de enviarlo si nunca se entrega.
 * - Los links equivocados cuentan como intentos fallidos (los mismos de los pases): a los 5, la conexión espera 15 min.
 * - La Sala NO mueve plata ni manda nada: solo guarda los datos para que CG haga la entrega.
 */
import { cifrarJson, descifrarJson, TIPOS_CUENTA, TIPOS_ID, TIPOS_LLAVE } from "./pagos.js";

const DIA = 86400000;
const GUARDAR_SIN_ENTREGA = 60 * DIA;
const GUARDAR_TRAS_ENTREGA = 30 * DIA;
const TOKEN = /^[0-9a-f]{64}$/;
const ID = /^[0-9a-f-]{36}$/;
const CORREO = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

/** Los premios del Aguinaldo (bases, 30-11). La tarjeta del 2.º va sin cifra: su valor depende de sus invitados. */
export const PREMIOS = [
  { puesto: 1, premio: "unos AirPods Pro 3", tipo: "fisico" },
  { puesto: 2, premio: "una tarjeta de regalo", tipo: "tarjeta" },
  { puesto: 3, premio: "100.000 pesos", tipo: "dinero" },
  // 12-12 · CG premia también al 4.º y al 5.º. El 5.º cobra su saldo por amigos invitados (sin cifra aquí: sale de la Sala).
  { puesto: 4, premio: "unos AirPods Pro", tipo: "fisico" },
  { puesto: 5, premio: "el saldo de tus amigos invitados", tipo: "dinero" },
];

/** Los cinco primeros (12-12: CG premia hasta el 5.º) con el orden del concurso (comunidad/src/concurso.js · ordenar): más luces y, en empate, quien llegó primero. */
async function ganadores(env) {
  if (!env.COMUNIDAD) return [];
  const { results } = await env.COMUNIDAD.prepare(
    `select p.id, p.apodo, coalesce(sum(n.puntos), 0) as luces, coalesce(max(n.creado_en), p.inscrito_en) as ultimo
       from nav_participantes p left join nav_puntos n on n.participante = p.id and n.etapa in ('ronda1', 'semifinal', 'final')
      where p.descalificado = 0 and p.padrino = 0 group by p.id
      order by luces desc, ultimo asc, p.id asc limit 5`,
  ).all();
  return results;
}

async function limpiar(env, ahora) {
  await env.DB.prepare("update premios set cifrado = null, finales = null where borrar_en is not null and borrar_en < ?").bind(ahora).run();
}

/** Lo que ve el ganador en su página: nunca sus datos, solo si ya llegaron. */
const vistaGanador = (f) => ({
  apodo: f.apodo, puesto: f.puesto, luces: f.luces, premio: f.premio, tipo: f.tipo, estado: f.estado, motivo: f.motivo,
  enviadoEn: f.enviado_en, entregadoEn: f.entregado_en, finales: f.finales, borrarEn: f.borrar_en,
});

/** Revisa y arma los datos de la entrega. Devuelve [datos] o [null, codigoDeError]. */
function leerDatos(c, tipo, texto) {
  if (!c || c.autoriza !== true) return [null, "autoriza"];
  const d = { nombre: texto(c.nombre, 100), celular: texto(c.celular, 20) };
  if (!d.nombre || d.nombre.length < 3) return [null, "nombre"];
  if (!d.celular || !/^\+?[0-9 ]{7,19}$/.test(d.celular)) return [null, "celular"];
  if (tipo === "fisico") {
    d.direccion = texto(c.direccion, 150);
    d.ciudad = texto(c.ciudad, 60);
    d.departamento = texto(c.departamento, 60);
    d.indicaciones = texto(c.indicaciones, 300, { multilinea: true, vacio: true });
    if (!d.direccion || d.direccion.length < 5) return [null, "direccion"];
    if (!d.ciudad || d.ciudad.length < 2) return [null, "ciudad"];
    if (!d.departamento || d.departamento.length < 2) return [null, "departamento"];
    if (d.indicaciones === null) return [null, "indicaciones"];
  }
  if (tipo === "tarjeta") {
    d.correo = texto(c.correo, 120);
    if (!d.correo || !CORREO.test(d.correo)) return [null, "correo"];
  }
  // El dinero: obligatorio en el premio en efectivo; en los otros, solo si quiere recibir su saldo.
  if (tipo === "dinero" || c.dinero === true) {
    const p = {
      tipoId: TIPOS_ID.includes(c.tipoId) ? c.tipoId : null,
      numeroId: texto(c.numeroId, 20),
      titular: texto(c.titular, 100),
      metodo: c.metodo === "llave" || c.metodo === "cuenta" ? c.metodo : null,
      banco: texto(c.banco, 60),
    };
    if (!p.tipoId) return [null, "tipo-id"];
    if (!p.numeroId || !/^[0-9A-Za-z.-]{4,20}$/.test(p.numeroId)) return [null, "numero-id"];
    if (!p.titular || p.titular.length < 3) return [null, "titular"];
    if (!p.metodo) return [null, "metodo"];
    if (!p.banco || p.banco.length < 2) return [null, "banco"];
    if (p.metodo === "llave") {
      p.llaveTipo = TIPOS_LLAVE.includes(c.llaveTipo) ? c.llaveTipo : null;
      p.llave = texto(c.llave, 80);
      if (!p.llaveTipo) return [null, "llave-tipo"];
      if (!p.llave || p.llave.length < 3) return [null, "llave"];
    } else {
      p.tipoCuenta = TIPOS_CUENTA.includes(c.tipoCuenta) ? c.tipoCuenta : null;
      p.cuenta = texto(c.cuenta, 30);
      if (!p.tipoCuenta) return [null, "tipo-cuenta"];
      if (!p.cuenta || !/^[0-9-]{4,30}$/.test(p.cuenta)) return [null, "cuenta"];
    }
    d.dinero = p;
  }
  return [d];
}

/**
 * La página del ganador (sin sesión): POST /premio/ver y POST /premio/datos, con el link en el cuerpo (nunca en la
 * dirección, para que no quede en registros). H = { respuesta, error, leerCuerpo, texto, huella, revisarIntentos, fallo, anotar }.
 */
export async function paginaDelPremio(ctx, r1, H) {
  const { env } = ctx;
  const { respuesta, error, leerCuerpo, texto, huella, revisarIntentos, fallo, anotar } = H;
  if (ctx.req.method !== "POST" || (r1 !== "ver" && r1 !== "datos")) return error(ctx, "no-existe", 404);
  const intento = await revisarIntentos(ctx);
  if (intento.bloqueado) return error(ctx, "bloqueado", 429);
  const c = await leerCuerpo(ctx);
  const t = c && typeof c.t === "string" && TOKEN.test(c.t) ? c.t : null;
  const fila = t && (await env.DB.prepare("select * from premios where token_hash = ?").bind(await huella(env, "premio", t)).first());
  if (!fila) {
    await fallo(ctx, intento);
    return error(ctx, "link", 404);
  }
  if (r1 === "ver") return respuesta(ctx, { ok: true, premio: vistaGanador(fila) });

  if (fila.estado === "entregado") return error(ctx, "ya-entregado", 409);
  const [d, malo] = leerDatos(c, fila.tipo, texto);
  if (!d) return error(ctx, malo);
  const numero = d.dinero ? (d.dinero.metodo === "llave" ? d.dinero.llave : d.dinero.cuenta) : "";
  const finales = numero ? numero.replace(/[^0-9A-Za-z]/g, "").slice(-4) : null;
  await env.DB.prepare(
    "update premios set cifrado = ?, finales = ?, estado = 'recibido', motivo = null, enviado_en = ?, borrar_en = ? where id = ?",
  ).bind(await cifrarJson(env, d), finales, ctx.ahora, ctx.ahora + GUARDAR_SIN_ENTREGA, fila.id).run();
  await anotar(ctx, null, "premio", `${fila.apodo} (${fila.puesto}.º del Aguinaldo) envió sus datos para la entrega del premio.`);
  const nueva = await env.DB.prepare("select * from premios where id = ?").bind(fila.id).first();
  return respuesta(ctx, { ok: true, premio: vistaGanador(nueva) });
}

/**
 * Lo de CG en la Sala (con sesión, solo el dueño): GET /premios, POST /premios/crear y POST /premios/<id>/estado.
 * H = { respuesta, error, leerCuerpo, texto, huella, anotar, nuevoId, tokenAlAzar }.
 */
export async function rutasDePremios(ctx, { yo, duenio, m, r1, r2, H }) {
  const { env } = ctx;
  const db = env.DB;
  const { respuesta, error, leerCuerpo, texto, huella, anotar, nuevoId, tokenAlAzar } = H;
  if (!duenio) return error(ctx, "no-existe", 404);
  await limpiar(env, ctx.ahora);

  if (m === "GET" && !r1) {
    const lista = await ganadores(env);
    const { results: filas } = await db.prepare("select * from premios order by puesto").all();
    const premios = [];
    for (const def of PREMIOS) {
      const g = lista[def.puesto - 1] || null;
      const f = filas.find((x) => x.puesto === def.puesto) || null;
      let datos = null;
      if (f && f.cifrado) {
        try { datos = await descifrarJson(env, f.cifrado); } catch { datos = null; }
      }
      premios.push({
        ...def,
        ganador: g ? { id: g.id, apodo: g.apodo, luces: g.luces } : null,
        link: f ? {
          id: f.id, apodo: f.apodo, luces: f.luces, estado: f.estado, motivo: f.motivo, creadoEn: f.creado_en,
          enviadoEn: f.enviado_en, entregadoEn: f.entregado_en, borrarEn: f.borrar_en, datos,
        } : null,
      });
    }
    return respuesta(ctx, { ok: true, premios });
  }

  // Crear el link de un puesto (o uno nuevo: el anterior deja de servir). El link se muestra una sola vez.
  if (m === "POST" && r1 === "crear" && !r2) {
    const c = await leerCuerpo(ctx);
    const def = PREMIOS.find((p) => c && p.puesto === c.puesto);
    if (!def) return error(ctx, "puesto");
    const g = (await ganadores(env))[def.puesto - 1];
    if (!g) return error(ctx, "sin-ganador", 409);
    const token = tokenAlAzar();
    const hash = await huella(env, "premio", token);
    const antes = await db.prepare("select id, participante_id from premios where puesto = ?").bind(def.puesto).first();
    if (antes && antes.participante_id === g.id) {
      await db.prepare("update premios set token_hash = ?, creado_en = ? where id = ?").bind(hash, ctx.ahora, antes.id).run();
    } else {
      // Primera vez, o el puesto cambió de dueño (una descalificación): se empieza de cero.
      if (antes) await db.prepare("delete from premios where id = ?").bind(antes.id).run();
      await db.prepare(
        `insert into premios (id, puesto, participante_id, apodo, luces, premio, tipo, token_hash, estado, creado_en)
         values (?, ?, ?, ?, ?, ?, ?, ?, 'esperando', ?)`,
      ).bind(nuevoId(), def.puesto, g.id, g.apodo, g.luces, def.premio, def.tipo, hash, ctx.ahora).run();
    }
    await anotar(ctx, yo.id, "premio", `CG creó el link del premio de ${g.apodo} (${def.puesto}.º del Aguinaldo).`);
    return respuesta(ctx, { ok: true, link: `https://lifemusic.app/premio/#${token}` });
  }

  // Marcar como entregado (los datos se borran 30 días después) o pedir que corrija (con el motivo).
  if (m === "POST" && ID.test(r1 || "") && r2 === "estado") {
    const c = await leerCuerpo(ctx);
    const f = await db.prepare("select id, apodo, estado from premios where id = ?").bind(r1).first();
    if (!f) return error(ctx, "no-existe", 404);
    if (c && c.estado === "entregado") {
      if (f.estado !== "recibido") return error(ctx, "sin-datos", 409);
      await db.prepare("update premios set estado = 'entregado', motivo = null, entregado_en = ?, borrar_en = ? where id = ?")
        .bind(ctx.ahora, ctx.ahora + GUARDAR_TRAS_ENTREGA, r1).run();
      await anotar(ctx, yo.id, "premio", `CG marcó como entregado el premio de ${f.apodo}.`);
      return respuesta(ctx, { ok: true });
    }
    if (c && c.estado === "corregir") {
      if (f.estado !== "recibido") return error(ctx, "sin-datos", 409);
      const motivo = texto(c.motivo, 300, { multilinea: true });
      if (!motivo || motivo.length < 3) return error(ctx, "motivo");
      await db.prepare("update premios set estado = 'corregir', motivo = ? where id = ?").bind(motivo, r1).run();
      await anotar(ctx, yo.id, "premio", `CG le pidió a ${f.apodo} corregir los datos del premio.`);
      return respuesta(ctx, { ok: true });
    }
    return error(ctx, "estado");
  }
  return null;
}
