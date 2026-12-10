import { useRef, useState, type FormEvent, type RefObject } from "react";
import { api, type MiPago as DatosMiPago } from "../../datos/api";
import { dinero } from "../../datos/cifras";
import { diaLargoYHora, diaYHora } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Estado, Etiqueta } from "../comun";

// Mi pago de apoyo (bloque 7): la persona llena sus datos para recibir el pago (cifrados en el servidor), CG los
// revisa y programa el pago, y aquí se ve el día y la hora. La Sala no mueve plata: CG paga desde su banco.
// Los datos sensibles nunca vuelven a la pantalla: el servidor solo dice cómo recibe y los 4 últimos números.

type Datos = NonNullable<DatosMiPago["datos"]>;

const ESTADO_DATOS: Record<Datos["estado"], [texto: string, tono: string]> = {
  revision: ["En revisión", "aviso"],
  corregir: ["Por corregir", "error"],
  aprobado: ["Datos verificados", "ok"],
};
const TIPOS_ID: [string, string][] = [
  ["CC", "Cédula de ciudadanía"],
  ["TI", "Tarjeta de identidad"],
  ["CE", "Cédula de extranjería"],
  ["PA", "Pasaporte"],
  ["PPT", "Permiso por protección temporal"],
];
const TIPOS_LLAVE: [string, string][] = [
  ["celular", "Celular"],
  ["cedula", "Cédula"],
  ["correo", "Correo"],
  ["alfanumerica", "Alfanumérica"],
];
const MAX_CERTIFICADO = 3 * 1024 * 1024;
const FORMATOS = ["application/pdf", "image/jpeg", "image/png"];

function revisarCertificado(f: File | null | undefined): string | null {
  if (!f || !f.size) return null;
  if (!FORMATOS.includes(f.type)) return "El certificado tiene que ser PDF, JPG o PNG.";
  if (f.size > MAX_CERTIFICADO) return "El certificado pesa más de 3 MB. Envía uno más liviano.";
  return null;
}

export function MiPago({ titulo }: { titulo: RefObject<HTMLHeadingElement | null> }) {
  const lectura = useDatos<DatosMiPago>("/pago", 10 * 60_000);
  const [editando, setEditando] = useState(false);
  const [aviso, setAviso] = useState("");
  const cambiar = useRef<HTMLButtonElement>(null);
  const g = lectura.datos;
  const d = g?.datos ?? null;
  // Sin datos y sin pagos: es la primera vez, el formulario va de una. Sin datos pero con pagos: ya se borraron
  // solos tras el pago, y se vuelven a llenar solo si hace falta.
  const sinDatosConPagos = !d && !!g && g.pagos.length > 0;
  const formulario = d ? d.estado === "corregir" || (editando && d.estado !== "aprobado") : !sinDatosConPagos || editando;

  const listo = async (texto: string) => {
    setEditando(false);
    setAviso(texto);
    await lectura.recargar();
  };

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Mi pago de apoyo"
        refTitulo={titulo}
        sub={g ? (d ? ESTADO_DATOS[d.estado][0] : sinDatosConPagos ? "Sin datos guardados" : "Todavía sin tus datos") : undefined}
      />
      <p className="t3 estado-accion" role="status">
        {aviso}
      </p>
      {!g ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="tu pago de apoyo" />
      ) : (
        <div className="rejilla-datos" aria-busy={lectura.actualizando || undefined}>
          <div className="columna-equipo">
            {g.pagos.length > 0 && <TusPagos pagos={g.pagos} />}
            {d?.estado === "corregir" && d.motivo && (
              <div className="espera error" role="alert">
                <b>CG te pide corregir</b>
                <p>{d.motivo}</p>
              </div>
            )}
            {formulario ? (
              <FormularioPago
                primera={!d}
                cancelar={
                  (d && d.estado !== "corregir") || sinDatosConPagos
                    ? () => {
                        setEditando(false);
                        window.requestAnimationFrame(() => cambiar.current?.focus());
                      }
                    : null
                }
                listo={listo}
              />
            ) : d ? (
              <ResumenDatos d={d} hayPagos={g.pagos.length > 0} cambiar={() => setEditando(true)} refCambiar={cambiar} listo={listo} />
            ) : (
              <section className="caja" aria-labelledby="t-sin-datos">
                <div className="tarjeta-cab">
                  <h2 id="t-sin-datos">Tus datos para el pago</h2>
                </div>
                <div className="sep" />
                <div className="tarjeta-cuerpo cuerpo-apilado">
                  <p className="t2">No hay datos tuyos guardados: se borran solos 30 días después del pago. Si CG te va a enviar otro pago, llénalos de nuevo.</p>
                  <div className="fila-botones">
                    <button type="button" className="btn" ref={cambiar} onClick={() => setEditando(true)}>
                      Llenar mis datos
                    </button>
                  </div>
                </div>
              </section>
            )}
          </div>
          <ComoFunciona />
        </div>
      )}
    </div>
  );
}

function TusPagos({ pagos }: { pagos: DatosMiPago["pagos"] }) {
  return (
    <section className="caja" aria-labelledby="t-pagos">
      <div className="tarjeta-cab">
        <h2 id="t-pagos">Tus pagos</h2>
      </div>
      <div className="sep" />
      <ul className="lista-pagos en-tarjeta">
        {pagos.map((p) => (
          <li key={p.id}>
            <div className="pago-cab">
              <b className="num">{dinero(p.monto, p.moneda)}</b>
              {p.estado === "pagado" ? <Etiqueta tono="ok">Enviado</Etiqueta> : <Etiqueta tono="info">Programado</Etiqueta>}
            </div>
            <p className="t2">
              {p.estado === "pagado" && p.pagadoEn
                ? `CG LABS te lo envió el ${diaLargoYHora(p.pagadoEn)}${p.aNombre ? `, a nombre de ${p.aNombre}` : ""}. ¡Gracias por tu apoyo!`
                : `Te llega el ${diaLargoYHora(p.programadoEn)}${p.aNombre ? `, a nombre de ${p.aNombre}` : ""}.`}
            </p>
            {p.concepto && <span className="t3">{p.concepto}</span>}
          </li>
        ))}
      </ul>
    </section>
  );
}

function ResumenDatos({
  d,
  hayPagos,
  cambiar,
  refCambiar,
  listo,
}: {
  d: Datos;
  hayPagos: boolean;
  cambiar: () => void;
  refCambiar: RefObject<HTMLButtonElement | null>;
  listo: (texto: string) => Promise<void>;
}) {
  const [texto, tono] = ESTADO_DATOS[d.estado];
  return (
    <section className="caja" aria-labelledby="t-mis-datos-pago">
      <div className="tarjeta-cab">
        <h2 id="t-mis-datos-pago">Tus datos para el pago</h2>
        <Etiqueta tono={tono}>{texto}</Etiqueta>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo cuerpo-apilado">
        <dl className="datos-panel">
          <div>
            <dt>Recibes por</dt>
            <dd>
              {d.metodo === "llave" ? "Llave" : "Cuenta"} terminada en <span className="mono">{d.finales}</span>
            </dd>
          </div>
          {d.mayor && (
            <div>
              <dt>Certificado</dt>
              <dd>{d.certificado ? "Enviado" : "Falta el certificado bancario"}</dd>
            </div>
          )}
          <div>
            <dt>Los enviaste</dt>
            <dd>{diaYHora(d.enviadoEn)}</dd>
          </div>
          {d.borrarEn && (
            <div>
              <dt>Se borran</dt>
              <dd>Solos, el {diaLargoYHora(d.borrarEn)}</dd>
            </div>
          )}
        </dl>
        <p className="t2">
          {d.estado === "aprobado"
            ? hayPagos
              ? "CG LABS verificó tus datos."
              : "CG LABS verificó tus datos. Cuando programe tu pago, lo ves aquí con el día y la hora."
            : "CG LABS está revisando tus datos."}
        </p>
        {d.mayor && !d.certificado && d.estado !== "aprobado" && <SubirCertificado listo={listo} />}
        {d.estado !== "aprobado" && (
          <div className="fila-botones">
            <button type="button" className="btn" ref={refCambiar} onClick={cambiar}>
              Cambiar mis datos
            </button>
          </div>
        )}
      </div>
    </section>
  );
}

function SubirCertificado({ listo }: { listo: (texto: string) => Promise<void> }) {
  const archivo = useRef<HTMLInputElement>(null);
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const enviar = async () => {
    const f = archivo.current?.files?.[0];
    if (!f) {
      setError("Elige el archivo del certificado.");
      return;
    }
    const malo = revisarCertificado(f);
    if (malo) {
      setError(malo);
      return;
    }
    setOcupado(true);
    setError("");
    try {
      await api.subir("/pago/certificado", f);
      await listo("Tu certificado quedó enviado. CG lo revisa con tus datos.");
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };
  return (
    <div className="campo-form">
      <label htmlFor="pg-cert-solo">Certificado bancario · PDF o foto, hasta 3 MB</label>
      <input ref={archivo} id="pg-cert-solo" type="file" className="control archivo" accept="application/pdf,image/jpeg,image/png" />
      {error && (
        <p className="error-form" role="alert">
          {error}
        </p>
      )}
      <div className="fila-botones">
        <button type="button" className="btn prim" disabled={ocupado} onClick={() => void enviar()}>
          {ocupado ? "Enviando…" : "Enviar el certificado"}
        </button>
      </div>
    </div>
  );
}

function FormularioPago({
  primera,
  cancelar,
  listo,
}: {
  primera: boolean;
  cancelar: (() => void) | null;
  listo: (texto: string) => Promise<void>;
}) {
  const [mayor, setMayor] = useState(true);
  const [metodo, setMetodo] = useState<"llave" | "cuenta">("llave");
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");

  const enviar = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const t = (k: string) => String(f.get(k) ?? "").trim();
    const cuerpo: Record<string, unknown> = {
      autoriza: f.get("autoriza") === "si",
      mayor,
      tipoId: t("tipoId"),
      numeroId: t("numeroId"),
      titular: t("titular"),
      metodo,
      banco: t("banco"),
    };
    if (metodo === "llave") Object.assign(cuerpo, { llaveTipo: t("llaveTipo"), llave: t("llave") });
    else Object.assign(cuerpo, { tipoCuenta: t("tipoCuenta"), cuenta: t("cuenta") });
    const cert = mayor ? (f.get("certificado") as File | null) : null;

    // Lo mismo que revisa el servidor, dicho antes de enviar.
    const falta =
      (!/^[0-9A-Za-z.-]{4,20}$/.test(t("numeroId")) && "Revisa el número de documento: solo números, letras, puntos y guiones.") ||
      (metodo === "llave" && t("llave").length < 3 && "Escribe la llave.") ||
      (metodo === "cuenta" && !/^[0-9-]{4,30}$/.test(t("cuenta")) && "Revisa el número de cuenta: solo números y guiones.") ||
      (t("banco").length < 2 && "Escribe el banco.") ||
      (t("titular").length < 3 && "Escribe a nombre de quién está la llave o la cuenta.") ||
      revisarCertificado(cert) ||
      (!cuerpo.autoriza && "Marca la casilla que autoriza usar tus datos para el pago.");
    if (falta) {
      setError(falta);
      return;
    }
    setOcupado(true);
    setError("");
    try {
      await api.post("/pago/datos", cuerpo);
      if (cert && cert.size) await api.subir("/pago/certificado", cert);
      await listo("Tus datos quedaron enviados. CG los revisa y te avisa aquí.");
    } catch (err) {
      setError(mensajeDe(err));
    } finally {
      setOcupado(false);
    }
  };

  return (
    <section className="caja" aria-labelledby="t-form-pago">
      <div className="tarjeta-cab apilada">
        <h2 id="t-form-pago">{primera ? "Tus datos para el pago" : "Cambia tus datos"}</h2>
        <span className="t3 sub">Solo CG los ve. Se guardan cifrados y se borran solos después del pago.</span>
      </div>
      <div className="sep" />
      <form className="formulario tarjeta-cuerpo" onSubmit={enviar} noValidate autoComplete="off">
        <fieldset className="grupo-opciones">
          <legend className="etiqueta-campo">¿Eres mayor de edad?</legend>
          <label className="casilla">
            <input type="radio" name="mayor" checked={mayor} onChange={() => setMayor(true)} /> Sí
          </label>
          <label className="casilla">
            <input type="radio" name="mayor" checked={!mayor} onChange={() => setMayor(false)} /> No
          </label>
        </fieldset>
        <div className="dos-campos">
          <div className="campo-form">
            <label htmlFor="pg-tipo-id">Documento</label>
            <select id="pg-tipo-id" name="tipoId" className="control" defaultValue="CC">
              {TIPOS_ID.map(([v, t]) => (
                <option key={v} value={v}>
                  {t}
                </option>
              ))}
            </select>
          </div>
          <div className="campo-form">
            <label htmlFor="pg-numero-id">Número</label>
            <input id="pg-numero-id" name="numeroId" className="control" maxLength={20} />
          </div>
        </div>
        <fieldset className="grupo-opciones">
          <legend className="etiqueta-campo">¿Cómo recibes el pago?</legend>
          <label className="casilla">
            <input type="radio" name="metodo" checked={metodo === "llave"} onChange={() => setMetodo("llave")} /> Llave (Bre-B)
          </label>
          <label className="casilla">
            <input type="radio" name="metodo" checked={metodo === "cuenta"} onChange={() => setMetodo("cuenta")} /> Cuenta bancaria
          </label>
        </fieldset>
        {metodo === "llave" ? (
          <div className="dos-campos">
            <div className="campo-form">
              <label htmlFor="pg-llave-tipo">Tipo de llave</label>
              <select id="pg-llave-tipo" name="llaveTipo" className="control" defaultValue="celular">
                {TIPOS_LLAVE.map(([v, t]) => (
                  <option key={v} value={v}>
                    {t}
                  </option>
                ))}
              </select>
            </div>
            <div className="campo-form">
              <label htmlFor="pg-llave">Llave</label>
              <input id="pg-llave" name="llave" className="control" maxLength={80} />
            </div>
          </div>
        ) : (
          <div className="dos-campos">
            <div className="campo-form">
              <label htmlFor="pg-tipo-cuenta">Tipo de cuenta</label>
              <select id="pg-tipo-cuenta" name="tipoCuenta" className="control" defaultValue="ahorros">
                <option value="ahorros">Ahorros</option>
                <option value="corriente">Corriente</option>
              </select>
            </div>
            <div className="campo-form">
              <label htmlFor="pg-cuenta">Número de cuenta</label>
              <input id="pg-cuenta" name="cuenta" className="control" inputMode="numeric" maxLength={30} />
            </div>
          </div>
        )}
        <div className="dos-campos">
          <div className="campo-form">
            <label htmlFor="pg-banco">Banco (de la llave o la cuenta)</label>
            <input id="pg-banco" name="banco" className="control" maxLength={60} />
          </div>
          <div className="campo-form">
            <label htmlFor="pg-titular">A nombre de quién está</label>
            <input id="pg-titular" name="titular" className="control" maxLength={100} />
          </div>
        </div>
        {mayor && (
          <div className="campo-form">
            <label htmlFor="pg-cert">Certificado bancario · PDF o foto, hasta 3 MB</label>
            <input id="pg-cert" name="certificado" type="file" className="control archivo" accept="application/pdf,image/jpeg,image/png" aria-describedby="pg-cert-ayuda" />
            <span id="pg-cert-ayuda" className="ayuda">
              Si no lo tienes a mano, puedes enviarlo después.
            </span>
          </div>
        )}
        <label className="casilla">
          <input type="checkbox" name="autoriza" value="si" />
          <span>
            Autorizo a CG LABS a usar estos datos solo para mi pago de apoyo. Se guardan cifrados y se borran solos 30 días
            después del pago (o a los 60 días si no se paga).
          </span>
        </label>
        {error && (
          <p className="error-form" role="alert">
            {error}
          </p>
        )}
        <div className="fila-botones">
          <button type="submit" className="btn prim grande" disabled={ocupado}>
            {ocupado ? "Enviando…" : "Enviar mis datos"}
          </button>
          {cancelar && (
            <button type="button" className="btn grande" onClick={cancelar} disabled={ocupado}>
              Cancelar
            </button>
          )}
        </div>
      </form>
    </section>
  );
}

function ComoFunciona() {
  const pasos = [
    "Llenas tus datos aquí. Solo CG los ve.",
    "CG los revisa: los aprueba o te pide corregir algo.",
    "CG programa tu pago y aquí ves el día, la hora y el monto.",
    "Tus datos se borran solos 30 días después del pago.",
  ];
  return (
    <section className="caja" aria-labelledby="t-como-pago">
      <div className="tarjeta-cab">
        <h2 id="t-como-pago">Cómo funciona</h2>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo">
        <ol className="pasos-punto">
          {pasos.map((p) => (
            <li key={p}>{p}</li>
          ))}
        </ol>
        <p className="nota-tarjeta t3">La Sala no mueve plata: solo registra. CG paga desde su banco.</p>
      </div>
    </section>
  );
}
