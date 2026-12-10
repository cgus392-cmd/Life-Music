import { useState } from "react";
import { api, type Borrador, type DatosBorradores } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { diaYHora } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Confirmar, Estado, Etiqueta } from "../comun";

// «Publicar» de verdad (decisión 2 de la ficha, 04-12). Una sesión deja el release en BORRADOR en GitHub y CG lo
// publica aquí: el Worker lo hace con la clave GITHUB_PUBLICAR, que CG crea y guarda (docs/sala/publicar.md).
// Así la orden de publicar sale de CG y no de algo que una sesión lea. Queda en la bitácora.

const megas = (bytes: number) => `${cifra(Math.max(1, Math.round(bytes / 1_000_000)))} MB`;

export function Borradores({ alPublicar }: { alPublicar: () => void }) {
  const lectura = useDatos<DatosBorradores>("/borradores", 5 * 60_000);
  const [hecho, setHecho] = useState<{ tag: string; url: string } | null>(null);
  const d = lectura.datos;

  return (
    <section className="caja tarjeta" aria-labelledby="t-borradores">
      <div className="tarjeta-cab apilada">
        <h2 id="t-borradores" tabIndex={-1}>
          Borradores en GitHub
        </h2>
        <span className="t3 sub">Lo que una sesión dejó listo. Se publica cuando tú lo dices.</span>
      </div>
      <div className="sep" />
      <p className="t3 estado-accion borradores-hecho" role="status">
        {hecho && (
          <>
            Publicada la {hecho.tag}.{" "}
            <a className="enlace" href={hecho.url} target="_blank" rel="noreferrer">
              Verla en GitHub
            </a>
          </>
        )}
      </p>
      {!d ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="los borradores" />
      ) : !d.conectado ? (
        <p className="caja-vacia t3">
          Falta la clave de GitHub en el servidor. Cuando la guardes como GITHUB_PUBLICAR, aquí salen los borradores para publicarlos con un
          botón. Los pasos están en docs/sala/publicar.md.
        </p>
      ) : d.borradores.length === 0 ? (
        <p className="caja-vacia t3">Ningún borrador. Cuando una sesión deje un release en borrador en GitHub, aparece aquí.</p>
      ) : (
        <ul className="lista-simple en-tarjeta lista-borradores" aria-label="Borradores">
          {d.borradores.map((b) => (
            <FilaBorrador
              key={b.id}
              b={b}
              alPublicar={async (h) => {
                setHecho(h);
                await lectura.recargar();
                alPublicar();
              }}
            />
          ))}
        </ul>
      )}
    </section>
  );
}

function FilaBorrador({ b, alPublicar }: { b: Borrador; alPublicar: (h: { tag: string; url: string }) => Promise<void> }) {
  const [preguntando, setPreguntando] = useState(false);
  const peso = b.archivos.reduce((s, a) => s + a.peso, 0);
  const archivos = b.archivos.length === 1 ? "1 archivo" : `${b.archivos.length} archivos`;

  return (
    <li>
      <div className="pago-cab">
        <b>{b.nombre ?? b.tag}</b>
        <span className="etiquetas">
          {b.prueba && <Etiqueta tono="info">De prueba</Etiqueta>}
          {b.archivos.length === 0 ? <Etiqueta tono="aviso">Sin archivos</Etiqueta> : <Etiqueta>Borrador</Etiqueta>}
        </span>
      </div>
      <span className="t3 dato-sub">
        <span className="mono">{b.tag}</span>
        {b.creado ? ` · creado ${diaYHora(b.creado)}` : ""}
        {b.archivos.length > 0 ? ` · ${archivos}, ${megas(peso)}` : ""}
      </span>
      {(b.notas || b.archivos.length > 0) && (
        <details className="borrador-detalle">
          <summary>Ver las notas y los archivos</summary>
          {b.notas && <p className="texto-largo">{b.notas}</p>}
          {b.archivos.length > 0 && (
            <ul className="borrador-archivos">
              {b.archivos.map((a) => (
                <li key={a.nombre}>
                  <span className="mono">{a.nombre}</span> <span className="t3">{megas(a.peso)}</span>
                </li>
              ))}
            </ul>
          )}
        </details>
      )}
      <div className="fila-botones">
        <button type="button" className="btn peq prim" onClick={() => setPreguntando(true)} aria-label={`Publicar la ${b.tag} en GitHub`}>
          Publicar en GitHub
        </button>
      </div>
      <Confirmar
        abierto={preguntando}
        cambiar={setPreguntando}
        titulo={`¿Publicar la ${b.tag}?`}
        texto={
          <>
            Queda pública en GitHub para todo el mundo
            {b.archivos.length === 0 ? ". Ojo: no tiene archivos, así que no habría nada que descargar" : `, con sus ${archivos}`}. Desde la Sala no
            se puede volver a borrador: eso se hace en GitHub.
          </>
        }
        boton="Publicar"
        hacer={async () => {
          const r = await api.post<{ tag: string; url: string }>(`/borradores/${b.id}/publicar`, { tag: b.tag });
          await alPublicar({ tag: r.tag, url: r.url });
        }}
        focoDespues={() => document.getElementById("t-borradores")}
      />
    </li>
  );
}
