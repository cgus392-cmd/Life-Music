import { useState, type RefObject } from "react";
import type { Resumen, Sala, Toma } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { fechaCorta, fechaDe, fechaLarga, haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Linea } from "../resumen/Graficos";
import { CabeceraVista, Estado, Etiqueta } from "../comun";
import { Borradores } from "./Borradores";

// Versiones y descargas (bloque 3): la toma que está en prueba con el equipo, la curva de descargas que anota el
// Cron cada hora (tabla serie) y todas las versiones de GitHub, estables y de prueba.

const ver = (tag: string) => tag.replace(/^v/, "");

export function Versiones({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const resumen = useDatos<Resumen>("/resumen");
  const sala = useDatos<Sala>("/sala", 2 * 60_000);
  const r = resumen.datos;
  const d = r?.descargas ?? null;

  return (
    <div className="vista">
      <CabeceraVista titulo="Versiones y descargas" refTitulo={titulo} sub={d ? `${cifra(d.total)} descargas en GitHub` : undefined} />
      <div className="rejilla-versiones">
        <CajaToma lectura={sala} />
        <section className="caja tarjeta" aria-labelledby="t-curva">
          <div className="tarjeta-cab">
            <h2 id="t-curva">Descargas acumuladas</h2>
          </div>
          {!r ? (
            <Estado error={resumen.error} recargar={resumen.recargar} que="las descargas" />
          ) : r.serie.descargas.length < 2 ? (
            <p className="caja-vacia t3">
              La curva empieza a llenarse: el servidor anota una lectura cada hora y aquí sale un punto por día. Con dos días ya se
              dibuja.
            </p>
          ) : (
            <div className="panel">
              <Linea
                nombre="Descargas acumuladas por día"
                unidad="descargas"
                puntos={r.serie.descargas.map((p) => ({ clave: p.fecha, etiqueta: fechaCorta(p.fecha), valor: p.valor }))}
              />
            </div>
          )}
        </section>
      </div>

      <Borradores alPublicar={() => void resumen.recargar()} />

      <section className="caja tarjeta" aria-labelledby="t-versiones">
        <div className="tarjeta-cab">
          <h2 id="t-versiones">Todas las versiones</h2>
          {d && <span className="t3">{d.versiones.length} en GitHub</span>}
        </div>
        {r?.descargas?.vieja && (
          <p className="aviso-dato">GitHub no respondió: son las cifras de {haceCuanto(r.descargas.vieja, r.hora)}.</p>
        )}
        {!r ? (
          <Estado error={resumen.error} recargar={resumen.recargar} que="las versiones" />
        ) : !d ? (
          <p className="caja-vacia t3">GitHub no respondió. Se vuelve a intentar en unos minutos.</p>
        ) : (
          <div className="tabla-marco sin-borde">
            <table className="tabla">
              <caption className="solo-lector">Versiones publicadas en GitHub, de la más nueva a la más vieja</caption>
              <thead>
                <tr>
                  <th scope="col">Versión</th>
                  <th scope="col" className="col-ancha">
                    Nombre
                  </th>
                  <th scope="col">Tipo</th>
                  <th scope="col">Publicada</th>
                  <th scope="col" className="num">
                    Descargas
                  </th>
                </tr>
              </thead>
              <tbody>
                {d.versiones.map((v) => (
                  <tr key={v.tag}>
                    <th scope="row" className="mono">
                      {ver(v.tag)}
                    </th>
                    <td className="t2 col-ancha recorta">{v.nombre && v.nombre !== v.tag ? v.nombre : "—"}</td>
                    <td>{v.prueba ? <Etiqueta tono="aviso">Prueba</Etiqueta> : <Etiqueta tono="ok">Estable</Etiqueta>}</td>
                    <td className="t2">{fechaLarga(fechaDe(Date.parse(v.fecha)))}</td>
                    <td className="num cifra-tabla">{cifra(v.descargas)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

function CajaToma({ lectura }: { lectura: { datos: Sala | null; error: string | null; recargar: () => void } }) {
  const [verGente, setVerGente] = useState(false);
  const s = lectura.datos;
  return (
    <section className="caja tarjeta" aria-labelledby="t-toma">
      <div className="tarjeta-cab">
        <h2 id="t-toma">En prueba con el equipo</h2>
        {s?.toma && <EstadoToma t={s.toma} />}
      </div>
      {!s ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="la toma" />
      ) : !s.toma ? (
        <div className="caja-vacia">
          <p>No hay ninguna toma en prueba.</p>
          {s.ultimaPublicada && (
            <p className="t3">
              La última publicada fue la toma {s.ultimaPublicada.numero}
              {s.ultimaPublicada.version ? ` (${s.ultimaPublicada.version})` : ""}
              {s.ultimaPublicada.publicadaEn ? `, ${haceCuanto(s.ultimaPublicada.publicadaEn)}` : ""}.
            </p>
          )}
        </div>
      ) : (
        <div className="toma">
          <div className="cifras">
            <div>
              <span className="t3">Toma {s.toma.numero}</span>
              <b className="mono">{s.toma.version ?? "—"}</b>
            </div>
            <div>
              <span className="t3">Puntos de prueba</span>
              <b>{cifra(s.toma.total ?? 0)}</b>
            </div>
            <div>
              <span className="t3">Con falla</span>
              <b>{cifra(s.toma.conFalla ?? 0)}</b>
            </div>
            <div>
              <span className="t3">Sin probar</span>
              <b>{cifra(s.toma.sinProbar ?? 0)}</b>
            </div>
          </div>
          <p className="t3">
            Armada {haceCuanto(s.toma.creadaEn)}
            {s.toma.apk ? ` · ${s.toma.apk}` : ""}
          </p>
          {s.toma.trae && s.toma.trae.length > 0 && (
            <p className="t2">
              Trae: {s.toma.trae.map((i) => i.titulo).join(", ")}.
            </p>
          )}
          {s.toma.supervisores && s.toma.supervisores.length > 0 && (
            <>
              <button type="button" className="enlace pequeno" aria-expanded={verGente} onClick={() => setVerGente((v) => !v)}>
                {verGente ? "Ocultar quién prueba" : `Ver quién prueba (${s.toma.supervisores.length})`}
              </button>
              {verGente && (
                <ul className="filas">
                  {s.toma.supervisores.map((p) => (
                    <li key={p.nombre}>
                      <div className="fila-texto">
                        <b>{p.nombre}</b>
                        <span className="t3">
                          {p.funciona} funcionan · {p.falla} con falla · {p.faltan} le faltan
                        </span>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </>
          )}
        </div>
      )}
    </section>
  );
}

function EstadoToma({ t }: { t: Toma }) {
  if (t.lista) return <Etiqueta tono="ok">Lista para publicar</Etiqueta>;
  if (t.conFalla) return <Etiqueta tono="error">{t.conFalla === 1 ? "1 falla" : `${t.conFalla} fallas`}</Etiqueta>;
  return <Etiqueta tono="info">En prueba</Etiqueta>;
}
