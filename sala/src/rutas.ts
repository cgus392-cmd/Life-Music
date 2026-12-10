import { useSyncExternalStore } from "react";
import type { Rol } from "./datos/api";
import type { IconoId } from "./marca/Icono";

// Mapa de la Sala (propuesta A · Consola). El orden de la barra lateral es el de esta lista.
// «para» dice qué roles ven cada sección: es solo para no mostrar lo que no les toca, porque
// quien de verdad decide es el servidor (cada endpoint revisa rol, jornada y persona).
// «bloque» es el bloque de la ficha técnica (docs/sala/plataforma-ficha-tecnica.md) en que llega.

export type GrupoId = "inicio" | "trabajo" | "produccion" | "comunidad" | "equipo" | "datos" | "sistema";

export interface Seccion {
  id: string;
  ruta: string; // relativa a /equipo/
  titulo: string;
  pestana?: string; // nombre corto en la barra de abajo del teléfono (una palabra)
  grupo: GrupoId;
  icono: IconoId;
  bloque: number;
  para: Rol[];
}

export const BASE = "/equipo/";

export const GRUPOS: Record<GrupoId, string> = {
  inicio: "",
  trabajo: "Mi trabajo",
  produccion: "Producción",
  comunidad: "Comunidad",
  equipo: "Equipo",
  datos: "Datos y legal",
  sistema: "Sistema",
};

const D: Rol[] = ["duenio"];
const EQUIPO: Rol[] = ["supervisor", "operaciones"];

export const SECCIONES: Seccion[] = [
  { id: "resumen", ruta: "", titulo: "Resumen", grupo: "inicio", icono: "resumen", bloque: 2, para: D },
  { id: "hoja", ruta: "hoja", titulo: "Mi hoja de pruebas", pestana: "Pruebas", grupo: "trabajo", icono: "frentes", bloque: 7, para: EQUIPO },
  { id: "incidencias", ruta: "incidencias", titulo: "Mis incidencias", pestana: "Incidencias", grupo: "trabajo", icono: "bandeja", bloque: 7, para: EQUIPO },
  { id: "mi-pago", ruta: "mi-pago", titulo: "Mi pago de apoyo", pestana: "Pago", grupo: "trabajo", icono: "pagos", bloque: 7, para: EQUIPO },
  { id: "historial", ruta: "historial", titulo: "Mi historial", pestana: "Historial", grupo: "trabajo", icono: "bitacora", bloque: 7, para: EQUIPO },
  { id: "tus-datos", ruta: "tus-datos", titulo: "Tus datos", pestana: "Datos", grupo: "trabajo", icono: "datos", bloque: 7, para: EQUIPO },
  { id: "frentes", ruta: "frentes", titulo: "Frentes", grupo: "produccion", icono: "frentes", bloque: 3, para: D },
  { id: "ideas", ruta: "ideas", titulo: "Ideas", grupo: "produccion", icono: "ideas", bloque: 3, para: D },
  { id: "versiones", ruta: "versiones", titulo: "Versiones y descargas", grupo: "produccion", icono: "versiones", bloque: 3, para: D },
  { id: "aguinaldo", ruta: "aguinaldo", titulo: "Aguinaldo", grupo: "comunidad", icono: "aguinaldo", bloque: 4, para: ["duenio", "operaciones"] },
  { id: "resenas", ruta: "resenas", titulo: "Reseñas y sugerencias", grupo: "comunidad", icono: "resenas", bloque: 4, para: D },
  { id: "personas-app", ruta: "personas-app", titulo: "Personas en la app", grupo: "comunidad", icono: "senal", bloque: 8, para: D },
  { id: "avisos", ruta: "avisos", titulo: "Avisos de la app", grupo: "comunidad", icono: "avisos", bloque: 8, para: D },
  { id: "luz-verde", ruta: "luz-verde", titulo: "Esperan tu luz verde", grupo: "equipo", icono: "aprobar", bloque: 5, para: D },
  { id: "personas", ruta: "personas", titulo: "Personas", grupo: "equipo", icono: "personas", bloque: 5, para: D },
  { id: "pases", ruta: "pases", titulo: "Pases y actas", grupo: "equipo", icono: "pases", bloque: 5, para: D },
  { id: "pagos", ruta: "pagos", titulo: "Pagos de apoyo", grupo: "equipo", icono: "pagos", bloque: 5, para: D },
  // Bloque 9: venía de la cabina de la Sala vieja. Las cierran CG y Operaciones (permiso «cerrar-incidencia»).
  { id: "incidencias-equipo", ruta: "incidencias-equipo", titulo: "Incidencias del equipo", grupo: "equipo", icono: "bandeja", bloque: 9, para: ["duenio", "operaciones"] },
  { id: "datos", ruta: "datos", titulo: "Solicitudes y política", grupo: "datos", icono: "datos", bloque: 6, para: D },
  { id: "fallas", ruta: "fallas", titulo: "Fallas de la app", grupo: "sistema", icono: "fallas", bloque: 8, para: D },
  { id: "monitoreo", ruta: "monitoreo", titulo: "Monitoreo", grupo: "sistema", icono: "monitoreo", bloque: 6, para: ["duenio", "operaciones"] },
  { id: "conexiones", ruta: "conexiones", titulo: "Conexiones", grupo: "sistema", icono: "conexiones", bloque: 6, para: D },
  { id: "bitacora", ruta: "bitacora", titulo: "Bitácora", grupo: "sistema", icono: "bitacora", bloque: 6, para: D },
];

export const seccionesPara = (rol: Rol): Seccion[] => SECCIONES.filter((s) => s.para.includes(rol));

// En el teléfono: 5 pestañas abajo. Para el dueño, las de la maqueta («Más» junta Datos y legal con Sistema).
// Para el equipo, una por sección; si son más de 5, las 4 primeras y «Más» con el resto.
export interface Pestana {
  id: string;
  titulo: string;
  icono: IconoId;
  secciones: Seccion[];
}

export function pestanasPara(rol: Rol): Pestana[] {
  const mias = seccionesPara(rol);
  if (rol === "duenio") {
    const de = (...g: GrupoId[]) => mias.filter((s) => g.includes(s.grupo));
    return [
      { id: "resumen", titulo: "Resumen", icono: "resumen", secciones: de("inicio") },
      { id: "produccion", titulo: "Producción", icono: "frentes", secciones: de("produccion") },
      { id: "comunidad", titulo: "Comunidad", icono: "aguinaldo", secciones: de("comunidad") },
      { id: "equipo", titulo: "Equipo", icono: "personas", secciones: de("equipo") },
      { id: "mas", titulo: "Más", icono: "menu", secciones: de("datos", "sistema") },
    ];
  }
  const una = (s: Seccion): Pestana => ({ id: s.id, titulo: s.pestana ?? s.titulo, icono: s.icono, secciones: [s] });
  if (mias.length <= 5) return mias.map(una);
  return [...mias.slice(0, 4).map(una), { id: "mas", titulo: "Más", icono: "menu", secciones: mias.slice(4) }];
}

export const href = (s: Seccion): string => BASE + s.ruta;

// ── Navegación con el historial del navegador ─────────────────────────────────
// Sin librería: la Sala tiene pocas rutas y todas fijas. El «#pase=…» del enlace del pase no se toca.

const AVISO = "sala:navegar";

function suscribir(cambio: () => void): () => void {
  window.addEventListener("popstate", cambio);
  window.addEventListener(AVISO, cambio);
  return () => {
    window.removeEventListener("popstate", cambio);
    window.removeEventListener(AVISO, cambio);
  };
}

const rutaActual = (): string => {
  const p = window.location.pathname;
  return p.startsWith(BASE) ? p.slice(BASE.length).replace(/\/+$/, "") : "";
};

export function useRuta(): string {
  return useSyncExternalStore(suscribir, rutaActual, () => "");
}

export function navegar(destino: string): void {
  if (destino === window.location.pathname) return;
  window.history.pushState(null, "", destino);
  window.dispatchEvent(new Event(AVISO));
}

// Si la ruta no es de su rol (o no existe), cada quien cae en su primera sección.
export const seccionPorRuta = (ruta: string, rol: Rol): Seccion => {
  const mias = seccionesPara(rol);
  return mias.find((s) => s.ruta === ruta) ?? mias[0]!;
};
