/*
 * 2.1.1 · Pagos de apoyo y sugerencias en la Sala (pedido de CG, 14-11-2026).
 *
 * Cada persona del equipo (activa o en pausa) llena sus datos para recibir el pago de apoyo: si es mayor de edad,
 * su identificacion, como recibe (llave Bre-B o cuenta), a nombre de quien y el certificado bancario (solo mayores).
 * CG los revisa, los aprueba o pide corregir, y programa el pago (monto, moneda, fecha y hora, a nombre de quien).
 * La Sala NO mueve plata: solo registra y le muestra a la persona el estado.
 *
 * Datos temporales: lo sensible va cifrado (AES-GCM con una llave derivada de PIMIENTA) y se borra solo 30 dias
 * despues de marcar el pago como enviado, o a los 60 dias de enviarlo si nunca se paga. El certificado vive cifrado
 * en KV (cert:<persona>) con su propio vencimiento de 60 dias.
 */

const DIA = 86400000;
const GUARDAR_SIN_PAGO = 60 * DIA;
const GUARDAR_TRAS_PAGO = 30 * DIA;
const MAX_CERTIFICADO = 3 * 1024 * 1024;
const TIPOS_ID = ["CC", "TI", "CE", "PA", "PPT"];
const TIPOS_LLAVE = ["celular", "cedula", "correo", "alfanumerica"];
const TIPOS_CUENTA = ["ahorros", "corriente"];
const FORMATOS = { "application/pdf": [0x25, 0x50, 0x44, 0x46], "image/jpeg": [0xff, 0xd8, 0xff], "image/png": [0x89, 0x50, 0x4e, 0x47] };

// ── Cifrado ──────────────────────────────────────────────────────────────────
let llave = null;
let llaveDe = null;
async function llaveDeCifrado(env) {
  if (!llave || llaveDe !== env.PIMIENTA) {
    const base = await crypto.subtle.importKey("raw", new TextEncoder().encode(env.PIMIENTA), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
    const bruto = await crypto.subtle.sign("HMAC", base, new TextEncoder().encode("cifrado:pagos-de-apoyo"));
    llave = await crypto.subtle.importKey("raw", bruto, "AES-GCM", false, ["encrypt", "decrypt"]);
    llaveDe = env.PIMIENTA;
  }
  return llave;
}
async function cifrar(env, bytes) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ct = new Uint8Array(await crypto.subtle.encrypt({ name: "AES-GCM", iv }, await llaveDeCifrado(env), bytes));
  const out = new Uint8Array(12 + ct.length);
  out.set(iv);
  out.set(ct, 12);
  return out;
}
async function descifrar(env, bytes) {
  return new Uint8Array(await crypto.subtle.decrypt({ name: "AES-GCM", iv: bytes.subarray(0, 12) }, await llaveDeCifrado(env), bytes.subarray(12)));
}
const aBase64 = (u8) => { let s = ""; for (let i = 0; i < u8.length; i += 8192) s += String.fromCharCode(...u8.subarray(i, i + 8192)); return btoa(s); };
const deBase64 = (t) => Uint8Array.from(atob(t), (c) => c.charCodeAt(0));
// También los usa premios.js (los datos de entrega de los ganadores del Aguinaldo, 11-12).
export async function cifrarJson(env, o) { return aBase64(await cifrar(env, new TextEncoder().encode(JSON.stringify(o)))); }
export async function descifrarJson(env, t) { return JSON.parse(new TextDecoder().decode(await descifrar(env, deBase64(t)))); }
export { TIPOS_ID, TIPOS_LLAVE, TIPOS_CUENTA };

/** Borra lo que ya cumplio su tiempo: los datos, el certificado y el nombre en los pagos. */
async function limpiar(env, ahora) {
  const { results } = await env.DB.prepare("select persona_id from datos_pago where borrar_en < ?").bind(ahora).all();
  for (const f of results) {
    if (env.APKS) await env.APKS.delete(`cert:${f.persona_id}`).catch(() => {});
    await env.DB.batch([
      env.DB.prepare("delete from datos_pago where persona_id = ?").bind(f.persona_id),
      env.DB.prepare("update pagos set a_nombre = null where persona_id = ?").bind(f.persona_id),
    ]);
  }
}

const pagoPublico = (p) => ({
  id: p.id, monto: p.centavos / 100, moneda: p.moneda, concepto: p.concepto, aNombre: p.a_nombre,
  programadoEn: p.programado_en, estado: p.estado, pagadoEn: p.pagado_en, creadoEn: p.creado_en,
});

/**
 * Las rutas de pagos y sugerencias. Devuelve la respuesta, o null si la ruta no es de aqui.
 * H = { respuesta, error, leerCuerpo, anotar, texto, nuevoId, ID }.
 */
export async function rutasDePagos(ctx, { yo, duenio, m, r0, r1, r2, r3, conActa, H }) {
  const { env } = ctx;
  const db = env.DB;
  const { respuesta, error, leerCuerpo, anotar, texto, nuevoId, ID } = H;

  // ── Sugerencias: cualquiera del equipo escribe; CG las lee todas ──
  if (r0 === "sugerencias") {
    if (!duenio) { const no = conActa(); if (no) return no; }
    if (m === "GET" && !r1) {
      const q = duenio
        ? db.prepare(`select s.id, s.texto, s.creada_en, s.leida_en, p.nombre from sugerencias s left join personas p on p.id = s.persona_id
                       order by s.leida_en is not null, s.creada_en desc limit 100`)
        : db.prepare("select id, texto, creada_en, leida_en from sugerencias where persona_id = ? order by creada_en desc limit 50").bind(yo.id);
      return respuesta(ctx, { ok: true, lista: (await q.all()).results });
    }
    if (m === "POST" && !r1) {
      const c = await leerCuerpo(ctx);
      const t = c && texto(c.texto, 1000, { multilinea: true });
      if (!t || t.length < 3) return error(ctx, "texto");
      const hoy = await db.prepare("select count(*) as n from sugerencias where persona_id = ? and creada_en > ?").bind(yo.id, ctx.ahora - DIA).first();
      if (hoy.n >= 20) return error(ctx, "demasiadas", 429);
      await db.prepare("insert into sugerencias (id, persona_id, texto, creada_en) values (?, ?, ?, ?)").bind(nuevoId(), yo.id, t, ctx.ahora).run();
      await anotar(ctx, yo.id, "sugerencia", `${yo.nombre} dejó una sugerencia.`);
      return respuesta(ctx, { ok: true });
    }
    if (m === "POST" && duenio && ID.test(r1 || "") && r2 === "leida") {
      await db.prepare("update sugerencias set leida_en = ? where id = ? and leida_en is null").bind(ctx.ahora, r1).run();
      return respuesta(ctx, { ok: true });
    }
    return null;
  }

  // ── Lo de cada persona: sus datos y sus pagos ──
  if (r0 === "pago") {
    if (duenio) return error(ctx, "no-existe", 404);
    const no = conActa();
    if (no) return no;
    await limpiar(env, ctx.ahora);
    const mios = await db.prepare("select * from datos_pago where persona_id = ?").bind(yo.id).first();

    if (m === "GET" && !r1) {
      const { results } = await db.prepare("select * from pagos where persona_id = ? and estado != 'anulado' order by programado_en desc").bind(yo.id).all();
      return respuesta(ctx, {
        ok: true,
        datos: mios ? { estado: mios.estado, motivo: mios.motivo, mayor: !!mios.mayor, metodo: mios.metodo, finales: mios.finales, certificado: !!mios.certificado, enviadoEn: mios.enviado_en, borrarEn: mios.borrar_en } : null,
        pagos: results.map(pagoPublico),
      });
    }
    if (m === "POST" && r1 === "datos") {
      if (mios && mios.estado === "aprobado") return error(ctx, "ya-aprobado", 409);
      const c = await leerCuerpo(ctx);
      if (!c || c.autoriza !== true) return error(ctx, "autoriza");
      if (typeof c.mayor !== "boolean") return error(ctx, "mayor");
      const d = {
        tipoId: TIPOS_ID.includes(c.tipoId) ? c.tipoId : null,
        numeroId: texto(c.numeroId, 20),
        titular: texto(c.titular, 100),
        metodo: c.metodo === "llave" || c.metodo === "cuenta" ? c.metodo : null,
        banco: texto(c.banco, 60),
      };
      if (!d.tipoId) return error(ctx, "tipo-id");
      if (!d.numeroId || !/^[0-9A-Za-z.-]{4,20}$/.test(d.numeroId)) return error(ctx, "numero-id");
      if (!d.titular || d.titular.length < 3) return error(ctx, "titular");
      if (!d.metodo) return error(ctx, "metodo");
      if (!d.banco || d.banco.length < 2) return error(ctx, "banco");
      if (d.metodo === "llave") {
        d.llaveTipo = TIPOS_LLAVE.includes(c.llaveTipo) ? c.llaveTipo : null;
        d.llave = texto(c.llave, 80);
        if (!d.llaveTipo) return error(ctx, "llave-tipo");
        if (!d.llave || d.llave.length < 3) return error(ctx, "llave");
      } else {
        d.tipoCuenta = TIPOS_CUENTA.includes(c.tipoCuenta) ? c.tipoCuenta : null;
        d.cuenta = texto(c.cuenta, 30);
        if (!d.tipoCuenta) return error(ctx, "tipo-cuenta");
        if (!d.cuenta || !/^[0-9-]{4,30}$/.test(d.cuenta)) return error(ctx, "cuenta");
      }
      const numero = d.metodo === "llave" ? d.llave : d.cuenta;
      const finales = numero.replace(/[^0-9A-Za-z]/g, "").slice(-4);
      const certificado = mios && c.mayor ? mios.certificado : 0;
      if (!c.mayor && env.APKS) await env.APKS.delete(`cert:${yo.id}`).catch(() => {});
      await db.prepare(`insert or replace into datos_pago (persona_id, mayor, metodo, cifrado, finales, certificado, estado, motivo, enviado_en, revisado_en, borrar_en)
                        values (?, ?, ?, ?, ?, ?, 'revision', null, ?, null, ?)`)
        .bind(yo.id, c.mayor ? 1 : 0, d.metodo, await cifrarJson(env, d), finales, certificado, ctx.ahora, ctx.ahora + GUARDAR_SIN_PAGO).run();
      await anotar(ctx, yo.id, "pago", `${yo.nombre} envió sus datos para el pago de apoyo.`);
      return respuesta(ctx, { ok: true });
    }
    if (m === "POST" && r1 === "certificado") {
      if (!mios) return error(ctx, "primero-datos", 409);
      if (mios.estado === "aprobado") return error(ctx, "ya-aprobado", 409);
      if (!mios.mayor) return error(ctx, "no-aplica", 409);
      if (!env.APKS) return error(ctx, "sin-configurar", 503);
      const tipo = (ctx.req.headers.get("content-type") || "").split(";")[0].trim();
      if (!FORMATOS[tipo]) return error(ctx, "formato");
      const bytes = new Uint8Array(await ctx.req.arrayBuffer());
      if (!bytes.length || bytes.length > MAX_CERTIFICADO) return error(ctx, "tamano");
      if (!FORMATOS[tipo].every((b, i) => bytes[i] === b)) return error(ctx, "formato");
      await env.APKS.put(`cert:${yo.id}`, await cifrar(env, bytes), { expirationTtl: GUARDAR_SIN_PAGO / 1000, metadata: { tipo } });
      await db.prepare("update datos_pago set certificado = 1, estado = 'revision', motivo = null where persona_id = ?").bind(yo.id).run();
      await anotar(ctx, yo.id, "pago", `${yo.nombre} subió su certificado bancario.`);
      return respuesta(ctx, { ok: true });
    }
    return null;
  }

  // ── Lo de CG: revisar datos, programar y marcar pagos ──
  if (r0 === "pagos") {
    if (!duenio) return error(ctx, "no-existe", 404);
    await limpiar(env, ctx.ahora);

    if (m === "GET" && !r1) {
      const { results: personas } = await db.prepare(
        "select id, nombre, rol, estado, numero from personas where rol != 'duenio' and estado in ('prueba', 'activa', 'pausa', 'invitada') order by numero",
      ).all();
      const { results: datos } = await db.prepare("select * from datos_pago").all();
      const { results: pagos } = await db.prepare("select * from pagos order by programado_en desc").all();
      const lista = [];
      for (const p of personas) {
        const d = datos.find((x) => x.persona_id === p.id);
        let detalle = null;
        if (d) {
          try { detalle = await descifrarJson(env, d.cifrado); } catch { detalle = null; }
        }
        lista.push({
          ...p,
          datos: d ? { estado: d.estado, motivo: d.motivo, mayor: !!d.mayor, metodo: d.metodo, certificado: !!d.certificado, enviadoEn: d.enviado_en, revisadoEn: d.revisado_en, borrarEn: d.borrar_en, ...(detalle || {}) } : null,
          pagos: pagos.filter((x) => x.persona_id === p.id).map(pagoPublico),
        });
      }
      return respuesta(ctx, { ok: true, personas: lista });
    }
    if (m === "GET" && ID.test(r1 || "") && r2 === "certificado") {
      const v = env.APKS && (await env.APKS.getWithMetadata(`cert:${r1}`, "arrayBuffer"));
      if (!v || !v.value) return error(ctx, "no-existe", 404);
      const bytes = await descifrar(env, new Uint8Array(v.value));
      const tipo = (v.metadata && v.metadata.tipo) || "application/octet-stream";
      const ext = { "application/pdf": "pdf", "image/jpeg": "jpg", "image/png": "png" }[tipo] || "bin";
      return new Response(bytes, {
        headers: {
          "content-type": tipo, "content-disposition": `inline; filename="certificado.${ext}"`,
          "cache-control": "private, no-store", "x-content-type-options": "nosniff", "x-robots-tag": "noindex, nofollow",
          "content-security-policy": "default-src 'none'; img-src 'self'; style-src 'unsafe-inline'; object-src 'self'",
        },
      });
    }
    // Aprobar los datos o pedir que los corrija (con el motivo).
    if (m === "POST" && ID.test(r1 || "") && r2 === "datos") {
      const c = await leerCuerpo(ctx);
      const d = await db.prepare("select persona_id from datos_pago where persona_id = ?").bind(r1).first();
      if (!d) return error(ctx, "no-existe", 404);
      if (c && c.aprobar === true) {
        await db.prepare("update datos_pago set estado = 'aprobado', motivo = null, revisado_en = ? where persona_id = ?").bind(ctx.ahora, r1).run();
        await anotar(ctx, yo.id, "pago", "CG aprobó unos datos de pago.");
        return respuesta(ctx, { ok: true });
      }
      const motivo = c && texto(c.corregir, 300, { multilinea: true });
      if (!motivo || motivo.length < 3) return error(ctx, "motivo");
      await db.prepare("update datos_pago set estado = 'corregir', motivo = ?, revisado_en = ? where persona_id = ?").bind(motivo, ctx.ahora, r1).run();
      await anotar(ctx, yo.id, "pago", "CG pidió corregir unos datos de pago.");
      return respuesta(ctx, { ok: true });
    }
    // Programar un pago.
    if (m === "POST" && ID.test(r1 || "") && r2 === "nuevo") {
      const c = await leerCuerpo(ctx);
      const p = await db.prepare("select id from personas where id = ? and rol != 'duenio'").bind(r1).first();
      if (!p) return error(ctx, "no-existe", 404);
      const monto = c && typeof c.monto === "number" && Number.isFinite(c.monto) ? Math.round(c.monto * 100) : 0;
      if (monto <= 0 || monto > 1e12) return error(ctx, "monto");
      const moneda = c.moneda === "COP" ? "COP" : c.moneda === "USD" ? "USD" : null;
      if (!moneda) return error(ctx, "moneda");
      const cuando = Number.isInteger(c.programadoEn) ? c.programadoEn : 0;
      if (cuando < ctx.ahora - DIA || cuando > ctx.ahora + 365 * DIA) return error(ctx, "fecha");
      const concepto = texto(c.concepto, 120, { vacio: true });
      const aNombre = texto(c.aNombre, 100);
      if (concepto === null) return error(ctx, "concepto");
      if (!aNombre) return error(ctx, "a-nombre");
      await db.prepare("insert into pagos (id, persona_id, centavos, moneda, concepto, a_nombre, programado_en, estado, creado_en) values (?, ?, ?, ?, ?, ?, ?, 'aprobado', ?)")
        .bind(nuevoId(), r1, monto, moneda, concepto || null, aNombre, cuando, ctx.ahora).run();
      await anotar(ctx, yo.id, "pago", "CG programó un pago de apoyo.");
      return respuesta(ctx, { ok: true });
    }
    // Marcarlo como enviado (los datos se borran 30 dias despues) o anularlo.
    if (m === "POST" && r1 === "pago" && ID.test(r2 || "") && r3 === "estado") {
      const c = await leerCuerpo(ctx);
      const estado = c && (c.estado === "pagado" || c.estado === "anulado") ? c.estado : null;
      if (!estado) return error(ctx, "estado");
      const p = await db.prepare("select persona_id from pagos where id = ? and estado = 'aprobado'").bind(r2).first();
      if (!p) return error(ctx, "no-existe", 404);
      await db.prepare("update pagos set estado = ?, pagado_en = ? where id = ?").bind(estado, estado === "pagado" ? ctx.ahora : null, r2).run();
      if (estado === "pagado") {
        const quedan = await db.prepare("select count(*) as n from pagos where persona_id = ? and estado = 'aprobado'").bind(p.persona_id).first();
        if (!quedan.n) await db.prepare("update datos_pago set borrar_en = ? where persona_id = ?").bind(ctx.ahora + GUARDAR_TRAS_PAGO, p.persona_id).run();
      }
      await anotar(ctx, yo.id, "pago", estado === "pagado" ? "CG marcó un pago de apoyo como enviado." : "CG anuló un pago de apoyo.");
      return respuesta(ctx, { ok: true });
    }
    return null;
  }
  return null;
}
