import { useEffect, useRef, type AnchorHTMLAttributes, type MouseEvent, type ReactNode } from "react";
import type { Jornada, Persona, Rol } from "../datos/api";
import { cuandoAbre, fechaLarga } from "../datos/fechas";
import { Icono } from "../marca/Icono";
import { Logo } from "../marca/Logo";
import { GRUPOS, href, navegar, pestanasPara, seccionesPara, type GrupoId, type Seccion } from "../rutas";
import { MenuCuenta, type AccionesCuenta } from "./Cuenta";

// Un enlace normal (sirve con clic medio, Ctrl+clic y lector de pantalla) que navega sin recargar.
export function Enlace({ a, children, ...resto }: { a: string; children: ReactNode } & Omit<AnchorHTMLAttributes<HTMLAnchorElement>, "href">) {
  const alTocar = (e: MouseEvent<HTMLAnchorElement>) => {
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    e.preventDefault();
    navegar(a);
  };
  return (
    <a href={a} onClick={alTocar} {...resto}>
      {children}
    </a>
  );
}

function Lateral({
  rol,
  actual,
  pendientes,
  persona,
  abrirBuscador,
  cuenta,
}: {
  rol: Rol;
  actual: Seccion;
  pendientes: Record<string, number>;
  persona: Persona;
  abrirBuscador: () => void;
  cuenta: AccionesCuenta;
}) {
  const mias = seccionesPara(rol);
  const grupos = [...new Set(mias.map((s) => s.grupo))] as GrupoId[];
  return (
    <aside className="lateral">
      <div className="marca">
        <Logo alto={20} />
      </div>
      <button type="button" className="buscador" onClick={abrirBuscador} aria-keyshortcuts="Control+K">
        <Icono id="buscar" tam={14} />
        <span>Buscar o ir a…</span>
        <span className="kbd" aria-hidden="true">
          Ctrl K
        </span>
      </button>
      <nav aria-label="Secciones de la Sala">
        {grupos.map((g) => (
          <div key={g}>
            {GRUPOS[g] && (
              <div className="grupo" id={`grupo-${g}`}>
                {GRUPOS[g]}
              </div>
            )}
            <ul aria-labelledby={GRUPOS[g] ? `grupo-${g}` : undefined}>
              {mias
                .filter((s) => s.grupo === g)
                .map((s) => {
                  const n = pendientes[s.id] ?? 0;
                  return (
                    <li key={s.id}>
                      <Enlace a={href(s)} className="item" aria-current={s.id === actual.id ? "page" : undefined}>
                        <Icono id={s.icono} />
                        {s.titulo}
                        {n > 0 && (
                          <span className="cuenta-pend">
                            {n}
                            <span className="solo-lector"> pendientes</span>
                          </span>
                        )}
                      </Enlace>
                    </li>
                  );
                })}
            </ul>
          </div>
        ))}
      </nav>
      <MenuCuenta persona={persona} variante="lateral" {...cuenta} />
    </aside>
  );
}

function Superior({ rol, actual, acciones }: { rol: Rol; actual: Seccion; acciones?: ReactNode }) {
  const grupo = GRUPOS[actual.grupo];
  const inicio = seccionesPara(rol)[0]!;
  return (
    <header className="superior">
      <nav className="migas" aria-label="Estás en">
        <ol>
          <li>
            <Enlace a={href(inicio)}>{rol === "duenio" ? "Life Music" : "Mi trabajo"}</Enlace>
            <Icono id="flecha" tam={12} />
          </li>
          {grupo && grupo !== "Mi trabajo" && (
            <li>
              <span>{grupo}</span>
              <Icono id="flecha" tam={12} />
            </li>
          )}
          <li>
            <span aria-current="page">{actual.titulo}</span>
          </li>
        </ol>
      </nav>
      {acciones && <div className="acciones">{acciones}</div>}
    </header>
  );
}

function CabeceraMovil({ persona, abrirBuscador, cuenta }: { persona: Persona; abrirBuscador: () => void; cuenta: AccionesCuenta }) {
  return (
    <header className="cabecera-movil">
      <Logo alto={22} />
      <div className="acciones">
        <button type="button" className="boton-icono" onClick={abrirBuscador} aria-label="Buscar o ir a una sección">
          <Icono id="buscar" tam={20} />
        </button>
        <MenuCuenta persona={persona} variante="movil" {...cuenta} />
      </div>
    </header>
  );
}

function SubnavMovil({ rol, actual }: { rol: Rol; actual: Seccion }) {
  const pestana = pestanasPara(rol).find((p) => p.secciones.some((s) => s.id === actual.id));
  if (!pestana || pestana.secciones.length < 2) return null;
  return (
    <nav className="subnav-movil" aria-label={`Secciones de ${pestana.titulo}`}>
      {pestana.secciones.map((s) => (
        <Enlace key={s.id} a={href(s)} aria-current={s.id === actual.id ? "page" : undefined}>
          {s.titulo}
        </Enlace>
      ))}
    </nav>
  );
}

function BarraMovil({ rol, actual }: { rol: Rol; actual: Seccion }) {
  return (
    <nav className="barra-movil" aria-label="Secciones">
      {pestanasPara(rol).map((p) => (
        <Enlace key={p.id} a={href(p.secciones[0]!)} aria-current={p.secciones.some((s) => s.id === actual.id) ? "page" : undefined}>
          <Icono id={p.icono} />
          {p.titulo}
        </Enlace>
      ))}
    </nav>
  );
}

// Fuera de la jornada el servidor no deja mover nada; la Sala lo dice arriba, con palabras.
function textoJornada(j: Jornada, p: Persona): { fuerte: string; resto: string } {
  const sig = cuandoAbre(j.siguiente);
  const hasta = sig ? ` hasta ${sig}` : "";
  switch (j.motivo) {
    case "pausa":
      return { fuerte: "Tu cargo está en pausa.", resto: "Puedes mirar todo, pero no mover nada. Habla con CG." };
    case "antes-de-vigencia":
      return { fuerte: `Tu cargo empieza el ${p.desde ? fechaLarga(p.desde) : "día acordado"}.`, resto: "Mientras tanto, la Sala es de solo lectura." };
    case "vigencia-terminada":
    case "terminada":
      return { fuerte: `Tu cargo terminó${p.hasta ? ` el ${fechaLarga(p.hasta)}` : ""}.`, resto: "Puedes mirar y descargar tus datos." };
    case "festivo":
      return { fuerte: "Hoy es festivo.", resto: `La Sala queda en solo lectura${hasta}.` };
    case "dia-libre":
      return { fuerte: "Hoy es día libre.", resto: `La Sala queda en solo lectura${hasta}.` };
    default:
      return { fuerte: "Fuera de la jornada: solo lectura.", resto: sig ? `Podrás marcar de nuevo ${sig}.` : "Puedes mirar todo, pero no mover nada." };
  }
}

function FranjaJornada({ persona }: { persona: Persona }) {
  if (persona.rol === "duenio" || persona.jornada.abierta) return null;
  const t = textoJornada(persona.jornada, persona);
  return (
    <div className="franja-jornada" role="status">
      <Icono id="candado" />
      <p>
        <b>{t.fuerte}</b> {t.resto}
      </p>
    </div>
  );
}

// Al cambiar de sección, el foco va al título: así el lector de pantalla anuncia dónde quedó la persona.
export function useFocoAlTitulo(clave: string) {
  const titulo = useRef<HTMLHeadingElement>(null);
  const primera = useRef(true);
  useEffect(() => {
    if (primera.current) {
      primera.current = false;
      return;
    }
    titulo.current?.focus();
  }, [clave]);
  return titulo;
}

export function Marco({
  persona,
  actual,
  pendientes,
  acciones,
  abrirBuscador,
  cuenta,
  children,
}: {
  persona: Persona;
  actual: Seccion;
  pendientes: Record<string, number>;
  acciones?: ReactNode;
  abrirBuscador: () => void;
  cuenta: AccionesCuenta;
  children: ReactNode;
}) {
  const rol = persona.rol;
  useEffect(() => {
    document.title = `${actual.titulo} · Sala de control`;
  }, [actual]);
  return (
    <>
      <a className="saltar" href="#contenido">
        Saltar al contenido
      </a>
      <Lateral rol={rol} actual={actual} pendientes={pendientes} persona={persona} abrirBuscador={abrirBuscador} cuenta={cuenta} />
      <CabeceraMovil persona={persona} abrirBuscador={abrirBuscador} cuenta={cuenta} />
      <div className="principal">
        <Superior rol={rol} actual={actual} acciones={acciones} />
        <SubnavMovil rol={rol} actual={actual} />
        <main id="contenido" className="contenido" tabIndex={-1}>
          <FranjaJornada persona={persona} />
          {children}
        </main>
      </div>
      <BarraMovil rol={rol} actual={actual} />
    </>
  );
}
