// Fechas y horas siempre en la hora de Colombia, como el servidor.

const ZONA = "America/Bogota";

const hora = new Intl.DateTimeFormat("es-CO", { timeZone: ZONA, hour: "numeric", minute: "2-digit", hour12: true });
const diaSemana = new Intl.DateTimeFormat("es-CO", { timeZone: ZONA, weekday: "long" });
const diaMes = new Intl.DateTimeFormat("es-CO", { timeZone: ZONA, day: "numeric", month: "long" });
const fechaClave = new Intl.DateTimeFormat("en-CA", { timeZone: ZONA, year: "numeric", month: "2-digit", day: "2-digit" });

const diasEntre = (a: number, b: number) =>
  Math.round((Date.parse(fechaClave.format(b)) - Date.parse(fechaClave.format(a))) / 86400000);

// «mañana a las 8:00 a. m.», «el lunes a las 8:00 a. m.», «el 9 de diciembre a las 8:00 a. m.»
export function cuandoAbre(ms: number | null | undefined, ahora = Date.now()): string | null {
  if (!ms) return null;
  const d = diasEntre(ahora, ms);
  const a = `a las ${hora.format(ms)}`;
  if (d <= 0) return `hoy ${a}`;
  if (d === 1) return `mañana ${a}`;
  if (d < 7) return `el ${diaSemana.format(ms)} ${a}`;
  return `el ${diaMes.format(ms)} ${a}`;
}

// Cierra la frase con punto, salvo que ya termine en uno (las horas terminan en «a. m.» o «p. m.»).
export const conPunto = (texto: string) => (texto.endsWith(".") ? texto : `${texto}.`);

// «2026-12-09» → «9 de diciembre»
export const fechaLarga = (iso: string) => diaMes.format(Date.parse(`${iso}T12:00:00-05:00`));

// «ahora», «hace 12 min», «hoy a las 3:10 p. m.», «ayer a las…», «el 2 de diciembre»
export function haceCuanto(ms: number, ahora = Date.now()): string {
  const s = Math.round((ahora - ms) / 1000);
  if (s < 60) return "ahora";
  if (s < 3600) return `hace ${Math.round(s / 60)} min`;
  const d = diasEntre(ms, ahora);
  if (d === 0) return `hoy a las ${hora.format(ms)}`;
  if (d === 1) return `ayer a las ${hora.format(ms)}`;
  return `el ${diaMes.format(ms)}`;
}

const diaNumero = new Intl.DateTimeFormat("es-CO", { timeZone: ZONA, day: "numeric" });
const mesCorto = new Intl.DateTimeFormat("es-CO", { timeZone: ZONA, day: "numeric", month: "short" });

const mayuscula = (t: string) => t.charAt(0).toUpperCase() + t.slice(1);

// Cuántos días de calendario (en Colombia) faltan para ms: 0 = hoy, 1 = mañana.
export const diasHasta = (ms: number, ahora = Date.now()) => diasEntre(ahora, ms);

// «Viernes 4 de diciembre» (la fecha de la barra de arriba del Resumen)
export const hoyLargo = (ahora = Date.now()) => mayuscula(`${diaSemana.format(ahora)} ${diaMes.format(ahora)}`);

// «el domingo 6» si es esta semana; si no, «el 13 de diciembre»
export function elDia(ms: number, ahora = Date.now()): string {
  const d = diasEntre(ahora, ms);
  if (d === 0) return "hoy";
  if (d === 1) return "mañana";
  if (d > 1 && d < 7) return `el ${diaSemana.format(ms)} ${diaNumero.format(ms)}`;
  return `el ${diaMes.format(ms)}`;
}

// «2026-12-04» → «4 dic» (ejes y tablas de los gráficos)
export const fechaCorta = (iso: string) => mesCorto.format(Date.parse(`${iso}T12:00:00-05:00`)).replace(".", "");

// ms → «2026-12-03», el día en Colombia
export const fechaDe = (ms: number) => fechaClave.format(ms);

// ms → «3 dic · 4:12 p. m.» (tablas con fecha y hora exacta, como inscripciones e invitaciones)
export const diaYHora = (ms: number) => `${mesCorto.format(ms).replace(".", "")} · ${hora.format(ms)}`;

// ms → «viernes 4 de diciembre, 3:00 p. m.» (vencimiento de un pase, día de un pago)
const largaConHora = new Intl.DateTimeFormat("es-CO", { timeZone: ZONA, weekday: "long", day: "numeric", month: "long", hour: "numeric", minute: "2-digit", hour12: true });
export const diaLargoYHora = (ms: number) => largaConHora.format(ms);

// «AAAA-MM-DD» + «HH:MM» en Colombia → ms (Colombia no cambia de hora: siempre UTC−5)
export const msDeColombia = (dia: string, horaMin: string) => Date.parse(`${dia}T${horaMin || "00:00"}:00-05:00`);

// «AAAA-MM-DD» + n días (para proponer el final de una vigencia)
export function sumarDias(iso: string, n: number): string {
  const d = new Date(`${iso}T12:00:00Z`);
  d.setUTCDate(d.getUTCDate() + n);
  return d.toISOString().slice(0, 10);
}

// ms → «3:12 p. m.» (la hora sola, en la bitácora)
export const horaDe = (ms: number) => hora.format(ms);

// El título de cada día en la bitácora: «Hoy», «Ayer», «Lunes 7 de diciembre»
export function tituloDelDia(ms: number, ahora = Date.now()): string {
  const d = diasEntre(ms, ahora);
  if (d === 0) return "Hoy";
  if (d === 1) return "Ayer";
  return mayuscula(`${diaSemana.format(ms)} ${diaMes.format(ms)}`);
}
