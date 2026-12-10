import { useRef, useState, type FormEvent, type RefObject } from "react";
import { api, type PaseImpreso, type PersonaEquipo, type Produccion, type Yo } from "../../datos/api";
import { diaLargoYHora, diaYHora, fechaDe, sumarDias } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Confirmar, Estado, Etiqueta } from "../comun";
import { Contrafirmar, numeroPase, TarjetaPase, VerActa } from "./piezas";

// Pases y actas (bloque 5): imprimir el pase de una persona nueva, las actas con sus dos firmas y los pases que
// todavía nadie usa. Arriba, el interruptor que decide si para entrar hay que firmar el acta.

const DIAS = [
  ["1", "L", "lunes"],
  ["2", "M", "martes"],
  ["3", "X", "miércoles"],
  ["4", "J", "jueves"],
  ["5", "V", "viernes"],
] as const;

export function Pases({
  titulo,
  yo,
  recargarYo,
  alCambiar,
}: {
  titulo: RefObject<HTMLHeadingElement | null>;
  yo: Yo;
  recargarYo: () => void;
  alCambiar: () => void;
}) {
  const lectura = useDatos<Produccion>("/produccion", 2 * 60_000);
  const datos = lectura.datos;
  const recargar = async () => {
    await lectura.recargar();
    alCambiar();
  };
  const actas = (datos?.personas ?? []).filter((p) => p.acta);
  const sinUsar = (datos?.personas ?? []).filter((p) => p.invitacion && p.estado !== "terminada");
  const porFirmar = actas.filter((p) => !p.acta?.contrafirmada_en).length;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Pases y actas"
        refTitulo={titulo}
        sub={datos ? `${actas.length} ${actas.length === 1 ? "acta" : "actas"}${porFirmar ? ` · ${porFirmar} por firmar` : ""}` : undefined}
      />
      <Contratacion activa={yo.contratacion} recargarYo={recargarYo} />
      {!datos ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="los pases y las actas" />
      ) : (
        <div className="rejilla-equipo">
          <NuevoPase alImprimir={recargar} />
          <div className="columna-equipo">
            <TablaActas actas={actas} nombreFirma={datos.responsable.nombre || yo.yo.nombre} recargar={recargar} />
            <PasesSinUsar pases={sinUsar} recargar={recargar} />
          </div>
        </div>
      )}
    </div>
  );
}

/** «Pedir el acta al entrar»: con esto prendido, quien entra con un pase firma el acta; apagado, basta la política. */
function Contratacion({ activa, recargarYo }: { activa: boolean; recargarYo: () => void }) {
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const cambiar = async () => {
    setOcupado(true);
    setError("");
    try {
      await api.post("/contratacion", { activa: !activa });
      recargarYo();
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };
  return (
    <section className="caja interruptor-caja" aria-labelledby="t-contratacion">
      <div className="interruptor-texto">
        <h2 id="t-contratacion">Pedir el acta al entrar</h2>
        <p className="t3">
          {activa
            ? "Encendido: quien entra con un pase firma el acta del cargo antes de ver la Sala."
            : "Apagado: para entrar basta aceptar la política de datos."}{" "}
          Las actas ya firmadas siguen valiendo.
        </p>
        {error && (
          <p className="error-form" role="alert">
            {error}
          </p>
        )}
      </div>
      <button
        type="button"
        role="switch"
        className="interruptor"
        aria-checked={activa}
        aria-labelledby="t-contratacion"
        disabled={ocupado}
        onClick={cambiar}
      >
        <span className="interruptor-bola" aria-hidden="true" />
      </button>
    </section>
  );
}

function NuevoPase({ alImprimir }: { alImprimir: () => Promise<void> }) {
  const hoy = fechaDe(Date.now());
  const [pase, setPase] = useState<PaseImpreso | null>(null);
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const [vuelta, setVuelta] = useState(0); // para vaciar el formulario después de imprimir
  const nombre = useRef<HTMLInputElement>(null);

  const enviar = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const dias = f.getAll("dia").map(String);
    const v = (k: string) => String(f.get(k) ?? "").trim();
    if (v("nombre").length < 3) {
      setError("Escribe el nombre completo.");
      nombre.current?.focus();
      return;
    }
    if (!dias.length) {
      setError("Elige al menos un día de lunes a viernes.");
      return;
    }
    setOcupado(true);
    setError("");
    try {
      const r = await api.post<PaseImpreso>("/invitaciones", {
        nombre: v("nombre"),
        rol: v("rol"),
        desde: v("desde"),
        hasta: v("hasta"),
        dias: dias.join(","),
        entrada: v("entrada"),
        salida: v("salida"),
      });
      setPase(r);
      setVuelta((n) => n + 1);
      await alImprimir();
    } catch (err) {
      setError(mensajeDe(err));
    } finally {
      setOcupado(false);
    }
  };

  return (
    <section className="caja tarjeta" aria-labelledby="t-nuevo-pase">
      <div className="tarjeta-cab">
        <h2 id="t-nuevo-pase">{pase ? "Pase impreso" : "Imprimir un pase"}</h2>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo">
        {pase ? (
          <TarjetaPase
            pase={pase}
            alListo={() => {
              setPase(null);
              window.requestAnimationFrame(() => nombre.current?.focus());
            }}
          />
        ) : (
          <form key={vuelta} className="formulario" onSubmit={enviar} noValidate>
            <div className="campo-form">
              <label htmlFor="p-nombre">Nombre</label>
              <input ref={nombre} id="p-nombre" name="nombre" className="control" required minLength={3} maxLength={100} autoComplete="off" placeholder="Nombre y apellido" />
            </div>
            <div className="campo-form">
              <label htmlFor="p-rol">Vacante</label>
              <select id="p-rol" name="rol" className="control" defaultValue="supervisor">
                <option value="supervisor">Supervisor de ejecución</option>
                <option value="operaciones">Operaciones</option>
              </select>
            </div>
            <div className="dos-campos">
              <div className="campo-form">
                <label htmlFor="p-desde">Desde</label>
                <input id="p-desde" name="desde" type="date" className="control" required defaultValue={hoy} />
              </div>
              <div className="campo-form">
                <label htmlFor="p-hasta">Hasta</label>
                <input id="p-hasta" name="hasta" type="date" className="control" required defaultValue={sumarDias(hoy, 59)} />
              </div>
            </div>
            <fieldset className="campo-form dias-elegir">
              <legend className="etiqueta-campo">Días · de lunes a viernes</legend>
              <div className="dias-fila">
                {DIAS.map(([valor, letra, dia]) => (
                  <label key={valor} className="dia">
                    <input type="checkbox" name="dia" value={valor} defaultChecked aria-label={dia} />
                    <span aria-hidden="true">{letra}</span>
                  </label>
                ))}
              </div>
            </fieldset>
            <div className="dos-campos">
              <div className="campo-form">
                <label htmlFor="p-entrada">Entrada</label>
                <input id="p-entrada" name="entrada" type="time" className="control" required defaultValue="08:00" />
              </div>
              <div className="campo-form">
                <label htmlFor="p-salida">Salida</label>
                <input id="p-salida" name="salida" type="time" className="control" required defaultValue="17:00" />
              </div>
            </div>
            {error && (
              <p className="error-form" role="alert">
                {error}
              </p>
            )}
            <div className="fila-botones">
              <button type="submit" className="btn prim" disabled={ocupado}>
                {ocupado ? "Un momento…" : "Imprimir pase"}
              </button>
            </div>
            <p className="t3">Al imprimir salen el código, el enlace, el QR y el mensaje listo para mandar. El pase se ve una sola vez.</p>
          </form>
        )}
      </div>
    </section>
  );
}

function TablaActas({ actas, nombreFirma, recargar }: { actas: PersonaEquipo[]; nombreFirma: string; recargar: () => Promise<void> }) {
  const [viendo, setViendo] = useState<string | null>(null);
  const [firmando, setFirmando] = useState<PersonaEquipo | null>(null);
  const [aviso, setAviso] = useState("");
  return (
    <section className="caja tarjeta" aria-labelledby="t-actas">
      <div className="tarjeta-cab">
        <h2 id="t-actas">Actas</h2>
      </div>
      {actas.length === 0 ? (
        <p className="caja-vacia t3">Todavía nadie ha firmado. Cuando alguien entre con su pase y firme, el acta aparece aquí para tu firma.</p>
      ) : (
        <div className="tabla-marco sin-borde">
          <table className="tabla">
            <caption className="solo-lector">Actas del equipo</caption>
            <thead>
              <tr>
                <th scope="col">Persona</th>
                <th scope="col">Estado</th>
                <th scope="col" className="col-media">
                  Firmó
                </th>
                <th scope="col">
                  <span className="solo-lector">Acciones</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {actas.map((p) => {
                const a = p.acta!;
                return (
                  <tr key={a.id}>
                    <th scope="row">
                      {p.nombre}
                      <span className="t3 fila-sub mono">{a.folio}</span>
                    </th>
                    <td>{a.contrafirmada_en ? <Etiqueta tono="ok">Completa</Etiqueta> : <Etiqueta tono="aviso">Falta tu firma</Etiqueta>}</td>
                    <td className="t3 col-media">{diaYHora(a.firmada_en)}</td>
                    <td className="acciones-fila">
                      {!a.contrafirmada_en && (
                        <button type="button" className="btn peq prim" onClick={() => setFirmando(p)}>
                          Firmar<span className="solo-lector"> el acta de {p.nombre}</span>
                        </button>
                      )}
                      <button type="button" id={`ver-acta-${a.id}`} className="btn peq" onClick={() => setViendo(a.id)}>
                        Ver<span className="solo-lector"> el acta de {p.nombre}</span>
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      <p className="t3 estado-accion pie-lista" role="status">
        {aviso}
      </p>
      <VerActa id={viendo} abierto={viendo !== null} cambiar={(v) => !v && setViendo(null)} />
      <Contrafirmar
        acta={firmando?.acta ? { id: firmando.acta.id, folio: firmando.acta.folio, nombre: firmando.nombre } : null}
        abierto={firmando !== null}
        cambiar={(v) => !v && setFirmando(null)}
        nombreFirma={nombreFirma}
        alFirmar={async () => {
          const quien = firmando?.nombre ?? "";
          const id = firmando?.acta?.id;
          await recargar();
          setAviso(`El acta de ${quien} quedó completa.`);
          if (id) window.requestAnimationFrame(() => document.getElementById(`ver-acta-${id}`)?.focus());
        }}
      />
    </section>
  );
}

function PasesSinUsar({ pases, recargar }: { pases: PersonaEquipo[]; recargar: () => Promise<void> }) {
  const [anulando, setAnulando] = useState<PersonaEquipo | null>(null);
  const [aviso, setAviso] = useState("");
  return (
    <section className="caja tarjeta" aria-labelledby="t-sin-usar">
      <div className="tarjeta-cab">
        <h2 id="t-sin-usar" tabIndex={-1}>
          Pases sin usar
        </h2>
      </div>
      <div className="sep" />
      {pases.length === 0 ? (
        <p className="caja-vacia t3">No hay pases esperando. Cada pase sirve una sola vez y vence solo.</p>
      ) : (
        <ul className="lista-decisiones">
          {pases.map((p) => (
            <li key={p.invitacion!.id}>
              <div className="decision-texto">
                <b>
                  {p.nombre} <span className="t3 mono">Nº {numeroPase(p.numero)}</span>
                </b>
                <span className="t3">
                  Vence el {diaLargoYHora(p.invitacion!.vence_en)} · {p.invitacion!.vista_en ? "lo abrió, pero no ha entrado" : "todavía no lo abre"}
                </span>
              </div>
              <button type="button" className="btn peq peligro-suave" onClick={() => setAnulando(p)}>
                Anular<span className="solo-lector"> el pase de {p.nombre}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
      <p className="t3 estado-accion pie-lista" role="status">
        {aviso}
      </p>
      <Confirmar
        abierto={anulando !== null}
        cambiar={(v) => !v && setAnulando(null)}
        titulo="Anular este pase"
        texto={`El enlace de ${anulando?.nombre ?? ""} deja de servir. Si todavía tiene que entrar, imprímele otro desde Personas.`}
        boton="Anular el pase"
        peligro
        focoDespues={() => document.getElementById("t-sin-usar")}
        hacer={async () => {
          if (!anulando?.invitacion) return;
          await api.post(`/invitaciones/${anulando.invitacion.id}/anular`);
          await recargar();
          setAviso(`Pase de ${anulando.nombre} anulado.`);
        }}
      />
    </section>
  );
}
