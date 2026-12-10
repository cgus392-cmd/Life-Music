import type { RefObject } from "react";
import type { Monitoreo as DatosMonitoreo, Servicio } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Estado, Etiqueta } from "../comun";
import { RevisionSemana } from "./RevisionSemana";
import { LENTO_MS, estadoServicio } from "./servicios";

// Monitoreo (bloque 6): lo de afuera (los servicios que usa la app) y lo de adentro (las bases y el reloj de cada
// hora). Se mide desde Cloudflare cada minuto mientras la pantalla está abierta. Lo ven CG y Operaciones.

const HORA = 3_600_000;

export function Monitoreo({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const m = useDatos<DatosMonitoreo>("/monitoreo", 60_000);
  const d = m.datos;
  const todos = d ? [...d.servicios, ...(d.interno?.bases ?? [])] : [];
  const fallan = todos.filter((s) => estadoServicio(s)[1] === "error").length;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Monitoreo"
        refTitulo={titulo}
        sub={d ? (fallan === 0 ? "Todo responde" : fallan === 1 ? "1 servicio no responde" : `${fallan} servicios no responden`) : undefined}
        acciones={
          <button type="button" className="btn peq" onClick={() => void m.recargar()} disabled={m.actualizando}>
            {m.actualizando ? "Midiendo…" : "Medir otra vez"}
          </button>
        }
      />
      {!d ? (
        <Estado error={m.error} recargar={m.recargar} que="el monitoreo" />
      ) : (
        <div className="rejilla-datos" aria-busy={m.actualizando || undefined}>
          <TablaServicios id="t-afuera" titulo="Servicios de la app" sub="Lo que la app usa desde afuera." lista={d.servicios} />
          <div className="columna-equipo">
            {d.interno && <TablaServicios id="t-adentro" titulo="Bases de datos" sub="Por dentro de la Sala." lista={d.interno.bases} />}
            {d.interno && <Reloj en={d.interno.reloj} ahora={d.hora} />}
            <RevisionSemana />
          </div>
        </div>
      )}
      <p className="nota-vista t3" role="status">
        {d ? `Medido ${haceCuanto(d.hora)} desde Cloudflare, no desde tu conexión. ` : ""}
        Lento quiere decir más de {cifra(LENTO_MS)} ms. Se vuelve a medir cada minuto mientras esta pantalla esté abierta.
      </p>
    </div>
  );
}

function TablaServicios({ id, titulo, sub, lista }: { id: string; titulo: string; sub: string; lista: (Servicio & { falta?: boolean })[] }) {
  return (
    <section className="caja tarjeta" aria-labelledby={id}>
      <div className="tarjeta-cab apilada">
        <h2 id={id}>{titulo}</h2>
        <span className="t3 sub">{sub}</span>
      </div>
      <div className="tabla-marco sin-borde">
        <table className="tabla">
          <caption className="solo-lector">{titulo}: estado y tiempo de respuesta</caption>
          <thead>
            <tr>
              <th scope="col">Servicio</th>
              <th scope="col">Estado</th>
              <th scope="col" className="num">
                Respuesta
              </th>
            </tr>
          </thead>
          <tbody>
            {lista.map((s) => {
              const [texto, tono] = estadoServicio(s);
              return (
                <tr key={s.id}>
                  <th scope="row">
                    {s.nombre}
                    <span className="t3 fila-sub">{s.detalle}</span>
                  </th>
                  <td>
                    <Etiqueta tono={tono}>{texto}</Etiqueta>
                  </td>
                  <td className="num cifra-tabla">{s.ok && s.ms !== null ? `${cifra(s.ms)} ms` : "—"}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </section>
  );
}

/** El Cron del Worker anota la serie del Resumen cada hora (al minuto 7). Si pasan dos horas sin anotar, algo falla. */
function Reloj({ en, ahora }: { en: number | null; ahora: number }) {
  const [texto, tono, detalle] =
    en === null
      ? ["Todavía no anota", "aviso", "La serie empieza a anotar cuando se sube el servidor con su migración."]
      : ahora - en > 2 * HORA
        ? [`No anota desde ${haceCuanto(en, ahora)}`, "error", "Revisa el Cron Trigger del Worker en Cloudflare."]
        : [`Anotó ${haceCuanto(en, ahora)}`, "ok", "Las descargas y las luces del Resumen se anotan cada hora."];
  return (
    <section className="caja tarjeta" aria-labelledby="t-reloj">
      <div className="tarjeta-cab">
        <h2 id="t-reloj">Reloj de cada hora</h2>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo reloj-cuerpo">
        <Etiqueta tono={tono}>{texto}</Etiqueta>
        <p className="t3">{detalle}</p>
      </div>
    </section>
  );
}
