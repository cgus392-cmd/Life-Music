import { useState } from "react";
import type { Persona } from "../../datos/api";
import { Logo } from "../../marca/Logo";

// La temporada de la persona en un calendario (propuesta C, aprobada por CG el 09-12). Sale en el acta, que es cuando
// se compromete, y en la bienvenida. Los días de su jornada van en blanco; el de hoy, con anillo coral.
// El calendario es un dibujo (aria-hidden): lo que dice está escrito en el título y en la línea de abajo.

const MESES = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"];
const SEMANA = ["lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"];
const LETRAS = ["L", "M", "M", "J", "V", "S", "D"];

const partes = (f: string) => f.split("-").map(Number) as [number, number, number];
/** 0 = lunes … 6 = domingo. */
const diaSemana = (f: string) => {
  const [a, m, d] = partes(f);
  return (new Date(Date.UTC(a, m - 1, d)).getUTCDay() + 6) % 7;
};
const fecha = (a: number, m: number, d: number) => `${a}-${String(m).padStart(2, "0")}-${String(d).padStart(2, "0")}`;
const diasDelMes = (a: number, m: number) => new Date(Date.UTC(a, m, 0)).getUTCDate();
const sumarDias = (f: string, n: number) => {
  const [a, m, d] = partes(f);
  return new Date(Date.UTC(a, m - 1, d + n)).toISOString().slice(0, 10);
};

/** «08:00» → «8:00 a. m.» */
function hora(h: string | null): string {
  if (!h) return "";
  const [hh = 0, mm = 0] = h.split(":").map(Number);
  const doce = hh % 12 === 0 ? 12 : hh % 12;
  return `${doce}:${String(mm).padStart(2, "0")} ${hh < 12 ? "a. m." : "p. m."}`;
}

export interface DatosTemporada {
  desde: string;
  hasta: string;
  /** 0 = lunes … 4 = viernes (el servidor guarda 1 = lunes … 5 = viernes). */
  laborales: number[];
  entrada: string | null;
  salida: string | null;
  hoy: string;
  total: number;
}

export function temporadaDe(p: Persona, hoy: string): DatosTemporada | null {
  if (!p.desde || !p.hasta) return null;
  const laborales = String(p.dias ?? "")
    .split(",")
    .map(Number)
    .filter((d) => d >= 1 && d <= 5)
    .map((d) => d - 1);
  const total = p.diaCargo?.total ?? Math.round((Date.parse(p.hasta) - Date.parse(p.desde)) / 86_400_000) + 1;
  return { desde: p.desde, hasta: p.hasta, laborales, entrada: p.entrada, salida: p.salida, hoy, total };
}

/** «Del 9 al 31 de diciembre» (o «Del 20 de diciembre al 15 de enero»). */
export function rangoTexto(t: DatosTemporada): string {
  const [a1, m1, d1] = partes(t.desde);
  const [a2, m2, d2] = partes(t.hasta);
  if (a1 === a2 && m1 === m2) return `Del ${d1} al ${d2} de ${MESES[m1 - 1]}`;
  const anio = a1 !== a2 ? ` de ${a1}` : "";
  return `Del ${d1} de ${MESES[m1 - 1]}${anio} al ${d2} de ${MESES[m2 - 1]}${a1 !== a2 ? ` de ${a2}` : ""}`;
}

function diasTexto(laborales: number[]): string {
  const l = [...laborales].sort();
  if (l.join() === "0,1,2,3,4") return "de lunes a viernes";
  const nombres = l.map((d) => SEMANA[d]!);
  return nombres.length > 1 ? `${nombres.slice(0, -1).join(", ")} y ${nombres.at(-1)}` : (nombres[0] ?? "");
}

/** La línea que dice con palabras lo que dibuja el calendario. */
export function resumenTemporada(t: DatosTemporada, dia: number | null): string {
  const horario = t.entrada && t.salida ? `, de ${hora(t.entrada)} a ${hora(t.salida)}` : "";
  const base = `${t.total} días · ${diasTexto(t.laborales)}${horario}`;
  const [, , dHoy] = partes(t.hoy);
  if (t.hoy < t.desde) {
    const [, mD, dD] = partes(t.desde);
    return `${base} · Empiezas el ${SEMANA[diaSemana(t.desde)]} ${dD} de ${MESES[mD - 1]}.`;
  }
  if (t.hoy > t.hasta || !dia) return `${base}.`;
  return `${base} · Hoy, ${SEMANA[diaSemana(t.hoy)]} ${dHoy}, ${dia === 1 ? "es tu primer día" : `es tu día ${dia}`}.`;
}

// Con prefijo: «fuera» ya es la clase de las pantallas de afuera (fuera.css).
type Clase = "cal-fuera" | "cal-libre" | "cal-trabajo";
function claseDe(t: DatosTemporada, f: string): Clase {
  if (f < t.desde || f > t.hasta) return "cal-fuera";
  return t.laborales.includes(diaSemana(f)) ? "cal-trabajo" : "cal-libre";
}

function Dia({ t, f, d, conLetra = false }: { t: DatosTemporada; f: string; d: number; conLetra?: boolean }) {
  const clase = claseDe(t, f);
  return (
    <span className={`cal-dia ${clase}${f === t.hoy ? " cal-hoy" : ""}`}>
      {conLetra && <small>{LETRAS[diaSemana(f)]}</small>}
      {d}
    </span>
  );
}

/** Un mes, de lunes a domingo. Si la temporada pasa de un mes a otro, se cambia de mes con las flechas. */
export function CalendarioTemporada({ t, chico = false }: { t: DatosTemporada; chico?: boolean }) {
  const meses: [number, number][] = [];
  {
    let [a, m] = partes(t.desde);
    const [a2, m2] = partes(t.hasta);
    while (a < a2 || (a === a2 && m <= m2)) {
      meses.push([a, m]);
      m += 1;
      if (m > 12) {
        m = 1;
        a += 1;
      }
    }
  }
  const delHoy = meses.findIndex(([a, m]) => t.hoy.startsWith(fecha(a, m, 1).slice(0, 8)));
  const [i, setI] = useState(delHoy >= 0 ? delHoy : t.hoy > t.hasta ? meses.length - 1 : 0);
  const [a, m] = meses[i] ?? meses[0]!;
  const hueco = diaSemana(fecha(a, m, 1));
  const n = diasDelMes(a, m);
  return (
    <div className={chico ? "calendario chico" : "calendario"}>
      {meses.length > 1 && (
        <div className="cal-mes">
          <button type="button" className="boton-icono" onClick={() => setI(i - 1)} disabled={i === 0} aria-label="Mes anterior">
            ‹
          </button>
          <span>
            {MESES[m - 1]} {a}
          </span>
          <button type="button" className="boton-icono" onClick={() => setI(i + 1)} disabled={i === meses.length - 1} aria-label="Mes siguiente">
            ›
          </button>
        </div>
      )}
      <div className="cal-rejilla" aria-hidden="true">
        {LETRAS.map((l, k) => (
          <span key={k} className="cal-letra">
            {l}
          </span>
        ))}
        {Array.from({ length: hueco }, (_, k) => (
          <span key={`h${k}`} />
        ))}
        {Array.from({ length: n }, (_, k) => (
          <Dia key={k} t={t} f={fecha(a, m, k + 1)} d={k + 1} />
        ))}
      </div>
    </div>
  );
}

/** La mitad gris del acta en el escritorio. */
export function MarcaTemporada({ t, cargo, dia }: { t: DatosTemporada; cargo: string; dia: number | null }) {
  return (
    <div className="marca-temporada">
      <div className="marca-sube">
        <p className="t3">{cargo} · tu temporada</p>
        <p className="marca-titular">{rangoTexto(t)}</p>
      </div>
      <div className="marca-sube">
        <CalendarioTemporada t={t} />
      </div>
      <p className="marca-sube t2">{resumenTemporada(t, dia)}</p>
    </div>
  );
}

/** La franja del teléfono en el acta: la semana de hoy (o la primera de la temporada). */
export function FranjaTemporada({ t }: { t: DatosTemporada }) {
  const ancla = t.hoy < t.desde || t.hoy > t.hasta ? t.desde : t.hoy;
  const lunes = sumarDias(ancla, -diaSemana(ancla));
  return (
    <div className="franja-temporada">
      <Logo alto={20} />
      <div className="franja-temporada-cab">
        <div>
          <p className="t3">Tu temporada</p>
          <p className="franja-titular">{rangoTexto(t)}</p>
        </div>
        <span className="t3 mono">{t.total} días</span>
      </div>
      <div className="cal-semana" aria-hidden="true">
        {Array.from({ length: 7 }, (_, k) => {
          const f = sumarDias(lunes, k);
          return <Dia key={f} t={t} f={f} d={partes(f)[2]} conLetra />;
        })}
      </div>
    </div>
  );
}
