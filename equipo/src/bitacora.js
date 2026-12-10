/*
 * 08-12 · Sala nueva (bloque 6): la bitacora en paginas. Es una auditoria, asi que solo se lee: no hay ruta para
 * borrar ni editar una linea. CG ve todo; la persona del equipo, solo lo suyo (Ley 1581: minimo acceso).
 *
 * Paginas de 50 de la mas nueva a la mas vieja, con el id como cursor (`antes`): asi una linea nueva no corre las
 * paginas que ya se leyeron. Los filtros son la persona y un grupo de acciones; cada grupo es una lista fija, para
 * que nadie arme un filtro con texto libre.
 */

export const POR_PAGINA = 50;

/** Las acciones que `anotar()` escribe, en los grupos que muestra la Sala. Una accion nueva entra en «Todo». */
export const GRUPOS_BITACORA = {
  entradas: ["pase-impreso", "pase-abierto", "pase-validado", "pase-anulado", "aparato-enlazado", "sesion-cerrada", "acceso-cortado", "alerta"],
  legal: ["acta-firmada", "acta-completa", "politica-aceptada", "solicitud-datos", "datos-descargados", "contratacion"],
  equipo: ["persona", "acceso", "telefono", "pago", "recorrido"],
  produccion: ["idea", "nota", "incidencia", "prueba", "falla", "aviso", "texto-app", "toma-bajada", "estreno", "registro", "publicar"],
  comunidad: ["aguinaldo", "resena", "sugerencia"],
};

const ID = /^[0-9a-f-]{36}$/;

/**
 * Arma la consulta a partir de los parametros de la URL. Devuelve `{ sql, valores }` o `{ error }`.
 * Pide una fila de mas para saber si hay otra pagina sin contar toda la tabla.
 */
export function consultaBitacora(q, { duenio, yoId }) {
  const donde = [];
  const valores = [];

  if (q.has("antes")) {
    const antes = Number(q.get("antes"));
    if (!Number.isSafeInteger(antes) || antes < 1) return { error: "antes" };
    donde.push("b.id < ?");
    valores.push(antes);
  }

  // La persona del equipo no elige: siempre ve solo lo suyo, aunque mande otra persona en la URL.
  const persona = q.get("persona");
  if (!duenio) {
    donde.push("b.persona_id = ?");
    valores.push(yoId);
  } else if (persona) {
    if (!ID.test(persona)) return { error: "persona" };
    donde.push("b.persona_id = ?");
    valores.push(persona);
  }

  const grupo = q.get("grupo");
  if (grupo) {
    if (!Object.hasOwn(GRUPOS_BITACORA, grupo)) return { error: "grupo" };
    const acciones = GRUPOS_BITACORA[grupo];
    donde.push(`b.accion in (${acciones.map(() => "?").join(", ")})`);
    valores.push(...acciones);
  }

  const sql =
    "select b.id, b.accion, b.detalle, b.aparato, b.creada_en, b.persona_id, p.nombre as persona " +
    "from bitacora b left join personas p on p.id = b.persona_id" +
    (donde.length ? ` where ${donde.join(" and ")}` : "") +
    ` order by b.id desc limit ${POR_PAGINA + 1}`;
  return { sql, valores };
}

/** Corta la fila de mas y dice desde donde sigue la pagina siguiente (o null si no hay mas). */
export function paginaDe(filas) {
  const hay = filas.length > POR_PAGINA;
  const pagina = hay ? filas.slice(0, POR_PAGINA) : filas;
  return { filas: pagina, siguiente: hay ? pagina[pagina.length - 1].id : null };
}
