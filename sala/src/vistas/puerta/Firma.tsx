import { forwardRef, useEffect, useImperativeHandle, useRef } from "react";

// El lienzo de la firma. Los trazos se guardan como puntos y se repintan al cambiar de tamaño.
// Quien no puede dibujar (teclado, lector de pantalla) firma escribiendo su nombre: es la misma firma
// electrónica (Ley 527 de 1999) y el servidor arma el SVG en los dos casos.

export type DatosFirma =
  | { tipo: "escrita" }
  | { tipo: "dibujada"; ancho: number; alto: number; trazos: number[][] };

export interface ControlFirma {
  borrar: () => void;
  escribir: (nombre: string) => void;
  datos: () => DatosFirma | null;
}

const TINTA = "#2441B5"; // tinta azul, como una firma en papel

export const Firma = forwardRef<ControlFirma, { alCambiar: (estado: { vacia: boolean; escrita: boolean; trazos: number }) => void; etiqueta: string }>(
  function Firma({ alCambiar, etiqueta }, ref) {
    const lienzo = useRef<HTMLCanvasElement>(null);
    const caminos = useRef<number[][][]>([]);
    const actual = useRef<number[][] | null>(null);
    const escrita = useRef("");
    const avisar = useRef(alCambiar);
    avisar.current = alCambiar;

    const pintar = () => {
      const c = lienzo.current;
      const g = c?.getContext("2d");
      if (!c || !g) return;
      const d = window.devicePixelRatio || 1;
      g.setTransform(1, 0, 0, 1, 0, 0);
      g.clearRect(0, 0, c.width, c.height);
      g.setTransform(d, 0, 0, d, 0, 0);
      g.lineCap = "round";
      g.lineJoin = "round";
      g.lineWidth = 2.4;
      g.strokeStyle = TINTA;
      g.fillStyle = TINTA;
      if (escrita.current) {
        g.font = "italic 600 36px Georgia, 'Times New Roman', serif";
        g.fillText(escrita.current, 34, c.getBoundingClientRect().height - 46);
      }
      for (const cam of caminos.current) {
        const [x0, y0] = cam[0]!;
        g.beginPath();
        g.moveTo(x0!, y0!);
        for (const [x, y] of cam.slice(1)) g.lineTo(x!, y!);
        if (cam.length === 1) g.lineTo(x0! + 0.1, y0!);
        g.stroke();
      }
    };
    const contar = () =>
      avisar.current({ vacia: !escrita.current && caminos.current.length === 0, escrita: !!escrita.current, trazos: caminos.current.length });

    useEffect(() => {
      const c = lienzo.current!;
      const ajustar = () => {
        const r = c.getBoundingClientRect();
        const d = window.devicePixelRatio || 1;
        if (!r.width) return;
        c.width = Math.round(r.width * d);
        c.height = Math.round(r.height * d);
        pintar();
      };
      const punto = (e: PointerEvent) => {
        const r = c.getBoundingClientRect();
        return [e.clientX - r.left, e.clientY - r.top];
      };
      const bajar = (e: PointerEvent) => {
        c.setPointerCapture(e.pointerId);
        escrita.current = "";
        actual.current = [punto(e)];
        caminos.current.push(actual.current);
        pintar();
      };
      const mover = (e: PointerEvent) => {
        if (!actual.current) return;
        actual.current.push(punto(e));
        pintar();
      };
      const soltar = () => {
        if (!actual.current) return;
        actual.current = null;
        contar();
      };
      c.addEventListener("pointerdown", bajar);
      c.addEventListener("pointermove", mover);
      c.addEventListener("pointerup", soltar);
      c.addEventListener("pointercancel", soltar);
      const obs = new ResizeObserver(ajustar);
      obs.observe(c);
      ajustar();
      return () => {
        obs.disconnect();
        c.removeEventListener("pointerdown", bajar);
        c.removeEventListener("pointermove", mover);
        c.removeEventListener("pointerup", soltar);
        c.removeEventListener("pointercancel", soltar);
      };
      // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    useImperativeHandle(ref, () => ({
      borrar() {
        caminos.current = [];
        escrita.current = "";
        pintar();
        contar();
      },
      escribir(nombre: string) {
        caminos.current = [];
        escrita.current = nombre;
        pintar();
        contar();
      },
      datos() {
        if (escrita.current) return { tipo: "escrita" };
        if (!caminos.current.length) return null;
        const r = lienzo.current!.getBoundingClientRect();
        return {
          tipo: "dibujada",
          ancho: Math.round(r.width),
          alto: Math.round(r.height),
          trazos: caminos.current.map((cam) => cam.flatMap(([x, y]) => [Math.round(x! * 10) / 10, Math.round(y! * 10) / 10])),
        };
      },
    }));

    return (
      <div className="lienzo-firma">
        <span className="linea-base" aria-hidden="true" />
        <canvas ref={lienzo} role="img" aria-label={etiqueta} />
      </div>
    );
  },
);
