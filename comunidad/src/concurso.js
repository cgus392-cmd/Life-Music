/* Concurso navideño (2.1.1) · servidor. Bloque B2, 14-11-2026.
   Bases y plan: docs/versiones/2.1.1/concurso-navideno.md. Tablas: concurso-navideno.sql.

   Rutas (las escrituras solo desde la app, como el resto de este Worker):
     GET  /concurso/estado        etapas, etapa actual, tabla publica (apodo y puntos) y participantes
     POST /concurso/inscribirse   {id, secreto, apodo, nombre, correo, mayor, acepta, aparato} -> {codigo, link}
     POST /concurso/mi-estado     {id, secreto} -> mis puntos, mis invitados y si sigo en carrera
     POST /concurso/invitacion    {aparato, codigo, nuevo}: lo confirma el telefono invitado
     POST /concurso/escucha       {aparato, dias: {"AAAA-MM-DD": minutos}, id?, secreto?}
     POST /concurso/evento        {id, secreto, tipo}: las misiones

   Reglas (CG, 14-11; cambiadas el 03-12): las luces se ACUMULAN de ronda en ronda, ya no vuelven a cero (CG: si se
   reinician, la gente siente que pierde lo hecho y se va). Pasan los N mejores por sus luces acumuladas (empate: quien
   llego primero); la inscripcion suma para la ronda 1. En la semifinal y la final la tabla se OCULTA: nadie ve luces
   ni puestos de nadie, solo quienes siguen en carrera, hasta que termina y se revelan los ganadores. Cada uno si ve
   sus propias luces. Un invitado vale 50 cuando confirma el codigo. Escuchar da 5 luces cada 10 min (CG, 05-12; antes 1), hasta 5 horas al dia (150 luces).
   Tope de amigos (CG, 05-12): 5 hasta la ronda 1 y 3 por cada ronda final; los numeros viven en config. */

// ─── Logica pura (se prueba con node --test, sin base) ───────────────────────

export const PUNTOS = { invitado: 50, mezcla: 15, banda: 15, letra: 10, navidena: 10, calificar: 10, reporte: 20 };
export const MISIONES = ["mezcla", "banda", "letra", "navidena", "calificar"];
export const MIN_POR_PUNTO = 10; // minutos de cada bloque de escucha
export const LUCES_POR_BLOQUE = 5; // CG, 05-12: antes 1
export const TOPE_MINUTOS_DIA = 300; // 5 horas al dia: hasta 150 luces
export const ACTIVO_MINUTOS = 30;
export const ACTIVO_DIAS = 2;
export const MAX_PRIMERA_RONDA = 8;
export const ORDEN = ["ronda1", "semifinal", "final"];
/** Las etapas con la tabla oculta (CG, 03-12): la emocion hasta el final. */
export const OCULTAS = ["semifinal", "final"];
const ALFABETO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"; // sin 0/O, 1/I/L: se dictan sin confusion

/** El dia en Colombia (UTC-5, sin horario de verano) de un instante. */
export function diaEnColombia(ms) {
  return new Date(ms - 5 * 3600000).toISOString().slice(0, 10);
}

/** La etapa en curso, o null antes de empezar o despues de terminar. Las etapas vienen ordenadas. */
export function etapaEn(etapas, ms) {
  return etapas.find((e) => ms >= Date.parse(e.desde) && ms < Date.parse(e.hasta)) || null;
}

/** Para los puntos, la inscripcion cuenta como ronda 1. */
export function etapaDePuntos(id) {
  return id === "inscripcion" ? "ronda1" : id;
}

/** Las etapas cuyas luces cuentan en una etapa: esa y las anteriores (las luces se acumulan, CG 03-12). */
export function etapasHasta(etapa) {
  const i = ORDEN.indexOf(etapa);
  return i < 0 ? [etapa] : ORDEN.slice(0, i + 1);
}

/** Si en esta etapa (su id de nav_etapas) la tabla va oculta. */
export function tablaOculta(id) {
  return OCULTAS.includes(id);
}

/**
 * Con la tabla oculta, quienes siguen en carrera en un orden que no dice nada de sus luces: por la inicial que ve el
 * publico y, entre iguales, por su id (al azar, pero fijo).
 */
export function ordenOculto(filas) {
  return [...filas].sort((a, b) => censurar(a.apodo).localeCompare(censurar(b.apodo), "es") || String(a.id).localeCompare(String(b.id)));
}

/** La etapa a la que pertenece un dia (AAAA-MM-DD en Colombia), para repartir la escucha. */
export function etapaDelDia(etapas, dia) {
  const ms = Date.parse(dia + "T12:00:00-05:00");
  const e = etapaEn(etapas, ms);
  return e ? etapaDePuntos(e.id) : null;
}

/** Puntos que dan los minutos nuevos de un dia, sabiendo los que ya estaban. Con tope diario. */
export function puntosDeEscucha(antes, ahora) {
  const bloques = (m) => Math.floor(Math.min(Math.max(m, 0), TOPE_MINUTOS_DIA) / MIN_POR_PUNTO);
  return Math.max(0, bloques(ahora) - bloques(antes)) * LUCES_POR_BLOQUE;
}

/** Un invitado cuenta cuando escucho de verdad: 30 minutos repartidos en al menos 2 dias. */
/** Regla vieja (hasta el 30-11): 30 min en 2 dias. Ahora la luz se prende al confirmar el codigo; esto queda para lo ya confirmado. */
export function invitacionActiva(minutos, dias) {
  return minutos >= ACTIVO_MINUTOS && new Set(dias.filter(Boolean)).size >= ACTIVO_DIAS;
}

/** Cuantos pasan de una etapa: el numero fijo, o la mitad de arriba con tope de 8 si no lo hay. */
export function cuantosPasan(pasan, participantes) {
  if (Number.isInteger(pasan)) return Math.min(pasan, participantes);
  return Math.min(MAX_PRIMERA_RONDA, Math.ceil(participantes / 2));
}

/**
 * La tabla de una etapa: [{id, apodo, puntos, ultimo}] ordenada. Mas puntos primero; con el mismo puntaje, quien
 * llego primero a el (su ultimo punto es mas viejo).
 */
export function ordenar(filas) {
  return [...filas].sort((a, b) => b.puntos - a.puntos || String(a.ultimo).localeCompare(String(b.ultimo)) || String(a.id).localeCompare(String(b.id)));
}

/** Los que pasan de una etapa ya terminada. */
export function clasificados(filas, pasan) {
  const t = ordenar(filas);
  return t.slice(0, cuantosPasan(pasan, t.length)).map((f) => f.id);
}

/** Un codigo de 6 letras y numeros que no se confunden. */
export function generarCodigo(azar = () => crypto.getRandomValues(new Uint8Array(1))[0]) {
  let c = "";
  for (let i = 0; i < 6; i++) c += ALFABETO[azar() % ALFABETO.length];
  return c;
}

/**
 * Lo que el publico ve de un participante (CG, 30-11): solo la inicial; el resto censurado y siempre del mismo largo,
 * para que no se adivine por cuantas letras tiene. Nombres y apodos completos solo los ve CG en la Sala.
 */
export function censurar(apodo) {
  const inicial = typeof apodo === "string" ? [...apodo.trim()][0] : undefined;
  return (inicial ? inicial.toLocaleUpperCase("es-CO") : "?") + "•••••";
}

/** Un apodo publico: 2 a 20 caracteres, letras, numeros, espacio, punto, guion o guion bajo. */
export function apodoValido(a) {
  return typeof a === "string" && /^[\p{L}\p{N} ._-]{2,20}$/u.test(a.trim());
}

/** Minutos por dia que manda el telefono: solo dias validos y entre 0 y 1440. */
export function diasValidos(dias) {
  if (!dias || typeof dias !== "object") return [];
  return Object.entries(dias)
    .filter(([d, m]) => /^\d{4}-\d{2}-\d{2}$/.test(d) && Number.isInteger(m) && m >= 0 && m <= 1440)
    .slice(0, 7);
}
