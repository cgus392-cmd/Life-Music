import { useEffect, type ReactNode } from "react";
import { Logo } from "../marca/Logo";

// Las pantallas de antes de entrar (cargando, sin red, cerrada, la puerta). Una hoja sola, centrada,
// con el logo arriba y el lockup de CG LABS abajo. El bloque 1 llena la puerta con el pase y el acta.

// Cada pantalla dice en la pestaña del navegador dónde está la persona (WCAG 2.4.2).
export function useTituloPagina(titulo: string) {
  useEffect(() => {
    document.title = titulo.includes("Sala de control") ? `${titulo} · Life Music` : `${titulo} · Sala de control`;
  }, [titulo]);
}

export function HojaFuera({ titulo, children }: { titulo: string; children: ReactNode }) {
  useTituloPagina(titulo);
  return (
    <div className="fuera">
      <main className="fuera-hoja" aria-labelledby="titulo-fuera">
        <Logo alto={24} />
        <h1 id="titulo-fuera">{titulo}</h1>
        {children}
      </main>
      <footer className="fuera-pie">
        {/* Dos imágenes y no <picture>: el tema lo decide la Sala (tokens.css), no solo el aparato. */}
        <img className="solo-claro" src="/equipo/img/cglabs-negro.webp" alt="CG LABS" width={96} />
        <img className="solo-oscuro" src="/equipo/img/cglabs-blanco.webp" alt="CG LABS" width={96} />
      </footer>
    </div>
  );
}

export function Cargando() {
  return (
    <div className="fuera" aria-busy="true">
      <p className="fuera-cargando t3" role="status">
        Abriendo la Sala…
      </p>
    </div>
  );
}

export function SinRed({ reintentar }: { reintentar: () => void }) {
  return (
    <HojaFuera titulo="La Sala no responde">
      <p className="t2">No pudimos hablar con el servidor. Revisa tu conexión y vuelve a intentarlo.</p>
      <button type="button" className="btn prim" onClick={reintentar}>
        Intentar de nuevo
      </button>
    </HojaFuera>
  );
}

export function Cerrada() {
  return (
    <HojaFuera titulo="La Sala está cerrada por ahora">
      <p className="t2">CG cerró la Sala mientras hace un ajuste. Cuando la abra de nuevo, entras con tu misma sesión.</p>
    </HojaFuera>
  );
}
