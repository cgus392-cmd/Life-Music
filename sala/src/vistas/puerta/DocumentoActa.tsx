// El texto del acta tal como lo arma el SERVIDOR (actaDe): lo muestran la puerta (para firmar) y el Equipo de CG
// (para leer y contrafirmar). Aquí no se escribe ni una coma del acta.

export interface DocActa {
  titulo: string;
  folio: string;
  version: number;
  terminos: [string, string][];
  clausulas: [string, string][];
}

export function DocumentoActa({ doc, nivel = 1 }: { doc: DocActa; nivel?: 1 | 2 | 3 }) {
  const Titulo = nivel === 1 ? "h1" : nivel === 2 ? "h2" : "h3";
  return (
    <>
      <header className="documento-cab">
        <div>
          <p className="t3">Life Music · CG LABS</p>
          <Titulo>{doc.titulo}</Titulo>
        </div>
        <p className="documento-version">
          Folio <span className="mono">{doc.folio}</span>
          <br />
          versión del acta {doc.version}
        </p>
      </header>
      <dl className="terminos">
        {doc.terminos.map(([k, v]) => (
          <div key={k}>
            <dt>{k}</dt>
            <dd>{v}</dd>
          </div>
        ))}
      </dl>
      <ol className="clausulas">
        {doc.clausulas.map(([t, x]) => (
          <li key={t}>
            <b>{t}.</b> {x}
          </li>
        ))}
      </ol>
    </>
  );
}
