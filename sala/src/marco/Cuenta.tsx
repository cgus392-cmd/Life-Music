import { Dialog } from "@base-ui/react/dialog";
import { Menu } from "@base-ui/react/menu";
import { useEffect, useState } from "react";
import { api, type Aparato, type Persona } from "../datos/api";
import { cambiarApariencia, conAnimaciones, useApariencia, type Tema } from "../datos/apariencia";
import { haceCuanto } from "../datos/fechas";
import { mensajeDe } from "../datos/mensajes";
import { Icono } from "../marca/Icono";

// La cuenta: abajo en la barra lateral (escritorio) o la inicial arriba a la derecha (teléfono).
// Abre un menú corto: tus aparatos, la política de datos, la apariencia (tema y animaciones, 09-12) y salir.

const TEMAS: [Tema, string][] = [
  ["auto", "Como el aparato"],
  ["claro", "Claro"],
  ["oscuro", "Oscuro"],
];

export function cuentaDe(p: Persona): { inicial: string; nombre: string; rol: string } {
  if (p.rol === "duenio") return { inicial: "CG", nombre: "CG LABS", rol: "Dueño · Life Music" };
  return { inicial: (p.nombre.trim()[0] ?? "·").toUpperCase(), nombre: p.nombre, rol: p.cargo };
}

export interface AccionesCuenta {
  abrirAparatos: () => void;
  salir: () => void;
  /** El recorrido guiado otra vez (10-12). No lo tiene CG: el recorrido es para el equipo. */
  verRecorrido?: (() => void) | undefined;
}

export function MenuCuenta({ persona, variante, abrirAparatos, salir, verRecorrido }: { persona: Persona; variante: "lateral" | "movil" } & AccionesCuenta) {
  const cuenta = cuentaDe(persona);
  const lateral = variante === "lateral";
  return (
    <Menu.Root>
      {/* WCAG 2.5.3: el nombre accesible empieza con lo que se ve (el nombre y el cargo). En el teléfono solo se ve la
          inicial, así que el nombre es la frase completa. */}
      <Menu.Trigger
        className={lateral ? "cuenta-pie" : "boton-icono cuenta-movil"}
        data-recorrido="cuenta"
        aria-label={lateral ? undefined : `Tu cuenta: ${cuenta.nombre}, ${cuenta.rol}`}
      >
        <span className="inicial" aria-hidden="true">
          {cuenta.inicial}
        </span>
        {lateral && (
          <>
            <span className="cuenta-texto">
              <b>{cuenta.nombre}</b>
              <span>
                <span className="solo-lector">, </span>
                {cuenta.rol}
              </span>
              <span className="solo-lector">. Tu cuenta</span>
            </span>
            <Icono id="selector" tam={16} />
          </>
        )}
      </Menu.Trigger>
      <Menu.Portal>
        <Menu.Positioner side={lateral ? "top" : "bottom"} align={lateral ? "start" : "end"} sideOffset={6} className="menu-posicion">
          <Menu.Popup className={lateral ? "menu menu-cuenta" : "menu"}>
            {!lateral && (
              <div className="menu-cab" aria-hidden="true">
                <b>{cuenta.nombre}</b>
                <span>{cuenta.rol}</span>
              </div>
            )}
            <Menu.Item className="menu-item" onClick={abrirAparatos}>
              <Icono id="aparato" tam={16} />
              Tus aparatos
            </Menu.Item>
            <Menu.LinkItem className="menu-item" href="/equipo/politica" target="_blank" rel="noopener" closeOnClick>
              <Icono id="datos" tam={16} />
              Política de datos
            </Menu.LinkItem>
            {verRecorrido && (
              <Menu.Item className="menu-item" onClick={verRecorrido}>
                <Icono id="senal" tam={16} />
                Ver el recorrido otra vez
              </Menu.Item>
            )}
            <Menu.Separator className="menu-sep" />
            <AparienciaEnMenu />
            <Menu.Separator className="menu-sep" />
            <Menu.Item className="menu-item" onClick={salir}>
              <Icono id="salir" tam={16} />
              Salir de este aparato
            </Menu.Item>
          </Menu.Popup>
        </Menu.Positioner>
      </Menu.Portal>
    </Menu.Root>
  );
}

interface CodigoAparato {
  codigo: string;
  venceEn: number;
}

// Los aparatos con la Sala abierta y el código de 5 minutos para enlazar otro.
export function Aparatos({ abierto, cambiar, aparatos, recargar }: { abierto: boolean; cambiar: (v: boolean) => void; aparatos: Aparato[]; recargar: () => void }) {
  const [codigo, setCodigo] = useState<CodigoAparato | null>(null);
  const [ahora, setAhora] = useState(() => Date.now());
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState<string | null>(null);

  useEffect(() => {
    if (!codigo) return;
    const reloj = window.setInterval(() => setAhora(Date.now()), 1000);
    return () => window.clearInterval(reloj);
  }, [codigo]);

  const alCambiar = (v: boolean) => {
    cambiar(v);
    if (!v) {
      setCodigo(null);
      setError("");
    }
  };

  const pedirCodigo = async () => {
    setOcupado("codigo");
    setError("");
    try {
      const r = await api.post<CodigoAparato>("/aparato/codigo");
      setAhora(Date.now());
      setCodigo(r);
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(null);
    }
  };

  const cerrarSesion = async (id: string) => {
    setOcupado(id);
    setError("");
    try {
      await api.post(`/sesiones/${id}/cerrar`);
      recargar();
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(null);
    }
  };

  const queda = codigo ? Math.max(0, codigo.venceEn - ahora) : 0;
  const s = Math.ceil(queda / 1000);
  const vigente = codigo !== null && queda > 0;

  return (
    <Dialog.Root open={abierto} onOpenChange={alCambiar}>
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="dialogo">
          <div className="dialogo-cab">
            <Dialog.Title>Tus aparatos</Dialog.Title>
            <Dialog.Close className="boton-icono" aria-label="Cerrar">
              <Icono id="cerrar" tam={18} />
            </Dialog.Close>
          </div>
          <Dialog.Description className="t2">
            Donde tienes la Sala abierta. Si no reconoces alguno, cierra su sesión.
          </Dialog.Description>

          <ul className="lista-aparatos">
            {[...aparatos].sort((a, b) => Number(b.esta) - Number(a.esta)).map((a) => (
              <li key={a.id}>
                <span>
                  <b>{a.aparato || "Aparato"}</b>
                  <span className="t3">{a.esta ? "Este aparato" : `Visto ${haceCuanto(a.vista_en)}`}</span>
                </span>
                {!a.esta && (
                  <button type="button" className="btn peq" disabled={ocupado !== null} onClick={() => cerrarSesion(a.id)}>
                    Cerrar sesión<span className="solo-lector"> de {a.aparato || "ese aparato"}</span>
                  </button>
                )}
              </li>
            ))}
          </ul>

          <section className="enlazar" aria-labelledby="enlazar-titulo">
            <h3 id="enlazar-titulo">Enlazar otro aparato</h3>
            {vigente ? (
              <>
                <p className="t2">
                  En el otro aparato abre <b>lifemusic.app/equipo</b> y escribe este código donde dice «Código de entrada».
                </p>
                <p className="codigo-grande">
                  <span aria-hidden="true">{codigo.codigo}</span>
                  <span className="solo-lector">{[...codigo.codigo.replace("-", "")].join(" ")}</span>
                </p>
                <p className="t3" role="timer">
                  Sirve una vez. Vence en {Math.floor(s / 60)}:{String(s % 60).padStart(2, "0")}.
                </p>
              </>
            ) : (
              <>
                <p className="t2" role={codigo ? "status" : undefined}>
                  {codigo ? "El código venció. Pide otro." : "Te damos un código de 6 caracteres. Sirve una vez, durante 5 minutos."}
                </p>
                <button type="button" className="btn" disabled={ocupado !== null} onClick={pedirCodigo}>
                  {codigo ? "Pedir otro código" : "Pedir un código"}
                </button>
              </>
            )}
          </section>

          {error && (
            <p className="error-form" role="alert">
              {error}
            </p>
          )}
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}

/** Tema y animaciones. Los cambios se ven al momento y el menú no se cierra, para comparar. */
function AparienciaEnMenu() {
  const apariencia = useApariencia();
  return (
    <>
      <Menu.Group>
        <Menu.GroupLabel className="menu-grupo">Tema</Menu.GroupLabel>
        <Menu.RadioGroup value={apariencia.tema} onValueChange={(tema: Tema) => cambiarApariencia({ tema })}>
          {TEMAS.map(([valor, texto]) => (
            <Menu.RadioItem key={valor} value={valor} className="menu-item menu-opcion" closeOnClick={false}>
              <Menu.RadioItemIndicator className="menu-marca" keepMounted>
                <Icono id="aprobar" tam={16} />
              </Menu.RadioItemIndicator>
              {texto}
            </Menu.RadioItem>
          ))}
        </Menu.RadioGroup>
      </Menu.Group>
      <Menu.CheckboxItem
        className="menu-item menu-opcion"
        checked={conAnimaciones(apariencia)}
        onCheckedChange={(animaciones) => cambiarApariencia({ animaciones })}
        closeOnClick={false}
      >
        <Menu.CheckboxItemIndicator className="menu-marca" keepMounted>
          <Icono id="aprobar" tam={16} />
        </Menu.CheckboxItemIndicator>
        Animaciones
      </Menu.CheckboxItem>
    </>
  );
}
