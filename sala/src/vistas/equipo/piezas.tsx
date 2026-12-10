import { Dialog } from "@base-ui/react/dialog";
import { useEffect, useRef, useState } from "react";
import { api, type ActaCompleta, type PaseImpreso, type PersonaEquipo } from "../../datos/api";
import { conPunto, cuandoAbre, diaLargoYHora, fechaLarga } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { Icono } from "../../marca/Icono";
import { DocumentoActa } from "../puerta/DocumentoActa";
import { Firma, type ControlFirma } from "../puerta/Firma";
import { CodigoQr } from "./CodigoQr";

// Piezas del Equipo (bloque 5): el estado de cada persona, el pase recién impreso, el acta para leer y la
// contrafirma de CG. Los textos son los de la Sala vieja; donde decía «cabina» ahora dice «Sala».

export const numeroPase = (n: number | null) => (n === null ? "—" : String(n).padStart(4, "0"));
export const primerNombre = (n: string) => n.trim().split(/\s+/)[0] ?? n;

const DIAS = ["lunes", "martes", "miércoles", "jueves", "viernes"];

/** «1,2,3,4,5» → «lunes a viernes»; «1,3,5» → «lunes, miércoles y viernes». */
export function diasDeTrabajo(dias: string | null): string {
  const n = (dias ?? "")
    .split(",")
    .map(Number)
    .filter((d) => d >= 1 && d <= 5)
    .sort();
  if (!n.length) return "—";
  const seguidos = n.every((d, i) => i === 0 || d === n[i - 1]! + 1);
  if (seguidos && n.length >= 3) return `${DIAS[n[0]! - 1]} a ${DIAS[n[n.length - 1]! - 1]}`;
  const nombres = n.map((d) => DIAS[d - 1]!);
  return nombres.length === 1 ? nombres[0]! : `${nombres.slice(0, -1).join(", ")} y ${nombres[nombres.length - 1]}`;
}

/** «17:00» → «5:00 p. m.» (las horas de la jornada se guardan así, en la hora de Colombia). */
export function horaDeJornada(hhmm: string | null): string {
  const m = /^(\d{1,2}):(\d{2})$/.exec(hhmm ?? "");
  if (!m) return "—";
  const h = Number(m[1]);
  return `${h % 12 || 12}:${m[2]} ${h < 12 ? "a. m." : "p. m."}`;
}

export const ESTADO_PERSONA: Record<string, [texto: string, tono: string]> = {
  invitada: ["Invitada", ""],
  prueba: ["En prueba", "info"],
  activa: ["Activa", "ok"],
  pausa: ["En pausa", "aviso"],
  terminada: ["Terminada", ""],
};

/** Cierra una frase con punto, sin duplicarlo cuando termina en «p. m.». */
export { conPunto };

/** Dónde está la persona ahora mismo respecto a su jornada, dicho para CG. */
export function jornadaDe(p: PersonaEquipo): [texto: string, tono: string] {
  if (p.estado === "invitada") return ["Todavía no entra", ""];
  if (p.estado === "terminada") return ["Cargo terminado", ""];
  if (p.estado === "pausa") return ["En pausa", "aviso"];
  const j = p.jornada;
  if (j.abierta) return ["En su jornada", "ok"];
  const vuelve = cuandoAbre(j.siguiente);
  switch (j.motivo) {
    case "antes-de-vigencia":
      return [`Empieza el ${p.desde ? fechaLarga(p.desde) : "día acordado"}`, ""];
    case "vigencia-terminada":
      return [`Su cargo terminó${p.hasta ? ` el ${fechaLarga(p.hasta)}` : ""}`, ""];
    case "festivo":
      return [`Festivo${vuelve ? ` · vuelve ${vuelve}` : ""}`, ""];
    case "dia-libre":
      return [`Día libre${vuelve ? ` · vuelve ${vuelve}` : ""}`, ""];
    default:
      return [`Fuera de su jornada${vuelve ? ` · vuelve ${vuelve}` : ""}`, ""];
  }
}

/** Cómo va el acta de una persona (o su pase, si todavía no ha entrado). */
export function estadoActa(p: PersonaEquipo): [texto: string, tono: string] {
  if (p.acta) return p.acta.contrafirmada_en ? ["Completa", "ok"] : ["Falta tu firma", "aviso"];
  if (p.invitacion) return ["Pase sin usar", ""];
  return ["Sin acta", ""];
}

/** La firma (un SVG que arma el servidor) va dentro de <img>: ahí no corre nada, y la CSP permite data:. */
export function FirmaHecha({ svg, alt }: { svg: string; alt: string }) {
  return <img className="firma-hecha" src={`data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`} alt={alt} />;
}

/** Copiar al portapapeles con su aviso para el lector de pantalla. */
function useCopiar() {
  const [aviso, setAviso] = useState("");
  const copiar = async (texto: string, que: string) => {
    try {
      await navigator.clipboard.writeText(texto);
      setAviso(`${que} copiado.`);
    } catch {
      setAviso(`No se pudo copiar. Selecciona ${que.toLowerCase()} y cópialo a mano.`);
    }
  };
  return { aviso, copiar };
}

/**
 * El pase recién impreso: el código, el enlace y el mensaje listo para mandar. El servidor solo guarda la huella del
 * código, así que esto se ve una sola vez; si se pierde, se imprime otro.
 */
export function TarjetaPase({ pase, alListo }: { pase: PaseImpreso; alListo: () => void }) {
  const { aviso, copiar } = useCopiar();
  const primer = primerNombre(pase.nombre);
  const vence = diaLargoYHora(pase.venceEn);
  const mensaje = `Hola ${primer}, este es tu pase para la Sala de Life Music: ${pase.enlace} . Sirve una sola vez y vence el ${conPunto(vence)} Ábrelo cuando vayas a empezar.`;
  const compartir = typeof navigator.share === "function";
  const [verQr, setVerQr] = useState(false);
  const caja = useRef<HTMLDivElement>(null);
  useEffect(() => {
    caja.current?.focus();
  }, []);
  return (
    <div className="pase-impreso" ref={caja} tabIndex={-1} aria-labelledby="pase-titulo">
      <div className="pase-boleta">
        <span className="t3" id="pase-titulo">
          Pase Nº {numeroPase(pase.numero)} para {pase.nombre} · un solo uso
        </span>
        <span className="pase-codigo mono">{pase.codigo}</span>
        <span className="t3">Vence el {conPunto(vence)}</span>
      </div>
      <div className="campo-form">
        <span className="etiqueta-campo">Enlace para {primer}</span>
        <code className="pase-enlace">{pase.enlace}</code>
        <div className="fila-botones">
          <button type="button" className="btn peq prim" onClick={() => copiar(pase.enlace, "El enlace")}>
            Copiar enlace
          </button>
          {compartir && (
            <button type="button" className="btn peq" onClick={() => navigator.share({ text: mensaje }).catch(() => undefined)}>
              Compartir…
            </button>
          )}
          <button type="button" className="btn peq" aria-pressed={verQr} onClick={() => setVerQr((v) => !v)}>
            {verQr ? "Ocultar QR" : "Mostrar QR"}
          </button>
        </div>
        {verQr && (
          <div className="pase-qr">
            <CodigoQr texto={pase.enlace} etiqueta={`Código QR del enlace del pase de ${pase.nombre}`} />
            <span className="t3">Para que lo escanee con su teléfono si está contigo.</span>
          </div>
        )}
      </div>
      <div className="campo-form">
        <span className="etiqueta-campo">Mensaje listo para mandar</span>
        <p className="pase-mensaje">{mensaje}</p>
        <div className="fila-botones">
          <button type="button" className="btn peq" onClick={() => copiar(mensaje, "El mensaje")}>
            Copiar el mensaje
          </button>
          <button type="button" className="btn peq" onClick={alListo}>
            Listo, ya lo mandé
          </button>
        </div>
      </div>
      <p className="t3 estado-accion" role="status">
        {aviso}
      </p>
      <p className="t3">
        Mándalo por un chat privado, nunca en un grupo. El enlace sirve una sola vez; si se filtra, anúlalo y sale otro. Si cierras esto antes de
        mandarlo, imprime otro pase.
      </p>
    </div>
  );
}

/**
 * Lee un acta completa (las dos firmas, las huellas) y deja guardarla como PDF con la impresión del navegador.
 * CG la abre por su id; la persona del equipo abre la suya (`propia`), que el servidor da en GET /acta.
 */
export function VerActa({
  id,
  abierto,
  cambiar,
  propia = false,
}: {
  id: string | null;
  abierto: boolean;
  cambiar: (v: boolean) => void;
  propia?: boolean;
}) {
  const [acta, setActa] = useState<ActaCompleta | null>(null);
  const [error, setError] = useState("");
  useEffect(() => {
    if (!abierto || (!id && !propia)) return;
    let vivo = true;
    setActa(null);
    setError("");
    api
      .get<{ acta: ActaCompleta }>(propia ? "/acta" : `/actas/${id}`)
      .then((d) => vivo && setActa(d.acta))
      .catch((e) => vivo && setError(mensajeDe(e)));
    return () => {
      vivo = false;
    };
  }, [abierto, id, propia]);
  return (
    <Dialog.Root open={abierto} onOpenChange={cambiar}>
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="dialogo ancho dialogo-acta">
          <div className="dialogo-cab">
            <Dialog.Title>{acta ? `Acta ${acta.folio}` : "Acta"}</Dialog.Title>
            <Dialog.Close className="boton-icono" aria-label="Cerrar">
              <Icono id="cerrar" />
            </Dialog.Close>
          </div>
          {!acta ? (
            <p className="t3">{error || "Cargando el acta…"}</p>
          ) : (
            <article className="documento en-dialogo">
              <DocumentoActa doc={acta.doc} nivel={3} />
              <p>
                <b>Nombre:</b> {acta.nombre}
                {acta.documento ? ` · Documento: ${acta.documento}` : ""}
              </p>
              <div className="firmas-hechas">
                <figure>
                  <FirmaHecha svg={acta.firma} alt={`Firma de ${acta.nombre}`} />
                  <figcaption className="t3">
                    Firmó {acta.nombre} · {diaLargoYHora(acta.firmadaEn)}
                    {acta.aparato ? ` · ${acta.aparato}` : ""}
                    <br />
                    Huella <span className="mono huella">{acta.huella}</span>
                  </figcaption>
                </figure>
                <figure>
                  {acta.contrafirma ? <FirmaHecha svg={acta.contrafirma} alt="Firma de CG" /> : <div className="firma-pendiente">{propia ? "Falta la firma de CG." : "Falta tu firma."}</div>}
                  <figcaption className="t3">
                    {acta.contrafirmadaEn ? `Firmó CG · ${diaLargoYHora(acta.contrafirmadaEn)}` : ""}
                    {acta.huellaFinal && (
                      <>
                        <br />
                        Huella final <span className="mono huella">{acta.huellaFinal}</span>
                      </>
                    )}
                  </figcaption>
                </figure>
              </div>
              <p className="ley">Firma electrónica · Ley 527 de 1999 y Decreto 2364 de 2012.</p>
            </article>
          )}
          <div className="fila-botones fin no-imprimir">
            <Dialog.Close className="btn">Cerrar</Dialog.Close>
            <button type="button" className="btn prim" disabled={!acta} onClick={() => window.print()}>
              Guardar como PDF
            </button>
          </div>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}

/**
 * La firma de CG que completa el acta. Antes de firmar se lee lo que firmó la persona; después ninguna de las dos
 * firmas se puede cambiar (el servidor guarda la huella final).
 */
export function Contrafirmar({
  acta,
  abierto,
  cambiar,
  nombreFirma,
  alFirmar,
  focoDespues,
}: {
  acta: { id: string; folio: string; nombre: string } | null;
  abierto: boolean;
  cambiar: (v: boolean) => void;
  nombreFirma: string;
  alFirmar: () => Promise<void>;
  focoDespues?: () => HTMLElement | null;
}) {
  const control = useRef<ControlFirma>(null);
  const [firma, setFirma] = useState({ vacia: true, escrita: false, trazos: 0 });
  const [completa, setCompleta] = useState<ActaCompleta | null>(null);
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const hecho = useRef(false);

  useEffect(() => {
    if (!abierto || !acta) return;
    let vivo = true;
    hecho.current = false;
    setCompleta(null);
    setError("");
    api
      .get<{ acta: ActaCompleta }>(`/actas/${acta.id}`)
      .then((d) => vivo && setCompleta(d.acta))
      .catch((e) => vivo && setError(mensajeDe(e)));
    return () => {
      vivo = false;
    };
  }, [abierto, acta]);

  const firmar = async () => {
    const datos = control.current?.datos();
    if (!acta || !datos) return;
    setOcupado(true);
    setError("");
    try {
      await api.post(`/actas/${acta.id}/contrafirmar`, { firma: datos });
      hecho.current = true;
      await alFirmar();
      cambiar(false);
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };

  const estado = firma.escrita ? "Firma escrita lista" : firma.vacia ? "Sin firmar" : `Firma lista · ${firma.trazos} ${firma.trazos === 1 ? "trazo" : "trazos"}`;
  return (
    <Dialog.Root
      open={abierto}
      onOpenChange={(v) => {
        if (ocupado) return;
        setError("");
        cambiar(v);
      }}
    >
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="dialogo ancho" finalFocus={() => (hecho.current && focoDespues ? focoDespues() : true)}>
          <div className="dialogo-cab">
            <Dialog.Title>Firmar el acta de {acta?.nombre}</Dialog.Title>
            <Dialog.Close className="boton-icono" aria-label="Cerrar">
              <Icono id="cerrar" />
            </Dialog.Close>
          </div>
          <Dialog.Description className="t2">
            Folio <span className="mono">{acta?.folio}</span>. Tu firma completa el acta. Después ninguna de las dos firmas se puede cambiar.
          </Dialog.Description>
          {completa && (
            <div className="contrafirma-lee">
              <figure>
                <FirmaHecha svg={completa.firma} alt={`Firma de ${completa.nombre}`} />
                <figcaption className="t3">
                  Firmó {completa.nombre} · {diaLargoYHora(completa.firmadaEn)}
                </figcaption>
              </figure>
              <details className="acta-leer">
                <summary>Leer el acta completa</summary>
                <div className="documento en-dialogo">
                  <DocumentoActa doc={completa.doc} nivel={3} />
                </div>
              </details>
            </div>
          )}
          <div>
            <p className="etiqueta-campo">Tu firma (producción)</p>
            <Firma ref={control} alCambiar={setFirma} etiqueta="Espacio para firmar con el dedo o el mouse" />
            <div className="firma-pie">
              <span role="status">{estado}</span>
              <span>
                <button type="button" className="enlace" onClick={() => control.current?.escribir(nombreFirma)}>
                  Firmar escribiendo mi nombre
                </button>
                {" · "}
                <button type="button" className="enlace" onClick={() => control.current?.borrar()}>
                  Borrar y repetir
                </button>
              </span>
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
            <button type="button" className="btn prim" disabled={firma.vacia || ocupado} onClick={firmar}>
              {ocupado ? "Un momento…" : "Firmar y completar el acta"}
            </button>
          </div>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
