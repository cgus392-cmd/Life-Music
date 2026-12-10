import { useEffect, useRef, type ReactNode } from "react";
import { Logo } from "../../marca/Logo";

// La puerta partida (propuesta C · La temporada, aprobada por CG el 09-12; Brand/maquetas/2026-12-09-bienvenida).
// - Escritorio: a la izquierda, la mitad gris que da la bienvenida; a la derecha, el formulario de borde a borde.
// - Teléfono: la mitad gris se vuelve una franja arriba.
// El calendario de la temporada sale solo en el acta (pedido de CG); en las demás, el logo que se dibuja al entrar.

const TRAZO =
  "M28 31 Q28 22 21 18 Q13 14 12 8 V80 Q12 92 24 92 Q36 92 36 80 V58 Q36 42 49 42 Q62 42 62 58 V90 V58 Q62 42 75 42 Q88 42 88 58 V90";

// Cada pantalla dice en la pestaña del navegador dónde está la persona (WCAG 2.4.2).
export function useTituloPagina(titulo: string) {
  useEffect(() => {
    document.title = titulo.includes("Sala de control") ? `${titulo} · Life Music` : `${titulo} · Sala de control`;
  }, [titulo]);
}

/** La nota del logo, grande, que se dibuja al entrar: el trazo en 900 ms y la cabeza coral cae al final
 *  (puerta-c-claro.mp4; Video/padrinos-remotion/src/PuertaC.tsx). Es adorno: el nombre ya lo dice el logo de arriba. */
export function LogoTrazo({ alto }: { alto: number }) {
  return (
    <svg className="logo-trazo" viewBox="-14 0 116 100" height={alto} width={alto * 1.16} aria-hidden="true" focusable="false">
      <path className="logo-trazo-linea" d={TRAZO} pathLength={1} />
      <g className="logo-trazo-cabeza">
        <ellipse cx={2.5} cy={85} rx={11.5} ry={8.5} transform="rotate(-22 2.5 85)" />
      </g>
    </svg>
  );
}

/** Pase → (Tus datos | Acta del cargo) → Sala. */
export function Pasos({ actual, medio }: { actual: 0 | 1; medio: "Tus datos" | "Acta del cargo" }) {
  return (
    <ol className="pasos" aria-label="Pasos para entrar">
      {["Pase", medio, "Sala"].map((p, i) => (
        <li key={p} aria-current={i === actual ? "step" : undefined}>
          {p}
        </li>
      ))}
    </ol>
  );
}

/** El saludo espera a que la nota termine de dibujarse solo la primera vez. Si después cambia (aparece el nombre
 *  del pase), el texto nuevo sube enseguida: la persona está esperando la respuesta. */
function useEspera(titular: string): string {
  const primero = useRef(titular);
  return titular === primero.current ? " al-dibujar" : "";
}

/** Lo de la mitad gris en el pase y en tus datos: la nota que se dibuja, un saludo grande y una línea. */
export function MarcaSaludo({ titular, texto, chico = false, children }: { titular: string; texto: string; chico?: boolean; children?: ReactNode }) {
  const espera = useEspera(titular);
  return (
    <div className={`marca-saludo${chico ? " chico" : ""}${espera}`}>
      <LogoTrazo alto={chico ? 120 : 210} />
      {/* key: si cambia el saludo (aparece el nombre del pase), el texto nuevo vuelve a subir. */}
      <p className="marca-titular" key={titular}>
        {titular}
      </p>
      <p className="marca-texto t2" key={texto}>
        {texto}
      </p>
      {children && <div className="marca-extra">{children}</div>}
    </div>
  );
}

/** La franja del teléfono en el pase y en tus datos. */
export function FranjaSaludo({ titular }: { titular: string }) {
  const espera = useEspera(titular);
  return (
    <div className={`franja-saludo${espera}`}>
      <LogoTrazo alto={54} />
      <div>
        <p className="franja-titular" key={titular}>
          {titular}
        </p>
        <p className="t3">Life Music · CG LABS</p>
      </div>
    </div>
  );
}

export function Partida({
  titulo,
  tituloPagina,
  marca,
  franja,
  ancha = false,
  children,
}: {
  titulo: string;
  /** El de la pestaña del navegador, si no es el mismo del h1. */
  tituloPagina?: string;
  marca: ReactNode;
  franja: ReactNode;
  /** El acta necesita más ancho que un formulario corto. */
  ancha?: boolean;
  children: ReactNode;
}) {
  useTituloPagina(tituloPagina ?? titulo);
  return (
    <div className="partida">
      <aside className="partida-marca" aria-label="Life Music">
        <Logo alto={22} />
        <div className="partida-marca-centro">{marca}</div>
        <div className="partida-franja">{franja}</div>
        {/* Dos imágenes y no <picture>: el tema lo decide la Sala (tokens.css), no solo el aparato. */}
        <div className="partida-pie">
          <img className="solo-claro" src="/equipo/img/cglabs-negro.webp" alt="CG LABS" width={72} />
          <img className="solo-oscuro" src="/equipo/img/cglabs-blanco.webp" alt="CG LABS" width={72} />
        </div>
      </aside>
      <main className={ancha ? "partida-form ancha" : "partida-form"} aria-labelledby="titulo-fuera">
        <div className="partida-dentro">{children}</div>
      </main>
    </div>
  );
}

/** El h1 de la mitad del formulario (va dentro de `Partida`, después de los pasos). */
export function TituloPuerta({ children }: { children: ReactNode }) {
  return <h1 id="titulo-fuera">{children}</h1>;
}
