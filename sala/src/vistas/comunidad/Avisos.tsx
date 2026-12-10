import { Tabs } from "@base-ui/react/tabs";
import { useId, useRef, useState, type RefObject } from "react";
import { ErrorApi, api, type Aviso, type DatosAvisos, type EstadoAviso, type TextoApp, type TipoAviso } from "../../datos/api";
import { diaYHora, fechaDe, haceCuanto, msDeColombia } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Chips, Confirmar, DialogoForm, Estado, Etiqueta } from "../comun";

// 2.2.0 · Canal de avisos (ficha docs/versiones/2.2.0/ficha-tecnica.md §3). CG escribe un aviso y la app lo muestra
// arriba en Inicio (y, si se pide, con una notificación), sin sacar APK. También cambia textos de la app.
// El servidor (equipo/src/avisos.js) vuelve a revisar todo; aquí se valida antes para decir qué corregir.

const TIPOS: Record<TipoAviso, string> = { novedad: "Novedad", evento: "Evento", concurso: "Concurso", actualizacion: "Actualización" };
const ESTADOS: Record<EstadoAviso, [string, string]> = {
  vigente: ["Al aire", "ok"],
  programado: ["Programado", "info"],
  vencido: ["Terminó", ""],
  retirado: ["Retirado", ""],
};
const PANTALLAS: Record<string, string> = {
  aguinaldo: "El Aguinaldo",
  actualizar: "Actualizar la app",
  bandas: "Bandas",
  "mixed-editor": "Mixed Editor",
  ajustes: "Ajustes",
};
// Los textos que la app sabe pedir. «hoy» es lo que dice la 2.1.2 (archivo y línea, para no inventar).
const TEXTOS_APP: { clave: string; que: string; hoy: string }[] = [
  { clave: "aguinaldo-tope-amigos", que: "Cuando alguien invita a un amigo y ya llegó al tope de la ronda", hoy: "No se pudo. Inténtalo de nuevo." },
  { clave: "aguinaldo-escucha", que: "La línea que explica las luces por escuchar", hoy: "Escuchar también suma: 1 luz cada 10 minutos, hasta 30 al día." },
  { clave: "aguinaldo-saldo", que: "La línea del saldo por amigos", hoy: "Y aparte, tu saldo: 6.000 por cada amigo que prende su luz, hasta 200.000. Lo cobra todo el que junte 5 amigos o más." },
  { clave: "aguinaldo-ya-cobras", que: "Lo que ve quien ya juntó sus 5 amigos", hoy: "¡Ya lo cobras! Te lo entregamos al terminar el concurso, llegues o no a la final. Sigue sumando hasta 200.000." },
];

const MENSAJES_AVISO: Record<string, string> = {
  titulo: "El título va en una línea, de 1 a 60 letras.",
  texto: "El texto va de 1 a 280 letras.",
  tipo: "Elige el tipo de aviso.",
  enlace: "El enlace solo puede ir a una página de lifemusic.app (con https) o a una pantalla de la app.",
  para: "El número de versión es un entero (la 2.1.2 es la 37).",
  fechas: "Revisa las fechas.",
  desde: "El inicio va desde ahora y hasta dentro de 60 días.",
  hasta: "El final va después del inicio y en el futuro; un aviso dura máximo 90 días.",
  clave: "La app no conoce ese texto.",
};
const mensajeAviso = (e: unknown) => (e instanceof ErrorApi && MENSAJES_AVISO[e.codigo]) || mensajeDe(e);

const horaCol = new Intl.DateTimeFormat("en-GB", { timeZone: "America/Bogota", hour: "2-digit", minute: "2-digit", hourCycle: "h23" });
const paraTexto = (p: string) => (p === "todos" ? "Todos" : p === "concurso" ? "Quienes están en el Aguinaldo" : `Desde la versión nº ${p.slice(6)}`);
const enlaceTexto = (e: string | null) => (!e ? null : e.startsWith("pantalla:") ? `Abre ${PANTALLAS[e.slice(9)] ?? e.slice(9)}` : e.replace(/^https:\/\//, ""));

export function Avisos({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const datos = useDatos<DatosAvisos>("/avisos", 2 * 60_000);
  const [creando, setCreando] = useState(false);
  const [hecho, setHecho] = useState("");
  const alAire = datos.datos?.avisos.filter((a) => a.estado === "vigente").length ?? 0;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Avisos de la app"
        refTitulo={titulo}
        sub={datos.datos ? `${alAire === 1 ? "1 aviso" : `${alAire} avisos`} al aire · los teléfonos lo ven en hasta ${Math.round(datos.datos.vidaCache / 60)} minutos` : undefined}
        acciones={
          <button type="button" className="btn prim" id="nuevo-aviso" onClick={() => setCreando(true)}>
            Nuevo aviso
          </button>
        }
      />
      <p className="t3 nota-vista">
        La app de hoy (2.1.2) todavía no lee avisos: los muestra desde la versión que traiga el receptor. Lo que publiques ahora queda listo para
        cuando salga.
      </p>
      <p className="t3 estado-accion" role="status">
        {hecho}
      </p>
      {!datos.datos ? (
        <Estado error={datos.error} recargar={datos.recargar} que="los avisos" />
      ) : (
        <Tabs.Root defaultValue="avisos" className="caja tarjeta">
          <Tabs.List className="pestanas" aria-label="Qué ver">
            <Tabs.Tab value="avisos" className="pestana">
              Avisos
            </Tabs.Tab>
            <Tabs.Tab value="textos" className="pestana">
              Textos de la app
            </Tabs.Tab>
          </Tabs.List>
          <Tabs.Panel value="avisos">
            <ListaAvisos lista={datos.datos.avisos} recargar={datos.recargar} avisar={setHecho} />
          </Tabs.Panel>
          <Tabs.Panel value="textos">
            <TextosApp textos={datos.datos.textos} recargar={datos.recargar} avisar={setHecho} />
          </Tabs.Panel>
        </Tabs.Root>
      )}
      <NuevoAviso
        abierto={creando}
        cambiar={setCreando}
        publicado={async (t) => {
          await datos.recargar();
          setHecho(`«${t}» quedó publicado.`);
        }}
      />
    </div>
  );
}

type Filtro = "activos" | "todos";

function ListaAvisos({ lista, recargar, avisar }: { lista: Aviso[]; recargar: () => Promise<void>; avisar: (t: string) => void }) {
  const activos = lista.filter((a) => a.estado === "vigente" || a.estado === "programado");
  const [filtro, setFiltro] = useState<Filtro>(activos.length || !lista.length ? "activos" : "todos");
  const [retirando, setRetirando] = useState<Aviso | null>(null);
  const visibles = filtro === "activos" ? activos : lista;

  return (
    <div className="panel-tabla">
      <div className="filtros">
        <Chips<Filtro>
          nombre="Filtrar avisos"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "activos", texto: "Al aire y programados", cuenta: activos.length },
            { valor: "todos", texto: "Todos" },
          ]}
        />
      </div>
      {visibles.length === 0 ? (
        <p className="estado-vista t3">
          {lista.length === 0 ? "Todavía no hay avisos. Con «Nuevo aviso» escribes el primero y ves cómo queda antes de publicarlo." : "Nada al aire ni programado."}
        </p>
      ) : (
        <ul className="lista-tarjetas">
          {visibles.map((a) => {
            const [estado, tono] = ESTADOS[a.estado];
            return (
              <li key={a.id} id={`aviso-${a.id}`} tabIndex={-1} className={a.estado === "vigente" || a.estado === "programado" ? undefined : "leida"}>
                <div className="lt-cab">
                  <b>{a.titulo}</b>
                  <Etiqueta>{TIPOS[a.tipo]}</Etiqueta>
                  <Etiqueta tono={tono}>{estado}</Etiqueta>
                  {a.notificar && <Etiqueta>Con notificación</Etiqueta>}
                  <span className="t3 lt-cuando">{haceCuanto(a.creado_en)}</span>
                </div>
                <p className="lt-texto aviso-texto">{a.texto}</p>
                <p className="t3 lt-nota">
                  {paraTexto(a.para)} · del {diaYHora(a.desde)} al {diaYHora(a.hasta)}
                  {a.enlace ? ` · ${enlaceTexto(a.enlace)}` : ""}
                </p>
                {(a.estado === "vigente" || a.estado === "programado") && (
                  <div className="fila-botones">
                    <button type="button" className="btn peq" onClick={() => setRetirando(a)}>
                      Retirar<span className="solo-lector"> el aviso «{a.titulo}»</span>
                    </button>
                  </div>
                )}
              </li>
            );
          })}
        </ul>
      )}
      <Confirmar
        abierto={retirando !== null}
        cambiar={(v) => !v && setRetirando(null)}
        titulo={`¿Retirar «${retirando?.titulo ?? ""}»?`}
        texto="Deja de salir en Inicio. Quien ya recibió la notificación la conserva en su teléfono. No se puede volver a poner: tendrías que publicarlo de nuevo."
        boton="Retirar el aviso"
        peligro
        hacer={async () => {
          if (!retirando) return;
          await api.post(`/avisos/${retirando.id}/retirar`);
          await recargar();
          avisar(`«${retirando.titulo}» quedó retirado.`);
        }}
        focoDespues={() => document.getElementById("titulo-seccion")}
      />
    </div>
  );
}

interface Borrador {
  titulo: string;
  texto: string;
  tipo: TipoAviso;
  para: "todos" | "concurso" | "version";
  version: string;
  enlace: string; // "" | pantalla:x | "web"
  web: string;
  empieza: "ya" | "fecha";
  desdeDia: string;
  desdeHora: string;
  hastaDia: string;
  hastaHora: string;
  notificar: boolean;
}

function borradorNuevo(): Borrador {
  const ahora = Date.now();
  return {
    titulo: "",
    texto: "",
    tipo: "novedad",
    para: "todos",
    version: "",
    enlace: "",
    web: "https://lifemusic.app/",
    empieza: "ya",
    desdeDia: fechaDe(ahora),
    desdeHora: horaCol.format(ahora + 3600_000),
    hastaDia: fechaDe(ahora + 3 * 86400_000),
    hastaHora: "23:59",
    notificar: false,
  };
}

function NuevoAviso({ abierto, cambiar, publicado }: { abierto: boolean; cambiar: (v: boolean) => void; publicado: (titulo: string) => Promise<void> }) {
  const [b, setB] = useState<Borrador>(borradorNuevo);
  const campoTitulo = useRef<HTMLInputElement>(null);
  const poner = <K extends keyof Borrador>(k: K, v: Borrador[K]) => setB((x) => ({ ...x, [k]: v }));
  const id = useId();
  const ids = (n: string) => `${id}-${n}`;
  const enlace = b.enlace === "web" ? b.web.trim() : b.enlace;

  return (
    <DialogoForm
      abierto={abierto}
      cambiar={(v) => {
        if (v) setB(borradorNuevo());
        cambiar(v);
      }}
      titulo="Nuevo aviso"
      descripcion="Sale arriba en Inicio con una X para cerrarlo; quien lo cierra no lo vuelve a ver."
      boton="Publicar"
      focoInicial={campoTitulo}
      enviar={async () => {
        const titulo = b.titulo.trim();
        const texto = b.texto.trim();
        if (!titulo || titulo.length > 60) return MENSAJES_AVISO.titulo;
        if (!texto || texto.length > 280) return MENSAJES_AVISO.texto;
        if (b.para === "version" && !/^\d{1,4}$/.test(b.version.trim())) return MENSAJES_AVISO.para;
        if (b.enlace === "web" && !/^https:\/\/(www\.)?lifemusic\.app(\/|$)/.test(enlace)) return MENSAJES_AVISO.enlace;
        const desde = b.empieza === "ya" ? undefined : msDeColombia(b.desdeDia, b.desdeHora);
        const hasta = msDeColombia(b.hastaDia, b.hastaHora);
        if ((desde !== undefined && Number.isNaN(desde)) || Number.isNaN(hasta)) return MENSAJES_AVISO.fechas;
        if (hasta <= (desde ?? Date.now())) return MENSAJES_AVISO.hasta;
        try {
          await api.post("/avisos", {
            titulo,
            texto,
            tipo: b.tipo,
            enlace: enlace || undefined,
            para: b.para === "version" ? `desde:${+b.version}` : b.para,
            desde,
            hasta,
            notificar: b.notificar,
          });
        } catch (e) {
          return mensajeAviso(e);
        }
        await publicado(titulo);
        window.requestAnimationFrame(() => document.getElementById("titulo-seccion")?.focus());
      }}
    >
      <div className="campo-form">
        <label htmlFor={ids("titulo")}>Título</label>
        <input ref={campoTitulo} id={ids("titulo")} className="control" maxLength={60} value={b.titulo} onChange={(e) => poner("titulo", e.target.value)} aria-describedby={ids("titulo-ayuda")} autoComplete="off" />
        <span className="ayuda" id={ids("titulo-ayuda")}>
          {b.titulo.trim().length} de 60
        </span>
      </div>
      <div className="campo-form">
        <label htmlFor={ids("texto")}>Texto</label>
        <textarea id={ids("texto")} className="control area" maxLength={280} rows={3} value={b.texto} onChange={(e) => poner("texto", e.target.value)} aria-describedby={ids("texto-ayuda")} />
        <span className="ayuda" id={ids("texto-ayuda")}>
          {b.texto.trim().length} de 280
        </span>
      </div>
      <div className="dos-campos">
        <div className="campo-form">
          <label htmlFor={ids("tipo")}>Tipo</label>
          <select id={ids("tipo")} className="control" value={b.tipo} onChange={(e) => poner("tipo", e.target.value as TipoAviso)}>
            {Object.entries(TIPOS).map(([v, t]) => (
              <option key={v} value={v}>
                {t}
              </option>
            ))}
          </select>
        </div>
        <div className="campo-form">
          <label htmlFor={ids("para")}>Para quién</label>
          <select id={ids("para")} className="control" value={b.para} onChange={(e) => poner("para", e.target.value as Borrador["para"])}>
            <option value="todos">Todos</option>
            <option value="concurso">Quienes están en el Aguinaldo</option>
            <option value="version">Desde una versión</option>
          </select>
        </div>
      </div>
      {b.para === "version" && (
        <div className="campo-form">
          <label htmlFor={ids("version")}>Número de versión</label>
          <input id={ids("version")} className="control" inputMode="numeric" value={b.version} onChange={(e) => poner("version", e.target.value)} aria-describedby={ids("version-ayuda")} autoComplete="off" />
          <span className="ayuda" id={ids("version-ayuda")}>
            El número interno: la 2.1.2 es la 37. Lo ven esa versión y las que vienen.
          </span>
        </div>
      )}
      <div className="campo-form">
        <label htmlFor={ids("enlace")}>Botón del aviso</label>
        <select id={ids("enlace")} className="control" value={b.enlace} onChange={(e) => poner("enlace", e.target.value)}>
          <option value="">Sin botón</option>
          {Object.entries(PANTALLAS).map(([v, t]) => (
            <option key={v} value={`pantalla:${v}`}>
              Abre {t}
            </option>
          ))}
          <option value="web">Abre una página de lifemusic.app</option>
        </select>
      </div>
      {b.enlace === "web" && (
        <div className="campo-form">
          <label htmlFor={ids("web")}>Dirección</label>
          <input id={ids("web")} className="control" inputMode="url" value={b.web} onChange={(e) => poner("web", e.target.value)} autoComplete="off" />
        </div>
      )}
      <div className="campo-form">
        <label htmlFor={ids("empieza")}>Empieza</label>
        <select id={ids("empieza")} className="control" value={b.empieza} onChange={(e) => poner("empieza", e.target.value as Borrador["empieza"])}>
          <option value="ya">Apenas lo publique</option>
          <option value="fecha">En una fecha</option>
        </select>
      </div>
      {b.empieza === "fecha" && (
        <div className="campo-form">
          <span className="etiqueta-campo" id={ids("desde-et")}>
            Empieza el (hora de Colombia)
          </span>
          <div className="fecha-hora" role="group" aria-labelledby={ids("desde-et")}>
            <input className="control" type="date" aria-label="Día en que empieza" value={b.desdeDia} onChange={(e) => poner("desdeDia", e.target.value)} />
            <input className="control" type="time" aria-label="Hora en que empieza" value={b.desdeHora} onChange={(e) => poner("desdeHora", e.target.value)} />
          </div>
        </div>
      )}
      <div className="campo-form">
        <span className="etiqueta-campo" id={ids("hasta-et")}>
          Termina (hora de Colombia)
        </span>
        <div className="fecha-hora" role="group" aria-labelledby={ids("hasta-et")}>
          <input className="control" type="date" aria-label="Día en que termina" value={b.hastaDia} onChange={(e) => poner("hastaDia", e.target.value)} />
          <input className="control" type="time" aria-label="Hora en que termina" value={b.hastaHora} onChange={(e) => poner("hastaHora", e.target.value)} />
        </div>
      </div>
      <label className="casilla">
        <input type="checkbox" checked={b.notificar} onChange={(e) => poner("notificar", e.target.checked)} />
        <span>Mandar también una notificación (una sola vez por teléfono; se puede silenciar en «Avisos de Life Music»).</span>
      </label>
      <VistaPrevia b={b} />
    </DialogoForm>
  );
}

/** Cómo se verá: la tarjeta de Inicio y, si va, la notificación. Es una aproximación; el diseño final de la app lo hace Diseño. */
function VistaPrevia({ b }: { b: Borrador }) {
  const titulo = b.titulo.trim() || "El título del aviso";
  const texto = b.texto.trim() || "Aquí va el texto, hasta 280 letras.";
  const boton = b.enlace === "web" ? "Abrir" : b.enlace ? (PANTALLAS[b.enlace.slice(9)] ?? "Abrir") : null;
  return (
    <section className="aviso-previa" aria-label="Vista previa">
      <span className="t3 aviso-previa-et">Así se verá en Inicio</span>
      <div className="aviso-tarjeta">
        <div className="aviso-tarjeta-cab">
          <span className="aviso-tipo">{TIPOS[b.tipo]}</span>
          <span className="aviso-x" aria-hidden="true">
            ×
          </span>
        </div>
        <b>{titulo}</b>
        <p>{texto}</p>
        {boton && <span className="aviso-boton">{boton}</span>}
      </div>
      {b.notificar && (
        <>
          <span className="t3 aviso-previa-et">Y la notificación</span>
          <div className="aviso-noti">
            <span className="t3">Life Music · ahora</span>
            <b>{titulo}</b>
            <p>{texto}</p>
          </div>
        </>
      )}
    </section>
  );
}

function TextosApp({ textos, recargar, avisar }: { textos: TextoApp[]; recargar: () => Promise<void>; avisar: (t: string) => void }) {
  const [editando, setEditando] = useState<string | null>(null);
  const [devolviendo, setDevolviendo] = useState<string | null>(null);
  const [valor, setValor] = useState("");
  const ultima = useRef("");
  const id = useId();
  const actual = (clave: string) => textos.find((t) => t.clave === clave) ?? null;
  const conocido = TEXTOS_APP.find((t) => t.clave === editando);

  return (
    <div className="panel-tabla">
      <p className="t3 nota-vista entrada-lista">Cambian lo que dice la app sin sacar APK. Si no pones nada, la app usa su texto de siempre.</p>
      <ul className="lista-tarjetas">
        {TEXTOS_APP.map((t) => {
          const puesto = actual(t.clave);
          return (
            <li key={t.clave} id={`texto-${t.clave}`} tabIndex={-1}>
              <div className="lt-cab">
                <b>{t.que}</b>
                {puesto ? <Etiqueta tono="info">Cambiado</Etiqueta> : <Etiqueta>El de siempre</Etiqueta>}
                {puesto && <span className="t3 lt-cuando">{haceCuanto(puesto.cambiado_en)}</span>}
              </div>
              <p className="lt-texto aviso-texto">{puesto ? puesto.texto : t.hoy}</p>
              {puesto && <p className="t3 lt-nota">El de siempre: «{t.hoy}»</p>}
              <div className="fila-botones">
                <button
                  type="button"
                  className="btn peq"
                  onClick={() => {
                    setValor(puesto ? puesto.texto : t.hoy);
                    setEditando(t.clave);
                  }}
                >
                  Cambiar<span className="solo-lector">: {t.que}</span>
                </button>
                {puesto && (
                  <button type="button" className="btn peq" onClick={() => setDevolviendo(t.clave)}>
                    Volver al de siempre<span className="solo-lector">: {t.que}</span>
                  </button>
                )}
              </div>
            </li>
          );
        })}
      </ul>
      <DialogoForm
        abierto={editando !== null}
        cambiar={(v) => !v && setEditando(null)}
        titulo="Cambiar el texto"
        descripcion={conocido?.que}
        boton="Guardar"
        enviar={async () => {
          const t = valor.trim();
          if (!t || t.length > 400) return "El texto va de 1 a 400 letras.";
          const clave = editando;
          if (!clave) return;
          try {
            await api.post("/textos-app", { clave, texto: t });
          } catch (e) {
            return mensajeAviso(e);
          }
          await recargar();
          avisar("Texto guardado. Los teléfonos lo ven en hasta 5 minutos.");
          window.requestAnimationFrame(() => document.getElementById(`texto-${clave}`)?.focus());
        }}
      >
        <div className="campo-form">
          <label htmlFor={`${id}-texto`}>Texto nuevo</label>
          <textarea id={`${id}-texto`} className="control area" maxLength={400} rows={4} value={valor} onChange={(e) => setValor(e.target.value)} />
        </div>
      </DialogoForm>
      <Confirmar
        abierto={devolviendo !== null}
        cambiar={(v) => !v && setDevolviendo(null)}
        titulo="¿Volver al texto de siempre?"
        texto={`La app vuelve a decir: «${TEXTOS_APP.find((t) => t.clave === devolviendo)?.hoy ?? ""}»`}
        boton="Volver al de siempre"
        hacer={async () => {
          const clave = devolviendo;
          if (!clave) return;
          ultima.current = clave;
          await api.post("/textos-app", { clave, texto: "" });
          await recargar();
          avisar("La app vuelve a su texto de siempre.");
        }}
        focoDespues={() => document.getElementById(`texto-${ultima.current}`)}
      />
    </div>
  );
}
