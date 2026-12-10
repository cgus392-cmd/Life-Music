import { useSyncExternalStore } from "react";
import { api, type EstadoRecorrido, type Rol } from "./api";
import { seccionesPara } from "../rutas";

// Recorrido guiado de la Sala (10-12, propuesta B · El foco, elegida por CG). Diseño: Brand/maquetas/2026-12-10-recorrido.
// - Recorrido de la Sala: una parada por cada sección de su cargo, más la cuenta y el buscador. Arranca con
//   «Muéstrame la Sala primero» en la bienvenida o con «Ver el recorrido otra vez» en la cuenta.
// - La primera vez en la hoja de pruebas: 3 globitos (la toma, un punto, marcar).
// Lo que ya vio se guarda en el servidor (POST /recorrido), no en el navegador (política, punto 9).
// Saltar cuenta como visto. Si cierra a la mitad, la próxima vez sigue donde iba, una sola vez. Si la Sala suma una
// sección, a quien ya vio el recorrido le sale solo esa parada.

export type Grupo = "sala" | "hoja";
export interface Parada {
  id: string;
  titulo: string;
  texto: string;
}

// Los textos del brief (§4) con los dos agregados de Diseño; los de Operaciones, en el mismo molde.
const SECCIONES: Record<string, string> = {
  hoja: "Tu trabajo de cada día: la versión en prueba y sus puntos. Abre cada punto, sigue los pasos y marca si funciona, si falla o si no pudiste.",
  incidencias: "Si algo falla, queda aquí. También puedes abrir una tú y dejar sugerencias para mejorar Life Music o la Sala.",
  "mi-pago": "Aquí llenas tus datos para recibir el pago y ves cuándo te lo programan. La Sala no mueve dinero: CG paga desde su banco.",
  historial: "Las versiones que ya probaste, con lo que marcaste en cada una.",
  "tus-datos": "Lo que la Sala guarda de ti, tus documentos y los pedidos de corregir o borrar algo.",
  aguinaldo: "El concurso de diciembre de la app: las luces de la comunidad contra la meta, las etapas y los participantes, sin datos personales.",
  "incidencias-equipo": "Lo que reporta todo el equipo, en un solo lugar. Aquí las revisas y las cierras cuando quedan resueltas.",
  monitoreo: "Si los servicios que usa la app y las bases de la Sala responden. Si algo se cae, se ve aquí primero.",
};
const CUENTA: Parada = {
  id: "cuenta",
  titulo: "Tu cuenta",
  texto: "El tema claro u oscuro, las animaciones, tus aparatos y salir. Aquí también está «Ver el recorrido otra vez».",
};
const BUSCADOR: Parada = { id: "buscador", titulo: "El buscador", texto: "¿No encuentras algo? Escribe y te lleva." };

export function paradasSala(rol: Rol): Parada[] {
  const secciones = seccionesPara(rol)
    .filter((s) => SECCIONES[s.id])
    .map((s) => ({ id: s.id, titulo: s.titulo, texto: SECCIONES[s.id]! }));
  return [...secciones, CUENTA, BUSCADOR];
}

export const PARADAS_HOJA: Parada[] = [
  { id: "hoja:toma", titulo: "La toma al aire", texto: "Esta es la versión que toca probar. Si no la tienes instalada, bájala aquí." },
  { id: "hoja:punto", titulo: "Un punto", texto: "Cada punto es una prueba. Ábrelo para ver los pasos y lo que debe pasar." },
  { id: "hoja:marcar", titulo: "Marcar", texto: "Marca Funciona, Falla o No pude. Si falla, escribe qué pasó: se abre una incidencia sola." },
];

/** A dónde lleva el cierre: lo mismo que «Empezar» en la bienvenida de su cargo. */
export const EMPEZAR: Record<"supervisor" | "operaciones", { ruta: string; texto: string }> = {
  supervisor: { ruta: "hoja", texto: "Ir a mi hoja de pruebas" },
  operaciones: { ruta: "incidencias-equipo", texto: "Ir a las incidencias del equipo" },
};

// ── Estado (fuera de React, como datos/llegada.ts) ─────────────────────────────

export interface Activo {
  grupo: Grupo;
  paradas: Parada[];
  i: number;
  /** El recorrido completo de la Sala termina en la tarjeta del cierre; el de la hoja y el de secciones nuevas, no. */
  conCierre: boolean;
  cierre: boolean;
  /** Si hay que avisar al servidor (la primera vez); al repetirlo desde la cuenta, no se guarda nada. */
  guardar: boolean;
}

let activo: Activo | null = null;
let estado: EstadoRecorrido | null = null; // lo último que dijo el servidor; null para CG o si aún no lo guarda
let deQuien: string | null = null;
const avisos = new Set<() => void>();
const avisar = () => avisos.forEach((f) => f());
const suscribir = (f: () => void) => {
  avisos.add(f);
  return () => avisos.delete(f);
};

/** Lo que trajo /yo. Se toma una vez por persona; después manda lo que responde POST /recorrido. */
export function fijarEstado(personaId: string, inicial: EstadoRecorrido | null | undefined) {
  if (deQuien === personaId) return;
  deQuien = personaId;
  estado = inicial ?? null;
  activo = null;
}
export const estadoRecorrido = () => estado;

function enviar(cuerpo: { vistas?: string[]; pausa?: string | null; fin?: "visto" | "saltado"; retomar?: boolean }) {
  if (!estado) return; // CG, o el servidor aún sin la tabla: no hay dónde guardar
  api
    .post<{ ok: true; recorrido: EstadoRecorrido | null }>("/recorrido", cuerpo)
    .then((r) => {
      if (r.recorrido) estado = r.recorrido;
    })
    .catch(() => {
      // Si no se pudo guardar, la próxima vez sale otra vez: mejor eso que cortar el recorrido.
    });
}

export function iniciarRecorrido(grupo: Grupo, paradas: Parada[], opciones: { desde?: number; conCierre?: boolean; retomando?: boolean } = {}) {
  if (!paradas.length) return;
  const vistas = new Set(estado?.vistas ?? []);
  const guardar = paradas.some((p) => !vistas.has(p.id));
  const i = Math.min(Math.max(opciones.desde ?? 0, 0), paradas.length - 1);
  activo = { grupo, paradas, i, conCierre: opciones.conCierre ?? false, cierre: false, guardar };
  if (opciones.retomando) {
    enviar({ retomar: true });
    if (estado) estado = { ...estado, pausa: null, retomado: true };
  } else if (guardar && activo.conCierre) enviar({ pausa: paradas[i]!.id });
  avisar();
}

export function irA(i: number) {
  if (!activo || i < 0 || i >= activo.paradas.length) return;
  activo = { ...activo, i, cierre: false };
  if (activo.guardar && activo.conCierre) enviar({ pausa: activo.paradas[i]!.id }); // solo el recorrido completo se retoma
  avisar();
}

/** Siguiente: en la última parada, el cierre (si lo tiene) o terminar. */
export function siguiente() {
  if (!activo) return;
  if (activo.i < activo.paradas.length - 1) return irA(activo.i + 1);
  if (activo.conCierre && !activo.cierre) {
    marcarVisto("visto");
    activo = { ...activo, cierre: true };
    avisar();
    return;
  }
  terminar("visto");
}

function marcarVisto(fin: "visto" | "saltado") {
  if (!activo || !activo.guardar) return;
  const ids = activo.paradas.map((p) => p.id);
  // Solo el recorrido completo deja su línea en la bitácora; la hoja y las paradas nuevas sueltas, no.
  enviar(activo.conCierre ? { vistas: ids, fin } : { vistas: ids });
  if (estado) estado = { ...estado, vistas: [...new Set([...estado.vistas, ...ids])], pausa: null };
  activo = { ...activo, guardar: false };
}

/** Saltar (o Esc) y terminar: lo visto queda guardado; saltar cuenta como visto. */
export function terminar(fin: "visto" | "saltado") {
  if (!activo) return;
  marcarVisto(fin);
  activo = null;
  avisar();
}

/** Cerrar sin dar nada por visto (la sección cambió por debajo). Si era el recorrido completo, queda su pausa. */
export function cancelarRecorrido() {
  if (!activo) return;
  activo = null;
  avisar();
}

export const useRecorrido = (): Activo | null => useSyncExternalStore(suscribir, () => activo);

/** La parada en curso, para que una sección prepare lo señalado (la hoja abre un punto para «Marcar»). */
export const useParadaActual = (): string | null =>
  useSyncExternalStore(suscribir, () => (activo && !activo.cierre ? activo.paradas[activo.i]!.id : null));

export const hayRecorrido = () => activo !== null;

// Retomar o mostrar paradas nuevas se revisa una sola vez por visita (al entrar), no cada vez que cambia algo.
const revisadas = new Set<string>();
export function primeraRevision(personaId: string): boolean {
  if (revisadas.has(personaId)) return false;
  revisadas.add(personaId);
  return true;
}
