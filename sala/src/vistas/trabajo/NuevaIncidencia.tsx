import { useId } from "react";
import { api } from "../../datos/api";
import { mensajeDe } from "../../datos/mensajes";
import { DialogoForm } from "../comun";

// Una incidencia suelta (bloque 9): algo que falla y no es un punto de la hoja. En la Sala vieja la abría cualquiera del
// equipo desde la cabina (permiso «incidencia»); la nueva solo las abría la hoja al marcar «Falla». El servidor pide
// título de 4 a 140 letras, detalle opcional de hasta 1.000 y gravedad alta, media o baja.

export function NuevaIncidencia({ abierto, cambiar, alCrear }: { abierto: boolean; cambiar: (v: boolean) => void; alCrear: () => Promise<void> | void }) {
  const id = useId();
  return (
    <DialogoForm
      abierto={abierto}
      cambiar={cambiar}
      titulo="Nueva incidencia"
      descripcion="Algo que falla fuera de tu hoja de pruebas: en la app, en la Sala o en una herramienta del equipo."
      boton="Abrir la incidencia"
      enviar={async (f) => {
        const titulo = String(f.get("titulo") ?? "").trim();
        const detalle = String(f.get("detalle") ?? "").trim();
        const gravedad = String(f.get("gravedad") ?? "media");
        if (titulo.length < 4) return "El título necesita al menos 4 letras.";
        try {
          await api.post("/incidencias", { titulo, detalle, gravedad });
        } catch (e) {
          return mensajeDe(e);
        }
        await alCrear();
      }}
    >
      <div className="campo-form">
        <label htmlFor={`${id}-titulo`}>Qué falla</label>
        <input id={`${id}-titulo`} name="titulo" className="control" maxLength={140} required autoComplete="off" />
      </div>
      <div className="campo-form">
        <label htmlFor={`${id}-detalle`}>Qué pasó (opcional)</label>
        <textarea id={`${id}-detalle`} name="detalle" className="control area" maxLength={1000} rows={4} placeholder="En qué paso, en qué teléfono y qué viste." />
      </div>
      <fieldset className="grupo-opciones">
        <legend className="etiqueta-campo">Gravedad</legend>
        <label className="casilla">
          <input type="radio" name="gravedad" value="alta" /> Alta: no deja seguir
        </label>
        <label className="casilla">
          <input type="radio" name="gravedad" value="media" defaultChecked /> Media
        </label>
        <label className="casilla">
          <input type="radio" name="gravedad" value="baja" /> Baja: se nota, pero no estorba
        </label>
      </fieldset>
    </DialogoForm>
  );
}
