import { useId, useState } from "react";
import { api, type NotaEquipo } from "../../datos/api";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { Confirmar, DialogoForm, Estado } from "../comun";
import { ListaNotas } from "../trabajo/NotasDeCG";

// Notas para el equipo (bloque 9): CG las escribe aquí y el equipo las lee arriba en su hoja de pruebas. Venían de
// la cabina de la Sala vieja. Solo CG las publica y las quita (permiso «nota» en el servidor); quedan en la bitácora.

export function NotasEquipo() {
  const lectura = useDatos<{ notas: NotaEquipo[] }>("/notas", 10 * 60_000);
  const [nueva, setNueva] = useState(false);
  const [quitar, setQuitar] = useState<NotaEquipo | null>(null);
  const [hecho, setHecho] = useState("");
  const id = useId();
  const notas = lectura.datos?.notas ?? null;

  return (
    <section className="caja" aria-labelledby="t-notas-equipo">
      <div className="tarjeta-cab">
        <div className="cab-texto">
          <h2 id="t-notas-equipo" tabIndex={-1}>
            Notas para el equipo
          </h2>
          <span className="t3 sub">Las ve todo el equipo arriba en su hoja de pruebas.</span>
        </div>
        <button type="button" className="btn peq" onClick={() => setNueva(true)}>
          Nueva nota
        </button>
      </div>
      <div className="sep" />
      {!notas ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="las notas" />
      ) : notas.length === 0 ? (
        <p className="caja-vacia t3">Ninguna nota. Sirven para avisos del equipo: una toma nueva, un cambio de horario, algo por probar primero.</p>
      ) : (
        <ListaNotas
          notas={notas}
          accion={(n) => (
            <button type="button" className="btn peq" onClick={() => setQuitar(n)} aria-label={`Quitar la nota «${n.titulo}»`}>
              Quitar
            </button>
          )}
        />
      )}
      <p className="t3 estado-accion notas-estado" role="status">
        {hecho}
      </p>

      <DialogoForm
        abierto={nueva}
        cambiar={setNueva}
        titulo="Nueva nota para el equipo"
        boton="Publicar la nota"
        enviar={async (f) => {
          const titulo = String(f.get("titulo") ?? "").trim();
          const texto = String(f.get("texto") ?? "").trim();
          if (!titulo) return "Escribe un título.";
          try {
            await api.post("/notas", { titulo, texto, fijada: f.get("fijada") === "on" });
          } catch (e) {
            return mensajeDe(e);
          }
          await lectura.recargar();
          setHecho("Publicada. El equipo la ve en su hoja.");
        }}
      >
        <div className="campo-form">
          <label htmlFor={`${id}-titulo`}>Título</label>
          <input id={`${id}-titulo`} name="titulo" className="control" maxLength={120} required autoComplete="off" />
        </div>
        <div className="campo-form">
          <label htmlFor={`${id}-texto`}>Texto (opcional)</label>
          <textarea id={`${id}-texto`} name="texto" className="control area" maxLength={1200} rows={4} />
        </div>
        <label className="casilla">
          <input type="checkbox" name="fijada" /> Fijarla arriba de las demás
        </label>
      </DialogoForm>
      <Confirmar
        abierto={quitar !== null}
        cambiar={(v) => !v && setQuitar(null)}
        titulo="¿Quitar esta nota?"
        texto={quitar ? `«${quitar.titulo}» deja de verse en la hoja del equipo. No se puede deshacer.` : ""}
        boton="Quitar la nota"
        peligro
        hacer={async () => {
          if (!quitar) return;
          await api.post(`/notas/${quitar.id}/quitar`);
          await lectura.recargar();
          setHecho("Nota quitada.");
        }}
        focoDespues={() => document.getElementById("t-notas-equipo")}
      />
    </section>
  );
}
