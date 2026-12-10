import { useCallback, useId, useMemo, useRef, useState, type RefObject } from "react";
import { ErrorApi, api, type DatosFallas, type DetalleFalla, type GrupoFalla } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { diaYHora, haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Chips, Confirmar, DialogoForm, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";

// 2.2.0 · Fallas de la app (ficha docs/versiones/2.2.0/ficha-tecnica.md §4). Cuando la app se cierra sola, el reporte
// llega aquí agrupado por «firma» (versión + tipo de error + primeros marcos). Lo guarda la base aparte lifemusic-uso;
// el servidor ya limpió correos, enlaces, rutas y claves (equipo/src/fallas.js). Solo lo ve el dueño.

type Filtro = "abiertas" | "resueltas" | "todas";
const tipoDe = (error: string) => (error.split(":")[0] ?? "").trim();
const corto = (tipo: string) => tipo.split(".").pop() ?? tipo;
const mensajeFalla = (e: unknown) =>
  e instanceof ErrorApi && e.codigo === "version"
    ? "Escribe la versión como 2.2.1."
    : e instanceof ErrorApi && e.codigo === "sin-uso"
      ? "La base de fallas (lifemusic-uso) todavía no está conectada."
      : mensajeDe(e);

export function Fallas({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const lectura = useDatos<DatosFallas>("/fallas", 2 * 60_000);
  const [filtro, setFiltro] = useState<Filtro>("abiertas");
  const [busca, setBusca] = useState("");
  const [elegida, setElegida] = useState<string | null>(leerElegida);
  const datos = lectura.datos;
  const grupos = datos?.grupos ?? null;

  // «¿Volvió?»: una abierta con el mismo error que una ya resuelta (en otra versión la firma cambia, por R8).
  const parecida = useMemo(() => {
    const resueltas = new Map<string, string>();
    for (const g of grupos ?? []) if (g.resuelta_en) resueltas.set(g.error, g.resuelta_en);
    return (g: GrupoFalla) => (!g.resuelta_en ? (resueltas.get(g.error) ?? null) : null);
  }, [grupos]);

  const visibles = useMemo(() => {
    const q = busca.trim().toLocaleLowerCase("es");
    return (grupos ?? [])
      .filter((g) => filtro === "todas" || (filtro === "abiertas" ? !g.resuelta_en : !!g.resuelta_en))
      .filter((g) => !q || `${g.error} ${g.donde ?? ""} ${g.version}`.toLocaleLowerCase("es").includes(q));
  }, [grupos, filtro, busca]);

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

  const abiertas = grupos?.filter((g) => !g.resuelta_en).length ?? 0;
  const abierto = grupos?.find((g) => g.firma === elegida) ?? null;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Fallas de la app"
        refTitulo={titulo}
        sub={datos ? `${abiertas === 1 ? "1 abierta" : `${cifra(abiertas)} abiertas`} · hoy llegaron ${cifra(datos.hoy)} de ${cifra(datos.cupoDia)} posibles` : undefined}
      />
      <div className="filtros">
        <input type="search" className="control buscar-en" placeholder="Buscar error" aria-label="Buscar error" value={busca} onChange={(e) => setBusca(e.target.value)} />
        <Chips<Filtro>
          nombre="Filtrar fallas"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "abiertas", texto: "Abiertas", cuenta: abiertas },
            { valor: "resueltas", texto: "Resueltas" },
            { valor: "todas", texto: "Todas" },
          ]}
        />
      </div>

      {!grupos ? (
        lectura.error === "sin-uso" ? (
          <p className="estado-vista t3">La base de fallas (lifemusic-uso) todavía no está conectada. Se crea al subir la 2.2.0.</p>
        ) : (
          <Estado error={lectura.error} recargar={lectura.recargar} que="las fallas" />
        )
      ) : (
        <div className={abierto ? "tabla-panel con-panel" : "tabla-panel"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <p className="estado-vista t3">
                {grupos.length === 0
                  ? "Ninguna falla todavía. Cuando la app se cierre sola y la persona lo mande (o lo tenga automático), llega aquí."
                  : filtro === "abiertas"
                    ? "Nada abierto."
                    : "Ninguna falla con ese filtro."}
              </p>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">Fallas agrupadas, de la más reciente a la más vieja</caption>
                <thead>
                  <tr>
                    <th scope="col">Error</th>
                    <th scope="col">Versión</th>
                    <th scope="col" className="num">
                      Veces
                    </th>
                    <th scope="col" className="cuando">
                      Última
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((g) => {
                    const sel = g.firma === elegida;
                    const volvio = parecida(g);
                    return (
                      <tr key={g.firma} className={sel ? "sel" : undefined} onClick={() => abrir(g.firma)}>
                        <th scope="row">
                          <button
                            type="button"
                            id={`fila-${g.firma}`}
                            className="fila-boton"
                            aria-expanded={sel}
                            onClick={(e) => {
                              e.stopPropagation();
                              abrir(g.firma);
                            }}
                          >
                            {corto(tipoDe(g.error))}
                          </button>
                          <span className="t3 falla-mensaje recorta">{g.error.slice(tipoDe(g.error).length + 1).trim() || g.donde || ""}</span>
                          <span className="etiquetas falla-etiquetas">
                            {g.resuelta_en && <Etiqueta tono="ok">Resuelta en la {g.resuelta_en}</Etiqueta>}
                            {g.reabierta && !g.resuelta_en && <Etiqueta tono="aviso">Volvió después de resolverla</Etiqueta>}
                            {volvio && <Etiqueta tono="aviso">¿Volvió? Se parece a una resuelta en la {volvio}</Etiqueta>}
                          </span>
                        </th>
                        <td className="mono t2">{g.version}</td>
                        <td className="mono num">{cifra(g.veces)}</td>
                        <td className="mono t3 cuando">{haceCuanto(g.ultima)}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierto && <DetalleGrupo key={abierto.firma} grupo={abierto} cerrar={cerrar} recargar={lectura.recargar} />}
        </div>
      )}
      <p className="nota-vista t3">
        Llegan con el botón «Enviar a CG LABS» o solas, si la persona lo permitió. Se borran a los {datos?.dias ?? 90} días. Tope por día: 5 por teléfono y{" "}
        {cifra(datos?.cupoDia ?? 1500)} en total, para no gastar el cupo de Cloudflare.
      </p>
    </div>
  );
}

function DetalleGrupo({ grupo, cerrar, recargar }: { grupo: GrupoFalla; cerrar: () => void; recargar: () => Promise<void> }) {
  const lectura = useDatos<DetalleFalla>(`/fallas/${grupo.firma}`, 2 * 60_000);
  const [resolviendo, setResolviendo] = useState(false);
  const [reabriendo, setReabriendo] = useState(false);
  const [hecho, setHecho] = useState("");
  const id = useId();
  const campoVersion = useRef<HTMLInputElement>(null);
  const d = lectura.datos;
  const enfocarPanel = () => document.getElementById("titulo-panel");

  return (
    <PanelDetalle etiqueta="Falla" titulo={corto(tipoDe(grupo.error))} alCerrar={cerrar}>
      <div className="etiquetas">
        <Etiqueta>Versión {grupo.version}</Etiqueta>
        <Etiqueta>{grupo.veces === 1 ? "1 vez" : `${cifra(grupo.veces)} veces`}</Etiqueta>
        {grupo.resuelta_en ? <Etiqueta tono="ok">Resuelta en la {grupo.resuelta_en}</Etiqueta> : <Etiqueta tono="aviso">Abierta</Etiqueta>}
      </div>
      <p className="texto-largo falla-error">{grupo.error}</p>
      <dl className="datos-panel">
        {grupo.donde && (
          <div>
            <dt>Dónde</dt>
            <dd className="mono">{grupo.donde}</dd>
          </div>
        )}
        <div>
          <dt>Primer reporte</dt>
          <dd>{diaYHora(grupo.primera)}</dd>
        </div>
        <div>
          <dt>Último reporte</dt>
          <dd>{diaYHora(grupo.ultima)}</dd>
        </div>
        {d && (
          <div>
            <dt>Teléfonos</dt>
            <dd>
              {d.telefonos === 1 ? "1 teléfono" : `${cifra(d.telefonos)} teléfonos`}
              {grupo.veces > d.tope ? ` (contados en los ${d.tope} ejemplos guardados)` : ""}
            </dd>
          </div>
        )}
      </dl>
      <p className="t3 estado-accion" role="status">
        {hecho}
      </p>
      <div className="fila-botones">
        {grupo.resuelta_en ? (
          <button type="button" className="btn peq" onClick={() => setReabriendo(true)}>
            Reabrir
          </button>
        ) : (
          <button type="button" className="btn peq prim" onClick={() => setResolviendo(true)}>
            Marcar resuelta
          </button>
        )}
      </div>

      {!d ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="el detalle" />
      ) : (
        <>
          {d.modelos.length > 0 && (
            <section aria-labelledby="t-modelos">
              <h3 id="t-modelos">Teléfonos y Android</h3>
              <ul className="falla-modelos">
                {d.modelos.map((m, i) => (
                  <li key={i}>
                    <span>{m.modelo ?? "Sin modelo"}</span>
                    <span className="t3">Android {m.android ?? "?"}</span>
                    <span className="mono">{cifra(m.n)}</span>
                  </li>
                ))}
              </ul>
            </section>
          )}
          <section aria-labelledby="t-ejemplos">
            <h3 id="t-ejemplos">Últimos reportes</h3>
            <p className="t3 falla-nota">
              La pila de una versión publicada viene en clave (R8). Se lee en el PC con el mapping de la versión {grupo.version}: retrace con{" "}
              <span className="mono">_Mappings/v{grupo.version}/</span>.
            </p>
            <ol className="falla-ejemplos">
              {d.ejemplos.map((e) => (
                <Ejemplo key={e.id} e={e} />
              ))}
            </ol>
          </section>
        </>
      )}

      <DialogoForm
        abierto={resolviendo}
        cambiar={setResolviendo}
        titulo="Marcar resuelta"
        descripcion="¿En qué versión queda arreglada? Si el mismo error llega desde una versión nueva, la lista lo marca «¿Volvió?»."
        boton="Marcar resuelta"
        focoInicial={campoVersion}
        enviar={async (f) => {
          const version = String(f.get("version") ?? "").trim();
          if (!/^\d{1,2}\.\d{1,2}\.\d{1,3}$/.test(version)) return "Escribe la versión como 2.2.1.";
          try {
            await api.post(`/fallas/${grupo.firma}/resuelta`, { version });
          } catch (e) {
            return mensajeFalla(e);
          }
          await recargar();
          setHecho(`Quedó resuelta en la ${version}.`);
          window.requestAnimationFrame(() => enfocarPanel()?.focus());
        }}
      >
        <div className="campo-form">
          <label htmlFor={`${id}-version`}>Versión</label>
          <input ref={campoVersion} id={`${id}-version`} name="version" className="control mono" inputMode="decimal" placeholder="2.2.1" autoComplete="off" />
        </div>
      </DialogoForm>
      <Confirmar
        abierto={reabriendo}
        cambiar={setReabriendo}
        titulo="¿Reabrir esta falla?"
        texto="Vuelve a la lista de abiertas."
        boton="Reabrir"
        hacer={async () => {
          await api.post(`/fallas/${grupo.firma}/resuelta`, { reabrir: true });
          await recargar();
          setHecho("Quedó abierta otra vez.");
        }}
        focoDespues={enfocarPanel}
      />
    </PanelDetalle>
  );
}

function Ejemplo({ e }: { e: DetalleFalla["ejemplos"][number] }) {
  const [copiado, setCopiado] = useState(false);
  const copiar = async () => {
    try {
      await navigator.clipboard.writeText(e.pila);
      setCopiado(true);
      window.setTimeout(() => setCopiado(false), 2500);
    } catch {
      setCopiado(false);
    }
  };
  const datos = [e.modelo, e.android ? `Android ${e.android}` : null, e.pantalla ? `en ${e.pantalla}` : null, e.memoria !== null ? `${cifra(e.memoria)} MB libres` : null]
    .filter(Boolean)
    .join(" · ");
  return (
    <li>
      <div className="lt-cab">
        <span className="t2">Pasó el {diaYHora(e.ocurrio ?? e.recibida)}</span>
        <Etiqueta>{e.automatico ? "Automático" : "Con el botón"}</Etiqueta>
        <span className="t3 mono">{e.version}</span>
      </div>
      {datos && <p className="t3">{datos}</p>}
      <details className="falla-pila">
        <summary>Ver la pila</summary>
        <pre className="mono">{e.pila || "Sin pila."}</pre>
        <button type="button" className="btn peq" onClick={copiar}>
          {copiado ? "Copiada" : "Copiar la pila"}
        </button>
        <span className="solo-lector" role="status">
          {copiado ? "Pila copiada" : ""}
        </span>
      </details>
    </li>
  );
}
