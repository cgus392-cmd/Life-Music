import { useRef, useState, type RefObject } from "react";
import { api, type MiSolicitud, type Yo } from "../../datos/api";
import { diaLargoYHora, elDia, fechaLarga, fechaDe } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, DialogoForm, Estado, Etiqueta } from "../comun";
import { VerActa } from "../equipo/piezas";
import { TusConexiones } from "./TusConexiones";

// Tus datos (bloque 7): lo que la Sala guarda de la persona, la descarga en un archivo, los pedidos de corregir o
// borrar (con el plazo que tiene CG para responder: 15 días hábiles, Ley 1581) y sus documentos: la política que
// aceptó y su acta, si la firmó. Los aparatos con la sesión abierta se cierran desde el diálogo de la cuenta.

const QUE_PIDE: Record<MiSolicitud["tipo"], string> = {
  corregir: "Corregir tus datos",
  borrar: "Borrar tus datos",
};

const GUARDA = [
  ["Tu perfil", "Nombre, correo, cargo y jornada."],
  ["Tu teléfono de pruebas", "Marca, modelo y versión de Android."],
  ["Tu trabajo", "Lo que marcaste en cada toma, tus incidencias, ideas y sugerencias."],
  ["Tu pago de apoyo", "Cifrado. Solo se ve cómo recibes y los 4 últimos números."],
  ["Tus entradas", "Los aparatos con los que entraste y la bitácora de lo que hiciste."],
] as const;

export function TusDatos({
  titulo,
  yo,
  abrirAparatos,
}: {
  titulo: RefObject<HTMLHeadingElement | null>;
  yo: Yo;
  abrirAparatos: () => void;
}) {
  const lectura = useDatos<{ solicitudes: MiSolicitud[] }>("/solicitudes", 10 * 60_000);
  const [bajando, setBajando] = useState(false);
  const [aviso, setAviso] = useState("");
  const [pidiendo, setPidiendo] = useState<MiSolicitud["tipo"] | null>(null);
  const [viendoActa, setViendoActa] = useState(false);
  const detalle = useRef<HTMLTextAreaElement>(null);

  const descargar = async () => {
    setBajando(true);
    setAviso("");
    try {
      await api.bajar("/mis-datos", "mis-datos-lifemusic-equipo.json");
      setAviso("Listo: el archivo quedó en tus descargas. La descarga queda anotada en tu historial.");
    } catch (e) {
      setAviso(mensajeDe(e));
    } finally {
      setBajando(false);
    }
  };

  const pedir = async (f: FormData) => {
    const tipo = pidiendo!;
    const texto = String(f.get("detalle") ?? "").trim();
    if (tipo === "corregir" && texto.length < 3) {
      detalle.current?.focus();
      return "Cuéntale a CG qué dato hay que corregir y cómo debe quedar.";
    }
    await api.post("/solicitudes", { tipo, detalle: texto });
    await lectura.recargar();
    setAviso(tipo === "borrar" ? "Pedido enviado. CG te responde por escrito antes del plazo." : "Pedido enviado. CG lo corrige y te responde antes del plazo.");
  };

  const lista = lectura.datos?.solicitudes ?? null;
  const hoy = fechaDe(Date.now());
  const aparatos = yo.aparatos.length;

  return (
    <div className="vista">
      <CabeceraVista titulo="Tus datos" refTitulo={titulo} sub="Lo que la Sala guarda de ti, y cómo pedir cambios" />
      <p className="t3 estado-accion" role="status">
        {aviso}
      </p>
      <div className="rejilla-datos">
        <div className="columna-equipo">
          <section className="caja" aria-labelledby="t-guarda">
            <div className="tarjeta-cab">
              <h2 id="t-guarda">Lo que la Sala guarda de ti</h2>
            </div>
            <div className="sep" />
            <div className="tarjeta-cuerpo cuerpo-apilado">
              <dl className="datos-panel">
                {GUARDA.map(([que, detalleQue]) => (
                  <div key={que}>
                    <dt>{que}</dt>
                    <dd>{detalleQue}</dd>
                  </div>
                ))}
              </dl>
              <div className="fila-botones">
                <button type="button" className="btn prim" onClick={() => void descargar()} disabled={bajando}>
                  {bajando ? "Preparando…" : "Descargar mis datos"}
                </button>
                <span className="t3">Un archivo JSON con todo lo de arriba.</span>
              </div>
            </div>
          </section>

          <section className="caja" aria-labelledby="t-pedidos">
            <div className="tarjeta-cab apilada">
              <h2 id="t-pedidos">Pedir un cambio</h2>
              <span className="t3 sub">CG tiene 15 días hábiles para responderte, por escrito.</span>
            </div>
            <div className="sep" />
            <div className="tarjeta-cuerpo cuerpo-apilado">
              <div className="fila-botones">
                <button type="button" className="btn" onClick={() => setPidiendo("corregir")}>
                  Pedir que corrijan algo
                </button>
                <button type="button" className="btn" onClick={() => setPidiendo("borrar")}>
                  Pedir que borren mis datos
                </button>
              </div>
            </div>
            {!lista ? (
              <Estado error={lectura.error} recargar={lectura.recargar} que="tus pedidos" />
            ) : (
              lista.length > 0 && (
                <>
                  <div className="sep" />
                  <ul className="lista-simple en-tarjeta" aria-label="Lo que has pedido">
                    {lista.map((s) => (
                      <li key={s.id}>
                        <div className="pago-cab">
                          <b>{QUE_PIDE[s.tipo]}</b>
                          {s.respondida_en ? <Etiqueta tono="ok">Respondida</Etiqueta> : <Etiqueta tono="aviso">Esperando a CG</Etiqueta>}
                        </div>
                        {s.detalle && <span className="cita">«{s.detalle}»</span>}
                        <span className="t3 dato-sub">
                          Lo pediste {elDia(s.creada_en)} ·{" "}
                          {s.respondida_en ? (
                            `respondida el ${diaLargoYHora(s.respondida_en)}`
                          ) : (
                            <span className={s.vence < hoy ? "plazo vencido" : "plazo"}>
                              {s.vence < hoy ? `el plazo venció el ${fechaLarga(s.vence)}` : `CG responde a más tardar el ${fechaLarga(s.vence)}`}
                            </span>
                          )}
                        </span>
                      </li>
                    ))}
                  </ul>
                </>
              )
            )}
          </section>
        </div>

        <div className="columna-equipo">
          <section className="caja" aria-labelledby="t-documentos">
            <div className="tarjeta-cab">
              <h2 id="t-documentos">Tus documentos</h2>
            </div>
            <div className="sep" />
            <div className="tarjeta-cuerpo cuerpo-apilado">
              <dl className="datos-panel">
                <div>
                  <dt>Política de datos</dt>
                  <dd>
                    {yo.politica.aceptada ? `Aceptaste la versión ${yo.politica.aceptada}` : "Sin aceptar"}
                    {yo.politica.aceptada !== null && yo.politica.aceptada < yo.politica.version && (
                      <span className="dato-sub t3">Hay una versión nueva ({yo.politica.version}).</span>
                    )}
                  </dd>
                </div>
                <div>
                  <dt>Acta</dt>
                  <dd>{yo.acta.firmada ? (yo.acta.contrafirmada ? `Firmada · ${yo.acta.folio ?? ""}` : "Firmada; falta la firma de CG") : "Sin acta: entraste aceptando la política"}</dd>
                </div>
              </dl>
              <div className="fila-botones">
                <a className="btn" href="/equipo/politica" target="_blank" rel="noopener">
                  Leer la política
                </a>
                {yo.acta.firmada && (
                  <button type="button" className="btn" onClick={() => setViendoActa(true)}>
                    Ver mi acta
                  </button>
                )}
              </div>
            </div>
          </section>

          <TusConexiones />

          <section className="caja" aria-labelledby="t-aparatos">
            <div className="tarjeta-cab">
              <h2 id="t-aparatos">Tus aparatos</h2>
              <span className="t3">{aparatos === 1 ? "1 con la sesión abierta" : `${aparatos} con la sesión abierta`}</span>
            </div>
            <div className="sep" />
            <div className="tarjeta-cuerpo cuerpo-apilado">
              <p className="t2">Si entraste desde un aparato que ya no usas, cierra su sesión.</p>
              <div className="fila-botones">
                <button type="button" className="btn" onClick={abrirAparatos}>
                  Administrar aparatos
                </button>
              </div>
            </div>
          </section>
        </div>
      </div>

      <DialogoForm
        abierto={pidiendo !== null}
        cambiar={(v) => !v && setPidiendo(null)}
        titulo={pidiendo === "borrar" ? "Pedir que borren tus datos" : "Pedir que corrijan algo"}
        descripcion={
          pidiendo === "borrar"
            ? "CG borra lo que la ley no le obligue a guardar (por ejemplo, los pagos ya hechos) y te responde por escrito. Si sigues en el equipo, sin tus datos no podrás entrar a la Sala."
            : "Escribe qué dato está mal y cómo debe quedar."
        }
        boton="Enviar el pedido"
        peligro={pidiendo === "borrar"}
        focoInicial={detalle}
        enviar={pedir}
      >
        <div className="campo-form">
          <label htmlFor="sol-detalle">{pidiendo === "borrar" ? "¿Algo que CG deba saber? (opcional)" : "¿Qué hay que corregir?"}</label>
          <textarea ref={detalle} id="sol-detalle" name="detalle" className="control area" maxLength={600} rows={4} />
        </div>
      </DialogoForm>
      <VerActa id={null} abierto={viendoActa} cambiar={setViendoActa} propia />
    </div>
  );
}
