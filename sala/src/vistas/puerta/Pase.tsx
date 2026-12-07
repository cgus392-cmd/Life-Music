import { useEffect, useId, useRef, useState, type FormEvent } from "react";
import { api } from "../../datos/api";
import { mensajeDe } from "../../datos/mensajes";
import { HojaFuera } from "../Fuera";

// La puerta: el código del pase (LM-XXXX-XXXX, una vez, 48 h) o el de 5 minutos para enlazar otro aparato.
// El código del enlace llega después del # (nunca viaja al servidor): se lee una vez y se borra de la barra.

const ALFABETO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
export function normalizar(t: string): string {
  let x = t.toUpperCase().replace(/[^0-9A-Z]/g, "");
  if (x.length === 10 && x.startsWith("LM")) x = x.slice(2);
  return [...x].every((c) => ALFABETO.includes(c)) ? x : "";
}

let codigoDelEnlace: string | null = null;
export function leerCodigoDelEnlace(): void {
  const m = /^#pase=([A-Za-z0-9-]{6,14})$/.exec(window.location.hash);
  if (m) {
    codigoDelEnlace = m[1]!.toUpperCase();
    window.history.replaceState(null, "", window.location.pathname);
  }
}

interface PaseVisto {
  nombre: string;
  cargo: string;
  numero: number | null;
  venceEn: number;
}

const venceTexto = new Intl.DateTimeFormat("es-CO", { timeZone: "America/Bogota", day: "numeric", month: "long", hour: "numeric", minute: "2-digit" });

export function Pase({ entrar }: { entrar: () => void }) {
  const [codigo, setCodigo] = useState(codigoDelEnlace ?? "");
  const [pase, setPase] = useState<PaseVisto | null>(null);
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const consulta = useRef(0);
  const idCampo = useId();
  const idAyuda = useId();
  const idError = useId();

  const limpio = normalizar(codigo);
  const esAparato = limpio.length === 6;
  const listo = esAparato || (limpio.length === 8 && pase !== null);
  const primer = pase?.nombre.split(" ")[0] ?? "";

  // Si el enlace se abre con la página ya cargada, el código llega como cambio del #.
  useEffect(() => {
    const alCambiar = () => {
      leerCodigoDelEnlace();
      if (codigoDelEnlace) setCodigo(codigoDelEnlace);
    };
    window.addEventListener("hashchange", alCambiar);
    return () => window.removeEventListener("hashchange", alCambiar);
  }, []);

  // Con los 8 caracteres del pase, se pregunta a nombre de quién está (sin gastarlo).
  useEffect(() => {
    setError("");
    if (limpio.length !== 8) {
      setPase(null);
      return;
    }
    const n = ++consulta.current;
    api
      .post<{ pase: PaseVisto }>("/pase/ver", { codigo: limpio })
      .then((d) => n === consulta.current && setPase(d.pase))
      .catch((e) => {
        if (n !== consulta.current) return;
        setPase(null);
        setError(mensajeDe(e));
      });
  }, [limpio]);

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    if (!listo || enviando) return;
    setEnviando(true);
    setError("");
    try {
      await api.post(esAparato ? "/aparato/enlazar" : "/pase/validar", { codigo: limpio });
      codigoDelEnlace = null;
      entrar();
    } catch (err) {
      setError(mensajeDe(err));
      setEnviando(false);
    }
  };

  return (
    <HojaFuera titulo={pase ? `Tu pase está listo, ${primer}` : "Entra a la Sala de control"}>
      <p className="t2">
        {pase
          ? "Revisa que el pase esté a tu nombre y valídalo para seguir."
          : "Aquí trabaja el equipo que hace Life Music. Escribe el código que te dio CG."}
      </p>

      <form className="formulario" onSubmit={enviar} noValidate>
        <div className="campo-form">
          <label htmlFor={idCampo}>Código de entrada</label>
          <input
            id={idCampo}
            className="control mono"
            value={codigo}
            onChange={(e) => setCodigo(e.target.value)}
            autoComplete="one-time-code"
            autoCapitalize="characters"
            spellCheck={false}
            maxLength={14}
            placeholder="LM-XXXX-XXXX"
            aria-describedby={`${idAyuda}${error ? ` ${idError}` : ""}`}
            aria-invalid={error ? true : undefined}
            autoFocus
          />
          <p id={idAyuda} className="ayuda">
            El pase sirve una sola vez y vence en 48 horas. Si ya entraste desde otro aparato, escribe aquí el código de
            6 caracteres que te da ese aparato.
          </p>
        </div>

        {pase && (
          <dl className="pase-datos" aria-label="Pase">
            <div>
              <dt>Nombre</dt>
              <dd>{pase.nombre}</dd>
            </div>
            <div>
              <dt>Cargo</dt>
              <dd>{pase.cargo}</dd>
            </div>
            <div>
              <dt>Vence</dt>
              <dd>{venceTexto.format(pase.venceEn)}</dd>
            </div>
          </dl>
        )}

        {error && (
          <p id={idError} className="error-form" role="alert">
            {error}
          </p>
        )}

        <button type="submit" className="btn prim grande" disabled={!listo || enviando}>
          {esAparato ? "Enlazar este aparato" : pase ? `Soy ${primer}: validar pase` : "Validar pase"}
        </button>
        <p className="pie">
          {pase
            ? `Si no eres ${primer}, cierra esta página y avísale a CG.`
            : "¿No tienes código? Pídeselo a CG. Nadie del equipo te lo va a pedir por chat."}
        </p>
      </form>

      <p className="aviso-legal">
        Sistema privado de CG LABS. Solo pueden entrar las personas invitadas. Entrar sin autorización es un delito en
        Colombia (Ley 1273 de 2009, art. 269A).
      </p>
    </HojaFuera>
  );
}
