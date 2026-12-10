import { useEffect, useLayoutEffect, useRef, useState, type CSSProperties, type KeyboardEvent } from "react";
import { createPortal } from "react-dom";
import type { Rol, Yo } from "../datos/api";
import {
  EMPEZAR,
  PARADAS_HOJA,
  estadoRecorrido,
  fijarEstado,
  hayRecorrido,
  iniciarRecorrido,
  cancelarRecorrido,
  irA,
  paradasSala,
  primeraRevision,
  siguiente,
  terminar,
  useRecorrido,
  type Activo,
} from "../datos/recorrido";
import { href, navegar, seccionPorRuta, type Seccion } from "../rutas";

// El recorrido guiado · propuesta B, «El foco» (Diseño, 10-12; elegida por CG). La Sala se cubre con un velo del color
// del fondo y lo señalado queda nítido, con el anillo coral del foco del teclado. El globito es invertido y apunta a lo
// señalado con una puntica, sin taparlo nunca. Al cambiar de parada, el hueco viaja (320 ms); el velo aparece una vez
// (220 ms). Con «reducir movimiento» o «Animaciones» apagado, todo aparece quieto (movimiento.css / base.css).
// Mientras está abierto, la Sala queda inerte (no se puede tocar ni llegar con Tab): es un diálogo modal.

type Lado = "der" | "izq" | "arriba" | "abajo";
interface Caja {
  l: number;
  t: number;
  r: number;
  b: number;
  cy: number;
  ax: number;
}
interface Puesto {
  x: number;
  y: number;
  lado: Lado | null;
  pico: number;
}

const HOLGURA = 6; // alrededor de lo señalado
const SEPARACION = 16; // entre lo señalado y el globito
const MARGEN = 12;

/** Lo señalado: el primer elemento visible con esa parada (escritorio y teléfono tienen cada uno el suyo). */
function objetivo(id: string): HTMLElement | null {
  for (const el of document.querySelectorAll<HTMLElement>(`[data-recorrido~="${id}"]`)) {
    if (el.getClientRects().length > 0) return el;
  }
  return null;
}

function medir(el: HTMLElement): Caja {
  const r = el.getBoundingClientRect();
  const W = window.innerWidth;
  const H = window.innerHeight;
  const l = Math.max(r.left - HOLGURA, 3);
  const t = Math.max(r.top - HOLGURA, 3);
  const der = Math.min(r.right + HOLGURA, W - 3);
  const b = Math.min(r.bottom + HOLGURA, H - 3);
  return { l, t, r: der, b, cy: (t + b) / 2, ax: r.width > 380 ? r.left + 150 : (r.left + r.right) / 2 };
}

function ladoPreferido(el: HTMLElement | null): Lado {
  if (!el) return "abajo";
  if (el.closest(".barra-movil")) return "arriba";
  if (el.closest(".cabecera-movil")) return "abajo";
  if (el.closest(".lateral")) return "der";
  if (el.matches(".botones-marca")) return window.innerWidth >= 900 ? "izq" : "arriba";
  return "abajo";
}

const entre = (v: number, min: number, max: number) => Math.min(Math.max(v, min), Math.max(min, max));

function colocar(c: Caja, gw: number, gh: number, preferido: Lado): Puesto {
  const W = window.innerWidth;
  const H = window.innerHeight;
  const cabe: Record<Lado, boolean> = {
    der: c.r + SEPARACION + gw <= W - 8,
    izq: c.l - SEPARACION - gw >= 8,
    arriba: c.t - SEPARACION - gh >= 8,
    abajo: c.b + SEPARACION + gh <= H - 8,
  };
  const lado = ([preferido, "abajo", "arriba", "der", "izq"] as Lado[]).find((l) => cabe[l]) ?? (H - c.b > c.t ? "abajo" : "arriba");
  let x: number;
  let y: number;
  if (lado === "der" || lado === "izq") {
    x = lado === "der" ? c.r + SEPARACION : c.l - SEPARACION - gw;
    y = entre(c.cy - 34, MARGEN, H - gh - MARGEN);
    return { x, y, lado, pico: entre(c.cy - y, 16, gh - 16) };
  }
  x = entre(c.ax - gw / 2, 16, W - gw - 16);
  y = lado === "arriba" ? c.t - SEPARACION - gh : c.b + SEPARACION;
  return { x, y, lado, pico: entre(c.ax - x, 16, gw - 16) };
}

const dos = (n: number) => String(n).padStart(2, "0");

/** El foco al título de la sección, que puede tardar en llegar (se baja aparte la primera vez). */
function enfocarTitulo() {
  const hasta = performance.now() + 5000;
  const buscar = () => {
    const t = document.getElementById("titulo-seccion");
    if (t) t.focus();
    else if (performance.now() < hasta) requestAnimationFrame(buscar);
  };
  requestAnimationFrame(buscar);
}

/** Los 3 globitos de la hoja, cuando la hoja ya muestra su toma y sus puntos (se espera hasta 15 s). */
function empezarHojaCuandoEste(): () => void {
  let vivo = true;
  const hasta = performance.now() + 15000;
  let t = 0;
  const mirar = () => {
    if (!vivo || hayRecorrido()) return;
    const e = estadoRecorrido();
    if (!e || PARADAS_HOJA.every((p) => e.vistas.includes(p.id))) return;
    if (objetivo("hoja:toma") && objetivo("hoja:punto")) iniciarRecorrido("hoja", PARADAS_HOJA);
    else if (performance.now() < hasta) t = window.setTimeout(mirar, 400);
  };
  t = window.setTimeout(mirar, 1200);
  return () => {
    vivo = false;
    window.clearTimeout(t);
  };
}

export function Recorrido({ yo, actual, llegada }: { yo: Yo; actual: Seccion; llegada: boolean }) {
  const p = yo.yo;
  const duenio = p.rol === "duenio";
  fijarEstado(p.id, yo.recorrido);
  const activo = useRecorrido();

  // Al entrar (no justo después de la puerta): retomar donde iba, una sola vez, o mostrar solo las paradas nuevas a
  // quien ya vio el recorrido.
  useEffect(() => {
    if (duenio || llegada) return;
    const t = window.setTimeout(() => {
      const e = estadoRecorrido();
      if (!e || hayRecorrido() || !primeraRevision(p.id)) return;
      const sala = paradasSala(p.rol);
      const desde = e.pausa && !e.retomado ? sala.findIndex((x) => x.id === e.pausa) : -1;
      if (desde >= 0) return iniciarRecorrido("sala", sala, { desde, conCierre: true, retomando: true });
      const vistas = new Set(e.vistas);
      if (sala.some((x) => vistas.has(x.id))) iniciarRecorrido("sala", sala.filter((x) => !vistas.has(x.id)));
    }, 600);
    return () => window.clearTimeout(t);
  }, [duenio, llegada, p.id, p.rol]);

  // La primera vez en la hoja de pruebas: sus 3 globitos.
  useEffect(() => {
    if (duenio || llegada || actual.id !== "hoja") return;
    return empezarHojaCuandoEste();
  }, [duenio, llegada, actual.id]);

  if (!activo || duenio) return null;
  return createPortal(<Capa activo={activo} rol={p.rol} primer={p.nombre.split(" ")[0] ?? ""} />, document.body);
}

function Capa({ activo, rol, primer }: { activo: Activo; rol: Rol; primer: string }) {
  const parada = activo.cierre ? null : activo.paradas[activo.i]!;
  const [el, setEl] = useState<HTMLElement | null>(null);
  const [caja, setCaja] = useState<Caja | null>(null);
  const [puesto, setPuesto] = useState<Puesto | null>(null);
  const [vuelta, setVuelta] = useState(0); // para buscar otra vez si lo señalado se va de la pantalla
  const globo = useRef<HTMLDivElement>(null);
  const principal = useRef<HTMLButtonElement>(null);
  const n = activo.paradas.length;
  const clave = activo.cierre ? "cierre" : parada!.id;

  // La Sala queda inerte mientras dura; al terminar, el foco vuelve a donde estaba.
  useEffect(() => {
    const app = document.getElementById("app");
    const antes = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    app?.setAttribute("inert", "");
    // Esc es del recorrido: se atrapa antes que nadie (captura en window), para que no cierre además el panel abierto.
    const esc = (e: globalThis.KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        e.stopPropagation();
        terminar("saltado");
      }
    };
    window.addEventListener("keydown", esc, true);
    // «Atrás» del navegador cambia la sección por debajo: el recorrido se cierra sin dar nada por visto.
    window.addEventListener("popstate", cancelarRecorrido);
    return () => {
      window.removeEventListener("keydown", esc, true);
      window.removeEventListener("popstate", cancelarRecorrido);
      app?.removeAttribute("inert");
      // Si lo que tenía el foco ya no está (la bienvenida se fue), el foco va al título de la sección.
      if (antes?.isConnected && antes !== document.body) antes.focus({ preventScroll: true });
      else enfocarTitulo();
    };
  }, []);

  // Cada parada empieza sin puesto: el globito no se muestra donde estaba el anterior mientras busca lo suyo.
  useLayoutEffect(() => {
    setPuesto(null);
  }, [clave]);

  // Buscar lo señalado (puede tardar: la sección se baja aparte). Si no aparece en 2,5 s, sigue a la próxima.
  useLayoutEffect(() => {
    if (!parada) return;
    let vivo = true;
    const hasta = performance.now() + 2500;
    const buscar = () => {
      if (!vivo) return;
      const e = objetivo(parada.id);
      if (e) {
        const r = e.getBoundingClientRect();
        if (r.top < 64 || r.bottom > window.innerHeight - 80) e.scrollIntoView({ block: "center", inline: "nearest" });
        setEl(e);
      } else if (performance.now() < hasta) requestAnimationFrame(buscar);
      else siguiente();
    };
    buscar();
    return () => {
      vivo = false;
    };
  }, [parada, vuelta]);

  // Medir lo señalado, y otra vez si la pantalla cambia o se mueve.
  useLayoutEffect(() => {
    if (!el || !parada) {
      setCaja(null);
      return;
    }
    const medirYa = () => {
      if (!el.isConnected || el.getClientRects().length === 0) {
        setEl(null);
        setVuelta((v) => v + 1);
        return;
      }
      setCaja(medir(el));
    };
    medirYa();
    window.addEventListener("resize", medirYa);
    window.addEventListener("scroll", medirYa, true);
    const ro = new ResizeObserver(medirYa);
    ro.observe(el);
    return () => {
      window.removeEventListener("resize", medirYa);
      window.removeEventListener("scroll", medirYa, true);
      ro.disconnect();
    };
  }, [el, parada]);

  // Poner el globito (ya pintado, para saber cuánto mide): junto a lo señalado o, en el cierre, al centro.
  useLayoutEffect(() => {
    const g = globo.current;
    if (!g) return;
    if (!parada) {
      setPuesto({ x: (window.innerWidth - g.offsetWidth) / 2, y: Math.max((window.innerHeight - g.offsetHeight) / 2, MARGEN), lado: null, pico: 0 });
      return;
    }
    if (!caja || !el?.matches(`[data-recorrido~="${parada.id}"]`)) return;
    setPuesto(colocar(caja, g.offsetWidth, g.offsetHeight, ladoPreferido(el)));
  }, [caja, el, parada, clave]);

  // Cada parada es un globito nuevo: cuando ya tiene su puesto (antes está escondido y no se puede enfocar), el foco va
  // a su botón principal y el lector lee el título y el texto.
  const puesto0 = puesto !== null;
  useEffect(() => {
    if (puesto0) principal.current?.focus({ preventScroll: true });
  }, [clave, puesto0]);

  // Tab da la vuelta dentro del globito.
  const teclas = (e: KeyboardEvent<HTMLDivElement>) => {
    if (e.key !== "Tab") return;
    const botones = [...(globo.current?.querySelectorAll<HTMLElement>("button:not([disabled]), a[href]") ?? [])];
    if (!botones.length) return;
    const primero = botones[0]!;
    const ultimo = botones[botones.length - 1]!;
    if (e.shiftKey && document.activeElement === primero) {
      e.preventDefault();
      ultimo.focus();
    } else if (!e.shiftKey && document.activeElement === ultimo) {
      e.preventDefault();
      primero.focus();
    }
  };

  const listo = !!parada && !!caja && !!puesto && el?.matches(`[data-recorrido~="${parada.id}"]`);
  const W = typeof window === "undefined" ? 0 : window.innerWidth;
  const H = typeof window === "undefined" ? 0 : window.innerHeight;
  const hueco: CSSProperties =
    listo && caja
      ? { left: caja.l, top: caja.t, width: caja.r - caja.l, height: caja.b - caja.t }
      : { left: W / 2, top: H / 2, width: 0, height: 0 };

  // Lo que se suma al texto según dónde está lo señalado.
  let extra = "";
  if (parada && el) {
    if (parada.id === "buscador" && el.closest(".lateral")) extra = " En el teclado: Ctrl K.";
    const pestana = el.closest(".barra-movil") ? el.getAttribute("data-recorrido") ?? "" : "";
    if (pestana.includes(" ")) extra = ` Está en «${el.textContent?.trim() ?? ""}».`;
  }

  const empezar = EMPEZAR[rol === "operaciones" ? "operaciones" : "supervisor"];
  const irAlEmpezar = () => {
    terminar("visto");
    navegar(href(seccionPorRuta(empezar.ruta, rol)));
    enfocarTitulo();
    if (empezar.ruta === "hoja") empezarHojaCuandoEste();
  };
  const ultima = activo.i === n - 1;

  const estiloGlobo: CSSProperties = puesto ? { left: puesto.x, top: puesto.y } : { left: 0, top: 0, visibility: "hidden" };
  const estiloPico: CSSProperties | null =
    puesto?.lado === "der"
      ? { left: -6, top: puesto.pico - 7 }
      : puesto?.lado === "izq"
        ? { right: -6, top: puesto.pico - 7 }
        : puesto?.lado === "arriba"
          ? { bottom: -6, left: puesto.pico - 7 }
          : puesto?.lado === "abajo"
            ? { top: -6, left: puesto.pico - 7 }
            : null;

  return (
    <div className="recorrido">
      <div className={listo ? "recorrido-hueco" : "recorrido-hueco lleno"} style={hueco} aria-hidden="true" />
      <div
        key={clave}
        ref={globo}
        className={activo.cierre ? "recorrido-globo cierre" : "recorrido-globo"}
        role="dialog"
        aria-modal="true"
        aria-labelledby="recorrido-titulo"
        aria-describedby="recorrido-texto"
        style={estiloGlobo}
        onKeyDown={teclas}
      >
        {estiloPico && parada && <i className="recorrido-pico" style={estiloPico} aria-hidden="true" />}
        {parada ? (
          <>
            <p className="recorrido-cab" aria-hidden="true">
              {dos(activo.i + 1)} / {dos(n)} · {activo.grupo === "hoja" ? "Tu hoja · primera vez" : "La Sala"}
            </p>
            <h2 id="recorrido-titulo">
              <span className="solo-lector">
                Parada {activo.i + 1} de {n}.{" "}
              </span>
              {parada.titulo}
            </h2>
            <p id="recorrido-texto">
              {parada.texto}
              {extra}
            </p>
            <div className="recorrido-pie">
              <button type="button" className="recorrido-saltar" onClick={() => terminar("saltado")}>
                Saltar
              </button>
              <span className="recorrido-espacio" />
              <button type="button" className="btn peq" disabled={activo.i === 0} onClick={() => irA(activo.i - 1)}>
                Atrás
              </button>
              <button type="button" ref={principal} className="btn peq prim" onClick={siguiente}>
                {ultima && !activo.conCierre ? "Terminar" : "Siguiente"}
              </button>
            </div>
          </>
        ) : (
          <>
            <p className="recorrido-cab" aria-hidden="true">
              Fin del recorrido · {n} de {n}
            </p>
            <h2 id="recorrido-titulo">Ya conoces la Sala, {primer}.</h2>
            <ul className="recorrido-lista" aria-label="Lo que viste">
              {activo.paradas.map((x) => (
                <li key={x.id}>{x.titulo}</li>
              ))}
            </ul>
            <p id="recorrido-texto">Si quieres verlo otra vez, está en tu cuenta: «Ver el recorrido otra vez».</p>
            <div className="recorrido-pie">
              <span className="recorrido-espacio" />
              <button type="button" className="btn peq" onClick={() => terminar("visto")}>
                Cerrar
              </button>
              <button type="button" ref={principal} className="btn peq prim" onClick={irAlEmpezar}>
                {empezar.texto}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
