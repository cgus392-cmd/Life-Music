import type { ReactNode } from "react";
import type { NotaEquipo } from "../../datos/api";
import { diaYHora } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Etiqueta } from "../comun";

// Notas de CG (bloque 9): lo que CG fija para todo el equipo. En la Sala vieja salían en la cabina como «Notas de
// producción»; aquí van arriba en la hoja de pruebas, que es donde la persona entra. Si no hay ninguna, no se muestra.

export function NotasDeCG() {
  const lectura = useDatos<{ notas: NotaEquipo[] }>("/notas", 10 * 60_000);
  const notas = lectura.datos?.notas ?? [];
  if (notas.length === 0) return null;
  return (
    <section className="caja" aria-labelledby="t-notas-cg">
      <div className="tarjeta-cab">
        <h2 id="t-notas-cg">Notas de CG</h2>
      </div>
      <div className="sep" />
      <ListaNotas notas={notas} />
    </section>
  );
}

export function ListaNotas({ notas, accion }: { notas: NotaEquipo[]; accion?: (n: NotaEquipo) => ReactNode }) {
  return (
    <ol className="lista-sugerencias lista-notas">
      {notas.map((n) => (
        <li key={n.id}>
          <b>{n.titulo}</b>
          {n.texto && <p>{n.texto}</p>}
          <span className="t3 nota-pie">
            {n.fijada ? <Etiqueta tono="info">Fijada</Etiqueta> : null}
            {diaYHora(n.creada_en)}
            {accion?.(n)}
          </span>
        </li>
      ))}
    </ol>
  );
}
