import { useCallback, useMemo, useState, type RefObject } from "react";
import { api, type Gravedad, type IncidenciaEquipo } from "../../datos/api";
import { diaYHora, haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Icono } from "../../marca/Icono";
import { CabeceraVista, Chips, Confirmar, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";
import { NuevaIncidencia } from "../trabajo/NuevaIncidencia";

// Incidencias del equipo (bloque 9). En la Sala vieja vivían en la cabina; la nueva no las mostraba en ninguna parte,
// aunque la hoja de pruebas las sigue abriendo al marcar «Falla». Las ven y las cierran CG y Operaciones (permiso
// «cerrar-incidencia» en el servidor); las abiertas también llegan a «Necesita tu decisión».

type Filtro = "abiertas" | "cerradas" | "todas";
export const GRAVEDAD: Record<Gravedad, [texto: string, tono: string | undefined]> = {
  alta: ["Alta", "error"],
  media: ["Media", "aviso"],
  baja: ["Baja", undefined],
};
const sinToma = (t: string) => t.replace(/^Toma \d+ · /, "");

export function IncidenciasEquipo({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar?: () => void }) {
  const lectura = useDatos<{ incidencias: IncidenciaEquipo[] }>("/incidencias", 2 * 60_000);
  const [filtro, setFiltro] = useState<Filtro>("abiertas");
  const [elegida, setElegida] = useState<string | null>(leerElegida);
  const [nueva, setNueva] = useState(false);
  const lista = lectura.datos?.incidencias ?? null;
  const abiertas = lista?.filter((i) => i.abierta).length ?? 0;
  const visibles = useMemo(
    () => (lista ?? []).filter((i) => filtro === "todas" || (filtro === "abiertas" ? i.abierta : !i.abierta)),
    [lista, filtro],
  );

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
  const recargar = async () => {
    await lectura.recargar();
    alCambiar?.();
  };
  const abierta = lista?.find((i) => i.id === elegida) ?? null;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Incidencias del equipo"
        refTitulo={titulo}
        sub={lista ? (abiertas ? `${abiertas} ${abiertas === 1 ? "abierta" : "abiertas"}` : "Ninguna abierta") : undefined}
        acciones={
          <button type="button" className="btn prim" onClick={() => setNueva(true)}>
            <Icono id="mas" />
            Nueva incidencia
          </button>
        }
      />
      <div className="filtros">
        <Chips<Filtro>
          nombre="Filtrar incidencias"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "abiertas", texto: "Abiertas", cuenta: abiertas },
            { valor: "cerradas", texto: "Arregladas" },
            { valor: "todas", texto: "Todas" },
          ]}
        />
      </div>

      {!lista ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="las incidencias" />
      ) : (
        <div className={abierta ? "tabla-panel con-panel" : "tabla-panel"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <p className="estado-vista t3">
                {lista.length === 0
                  ? "Ninguna incidencia todavía. Se abren cuando alguien marca «Falla» en su hoja de pruebas, o con «Nueva incidencia»."
                  : filtro === "abiertas"
                    ? "Nada abierto."
                    : "Ninguna incidencia con ese filtro."}
              </p>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">Incidencias del equipo, las abiertas primero</caption>
                <thead>
                  <tr>
                    <th scope="col">Incidencia</th>
                    <th scope="col">Gravedad</th>
                    <th scope="col">Estado</th>
                    <th scope="col" className="cuando">
                      Abierta
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((i) => {
                    const sel = i.id === elegida;
                    const [grav, tono] = GRAVEDAD[i.gravedad] ?? GRAVEDAD.media;
                    return (
                      <tr key={i.id} className={sel ? "sel" : undefined} onClick={() => abrir(i.id)}>
                        <th scope="row">
                          <button
                            type="button"
                            id={`fila-${i.id}`}
                            className="fila-boton"
                            aria-expanded={sel}
                            onClick={(e) => {
                              e.stopPropagation();
                              abrir(i.id);
                            }}
                          >
                            {sinToma(i.titulo)}
                          </button>
                          <span className="fila-sub t3">
                            {[i.autor ?? "Sin autor", i.punto !== null && i.toma !== null ? `punto ${String(i.punto).padStart(2, "0")} de la toma ${i.toma}` : null]
                              .filter(Boolean)
                              .join(" · ")}
                          </span>
                        </th>
                        <td>
                          <Etiqueta tono={tono}>{grav}</Etiqueta>
                        </td>
                        <td>{i.abierta ? <Etiqueta tono="aviso">Abierta</Etiqueta> : <Etiqueta tono="ok">Arreglada</Etiqueta>}</td>
                        <td className="mono t3 cuando">{haceCuanto(i.creada_en)}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierta && <Detalle key={abierta.id} inc={abierta} cerrar={cerrar} recargar={recargar} />}
        </div>
      )}
      <p className="nota-vista t3">
        Quien la abrió ve en «Mis incidencias» cuándo la marcas como arreglada. Si era de un punto de su hoja, puede volver a
        probarlo: si falla otra vez, se abre una nueva.
      </p>
      <NuevaIncidencia abierto={nueva} cambiar={setNueva} alCrear={recargar} />
    </div>
  );
}

function Detalle({ inc, cerrar, recargar }: { inc: IncidenciaEquipo; cerrar: () => void; recargar: () => Promise<void> }) {
  const [cerrando, setCerrando] = useState(false);
  const [hecho, setHecho] = useState("");
  const [grav, tono] = GRAVEDAD[inc.gravedad] ?? GRAVEDAD.media;

  return (
    <PanelDetalle etiqueta="Incidencia" titulo={sinToma(inc.titulo)} alCerrar={cerrar}>
      <div className="etiquetas">
        <Etiqueta tono={tono}>Gravedad {grav.toLowerCase()}</Etiqueta>
        {inc.abierta ? <Etiqueta tono="aviso">Abierta</Etiqueta> : <Etiqueta tono="ok">Arreglada</Etiqueta>}
      </div>
      {inc.detalle && <p className="texto-largo">{inc.detalle}</p>}
      <dl className="datos-panel">
        <div>
          <dt>La abrió</dt>
          <dd>{inc.autor ?? "Sin autor"}</dd>
        </div>
        {inc.punto !== null && inc.toma !== null && (
          <div>
            <dt>Dónde</dt>
            <dd>
              Punto {String(inc.punto).padStart(2, "0")} de la toma {inc.toma}
            </dd>
          </div>
        )}
        {inc.telefono && (
          <div>
            <dt>Teléfono</dt>
            <dd>{inc.telefono}</dd>
          </div>
        )}
        <div>
          <dt>Abierta</dt>
          <dd>{diaYHora(inc.creada_en)}</dd>
        </div>
        {inc.cerrada_en && (
          <div>
            <dt>Arreglada</dt>
            <dd>{diaYHora(inc.cerrada_en)}</dd>
          </div>
        )}
      </dl>
      <p className="t3 estado-accion" role="status">
        {hecho}
      </p>
      {inc.abierta ? (
        <div className="fila-botones">
          <button type="button" className="btn peq prim" onClick={() => setCerrando(true)}>
            Marcar como arreglada
          </button>
        </div>
      ) : null}
      <Confirmar
        abierto={cerrando}
        cambiar={setCerrando}
        titulo="¿Marcarla como arreglada?"
        texto={`«${sinToma(inc.titulo)}» pasa a arregladas, y quien la abrió lo ve en sus incidencias. No se puede reabrir: si vuelve a pasar, se abre otra.`}
        boton="Marcar como arreglada"
        hacer={async () => {
          await api.post(`/incidencias/${inc.id}/cerrar`);
          await recargar();
          setHecho("Quedó arreglada.");
        }}
        focoDespues={() => document.getElementById("titulo-panel")}
      />
    </PanelDetalle>
  );
}
