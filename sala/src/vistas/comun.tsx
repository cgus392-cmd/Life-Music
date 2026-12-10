import { AlertDialog } from "@base-ui/react/alert-dialog";
import { Dialog } from "@base-ui/react/dialog";
import { useEffect, useRef, useState, type FormEvent, type ReactNode, type RefObject } from "react";
import type { EstadoFrente } from "../datos/api";
import { mensajeDe } from "../datos/mensajes";
import { Icono } from "../marca/Icono";

// Piezas que comparten las vistas de la Sala (propuesta A · Consola): la cabecera de cada sección, el panel de
// detalle a la derecha y los nombres de los estados. Los estados siempre van con palabras, nunca solo con color.

export const ESTADO_FRENTE: Record<EstadoFrente, [texto: string, tono: string]> = {
  "en-marcha": ["En marcha", "info"],
  "espera-cg": ["Espera a CG", "aviso"],
  "en-pausa": ["En pausa", ""],
  lista: ["Lista", "ok"],
};

export function Etiqueta({ tono, children }: { tono?: string | undefined; children: ReactNode }) {
  return <span className={tono ? `etq ${tono}` : "etq"}>{children}</span>;
}

/** El título de la sección (recibe el foco al llegar) con su línea de contexto y sus botones. */
export function CabeceraVista({
  titulo,
  refTitulo,
  sub,
  acciones,
}: {
  titulo: string;
  refTitulo: RefObject<HTMLHeadingElement | null>;
  sub?: ReactNode;
  acciones?: ReactNode;
}) {
  return (
    <div className="vista-cab">
      <div className="vista-titulo">
        <h1 id="titulo-seccion" ref={refTitulo} tabIndex={-1}>
          {titulo}
        </h1>
        {sub && <span className="t3">{sub}</span>}
      </div>
      {acciones && <div className="vista-acciones">{acciones}</div>}
    </div>
  );
}

/** Lo que se muestra mientras llega algo, o cuando falla con su botón para reintentar. */
export function Estado({ error, recargar, que }: { error: string | null; recargar: () => void; que: string }) {
  if (!error) return <p className="estado-vista t3">Cargando…</p>;
  return (
    <div className="estado-vista">
      <p>No se pudo leer {que}.</p>
      <button type="button" className="btn peq" onClick={recargar}>
        Intentar otra vez
      </button>
    </div>
  );
}

/**
 * El panel de detalle a la derecha (en el teléfono, encima de todo). Al abrirse, el foco va a su título; Esc lo
 * cierra (si no hay un diálogo abierto encima). Quien lo abre se encarga de devolver el foco a la fila.
 */
export function PanelDetalle({
  etiqueta,
  titulo,
  alCerrar,
  children,
  suelto = false,
}: {
  etiqueta: string;
  titulo: string;
  alCerrar: () => void;
  children: ReactNode;
  /** Fuera de una tabla con panel (en su propia columna, como en «Mi hoja de pruebas»): con su borde de tarjeta. */
  suelto?: boolean;
}) {
  const cab = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    cab.current?.focus();
  }, [titulo]);
  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !document.querySelector('[role="dialog"], [role="alertdialog"]')) alCerrar();
    };
    window.addEventListener("keydown", tecla);
    return () => window.removeEventListener("keydown", tecla);
  }, [alCerrar]);
  return (
    <aside className={suelto ? "panel-detalle caja suelto" : "panel-detalle caja"} aria-labelledby="titulo-panel">
      <div className="panel-cab">
        <div>
          <span className="t3 panel-etiqueta">{etiqueta}</span>
          <h2 id="titulo-panel" ref={cab} tabIndex={-1}>
            {titulo}
          </h2>
        </div>
        <button type="button" className="boton-icono" aria-label="Cerrar el detalle" onClick={alCerrar}>
          <Icono id="cerrar" />
        </button>
      </div>
      <div className="panel-cuerpo">{children}</div>
    </aside>
  );
}

/** Filtros de una sola elección, como botones (cada uno dice si está puesto). */
export function Chips<T extends string>({
  opciones,
  valor,
  cambiar,
  nombre,
}: {
  opciones: { valor: T; texto: string; cuenta?: number }[];
  valor: T;
  cambiar: (v: T) => void;
  nombre: string;
}) {
  return (
    <div className="chips" role="group" aria-label={nombre}>
      {opciones.map((o) => (
        <button key={o.valor} type="button" className="chip" aria-pressed={o.valor === valor} onClick={() => cambiar(o.valor)}>
          {o.texto}
          {o.cuenta !== undefined && <span className="chip-cuenta">{o.cuenta}</span>}
        </button>
      ))}
    </div>
  );
}

/** Devuelve el foco a la fila que abrió el panel (para quien navega con teclado o lector de pantalla). */
/** Al cerrar un panel, el foco vuelve a la fila que lo abrió. Se hace en el acto (la fila sigue en pantalla) y otra vez
 *  en el cuadro siguiente por si la tabla se volvió a pintar: si la pestaña está en segundo plano el navegador pausa
 *  los cuadros, y antes el foco caía al comienzo de la página (bloque 8). */
export const enfocarFila = (id: string) => {
  // Si la fila ya no está (un filtro la sacó, por ejemplo al cerrar una incidencia con «Abiertas»), va al título.
  const enfocar = () => (document.getElementById(`fila-${id}`) ?? document.getElementById("titulo-seccion"))?.focus();
  enfocar();
  window.requestAnimationFrame(() => {
    if (document.activeElement === document.body) enfocar();
  });
};

/** El parámetro de la dirección que dice qué fila está abierta (?f=…), para poder enlazarla desde el Resumen. */
export function leerElegida(): string | null {
  return new URLSearchParams(window.location.search).get("f");
}
export function guardarElegida(id: string | null) {
  const url = new URL(window.location.href);
  if (id) url.searchParams.set("f", id);
  else url.searchParams.delete("f");
  window.history.replaceState(null, "", url.pathname + url.search);
}

/**
 * Pregunta antes de algo que no se deshace solo (descartar, descalificar, anular). El botón de confirmar dice
 * exactamente qué hace; si el servidor dice que no, el error queda dentro del diálogo.
 */
export function Confirmar({
  abierto,
  cambiar,
  titulo,
  texto,
  boton,
  peligro = false,
  hacer,
  focoDespues,
}: {
  abierto: boolean;
  cambiar: (v: boolean) => void;
  titulo: string;
  texto: ReactNode;
  boton: string;
  peligro?: boolean;
  hacer: () => Promise<void>;
  /** A dónde va el foco si se hizo (cuando el botón que abrió la pregunta ya no existe). */
  focoDespues?: () => HTMLElement | null;
}) {
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const hecho = useRef(false);
  const confirmar = async () => {
    setOcupado(true);
    setError("");
    try {
      await hacer();
      hecho.current = true;
      cambiar(false);
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(false);
    }
  };
  return (
    <AlertDialog.Root
      open={abierto}
      onOpenChange={(v) => {
        if (!ocupado) {
          setError("");
          if (v) hecho.current = false;
          cambiar(v);
        }
      }}
    >
      <AlertDialog.Portal>
        <AlertDialog.Backdrop className="velo" />
        <AlertDialog.Popup className="dialogo" finalFocus={() => (hecho.current && focoDespues ? focoDespues() : true)}>
          <AlertDialog.Title className="dialogo-titulo">{titulo}</AlertDialog.Title>
          <AlertDialog.Description className="t2">{texto}</AlertDialog.Description>
          {error && (
            <p className="error-form" role="alert">
              {error}
            </p>
          )}
          <div className="fila-botones fin">
            <AlertDialog.Close className="btn" disabled={ocupado}>
              Cancelar
            </AlertDialog.Close>
            <button type="button" className={peligro ? "btn peligro" : "btn prim"} disabled={ocupado} onClick={confirmar}>
              {ocupado ? "Un momento…" : boton}
            </button>
          </div>
        </AlertDialog.Popup>
      </AlertDialog.Portal>
    </AlertDialog.Root>
  );
}

/** Para el «initialFocus» de un diálogo con formulario: el foco va al primer campo del diálogo abierto (bloque 8: antes
 *  caía en la X de cerrar). Con el dedo se deja el de siempre, para no sacar el teclado del teléfono sin que lo pidan. */
export function primerCampo(tipo: string): HTMLElement | boolean {
  if (tipo === "touch") return true;
  const abiertos = document.querySelectorAll('[role="dialog"]');
  const ultimo = abiertos[abiertos.length - 1];
  return (
    ultimo?.querySelector<HTMLElement>("form input:not([type=hidden]):not([disabled]), form textarea:not([disabled]), form select:not([disabled])") ??
    true
  );
}

/**
 * Un diálogo con formulario (descalificar con motivo, regalar luces, programar un pago…). `enviar` recibe lo escrito;
 * si devuelve un texto, es un error de la persona y se muestra sin llamar al servidor.
 */
export function DialogoForm({
  abierto,
  cambiar,
  titulo,
  descripcion,
  boton,
  peligro = false,
  enviar,
  children,
  focoInicial,
}: {
  abierto: boolean;
  cambiar: (v: boolean) => void;
  titulo: string;
  descripcion?: ReactNode;
  boton: string;
  peligro?: boolean;
  enviar: (datos: FormData) => Promise<string | void>;
  children: ReactNode;
  /** El campo que recibe el foco al abrir. Si no se dice, el primero del formulario (ver primerCampo). */
  focoInicial?: RefObject<HTMLElement | null>;
}) {
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");
  const alEnviar = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setOcupado(true);
    setError("");
    try {
      const malo = await enviar(new FormData(e.currentTarget));
      if (malo) setError(malo);
      else cambiar(false);
    } catch (err) {
      setError(mensajeDe(err));
    } finally {
      setOcupado(false);
    }
  };
  return (
    <Dialog.Root
      open={abierto}
      onOpenChange={(v) => {
        if (ocupado) return;
        setError("");
        cambiar(v);
      }}
    >
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="dialogo" initialFocus={focoInicial ?? primerCampo}>
          <div className="dialogo-cab">
            <Dialog.Title>{titulo}</Dialog.Title>
            <Dialog.Close className="boton-icono" aria-label="Cerrar">
              <Icono id="cerrar" />
            </Dialog.Close>
          </div>
          {descripcion && <Dialog.Description className="t2">{descripcion}</Dialog.Description>}
          <form className="formulario" onSubmit={alEnviar} noValidate>
            {children}
            {error && (
              <p className="error-form" role="alert">
                {error}
              </p>
            )}
            <div className="fila-botones fin">
              <Dialog.Close className="btn" disabled={ocupado}>
                Cancelar
              </Dialog.Close>
              <button type="submit" className={peligro ? "btn peligro" : "btn prim"} disabled={ocupado}>
                {ocupado ? "Un momento…" : boton}
              </button>
            </div>
          </form>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}

/** Las fechas de la base de la comunidad vienen como «AAAA-MM-DD HH:MM:SS» en UTC. */
export const msDeUtc = (t: string | null | undefined): number => (t ? Date.parse(`${t.replace(" ", "T")}Z`) : NaN);
