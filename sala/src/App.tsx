import { useEffect, useMemo, useState } from "react";
import type { Decision, Yo } from "./datos/api";
import { hoyLargo } from "./datos/fechas";
import { useDatos } from "./datos/useDatos";
import { useSesion } from "./datos/sesion";
import { Buscador } from "./marco/Buscador";
import { Aparatos } from "./marco/Cuenta";
import { Marco, useFocoAlTitulo } from "./marco/Marco";
import { href, seccionPorRuta, seccionesPara, useRuta } from "./rutas";
import { api } from "./datos/api";
import { Cargando, Cerrada, SinRed } from "./vistas/Fuera";
import { Acta } from "./vistas/puerta/Acta";
import { Arranque } from "./vistas/puerta/Arranque";
import { Pase } from "./vistas/puerta/Pase";
import { AceptarPolitica, PaginaPolitica } from "./vistas/puerta/Politica";
import { Pendiente } from "./vistas/Pendiente";
import { Aguinaldo } from "./vistas/comunidad/Aguinaldo";
import { Resenas } from "./vistas/comunidad/Resenas";
import { Frentes } from "./vistas/produccion/Frentes";
import { Ideas } from "./vistas/produccion/Ideas";
import { Versiones } from "./vistas/produccion/Versiones";
import { Resumen } from "./vistas/resumen/Resumen";

export function App() {
  const { sesion, recargar } = useSesion();
  const ruta = useRuta();
  const salir = () => {
    api.post("/salir").finally(recargar);
  };

  if (sesion.fase === "cargando") return <Cargando />;
  // La política se lee sin entrar (enlace desde el acta y desde la aceptación).
  if (ruta === "politica") return <PaginaPolitica estado={"estado" in sesion ? sesion.estado : null} />;

  switch (sesion.fase) {
    case "sin-red":
      return <SinRed reintentar={sesion.reintentar} />;
    case "cerrada":
      return <Cerrada />;
    case "arranque":
      return <Arranque entrar={recargar} />;
    case "puerta":
      return <Pase entrar={recargar} />;
    case "requisito":
      return sesion.requisito === "acta" ? (
        <Acta persona={sesion.yo.yo} entrar={recargar} salir={salir} />
      ) : (
        <AceptarPolitica yo={sesion.yo} entrar={recargar} salir={salir} />
      );
    case "dentro":
      return <Consola yo={sesion.yo} salir={salir} recargar={recargar} />;
  }
}

function Consola({ yo, salir, recargar }: { yo: Yo; salir: () => void; recargar: () => void }) {
  const persona = yo.yo;
  const ruta = useRuta();
  const actual = seccionPorRuta(ruta, persona.rol);
  const secciones = useMemo(() => seccionesPara(persona.rol), [persona.rol]);
  const [buscando, setBuscando] = useState(false);
  const [viendoAparatos, setViendoAparatos] = useState(false);
  const titulo = useFocoAlTitulo(actual.id);
  const duenio = persona.rol === "duenio";

  // Lo que espera a CG: alimenta «Necesita tu decisión» y los contadores de la barra lateral (por sección).
  const decisiones = useDatos<{ decisiones: Decision[] }>(duenio ? "/decisiones" : null, 2 * 60_000);
  const lista = decisiones.datos?.decisiones ?? null;
  const pendientes = useMemo(() => {
    const cuenta: Record<string, number> = {};
    for (const d of lista ?? []) cuenta[d.seccion] = (cuenta[d.seccion] ?? 0) + 1;
    return cuenta;
  }, [lista]);

  // Si la dirección no es de su rol (o no existe), la barra de direcciones muestra la sección a la que cayó.
  useEffect(() => {
    if (actual.ruta !== ruta) window.history.replaceState(null, "", href(actual));
  }, [actual, ruta]);

  // Ctrl K (o Cmd K) abre la paleta desde cualquier parte.
  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setBuscando((v) => !v);
      }
    };
    window.addEventListener("keydown", tecla);
    return () => window.removeEventListener("keydown", tecla);
  }, []);

  return (
    <>
      <Marco
        persona={persona}
        actual={actual}
        pendientes={pendientes}
        acciones={actual.id === "resumen" ? <span className="t3 fecha-hoy">{hoyLargo()}</span> : undefined}
        abrirBuscador={() => setBuscando(true)}
        cuenta={{ abrirAparatos: () => setViendoAparatos(true), salir }}
      >
        {(() => {
          const recargarDecisiones = () => void decisiones.recargar();
          switch (actual.id) {
            case "resumen":
              return <Resumen titulo={titulo} decisiones={{ lista, error: decisiones.error, recargar: recargarDecisiones }} />;
            case "frentes":
              return <Frentes key={actual.id} titulo={titulo} />;
            case "ideas":
              return <Ideas key={actual.id} titulo={titulo} alCambiar={recargarDecisiones} />;
            case "versiones":
              return <Versiones titulo={titulo} />;
            case "aguinaldo":
              return <Aguinaldo key={actual.id} titulo={titulo} duenio={duenio} />;
            case "resenas":
              return <Resenas titulo={titulo} alCambiar={recargarDecisiones} />;
            default:
              return <Pendiente seccion={actual} titulo={titulo} />;
          }
        })()}
      </Marco>
      <Buscador abierto={buscando} cambiar={setBuscando} secciones={secciones} />
      <Aparatos abierto={viendoAparatos} cambiar={setViendoAparatos} aparatos={yo.aparatos} recargar={recargar} />
    </>
  );
}
