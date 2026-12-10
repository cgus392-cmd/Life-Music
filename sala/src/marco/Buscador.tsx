import { Dialog } from "@base-ui/react/dialog";
import { useId, useMemo, useState, type KeyboardEvent } from "react";
import { Icono } from "../marca/Icono";
import { GRUPOS, href, navegar, type Seccion } from "../rutas";

// Ctrl K: buscar o ir a cualquier sección. El diálogo (foco atrapado, Escape, devolver el foco) lo pone Base UI;
// la lista sigue el patrón combobox + listbox de WAI-ARIA, con flechas, Enter y aria-activedescendant.

const sinTildes = (t: string) => t.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase();

export function Buscador({ abierto, cambiar, secciones }: { abierto: boolean; cambiar: (v: boolean) => void; secciones: Seccion[] }) {
  const [texto, setTexto] = useState("");
  const [marcada, setMarcada] = useState(0);
  const idLista = useId();
  // Cada vez que se abre, empieza vacía, venga del botón o de Ctrl K (que cambia «abierto» sin pasar por
  // onOpenChange). Antes, con Ctrl K, quedaba escrito lo de la vez anterior (bloque 8).
  const [estabaAbierto, setEstabaAbierto] = useState(abierto);
  if (abierto !== estabaAbierto) {
    setEstabaAbierto(abierto);
    if (abierto) {
      setTexto("");
      setMarcada(0);
    }
  }

  const resultados = useMemo<Seccion[]>(() => {
    const q = sinTildes(texto.trim());
    if (!q) return secciones;
    return secciones.filter((s) => sinTildes(`${s.titulo} ${GRUPOS[s.grupo]}`).includes(q));
  }, [texto, secciones]);

  const ir = (s: Seccion | undefined) => {
    if (!s) return;
    cambiar(false);
    navegar(href(s));
  };

  const alTeclear = (e: KeyboardEvent<HTMLInputElement>) => {
    if (e.key === "ArrowDown") {
      e.preventDefault();
      setMarcada((m) => Math.min(m + 1, resultados.length - 1));
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      setMarcada((m) => Math.max(m - 1, 0));
    } else if (e.key === "Enter") {
      e.preventDefault();
      ir(resultados[marcada]);
    }
  };

  return (
    <Dialog.Root
      open={abierto}
      onOpenChange={cambiar}
    >
      <Dialog.Portal>
        <Dialog.Backdrop className="velo" />
        <Dialog.Popup className="paleta" aria-describedby={undefined}>
          <Dialog.Title className="solo-lector">Buscar o ir a una sección</Dialog.Title>
          <div className="paleta-campo">
            <Icono id="buscar" />
            <input
              type="text"
              role="combobox"
              aria-expanded="true"
              aria-controls={idLista}
              aria-autocomplete="list"
              aria-activedescendant={resultados[marcada] ? `${idLista}-${resultados[marcada]!.id}` : undefined}
              aria-label="Buscar o ir a"
              placeholder="Buscar o ir a…"
              autoComplete="off"
              spellCheck={false}
              value={texto}
              onChange={(e) => {
                setTexto(e.target.value);
                setMarcada(0);
              }}
              onKeyDown={alTeclear}
            />
            <Dialog.Close className="kbd paleta-esc">Esc</Dialog.Close>
          </div>
          <ul id={idLista} role="listbox" aria-label="Secciones" className="paleta-lista">
            {resultados.map((s, i) => (
              <li
                key={s.id}
                id={`${idLista}-${s.id}`}
                role="option"
                aria-selected={i === marcada}
                onMouseMove={() => setMarcada(i)}
                onClick={() => ir(s)}
              >
                <Icono id={s.icono} />
                <span>{s.titulo}</span>
                {GRUPOS[s.grupo] && <span className="t3 paleta-grupo">{GRUPOS[s.grupo]}</span>}
              </li>
            ))}
            {resultados.length === 0 && (
              <li role="presentation" className="paleta-nada">
                Nada se llama «{texto.trim()}». Prueba con el nombre de una sección.
              </li>
            )}
          </ul>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
