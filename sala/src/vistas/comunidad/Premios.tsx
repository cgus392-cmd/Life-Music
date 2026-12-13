import { useState } from "react";
import { api } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { diaYHora } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Confirmar, DialogoForm, Etiqueta } from "../comun";

// 11-12-2026 · Los premios del Aguinaldo (pedido de CG): el link privado de cada ganador (lifemusic.app/premio) y los
// datos que deja para la entrega. Solo CG. El link se muestra una sola vez, al crearlo: el servidor guarda su huella.
// Los datos van cifrados y se borran solos 30 días después de marcar el premio como entregado (equipo/src/premios.js).

interface DatosEntrega {
  nombre: string;
  celular: string;
  direccion?: string;
  ciudad?: string;
  departamento?: string;
  indicaciones?: string;
  correo?: string;
  dinero?: {
    tipoId: string;
    numeroId: string;
    titular: string;
    metodo: "llave" | "cuenta";
    banco: string;
    llaveTipo?: string;
    llave?: string;
    tipoCuenta?: string;
    cuenta?: string;
  };
}
interface LinkPremio {
  id: string;
  apodo: string;
  luces: number;
  estado: "esperando" | "recibido" | "corregir" | "entregado";
  motivo: string | null;
  creadoEn: number;
  enviadoEn: number | null;
  entregadoEn: number | null;
  borrarEn: number | null;
  datos: DatosEntrega | null;
}
interface Premio {
  puesto: number;
  premio: string;
  tipo: "fisico" | "tarjeta" | "dinero";
  ganador: { id: string; apodo: string; luces: number } | null;
  link: LinkPremio | null;
}

const ESTADO: Record<LinkPremio["estado"], [string, string]> = {
  esperando: ["Esperando sus datos", "aviso"],
  recibido: ["Datos recibidos", "info"],
  corregir: ["Le pediste corregir", "aviso"],
  entregado: ["Entregado", "ok"],
};

export function Premios() {
  const lectura = useDatos<{ premios: Premio[] }>("/premios", 60_000);
  const lista = lectura.datos?.premios;
  return (
    <section className="caja tarjeta" aria-labelledby="t-premios">
      <div className="tarjeta-cab apilada">
        <h2 id="t-premios">Premios</h2>
        <span className="t3 sub">El link privado de cada ganador para dejar los datos de la entrega</span>
      </div>
      <div className="sep" />
      {!lista ? (
        <p className="t3 premios-vacio">{lectura.error ? "No se pudieron leer los premios." : "Cargando…"}</p>
      ) : (
        <ul className="premios-lista">
          {lista.map((p) => (
            <FilaPremio key={p.puesto} p={p} recargar={lectura.recargar} />
          ))}
        </ul>
      )}
      <p className="t3 nota-vista">
        Los datos solo los ves tú. Van cifrados y se borran solos 30 días después de marcar el premio como entregado.
      </p>
    </section>
  );
}

function FilaPremio({ p, recargar }: { p: Premio; recargar: () => Promise<void> }) {
  const [creando, setCreando] = useState(false);
  const [link, setLink] = useState("");
  const [copiado, setCopiado] = useState("");
  const [entregando, setEntregando] = useState(false);
  const [corrigiendo, setCorrigiendo] = useState(false);
  const [viendo, setViendo] = useState(false);
  const l = p.link;
  const apodo = l?.apodo ?? p.ganador?.apodo ?? "—";
  const [textoEstado, tono] = l ? ESTADO[l.estado] : ["Sin link todavía", ""];

  const copiar = async () => {
    try {
      await navigator.clipboard.writeText(link);
      setCopiado("Copiado.");
    } catch {
      setCopiado("No se pudo copiar: selecciónalo y cópialo a mano.");
    }
  };

  return (
    <li className="premio-fila">
      <div className="premio-cab">
        <span className="premio-puesto mono">{p.puesto}.º</span>
        <div className="premio-quien">
          <b>{apodo}</b>
          <span className="t3">
            {cifra(l?.luces ?? p.ganador?.luces ?? 0)} luces · {p.premio}
          </span>
        </div>
        <Etiqueta tono={tono || undefined}>{textoEstado}</Etiqueta>
      </div>

      {link && (
        <div className="premio-link">
          <label className="t3" htmlFor={`link-${p.puesto}`}>
            El link de {apodo}. Solo se muestra ahora: cópialo al correo.
          </label>
          <div className="fila-botones">
            <input id={`link-${p.puesto}`} className="control premio-url" readOnly value={link} onFocus={(e) => e.currentTarget.select()} />
            <button type="button" className="btn peq" onClick={copiar}>
              Copiar
            </button>
          </div>
          <p className="t3" role="status">
            {copiado}
          </p>
        </div>
      )}

      {l?.estado === "corregir" && l.motivo && <p className="t3">Le pediste: {l.motivo}</p>}
      {l?.enviadoEn && (
        <p className="t3">
          Envió sus datos {diaYHora(l.enviadoEn)}
          {l.entregadoEn ? ` · entregado ${diaYHora(l.entregadoEn)}` : ""}
          {l.borrarEn ? ` · se borran ${diaYHora(l.borrarEn)}` : ""}
        </p>
      )}

      {viendo && l?.datos && <Datos d={l.datos} />}

      <div className="fila-botones">
        {p.ganador && l?.estado !== "entregado" && (
          <button type="button" className="btn peq" onClick={() => setCreando(true)}>
            {l ? "Crear otro link" : "Crear link"}
          </button>
        )}
        {l?.datos && (
          <button type="button" className="btn peq" aria-expanded={viendo} onClick={() => setViendo((v) => !v)}>
            {viendo ? "Ocultar datos" : "Ver datos"}
          </button>
        )}
        {l?.estado === "recibido" && (
          <>
            <button type="button" className="btn peq" onClick={() => setCorrigiendo(true)}>
              Pedir corregir
            </button>
            <button type="button" className="btn peq prim" onClick={() => setEntregando(true)}>
              Marcar entregado
            </button>
          </>
        )}
      </div>

      <Confirmar
        abierto={creando}
        cambiar={setCreando}
        titulo={l ? `¿Crear otro link para ${apodo}?` : `¿Crear el link de ${apodo}?`}
        texto={
          l
            ? "El link anterior deja de servir enseguida. Lo que ya envió se queda guardado."
            : "Se muestra una sola vez, para que lo pegues en su correo. Si se pierde, creas otro."
        }
        boton={l ? "Crear otro link" : "Crear link"}
        hacer={async () => {
          const r = await api.post<{ link: string }>("/premios/crear", { puesto: p.puesto });
          setLink(r.link);
          setCopiado("");
          await recargar();
        }}
      />
      <Confirmar
        abierto={entregando}
        cambiar={setEntregando}
        titulo={`¿Marcar como entregado el premio de ${apodo}?`}
        texto="Su página le dirá que ya le llegó. Sus datos se borran solos en 30 días."
        boton="Marcar entregado"
        hacer={async () => {
          if (!l) return;
          await api.post(`/premios/${l.id}/estado`, { estado: "entregado" });
          setViendo(false);
          await recargar();
        }}
      />
      <DialogoForm
        abierto={corrigiendo}
        cambiar={setCorrigiendo}
        titulo={`Pedirle a ${apodo} que corrija`}
        descripcion="Lo verá en su página al abrir el link. Escríbele qué falta o qué está mal."
        boton="Pedir corregir"
        enviar={async (f) => {
          const motivo = String(f.get("motivo") ?? "").trim();
          if (motivo.length < 3) return "Escribe qué tiene que corregir.";
          if (!l) return;
          await api.post(`/premios/${l.id}/estado`, { estado: "corregir", motivo });
          await recargar();
        }}
      >
        <label className="campo">
          <span>Qué tiene que corregir</span>
          <textarea name="motivo" className="control" rows={3} maxLength={300} />
        </label>
      </DialogoForm>
    </li>
  );
}

function Datos({ d }: { d: DatosEntrega }) {
  const filas: [string, string | undefined][] = [
    ["Recibe", d.nombre],
    ["Celular", d.celular],
    ["Dirección", d.direccion],
    ["Ciudad", d.ciudad && d.departamento ? `${d.ciudad}, ${d.departamento}` : d.ciudad],
    ["Indicaciones", d.indicaciones || undefined],
    ["Correo", d.correo],
  ];
  const m = d.dinero;
  if (m) {
    filas.push(
      ["Titular", m.titular],
      ["Documento", `${m.tipoId} ${m.numeroId}`],
      ["Banco", m.banco],
      m.metodo === "llave" ? ["Llave Bre-B", `${m.llave} (${m.llaveTipo})`] : ["Cuenta", `${m.cuenta} (${m.tipoCuenta})`],
    );
  }
  return (
    <dl className="datos-panel">
      {filas
        .filter(([, v]) => v)
        .map(([k, v]) => (
          <div key={k}>
            <dt>{k}</dt>
            <dd>{v}</dd>
          </div>
        ))}
    </dl>
  );
}
