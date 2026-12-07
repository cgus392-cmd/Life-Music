import { useState, type FormEvent } from "react";
import { api } from "../../datos/api";
import { mensajeDe } from "../../datos/mensajes";
import { HojaFuera } from "../Fuera";

// Solo la primera vez: CG abre la Sala con la clave de arranque que él mismo puso en el servidor
// (wrangler secret put ARRANQUE). Después la Sala queda a su nombre y esto no vuelve a funcionar.
export function Arranque({ entrar }: { entrar: () => void }) {
  const [v, setV] = useState({ clave: "", nombre: "", ciudad: "", correo: "" });
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);
  const campo = (k: keyof typeof v) => ({ value: v[k], onChange: (e: { target: { value: string } }) => setV({ ...v, [k]: e.target.value }) });

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    setEnviando(true);
    setError("");
    try {
      await api.post("/arranque", v);
      entrar();
    } catch (err) {
      setError(mensajeDe(err));
      setEnviando(false);
    }
  };

  return (
    <HojaFuera titulo="Abre la Sala por primera vez">
      <p className="t2">
        Escribe la clave de arranque que pusiste en el servidor. Tu nombre, la ciudad y el correo salen en la política de
        datos como responsable.
      </p>
      <form className="formulario" onSubmit={enviar}>
        <div className="campo-form">
          <label htmlFor="a-clave">Clave de arranque</label>
          <input id="a-clave" className="control" type="password" autoComplete="off" required {...campo("clave")} />
        </div>
        <div className="campo-form">
          <label htmlFor="a-nombre">Tu nombre completo</label>
          <input id="a-nombre" className="control" autoComplete="name" required minLength={3} maxLength={100} {...campo("nombre")} />
        </div>
        <div className="campo-form">
          <label htmlFor="a-ciudad">Ciudad</label>
          <input id="a-ciudad" className="control" required maxLength={60} {...campo("ciudad")} />
        </div>
        <div className="campo-form">
          <label htmlFor="a-correo">Correo para asuntos de datos</label>
          <input id="a-correo" className="control" type="email" required maxLength={120} {...campo("correo")} />
        </div>
        {error && (
          <p className="error-form" role="alert">
            {error}
          </p>
        )}
        <button type="submit" className="btn prim grande" disabled={enviando}>
          Abrir la Sala
        </button>
      </form>
      <p className="aviso-legal">Esto solo funciona una vez. Después, la Sala queda a tu nombre y nadie más puede abrirla así.</p>
    </HojaFuera>
  );
}
