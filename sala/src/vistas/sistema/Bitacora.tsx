import { createElement, useCallback, useEffect, useMemo, useRef, useState, type RefObject } from "react";
import { api, ErrorApi, type LineaBitacora, type PaginaBitacora } from "../../datos/api";
import { fechaDe, horaDe, tituloDelDia } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { CabeceraVista, Chips, Estado, Etiqueta } from "../comun";
import { numeroPase } from "../equipo/piezas";

// Bitácora (bloque 6): todo lo que pasa en la Sala, con su hora, del más nuevo al más viejo. Es una auditoría: solo se
// lee. Se pide de a 50 líneas (GET /bitacora) con el id de la última como cursor, así una línea nueva no corre lo leído.
// La misma lista va en «Mi historial» (bloque 7): ahí el servidor le da a la persona del equipo solo lo suyo.

type Grupo = "todo" | "entradas" | "legal" | "equipo" | "produccion" | "comunidad";

const GRUPOS: { valor: Grupo; texto: string }[] = [
  { valor: "todo", texto: "Todo" },
  { valor: "entradas", texto: "Entradas y aparatos" },
  { valor: "legal", texto: "Actas y datos" },
  { valor: "equipo", texto: "Equipo y pagos" },
  { valor: "produccion", texto: "Producción" },
  { valor: "comunidad", texto: "Comunidad" },
];

export function Bitacora({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  return (
    <div className="vista">
      <CabeceraVista titulo="Bitácora" refTitulo={titulo} sub="Solo lectura: cada pase, firma y cambio queda aquí con su hora" />
      <ListaBitacora
        nivelDia={2}
        vacio="La bitácora empieza con el primer pase que imprimas. Cada pase, firma y cambio queda aquí con su hora."
      />
    </div>
  );
}

/** Los filtros, las líneas por día y el botón de las 50 siguientes. `nivelDia` es el nivel del título de cada día. */
export function ListaBitacora({ nivelDia, vacio }: { nivelDia: 2 | 3; vacio: string }) {
  const [grupo, setGrupo] = useState<Grupo>("todo");
  const [persona, setPersona] = useState("");
  const [filas, setFilas] = useState<LineaBitacora[] | null>(null);
  const [siguiente, setSiguiente] = useState<number | null>(null);
  const [personas, setPersonas] = useState<PaginaBitacora["personas"]>(undefined);
  const [error, setError] = useState<string | null>(null);
  const [cargando, setCargando] = useState(false);
  const [aviso, setAviso] = useState("");
  const vuelta = useRef(0);
  const fin = useRef<HTMLSpanElement>(null);
  const alFinal = useRef(false);

  const leer = useCallback(
    async (antes: number | null) => {
      const mia = ++vuelta.current;
      setCargando(true);
      setError(null);
      const q = new URLSearchParams();
      if (antes) q.set("antes", String(antes));
      if (grupo !== "todo") q.set("grupo", grupo);
      if (persona) q.set("persona", persona);
      try {
        const r = await api.get<PaginaBitacora>(`/bitacora${q.size ? `?${q}` : ""}`);
        if (mia !== vuelta.current) return;
        setFilas((antesFilas) => (antes ? [...(antesFilas ?? []), ...r.filas] : r.filas));
        setSiguiente(r.siguiente);
        if (r.personas) setPersonas(r.personas);
        setAviso(antes ? `${r.filas.length === 1 ? "1 línea más" : `${r.filas.length} líneas más`}.` : "");
        // En la última página el botón desaparece: el foco pasa al aviso del final, para no perderse.
        alFinal.current = antes !== null && r.siguiente === null;
      } catch (e) {
        if (mia !== vuelta.current) return;
        if (antes) setAviso(mensajeDe(e));
        else setError(e instanceof ErrorApi ? e.codigo : "red");
      } finally {
        if (mia === vuelta.current) setCargando(false);
      }
    },
    [grupo, persona],
  );

  // Cada cambio de filtro vuelve a la primera página.
  useEffect(() => {
    setFilas(null);
    void leer(null);
  }, [leer]);

  useEffect(() => {
    if (!alFinal.current) return;
    alFinal.current = false;
    fin.current?.focus();
  }, [siguiente, filas]);

  // Las líneas por día, en la hora de Colombia.
  const dias = useMemo(() => {
    const lista: { clave: string; titulo: string; filas: LineaBitacora[] }[] = [];
    for (const f of filas ?? []) {
      const clave = fechaDe(f.creada_en);
      const ultimo = lista[lista.length - 1];
      if (ultimo && ultimo.clave === clave) ultimo.filas.push(f);
      else lista.push({ clave, titulo: tituloDelDia(f.creada_en), filas: [f] });
    }
    return lista;
  }, [filas]);

  const filtrando = grupo !== "todo" || persona !== "";

  return (
    <>
      <div className="filtros filtros-bitacora">
        <Chips<Grupo> nombre="Qué mostrar" valor={grupo} cambiar={setGrupo} opciones={GRUPOS} />
        {personas && (
          <div className="campo-en-linea">
            <label htmlFor="b-persona" className="t3">
              Persona
            </label>
            <select id="b-persona" className="control peq" value={persona} onChange={(e) => setPersona(e.target.value)}>
              <option value="">Todas</option>
              {personas.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.rol === "duenio" ? "CG" : `${p.nombre} · Nº ${numeroPase(p.numero)}`}
                </option>
              ))}
            </select>
          </div>
        )}
      </div>

      {filas === null ? (
        <Estado error={error} recargar={() => void leer(null)} que="la bitácora" />
      ) : filas.length === 0 ? (
        <section className="caja tarjeta">
          <p className="caja-vacia t3">
            {filtrando ? "Nada con ese filtro." : vacio}
          </p>
        </section>
      ) : (
        <div className="bitacora">
          {dias.map((d) => (
            <section key={d.clave} className="caja tarjeta" aria-labelledby={`dia-${d.clave}`}>
              <div className="tarjeta-cab">
                {createElement(`h${nivelDia}`, { id: `dia-${d.clave}`, className: "titulo-dia" }, d.titulo)}
                <span className="t3 sub">{d.filas.length === 1 ? "1 línea" : `${d.filas.length} líneas`}</span>
              </div>
              <ol className="lineas">
                {d.filas.map((f) => (
                  <li key={f.id}>
                    <time className="linea-hora num" dateTime={new Date(f.creada_en).toISOString()}>
                      {horaDe(f.creada_en)}
                    </time>
                    <div className="linea-texto">
                      <span>
                        {f.accion === "alerta" && (
                          <>
                            <Etiqueta tono="error">Alerta</Etiqueta>{" "}
                          </>
                        )}
                        {f.detalle || f.accion}
                      </span>
                      <span className="t3">{[f.persona, f.aparato].filter(Boolean).join(" · ") || "La Sala"}</span>
                    </div>
                  </li>
                ))}
              </ol>
            </section>
          ))}
          <div className="pie-bitacora">
            {siguiente !== null ? (
              <button type="button" className="btn" onClick={() => void leer(siguiente)} disabled={cargando}>
                {cargando ? "Cargando…" : "Cargar 50 más"}
              </button>
            ) : (
              <span className="t3" ref={fin} tabIndex={-1}>
                Ese es el principio de la bitácora.
              </span>
            )}
            <span className="t3" role="status">
              {aviso}
            </span>
          </div>
        </div>
      )}
    </>
  );
}
