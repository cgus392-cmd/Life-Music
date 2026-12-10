import { useState } from "react";
import { api, type RevisionSemana as DatosRevision } from "../../datos/api";
import { diaYHora } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { Estado } from "../comun";

// Revisión de la semana (bloque 9): las cuatro tareas fijas que la cabina de la Sala vieja pedía cada semana. Se
// reinicia sola el lunes (la semana la cuenta el servidor en hora de Colombia). La marcan CG y Operaciones.

const TAREAS: [tarea: string, dia: string][] = [
  ["Revisar el monitoreo", "Lunes"],
  ["Leer las calificaciones nuevas", "Martes"],
  ["Ordenar los informes de los probadores", "Miércoles"],
  ["Responder los issues de GitHub", "Viernes"],
];

export function RevisionSemana() {
  const lectura = useDatos<DatosRevision>("/revision", 10 * 60_000);
  const [ocupado, setOcupado] = useState<number | null>(null);
  const [error, setError] = useState("");
  const d = lectura.datos;
  const hechos = new Map((d?.hechos ?? []).map((h) => [h.item, h]));

  // Sin «disabled» mientras guarda: desactivar la casilla enfocada tira el foco al body (lo vio el repaso del bloque 9).
  const marcar = async (item: number) => {
    if (ocupado !== null) return;
    setOcupado(item);
    setError("");
    try {
      await api.post(`/revision/${item}`);
      await lectura.recargar();
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(null);
    }
  };

  return (
    <section className="caja tarjeta" aria-labelledby="t-revision">
      <div className="tarjeta-cab">
        <h2 id="t-revision">Revisión de la semana</h2>
        {d && <span className="t3">{hechos.size} de 4 hechas</span>}
      </div>
      <div className="sep" />
      {!d ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="la revisión" />
      ) : (
        <fieldset className="tarjeta-cuerpo revision-lista" aria-busy={ocupado !== null || undefined}>
          <legend className="solo-lector">Tareas de la semana {d.semana.replace("-W", ", semana ")}</legend>
          {TAREAS.map(([tarea, dia], k) => {
            const h = hechos.get(k);
            return (
              <label key={k} className="casilla">
                <input type="checkbox" checked={ocupado === k ? !h : !!h} onChange={() => void marcar(k)} />
                <span>
                  {tarea}
                  <span className="fila-sub t3">{h ? `Hecha ${diaYHora(h.hecho_en)}${h.quien ? ` por ${h.quien}` : ""}` : `Toca el ${dia.toLowerCase()}`}</span>
                </span>
              </label>
            );
          })}
          {error && (
            <p className="error-form" role="alert">
              {error}
            </p>
          )}
        </fieldset>
      )}
    </section>
  );
}
