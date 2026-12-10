import { useCallback, useEffect, useRef, useState, type FormEvent, type ReactNode, type RefObject } from "react";
import { api, ErrorApi, type Hoja as DatosHoja, type Marca, type PuntoHoja, type Telefono, type TomaHoja, type Yo } from "../../datos/api";
import { diaLargoYHora, haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useParadaActual } from "../../datos/recorrido";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, DialogoForm, enfocarFila, Estado, Etiqueta, guardarElegida, leerElegida, PanelDetalle } from "../comun";
import { NotasDeCG } from "./NotasDeCG";
import { GRUPO, LoQueVes, MARCA, MARCAS_TELEFONO, nombreToma, ORDEN_GRUPOS, POR_PROBAR, REQUIERE, VERSIONES_ANDROID } from "./piezas";

// Mi hoja de pruebas (bloque 7): la toma al aire con su APK y sus puntos. Cada punto se abre a la derecha con sus
// pasos y lo que debe pasar, y se marca ahí: funciona, falla (con nota) o no pude. Se marca a cualquier hora
// (decisión de CG, 18-10); solo la pausa lo impide. Una falla abre sola su incidencia en la Sala de CG.

const dosCifras = (n: number) => String(n).padStart(2, "0");
const plural = (n: number, uno: string, varios: string) => `${n} ${n === 1 ? uno : varios}`;
// Los pasos vienen en un solo texto: se parten donde termina una frase y empieza otra.
const partirPasos = (t: string | null) =>
  (t ?? "")
    .split(/(?<=[.!?»])\s+(?=[A-ZÁÉÍÓÚÑ¿¡«])/)
    .map((s) => s.trim())
    .filter(Boolean);

export function Hoja({ titulo, yo }: { titulo: RefObject<HTMLHeadingElement | null>; yo: Yo }) {
  const lectura = useDatos<DatosHoja>("/hoja", 5 * 60_000);
  const [elegida, setElegida] = useState<string | null>(leerElegida);
  const [cambiandoTel, setCambiandoTel] = useState(false);
  const [aviso, setAviso] = useState("");
  const pausa = yo.yo.estado === "pausa";
  const hoja = lectura.datos;

  // Recorrido guiado: «Un punto» señala el primero de la tabla; para «Marcar» se abre ese punto (si no hay otro abierto).
  const primerPunto = hoja?.toma ? ORDEN_GRUPOS.flatMap((g) => hoja.pruebas.filter((p) => p.grupo === g))[0]?.id ?? null : null;
  const parada = useParadaActual();
  useEffect(() => {
    if (parada === "hoja:marcar" && primerPunto && !elegida) {
      setElegida(primerPunto);
      guardarElegida(primerPunto);
    }
  }, [parada, primerPunto, elegida]);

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

  if (!hoja) {
    return (
      <div className="vista">
        <CabeceraVista titulo="Mi hoja de pruebas" refTitulo={titulo} />
        <Estado error={lectura.error} recargar={lectura.recargar} que="tu hoja de pruebas" />
      </div>
    );
  }

  // La primera vez: con qué teléfono prueba. Sin eso el servidor no deja marcar.
  if (!hoja.telefono) {
    return (
      <div className="vista">
        <CabeceraVista titulo="Mi hoja de pruebas" refTitulo={titulo} sub="Primero, tu teléfono" />
        <PrimerTelefono pausa={pausa} listo={lectura.recargar} />
      </div>
    );
  }

  const t = hoja.toma;
  const r = hoja.resumen;
  const marcados = r ? r.total - r.faltan : 0;
  const abierto = hoja.pruebas.find((p) => p.id === elegida) ?? null;

  // Después de marcar: la hoja se pone al día y el panel pasa al siguiente punto sin marcar.
  const alMarcar = async (id: string, estado: Marca) => {
    const orden = hoja.pruebas;
    const desde = orden.findIndex((p) => p.id === id);
    const pendientes = [...orden.slice(desde + 1), ...orden.slice(0, desde)].filter((p) => !p.mio);
    await lectura.recargar();
    const guardado = `Guardado: ${MARCA[estado][0].toLowerCase()}.${estado === "falla" ? " CG ya la ve en su Sala." : ""}`;
    const siguiente = pendientes[0];
    if (siguiente) {
      setAviso(`${guardado} Sigue el punto ${dosCifras(siguiente.orden)}.`);
      abrir(siguiente.id);
    } else {
      setAviso(`${guardado} Marcaste todos los puntos de esta toma. ¡Gracias!`);
      cerrar();
    }
  };
  const alFallar = (e: unknown) => {
    if (e instanceof ErrorApi && (e.codigo === "toma-cerrada" || e.codigo === "sin-telefono")) void lectura.recargar();
  };

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Mi hoja de pruebas"
        refTitulo={titulo}
        sub={t ? `Toma ${nombreToma(t.numero)} · ${marcados} de ${r?.total ?? 0} marcados` : "Sin toma para probar"}
      />
      <p className="t3 estado-accion" role="status">
        {aviso}
      </p>
      <div className="rejilla-datos" aria-busy={lectura.actualizando || undefined}>
        <div className="columna-equipo">
          <NotasDeCG />
          {t ? <TarjetaToma toma={t} trae={hoja.trae} /> : <SinToma ultima={hoja.ultimaPublicada} />}
          {t && hoja.pruebas.length > 0 && (
            <section className="caja" aria-labelledby="t-puntos">
              <div className="tarjeta-cab">
                <h2 id="t-puntos">Los puntos</h2>
                <span className="t3">{plural(hoja.pruebas.length, "punto", "puntos")}</span>
              </div>
              <p className="t3 tarjeta-cuerpo sin-arriba">
                Toca un punto para ver sus pasos y marcar lo que pasó en tu teléfono. Lo que marques se guarda solo.
              </p>
              <div className="tabla-marco sin-borde con-filas">
                <table className="tabla">
                  <caption className="solo-lector">Los puntos de la toma, en orden, con lo que marcaste en cada uno</caption>
                  <thead>
                    <tr>
                      <th scope="col" className="col-n">
                        Nº
                      </th>
                      <th scope="col">Punto</th>
                      <th scope="col">Resultado</th>
                    </tr>
                  </thead>
                  {ORDEN_GRUPOS.map((g) => {
                    const suyos = hoja.pruebas.filter((p) => p.grupo === g);
                    if (!suyos.length) return null;
                    return (
                      <tbody key={g}>
                        <tr className="fila-grupo">
                          <th scope="colgroup" colSpan={3}>
                            {GRUPO[g]} <span className="t3">· {plural(suyos.length, "punto", "puntos")}</span>
                          </th>
                        </tr>
                        {suyos.map((p) => {
                          const [texto, tono] = p.mio ? MARCA[p.mio.estado] : POR_PROBAR;
                          const sel = p.id === elegida;
                          return (
                            <tr key={p.id} className={sel ? "sel" : undefined} onClick={() => abrir(p.id)}>
                              <td className="mono t3 col-n">{dosCifras(p.orden)}</td>
                              <th scope="row">
                                <button
                                  type="button"
                                  id={`fila-${p.id}`}
                                  className="fila-boton"
                                  data-recorrido={p.id === primerPunto ? "hoja:punto" : undefined}
                                  aria-expanded={sel}
                                  onClick={(e) => {
                                    e.stopPropagation();
                                    abrir(p.id);
                                  }}
                                >
                                  {p.titulo}
                                </button>
                              </th>
                              <td>
                                <Etiqueta tono={tono}>{texto}</Etiqueta>
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    );
                  })}
                </table>
              </div>
            </section>
          )}
        </div>

        {abierto ? (
          <DetallePunto key={abierto.id} punto={abierto} pausa={pausa} cerrar={cerrar} alMarcar={alMarcar} alFallar={alFallar} />
        ) : (
          <div className="columna-equipo">
            {r && t && <Avance r={r} />}
            <section className="caja" aria-labelledby="t-telefono">
              <div className="tarjeta-cab">
                <h2 id="t-telefono">Tu teléfono</h2>
                <button type="button" className="btn peq" onClick={() => setCambiandoTel(true)} disabled={pausa}>
                  Cambiar
                </button>
              </div>
              <div className="sep" />
              <p className="tarjeta-cuerpo">
                <b>
                  {hoja.telefono.marca} {hoja.telefono.modelo}
                </b>
                <span className="t3"> · Android {hoja.telefono.android}</span>
              </p>
            </section>
            <LoQueVes rol={yo.yo.rol} pausa={pausa} />
          </div>
        )}
      </div>

      <DialogoForm
        abierto={cambiandoTel}
        cambiar={setCambiandoTel}
        titulo="Cambiar de teléfono"
        descripcion="Lo que marques desde ahora queda con el teléfono nuevo. Lo de antes se queda con el anterior."
        boton="Guardar el teléfono"
        enviar={async (f) => {
          const malo = await guardarTelefono(f);
          if (malo) return malo;
          await lectura.recargar();
          setAviso("Tu teléfono quedó guardado.");
        }}
      >
        <CamposTelefono actual={hoja.telefono} />
      </DialogoForm>
    </div>
  );
}

async function guardarTelefono(f: FormData): Promise<string | void> {
  const marca = String(f.get("marca") ?? "").trim();
  const modelo = String(f.get("modelo") ?? "").trim();
  const android = String(f.get("android") ?? "");
  if (!marca) return "Escribe la marca del teléfono.";
  if (!modelo) return "Escribe el modelo, como sale en Ajustes › Acerca del teléfono.";
  if (!android) return "Elige la versión de Android.";
  await api.post("/telefono", { marca, modelo, android });
}

function CamposTelefono({ actual }: { actual: Telefono | null }) {
  return (
    <>
      <div className="campo-form">
        <label htmlFor="tel-marca">Marca</label>
        <input id="tel-marca" name="marca" className="control" list="tel-marcas" maxLength={40} autoComplete="off" defaultValue={actual?.marca ?? ""} />
        <datalist id="tel-marcas">
          {MARCAS_TELEFONO.map((m) => (
            <option key={m} value={m} />
          ))}
        </datalist>
      </div>
      <div className="campo-form">
        <label htmlFor="tel-modelo">Modelo</label>
        <input id="tel-modelo" name="modelo" className="control" maxLength={60} autoComplete="off" defaultValue={actual?.modelo ?? ""} aria-describedby="tel-modelo-ayuda" />
        <span id="tel-modelo-ayuda" className="ayuda">
          Escríbelo como sale en Ajustes › Acerca del teléfono.
        </span>
      </div>
      <div className="campo-form">
        <label htmlFor="tel-android">Versión de Android</label>
        <select id="tel-android" name="android" className="control" defaultValue={actual?.android ?? ""}>
          <option value="" disabled>
            Elige la versión
          </option>
          {VERSIONES_ANDROID.map((v) => (
            <option key={v} value={v}>
              Android {v}
            </option>
          ))}
        </select>
      </div>
    </>
  );
}

function PrimerTelefono({ pausa, listo }: { pausa: boolean; listo: () => Promise<void> }) {
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const enviar = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setOcupado(true);
    setError("");
    try {
      const malo = await guardarTelefono(new FormData(e.currentTarget));
      if (malo) setError(malo);
      else await listo();
    } catch (err) {
      setError(mensajeDe(err));
    } finally {
      setOcupado(false);
    }
  };
  return (
    <section className="caja hoja-angosta" aria-labelledby="t-primer-tel">
      <div className="tarjeta-cab apilada">
        <h2 id="t-primer-tel">¿Con qué teléfono pruebas?</h2>
        <span className="t3 sub">
          Vale oro: Life Music tiene que funcionar en todos los teléfonos, no solo en uno. Se pregunta una sola vez.
        </span>
      </div>
      <div className="sep" />
      <form className="formulario tarjeta-cuerpo" onSubmit={enviar} noValidate>
        <CamposTelefono actual={null} />
        {error && (
          <p className="error-form" role="alert">
            {error}
          </p>
        )}
        {pausa && <p className="t3">Tu cargo está en pausa: podrás guardarlo cuando CG lo reanude.</p>}
        <div className="fila-botones">
          <button type="submit" className="btn prim grande" disabled={ocupado || pausa}>
            {ocupado ? "Un momento…" : "Guardar y ver mi hoja"}
          </button>
        </div>
      </form>
    </section>
  );
}

function TarjetaToma({ toma, trae }: { toma: TomaHoja; trae: DatosHoja["trae"] }) {
  // La toma privada se baja de la API de la Sala, con la sesión; si no, es una versión de prueba en GitHub.
  const privada = !!toma.enlace && toma.enlace.startsWith("/equipo/api/");
  return (
    <section className="caja" aria-labelledby="t-toma" data-recorrido="hoja:toma">
      <div className="tarjeta-cab apilada">
        <h2 id="t-toma">Toma {nombreToma(toma.numero)}</h2>
        <span className="t3 sub">
          Life Music {toma.version ?? ""} · salió el {diaLargoYHora(toma.creadaEn)}
        </span>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo toma-cuerpo">
        {toma.trae && <p className="t2">{toma.trae}</p>}
        {trae.length > 0 && (
          <div className="etiquetas" aria-label="Ideas que trae">
            {trae.map((i) => (
              <Etiqueta key={i.id}>{i.titulo}</Etiqueta>
            ))}
          </div>
        )}
        <div className="fila-botones">
          {toma.enlace ? (
            privada ? (
              <a className="btn prim" href={toma.enlace} download>
                Bajar el APK de prueba
              </a>
            ) : (
              <a className="btn prim" href={toma.enlace} target="_blank" rel="noopener noreferrer">
                Bajar el APK de prueba
              </a>
            )
          ) : (
            <span className="t3">El APK de prueba todavía no está listo. CG avisa cuando lo suba.</span>
          )}
          {toma.apk && <span className="t3 mono apk-nombre">{toma.apk}</span>}
        </div>
        {privada && <p className="ayuda">Es solo para el equipo: no lo compartas.</p>}
      </div>
    </section>
  );
}

function SinToma({ ultima }: { ultima: TomaHoja | null }) {
  return (
    <section className="caja" aria-labelledby="t-sin-toma">
      <div className="tarjeta-cab">
        <h2 id="t-sin-toma">Sin toma para probar</h2>
      </div>
      <div className="sep" />
      <div className="caja-vacia">
        <p className="t2">
          {ultima?.publicadaEn
            ? `La última que se publicó fue ${nombreToma(ultima.numero)}, el ${diaLargoYHora(ultima.publicadaEn)}.`
            : "Todavía no se ha publicado ninguna toma."}
        </p>
        <p className="t3">Cuando CG suba la próxima, aquí aparecen su APK y tu hoja de pruebas.</p>
      </div>
    </section>
  );
}

function Avance({ r }: { r: NonNullable<DatosHoja["resumen"]> }) {
  const marcados = r.total - r.faltan;
  const lineas: [string, ReactNode][] = [
    ["Funcionan", r.funciona],
    ["Fallas", r.falla ? `${r.falla} · CG ya las ve` : 0],
    ["No pude", r.noPude],
    ["Por probar", r.faltan],
  ];
  return (
    <section className="caja" aria-labelledby="t-avance">
      <div className="tarjeta-cab">
        <h2 id="t-avance">Mi avance</h2>
        <span className="t3">
          {marcados} de {r.total}
        </span>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo avance">
        <div className="barra-avance" role="img" aria-label={`${marcados} de ${r.total} puntos marcados`}>
          <span style={{ width: `${r.total ? (marcados / r.total) * 100 : 0}%` }} />
        </div>
        <dl className="datos-panel">
          {lineas.map(([que, cuanto]) => (
            <div key={que}>
              <dt>{que}</dt>
              <dd>{cuanto}</dd>
            </div>
          ))}
        </dl>
      </div>
    </section>
  );
}

function DetallePunto({
  punto,
  pausa,
  cerrar,
  alMarcar,
  alFallar,
}: {
  punto: PuntoHoja;
  pausa: boolean;
  cerrar: () => void;
  alMarcar: (id: string, estado: Marca) => Promise<void>;
  alFallar: (e: unknown) => void;
}) {
  const [nota, setNota] = useState(punto.mio?.nota ?? "");
  const [ocupado, setOcupado] = useState<Marca | null>(null);
  const [error, setError] = useState("");
  const campo = useRef<HTMLTextAreaElement>(null);
  const pasos = partirPasos(punto.pasos);
  const requiere = punto.requiere ? REQUIERE[punto.requiere] : null;

  const marcar = async (estado: Marca) => {
    const limpia = nota.trim();
    if (estado === "falla" && limpia.length < 3) {
      setError("Para una falla, escribe qué pasó (al menos 3 letras): en qué paso y qué viste.");
      campo.current?.focus();
      return;
    }
    setOcupado(estado);
    setError("");
    try {
      await api.post(`/pruebas/${punto.id}/marcar`, { estado, nota: limpia });
      await alMarcar(punto.id, estado);
    } catch (e) {
      setError(mensajeDe(e));
      alFallar(e);
    } finally {
      setOcupado(null);
    }
  };

  return (
    <PanelDetalle suelto etiqueta={`Punto ${dosCifras(punto.orden)} · ${GRUPO[punto.grupo]}`} titulo={punto.titulo} alCerrar={cerrar}>
      {punto.idea && <p className="t3">De la idea «{punto.idea}».</p>}
      {pasos.length > 0 && (
        <div>
          <h3>Pasos</h3>
          <ol className="pasos-punto">
            {pasos.map((s, i) => (
              <li key={i}>{s}</li>
            ))}
          </ol>
        </div>
      )}
      {punto.espera && (
        <div className="debe-pasar">
          <b>Debe pasar</b>
          <p>{punto.espera}</p>
        </div>
      )}
      {requiere && <p className="t2">{requiere} Si no lo tienes, marca «No pude».</p>}

      {punto.mio && (
        <p className="t3 marcado">
          Marcaste <Etiqueta tono={MARCA[punto.mio.estado][1]}>{MARCA[punto.mio.estado][0]}</Etiqueta> {haceCuanto(punto.mio.marcadoEn)}. Puedes
          cambiarlo.
        </p>
      )}

      <div className="campo-form">
        <label htmlFor={`nota-${punto.id}`}>Nota</label>
        <textarea
          ref={campo}
          id={`nota-${punto.id}`}
          className="control area"
          maxLength={500}
          rows={3}
          value={nota}
          onChange={(e) => setNota(e.target.value)}
          aria-describedby={`nota-ayuda-${punto.id}`}
          aria-invalid={error.startsWith("Para una falla") || undefined}
          placeholder="Por ejemplo: en el paso 2 la letra no se ilumina, se queda quieta."
          disabled={pausa}
        />
        <span id={`nota-ayuda-${punto.id}`} className="ayuda">
          Para una falla es obligatoria: en qué paso y qué viste. Para lo demás, si quieres.
        </span>
      </div>

      {error && (
        <p className="error-form" role="alert">
          {error}
        </p>
      )}
      {pausa ? (
        <p className="t3">Tu cargo está en pausa: puedes leer el punto, pero no marcarlo.</p>
      ) : (
        <div className="botones-marca" role="group" aria-label="¿Qué pasó?" data-recorrido="hoja:marcar">
          {(Object.keys(MARCA) as Marca[]).map((m) => (
            <button key={m} type="button" className={`btn grande marca-${m}`} disabled={ocupado !== null} onClick={() => void marcar(m)}>
              {ocupado === m ? "Guardando…" : MARCA[m][0]}
            </button>
          ))}
        </div>
      )}
    </PanelDetalle>
  );
}
