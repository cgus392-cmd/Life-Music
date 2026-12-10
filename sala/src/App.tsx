import { Component, lazy, Suspense, useEffect, useMemo, useState, type ComponentType, type ReactNode } from "react";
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
import { Bienvenida } from "./vistas/Bienvenida";
import { Recorrido } from "./marco/Recorrido";
import { iniciarRecorrido, paradasSala } from "./datos/recorrido";
import { useRecienLlegada } from "./datos/llegada";

// Bloque 8: cada grupo de secciones es un archivo aparte que se baja la primera vez que se abre. Así la persona del
// equipo no baja las vistas de CG, quien ya entró no baja la puerta, y la primera carga pesa menos.
// eslint-disable-next-line @typescript-eslint/no-explicit-any -- lazy() pide ComponentType<any>; las props siguen tipadas por M[K].
function perezosa<M extends Record<K, ComponentType<any>>, K extends keyof M>(cargar: () => Promise<M>, nombre: K) {
  return lazy(() => cargar().then((m) => ({ default: m[nombre] })));
}
const puerta = () => import("./vistas/puerta");
const produccion = () => import("./vistas/produccion");
const comunidad = () => import("./vistas/comunidad");
const equipo = () => import("./vistas/equipo");
const sistema = () => import("./vistas/sistema");
const trabajo = () => import("./vistas/trabajo");

const Acta = perezosa(puerta, "Acta");
const Arranque = perezosa(puerta, "Arranque");
const Pase = perezosa(puerta, "Pase");
const AceptarPolitica = perezosa(puerta, "AceptarPolitica");
const PaginaPolitica = perezosa(puerta, "PaginaPolitica");
const Resumen = perezosa(() => import("./vistas/resumen/Resumen"), "Resumen");
const Frentes = perezosa(produccion, "Frentes");
const Ideas = perezosa(produccion, "Ideas");
const Versiones = perezosa(produccion, "Versiones");
const Aguinaldo = perezosa(comunidad, "Aguinaldo");
const Avisos = perezosa(comunidad, "Avisos");
const PersonasApp = perezosa(comunidad, "PersonasApp");
const Resenas = perezosa(comunidad, "Resenas");
const LuzVerde = perezosa(equipo, "LuzVerde");
const Pagos = perezosa(equipo, "Pagos");
// Bloque 9: aparte del grupo «equipo», porque también la abre Operaciones, que no baja las vistas de CG.
const IncidenciasEquipo = perezosa(() => import("./vistas/equipo/IncidenciasEquipo"), "IncidenciasEquipo");
const Pases = perezosa(equipo, "Pases");
const Personas = perezosa(equipo, "Personas");
const Datos = perezosa(sistema, "Datos");
const Bitacora = perezosa(sistema, "Bitacora");
const Conexiones = perezosa(sistema, "Conexiones");
const Fallas = perezosa(sistema, "Fallas");
const Monitoreo = perezosa(sistema, "Monitoreo");
const Hoja = perezosa(trabajo, "Hoja");
const Historial = perezosa(trabajo, "Historial");
const Incidencias = perezosa(trabajo, "Incidencias");
const MiPago = perezosa(trabajo, "MiPago");
const TusDatos = perezosa(trabajo, "TusDatos");

/**
 * Si un archivo no llega (sin red, o la Sala se actualizó y el archivo viejo ya no existe) o una vista se rompe, se
 * dice con palabras y se ofrece recargar, en vez de dejar la pantalla en blanco. `clave` lo reinicia al cambiar de sección.
 */
class CargaSegura extends Component<{ clave: string; titulo?: string; fuera?: boolean; children: ReactNode }, { fallo: boolean }> {
  override state = { fallo: false };
  static getDerivedStateFromError() {
    return { fallo: true };
  }
  override componentDidUpdate(antes: { clave: string }) {
    if (antes.clave !== this.props.clave && this.state.fallo) this.setState({ fallo: false });
  }
  override render() {
    if (!this.state.fallo) return this.props.children;
    const aviso = (
      <div className="estado-vista" role="alert">
        <p>No se pudo abrir esta parte de la Sala. Puede que no haya red o que la Sala se haya actualizado.</p>
        <button type="button" className="btn peq" onClick={() => window.location.reload()}>
          Recargar la página
        </button>
      </div>
    );
    if (this.props.fuera) return <div className="fuera">{aviso}</div>;
    return (
      <div className="vista">
        {this.props.titulo && (
          <div className="vista-cab">
            <div className="vista-titulo">
              <h1 id="titulo-seccion">{this.props.titulo}</h1>
            </div>
          </div>
        )}
        {aviso}
      </div>
    );
  }
}

function Abriendo() {
  return (
    <div className="vista" aria-busy="true">
      <p className="estado-vista t3" role="status">
        Abriendo…
      </p>
    </div>
  );
}

export function App() {
  const { sesion, recargar } = useSesion();
  const ruta = useRuta();
  const salir = () => {
    api.post("/salir").finally(recargar);
  };

  if (sesion.fase === "cargando") return <Cargando />;

  const pantalla = (() => {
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
        return <Pase entrar={recargar} estado={sesion.estado} />;
      case "requisito":
        return sesion.requisito === "acta" ? (
          <Acta persona={sesion.yo.yo} hoy={sesion.yo.hoy} entrar={recargar} salir={salir} />
        ) : (
          <AceptarPolitica yo={sesion.yo} entrar={recargar} salir={salir} />
        );
      case "dentro":
        return <Consola yo={sesion.yo} salir={salir} recargar={recargar} />;
    }
  })();

  return (
    <CargaSegura clave={`${sesion.fase}-${ruta}`} fuera>
      <Suspense fallback={<Cargando />}>{pantalla}</Suspense>
    </CargaSegura>
  );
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
  const llegada = useRecienLlegada();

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

  const vista = () => {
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
      case "personas-app":
        return <PersonasApp key={actual.id} titulo={titulo} />;
      case "avisos":
        return <Avisos titulo={titulo} />;
      case "fallas":
        return <Fallas key={actual.id} titulo={titulo} />;
      case "luz-verde":
        return <LuzVerde titulo={titulo} alCambiar={recargarDecisiones} />;
      case "personas":
        return <Personas key={actual.id} titulo={titulo} alCambiar={recargarDecisiones} />;
      case "pases":
        return <Pases titulo={titulo} yo={yo} recargarYo={recargar} alCambiar={recargarDecisiones} />;
      case "incidencias-equipo":
        return <IncidenciasEquipo key={actual.id} titulo={titulo} alCambiar={recargarDecisiones} />;
      case "pagos":
        return <Pagos key={actual.id} titulo={titulo} alCambiar={recargarDecisiones} />;
      case "datos":
        return <Datos titulo={titulo} alCambiar={recargarDecisiones} />;
      case "monitoreo":
        return <Monitoreo titulo={titulo} />;
      case "conexiones":
        return <Conexiones titulo={titulo} yo={yo} abrirAparatos={() => setViendoAparatos(true)} />;
      case "bitacora":
        return <Bitacora titulo={titulo} />;
      case "hoja":
        return <Hoja key={actual.id} titulo={titulo} yo={yo} />;
      case "incidencias":
        return <Incidencias titulo={titulo} />;
      case "mi-pago":
        return <MiPago titulo={titulo} />;
      case "historial":
        return <Historial titulo={titulo} />;
      case "tus-datos":
        return <TusDatos titulo={titulo} yo={yo} abrirAparatos={() => setViendoAparatos(true)} />;
      default:
        // No pasa: cada sección de rutas.ts tiene su vista desde el bloque 9 (ya no hay Sala anterior a la que mandar).
        return (
          <div className="vista">
            <h1 id="titulo-seccion" ref={titulo} tabIndex={-1}>
              {actual.titulo}
            </h1>
          </div>
        );
    }
  };

  return (
    <>
      <Marco
        persona={persona}
        actual={actual}
        pendientes={pendientes}
        acciones={actual.id === "resumen" ? <span className="t3 fecha-hoy">{hoyLargo()}</span> : undefined}
        abrirBuscador={() => setBuscando(true)}
        cuenta={{
          abrirAparatos: () => setViendoAparatos(true),
          salir,
          // El menú se cierra y devuelve el foco a la cuenta; después arranca (y al terminar, el foco vuelve ahí).
          verRecorrido: duenio
            ? undefined
            : () => {
                window.setTimeout(() => iniciarRecorrido("sala", paradasSala(persona.rol), { conCierre: true }), 200);
              },
        }}
      >
        {/* La primera vez, justo después de la puerta: la bienvenida en vez de la sección (una sola vez). */}
        {llegada && !duenio ? (
          <Bienvenida yo={yo} />
        ) : (
          <CargaSegura clave={actual.id} titulo={actual.titulo}>
            <Suspense key={actual.id} fallback={<Abriendo />}>
              {vista()}
            </Suspense>
          </CargaSegura>
        )}
      </Marco>

      <Buscador abierto={buscando} cambiar={setBuscando} secciones={secciones} />
      <Aparatos abierto={viendoAparatos} cambiar={setViendoAparatos} aparatos={yo.aparatos} recargar={recargar} />
      {!duenio && <Recorrido yo={yo} actual={actual} llegada={llegada} />}
    </>
  );
}
