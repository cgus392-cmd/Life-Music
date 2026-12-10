import { useId, useState } from "react";
import { api, type AccesoMio } from "../../datos/api";
import { elDia } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { DialogoForm, Estado, Etiqueta } from "../comun";

// Tus conexiones (bloque 9): las plataformas del equipo a las que CG invitó a la persona (GitHub, Cloudflare, Drive…)
// y las que pidió. Venía de la cabina de la Sala vieja. Las claves nunca pasan por la Sala: CG invita a cada una con la
// cuenta propia de la persona y aquí solo queda anotado. CG las concede o las retira en «Conexiones».

export function TusConexiones() {
  const lectura = useDatos<{ accesos: AccesoMio[] }>("/accesos", 10 * 60_000);
  const [pidiendo, setPidiendo] = useState(false);
  const [aviso, setAviso] = useState("");
  const id = useId();
  const lista = lectura.datos?.accesos ?? null;

  return (
    <section className="caja" aria-labelledby="t-conexiones">
      <div className="tarjeta-cab apilada">
        <h2 id="t-conexiones">Tus conexiones</h2>
        <span className="t3 sub">Las plataformas del equipo que usas con tu propia cuenta. Aquí nunca se guardan claves.</span>
      </div>
      <div className="sep" />
      {!lista ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="tus conexiones" />
      ) : lista.length === 0 ? (
        <p className="caja-vacia t3">Todavía no tienes. CG te invita a cada plataforma con tu propia cuenta, y aquí ves cuáles tienes.</p>
      ) : (
        <ul className="lista-simple en-tarjeta" aria-label="Tus conexiones">
          {lista.map((a) => (
            <li key={a.id}>
              <div className="pago-cab">
                <b>{a.plataforma}</b>
                {a.estado === "concedido" ? <Etiqueta tono="ok">Conectada</Etiqueta> : <Etiqueta tono="aviso">Pedida</Etiqueta>}
              </div>
              <span className="t3 dato-sub">
                {[a.permiso, a.estado === "pedido" ? `la pediste ${elDia(a.creado_en)}` : null].filter(Boolean).join(" · ") || "Sin permiso indicado"}
              </span>
            </li>
          ))}
        </ul>
      )}
      <div className="sep" />
      <div className="tarjeta-cuerpo cuerpo-apilado">
        <div className="fila-botones">
          <button type="button" className="btn" onClick={() => setPidiendo(true)}>
            {lista && lista.length > 0 ? "Pedir otra conexión" : "Pedir una conexión"}
          </button>
        </div>
        <p className="t3 estado-accion" role="status">
          {aviso}
        </p>
      </div>

      <DialogoForm
        abierto={pidiendo}
        cambiar={setPidiendo}
        titulo="Pedir una conexión"
        descripcion="CG lo ve en «Necesita tu decisión» y te invita con tu propia cuenta. No escribas claves aquí."
        boton="Enviar el pedido"
        enviar={async (f) => {
          const plataforma = String(f.get("plataforma") ?? "").trim();
          const permiso = String(f.get("permiso") ?? "").trim();
          const motivo = String(f.get("motivo") ?? "").trim();
          if (!plataforma) return "Escribe la plataforma.";
          try {
            await api.post("/accesos", { plataforma, permiso, motivo });
          } catch (e) {
            return mensajeDe(e);
          }
          await lectura.recargar();
          setAviso("Pedido enviado. Cuando CG te invite, aparece como conectada.");
        }}
      >
        <div className="campo-form">
          <label htmlFor={`${id}-plataforma`}>Plataforma</label>
          <input id={`${id}-plataforma`} name="plataforma" className="control" maxLength={40} required autoComplete="off" placeholder="GitHub, Cloudflare, Drive…" />
        </div>
        <div className="campo-form">
          <label htmlFor={`${id}-permiso`}>Qué necesitas poder hacer (opcional)</label>
          <input id={`${id}-permiso`} name="permiso" className="control" maxLength={80} autoComplete="off" placeholder="Leer, comentar, subir archivos…" />
        </div>
        <div className="campo-form">
          <label htmlFor={`${id}-motivo`}>Para qué (opcional)</label>
          <textarea id={`${id}-motivo`} name="motivo" className="control area" maxLength={300} rows={3} />
        </div>
      </DialogoForm>
    </section>
  );
}
