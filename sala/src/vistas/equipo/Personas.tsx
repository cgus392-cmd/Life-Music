import { Dialog } from "@base-ui/react/dialog";
import { useCallback, useMemo, useState, type RefObject } from "react";
import { api, type PaseImpreso, type PersonaEquipo, type Produccion } from "../../datos/api";
import { diaLargoYHora, fechaLarga, haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { Enlace } from "../../marco/Marco";
import { Icono } from "../../marca/Icono";
import { BASE } from "../../rutas";
import { NotasEquipo } from "./NotasEquipo";
import { CabeceraVista, Chips, Confirmar, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";
import {
  Contrafirmar,
  diasDeTrabajo,
  ESTADO_PERSONA,
  estadoActa,
  horaDeJornada,
  jornadaDe,
  numeroPase,
  TarjetaPase,
  VerActa,
} from "./piezas";

// Personas (bloque 5): la hoja de llamado del equipo. Cada fila abre a la derecha su ficha con la jornada, el acta y
// lo que CG puede hacer: pausar, reanudar, imprimir un pase nuevo o cortar el acceso. Quien decide es el servidor.

type Filtro = "vigentes" | "terminadas" | "todas";

const ES_VIGENTE = (p: PersonaEquipo) => p.estado !== "terminada";

export function Personas({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar: () => void }) {
  const lectura = useDatos<Produccion>("/produccion", 2 * 60_000);
  const [filtro, setFiltro] = useState<Filtro>("vigentes");
  const [elegida, setElegida] = useState<string | null>(leerElegida);

  const datos = lectura.datos;
  const personas = datos?.personas ?? null;
  const visibles = useMemo(
    () => (personas ?? []).filter((p) => filtro === "todas" || (filtro === "vigentes" ? ES_VIGENTE(p) : !ES_VIGENTE(p))),
    [personas, filtro],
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
    alCambiar();
  };

  const abierta = personas?.find((p) => p.id === elegida) ?? null;
  const enEquipo = personas?.filter((p) => ES_VIGENTE(p) && p.estado !== "invitada").length ?? 0;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Personas"
        refTitulo={titulo}
        sub={
          datos
            ? `${enEquipo} en el equipo · ${datos.vacantes} ${datos.vacantes === 1 ? "vacante" : "vacantes"}${enEquipo > datos.vacantes ? " (pasaste el cupo)" : ""}`
            : undefined
        }
        acciones={
          <Enlace a={`${BASE}pases`} className="btn peq">
            Imprimir un pase
          </Enlace>
        }
      />
      <div className="filtros">
        <Chips<Filtro>
          nombre="Qué personas ver"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "vigentes", texto: "En el equipo", cuenta: personas?.filter(ES_VIGENTE).length ?? 0 },
            { valor: "terminadas", texto: "Terminadas", cuenta: personas?.filter((p) => !ES_VIGENTE(p)).length ?? 0 },
            { valor: "todas", texto: "Todas" },
          ]}
        />
      </div>

      {!personas || !datos ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="el equipo" />
      ) : (
        <div className={abierta ? "tabla-panel con-panel" : "tabla-panel"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <div className="estado-vista">
                <p className="t3">
                  {personas.length === 0
                    ? "Nadie en el equipo todavía. Imprime el primer pase y mándale el enlace a la persona: cuando lo use, aparece aquí."
                    : "Nadie con ese filtro."}
                </p>
              </div>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">El equipo, por número de pase</caption>
                <thead>
                  <tr>
                    <th scope="col">Persona</th>
                    <th scope="col">Estado</th>
                    <th scope="col" className="col-ancha">
                      Ahora
                    </th>
                    <th scope="col" className="col-media">
                      Acta
                    </th>
                    <th scope="col" className="cuando">
                      Visto
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((p) => {
                    const [estado, tonoEstado] = ESTADO_PERSONA[p.estado] ?? [p.estado, ""];
                    const [ahora] = jornadaDe(p);
                    const [acta, tonoActa] = estadoActa(p);
                    const sel = p.id === elegida;
                    return (
                      <tr key={p.id} className={sel ? "sel" : undefined} onClick={() => abrir(p.id)}>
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
                            {p.nombre}
                          </button>
                          <span className="t3 fila-sub">
                            <span className="mono">Nº {numeroPase(p.numero)}</span> · {p.cargo}
                          </span>
                        </th>
                        <td>
                          <Etiqueta tono={tonoEstado}>{estado}</Etiqueta>
                        </td>
                        <td className="t2 col-ancha">{ahora}</td>
                        <td className="col-media">
                          <Etiqueta tono={tonoActa}>{acta}</Etiqueta>
                        </td>
                        <td className="t3 cuando">{p.ultimaVez ? haceCuanto(p.ultimaVez) : "Nunca"}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierta && (
            <DetallePersona
              key={abierta.id}
              p={abierta}
              nombreFirma={datos.responsable.nombre || "CG"}
              recargar={recargar}
              cerrar={cerrar}
            />
          )}
        </div>
      )}
      <NotasEquipo />
      <p className="nota-vista t3">
        Pausar deja a la persona en solo lectura. Cortar el acceso cierra todas sus sesiones y no se deshace. La Sala nunca decide quién ve qué: lo
        decide el servidor.
      </p>
    </div>
  );
}

function DetallePersona({
  p,
  nombreFirma,
  recargar,
  cerrar,
}: {
  p: PersonaEquipo;
  nombreFirma: string;
  recargar: () => Promise<void>;
  cerrar: () => void;
}) {
  const [estado, tonoEstado] = ESTADO_PERSONA[p.estado] ?? [p.estado, ""];
  const [ahora, tonoAhora] = jornadaDe(p);
  const [pase, setPase] = useState<PaseImpreso | null>(null);
  const [aviso, setAviso] = useState("");
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const [pregunta, setPregunta] = useState<"pase" | "anular" | "cortar" | null>(null);
  const [viendoActa, setViendoActa] = useState(false);
  const [firmando, setFirmando] = useState(false);
  const [porRetirar, setPorRetirar] = useState<{ plataforma: string; permiso: string | null }[] | null>(null);
  const terminada = p.estado === "terminada";
  const enVigencia = !terminada && p.jornada.motivo !== "antes-de-vigencia" && p.jornada.motivo !== "vigencia-terminada";

  const hacer = async (fn: () => Promise<unknown>, listo: string) => {
    setOcupado(true);
    setError("");
    setAviso("");
    try {
      await fn();
      await recargar();
      setAviso(listo);
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };
  const cambiarEstado = (nuevo: "prueba" | "activa" | "pausa", listo: string) =>
    hacer(() => api.post(`/personas/${p.id}/estado`, { estado: nuevo }), listo);
  const imprimirPase = async () => {
    const r = await api.post<PaseImpreso>(`/personas/${p.id}/pase`);
    setPase(r);
    await recargar();
  };

  return (
    <PanelDetalle etiqueta={`Pase Nº ${numeroPase(p.numero)}`} titulo={p.nombre} alCerrar={cerrar}>
      <div className="etiquetas">
        <Etiqueta tono={tonoEstado}>{estado}</Etiqueta>
        <Etiqueta>{p.cargo}</Etiqueta>
      </div>

      {pase ? (
        <TarjetaPase pase={pase} alListo={() => setPase(null)} />
      ) : (
        <>
          <dl className="datos-panel">
            <div>
              <dt>Ahora</dt>
              <dd>
                <Etiqueta tono={tonoAhora}>{ahora}</Etiqueta>
              </dd>
            </div>
            <div>
              <dt>Vigencia</dt>
              <dd>
                {p.desde && p.hasta ? `Del ${fechaLarga(p.desde)} al ${fechaLarga(p.hasta)}` : "—"}
                {p.diaCargo && enVigencia && (
                  <span className="t3 dato-sub">
                    Día {p.diaCargo.dia} de {p.diaCargo.total}
                  </span>
                )}
              </dd>
            </div>
            <div>
              <dt>Jornada</dt>
              <dd>
                {diasDeTrabajo(p.dias)}, de {horaDeJornada(p.entrada)} a {horaDeJornada(p.salida)}
              </dd>
            </div>
            <div>
              <dt>Aparatos</dt>
              <dd>{p.aparatos === 0 ? "Ninguna sesión abierta" : p.aparatos === 1 ? "1 sesión abierta" : `${p.aparatos} sesiones abiertas`}</dd>
            </div>
            <div>
              <dt>Visto</dt>
              <dd>{p.ultimaVez ? haceCuanto(p.ultimaVez) : "Todavía no ha entrado"}</dd>
            </div>
          </dl>

          <section aria-labelledby="t-acta-persona">
            <h3 id="t-acta-persona">Acta</h3>
            {p.acta ? (
              <div className="bloque-acta">
                <ul className="firmas-lista t2">
                  <li>
                    Folio <span className="mono">{p.acta.folio}</span>
                  </li>
                  <li>Firmó el {diaLargoYHora(p.acta.firmada_en)}</li>
                  <li>{p.acta.contrafirmada_en ? `Tú firmaste el ${diaLargoYHora(p.acta.contrafirmada_en)}` : "Falta tu firma"}</li>
                </ul>
                <div className="fila-botones">
                  {!p.acta.contrafirmada_en && (
                    <button type="button" className="btn peq prim" onClick={() => setFirmando(true)}>
                      Firmar el acta
                    </button>
                  )}
                  <button type="button" className="btn peq" onClick={() => setViendoActa(true)}>
                    Ver el acta
                  </button>
                </div>
              </div>
            ) : p.invitacion ? (
              <div className="bloque-acta">
                <ul className="firmas-lista t2">
                  <li>Tiene un pase sin usar que vence el {diaLargoYHora(p.invitacion.vence_en)}</li>
                  <li>{p.invitacion.vista_en ? `Lo abrió ${haceCuanto(p.invitacion.vista_en)}, pero no ha entrado` : "Todavía no lo abre"}</li>
                </ul>
                {!terminada && (
                  <div className="fila-botones">
                    <button type="button" className="btn peq peligro-suave" onClick={() => setPregunta("anular")}>
                      Anular el pase
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <p className="t3">Sin acta. {p.estado === "invitada" ? "Imprime un pase para que pueda entrar." : "Entró solo con la política de datos."}</p>
            )}
          </section>

          {!terminada && (
            <div className="acciones-panel">
              <div className="fila-botones">
                {p.estado === "prueba" && (
                  <button type="button" className="btn peq" disabled={ocupado} onClick={() => cambiarEstado("activa", `${p.nombre} quedó activa.`)}>
                    Pasar a activa
                  </button>
                )}
                {(p.estado === "prueba" || p.estado === "activa") && (
                  <button
                    type="button"
                    className="btn peq"
                    disabled={ocupado}
                    onClick={() => cambiarEstado("pausa", `${p.nombre} quedó en pausa: solo puede mirar.`)}
                  >
                    Pausar
                  </button>
                )}
                {p.estado === "pausa" && (
                  <button type="button" className="btn peq" disabled={ocupado} onClick={() => cambiarEstado("activa", `${p.nombre} volvió a estar activa.`)}>
                    Reanudar
                  </button>
                )}
                <button
                  type="button"
                  className="btn peq"
                  disabled={ocupado}
                  onClick={() =>
                    p.invitacion ? setPregunta("pase") : hacer(async () => setPase(await api.post<PaseImpreso>(`/personas/${p.id}/pase`)), "")
                  }
                >
                  Pase nuevo
                </button>
                <button type="button" className="btn peq peligro-suave" disabled={ocupado} onClick={() => setPregunta("cortar")}>
                  Cortar acceso
                </button>
              </div>
              <p className="t3 estado-accion" role="status">
                {aviso}
              </p>
              {error && (
                <p className="error-form" role="alert">
                  {error}
                </p>
              )}
            </div>
          )}
        </>
      )}

      <Confirmar
        abierto={pregunta === "pase"}
        cambiar={(v) => !v && setPregunta(null)}
        titulo={`Pase nuevo para ${p.nombre}`}
        texto="El pase que tiene sin usar deja de servir y sale uno nuevo, que se ve una sola vez."
        boton="Imprimir el pase nuevo"
        hacer={imprimirPase}
      />
      <Confirmar
        abierto={pregunta === "anular"}
        cambiar={(v) => !v && setPregunta(null)}
        titulo="Anular este pase"
        texto={`El enlace deja de servir. Si ${p.nombre} todavía tiene que entrar, imprime otro.`}
        boton="Anular el pase"
        peligro
        hacer={async () => {
          if (!p.invitacion) return;
          await api.post(`/invitaciones/${p.invitacion.id}/anular`);
          await recargar();
          setAviso("Pase anulado.");
        }}
      />
      <Confirmar
        abierto={pregunta === "cortar"}
        cambiar={(v) => !v && setPregunta(null)}
        titulo={`Cortar el acceso de ${p.nombre}`}
        texto="Se cierran todas sus sesiones al instante y su pase deja de servir. No se puede deshacer: para volver, necesitaría un pase nuevo como persona nueva."
        boton="Cortar acceso"
        peligro
        focoDespues={() => document.getElementById("titulo-panel")}
        hacer={async () => {
          const r = await api.post<{ accesosPorRetirar: { plataforma: string; permiso: string | null }[] }>(`/personas/${p.id}/cortar`);
          setPorRetirar(r.accesosPorRetirar);
          await recargar();
        }}
      />
      {p.acta && <VerActa id={p.acta.id} abierto={viendoActa} cambiar={setViendoActa} />}
      <Contrafirmar
        acta={p.acta ? { id: p.acta.id, folio: p.acta.folio, nombre: p.nombre } : null}
        abierto={firmando}
        cambiar={setFirmando}
        nombreFirma={nombreFirma}
        alFirmar={async () => {
          await recargar();
          setAviso("Acta completa: ya tiene las dos firmas.");
        }}
        focoDespues={() => document.getElementById("titulo-panel")}
      />
      <AccesosPorRetirar lista={porRetirar} cerrar={() => setPorRetirar(null)} />
    </PanelDetalle>
  );
}

/** Después de cortar: lo que CG tiene que quitar a mano en cada plataforma (GitHub, Cloudflare…). */
function AccesosPorRetirar({ lista, cerrar }: { lista: { plataforma: string; permiso: string | null }[] | null; cerrar: () => void }) {
  return (
    <Dialog.Root open={lista !== null} onOpenChange={(v) => !v && cerrar()}>
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="dialogo">
          <div className="dialogo-cab">
            <Dialog.Title>Acceso cortado</Dialog.Title>
            <Dialog.Close className="boton-icono" aria-label="Cerrar">
              <Icono id="cerrar" />
            </Dialog.Close>
          </div>
          {lista && lista.length > 0 ? (
            <>
              <Dialog.Description className="t2">Sus sesiones ya están cerradas. Ahora retira estos accesos en cada plataforma:</Dialog.Description>
              <ul className="lista-simple">
                {lista.map((a, i) => (
                  <li key={i}>
                    <b>{a.plataforma}</b>
                    {a.permiso && <span className="t3"> · {a.permiso}</span>}
                  </li>
                ))}
              </ul>
            </>
          ) : (
            <Dialog.Description className="t2">No tenía accesos registrados. Sus sesiones ya están cerradas.</Dialog.Description>
          )}
          <div className="fila-botones fin">
            <Dialog.Close className="btn prim">Listo</Dialog.Close>
          </div>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
