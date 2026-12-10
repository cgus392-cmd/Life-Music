import { Dialog } from "@base-ui/react/dialog";
import { useCallback, useId, useMemo, useState, type FormEvent, type RefObject } from "react";
import { api, type Idea, type Ideas as DatosIdeas } from "../../datos/api";
import { fechaLarga, fechaDe, haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { Icono } from "../../marca/Icono";
import { CabeceraVista, Chips, Confirmar, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle, primerCampo } from "../comun";

// Ideas (bloque 3): el embudo de la Sala, de «Idea» a «Lanzada». Solo CG da luz verde (2 → 3) y lanza (5 → 6);
// esas dos esperas salen en «Necesita tu decisión». El servidor decide quién mueve qué (puedeMoverIdea).

type Filtro = "activas" | "descartadas" | `${1 | 2 | 3 | 4 | 5 | 6}`;

// Las fases que esperan a CG van en aviso; las que avanzan, en info; la lanzada, en ok.
const TONO_FASE = ["", "", "aviso", "info", "info", "aviso", "ok"];

export function Ideas({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar: () => void }) {
  const lectura = useDatos<DatosIdeas>("/ideas", 5 * 60_000);
  const [filtro, setFiltro] = useState<Filtro>("activas");
  const [busca, setBusca] = useState("");
  const [elegida, setElegida] = useState<string | null>(leerElegida);
  const [nueva, setNueva] = useState(false);

  const datos = lectura.datos;
  const ideas = datos?.ideas ?? null;
  const fases = datos?.fases ?? [];

  const visibles = useMemo(() => {
    const q = busca.trim().toLocaleLowerCase("es");
    return (ideas ?? [])
      .filter((i) =>
        filtro === "descartadas" ? i.descartada : !i.descartada && (filtro === "activas" ? i.fase < 6 : i.fase === Number(filtro)),
      )
      .filter((i) => !q || `${i.numero} ${i.titulo} ${i.para_que ?? ""} ${i.version ?? ""}`.toLocaleLowerCase("es").includes(q))
      .sort((a, b) => b.actualizada_en - a.actualizada_en);
  }, [ideas, filtro, busca]);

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

  const cambio = async () => {
    await lectura.recargar();
    alCambiar();
  };

  const vivas = ideas?.filter((i) => !i.descartada) ?? [];
  const cuenta = (f: number) => vivas.filter((i) => i.fase === f).length;
  const abierta = ideas?.find((i) => i.id === elegida) ?? null;
  const esperan = cuenta(2) + cuenta(5);

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Ideas"
        refTitulo={titulo}
        sub={
          ideas
            ? [`${vivas.filter((i) => i.fase < 6).length} en camino`, esperan ? `${esperan} esperan tu decisión` : null, datos?.versionObjetivo ? `meta: ${datos.versionObjetivo}` : null]
                .filter(Boolean)
                .join(" · ")
            : undefined
        }
        acciones={
          <button type="button" className="btn prim" onClick={() => setNueva(true)}>
            <Icono id="mas" />
            Nueva idea
          </button>
        }
      />
      <div className="filtros">
        <input
          type="search"
          className="control buscar-en"
          placeholder="Buscar idea"
          aria-label="Buscar idea"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />
        <Chips<Filtro>
          nombre="Filtrar por fase"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "activas", texto: "En camino" },
            ...[1, 2, 3, 4, 5, 6].map((f) => ({ valor: String(f) as Filtro, texto: fases[f] ?? `Fase ${f}`, cuenta: cuenta(f) })),
            { valor: "descartadas", texto: "Descartadas" },
          ]}
        />
      </div>

      {!ideas ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="las ideas" />
      ) : (
        <div className={abierta ? "tabla-panel con-panel" : "tabla-panel"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <p className="estado-vista t3">{ideas.length === 0 ? "Todavía no hay ideas. Propón la primera con «Nueva idea»." : "Ninguna idea con ese filtro."}</p>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">Ideas, de la que se movió hace menos a la más quieta</caption>
                <thead>
                  <tr>
                    <th scope="col" className="num col-media">
                      N.º
                    </th>
                    <th scope="col">Idea</th>
                    <th scope="col">Fase</th>
                    <th scope="col" className="col-ancha">
                      Capa
                    </th>
                    <th scope="col" className="col-media">
                      Versión
                    </th>
                    <th scope="col" className="cuando">Movida</th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((i) => {
                    const sel = i.id === elegida;
                    return (
                      <tr key={i.id} className={sel ? "sel" : undefined} onClick={() => abrir(i.id)}>
                        <td className="num mono t3 col-media">{i.numero}</td>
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
                            {i.titulo}
                          </button>
                        </th>
                        <td>
                          {i.descartada ? <Etiqueta tono="error">Descartada</Etiqueta> : <Etiqueta tono={TONO_FASE[i.fase]}>{fases[i.fase] ?? i.fase}</Etiqueta>}
                        </td>
                        <td className="t2 col-ancha">{i.capa ? datos!.capas[i.capa] : "—"}</td>
                        <td className="mono t2 col-media">{i.version ?? "—"}</td>
                        <td className="mono t3 cuando">{haceCuanto(i.actualizada_en)}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierta && datos && <DetalleIdea key={abierta.id} idea={abierta} fases={datos.fases} capas={datos.capas} cerrar={cerrar} cambio={cambio} />}
        </div>
      )}
      <NuevaIdea abierto={nueva} cambiar={setNueva} hecha={cambio} />
    </div>
  );
}

function DetalleIdea({
  idea,
  fases,
  capas,
  cerrar,
  cambio,
}: {
  idea: Idea;
  fases: string[];
  capas: string[];
  cerrar: () => void;
  cambio: () => Promise<void>;
}) {
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const [hecho, setHecho] = useState("");
  const [destino, setDestino] = useState("");
  const [descartando, setDescartando] = useState(false);
  const idMover = useId();
  const idCapa = useId();

  const enviar = async (ruta: string, cuerpo: unknown, aviso: string) => {
    setOcupado(true);
    setError("");
    setHecho("");
    try {
      await api.post(ruta, cuerpo);
      await cambio();
      setHecho(aviso);
      setDestino("");
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };
  const mover = (a: number) =>
    enviar(`/ideas/${idea.id}/fase`, { fase: a }, a === 3 ? "Tiene luz verde." : a === 6 ? "Quedó lanzada." : `Pasó a «${fases[a]}».`);

  const viva = !idea.descartada;
  return (
    <PanelDetalle etiqueta={`Idea n.º ${idea.numero}`} titulo={idea.titulo} alCerrar={cerrar}>
      <div className="etiquetas">
        {viva ? <Etiqueta tono={TONO_FASE[idea.fase]}>{fases[idea.fase]}</Etiqueta> : <Etiqueta tono="error">Descartada</Etiqueta>}
        {idea.capa ? <Etiqueta>{capas[idea.capa]}</Etiqueta> : null}
        {idea.version && <Etiqueta>{idea.version}</Etiqueta>}
      </div>

      {viva && (idea.fase === 2 || idea.fase === 5) && (
        <div className="espera">
          <b>{idea.fase === 2 ? "Espera tu luz verde" : "Probada: espera que la lances"}</b>
          <p className="t2">
            {idea.fase === 2
              ? "Con la luz verde pasa a ejecución y una sesión la puede tomar."
              : "Al lanzarla queda como parte de la versión publicada."}
          </p>
          <div className="fila-botones">
            <button type="button" className="btn prim" disabled={ocupado} onClick={() => mover(idea.fase === 2 ? 3 : 6)}>
              {idea.fase === 2 ? "Dar luz verde" : "Lanzar"}
            </button>
          </div>
        </div>
      )}

      {idea.para_que && <p className="texto-largo">{idea.para_que}</p>}

      <dl className="datos-panel">
        <div>
          <dt>Propuso</dt>
          <dd>{idea.autor ?? "—"}</dd>
        </div>
        <div>
          <dt>La lleva</dt>
          <dd>{idea.responsable ?? "Nadie todavía"}</dd>
        </div>
        <div>
          <dt>Creada</dt>
          <dd>{fechaLarga(fechaDe(idea.creada_en))}</dd>
        </div>
        <div>
          <dt>Movida</dt>
          <dd>{haceCuanto(idea.actualizada_en)}</dd>
        </div>
        {idea.enlace && (
          <div>
            <dt>Enlace</dt>
            <dd>
              <a className="enlace" href={idea.enlace} target="_blank" rel="noopener noreferrer">
                Abrir<span className="solo-lector"> el enlace de la idea (pestaña nueva)</span>
              </a>
            </dd>
          </div>
        )}
      </dl>

      {viva && (
        <section className="acciones-panel" aria-labelledby="t-mover">
          <h3 id="t-mover">Mover y ordenar</h3>
          <div className="campo-linea">
            <label htmlFor={idMover}>Fase</label>
            <select id={idMover} className="control" value={destino} disabled={ocupado} onChange={(e) => setDestino(e.target.value)}>
              <option value="">Elegir otra fase…</option>
              {fases.map((f, n) =>
                n > 0 && n !== idea.fase ? (
                  <option key={n} value={n}>
                    {n}. {f}
                  </option>
                ) : null,
              )}
            </select>
            <button type="button" className="btn" disabled={ocupado || !destino} onClick={() => mover(Number(destino))}>
              Mover
            </button>
          </div>
          <div className="campo-linea">
            <label htmlFor={idCapa}>Capa</label>
            <select
              id={idCapa}
              className="control"
              value={idea.capa ?? ""}
              disabled={ocupado}
              onChange={(e) => {
                const capa = e.target.value ? Number(e.target.value) : null;
                void enviar(`/ideas/${idea.id}/capa`, { capa }, capa ? `Capa: ${capas[capa]}.` : "Quedó sin capa.");
              }}
            >
              <option value="">Sin capa</option>
              {capas.map((c, n) =>
                n > 0 ? (
                  <option key={n} value={n}>
                    {c}
                  </option>
                ) : null,
              )}
            </select>
          </div>
          <p className="t3 estado-accion" role="status">
            {hecho}
          </p>
          {error && (
            <p className="error-form" role="alert">
              {error}
            </p>
          )}
          <div className="fila-botones">
            <button type="button" className="btn peligro-suave" disabled={ocupado} onClick={() => setDescartando(true)}>
              Descartar
            </button>
          </div>
        </section>
      )}

      <Confirmar
        abierto={descartando}
        cambiar={setDescartando}
        titulo={`¿Descartar «${idea.titulo}»?`}
        texto="Sale del embudo y queda en «Descartadas». Desde la Sala no se puede volver a poner en camino."
        boton="Descartar la idea"
        peligro
        hacer={async () => {
          await api.post(`/ideas/${idea.id}/descartar`);
          await cambio();
        }}
        focoDespues={() => document.getElementById("titulo-panel")}
      />
    </PanelDetalle>
  );
}

function NuevaIdea({ abierto, cambiar, hecha }: { abierto: boolean; cambiar: (v: boolean) => void; hecha: () => Promise<void> }) {
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const [campoMalo, setCampoMalo] = useState<string | null>(null);
  const ids = { titulo: useId(), para: useId(), version: useId(), enlace: useId() };

  const enviar = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const leer = (k: string) => String(f.get(k) ?? "").trim();
    const cuerpo = { titulo: leer("titulo"), paraQue: leer("paraQue"), version: leer("version"), enlace: leer("enlace") };
    if (cuerpo.titulo.length < 4) {
      setCampoMalo("titulo");
      setError("El título necesita al menos 4 letras.");
      return;
    }
    if (cuerpo.enlace && !cuerpo.enlace.startsWith("https://")) {
      setCampoMalo("enlace");
      setError("El enlace debe empezar por https://");
      return;
    }
    setOcupado(true);
    setError("");
    setCampoMalo(null);
    try {
      await api.post("/ideas", cuerpo);
      await hecha();
      cambiar(false);
    } catch (err) {
      setError(mensajeDe(err));
    } finally {
      setOcupado(false);
    }
  };

  return (
    <Dialog.Root
      open={abierto}
      onOpenChange={(v) => {
        if (ocupado) return;
        setError("");
        setCampoMalo(null);
        cambiar(v);
      }}
    >
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="dialogo" initialFocus={primerCampo}>
          <div className="dialogo-cab">
            <Dialog.Title>Nueva idea</Dialog.Title>
            <Dialog.Close className="boton-icono" aria-label="Cerrar">
              <Icono id="cerrar" />
            </Dialog.Close>
          </div>
          <Dialog.Description className="t2">Entra en la fase «Idea». Después se plantea y espera tu luz verde.</Dialog.Description>
          <form className="formulario" onSubmit={enviar} noValidate>
            <div className="campo-form">
              <label htmlFor={ids.titulo}>Título</label>
              <input id={ids.titulo} name="titulo" className="control" maxLength={120} required aria-invalid={campoMalo === "titulo"} autoComplete="off" />
            </div>
            <div className="campo-form">
              <label htmlFor={ids.para}>Para qué sirve</label>
              <textarea id={ids.para} name="paraQue" className="control area" maxLength={600} rows={4} />
            </div>
            <div className="dos-campos">
              <div className="campo-form">
                <label htmlFor={ids.version}>Versión (si ya tiene)</label>
                <input id={ids.version} name="version" className="control mono" maxLength={16} placeholder="2.2.0" autoComplete="off" />
              </div>
              <div className="campo-form">
                <label htmlFor={ids.enlace}>Enlace (opcional)</label>
                <input id={ids.enlace} name="enlace" type="url" className="control" maxLength={300} placeholder="https://" aria-invalid={campoMalo === "enlace"} />
              </div>
            </div>
            {error && (
              <p className="error-form" role="alert">
                {error}
              </p>
            )}
            <div className="fila-botones fin">
              <Dialog.Close className="btn" disabled={ocupado}>
                Cancelar
              </Dialog.Close>
              <button type="submit" className="btn prim" disabled={ocupado}>
                {ocupado ? "Guardando…" : "Guardar la idea"}
              </button>
            </div>
          </form>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
