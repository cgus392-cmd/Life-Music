import type { RefObject } from "react";
import type { Hoja } from "../../datos/api";
import { diaYHora } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Estado, Etiqueta } from "../comun";
import { ListaBitacora } from "../sistema/Bitacora";
import { nombreToma } from "./piezas";

// Mi historial (bloque 7): las tomas que la persona ya probó, con lo que marcó en cada una, y lo que ha hecho en la
// Sala (su parte de la bitácora: el servidor no le da la de nadie más).

export function Historial({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const hoja = useDatos<Hoja>("/hoja", 10 * 60_000);
  const tomas = hoja.datos?.historial ?? null;
  return (
    <div className="vista">
      <CabeceraVista titulo="Mi historial" refTitulo={titulo} sub="Lo que has probado y lo que has hecho en la Sala" />
      <section className="caja" aria-labelledby="t-tomas">
        <div className="tarjeta-cab">
          <h2 id="t-tomas">Tomas que probaste</h2>
          {tomas && tomas.length > 0 && <span className="t3">{tomas.length === 1 ? "1 toma cerrada" : `${tomas.length} tomas cerradas`}</span>}
        </div>
        {!tomas ? (
          <Estado error={hoja.error} recargar={hoja.recargar} que="tus tomas" />
        ) : tomas.length === 0 ? (
          <p className="caja-vacia t3">Todavía no se ha cerrado ninguna toma. Cuando CG cierre la que estás probando, queda aquí con lo que marcaste.</p>
        ) : (
          <div className="tabla-marco sin-borde">
            <table className="tabla">
              <caption className="solo-lector">Las tomas cerradas, de la más nueva a la más vieja, con lo que marcaste</caption>
              <thead>
                <tr>
                  <th scope="col">Toma</th>
                  <th scope="col">Lo que marcaste</th>
                  <th scope="col">Cómo terminó</th>
                </tr>
              </thead>
              <tbody>
                {tomas.map((t) => {
                  const hechos = t.funciona + t.falla + t.no_pude;
                  const partes = [
                    `${hechos} de ${t.total}`,
                    t.falla ? (t.falla === 1 ? "1 falla" : `${t.falla} fallas`) : "",
                    t.no_pude ? `${t.no_pude} no pude` : "",
                  ].filter(Boolean);
                  return (
                    <tr key={t.numero}>
                      <th scope="row">
                        <span>{nombreToma(t.numero)}</span>
                        <span className="fila-sub t3">
                          Life Music {t.version ?? ""} · salió {diaYHora(t.creada_en)}
                        </span>
                      </th>
                      <td className="t2">{partes.join(" · ")}</td>
                      <td>{t.publicada_en ? <Etiqueta tono="ok">Publicada</Etiqueta> : <Etiqueta>Cerrada sin publicar</Etiqueta>}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <h2 className="titulo-bloque" id="t-lo-que-hiciste">
        Lo que hiciste en la Sala
      </h2>
      <ListaBitacora nivelDia={3} vacio="Aquí queda, con su hora, lo que haces en la Sala: tus entradas, lo que marcas y lo que pides." />
    </div>
  );
}
