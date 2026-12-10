import { useRef, useState, type RefObject } from "react";
import { api, type AccesoPlataforma, type DatosConexiones, type SesionEquipo, type Yo } from "../../datos/api";
import { haceCuanto } from "../../datos/fechas";
import { useDatos } from "../../datos/useDatos";
import { Enlace } from "../../marco/Marco";
import { BASE } from "../../rutas";
import { CabeceraVista, Confirmar, DialogoForm, Estado, Etiqueta } from "../comun";
import { numeroPase } from "../equipo/piezas";

// Conexiones (bloque 6): quién tiene qué plataforma (solo el registro: las claves nunca pasan por aquí), las sesiones
// abiertas del equipo para cerrar la que no se reconozca, y tus propios aparatos.

const PLATAFORMAS = ["GitHub", "Cloudflare", "Google Play Console", "Firebase", "Discord", "Google Drive"];

export function Conexiones({
  titulo,
  yo,
  abrirAparatos,
}: {
  titulo: RefObject<HTMLHeadingElement | null>;
  yo: Yo;
  abrirAparatos: () => void;
}) {
  const lectura = useDatos<DatosConexiones>("/conexiones", 2 * 60_000);
  const d = lectura.datos;
  return (
    <div className="vista">
      <CabeceraVista titulo="Conexiones" refTitulo={titulo} sub="Sin claves aquí: solo quién tiene qué" />
      {!d ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="las conexiones" />
      ) : (
        <div className="rejilla-datos">
          <Plataformas d={d} recargar={lectura.recargar} />
          <div className="columna-equipo">
            <SesionesEquipo sesiones={d.sesiones} recargar={lectura.recargar} />
            <TusAparatos yo={yo} abrirAparatos={abrirAparatos} />
          </div>
        </div>
      )}
    </div>
  );
}

function Plataformas({ d, recargar }: { d: DatosConexiones; recargar: () => Promise<void> }) {
  const [registrando, setRegistrando] = useState(false);
  const [retirando, setRetirando] = useState<AccesoPlataforma | null>(null);
  const [aviso, setAviso] = useState("");
  const persona = useRef<HTMLSelectElement>(null);
  const pedidos = d.accesos.filter((a) => a.estado === "pedido").length;

  return (
    <section className="caja tarjeta" aria-labelledby="t-plataformas">
      <div className="tarjeta-cab">
        <h2 id="t-plataformas" tabIndex={-1}>
          Plataformas
        </h2>
        <button type="button" className="btn peq" onClick={() => setRegistrando(true)} disabled={d.personas.length === 0}>
          Registrar un acceso
        </button>
      </div>
      {d.accesos.length === 0 ? (
        <p className="caja-vacia t3">
          Nadie tiene plataformas registradas. Cuando invites a alguien a GitHub o a Cloudflare con su propia cuenta, regístralo aquí: así, si su cargo
          termina, sabes qué quitarle.
        </p>
      ) : (
        <div className="tabla-marco sin-borde">
          <table className="tabla">
            <caption className="solo-lector">Plataformas por persona</caption>
            <thead>
              <tr>
                <th scope="col">Persona</th>
                <th scope="col">Plataforma</th>
                <th scope="col">Estado</th>
                <th scope="col">
                  <span className="solo-lector">Acciones</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {d.accesos.map((a) => {
                const termino = a.persona_estado === "terminada";
                return (
                  <tr key={a.id}>
                    <th scope="row">{a.persona}</th>
                    <td>
                      {a.plataforma}
                      {a.permiso && <span className="t3 fila-sub">{a.permiso}</span>}
                    </td>
                    <td>
                      {termino ? (
                        <Etiqueta tono="error">Su cargo terminó</Etiqueta>
                      ) : a.estado === "concedido" ? (
                        <Etiqueta tono="ok">Conectada</Etiqueta>
                      ) : (
                        <Etiqueta tono="aviso">Pedida</Etiqueta>
                      )}
                    </td>
                    <td className="acciones-fila">
                      {a.estado === "pedido" && !termino ? (
                        <Enlace a={`${BASE}luz-verde`} className="btn peq">
                          Decidir<span className="solo-lector"> el pedido de {a.persona}</span>
                        </Enlace>
                      ) : (
                        <button type="button" className={termino ? "btn peq prim" : "btn peq"} onClick={() => setRetirando(a)}>
                          Ya la retiré<span className="solo-lector">: {a.plataforma} de {a.persona}</span>
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      <p className="t3 estado-accion pie-lista" role="status">
        {aviso || (pedidos ? `${pedidos === 1 ? "1 pedido espera" : `${pedidos} pedidos esperan`} tu luz verde.` : "")}
      </p>

      <DialogoForm
        abierto={registrando}
        cambiar={setRegistrando}
        titulo="Registrar un acceso"
        descripcion="Primero invita a la persona en la plataforma, con su propia cuenta. Aquí solo queda el registro; nunca escribas claves."
        boton="Registrar"
        focoInicial={persona}
        enviar={async (f) => {
          const v = (k: string) => String(f.get(k) ?? "").trim();
          if (!v("personaId")) return "Elige a la persona.";
          if (v("plataforma").length < 2) return "Escribe la plataforma.";
          await api.post("/accesos", { personaId: v("personaId"), plataforma: v("plataforma"), permiso: v("permiso"), motivo: v("motivo") });
          await recargar();
          setAviso(`Registrado: ${v("plataforma")}.`);
        }}
      >
        <div className="campo-form">
          <label htmlFor="ac-persona">Persona</label>
          <select ref={persona} id="ac-persona" name="personaId" className="control" defaultValue="">
            <option value="" disabled>
              Elige a quién
            </option>
            {d.personas.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nombre} · Nº {numeroPase(p.numero)}
              </option>
            ))}
          </select>
        </div>
        <div className="campo-form">
          <label htmlFor="ac-plataforma">Plataforma</label>
          <input id="ac-plataforma" name="plataforma" className="control" maxLength={40} list="ac-plataformas" autoComplete="off" />
          <datalist id="ac-plataformas">
            {PLATAFORMAS.map((p) => (
              <option key={p} value={p} />
            ))}
          </datalist>
        </div>
        <div className="campo-form">
          <label htmlFor="ac-permiso">Permiso (opcional)</label>
          <input id="ac-permiso" name="permiso" className="control" maxLength={80} placeholder="Por ejemplo: lectura del repositorio" />
        </div>
        <div className="campo-form">
          <label htmlFor="ac-motivo">Para qué (opcional)</label>
          <textarea id="ac-motivo" name="motivo" className="control area" maxLength={300} />
        </div>
      </DialogoForm>

      <Confirmar
        abierto={retirando !== null}
        cambiar={(v) => !v && setRetirando(null)}
        titulo={`Retirar ${retirando?.plataforma ?? ""}`}
        texto={`Márcalo después de quitarle el acceso a ${retirando?.persona ?? ""} en ${retirando?.plataforma ?? "la plataforma"}. La Sala no entra a la plataforma: solo deja el registro.`}
        boton="Ya la retiré"
        focoDespues={() => document.getElementById("t-plataformas")}
        hacer={async () => {
          if (!retirando) return;
          await api.post(`/accesos/${retirando.id}/estado`, { estado: "retirado" });
          await recargar();
          setAviso(`${retirando.plataforma} de ${retirando.persona}: retirada.`);
        }}
      />
    </section>
  );
}

function SesionesEquipo({ sesiones, recargar }: { sesiones: SesionEquipo[]; recargar: () => Promise<void> }) {
  const [cerrando, setCerrando] = useState<SesionEquipo | null>(null);
  const [aviso, setAviso] = useState("");
  const unica = cerrando ? sesiones.filter((s) => s.persona_id === cerrando.persona_id).length === 1 : false;
  return (
    <section className="caja tarjeta" aria-labelledby="t-sesiones">
      <div className="tarjeta-cab apilada">
        <h2 id="t-sesiones" tabIndex={-1}>
          Sesiones del equipo
        </h2>
        <span className="t3 sub">Dónde tiene cada persona la Sala abierta.</span>
      </div>
      <div className="sep" />
      {sesiones.length === 0 ? (
        <p className="caja-vacia t3">Nadie del equipo tiene la Sala abierta ahora.</p>
      ) : (
        <ul className="lista-decisiones">
          {sesiones.map((s) => (
            <li key={s.id}>
              <div className="decision-texto">
                <b>{s.persona}</b>
                <span className="t3">
                  {s.aparato || "Aparato"} · visto {haceCuanto(s.vista_en)}
                </span>
              </div>
              <button type="button" className="btn peq" onClick={() => setCerrando(s)}>
                Cerrar<span className="solo-lector"> la sesión de {s.persona} en {s.aparato || "un aparato"}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
      <p className="t3 estado-accion pie-lista" role="status">
        {aviso}
      </p>
      <Confirmar
        abierto={cerrando !== null}
        cambiar={(v) => !v && setCerrando(null)}
        titulo={`Cerrar la sesión de ${cerrando?.persona ?? ""}`}
        texto={
          unica
            ? `Es el único aparato que tiene abierto: para volver a entrar necesitará un pase nuevo.`
            : `Se cierra la Sala en ${cerrando?.aparato || "ese aparato"}. Sus otros aparatos siguen abiertos.`
        }
        boton="Cerrar la sesión"
        peligro={unica}
        focoDespues={() => document.getElementById("t-sesiones")}
        hacer={async () => {
          if (!cerrando) return;
          await api.post(`/sesiones/${cerrando.id}/cerrar`);
          await recargar();
          setAviso(`Sesión de ${cerrando.persona} cerrada.`);
        }}
      />
    </section>
  );
}

function TusAparatos({ yo, abrirAparatos }: { yo: Yo; abrirAparatos: () => void }) {
  const n = yo.aparatos.length;
  const otros = yo.aparatos.filter((a) => !a.esta);
  return (
    <section className="caja tarjeta" aria-labelledby="t-tus-aparatos">
      <div className="tarjeta-cab">
        <h2 id="t-tus-aparatos">Tus aparatos</h2>
        <button type="button" className="btn peq" onClick={abrirAparatos}>
          Administrar
        </button>
      </div>
      <div className="sep" />
      <div className="tarjeta-cuerpo">
        <p className="t2">
          {n === 1 ? "Tienes la Sala abierta solo en este aparato." : `Tienes la Sala abierta en ${n} aparatos.`}
          {otros.length > 0 && ` El otro más reciente: ${otros[0]!.aparato || "un aparato"}, visto ${haceCuanto(otros[0]!.vista_en)}.`}
        </p>
        <p className="t3 nota-tarjeta">Desde «Administrar» enlazas otro aparato con un código de 5 minutos o cierras el que no reconozcas.</p>
      </div>
    </section>
  );
}
