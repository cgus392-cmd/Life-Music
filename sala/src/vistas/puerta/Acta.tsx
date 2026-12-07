import { useEffect, useRef, useState, type ReactNode } from "react";
import { api, type Persona } from "../../datos/api";
import { fechaLarga } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { Logo } from "../../marca/Logo";
import { useTituloPagina } from "../Fuera";
import { DocumentoActa, type DocActa } from "./DocumentoActa";
import { Firma, type ControlFirma } from "./Firma";

// El acta del cargo temporal (con contratación encendida). El documento lo arma el SERVIDOR (actaDe):
// aquí solo se muestra. Las casillas y su texto son los de la Sala vieja, tal cual.

export function Acta({ persona, entrar, salir }: { persona: Persona; entrar: () => void; salir: () => void }) {
  useTituloPagina("Tu acta de compromiso");
  const [doc, setDoc] = useState<DocActa | null>(null);
  const [errorCarga, setErrorCarga] = useState("");
  const [nombre, setNombre] = useState(persona.nombre);
  const [documento, setDocumento] = useState("");
  const [casillas, setCasillas] = useState({ acepto: false, autorizo: false, mayor: false });
  const [firma, setFirma] = useState({ vacia: true, escrita: false, trazos: 0 });
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const control = useRef<ControlFirma>(null);

  useEffect(() => {
    api
      .get<{ doc: DocActa }>("/acta")
      .then((d) => setDoc(d.doc))
      .catch((e) => setErrorCarga(mensajeDe(e)));
  }, []);

  const listo = !firma.vacia && casillas.acepto && casillas.autorizo && casillas.mayor && nombre.trim().length >= 3;
  const estadoFirma = firma.escrita ? "Firma escrita lista" : firma.vacia ? "Sin firmar" : `Firma lista · ${firma.trazos} ${firma.trazos === 1 ? "trazo" : "trazos"}`;

  const firmar = async () => {
    const datos = control.current?.datos();
    if (!listo || !datos) return;
    setEnviando(true);
    setError("");
    try {
      await api.post("/acta/firmar", { nombre, documento, ...casillas, firma: datos });
      entrar();
    } catch (e) {
      setError(mensajeDe(e));
      setEnviando(false);
    }
  };

  const casilla = (k: keyof typeof casillas, texto: ReactNode) => (
    <label className="casilla">
      <input type="checkbox" checked={casillas[k]} onChange={(e) => setCasillas({ ...casillas, [k]: e.target.checked })} />
      <span>{texto}</span>
    </label>
  );
  const dias = persona.diaCargo?.total ?? null;

  return (
    <div className="pagina-documento">
      <header className="pagina-documento-cab">
        <Logo alto={20} />
        <ol className="pasos" aria-label="Pasos para entrar">
          <li>Pase validado</li>
          <li aria-current="step">Acta del cargo</li>
          <li>Sala</li>
        </ol>
      </header>

      <div className="acta-mesa">
        <article className="documento" aria-label="Acta de aceptación del cargo temporal">
          {!doc && <p className="t3">{errorCarga || "Cargando el acta…"}</p>}
          {doc && (
            <>
              <DocumentoActa doc={doc} />

              <div className="acta-campos">
                <div className="campo-form">
                  <label htmlFor="f-nombre">Nombre completo</label>
                  <input id="f-nombre" className="control" value={nombre} onChange={(e) => setNombre(e.target.value)} maxLength={100} placeholder="Como aparece en tu documento" />
                </div>
                <div className="campo-form">
                  <label htmlFor="f-doc">Documento (opcional)</label>
                  <input id="f-doc" className="control" value={documento} onChange={(e) => setDocumento(e.target.value)} maxLength={30} placeholder="C.C. o C.E." aria-describedby="f-doc-ayuda" />
                  <p id="f-doc-ayuda" className="ayuda">
                    Se guarda tapado; solo CG lo ve completo.
                  </p>
                </div>
              </div>

              <div className="acta-firmas">
                <div>
                  <p className="etiqueta-campo">Firma de quien acepta</p>
                  <Firma ref={control} alCambiar={setFirma} etiqueta="Espacio para firmar con el dedo o el mouse" />
                  <div className="firma-pie">
                    <span role="status">{estadoFirma}</span>
                    <span>
                      <button type="button" className="enlace" onClick={() => control.current?.escribir(nombre.trim())} disabled={nombre.trim().length < 3}>
                        Firmar escribiendo mi nombre
                      </button>
                      {" · "}
                      <button type="button" className="enlace" onClick={() => control.current?.borrar()}>
                        Borrar y repetir
                      </button>
                    </span>
                  </div>
                </div>
                <div>
                  <p className="etiqueta-campo">Firma de CG (producción)</p>
                  <div className="firma-pendiente">
                    <b>Pendiente.</b> CG firma desde su panel cuando tú firmes. Ahí el acta queda completa.
                  </div>
                </div>
              </div>

              <div className="casillas">
                {casilla("acepto", "Leí el acta completa y acepto el cargo temporal en estas condiciones.")}
                {casilla(
                  "autorizo",
                  <>
                    Autorizo a CG LABS a tratar mis datos personales (nombre, documento, firma, aparatos y actividad en la Sala) solo para gestionar este cargo, según la{" "}
                    <a className="enlace" href="/equipo/politica" target="_blank" rel="noopener">
                      Política de datos del equipo
                    </a>
                    .
                  </>,
                )}
                {casilla("mayor", "Soy mayor de edad.")}
              </div>

              {error && (
                <p className="error-form" role="alert">
                  {error}
                </p>
              )}
              <div className="fila-botones">
                <button type="button" className="btn prim grande" disabled={!listo || enviando} onClick={firmar}>
                  Firmar y aceptar el cargo
                </button>
                <span className="pie">Firma electrónica · Ley 527 de 1999 y Decreto 2364 de 2012</span>
              </div>
            </>
          )}
        </article>

        <aside className="acta-lado">
          {dias !== null && persona.desde && persona.hasta && (
            <section className="caja acta-ficha">
              <h2>Tu temporada</h2>
              <p className="grande">{dias} días</p>
              <p className="t3">
                Del {fechaLarga(persona.desde)} al {fechaLarga(persona.hasta)}.
              </p>
            </section>
          )}
          <section className="caja acta-ficha">
            <h2>Cómo queda guardada</h2>
            <p className="t2">
              El acta y tu firma se guardan juntas con una huella <span className="mono">SHA-256</span>. Si alguien cambiara una sola coma del acta, la huella dejaría de coincidir.
            </p>
            <p className="t2">Cuando CG firme, puedes guardar una copia en PDF desde la Sala.</p>
          </section>
          <section className="caja acta-ficha">
            <h2>Antes de firmar</h2>
            <p className="t2">Si algo del acta no te cuadra, no firmes todavía y habla con CG. Este aparato queda esperando.</p>
            <button type="button" className="btn" onClick={salir}>
              Salir por ahora
            </button>
          </section>
        </aside>
      </div>
    </div>
  );
}
