import { Tabs } from "@base-ui/react/tabs";
import { useCallback, useId, useMemo, useState, type RefObject } from "react";
import { api, type Aguinaldo as DatosAguinaldo, type Invitacion, type Participante } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { diaYHora, elDia, haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Premios } from "./Premios";
import {
  CabeceraVista,
  Chips,
  Confirmar,
  DialogoForm,
  enfocarFila,
  Estado,
  Etiqueta,
  guardarElegida,
  leerElegida,
  msDeUtc,
  PanelDetalle,
} from "../comun";

// El Aguinaldo (bloque 4): las luces de la comunidad contra la meta, las etapas, los participantes y las
// invitaciones, con las acciones de CG (subir luces, regalar, descalificar, devolver, anular, borrar el ensayo).
// Es el concurso en vivo: cada acción pregunta antes y dice exactamente qué pasa.
// Operaciones ve el tablero sin datos personales (GET /aguinaldo/tablero, Ley 1581).

const ETAPA: Record<string, string> = { inscripcion: "Inscripción", ronda1: "Ronda 1", semifinal: "Semifinal", final: "Final" };
const nombreEtapa = (id: string | null) => (id ? ETAPA[id] ?? id : "Fuera de fechas");
// Las reglas de comunidad/src/concurso.js: 6.000 pesos por amigo, tope de 200.000, se cobra desde 5 amigos.
const SALDO_POR_AMIGO = 6000;
const SALDO_TOPE = 200000;
const AMIGOS_PARA_COBRAR = 5;

type FiltroGente = "juego" | "fuera" | "todos";
type FiltroInv = "todas" | "prendidas" | "camino" | "regalos" | "anuladas";

export function Aguinaldo({ titulo, duenio }: { titulo: RefObject<HTMLHeadingElement | null>; duenio: boolean }) {
  const lectura = useDatos<DatosAguinaldo>(duenio ? "/aguinaldo" : "/aguinaldo/tablero", 60_000);
  const a = lectura.datos;
  const enJuego = a?.participantes.filter((p) => !p.descalificado).length ?? 0;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Aguinaldo"
        refTitulo={titulo}
        sub={a ? `${nombreEtapa(a.actual)} · ${enJuego === 1 ? "1 en juego" : `${cifra(enJuego)} en juego`}${a.ensayo ? " · ensayo" : ""}` : undefined}
      />
      {!a ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="el Aguinaldo" />
      ) : (
        <>
          <div className="rejilla-agui">
            <CajaLuces a={a} duenio={duenio} recargar={lectura.recargar} />
            <CajaEtapas a={a} />
          </div>
          {duenio && a.actual === null && !a.ensayo && <Premios />}
          {duenio ? (
            <Tabs.Root defaultValue="gente" className="caja tarjeta">
              <Tabs.List className="pestanas" aria-label="Qué mirar del concurso">
                <Tabs.Tab value="gente" className="pestana">
                  Participantes · {cifra(a.participantes.length)}
                </Tabs.Tab>
                <Tabs.Tab value="invitaciones" className="pestana">
                  Invitaciones · {cifra(a.invitaciones?.length ?? 0)}
                </Tabs.Tab>
              </Tabs.List>
              <Tabs.Panel value="gente">
                <Participantes a={a} recargar={lectura.recargar} />
              </Tabs.Panel>
              <Tabs.Panel value="invitaciones">
                <Invitaciones lista={a.invitaciones ?? []} recargar={lectura.recargar} />
              </Tabs.Panel>
            </Tabs.Root>
          ) : (
            <section className="caja tarjeta" aria-labelledby="t-tablero">
              <div className="tarjeta-cab">
                <h2 id="t-tablero">Tablero</h2>
                <span className="t3">Solo apodos y luces: lo mismo que ve la gente en la app.</span>
              </div>
              <TablaGente lista={a.participantes} />
            </section>
          )}
          {duenio && a.ensayo && <BorrarEnsayo recargar={lectura.recargar} />}
        </>
      )}
    </div>
  );
}

// ── Luces contra la meta ──────────────────────────────────────────────────────

function CajaLuces({ a, duenio, recargar }: { a: DatosAguinaldo; duenio: boolean; recargar: () => Promise<void> }) {
  const [nuevo, setNuevo] = useState("");
  const [preguntando, setPreguntando] = useState(false);
  const [aviso, setAviso] = useState("");
  const [malo, setMalo] = useState("");
  const idCampo = useId();
  const parte = Math.min(1, a.lucesPublicas / a.meta);
  const manuales = a.luces ?? 0;
  const valor = Number(nuevo);

  const pedir = () => {
    setAviso("");
    if (!/^\d+$/.test(nuevo) || valor > 100000) return setMalo("Escribe un número entero, sin puntos ni comas.");
    if (valor <= manuales) return setMalo(`Las luces solo suben: escribe un número mayor que ${cifra(manuales)}.`);
    setMalo("");
    setPreguntando(true);
  };

  return (
    <section className="caja tarjeta" aria-labelledby="t-luces">
      <div className="tarjeta-cab apilada">
        <h2 id="t-luces">Luces de la comunidad</h2>
        <span className="t3 sub">Lo que muestra la guirnalda de la app</span>
      </div>
      <div className="sep" />
      <div className="meta-cuerpo">
        <div className="meta-cifras">
          <span className="cifra-grande">{cifra(a.lucesPublicas)}</span>
          <span className="t3">de {cifra(a.meta)} luces</span>
        </div>
        <div className="meta-barra" aria-hidden="true">
          <span style={{ width: `${parte * 100}%` }} />
        </div>
        <span className="solo-lector">{parte >= 1 ? "Meta cumplida." : `El ${Math.floor(parte * 100)} % de la meta.`}</span>
        {duenio && (
          <p className="t3 meta-texto">
            La app muestra el mayor entre las luces que pones tú ({cifra(manuales)}) y las descargas de GitHub.
          </p>
        )}
      </div>
      {duenio && (
        <>
          <div className="sep" />
          <div className="subir-luces">
            <label htmlFor={idCampo}>Subir las luces a</label>
            <input
              id={idCampo}
              className="control"
              inputMode="numeric"
              autoComplete="off"
              placeholder={String(manuales + 1)}
              value={nuevo}
              aria-invalid={malo ? true : undefined}
              aria-describedby={`${idCampo}-ayuda`}
              onChange={(e) => {
                setNuevo(e.target.value.trim());
                setMalo("");
              }}
              onKeyDown={(e) => e.key === "Enter" && pedir()}
            />
            <button type="button" className="btn" onClick={pedir}>
              Subir
            </button>
            <p id={`${idCampo}-ayuda`} className={malo ? "error-form" : "t3 ayuda"} role={malo ? "alert" : undefined}>
              {malo || "Solo suben: no se pueden bajar desde la Sala."}
            </p>
            <p className="t3 estado-accion" role="status">
              {aviso}
            </p>
          </div>
          <Confirmar
            abierto={preguntando}
            cambiar={setPreguntando}
            titulo={`¿Subir las luces a ${cifra(valor)}?`}
            texto={`Pasan de ${cifra(manuales)} a ${cifra(valor)} y la guirnalda de la app lo muestra en unos minutos. Después no se pueden bajar.`}
            boton="Subir las luces"
            hacer={async () => {
              await api.post("/aguinaldo/luces", { valor });
              await recargar();
              setNuevo("");
              setAviso(`Listo: las luces quedaron en ${cifra(valor)}.`);
            }}
          />
        </>
      )}
    </section>
  );
}

function CajaEtapas({ a }: { a: DatosAguinaldo }) {
  const ahora = Date.now();
  return (
    <section className="caja tarjeta" aria-labelledby="t-etapas">
      <div className="tarjeta-cab apilada">
        <h2 id="t-etapas">Etapas</h2>
        <span className="t3 sub">Desde la semifinal la tabla se oculta en la app</span>
      </div>
      <div className="sep" />
      <ol className="etapas">
        {a.etapas.map((e) => {
          const desde = Date.parse(e.desde);
          const hasta = Date.parse(e.hasta);
          const estado = ahora >= hasta ? ["Terminó", ""] : ahora >= desde ? ["En curso", "ok"] : ["Viene", "info"];
          return (
            <li key={e.id} className={e.id === a.actual ? "actual" : undefined} aria-current={e.id === a.actual ? "step" : undefined}>
              <div>
                <b>{nombreEtapa(e.id)}</b>
                <span className="t3">
                  {diaYHora(desde)} → {diaYHora(hasta)}
                </span>
              </div>
              <Etiqueta tono={estado[1]}>{estado[0] === "Viene" ? `Empieza ${elDia(desde, ahora)}` : estado[0]}</Etiqueta>
            </li>
          );
        })}
      </ol>
    </section>
  );
}

// ── Participantes ─────────────────────────────────────────────────────────────

const esPadrino = (p: Participante) => !!p.padrino;
const saldo = (p: Participante) => Math.min(SALDO_POR_AMIGO * p.activos, SALDO_TOPE);

/** El puesto entre los que compiten (sin los de fuera ni los padrinos de iPhone, que no compiten). */
function puestos(lista: Participante[]): Map<string, number> {
  const m = new Map<string, number>();
  let n = 0;
  for (const p of [...lista].sort((x, y) => y.puntos - x.puntos)) if (!p.descalificado && !esPadrino(p)) m.set(p.id, ++n);
  return m;
}

function EstadoGente({ p }: { p: Participante }) {
  if (p.descalificado) return <Etiqueta tono="error">Fuera</Etiqueta>;
  if (esPadrino(p)) return <Etiqueta>Padrino</Etiqueta>;
  return <Etiqueta tono="ok">En juego</Etiqueta>;
}

/** La tabla sin acciones (Operaciones). */
function TablaGente({ lista }: { lista: Participante[] }) {
  const puesto = useMemo(() => puestos(lista), [lista]);
  if (lista.length === 0) return <p className="caja-vacia t3">Todavía no hay nadie inscrito.</p>;
  return (
    <div className="tabla-marco sin-borde">
      <table className="tabla">
        <caption className="solo-lector">Participantes del Aguinaldo, por luces</caption>
        <thead>
          <tr>
            <th scope="col" className="num">
              Puesto
            </th>
            <th scope="col">Apodo</th>
            <th scope="col" className="num">
              Luces
            </th>
            <th scope="col" className="num">
              Amigos
            </th>
            <th scope="col">Estado</th>
          </tr>
        </thead>
        <tbody>
          {lista.map((p) => (
            <tr key={p.id}>
              <td className="num mono t3">{puesto.get(p.id) ?? "—"}</td>
              <th scope="row">{p.apodo}</th>
              <td className="num cifra-tabla">{cifra(p.puntos)}</td>
              <td className="num cifra-tabla">{cifra(p.activos)}</td>
              <td>
                <EstadoGente p={p} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Participantes({ a, recargar }: { a: DatosAguinaldo; recargar: () => Promise<void> }) {
  const [filtro, setFiltro] = useState<FiltroGente>("juego");
  const [busca, setBusca] = useState("");
  const [elegida, setElegida] = useState<string | null>(leerElegida);
  const lista = a.participantes;
  const puesto = useMemo(() => puestos(lista), [lista]);

  const visibles = useMemo(() => {
    const q = busca.trim().toLocaleLowerCase("es");
    return lista
      .filter((p) => (filtro === "todos" ? true : filtro === "fuera" ? !!p.descalificado : !p.descalificado))
      .filter((p) => !q || `${p.apodo} ${p.codigo ?? ""} ${p.nombre ?? ""}`.toLocaleLowerCase("es").includes(q));
  }, [lista, filtro, busca]);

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
  const abierta = lista.find((p) => p.id === elegida) ?? null;
  const fuera = lista.filter((p) => p.descalificado).length;

  return (
    <div className="panel-tabla">
      <div className="filtros">
        <input
          type="search"
          className="control buscar-en"
          placeholder="Buscar apodo, código o nombre"
          aria-label="Buscar participante"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
        />
        <Chips<FiltroGente>
          nombre="Filtrar participantes"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "juego", texto: "En juego", cuenta: lista.length - fuera },
            { valor: "fuera", texto: "Fuera", cuenta: fuera },
            { valor: "todos", texto: "Todos" },
          ]}
        />
      </div>
      {lista.length === 0 ? (
        <p className="estado-vista t3">Cuando alguien se inscriba desde la app, aparece aquí con su apodo, sus luces y sus amigos.</p>
      ) : (
        <div className={abierta ? "tabla-panel en-caja con-panel" : "tabla-panel en-caja"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <p className="estado-vista t3">Nadie con ese filtro.</p>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">Participantes del Aguinaldo, por luces</caption>
                <thead>
                  <tr>
                    <th scope="col" className="num col-media">
                      Puesto
                    </th>
                    <th scope="col">Apodo</th>
                    <th scope="col" className="num">
                      Luces
                    </th>
                    <th scope="col" className="num col-media">
                      Amigos
                    </th>
                    <th scope="col">Estado</th>
                    <th scope="col" className="cuando col-ancha">
                      Inscripción
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((p) => {
                    const sel = p.id === elegida;
                    return (
                      <tr key={p.id} className={sel ? "sel" : undefined} onClick={() => abrir(p.id)}>
                        <td className="num mono t3 col-media">{puesto.get(p.id) ?? "—"}</td>
                        <th scope="row">
                          <button
                            type="button"
                            id={`fila-${p.id}`}
                            className="fila-boton"
                            aria-expanded={sel}
                            onClick={(e) => {
                              e.stopPropagation();
                              abrir(p.id);
                            }}
                          >
                            {p.apodo}
                          </button>
                        </th>
                        <td className="num cifra-tabla">{cifra(p.puntos)}</td>
                        <td className="num cifra-tabla col-media">{cifra(p.activos)}</td>
                        <td>
                          <EstadoGente p={p} />
                        </td>
                        <td className="mono t3 cuando col-ancha">{p.inscrito_en ? diaYHora(msDeUtc(p.inscrito_en)) : "—"}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierta && (
            <DetalleParticipante key={abierta.id} p={abierta} puesto={puesto.get(abierta.id) ?? null} cerrar={cerrar} recargar={recargar} />
          )}
        </div>
      )}
    </div>
  );
}

function DetalleParticipante({
  p,
  puesto,
  cerrar,
  recargar,
}: {
  p: Participante;
  puesto: number | null;
  cerrar: () => void;
  recargar: () => Promise<void>;
}) {
  const [regalando, setRegalando] = useState(false);
  const [sacando, setSacando] = useState(false);
  const [devolviendo, setDevolviendo] = useState(false);
  const [hecho, setHecho] = useState("");
  const ids = { luces: useId(), amigos: useId(), motivoR: useId(), motivoD: useId() };
  const padrino = esPadrino(p);
  const faltan = Math.max(0, AMIGOS_PARA_COBRAR - p.activos);
  const alPanel = () => document.getElementById("titulo-panel");

  return (
    <PanelDetalle etiqueta={puesto ? `Participante · puesto ${puesto}` : "Participante"} titulo={p.apodo} alCerrar={cerrar}>
      <div className="etiquetas">
        <EstadoGente p={p} />
        <Etiqueta>{cifra(p.puntos)} luces</Etiqueta>
        <Etiqueta>{p.activos === 1 ? "1 amigo" : `${cifra(p.activos)} amigos`}</Etiqueta>
      </div>

      {!!p.descalificado && (
        <div className="espera error">
          <b>Fuera del concurso</b>
          {p.motivo && <p className="t2">Motivo: {p.motivo}</p>}
        </div>
      )}

      <dl className="datos-panel">
        <div>
          <dt>Nombre</dt>
          <dd>{p.nombre ?? "—"}</dd>
        </div>
        <div>
          <dt>Correo</dt>
          <dd>{p.correo ?? "—"}</dd>
        </div>
        <div>
          <dt>Código</dt>
          <dd className="mono">{p.codigo ?? "—"}</dd>
        </div>
        <div>
          <dt>Amigos</dt>
          <dd>
            {cifra(p.activos)} con la luz prendida{p.espera ? ` · ${cifra(p.espera)} en camino` : ""}
          </dd>
        </div>
        <div>
          <dt>Saldo</dt>
          <dd>
            {padrino
              ? "Padrino de iPhone: no compite ni cobra saldo"
              : `${cifra(saldo(p))} pesos · ${faltan === 0 ? "lo cobra: tiene 5 amigos o más" : `le ${faltan === 1 ? "falta 1 amigo" : `faltan ${faltan} amigos`} para cobrarlo`}`}
          </dd>
        </div>
        {p.inscrito_en && (
          <div>
            <dt>Inscripción</dt>
            <dd>{haceCuanto(msDeUtc(p.inscrito_en))}</dd>
          </div>
        )}
      </dl>
      <p className="t3 nota-vista">Nombre, correo y motivo solo los ves tú. En la app sale el apodo.</p>

      <div className="acciones-panel">
        <p className="t3 estado-accion" role="status">
          {hecho}
        </p>
        <div className="fila-botones">
          {p.descalificado ? (
            <button type="button" className="btn" onClick={() => setDevolviendo(true)}>
              Devolver al concurso
            </button>
          ) : (
            <>
              <button type="button" className="btn" onClick={() => setRegalando(true)}>
                Regalar luces o amigos
              </button>
              <button type="button" className="btn peligro-suave" onClick={() => setSacando(true)}>
                Descalificar
              </button>
            </>
          )}
        </div>
      </div>

      <DialogoForm
        abierto={regalando}
        cambiar={setRegalando}
        titulo={`Regalarle a ${p.apodo}`}
        descripcion={
          padrino
            ? "Es padrino de iPhone: los amigos de regalo le prenden luces, pero no compite ni cobra saldo."
            : "Cada amigo de regalo cuenta como uno de verdad: 50 luces, 6.000 pesos de saldo que pagas tú y suma para los 5 amigos. Las luces de bono quedan para todo el concurso."
        }
        boton="Regalar"
        enviar={async (f) => {
          const luces = Number(f.get("luces") || 0);
          const amigos = Number(f.get("amigos") || 0);
          const motivo = String(f.get("motivo") ?? "").trim();
          if (!Number.isInteger(luces) || !Number.isInteger(amigos) || luces < 0 || luces > 1000 || amigos < 0 || amigos > 10 || luces + amigos === 0)
            return "Pon entre 1 y 1.000 luces o entre 1 y 10 amigos.";
          if (motivo.length < 3) return "Escribe el motivo (al menos 3 letras).";
          await api.post(`/aguinaldo/participantes/${p.id}/regalo`, { luces, amigos, motivo });
          await recargar();
          const que = [luces ? `${cifra(luces)} luces` : "", amigos ? (amigos === 1 ? "1 amigo" : `${amigos} amigos`) : ""].filter(Boolean).join(" y ");
          setHecho(`Listo: le regalaste ${que}.`);
        }}
      >
        <div className="dos-campos">
          <div className="campo-form">
            <label htmlFor={ids.luces}>Luces de bono</label>
            <input id={ids.luces} name="luces" className="control" inputMode="numeric" defaultValue="0" autoComplete="off" />
          </div>
          <div className="campo-form">
            <label htmlFor={ids.amigos}>Amigos de regalo</label>
            <input id={ids.amigos} name="amigos" className="control" inputMode="numeric" defaultValue="0" autoComplete="off" />
          </div>
        </div>
        <div className="campo-form">
          <label htmlFor={ids.motivoR}>Motivo (solo lo ves tú)</label>
          <textarea id={ids.motivoR} name="motivo" className="control area" maxLength={200} rows={3} />
        </div>
      </DialogoForm>

      <DialogoForm
        abierto={sacando}
        cambiar={setSacando}
        titulo={`¿Descalificar a ${p.apodo}?`}
        descripcion="Sale de la tabla y deja de sumar. Puedes devolverlo después; sus luces se conservan."
        boton="Descalificar"
        peligro
        enviar={async (f) => {
          const motivo = String(f.get("motivo") ?? "").trim();
          if (motivo.length < 3) return "Escribe el motivo (al menos 3 letras).";
          await api.post(`/aguinaldo/participantes/${p.id}/descalificar`, { motivo });
          await recargar();
          setHecho("Quedó fuera del concurso.");
          window.requestAnimationFrame(() => alPanel()?.focus());
        }}
      >
        <div className="campo-form">
          <label htmlFor={ids.motivoD}>Motivo (solo lo ves tú)</label>
          <textarea id={ids.motivoD} name="motivo" className="control area" maxLength={200} rows={3} />
        </div>
      </DialogoForm>

      <Confirmar
        abierto={devolviendo}
        cambiar={setDevolviendo}
        titulo={`¿Devolver a ${p.apodo} al concurso?`}
        texto="Vuelve a la tabla con las luces que tenía y sigue sumando desde ya."
        boton="Devolver al concurso"
        hacer={async () => {
          await api.post(`/aguinaldo/participantes/${p.id}/descalificar`, { devolver: true });
          await recargar();
          setHecho("Volvió al concurso.");
        }}
        focoDespues={alPanel}
      />
    </PanelDetalle>
  );
}

// ── Invitaciones ──────────────────────────────────────────────────────────────

function estadoInv(i: Invitacion): [string, string] {
  if (i.anulada) return ["Anulada", ""];
  if (i.dias === "regalo") return ["Regalo de CG", "info"];
  if (i.activa_en) return ["Luz prendida", "ok"];
  return ["En camino", "aviso"];
}

function Invitaciones({ lista, recargar }: { lista: Invitacion[]; recargar: () => Promise<void> }) {
  const [filtro, setFiltro] = useState<FiltroInv>("todas");
  const [anulando, setAnulando] = useState<Invitacion | null>(null);
  const [hecho, setHecho] = useState("");
  const cuenta = {
    prendidas: lista.filter((i) => !i.anulada && i.activa_en && i.dias !== "regalo").length,
    camino: lista.filter((i) => !i.anulada && !i.activa_en).length,
    regalos: lista.filter((i) => !i.anulada && i.dias === "regalo").length,
    anuladas: lista.filter((i) => i.anulada).length,
  };
  const visibles = lista.filter((i) => {
    if (filtro === "anuladas") return !!i.anulada;
    if (filtro === "todas") return true;
    if (i.anulada) return false;
    if (filtro === "regalos") return i.dias === "regalo";
    if (filtro === "camino") return !i.activa_en;
    return !!i.activa_en && i.dias !== "regalo";
  });

  return (
    <div className="panel-tabla">
      <div className="filtros">
        <Chips<FiltroInv>
          nombre="Filtrar invitaciones"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "todas", texto: "Todas" },
            { valor: "prendidas", texto: "Luz prendida", cuenta: cuenta.prendidas },
            { valor: "camino", texto: "En camino", cuenta: cuenta.camino },
            { valor: "regalos", texto: "Regalos", cuenta: cuenta.regalos },
            { valor: "anuladas", texto: "Anuladas", cuenta: cuenta.anuladas },
          ]}
        />
        <p className="t3 estado-accion" role="status">
          {hecho}
        </p>
      </div>
      {lista.length === 0 ? (
        <p className="estado-vista t3">Cada teléfono nuevo que confirme un código aparece aquí. La luz se prende al confirmar el código.</p>
      ) : visibles.length === 0 ? (
        <p className="estado-vista t3">Ninguna invitación con ese filtro.</p>
      ) : (
        <div className="tabla-marco sin-borde">
          <table className="tabla">
            <caption className="solo-lector">Invitaciones del Aguinaldo, de la más nueva a la más vieja (las 200 últimas)</caption>
            <thead>
              <tr>
                <th scope="col">De</th>
                <th scope="col" className="col-media">
                  Teléfono
                </th>
                <th scope="col">Estado</th>
                <th scope="col" className="cuando">
                  Confirmada
                </th>
                <th scope="col">
                  <span className="solo-lector">Acción</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {visibles.map((i) => {
                const [texto, tono] = estadoInv(i);
                return (
                  <tr key={`${i.aparato}-${i.confirmada_en}`}>
                    <th scope="row">{i.apodo ?? i.codigo}</th>
                    <td className="mono t3 col-media">{i.aparato}</td>
                    <td>
                      <Etiqueta tono={tono}>{texto}</Etiqueta>
                    </td>
                    <td className="mono t3 cuando">{diaYHora(msDeUtc(i.confirmada_en))}</td>
                    <td className="num">
                      {!i.anulada && (
                        <button type="button" className="btn peq" onClick={() => setAnulando(i)}>
                          Anular<span className="solo-lector"> la invitación de {i.apodo ?? i.codigo}</span>
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      <Confirmar
        abierto={anulando !== null}
        cambiar={(v) => !v && setAnulando(null)}
        titulo="¿Anular esta invitación?"
        texto={`Deja de contar para siempre${anulando?.apodo ? ` y, si ya había prendido su luz, a ${anulando.apodo} se le quitan sus 50 luces` : ""}. Úsalo con teléfonos repetidos o emuladores.`}
        boton="Anular la invitación"
        peligro
        hacer={async () => {
          if (!anulando) return;
          await api.post(`/aguinaldo/invitaciones/${anulando.aparato}/anular`);
          await recargar();
          setHecho("Invitación anulada.");
        }}
        focoDespues={() => document.getElementById("titulo-seccion")}
      />
    </div>
  );
}

function BorrarEnsayo({ recargar }: { recargar: () => Promise<void> }) {
  const [preguntando, setPreguntando] = useState(false);
  return (
    <section className="caja tarjeta zona-peligro" aria-labelledby="t-ensayo">
      <div className="tarjeta-cab apilada">
        <h2 id="t-ensayo">Ensayo de probadores</h2>
        <span className="t3 sub">Borra inscripciones, puntos, minutos e invitaciones del ensayo. Las fechas no cambian.</span>
      </div>
      <div className="tarjeta-pie">
        <button type="button" className="btn peligro-suave" onClick={() => setPreguntando(true)}>
          Borrar el ensayo
        </button>
      </div>
      <Confirmar
        abierto={preguntando}
        cambiar={setPreguntando}
        titulo="¿Borrar el ensayo del Aguinaldo?"
        texto="Se borran todas las inscripciones, puntos, minutos e invitaciones del ensayo. No se puede deshacer. Solo funciona antes de que empiece el concurso de verdad."
        boton="Borrar el ensayo"
        peligro
        hacer={async () => {
          await api.post("/aguinaldo/ensayo/borrar");
          await recargar();
        }}
        focoDespues={() => document.getElementById("titulo-seccion")}
      />
    </section>
  );
}
