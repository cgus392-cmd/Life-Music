import { useSyncExternalStore } from "react";

// Apariencia de la Sala (09-12, pedido de CG): el tema (como el aparato, claro u oscuro) y las animaciones. Se guarda
// en el aparato (localStorage), no en el servidor: es el gusto de quien mira, no un dato de la persona.
// public/apariencia.js la pone ANTES de pintar, para que no parpadee; aquí se cambia desde el menú de la cuenta.
// Los colores ya respondían a data-tema (tokens.css); las animaciones se apagan con data-movimiento (movimiento.css).

export type Tema = "auto" | "claro" | "oscuro";
export interface Apariencia {
  tema: Tema;
  /** null: como diga el aparato («reducir movimiento»). */
  animaciones: boolean | null;
}

const CLAVE = "sala:apariencia";
const AVISO = "sala:apariencia";
// Los mismos de las <meta name="theme-color"> de index.html: la barra del navegador del teléfono sigue al tema.
const BARRA: Record<"claro" | "oscuro", string> = { claro: "#F5F5F3", oscuro: "#0E0E0E" };

function leer(): Apariencia {
  try {
    const a = JSON.parse(localStorage.getItem(CLAVE) ?? "{}") as Partial<Apariencia>;
    return {
      tema: a.tema === "claro" || a.tema === "oscuro" ? a.tema : "auto",
      animaciones: typeof a.animaciones === "boolean" ? a.animaciones : null,
    };
  } catch {
    return { tema: "auto", animaciones: null };
  }
}

let actual = leer();

function aplicar(a: Apariencia) {
  const raiz = document.documentElement;
  if (a.tema === "auto") delete raiz.dataset.tema;
  else raiz.dataset.tema = a.tema;
  if (a.animaciones === null) delete raiz.dataset.movimiento;
  else raiz.dataset.movimiento = a.animaciones ? "completo" : "reducido";
  for (const m of document.querySelectorAll<HTMLMetaElement>('meta[name="theme-color"]')) {
    m.content = a.tema === "auto" ? (m.media.includes("dark") ? BARRA.oscuro : BARRA.claro) : BARRA[a.tema];
  }
}

const aparatoReduce = () => window.matchMedia("(prefers-reduced-motion: reduce)").matches;
/** Si hoy se ven las animaciones: lo que eligió la persona o, si no eligió, lo que diga el aparato. */
export const conAnimaciones = (a: Apariencia) => a.animaciones ?? !aparatoReduce();

export function cambiarApariencia(cambio: Partial<Apariencia>) {
  const nueva = { ...actual, ...cambio };
  actual = nueva;
  try {
    localStorage.setItem(CLAVE, JSON.stringify(nueva));
  } catch {
    // Sin almacenamiento (modo privado estricto): se aplica igual, solo que no se recuerda.
  }
  // El cambio de tema se funde suave (View Transitions) si hay animaciones y el navegador lo sabe hacer.
  const doc = document as Document & { startViewTransition?: (hacer: () => void) => unknown };
  if (cambio.tema !== undefined && conAnimaciones(nueva) && doc.startViewTransition) doc.startViewTransition(() => aplicar(nueva));
  else aplicar(nueva);
  window.dispatchEvent(new Event(AVISO));
}

function suscribir(cambio: () => void) {
  // Si cambia en otra pestaña de la Sala, esta también se pone al día.
  const otraPestana = (e: StorageEvent) => {
    if (e.key !== CLAVE) return;
    actual = leer();
    aplicar(actual);
    cambio();
  };
  const media = window.matchMedia("(prefers-reduced-motion: reduce)");
  window.addEventListener(AVISO, cambio);
  window.addEventListener("storage", otraPestana);
  media.addEventListener("change", cambio);
  return () => {
    window.removeEventListener(AVISO, cambio);
    window.removeEventListener("storage", otraPestana);
    media.removeEventListener("change", cambio);
  };
}

export const useApariencia = () => useSyncExternalStore(suscribir, () => actual);
