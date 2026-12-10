import { Tabs } from "@base-ui/react/tabs";
import { useState, type RefObject } from "react";
import type { Decision, Frente, Monitoreo, Resumen as DatosResumen, TipoDecision } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { conPunto, diasHasta, elDia, fechaCorta, fechaDe, fechaLarga, haceCuanto } from "../../datos/fechas";
import { useDatos, type Lectura } from "../../datos/useDatos";
import { Enlace } from "../../marco/Marco";
import { BASE, SECCIONES } from "../../rutas";
import { ESTADO_FRENTE } from "../comun";
import { Barras, BarrasHorizontales, Linea } from "./Graficos";
import { estadoServicio } from "../sistema/servicios";

// Resumen del dueño (bloque 2 de la ficha). Cuatro cajas, como la propuesta A aprobada:
// Necesita tu decisión · Aguinaldo contra la meta · Actividad (gráfico con pestañas) · Frentes y Servicios.

export interface DatosDecisiones {
  lista: Decision[] | null;
  error: string | null;
  recargar: () => void;
}

const enlaceDe = (seccion: string) => BASE + (SECCIONES.find((s) => s.id === seccion)?.ruta ?? "");
// Los frentes y las ideas abren su panel de detalle directamente (?f=…).
// Frentes, ideas, pagos, solicitudes e incidencias abren su fila con ?f=… (en pagos, el id es el de la persona).
const CON_FILA: TipoDecision[] = ["frente", "idea", "pago", "solicitud", "incidencia"];
const enlaceDeDecision = (d: Decision) => enlaceDe(d.seccion) + (CON_FILA.includes(d.tipo) ? `?f=${encodeURIComponent(d.id)}` : "");

export function Resumen({ titulo, decisiones }: { titulo: RefObject<HTMLHeadingElement | null>; decisiones: DatosDecisiones }) {
  const resumen = useDatos<DatosResumen>("/resumen");
  const monitoreo = useDatos<Monitoreo>("/monitoreo");
  return (
    <div className="resumen">
      <h1 id="titulo-seccion" className="solo-lector" ref={titulo} tabIndex={-1}>
        Resumen
      </h1>
      <CajaDecisiones {...decisiones} />
      <CajaAguinaldo datos={resumen.datos} error={resumen.error} recargar={resumen.recargar} />
      <CajaActividad resumen={resumen} monitoreo={monitoreo} />
      <CajaFrentes frentes={resumen.datos?.frentes ?? null} monitoreo={monitoreo} />
    </div>
  );
}

function Fallo({ recargar, que }: { recargar: () => void; que: string }) {
  return (
    <div className="caja-vacia">
      <p>No se pudo leer {que}.</p>
      <button type="button" className="btn peq" onClick={recargar}>
        Intentar otra vez
      </button>
    </div>
  );
}

// «… a las 1:49 p. m.» ya trae su punto: no se le pone otro.

const Cargando = () => <p className="caja-vacia t3">Cargando…</p>;

// ── Necesita tu decisión ──────────────────────────────────────────────────────

const TIPO: Record<TipoDecision, string> = {
  solicitud: "Datos personales",
  acta: "Acta",
  pago: "Pago de apoyo",
  acceso: "Acceso",
  frente: "Frente",
  idea: "Idea",
  resenas: "Reseñas",
  incidencia: "Incidencia",
};

function CajaDecisiones({ lista, error, recargar }: DatosDecisiones) {
  const n = lista?.length ?? 0;
  return (
    <section className="caja tarjeta decisiones" aria-labelledby="t-decisiones">
      <div className="tarjeta-cab">
        <h2 id="t-decisiones">Necesita tu decisión</h2>
        {lista && <span className={n ? "etq aviso" : "etq ok"}>{n === 0 ? "Al día" : n === 1 ? "1 pendiente" : `${n} pendientes`}</span>}
      </div>
      <div className="sep" />
      {lista === null ? (
        error ? <Fallo recargar={recargar} que="lo que espera tu decisión" /> : <Cargando />
      ) : n === 0 ? (
        <p className="caja-vacia">Nada espera tu decisión. Cuando una sesión o alguien del equipo necesite algo de ti, aparece aquí.</p>
      ) : (
        <ul className="lista-decisiones">
          {lista.map((d) => (
            <li key={`${d.tipo}-${d.id}`}>
              <div className="decision-texto">
                <b>{d.titulo}</b>
                <span className="t3">
                  {[d.de, TIPO[d.tipo], d.detalle].filter(Boolean).join(" · ")}
                  {" · "}
                  <Cuando d={d} />
                </span>
              </div>
              <Enlace a={enlaceDeDecision(d)} className="btn peq prim">
                {d.accion}
                <span className="solo-lector">: {d.titulo}</span>
              </Enlace>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function Cuando({ d }: { d: Decision }) {
  if (!d.vence) return <>{haceCuanto(d.desde)}</>;
  // Plazo de ley (15 días hábiles): a tres días o menos se marca.
  const faltan = diasHasta(Date.parse(`${d.vence}T12:00:00-05:00`));
  const texto = faltan < 0 ? `venció el ${fechaLarga(d.vence)}` : faltan === 0 ? "vence hoy" : `responder antes del ${fechaLarga(d.vence)}`;
  return <span className={faltan <= 3 ? "plazo cerca" : "plazo"}>{texto}</span>;
}

// ── Aguinaldo contra la meta ──────────────────────────────────────────────────

const ETAPA: Record<string, string> = { inscripcion: "Inscripción", ronda1: "Ronda 1", semifinal: "Semifinal", final: "Final" };
const nombreEtapa = (id: string) => ETAPA[id] ?? id;

function CajaAguinaldo({ datos, error, recargar }: { datos: DatosResumen | null; error: string | null; recargar: () => void }) {
  const a = datos?.aguinaldo;
  return (
    <section className="caja tarjeta aguinaldo" aria-labelledby="t-aguinaldo">
      <div className="tarjeta-cab apilada">
        <h2 id="t-aguinaldo">Aguinaldo</h2>
        <span className="t3 sub">Luces de la comunidad contra la meta</span>
      </div>
      <div className="sep" />
      {!datos ? (
        error ? <Fallo recargar={recargar} que="el concurso" /> : <Cargando />
      ) : !a ? (
        <p className="caja-vacia t3">La base de la comunidad no tiene las tablas del concurso.</p>
      ) : (
        <Meta a={a} ahora={datos.hora} />
      )}
    </section>
  );
}

function Meta({ a, ahora }: { a: NonNullable<DatosResumen["aguinaldo"]>; ahora: number }) {
  const parte = Math.min(1, a.luces / a.meta);
  const pct = Math.floor(parte * 100);
  const i = a.etapas.findIndex((e) => e.id === a.actual);
  const primera = a.etapas[0];
  const ultima = a.etapas[a.etapas.length - 1];
  const siguiente = i >= 0 ? a.etapas[i + 1] : primera && ahora < primera.desde ? primera : undefined;
  const gente = a.participantes === 1 ? "1 participante" : `${cifra(a.participantes)} participantes`;

  let texto: string;
  if (i >= 0) {
    texto = `${nombreEtapa(a.actual!)} · ${gente}.`;
    if (siguiente) texto += ` La ${nombreEtapa(siguiente.id).toLowerCase()} empieza ${elDia(siguiente.desde, ahora)}${siguiente.id === "semifinal" ? " y la tabla se oculta" : ""}.`;
    else texto += ` Termina ${elDia(a.etapas[i]!.hasta, ahora)}.`;
  } else if (siguiente) {
    texto = `Empieza ${elDia(siguiente.desde, ahora)}. ${gente} inscritos.`;
  } else {
    texto = ultima ? `Terminó ${elDia(ultima.hasta, ahora)}. ${gente}.` : `${gente}.`;
  }

  // El pie: cuánto falta para lo que sigue.
  let pie = "El concurso terminó";
  const hito = siguiente ?? (i >= 0 ? { id: "fin", desde: a.etapas[i]!.hasta } : null);
  if (hito) {
    const que = hito.id === "fin" ? "Termina" : nombreEtapa(hito.id);
    const d = diasHasta(hito.desde, ahora);
    pie = d <= 0 ? `${que} hoy` : d === 1 ? `${que} mañana` : `${que} en ${d} días`;
  }

  return (
    <>
      <div className="meta-cuerpo">
        <div className="meta-cifras">
          <span className="cifra-grande">{cifra(a.luces)}</span>
          <span className="t3">de {cifra(a.meta)} luces</span>
        </div>
        <div className="meta-barra" aria-hidden="true">
          <span style={{ width: `${parte * 100}%` }} />
        </div>
        <span className="solo-lector">{parte >= 1 ? "Meta cumplida." : `El ${pct} % de la meta.`}</span>
        <p className="t3 meta-texto">{texto}</p>
      </div>
      <div className="sep" />
      <div className="tarjeta-pie">
        <span className="t2">{pie}</span>
        <Enlace a={enlaceDe("aguinaldo")} className="btn peq">
          Abrir<span className="solo-lector"> el Aguinaldo</span>
        </Enlace>
      </div>
    </>
  );
}

// ── Actividad: gráfico con pestañas ───────────────────────────────────────────

function CajaActividad({ resumen: lectura, monitoreo }: { resumen: Lectura<DatosResumen>; monitoreo: Lectura<Monitoreo> }) {
  const [comoTabla, setComoTabla] = useState(false);
  const { datos: resumen, error, recargar } = lectura;
  // Al recargar, lo anterior se queda a media luz (sin parpadeo ni salto).
  // Mientras se recarga queda lo anterior, con su contraste completo (bloque 8: antes se atenuaba al 60 % y el texto
  // gris bajaba de 4,5:1); el lector de pantalla sabe que se está actualizando por aria-busy.
  const ocupado = (l: Lectura<unknown>) => (l.actualizando && l.datos ? true : undefined);
  return (
    <section className="caja tarjeta actividad" aria-labelledby="t-actividad">
      <div className="tarjeta-cab">
        <h2 id="t-actividad">Actividad</h2>
        <button type="button" className="enlace pequeno" onClick={() => setComoTabla((v) => !v)}>
          {comoTabla ? "Ver el gráfico" : "Ver como tabla"}
        </button>
      </div>
      <Tabs.Root defaultValue="descargas">
        <Tabs.List className="pestanas" aria-label="Qué mirar">
          <Tabs.Tab value="descargas" className="pestana">
            Descargas por versión
          </Tabs.Tab>
          <Tabs.Tab value="luces" className="pestana">
            Luces de la comunidad
          </Tabs.Tab>
          <Tabs.Tab value="servicios" className="pestana">
            Respuesta de servicios
          </Tabs.Tab>
        </Tabs.List>
        <Tabs.Panel value="descargas" className="panel" aria-busy={ocupado(lectura)}>
          {!resumen ? error ? <Fallo recargar={recargar} que="las descargas" /> : <Cargando /> : <Descargas r={resumen} comoTabla={comoTabla} />}
        </Tabs.Panel>
        <Tabs.Panel value="luces" className="panel" aria-busy={ocupado(lectura)}>
          {!resumen ? error ? <Fallo recargar={recargar} que="las luces" /> : <Cargando /> : <Luces r={resumen} comoTabla={comoTabla} />}
        </Tabs.Panel>
        <Tabs.Panel value="servicios" className="panel" aria-busy={ocupado(monitoreo)}>
          <Respuesta m={monitoreo} comoTabla={comoTabla} />
        </Tabs.Panel>
      </Tabs.Root>
    </section>
  );
}

/** Las versiones estables, de la más vieja a la más nueva: las 8 últimas en el dibujo, todas en la tabla. */
function Descargas({ r, comoTabla }: { r: DatosResumen; comoTabla: boolean }) {
  if (!r.descargas) return <p className="caja-vacia t3">GitHub no respondió. Se vuelve a intentar en unos minutos.</p>;
  const estables = r.descargas.versiones.filter((v) => !v.prueba && /^v\d/.test(v.tag)).reverse();
  const ultimas = estables.slice(-8);
  const nueva = estables[estables.length - 1];
  const mayor = ultimas.reduce((m, v) => (v.descargas > m.descargas ? v : m), ultimas[0]!);
  const ver = (tag: string) => tag.replace(/^v/, "");
  return (
    <>
      <div className="cifras">
        <div>
          <span className="t3">Total en GitHub</span>
          <b>{cifra(r.descargas.total)}</b>
        </div>
        {nueva && (
          <div>
            <span className="t3">
              {ver(nueva.tag)}, desde el {fechaCorta(fechaDe(Date.parse(nueva.fecha)))}
            </span>
            <b>{cifra(nueva.descargas)}</b>
          </div>
        )}
      </div>
      {r.descargas.vieja && (
        <p className="aviso-dato">{conPunto(`GitHub no respondió: son las cifras de ${haceCuanto(r.descargas.vieja, r.hora)}`)}</p>
      )}
      {nueva && (
        <p className="solo-lector">
          La {ver(nueva.tag)} lleva {cifra(nueva.descargas)} descargas. De las últimas {ultimas.length} versiones, la que más tiene es la {ver(mayor.tag)}, con {cifra(mayor.descargas)}.
        </p>
      )}
      {comoTabla ? (
        <div className="tabla-gemela">
          <table>
            <caption className="solo-lector">Descargas por versión</caption>
            <thead>
              <tr>
                <th scope="col">Versión</th>
                <th scope="col">Publicada</th>
                <th scope="col" className="num">
                  Descargas
                </th>
              </tr>
            </thead>
            <tbody>
              {[...estables].reverse().map((v) => (
                <tr key={v.tag}>
                  <th scope="row" className="mono">
                    {ver(v.tag)}
                  </th>
                  <td>{fechaLarga(fechaDe(Date.parse(v.fecha)))}</td>
                  <td className="num cifra-tabla">{cifra(v.descargas)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <Barras
          nombre="Descargas por versión"
          unidad="descargas"
          barras={ultimas.map((v) => ({ clave: v.tag, etiqueta: ver(v.tag), valor: v.descargas, detalle: `publicada el ${fechaLarga(fechaDe(Date.parse(v.fecha)))}` }))}
        />
      )}
    </>
  );
}

function Luces({ r, comoTabla }: { r: DatosResumen; comoTabla: boolean }) {
  const serie = r.serie.luces;
  const hoy = serie[serie.length - 1];
  const ayer = serie[serie.length - 2];
  const meta = r.aguinaldo?.meta;
  if (serie.length < 2) {
    return (
      <div className="caja-vacia apilada">
        {r.aguinaldo && (
          <div className="cifras">
            <div>
              <span className="t3">Hoy</span>
              <b>{cifra(r.aguinaldo.luces)}</b>
            </div>
          </div>
        )}
        <p className="t2">
          {hoy
            ? `La Sala anota las luces cada hora desde el ${fechaLarga(hoy.fecha)}. La línea aparece desde el segundo día.`
            : "La Sala anota las luces cada hora. La primera lectura llega en menos de una hora."}
        </p>
      </div>
    );
  }
  return (
    <>
      <div className="cifras">
        <div>
          <span className="t3">Hoy</span>
          <b>{cifra(hoy!.valor)}</b>
        </div>
        <div>
          <span className="t3">Desde ayer</span>
          <b>{hoy!.valor - ayer!.valor >= 0 ? "+" : "−"}{cifra(Math.abs(hoy!.valor - ayer!.valor))}</b>
        </div>
      </div>
      {comoTabla ? (
        <div className="tabla-gemela">
          <table>
            <caption className="solo-lector">Luces de la comunidad por día</caption>
            <thead>
              <tr>
                <th scope="col">Día</th>
                <th scope="col" className="num">
                  Luces
                </th>
              </tr>
            </thead>
            <tbody>
              {[...serie].reverse().map((p) => (
                <tr key={p.fecha}>
                  <th scope="row">{fechaLarga(p.fecha)}</th>
                  <td className="num cifra-tabla">{cifra(p.valor)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <Linea
          nombre="Luces de la comunidad por día"
          unidad="luces"
          puntos={serie.map((p) => ({ clave: p.fecha, etiqueta: fechaCorta(p.fecha), valor: p.valor }))}
          referencia={meta ? { valor: meta, texto: `Meta ${cifra(meta)}` } : undefined}
        />
      )}
    </>
  );
}

function Respuesta({ m, comoTabla }: { m: Lectura<Monitoreo>; comoTabla: boolean }) {
  if (!m.datos) return m.error ? <Fallo recargar={m.recargar} que="los servicios" /> : <p className="caja-vacia t3">Midiendo los servicios…</p>;
  const lista = m.datos.servicios;
  return (
    <>
      {comoTabla ? (
        <div className="tabla-gemela">
          <table>
            <caption className="solo-lector">Cuánto tarda cada servicio en responder</caption>
            <thead>
              <tr>
                <th scope="col">Servicio</th>
                <th scope="col" className="num">
                  Respuesta
                </th>
              </tr>
            </thead>
            <tbody>
              {lista.map((s) => (
                <tr key={s.id}>
                  <th scope="row">{s.nombre}</th>
                  <td className="num cifra-tabla">{s.ok && s.ms !== null ? `${cifra(s.ms)} ms` : "No respondió"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <BarrasHorizontales unidad="ms" sinValor="No respondió" filas={lista.map((s) => ({ clave: s.id, nombre: s.nombre, valor: s.ok ? s.ms : null }))} />
      )}
      <div className="panel-pie">
        <span className="t3">Medido {haceCuanto(m.datos.hora)}, desde Cloudflare.</span>
        <button type="button" className="enlace pequeno" onClick={m.recargar} disabled={m.actualizando}>
          {m.actualizando ? "Midiendo…" : "Medir otra vez"}
        </button>
      </div>
    </>
  );
}

// ── Frentes y Servicios ───────────────────────────────────────────────────────



function CajaFrentes({ frentes, monitoreo }: { frentes: Frente[] | null; monitoreo: Lectura<Monitoreo> }) {
  return (
    <section className="caja tarjeta frentes" aria-label="Frentes y servicios">
      <Tabs.Root defaultValue="frentes">
        <Tabs.List className="pestanas sin-titulo" aria-label="Frentes y servicios">
          <Tabs.Tab value="frentes" className="pestana">
            Frentes
          </Tabs.Tab>
          <Tabs.Tab value="servicios" className="pestana">
            Servicios
          </Tabs.Tab>
        </Tabs.List>
        <Tabs.Panel value="frentes">
          {!frentes ? (
            <Cargando />
          ) : frentes.length === 0 ? (
            <p className="caja-vacia t3">Todavía no hay frentes.</p>
          ) : (
            <ul className="filas">
              {frentes.map((f) => {
                const [texto, tono] = ESTADO_FRENTE[f.estado] ?? [f.estado, ""];
                return (
                  <li key={f.id}>
                    <div className="fila-texto">
                      <b>{f.nombre}</b>
                      <span className="t3">{[f.version, haceCuanto(f.actualizado_en)].filter(Boolean).join(" · ")}</span>
                    </div>
                    <span className={`etq ${tono}`.trim()}>{texto}</span>
                  </li>
                );
              })}
            </ul>
          )}
          <div className="tarjeta-pie">
            <Enlace a={enlaceDe("frentes")} className="enlace pequeno">
              Ver los frentes
            </Enlace>
          </div>
        </Tabs.Panel>
        <Tabs.Panel value="servicios">
          {!monitoreo.datos ? (
            monitoreo.error ? <Fallo recargar={monitoreo.recargar} que="los servicios" /> : <p className="caja-vacia t3">Midiendo los servicios…</p>
          ) : (
            <ul className="filas">
              {monitoreo.datos.servicios.map((s) => {
                const [texto, tono] = estadoServicio(s);
                return (
                  <li key={s.id}>
                    <div className="fila-texto">
                      <b>{s.nombre}</b>
                      <span className="t3">{s.detalle}</span>
                    </div>
                    <span className="fila-fin">
                      {s.ok && s.ms !== null && <span className="t3 cifra-tabla">{cifra(s.ms)} ms</span>}
                      <span className={`etq ${tono}`}>{texto}</span>
                    </span>
                  </li>
                );
              })}
            </ul>
          )}
          <div className="tarjeta-pie">
            <Enlace a={enlaceDe("monitoreo")} className="enlace pequeno">
              Ver el monitoreo
            </Enlace>
          </div>
        </Tabs.Panel>
      </Tabs.Root>
    </section>
  );
}
