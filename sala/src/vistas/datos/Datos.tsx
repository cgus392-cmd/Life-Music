import { useEffect, useRef, useState, type RefObject } from "react";
import { api, type DatosLegal, type SolicitudDatos } from "../../datos/api";
import { diaLargoYHora, elDia, fechaLarga, haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Confirmar, DialogoForm, Estado, Etiqueta, leerElegida } from "../comun";
import { ESTADO_PERSONA, conPunto, numeroPase } from "../equipo/piezas";

// Solicitudes y política (bloque 6): lo que la Ley 1581 le pide a CG como responsable. Las solicitudes de datos del
// equipo con su plazo (15 días hábiles para un reclamo), quién responde por los datos y qué versión de la política
// aceptó cada persona y cuándo. Todo sale del servidor (GET /legal); aquí no se borra nada.

const QUE_PIDE: Record<SolicitudDatos["tipo"], string> = {
  corregir: "pide corregir sus datos",
  borrar: "pide que se borren sus datos",
};

/** Días de calendario entre dos fechas AAAA-MM-DD (b − a). */
const diasEntre = (a: string, b: string) => Math.round((Date.parse(`${b}T12:00:00Z`) - Date.parse(`${a}T12:00:00Z`)) / 86_400_000);

export function Datos({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar: () => void }) {
  const lectura = useDatos<DatosLegal>("/legal", 5 * 60_000);
  const d = lectura.datos;
  const recargar = async () => {
    await lectura.recargar();
    alCambiar();
  };
  const abiertas = d?.solicitudes.filter((s) => !s.respondida_en) ?? [];

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Solicitudes y política"
        refTitulo={titulo}
        sub={d ? (abiertas.length === 0 ? "Ninguna solicitud abierta" : abiertas.length === 1 ? "1 solicitud abierta" : `${abiertas.length} solicitudes abiertas`) : undefined}
      />
      {!d ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="las solicitudes y la política" />
      ) : (
        <div className="rejilla-datos">
          <Solicitudes d={d} recargar={recargar} />
          <div className="columna-equipo">
            <Responsable d={d} recargar={recargar} />
            <Politica d={d} />
          </div>
          <Aceptaciones d={d} />
        </div>
      )}
    </div>
  );
}

function Solicitudes({ d, recargar }: { d: DatosLegal; recargar: () => Promise<void> }) {
  const [respondiendo, setRespondiendo] = useState<SolicitudDatos | null>(null);
  const [aviso, setAviso] = useState("");
  const elegida = useRef(leerElegida());
  const abiertas = d.solicitudes.filter((s) => !s.respondida_en);
  const respondidas = d.solicitudes.filter((s) => s.respondida_en);

  // Desde «Necesita tu decisión» llega con ?f=<id>: se lleva la solicitud a la vista.
  useEffect(() => {
    const id = elegida.current;
    if (id) document.getElementById(`sol-${id}`)?.scrollIntoView({ block: "center" });
  }, []);

  const plazo = (s: SolicitudDatos): [string, string] => {
    const faltan = diasEntre(d.hoy, s.vence);
    if (faltan < 0) return [`Venció el ${fechaLarga(s.vence)}`, "error"];
    if (faltan === 0) return ["Vence hoy", "error"];
    if (faltan <= 4) return [`Vence el ${fechaLarga(s.vence)}`, "aviso"];
    return [`Vence el ${fechaLarga(s.vence)}`, ""];
  };

  return (
    <section className="caja tarjeta" aria-labelledby="t-solicitudes">
      <div className="tarjeta-cab apilada">
        <h2 id="t-solicitudes" tabIndex={-1}>
          Solicitudes de datos
        </h2>
        <span className="t3 sub">Contesta por escrito desde tu correo antes del plazo y después márcala aquí.</span>
      </div>
      <div className="sep" />
      {abiertas.length === 0 ? (
        <p className="caja-vacia t3">
          {respondidas.length
            ? "No hay solicitudes abiertas. Cuando alguien pida algo desde «Tus datos», llega aquí con su plazo."
            : "Nadie ha pedido corregir ni borrar sus datos. Cuando alguien lo pida desde «Tus datos», llega aquí con su plazo."}
        </p>
      ) : (
        <ul className="lista-decisiones">
          {abiertas.map((s) => {
            const [texto, tono] = plazo(s);
            return (
              <li key={s.id} id={`sol-${s.id}`} className={elegida.current === s.id ? "resaltada" : undefined}>
                <div className="decision-texto">
                  <b>
                    {s.persona} {QUE_PIDE[s.tipo]}
                  </b>
                  {s.detalle && <span className="cita">«{s.detalle}»</span>}
                  <span className="t3">
                    Llegó {elDia(s.creada_en)} · <span className={tono === "error" ? "plazo vencido" : tono === "aviso" ? "plazo cerca" : "plazo"}>{texto}</span>
                  </span>
                </div>
                <button type="button" className="btn peq prim" onClick={() => setRespondiendo(s)}>
                  Ya respondí<span className="solo-lector"> a {s.persona}</span>
                </button>
              </li>
            );
          })}
        </ul>
      )}
      <p className="t3 estado-accion pie-lista" role="status">
        {aviso}
      </p>
      {respondidas.length > 0 && (
        <details className="respondidas">
          <summary>
            Respondidas ({respondidas.length})
          </summary>
          <ul className="lista-simple">
            {respondidas.map((s) => {
              const tarde = diasEntre(s.vence, new Date(s.respondida_en!).toLocaleDateString("en-CA", { timeZone: "America/Bogota" }));
              return (
                <li key={s.id}>
                  <b>
                    {s.persona} {QUE_PIDE[s.tipo]}
                  </b>
                  <span className="t3 dato-sub">
                    Llegó {elDia(s.creada_en)} · respondida el {diaLargoYHora(s.respondida_en!)}
                    {tarde > 0 ? ` · ${tarde === 1 ? "1 día" : `${tarde} días`} después del plazo` : " · a tiempo"}
                  </span>
                </li>
              );
            })}
          </ul>
        </details>
      )}
      <Confirmar
        abierto={respondiendo !== null}
        cambiar={(v) => !v && setRespondiendo(null)}
        titulo="Marcar como respondida"
        texto={
          <>
            Hazlo solo si ya le contestaste por escrito a {respondiendo?.persona ?? ""}. Queda la fecha de hoy como prueba de la respuesta y no se
            puede deshacer.
          </>
        }
        boton="Marcar como respondida"
        focoDespues={() => document.getElementById("t-solicitudes")}
        hacer={async () => {
          if (!respondiendo) return;
          await api.post(`/solicitudes/${respondiendo.id}/responder`);
          await recargar();
          setAviso(`La solicitud de ${respondiendo.persona} quedó respondida.`);
        }}
      />
    </section>
  );
}

function Responsable({ d, recargar }: { d: DatosLegal; recargar: () => Promise<void> }) {
  const [editando, setEditando] = useState(false);
  const [aviso, setAviso] = useState("");
  const nombre = useRef<HTMLInputElement>(null);
  const r = d.responsable;
  return (
    <section className="caja tarjeta" aria-labelledby="t-responsable">
      <div className="tarjeta-cab">
        <h2 id="t-responsable">Responsable de los datos</h2>
        <button type="button" className="btn peq" onClick={() => setEditando(true)}>
          Editar<span className="solo-lector"> el responsable</span>
        </button>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo">
        <dl className="datos-panel">
          <div>
            <dt>Nombre</dt>
            <dd>{r.nombre || "Falta"}</dd>
          </div>
          <div>
            <dt>Ciudad</dt>
            <dd>{r.ciudad ? `${r.ciudad}, Colombia` : "Falta"}</dd>
          </div>
          <div>
            <dt>Correo</dt>
            <dd>{r.correo || "Falta"}</dd>
          </div>
        </dl>
        <p className="t3 nota-tarjeta">Sale en la política de datos y en cada acta. Es a donde escribe el equipo para cualquier asunto de datos.</p>
        <p className="t3 estado-accion" role="status">
          {aviso}
        </p>
      </div>
      <DialogoForm
        abierto={editando}
        cambiar={setEditando}
        titulo="Responsable de los datos"
        descripcion="El cambio se ve enseguida en la política. Las actas ya firmadas guardan el texto con que se firmaron."
        boton="Guardar"
        focoInicial={nombre}
        enviar={async (f) => {
          const v = (k: string) => String(f.get(k) ?? "").trim();
          if (v("nombre").length < 3) return "Escribe el nombre completo.";
          if (v("ciudad").length < 2) return "Escribe la ciudad.";
          if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(v("correo"))) return "Revisa el correo.";
          await api.post("/responsable", { nombre: v("nombre"), ciudad: v("ciudad"), correo: v("correo") });
          await recargar();
          setAviso("Responsable actualizado.");
        }}
      >
        <div className="campo-form">
          <label htmlFor="r-nombre">Nombre</label>
          <input ref={nombre} id="r-nombre" name="nombre" className="control" maxLength={100} defaultValue={r.nombre} autoComplete="name" />
        </div>
        <div className="campo-form">
          <label htmlFor="r-ciudad">Ciudad</label>
          <input id="r-ciudad" name="ciudad" className="control" maxLength={60} defaultValue={r.ciudad} autoComplete="address-level2" />
        </div>
        <div className="campo-form">
          <label htmlFor="r-correo">Correo de contacto</label>
          <input id="r-correo" name="correo" type="email" className="control" maxLength={120} defaultValue={r.correo} autoComplete="email" />
        </div>
      </DialogoForm>
    </section>
  );
}

function Politica({ d }: { d: DatosLegal }) {
  const p = d.politica;
  const meses = p.retencionMeses === 12 ? "un año" : `${p.retencionMeses} meses`;
  return (
    <section className="caja tarjeta" aria-labelledby="t-politica">
      <div className="tarjeta-cab">
        <h2 id="t-politica">Política de datos</h2>
        <a className="btn peq" href="/equipo/politica" target="_blank" rel="noopener">
          Leer<span className="solo-lector"> la política (se abre en otra pestaña)</span>
        </a>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo">
        <dl className="datos-panel">
          <div>
            <dt>Versión vigente</dt>
            <dd>
              {p.version}
              {p.desde && <span className="t3 dato-sub">desde el {`${fechaLarga(p.desde)} de ${p.desde.slice(0, 4)}`}</span>}
            </dd>
          </div>
          <div>
            <dt>Se guardan</dt>
            <dd>Mientras dure el cargo y {meses} después</dd>
          </div>
          <div>
            <dt>Respuesta</dt>
            <dd>Consultas en 10 días hábiles; reclamos en 15</dd>
          </div>
        </dl>
        {p.version < 2 && (
          <p className="t3 nota-tarjeta">
            {conPunto("La Sala nueva ya trae el texto de la versión 2. Se enciende el día del cambio de Sala, y entonces el equipo la acepta de nuevo")}
          </p>
        )}
      </div>
    </section>
  );
}

function Aceptaciones({ d }: { d: DatosLegal }) {
  const vigente = d.politica.version;
  return (
    <section className="caja tarjeta ancho-completo" aria-labelledby="t-aceptaciones">
      <div className="tarjeta-cab apilada">
        <h2 id="t-aceptaciones">Quién aceptó la política</h2>
        <span className="t3 sub">Cada aceptación queda con su versión, la fecha y el aparato. Es la prueba de la autorización.</span>
      </div>
      {d.personas.length === 0 ? (
        <p className="caja-vacia t3">Todavía nadie del equipo ha entrado.</p>
      ) : (
        <div className="tabla-marco sin-borde">
          <table className="tabla">
            <caption className="solo-lector">Aceptaciones de la política de datos por persona</caption>
            <thead>
              <tr>
                <th scope="col">Persona</th>
                <th scope="col">Aceptó</th>
                <th scope="col" className="col-media">
                  Cuándo
                </th>
                <th scope="col" className="col-ancha">
                  Antes
                </th>
              </tr>
            </thead>
            <tbody>
              {d.personas.map((p) => {
                const [ultima, ...antes] = p.aceptaciones;
                const [estado] = ESTADO_PERSONA[p.estado] ?? [p.estado];
                return (
                  <tr key={p.id}>
                    <th scope="row">
                      {p.nombre}
                      <span className="t3 fila-sub">
                        <span className="mono">Nº {numeroPase(p.numero)}</span> · {estado}
                      </span>
                    </th>
                    <td>
                      {!ultima ? (
                        <Etiqueta tono="error">Sin aceptar</Etiqueta>
                      ) : p.estado === "terminada" ? (
                        <Etiqueta>Versión {ultima.version}</Etiqueta>
                      ) : ultima.version >= vigente ? (
                        <Etiqueta tono="ok">Versión {ultima.version}</Etiqueta>
                      ) : (
                        <Etiqueta tono="aviso">Versión {ultima.version} · falta la {vigente}</Etiqueta>
                      )}
                    </td>
                    <td className="t3 col-media">
                      {ultima ? (
                        <>
                          {diaLargoYHora(ultima.en)}
                          {ultima.aparato && <span className="dato-sub">{ultima.aparato}</span>}
                        </>
                      ) : (
                        "—"
                      )}
                    </td>
                    <td className="t3 col-ancha">
                      {antes.length ? antes.map((a) => `versión ${a.version}, ${haceCuanto(a.en)}`).join(" · ") : "—"}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
