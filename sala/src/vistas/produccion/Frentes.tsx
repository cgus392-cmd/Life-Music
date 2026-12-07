import { useCallback, useMemo, useState, type RefObject } from "react";
import type { EstadoFrente, Frente, FrenteDetalle } from "../../datos/api";
import { haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Chips, enfocarFila, Estado, ESTADO_FRENTE, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";

// Frentes (bloque 3): cada sesión de trabajo con su estado, su versión y su último avance. Las sesiones lo ponen
// al día con `node equipo/avance.mjs`; aquí CG lo mira y abre el historial de cada una a la derecha.

type FrenteFila = Frente & { sesion: string | null };
type Filtro = "todos" | EstadoFrente;

const ORDEN: EstadoFrente[] = ["espera-cg", "en-marcha", "en-pausa", "lista"];

export function Frentes({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const lectura = useDatos<{ frentes: FrenteFila[] }>("/frentes", 2 * 60_000);
  const [filtro, setFiltro] = useState<Filtro>("todos");
  const [busca, setBusca] = useState("");
  const [elegida, setElegida] = useState<string | null>(leerElegida);

  const frentes = lectura.datos?.frentes ?? null;
  const visibles = useMemo(() => {
    const q = busca.trim().toLocaleLowerCase("es");
    return (frentes ?? [])
      .filter((f) => filtro === "todos" || f.estado === filtro)
      .filter((f) => !q || `${f.nombre} ${f.avance ?? ""} ${f.version ?? ""}`.toLocaleLowerCase("es").includes(q))
      .sort((a, b) => b.actualizado_en - a.actualizado_en);
  }, [frentes, filtro, busca]);

  const abrir = (id: string) => {
    setElegida(id);
    guardarElegida(id);
  };
  const cerrar = useCallback(() => {
    const antes = elegida;
    setElegida(null);
    guardarElegida(null);
    if (antes) enfocarFila(antes);
  }, [elegida]);

  const cuenta = (e: EstadoFrente) => frentes?.filter((f) => f.estado === e).length ?? 0;
  const abierto = frentes?.find((f) => f.id === elegida) ?? null;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Frentes"
        refTitulo={titulo}
        sub={frentes ? `${frentes.length} ${frentes.length === 1 ? "sesión" : "sesiones"} de trabajo` : undefined}
      />
      <div className="filtros">
        <input
          type="search"
          className="control buscar-en"
          placeholder="Buscar frente"
          aria-label="Buscar frente"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />
        <Chips<Filtro>
          nombre="Filtrar por estado"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "todos", texto: "Todos" },
            ...ORDEN.map((e) => ({ valor: e, texto: ESTADO_FRENTE[e][0], cuenta: cuenta(e) })),
          ]}
        />
      </div>

      {!frentes ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="los frentes" />
      ) : (
        <div className={abierto ? "tabla-panel con-panel" : "tabla-panel"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <p className="estado-vista t3">{frentes.length === 0 ? "Todavía no hay frentes." : "Ningún frente con ese filtro."}</p>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">Frentes de trabajo, del último avance al más viejo</caption>
                <thead>
                  <tr>
                    <th scope="col">Frente</th>
                    <th scope="col">Estado</th>
                    <th scope="col" className="col-media">
                      Versión
                    </th>
                    <th scope="col" className="col-ancha">
                      Último avance
                    </th>
                    <th scope="col" className="cuando">Cuándo</th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((f) => {
                    const [texto, tono] = ESTADO_FRENTE[f.estado] ?? [f.estado, ""];
                    const sel = f.id === elegida;
                    return (
                      <tr key={f.id} className={sel ? "sel" : undefined} onClick={() => abrir(f.id)}>
                        <th scope="row">
                          <button
                            type="button"
                            id={`fila-${f.id}`}
                            className="fila-boton"
                            aria-expanded={sel}
                            onClick={(e) => {
                              e.stopPropagation();
                              abrir(f.id);
                            }}
                          >
                            {f.nombre}
                          </button>
                        </th>
                        <td>
                          <Etiqueta tono={tono}>{texto}</Etiqueta>
                        </td>
                        <td className="mono t2 col-media">{f.version ?? "—"}</td>
                        <td className="t2 col-ancha recorta">{f.avance ?? "—"}</td>
                        <td className="mono t3 cuando">{haceCuanto(f.actualizado_en)}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierto && <DetalleFrente key={abierto.id} frente={abierto} cerrar={cerrar} />}
        </div>
      )}
      <p className="nota-vista t3">
        Cada sesión pone al día su frente al cerrar una tanda con <span className="mono">node equipo/avance.mjs</span>.
      </p>
    </div>
  );
}

function DetalleFrente({ frente, cerrar }: { frente: FrenteFila; cerrar: () => void }) {
  const lectura = useDatos<FrenteDetalle>(`/frentes/${frente.id}`, 2 * 60_000);
  const [texto, tono] = ESTADO_FRENTE[frente.estado] ?? [frente.estado, ""];
  const historial = lectura.datos?.historial ?? null;
  return (
    <PanelDetalle etiqueta="Frente" titulo={frente.nombre} alCerrar={cerrar}>
      <div className="etiquetas">
        <Etiqueta tono={tono}>{texto}</Etiqueta>
        {frente.version && <Etiqueta>{frente.version}</Etiqueta>}
        {frente.progreso > 0 && <Etiqueta>{frente.progreso} % hecho</Etiqueta>}
      </div>
      {frente.estado === "espera-cg" && frente.espera && (
        <div className="espera">
          <b>Espera: {frente.espera.replace(/^CG:\s*/, "")}</b>
          {frente.avance && <p className="t2">{frente.avance}</p>}
        </div>
      )}
      <dl className="datos-panel">
        {frente.estado !== "espera-cg" && frente.avance && (
          <div>
            <dt>Último avance</dt>
            <dd>{frente.avance}</dd>
          </div>
        )}
        {frente.sesion && (
          <div>
            <dt>Sesión</dt>
            <dd>{frente.sesion}</dd>
          </div>
        )}
        <div>
          <dt>Al día</dt>
          <dd>{haceCuanto(frente.actualizado_en)}</dd>
        </div>
      </dl>
      <section aria-labelledby="t-historial">
        <h3 id="t-historial">Historial</h3>
        {!historial ? (
          <Estado error={lectura.error} recargar={lectura.recargar} que="el historial" />
        ) : historial.length === 0 ? (
          <p className="t3">Todavía no hay avances anotados.</p>
        ) : (
          <ol className="historial">
            {historial.map((a) => (
              <li key={a.id}>
                <span className="t3 historial-cuando">{haceCuanto(a.hecho_en)}</span>
                <span>
                  {a.titulo}
                  {a.detalle && <span className="t3 historial-detalle">{a.detalle}</span>}
                </span>
              </li>
            ))}
          </ol>
        )}
      </section>
    </PanelDetalle>
  );
}
