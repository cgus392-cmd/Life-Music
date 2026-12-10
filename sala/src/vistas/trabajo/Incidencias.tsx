import { useState, type FormEvent, type RefObject } from "react";
import { api, type Hoja, type Sugerencia } from "../../datos/api";
import { diaYHora, haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { Icono } from "../../marca/Icono";
import { CabeceraVista, Estado, Etiqueta } from "../comun";
import { NuevaIncidencia } from "./NuevaIncidencia";
import { nombreToma } from "./piezas";

// Mis incidencias (bloque 7): las que abrió la persona y si ya se arreglaron. Las abre la hoja al marcar «Falla» o
// ella misma con «Nueva incidencia» (bloque 9, como en la cabina de la Sala vieja); las cierran CG u Operaciones.
// Al lado, las sugerencias: lo que la persona mejoraría de Life Music o de la Sala, y si CG ya lo leyó.

export function Incidencias({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const hoja = useDatos<Hoja>("/hoja", 5 * 60_000);
  const lista = hoja.datos?.incidencias ?? null;
  const abiertas = lista?.filter((i) => i.abierta).length ?? 0;
  const [nueva, setNueva] = useState(false);

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Mis incidencias"
        refTitulo={titulo}
        sub={lista ? (abiertas ? `${abiertas} ${abiertas === 1 ? "abierta" : "abiertas"}` : "Ninguna abierta") : undefined}
        acciones={
          <button type="button" className="btn prim" onClick={() => setNueva(true)}>
            <Icono id="mas" />
            Nueva incidencia
          </button>
        }
      />
      <div className="rejilla-datos">
        <section className="caja" aria-labelledby="t-incidencias">
          <div className="tarjeta-cab">
            <h2 id="t-incidencias">Las que abriste</h2>
          </div>
          {!lista ? (
            <Estado error={hoja.error} recargar={hoja.recargar} que="tus incidencias" />
          ) : lista.length === 0 ? (
            <p className="caja-vacia t3">
              No has abierto ninguna. Se abren solas cuando marcas «Falla» en un punto de tu hoja, o con «Nueva incidencia»
              si algo falla fuera de ella. Aquí ves cuándo la arreglan.
            </p>
          ) : (
            <div className="tabla-marco sin-borde">
              <table className="tabla">
                <caption className="solo-lector">Tus incidencias, las abiertas primero</caption>
                <thead>
                  <tr>
                    <th scope="col">Falla</th>
                    <th scope="col">Estado</th>
                    <th scope="col" className="cuando">
                      Cuándo
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {lista.map((i, k) => (
                    <tr key={`${i.creada_en}-${k}`}>
                      <th scope="row">
                        <span>{i.titulo.replace(/^Toma \d+ · /, "")}</span>
                        {i.punto !== null && i.toma !== null && (
                          <span className="fila-sub t3">
                            Punto {String(i.punto).padStart(2, "0")} de {nombreToma(i.toma)}
                          </span>
                        )}
                      </th>
                      <td>
                        {i.abierta ? <Etiqueta tono="aviso">En revisión</Etiqueta> : <Etiqueta tono="ok">Arreglada</Etiqueta>}
                        {!i.abierta && i.cerrada_en && <span className="fila-sub t3">{haceCuanto(i.cerrada_en)}</span>}
                      </td>
                      <td className="mono t3 cuando">{diaYHora(i.creada_en)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
        <Sugerencias />
      </div>
      <NuevaIncidencia abierto={nueva} cambiar={setNueva} alCrear={hoja.recargar} />
    </div>
  );
}

function Sugerencias() {
  const lectura = useDatos<{ lista: Sugerencia[] }>("/sugerencias", 10 * 60_000);
  const [texto, setTexto] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const [aviso, setAviso] = useState("");

  const enviar = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const limpio = texto.trim();
    if (limpio.length < 3) {
      setError("Escribe al menos 3 letras.");
      return;
    }
    setOcupado(true);
    setError("");
    setAviso("");
    try {
      await api.post("/sugerencias", { texto: limpio });
      setTexto("");
      setAviso("Enviada. CG la lee en su Sala.");
      await lectura.recargar();
    } catch (err) {
      setError(mensajeDe(err));
    } finally {
      setOcupado(false);
    }
  };

  const lista = lectura.datos?.lista ?? null;
  return (
    <section className="caja" aria-labelledby="t-sugerencias">
      <div className="tarjeta-cab">
        <h2 id="t-sugerencias">Sugerencias</h2>
      </div>
      <div className="sep" />
      <form className="formulario tarjeta-cuerpo" onSubmit={enviar} noValidate>
        <div className="campo-form">
          <label htmlFor="sug-texto">¿Qué mejorarías de Life Music o de la Sala?</label>
          <textarea
            id="sug-texto"
            className="control area"
            maxLength={1000}
            rows={4}
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
            aria-invalid={error ? true : undefined}
          />
        </div>
        {error && (
          <p className="error-form" role="alert">
            {error}
          </p>
        )}
        <div className="fila-botones">
          <button type="submit" className="btn prim" disabled={ocupado}>
            {ocupado ? "Enviando…" : "Enviar sugerencia"}
          </button>
          <span className="t3" role="status">
            {aviso}
          </span>
        </div>
      </form>
      {lista && lista.length > 0 && (
        <>
          <div className="sep" />
          <ol className="lista-sugerencias" aria-label="Las que has enviado">
            {lista.map((s) => (
              <li key={s.id}>
                <p>{s.texto}</p>
                <span className="t3">
                  {diaYHora(s.creada_en)} · {s.leida_en ? "CG ya la leyó" : "Enviada"}
                </span>
              </li>
            ))}
          </ol>
        </>
      )}
    </section>
  );
}
