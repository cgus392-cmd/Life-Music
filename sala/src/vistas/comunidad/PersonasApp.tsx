import { useCallback, useMemo, useState, type RefObject } from "react";
import { api, type DatosPersonasApp, type FichaPersonaApp, type FiltroPersonasApp, type PersonaApp } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { diaYHora, fechaCorta, haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Chips, Confirmar, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";

// 2.2.0 · Personas en la app (ficha docs/versiones/2.2.0/ficha-tecnica.md §6, pedido de CG del 07-12). Quién usa la
// app, quién está en línea y cómo la usa. Solo llega de quien prendió «Estadísticas de uso»; el nombre, solo de quien
// prendió «Aparecer con mi nombre» (y no es menor). Solo lo ve el dueño: el equipo no.

const PANTALLAS: Record<string, string> = {
  inicio: "Inicio",
  buscar: "Buscando",
  biblioteca: "Biblioteca",
  reproductor: "Reproductor",
  letras: "Letras",
  "mixed-editor": "Mixed Editor",
  bandas: "Bandas",
  tv: "Transmitiendo al TV",
  aguinaldo: "Aguinaldo",
  dj: "Modo DJ",
  gota: "Gota",
  descargas: "Descargas",
  ajustes: "Ajustes",
  otra: "Otra pantalla",
};
const COMPARTIDO: Record<string, string> = { cancion: "Canciones", lista: "Listas", album: "Álbumes", artista: "Artistas", enlace: "Enlaces" };
const funcion = (k: string) => PANTALLAS[k] ?? k;
const paises = (() => {
  try {
    return new Intl.DisplayNames(["es"], { type: "region" });
  } catch {
    return null;
  }
})();
const pais = (p: string | null) => (!p || p === "—" ? "—" : (paises?.of(p) ?? p));
/** 95 → «1 h 35 min» */
export function minutos(n: number): string {
  if (n < 60) return `${n} min`;
  const h = Math.floor(n / 60);
  const m = n % 60;
  return m ? `${h} h ${m} min` : `${h} h`;
}
const telefono = (p: { modelo: string | null; android: string | null }) => [p.modelo, p.android ? `Android ${p.android}` : null].filter(Boolean).join(" · ") || "—";
const queHace = (p: PersonaApp) => (!p.enLinea ? null : p.sonando ? `${p.pantalla ? funcion(p.pantalla) : "En la app"} · sonando` : p.pantalla ? funcion(p.pantalla) : "En la app");

export function PersonasApp({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const [filtro, setFiltro] = useState<FiltroPersonasApp>("hoy");
  const lectura = useDatos<DatosPersonasApp>(`/personas-app?filtro=${filtro}`, 2 * 60_000);
  const [busca, setBusca] = useState("");
  const [elegida, setElegida] = useState<string | null>(leerElegida);
  const [hecho, setHecho] = useState("");
  const d = lectura.datos;
  // Al cambiar el filtro, lo de antes se queda en pantalla hasta que llega lo nuevo (sin parpadeo).
  const personas = d?.personas ?? null;
  const visibles = useMemo(() => {
    const q = busca.trim().toLocaleLowerCase("es");
    return (personas ?? []).filter((p) => !q || `${p.etiqueta} ${p.modelo ?? ""} ${p.version ?? ""}`.toLocaleLowerCase("es").includes(q));
  }, [personas, busca]);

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
  const abierta = personas?.find((p) => p.id === elegida) ?? null;
  const r = d?.resumen ?? null;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Personas en la app"
        refTitulo={titulo}
        sub={d ? `${d.enLinea.n === 1 ? "1 en línea" : `${cifra(d.enLinea.n)} en línea`} ahora · ${d.enLinea.sonando === 1 ? "1 escuchando" : `${cifra(d.enLinea.sonando)} escuchando`}` : undefined}
      />
      {lectura.error === "sin-uso" ? (
        <p className="estado-vista t3">La base del registro (lifemusic-uso) todavía no está conectada. Se crea al subir la 2.2.0.</p>
      ) : (
        <>
          <div className="caja tarjeta uso-cifras">
            <div className="cifras">
              <div>
                <span className="t3">En línea ahora</span>
                <b>{d ? cifra(d.enLinea.n) : "—"}</b>
              </div>
              <div>
                <span className="t3">Usaron la app hoy</span>
                <b>{r ? cifra(r.hoy) : "—"}</b>
              </div>
              <div>
                <span className="t3">En los últimos 7 días</span>
                <b>{r ? cifra(r.semana) : "—"}</b>
              </div>
              <div>
                <span className="t3">Con su nombre</span>
                <b>{r ? cifra(r.conNombre) : "—"}</b>
              </div>
              <div>
                <span className="t3">Escuchado hoy</span>
                <b>{r ? minutos(r.escuchaHoy) : "—"}</b>
              </div>
            </div>
            <p className="t3 nota-vista">
              {r ? `Totales calculados ${haceCuanto(r.hechoEn)}; se recalculan cada hora. «En línea» es de este momento.` : "Los totales salen cuando corra el cálculo de cada hora."}
            </p>
          </div>

          <div className="filtros">
            <input type="search" className="control buscar-en" placeholder="Buscar nombre o teléfono" aria-label="Buscar nombre o teléfono" value={busca} onChange={(e) => setBusca(e.target.value)} />
            <Chips<FiltroPersonasApp>
              nombre="Quiénes"
              valor={filtro}
              cambiar={(f) => {
                setFiltro(f);
                setElegida(null);
                guardarElegida(null);
              }}
              opciones={[
                d ? { valor: "en-linea", texto: "En línea", cuenta: d.enLinea.n } : { valor: "en-linea", texto: "En línea" },
                { valor: "hoy", texto: "Hoy" },
                { valor: "semana", texto: "Últimos 7 días" },
                { valor: "con-nombre", texto: "Con nombre" },
              ]}
            />
          </div>
          <p className="t3 estado-accion" role="status">
            {hecho}
          </p>

          {!personas ? (
            <Estado error={lectura.error} recargar={lectura.recargar} que="el registro" />
          ) : (
            <div className={abierta ? "tabla-panel con-panel" : "tabla-panel"}>
              <div className="tabla-marco">
                {visibles.length === 0 ? (
                  <p className="estado-vista t3">
                    {personas.length > 0
                      ? "Nadie con esa búsqueda."
                      : filtro === "en-linea"
                        ? "Nadie en línea en este momento."
                        : "Nadie todavía. Llegan desde la 2.2.0, de quien prenda «Estadísticas de uso»."}
                  </p>
                ) : (
                  <table className="tabla tabla-personas">
                    <caption className="solo-lector">Personas que usan la app, de la última señal a la más vieja</caption>
                    <thead>
                      <tr>
                        <th scope="col">Persona</th>
                        <th scope="col">Ahora</th>
                        <th scope="col" className="col-ancha">
                          Teléfono
                        </th>
                        <th scope="col" className="col-ancha">
                          Versión
                        </th>
                        <th scope="col" className="num">
                          Hoy
                        </th>
                        <th scope="col" className="cuando">
                          Última señal
                        </th>
                      </tr>
                    </thead>
                    <tbody>
                      {visibles.map((p) => {
                        const sel = p.id === elegida;
                        const ahora = queHace(p);
                        return (
                          <tr key={p.id} className={sel ? "sel" : undefined} onClick={() => abrir(p.id)}>
                            <th scope="row">
                              <button
                                type="button"
                                id={`fila-${p.id}`}
                                className={p.nombre ? "fila-boton" : "fila-boton t2"}
                                aria-expanded={sel}
                                onClick={(e) => {
                                  e.stopPropagation();
                                  abrir(p.id);
                                }}
                              >
                                {p.etiqueta}
                              </button>
                            </th>
                            <td>{ahora ? <Etiqueta tono="ok">{ahora}</Etiqueta> : <span className="t3">—</span>}</td>
                            <td className="t2 col-ancha recorta">{telefono(p)}</td>
                            <td className="mono t2 col-ancha">{p.version ?? "—"}</td>
                            <td className="mono num">{p.minutosHoy ? minutos(p.minutosHoy) : "—"}</td>
                            <td className="mono t3 cuando">{haceCuanto(p.visto)}</td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                )}
              </div>
              {abierta && (
                <FichaPersona
                  key={abierta.id}
                  persona={abierta}
                  cerrar={cerrar}
                  borrada={async (etiqueta) => {
                    setElegida(null);
                    guardarElegida(null);
                    await lectura.recargar();
                    setHecho(`Se borraron los datos de ${etiqueta}.`);
                  }}
                />
              )}
            </div>
          )}
          {d && personas && personas.length >= d.tope && <p className="t3 nota-vista">Se ven las {d.tope} más recientes; usa la búsqueda o un filtro.</p>}

          {r && (r.funcionesHoy.length > 0 || r.versiones.length > 0) && (
            <div className="rejilla-uso">
              <Lista titulo="Lo más usado hoy" filas={r.funcionesHoy.map((f) => [funcion(f.clave), f.n])} vacio="Nada todavía hoy." />
              <Lista titulo="Lo que se compartió hoy" filas={r.compartidoHoy.map((f) => [COMPARTIDO[f.clave] ?? f.clave, f.n])} vacio="Nada compartido hoy." />
              <Lista titulo="Versiones (7 días)" filas={r.versiones.map((v) => [v.version ?? "—", v.n])} vacio="—" />
              <Lista titulo="Países (7 días)" filas={r.paises.map((p) => [pais(p.pais), p.n])} vacio="—" />
            </div>
          )}
          <p className="nota-vista t3">
            Solo aparece quien prendió «Estadísticas de uso» en la app; el nombre, solo si prendió «Aparecer con mi nombre» y no es menor de edad. Nunca la
            canción, la búsqueda ni la ubicación. Los días se borran a los 90 días.
          </p>
        </>
      )}
    </div>
  );
}

function Lista({ titulo, filas, vacio }: { titulo: string; filas: [string, number][]; vacio: string }) {
  return (
    <section className="caja tarjeta uso-lista" aria-label={titulo}>
      <h2 className="uso-lista-titulo">{titulo}</h2>
      {filas.length === 0 ? (
        <p className="t3">{vacio}</p>
      ) : (
        <ol>
          {filas.map(([k, n]) => (
            <li key={k}>
              <span>{k}</span>
              <span className="mono t2">{cifra(n)}</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}

function FichaPersona({ persona, cerrar, borrada }: { persona: PersonaApp; cerrar: () => void; borrada: (etiqueta: string) => Promise<void> }) {
  const lectura = useDatos<FichaPersonaApp>(`/personas-app/${persona.id}`, 2 * 60_000);
  const [borrando, setBorrando] = useState(false);
  const f = lectura.datos;
  const p = f?.persona ?? persona;
  const ahora = queHace(p);
  const hoyFunciones = Object.entries(p.funcionesHoy).sort((a, b) => b[1] - a[1]);

  return (
    <PanelDetalle etiqueta={p.nombre ? "Persona" : "Persona sin nombre"} titulo={p.etiqueta} alCerrar={cerrar}>
      <div className="etiquetas">
        {ahora ? <Etiqueta tono="ok">En línea · {ahora}</Etiqueta> : <Etiqueta>Visto {haceCuanto(p.visto)}</Etiqueta>}
        {p.version && <Etiqueta>{p.version}</Etiqueta>}
      </div>
      <dl className="datos-panel">
        <div>
          <dt>Teléfono</dt>
          <dd>{telefono(p)}</dd>
        </div>
        <div>
          <dt>País</dt>
          <dd>{pais(p.pais)}</dd>
        </div>
        <div>
          <dt>Hoy</dt>
          <dd>
            {minutos(p.minutosHoy)} en la app · {minutos(p.escuchaHoy)} escuchando
          </dd>
        </div>
        {hoyFunciones.length > 0 && (
          <div>
            <dt>Usó hoy</dt>
            <dd>{hoyFunciones.map(([k, n]) => `${funcion(k)} (${n})`).join(", ")}</dd>
          </div>
        )}
        <div>
          <dt>Desde</dt>
          <dd>{diaYHora(p.creada)}</dd>
        </div>
        {f && (
          <div>
            <dt>Permiso</dt>
            <dd>
              {f.persona.permisoVersion ? `Política v${f.persona.permisoVersion}` : "—"}
              {f.persona.permisoEn ? `, aceptada el ${diaYHora(f.persona.permisoEn)}` : ""}
            </dd>
          </div>
        )}
        {f && f.fallas > 0 && (
          <div>
            <dt>Fallas</dt>
            <dd>{f.fallas === 1 ? "1 reporte" : `${cifra(f.fallas)} reportes`} (en Sistema → Fallas)</dd>
          </div>
        )}
      </dl>

      <section aria-labelledby="t-dias">
        <h3 id="t-dias">Días anteriores</h3>
        {!f ? (
          <Estado error={lectura.error} recargar={lectura.recargar} que="sus días" />
        ) : f.dias.length === 0 ? (
          <p className="t3">Todavía no hay días anteriores: se guardan cuando cambia el día.</p>
        ) : (
          <ol className="uso-dias">
            {f.dias.map((dia) => {
              const top = Object.entries(dia.funciones)
                .sort((a, b) => b[1] - a[1])
                .slice(0, 3)
                .map(([k]) => funcion(k));
              return (
                <li key={dia.dia}>
                  <span className="t2">{fechaCorta(dia.dia)}</span>
                  <span>
                    {minutos(dia.minutosApp)} · {minutos(dia.minutosEscucha)} escuchando
                    {top.length > 0 && <span className="t3 uso-dias-func">{top.join(", ")}</span>}
                  </span>
                </li>
              );
            })}
          </ol>
        )}
      </section>

      <div className="fila-botones">
        <button type="button" className="btn peq peligro" onClick={() => setBorrando(true)}>
          Borrar sus datos
        </button>
      </div>
      <Confirmar
        abierto={borrando}
        cambiar={setBorrando}
        titulo={`¿Borrar los datos de ${p.etiqueta}?`}
        texto="Hazlo cuando la persona lo pida (por ejemplo, por correo). Se borran su registro, sus días de uso y sus reportes de fallas. No se puede deshacer; si sigue con el permiso prendido, vuelve a aparecer desde su próxima señal."
        boton="Borrar sus datos"
        peligro
        hacer={async () => {
          await api.post(`/personas-app/${p.id}/borrar`);
          await borrada(p.etiqueta);
        }}
        focoDespues={() => document.getElementById("titulo-seccion")}
      />
    </PanelDetalle>
  );
}
