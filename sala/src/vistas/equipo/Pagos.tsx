import { useCallback, useMemo, useRef, useState, type RefObject } from "react";
import { api, type DatosPago, type Pago, type PersonaPagos } from "../../datos/api";
import { diaLargoYHora, elDia, fechaDe, haceCuanto, msDeColombia } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Chips, Confirmar, DialogoForm, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";
import { dinero } from "../../datos/cifras";
import { numeroPase } from "./piezas";

// Pagos de apoyo (bloque 5): cada persona del equipo llena sus datos desde su hoja; CG los revisa, los aprueba o
// pide corregir, y programa el pago. La Sala no mueve plata: solo lo registra. Los datos van cifrados en el
// servidor y se borran solos 30 días después de marcar el último pago como enviado (o a los 60 si nunca se paga).

const ESTADO_DATOS: Record<DatosPago["estado"], [texto: string, tono: string]> = {
  revision: ["Por revisar", "aviso"],
  aprobado: ["Datos aprobados", "ok"],
  corregir: ["Por corregir", "error"],
};
const NOMBRE_LLAVE: Record<string, string> = { celular: "celular", cedula: "cédula", correo: "correo", alfanumerica: "alfanumérica" };
const ESTADO_PAGO: Record<Pago["estado"], [texto: string, tono: string]> = {
  aprobado: ["Programado", "info"],
  pagado: ["Enviado", "ok"],
  anulado: ["Anulado", ""],
};

type Filtro = "todas" | "revisar" | "programados";

const proximo = (p: PersonaPagos) =>
  p.pagos.filter((x) => x.estado === "aprobado").sort((a, b) => a.programadoEn - b.programadoEn)[0] ?? null;

export function Pagos({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar: () => void }) {
  const lectura = useDatos<{ personas: PersonaPagos[] }>("/pagos", 2 * 60_000);
  const [filtro, setFiltro] = useState<Filtro>("todas");
  const [elegida, setElegida] = useState<string | null>(leerElegida);

  const personas = lectura.datos?.personas ?? null;
  const porRevisar = (p: PersonaPagos) => p.datos?.estado === "revision";
  const visibles = useMemo(
    () =>
      (personas ?? []).filter((p) => (filtro === "revisar" ? porRevisar(p) : filtro === "programados" ? proximo(p) !== null : true)),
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

  return (
    <div className="vista">
      <CabeceraVista titulo="Pagos de apoyo" refTitulo={titulo} sub="Solo tú ves esto" />
      <div className="filtros">
        <Chips<Filtro>
          nombre="Qué pagos ver"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "todas", texto: "Todas las personas" },
            { valor: "revisar", texto: "Datos por revisar", cuenta: personas?.filter(porRevisar).length ?? 0 },
            { valor: "programados", texto: "Con pago programado", cuenta: personas?.filter((p) => proximo(p) !== null).length ?? 0 },
          ]}
        />
      </div>
      {!personas ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="los pagos" />
      ) : (
        <div className={abierta ? "tabla-panel con-panel" : "tabla-panel"}>
          <div className="tabla-marco">
            {visibles.length === 0 ? (
              <p className="estado-vista t3">{personas.length === 0 ? "No hay personas en el equipo." : "Nadie con ese filtro."}</p>
            ) : (
              <table className="tabla">
                <caption className="solo-lector">Pagos de apoyo por persona</caption>
                <thead>
                  <tr>
                    <th scope="col">Persona</th>
                    <th scope="col">Datos</th>
                    <th scope="col" className="col-media">
                      Próximo pago
                    </th>
                    <th scope="col" className="cuando">
                      Enviados
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {visibles.map((p) => {
                    const [texto, tono] = p.datos ? ESTADO_DATOS[p.datos.estado] : ["Sin datos", ""];
                    const sig = proximo(p);
                    const enviados = p.pagos.filter((x) => x.estado === "pagado").length;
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
                          <span className="t3 fila-sub mono">Nº {numeroPase(p.numero)}</span>
                        </th>
                        <td>
                          <Etiqueta tono={tono}>{texto}</Etiqueta>
                        </td>
                        <td className="t2 col-media">{sig ? `${dinero(sig.monto, sig.moneda)} · ${elDia(sig.programadoEn)}` : "—"}</td>
                        <td className="t3 cuando num">{enviados}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
          {abierta && <DetallePagos key={abierta.id} p={abierta} recargar={recargar} cerrar={cerrar} />}
        </div>
      )}
      <p className="nota-vista t3">
        Los datos van cifrados y se borran solos 30 días después de marcar el último pago como enviado, o a los 60 días si nunca se paga. La Sala no mueve
        plata: el pago lo haces tú desde tu banco.
      </p>
    </div>
  );
}

function DetallePagos({ p, recargar, cerrar }: { p: PersonaPagos; recargar: () => Promise<void>; cerrar: () => void }) {
  const d = p.datos;
  const [estado, tono] = d ? ESTADO_DATOS[d.estado] : ["Sin datos", ""];
  const [aviso, setAviso] = useState("");
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const [dialogo, setDialogo] = useState<"corregir" | "programar" | null>(null);
  const [pregunta, setPregunta] = useState<{ pago: Pago; a: "pagado" | "anulado" } | null>(null);
  const motivo = useRef<HTMLTextAreaElement>(null);
  const monto = useRef<HTMLInputElement>(null);

  const aprobar = async () => {
    setOcupado(true);
    setError("");
    setAviso("");
    try {
      await api.post(`/pagos/${p.id}/datos`, { aprobar: true });
      await recargar();
      setAviso("Datos aprobados. Ya puedes programar el pago.");
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };

  const visibles = p.pagos;

  return (
    <PanelDetalle etiqueta="Pago de apoyo" titulo={p.nombre} alCerrar={cerrar}>
      <div className="etiquetas">
        <Etiqueta tono={tono}>{estado}</Etiqueta>
        {p.estado === "pausa" && <Etiqueta tono="aviso">En pausa</Etiqueta>}
      </div>

      {!d ? (
        <p className="t3">Todavía no ha llenado sus datos. Los llena desde su hoja, en «Mi pago de apoyo».</p>
      ) : (
        <>
          {d.estado === "corregir" && d.motivo && (
            <div className="espera error">
              <b>Le pediste que corrija</b>
              <p>{d.motivo}</p>
            </div>
          )}
          <dl className="datos-panel">
            <div>
              <dt>Edad</dt>
              <dd>{d.mayor ? "Mayor de edad" : "Menor de edad"}</dd>
            </div>
            <div>
              <dt>Documento</dt>
              <dd className="mono">{[d.tipoId, d.numeroId].filter(Boolean).join(" ") || "—"}</dd>
            </div>
            <div>
              <dt>Recibe por</dt>
              <dd>
                {d.metodo === "llave" ? `Llave ${NOMBRE_LLAVE[d.llaveTipo ?? ""] ?? ""}` : `Cuenta de ${d.tipoCuenta ?? ""}`}
                <span className="mono dato-sub">{(d.metodo === "llave" ? d.llave : d.cuenta) || "—"}</span>
              </dd>
            </div>
            <div>
              <dt>Banco</dt>
              <dd>{d.banco || "—"}</dd>
            </div>
            <div>
              <dt>A nombre de</dt>
              <dd>{d.titular || "—"}</dd>
            </div>
            <div>
              <dt>Certificado</dt>
              <dd>
                {!d.mayor ? (
                  "No aplica (menor de edad)"
                ) : d.certificado ? (
                  <a className="enlace" href={`/equipo/api/pagos/${p.id}/certificado`} target="_blank" rel="noopener noreferrer">
                    Ver el certificado<span className="solo-lector"> (se abre en otra pestaña)</span>
                  </a>
                ) : (
                  "Falta"
                )}
              </dd>
            </div>
            <div>
              <dt>Los envió</dt>
              <dd>{haceCuanto(d.enviadoEn)}</dd>
            </div>
            <div>
              <dt>Se borran</dt>
              <dd>{d.borrarEn ? elDia(d.borrarEn) : "—"}</dd>
            </div>
          </dl>
        </>
      )}

      <div className="acciones-panel">
        <div className="fila-botones">
          {d && d.estado !== "aprobado" && (
            <button type="button" className="btn peq prim" disabled={ocupado} onClick={aprobar}>
              Aprobar datos
            </button>
          )}
          {d && (
            <button type="button" className="btn peq" disabled={ocupado} onClick={() => setDialogo("corregir")}>
              Pedir corrección
            </button>
          )}
          <button type="button" className="btn peq" disabled={ocupado} onClick={() => setDialogo("programar")}>
            Programar pago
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

      <section aria-labelledby="t-pagos-persona">
        <h3 id="t-pagos-persona" tabIndex={-1}>
          Pagos
        </h3>
        {visibles.length === 0 ? (
          <p className="t3">Ningún pago todavía.</p>
        ) : (
          <ul className="lista-pagos">
            {visibles.map((x) => {
              const [t, tn] = ESTADO_PAGO[x.estado];
              return (
                <li key={x.id}>
                  <div className="pago-cab">
                    <b className="num">{dinero(x.monto, x.moneda)}</b>
                    <Etiqueta tono={tn}>{t}</Etiqueta>
                  </div>
                  <span className="t3">
                    {diaLargoYHora(x.programadoEn)}
                    {x.aNombre ? ` · a nombre de ${x.aNombre}` : ""}
                    {x.concepto ? ` · ${x.concepto}` : ""}
                    {x.estado === "pagado" && x.pagadoEn ? ` · enviado ${haceCuanto(x.pagadoEn)}` : ""}
                  </span>
                  {x.estado === "aprobado" && (
                    <div className="fila-botones">
                      <button type="button" className="btn peq" onClick={() => setPregunta({ pago: x, a: "pagado" })}>
                        Marcar enviado
                      </button>
                      <button type="button" className="btn peq peligro-suave" onClick={() => setPregunta({ pago: x, a: "anulado" })}>
                        Anular
                      </button>
                    </div>
                  )}
                </li>
              );
            })}
          </ul>
        )}
      </section>

      <DialogoForm
        abierto={dialogo === "corregir"}
        cambiar={(v) => !v && setDialogo(null)}
        titulo={`Pedirle a ${p.nombre} que corrija`}
        descripcion="Lo verá en su hoja, junto a sus datos. Mientras tanto no se le puede pagar."
        boton="Enviar"
        focoInicial={motivo}
        enviar={async (f) => {
          const texto = String(f.get("motivo") ?? "").trim();
          if (texto.length < 3) return "Escribe qué debe corregir.";
          await api.post(`/pagos/${p.id}/datos`, { corregir: texto });
          await recargar();
          setAviso(`Le pediste a ${p.nombre} que corrija sus datos.`);
        }}
      >
        <div className="campo-form">
          <label htmlFor="pg-motivo">Qué debe corregir</label>
          <textarea ref={motivo} id="pg-motivo" name="motivo" className="control area" maxLength={300} />
        </div>
      </DialogoForm>

      <DialogoForm
        abierto={dialogo === "programar"}
        cambiar={(v) => !v && setDialogo(null)}
        titulo={`Programar el pago de ${p.nombre}`}
        descripcion="La persona lo ve en su hoja con el día y la hora. El pago lo haces tú desde tu banco."
        boton="Aprobar y programar"
        focoInicial={monto}
        enviar={async (f) => {
          const v = (k: string) => String(f.get(k) ?? "").trim();
          // En pesos van enteros y el punto es de miles (150.000); en dólares la coma o el punto separan los centavos.
          const crudo = v("monto").replace(/[\s$]/g, "");
          const cantidad = v("moneda") === "COP" ? Number(crudo.replace(/[.,]/g, "")) : parseFloat(crudo.replace(",", "."));
          const cuando = msDeColombia(v("dia"), v("hora"));
          if (!(cantidad > 0)) return "Escribe el monto.";
          if (!Number.isFinite(cuando)) return "Elige el día y la hora.";
          if (v("aNombre").length < 3) return "Escribe a nombre de quién va.";
          await api.post(`/pagos/${p.id}/nuevo`, {
            monto: cantidad,
            moneda: v("moneda"),
            programadoEn: cuando,
            aNombre: v("aNombre"),
            concepto: v("concepto"),
          });
          await recargar();
          setAviso(`Pago programado. ${p.nombre} ya lo ve en su hoja.`);
        }}
      >
        <div className="dos-campos">
          <div className="campo-form">
            <label htmlFor="pn-monto">Monto</label>
            <input ref={monto} id="pn-monto" name="monto" className="control num" inputMode="decimal" autoComplete="off" />
          </div>
          <div className="campo-form">
            <label htmlFor="pn-moneda">Moneda</label>
            <select id="pn-moneda" name="moneda" className="control" defaultValue="COP">
              <option value="COP">Pesos (COP)</option>
              <option value="USD">Dólares (USD)</option>
            </select>
          </div>
        </div>
        <div className="dos-campos">
          <div className="campo-form">
            <label htmlFor="pn-dia">Día</label>
            <input id="pn-dia" name="dia" type="date" className="control" defaultValue={fechaDe(Date.now())} />
          </div>
          <div className="campo-form">
            <label htmlFor="pn-hora">Hora (Colombia)</label>
            <input id="pn-hora" name="hora" type="time" className="control" defaultValue="15:00" />
          </div>
        </div>
        <div className="campo-form">
          <label htmlFor="pn-nombre">A nombre de</label>
          <input id="pn-nombre" name="aNombre" className="control" maxLength={100} defaultValue={d?.titular ?? ""} />
        </div>
        <div className="campo-form">
          <label htmlFor="pn-concepto">Concepto (opcional)</label>
          <input id="pn-concepto" name="concepto" className="control" maxLength={120} placeholder="Apoyo por las pruebas de la 2.2.0" />
        </div>
      </DialogoForm>

      <Confirmar
        abierto={pregunta !== null}
        cambiar={(v) => !v && setPregunta(null)}
        titulo={pregunta?.a === "pagado" ? "Marcar el pago como enviado" : "Anular este pago"}
        texto={
          pregunta?.a === "pagado"
            ? `${p.nombre} lo verá como enviado. Si no quedan pagos programados, sus datos se borran solos en 30 días.`
            : "El pago desaparece de la hoja de la persona. No se puede deshacer; si te equivocaste, prográmalo de nuevo."
        }
        boton={pregunta?.a === "pagado" ? "Marcar enviado" : "Anular el pago"}
        peligro={pregunta?.a === "anulado"}
        focoDespues={() => document.getElementById("t-pagos-persona")}
        hacer={async () => {
          if (!pregunta) return;
          await api.post(`/pagos/pago/${pregunta.pago.id}/estado`, { estado: pregunta.a });
          await recargar();
          setAviso(pregunta.a === "pagado" ? "Pago marcado como enviado." : "Pago anulado.");
        }}
      />
    </PanelDetalle>
  );
}
