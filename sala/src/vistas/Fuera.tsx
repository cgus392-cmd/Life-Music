import type { ReactNode } from "react";
import { FranjaSaludo, MarcaSaludo, Partida, TituloPuerta, useTituloPagina } from "./puerta/Partida";

// Las pantallas de antes de entrar (sin red, cerrada, arranque). Desde el 09-12 usan la puerta partida de la
// bienvenida (propuesta C): la mitad gris con la nota que se dibuja y la hoja a la derecha.
export { useTituloPagina };

export function HojaFuera({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <Partida
      titulo={titulo}
      marca={<MarcaSaludo titular="Sala de control" texto="Aquí trabaja el equipo de Life Music." />}
      franja={<FranjaSaludo titular="Sala de control" />}
    >
      <TituloPuerta>{titulo}</TituloPuerta>
      {children}
    </Partida>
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
