import { useEffect, useRef, useState, type CSSProperties, type KeyboardEvent, type PointerEvent, type ReactNode } from "react";
import { cifra, escala } from "../../datos/cifras";

// Los gráficos del Resumen, en SVG propio (sin librería). Reglas (skill de visualización + Pulso):
// - una sola serie: el énfasis va en coral (la versión más nueva, la línea de las luces); lo demás en gris;
// - rejilla de líneas finas y continuas; las barras con la punta redonda de 4 px y apoyadas en la base;
// - pocas cifras sobre el dibujo (la más nueva y la mayor); el resto en el globo y en la tabla gemela;
// - el globo sale igual con el ratón que con el teclado (flechas), y se anuncia al lector de pantalla.
// Colores: todo por clase (estilos/resumen.css), nada suelto. Los grises pasan 3:1 contra la superficie.

/** Ancho real del contenedor, para dibujar a tamaño de pantalla (las letras no se estiran). */
function useAncho<T extends HTMLElement>() {
  const ref = useRef<T>(null);
  const [ancho, setAncho] = useState(0);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const mirar = new ResizeObserver(([e]) => setAncho(Math.round(e!.contentRect.width)));
    mirar.observe(el);
    return () => mirar.disconnect();
  }, []);
  return [ref, ancho] as const;
}

/** Recorrer un gráfico con el teclado: flechas, Inicio y Fin. Al entrar, empieza en «inicial». */
function useRecorrido(total: number, inicial: number) {
  const [activa, setActiva] = useState<number | null>(null);
  const [conTeclado, setConTeclado] = useState(false);
  const teclas = (e: KeyboardEvent) => {
    const actual = activa ?? inicial;
    const destino =
      e.key === "ArrowRight" || e.key === "ArrowDown" ? Math.min(total - 1, actual + 1)
      : e.key === "ArrowLeft" || e.key === "ArrowUp" ? Math.max(0, actual - 1)
      : e.key === "Home" ? 0
      : e.key === "End" ? total - 1
      : null;
    if (destino === null) return;
    e.preventDefault();
    setActiva(destino);
  };
  return {
    activa,
    setActiva,
    contenedor: {
      tabIndex: 0,
      onKeyDown: teclas,
      onFocus: () => {
        setConTeclado(true);
        setActiva((a) => a ?? inicial);
      },
      onBlur: () => {
        setConTeclado(false);
        setActiva(null);
      },
    },
    soltar: () => {
      if (!conTeclado) setActiva(null);
    },
  };
}

/** El globo: la cifra manda, la etiqueta acompaña. Se queda dentro del gráfico: si no cabe arriba, va abajo. */
function Globo({ x, y, ancho, children }: { x: number; y: number; ancho: number; children: ReactNode }) {
  const borde = 80;
  const izquierda = Math.max(borde, Math.min(ancho - borde, x));
  const abajo = y < 56;
  return (
    <div className={abajo ? "globo abajo" : "globo"} style={{ left: izquierda, top: abajo ? y + 30 : y }} role="status">
      {children}
    </div>
  );
}

const ALTO = 232;
const ARRIBA = 26;
const ABAJO = 30;
const IZQ = 4;
const DER = 48;

/** Barra con la punta de arriba redonda (4 px) y la base recta, apoyada en la línea de cero. */
function barraRedonda(x: number, arriba: number, ancho: number, base: number): string {
  const alto = base - arriba;
  if (alto <= 0) return "";
  const r = Math.min(4, alto, ancho / 2);
  return `M${x} ${base}V${arriba + r}Q${x} ${arriba} ${x + r} ${arriba}H${x + ancho - r}Q${x + ancho} ${arriba} ${x + ancho} ${arriba + r}V${base}Z`;
}

function Rejilla({ marcas, y, x0, x1, formato }: { marcas: number[]; y: (v: number) => number; x0: number; x1: number; formato: (n: number) => string }) {
  return (
    <g className="rejilla">
      {marcas.map((m) => {
        const yy = Math.round(y(m)) + 0.5;
        return (
          <g key={m}>
            <line x1={x0} x2={x1} y1={yy} y2={yy} />
            <text x={x1 + 8} y={yy} dominantBaseline="middle">
              {formato(m)}
            </text>
          </g>
        );
      })}
    </g>
  );
}

// ── Barras verticales: una categoría por barra (las versiones) ─────────────────

export interface Barra {
  clave: string;
  etiqueta: string; // abajo, en el eje
  valor: number;
  detalle: string; // en el globo
}

export function Barras({ barras, nombre, unidad }: { barras: Barra[]; nombre: string; unidad: string }) {
  const [caja, ancho] = useAncho<HTMLDivElement>();
  const n = barras.length;
  const nueva = n - 1; // la más nueva va a la derecha y en coral
  const { activa, setActiva, contenedor, soltar } = useRecorrido(n, nueva);
  const plotW = Math.max(0, ancho - IZQ - DER);
  const base = ALTO - ABAJO;
  const { tope, marcas } = escala(Math.max(0, ...barras.map((b) => b.valor)));
  const y = (v: number) => base - (v / tope) * (base - ARRIBA);
  const banda = n ? plotW / n : 0;
  const grueso = Math.min(48, Math.max(6, banda * 0.5));
  const mayor = barras.reduce((m, b, i) => (b.valor > barras[m]!.valor ? i : m), 0);
  const saltar = banda < 40 ? 2 : 1; // en el teléfono, una etiqueta sí y otra no (la más nueva siempre)
  const centro = (i: number) => IZQ + banda * i + banda / 2;

  const mover = (e: PointerEvent<SVGSVGElement>) => {
    const x = e.clientX - e.currentTarget.getBoundingClientRect().left;
    const i = Math.floor((x - IZQ) / banda);
    setActiva(i >= 0 && i < n ? i : null);
  };

  const b = activa !== null ? barras[activa] : null;
  return (
    <div className="grafico" ref={caja} role="group" aria-label={`${nombre}. Usa las flechas para recorrer las barras.`} {...contenedor}>
      {ancho > 0 && (
        <svg width={ancho} height={ALTO} aria-hidden="true" onPointerMove={mover} onPointerLeave={soltar} className={activa !== null ? "barras con-activa" : "barras"}>
          <Rejilla marcas={marcas} y={y} x0={IZQ} x1={IZQ + plotW} formato={cifra} />
          {barras.map((barra, i) => {
            const x = centro(i) - grueso / 2;
            const clase = ["barra", i === nueva ? "nueva" : "", i === activa ? "activa" : ""].join(" ").trim();
            const rotulo = i === nueva || i === mayor;
            return (
              <g key={barra.clave}>
                {/* --i: el turno de la barra al crecer (movimiento.css). Va por el CSSOM, que la CSP sí deja. */}
                <path className={clase} d={barraRedonda(x, y(barra.valor), grueso, base)} style={{ "--i": i } as CSSProperties} />
                {rotulo && (
                  <text className={i === nueva ? "rotulo fuerte" : "rotulo"} x={centro(i)} y={y(barra.valor) - 8} textAnchor="middle">
                    {cifra(barra.valor)}
                  </text>
                )}
                {(i === nueva || (nueva - i) % saltar === 0) && (
                  <text className={i === nueva ? "eje-x fuerte" : "eje-x"} x={centro(i)} y={ALTO - 9} textAnchor="middle">
                    {barra.etiqueta}
                  </text>
                )}
              </g>
            );
          })}
          <line className="base" x1={IZQ} x2={IZQ + plotW} y1={base + 0.5} y2={base + 0.5} />
        </svg>
      )}
      {b && activa !== null && (
        <Globo x={centro(activa)} y={y(b.valor) - 12} ancho={ancho}>
          <b>
            {cifra(b.valor)} {unidad}
          </b>
          <span>
            {b.etiqueta} · {b.detalle}
          </span>
        </Globo>
      )}
    </div>
  );
}

// ── Línea: un número por día (las luces) ──────────────────────────────────────

export interface Punto {
  clave: string;
  etiqueta: string; // la fecha corta
  valor: number;
}

export function Linea({ puntos, nombre, unidad, referencia }: { puntos: Punto[]; nombre: string; unidad: string; referencia?: { valor: number; texto: string } | undefined }) {
  const [caja, ancho] = useAncho<HTMLDivElement>();
  const n = puntos.length;
  const { activa, setActiva, contenedor, soltar } = useRecorrido(n, n - 1);
  const plotW = Math.max(0, ancho - IZQ - DER);
  const base = ALTO - ABAJO;
  const { tope, marcas } = escala(Math.max(0, referencia?.valor ?? 0, ...puntos.map((p) => p.valor)));
  const y = (v: number) => base - (v / tope) * (base - ARRIBA);
  const x = (i: number) => IZQ + (n > 1 ? (plotW * i) / (n - 1) : plotW);

  // Curva suave que nunca se pasa de los puntos (los controles quedan a la altura de cada extremo).
  let d = n ? `M${x(0)} ${y(puntos[0]!.valor)}` : "";
  for (let i = 1; i < n; i++) {
    const cx = (x(i - 1) + x(i)) / 2;
    d += `C${cx} ${y(puntos[i - 1]!.valor)} ${cx} ${y(puntos[i]!.valor)} ${x(i)} ${y(puntos[i]!.valor)}`;
  }
  const ultimo = n - 1;
  const fechas = plotW > 360 && n > 4 ? [0, Math.floor(ultimo / 2), ultimo] : [0, ultimo];

  const mover = (e: PointerEvent<SVGSVGElement>) => {
    const px = e.clientX - e.currentTarget.getBoundingClientRect().left;
    const i = n > 1 ? Math.round(((px - IZQ) / plotW) * (n - 1)) : 0;
    setActiva(Math.max(0, Math.min(ultimo, i)));
  };

  const p = activa !== null ? puntos[activa] : null;
  return (
    <div className="grafico" ref={caja} role="group" aria-label={`${nombre}. Usa las flechas para recorrer los días.`} {...contenedor}>
      {ancho > 0 && n > 0 && (
        <svg width={ancho} height={ALTO} aria-hidden="true" onPointerMove={mover} onPointerLeave={soltar}>
          <Rejilla marcas={marcas} y={y} x0={IZQ} x1={IZQ + plotW} formato={cifra} />
          {referencia && (
            <g className="referencia">
              <line x1={IZQ} x2={IZQ + plotW} y1={Math.round(y(referencia.valor)) + 0.5} y2={Math.round(y(referencia.valor)) + 0.5} />
              <text x={IZQ} y={y(referencia.valor) - 7}>
                {referencia.texto}
              </text>
            </g>
          )}
          {activa !== null && <line className="cruz" x1={x(activa)} x2={x(activa)} y1={ARRIBA} y2={base} />}
          <path className="trazo" d={d} pathLength={1} />
          {/* La cabeza de la nota del logo, al final de la línea */}
          <ellipse className="cabeza" cx={x(ultimo)} cy={y(puntos[ultimo]!.valor)} rx={6} ry={4.4} transform={`rotate(-22 ${x(ultimo)} ${y(puntos[ultimo]!.valor)})`} />
          {activa !== null && activa !== ultimo && <circle className="punto" cx={x(activa)} cy={y(puntos[activa]!.valor)} r={4} />}
          {fechas.map((i) => (
            <text key={i} className={i === ultimo ? "eje-x fuerte" : "eje-x"} x={x(i)} y={ALTO - 9} textAnchor={i === 0 ? "start" : i === ultimo ? "end" : "middle"}>
              {puntos[i]!.etiqueta}
            </text>
          ))}
          <line className="base" x1={IZQ} x2={IZQ + plotW} y1={base + 0.5} y2={base + 0.5} />
        </svg>
      )}
      {p && activa !== null && (
        <Globo x={x(activa)} y={y(p.valor) - 14} ancho={ancho}>
          <b>
            {cifra(p.valor)} {unidad}
          </b>
          <span>{p.etiqueta}</span>
        </Globo>
      )}
    </div>
  );
}

// ── Barras horizontales: cuánto tarda cada servicio en responder ──────────────

export interface Fila {
  clave: string;
  nombre: string;
  valor: number | null; // null = no respondió
}

export function BarrasHorizontales({ filas, unidad, sinValor }: { filas: Fila[]; unidad: string; sinValor: string }) {
  const { tope } = escala(Math.max(0, ...filas.map((f) => f.valor ?? 0)));
  return (
    <ul className="barras-h">
      {filas.map((f) => (
        <li key={f.clave}>
          <span className="barras-h-nombre">{f.nombre}</span>
          <span className="barras-h-pista" aria-hidden="true">
            {f.valor !== null && <span className="barras-h-barra" style={{ width: `${Math.max(1, (f.valor / tope) * 100)}%` }} />}
          </span>
          <span className={f.valor === null ? "barras-h-valor sin" : "barras-h-valor"}>{f.valor === null ? sinValor : `${cifra(f.valor)} ${unidad}`}</span>
        </li>
      ))}
    </ul>
  );
}
