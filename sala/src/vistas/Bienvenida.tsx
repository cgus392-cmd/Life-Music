import { useEffect, useRef } from "react";
import type { Yo } from "../datos/api";
import { cerrarBienvenida } from "../datos/llegada";
import { iniciarRecorrido, paradasSala } from "../datos/recorrido";
import { Icono } from "../marca/Icono";
import { href, navegar, seccionPorRuta } from "../rutas";
import { CalendarioTemporada, temporadaDe } from "./puerta/Temporada";

// La bienvenida de la primera vez (propuesta C · La temporada, aprobada por CG el 09-12): al terminar la puerta,
// en vez de la sección sale «Hoy es tu día 1 de 23», con su calendario y tres cosas para empezar. Se ve una sola vez
// (datos/llegada.ts). Los pasos dependen del cargo y llevan a secciones que esa persona sí tiene.

type Paso = [ruta: string, titulo: string, texto: string];
const PASOS: Record<"supervisor" | "operaciones", { pasos: Paso[]; empezar: string }> = {
  supervisor: {
    empezar: "Empezar con mi hoja de pruebas",
    pasos: [
      ["hoja", "Abre tu hoja de pruebas", "Ahí están las pruebas de la versión que toca."],
      ["incidencias", "Reporta lo que encuentres", "Qué falla y qué pasó, para que el equipo lo arregle."],
      ["tus-datos", "Revisa tus datos", "Puedes pedir cambios cuando quieras."],
    ],
  },
  operaciones: {
    empezar: "Empezar con las incidencias",
    pasos: [
      ["incidencias-equipo", "Mira las incidencias del equipo", "Lo que el equipo reporta, en un solo lugar."],
      ["monitoreo", "Revisa el monitoreo", "Si los servicios de Life Music responden."],
      ["tus-datos", "Revisa tus datos", "Puedes pedir cambios cuando quieras."],
    ],
  },
};

export function Bienvenida({ yo }: { yo: Yo }) {
  const p = yo.yo;
  const primer = p.nombre.split(" ")[0] ?? "";
  const titulo = useRef<HTMLHeadingElement>(null);
  const temporada = temporadaDe(p, yo.hoy);
  const dia = p.diaCargo;
  const plan = PASOS[p.rol === "operaciones" ? "operaciones" : "supervisor"];
  // Solo los pasos que su rol de verdad tiene (seccionPorRuta cae en la primera si no).
  const pasos = plan.pasos.filter(([ruta]) => seccionPorRuta(ruta, p.rol).ruta === ruta);

  // Al llegar, el lector de pantalla anuncia la bienvenida.
  useEffect(() => titulo.current?.focus(), []);

  const ir = (ruta: string | null) => {
    cerrarBienvenida();
    if (ruta) navegar(href(seccionPorRuta(ruta, p.rol)));
    // El foco va al título de la sección, que puede tardar en llegar (se baja aparte la primera vez): se espera
    // hasta 5 s. Si se queda en la misma sección, no hay cambio de sección que lo mueva solo.
    const hasta = performance.now() + 5000;
    const buscar = () => {
      const t = document.getElementById("titulo-seccion");
      if (t) t.focus();
      else if (performance.now() < hasta) requestAnimationFrame(buscar);
    };
    requestAnimationFrame(buscar);
  };

  // El recorrido guiado (10-12, propuesta B · El foco): la Sala, parada por parada, antes de empezar.
  const recorrer = () => {
    cerrarBienvenida();
    iniciarRecorrido("sala", paradasSala(p.rol), { conCierre: true });
  };

  return (
    <div className="vista">
      <section className="caja bienvenida" aria-labelledby="titulo-bienvenida">
        {temporada && (
          <div className="bienvenida-calendario">
            <CalendarioTemporada t={temporada} chico />
          </div>
        )}
        <div className="bienvenida-texto">
          <p className="t3">Primera vez · esto se ve una sola vez</p>
          <h1 id="titulo-bienvenida" ref={titulo} tabIndex={-1}>
            {dia && dia.dia >= 1 && dia.dia <= dia.total ? `Hoy es tu día ${dia.dia} de ${dia.total}, ${primer}.` : `Te damos la bienvenida a la Sala, ${primer}.`}
          </h1>
          <p className="t2">Ya estás dentro como {p.cargo}. Esto es lo primero:</p>
          <ul className="bienvenida-pasos">
            {pasos.map(([ruta, t, x]) => (
              <li key={ruta}>
                <a
                  href={href(seccionPorRuta(ruta, p.rol))}
                  onClick={(e) => {
                    e.preventDefault();
                    ir(ruta);
                  }}
                >
                  <Icono id="flecha" tam={18} />
                  <span>
                    <b>{t}</b>
                    <span className="t3">{x}</span>
                  </span>
                </a>
              </li>
            ))}
          </ul>
          <div className="fila-botones">
            <button type="button" className="btn prim grande" onClick={() => ir(pasos[0]?.[0] ?? null)}>
              {plan.empezar}
            </button>
            <button type="button" className="btn grande" onClick={() => ir(null)}>
              Ver la Sala
            </button>
            <button type="button" className="enlace bienvenida-recorrido" onClick={recorrer}>
              Muéstrame la Sala primero
            </button>
          </div>
          <p className="t3 bienvenida-nota">Si no lo ves ahora, queda en tu cuenta: «Ver el recorrido otra vez».</p>
        </div>
      </section>
    </div>
  );
}
