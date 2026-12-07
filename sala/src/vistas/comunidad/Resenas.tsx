import { Tabs } from "@base-ui/react/tabs";
import { useState, type RefObject } from "react";
import { api, type Resena, type Resenas as DatosResenas, type Sugerencia } from "../../datos/api";
import { cifra } from "../../datos/cifras";
import { haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { CabeceraVista, Chips, Estado, Etiqueta, msDeUtc } from "../comun";

// Reseñas y sugerencias (bloque 4). Las reseñas llegan de lifemusic.app/calificar y salen en público solo si CG las
// publica; el correo nunca se publica. Las sugerencias las deja el equipo desde su Sala y solo las lee CG.

type FiltroResena = "pendiente" | "aprobada" | "oculta" | "todas";
const plural = (n: number, uno: string, varios: string) => `${cifra(n)} ${n === 1 ? uno : varios}`;
const ESTADO: Record<Resena["estado"], [string, string]> = {
  pendiente: ["Por revisar", "aviso"],
  aprobada: ["Publicada", "ok"],
  oculta: ["Oculta", ""],
};

export function Resenas({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar: () => void }) {
  const resenas = useDatos<DatosResenas>("/resenas", 2 * 60_000);
  const sugerencias = useDatos<{ lista: Sugerencia[] }>("/sugerencias", 2 * 60_000);
  const pendientes = resenas.datos?.lista.filter((r) => r.estado === "pendiente").length ?? 0;
  const sinLeer = sugerencias.datos?.lista.filter((s) => !s.leida_en).length ?? 0;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Reseñas y sugerencias"
        refTitulo={titulo}
        sub={resenas.datos ? `${pendientes === 1 ? "1 reseña" : `${cifra(pendientes)} reseñas`} por revisar · ${sinLeer === 1 ? "1 sugerencia" : `${cifra(sinLeer)} sugerencias`} sin leer` : undefined}
      />
      <Tabs.Root defaultValue="resenas" className="caja tarjeta">
        <Tabs.List className="pestanas" aria-label="Qué leer">
          <Tabs.Tab value="resenas" className="pestana">
            Reseñas de la web{pendientes ? ` · ${pendientes}` : ""}
          </Tabs.Tab>
          <Tabs.Tab value="sugerencias" className="pestana">
            Sugerencias del equipo{sinLeer ? ` · ${sinLeer}` : ""}
          </Tabs.Tab>
        </Tabs.List>
        <Tabs.Panel value="resenas">
          {!resenas.datos ? (
            <Estado error={resenas.error} recargar={resenas.recargar} que="las reseñas" />
          ) : (
            <ListaResenas
              datos={resenas.datos}
              cambio={async () => {
                await resenas.recargar();
                alCambiar();
              }}
            />
          )}
        </Tabs.Panel>
        <Tabs.Panel value="sugerencias">
          {!sugerencias.datos ? (
            <Estado error={sugerencias.error} recargar={sugerencias.recargar} que="las sugerencias" />
          ) : (
            <ListaSugerencias lista={sugerencias.datos.lista} recargar={sugerencias.recargar} />
          )}
        </Tabs.Panel>
      </Tabs.Root>
    </div>
  );
}

function ListaResenas({ datos, cambio }: { datos: DatosResenas; cambio: () => Promise<void> }) {
  const hay = datos.lista.some((r) => r.estado === "pendiente");
  const [filtro, setFiltro] = useState<FiltroResena>(hay ? "pendiente" : "todas");
  const [ocupado, setOcupado] = useState<string | null>(null);
  const [aviso, setAviso] = useState("");
  const [error, setError] = useState("");
  const visibles = datos.lista.filter((r) => filtro === "todas" || r.estado === filtro);
  const c = datos.cuenta;

  const poner = async (r: Resena, estado: Resena["estado"]) => {
    setOcupado(r.id);
    setError("");
    setAviso("");
    try {
      await api.post(`/resenas/${r.id}/estado`, { estado });
      await cambio();
      // Si con el filtro puesto la reseña ya no se ve, el foco va al título (no se pierde en la página).
      const sigue = filtro === "todas" || filtro === estado;
      window.requestAnimationFrame(() => document.getElementById(sigue ? `resena-${r.id}` : "titulo-seccion")?.focus());
      setAviso(estado === "aprobada" ? `La reseña de ${r.nombre} quedó publicada.` : estado === "oculta" ? `La reseña de ${r.nombre} quedó oculta.` : "Volvió a por revisar.");
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(null);
    }
  };

  return (
    <div className="panel-tabla">
      <div className="filtros">
        <Chips<FiltroResena>
          nombre="Filtrar reseñas"
          valor={filtro}
          cambiar={setFiltro}
          opciones={[
            { valor: "pendiente", texto: "Por revisar", cuenta: datos.lista.filter((r) => r.estado === "pendiente").length },
            { valor: "aprobada", texto: "Publicadas" },
            { valor: "oculta", texto: "Ocultas" },
            { valor: "todas", texto: "Todas" },
          ]}
        />
      </div>
      <p className="t3 estado-accion" role="status">
        {aviso}
      </p>
      {error && (
        <p className="error-form" role="alert">
          {error}
        </p>
      )}
      {visibles.length === 0 ? (
        <p className="estado-vista t3">
          {datos.lista.length === 0
            ? "Cuando alguien califique Life Music en la web, llega aquí. Sale en público solo si tú la publicas."
            : filtro === "pendiente"
              ? "Nada por revisar."
              : "Ninguna reseña con ese filtro."}
        </p>
      ) : (
        <ul className="lista-tarjetas">
          {visibles.map((r) => {
            const [texto, tono] = ESTADO[r.estado];
            return (
              <li key={r.id} id={`resena-${r.id}`} tabIndex={-1}>
                <div className="lt-cab">
                  <b>{r.nombre}</b>
                  <Etiqueta>{r.notas} de 5</Etiqueta>
                  <Etiqueta tono={tono}>{texto}</Etiqueta>
                  <span className="t3 lt-cuando">{haceCuanto(msDeUtc(r.creada_en))}</span>
                </div>
                <p className={r.comentario ? "lt-texto" : "lt-texto t3"}>{r.comentario || "Sin comentario, solo las notas."}</p>
                {r.correo && <p className="t3 lt-nota">{r.correo} · solo lo ves tú, nunca se publica</p>}
                <div className="fila-botones">
                  {r.estado !== "aprobada" && (
                    <button type="button" className="btn peq prim" disabled={ocupado !== null} onClick={() => poner(r, "aprobada")}>
                      Publicar<span className="solo-lector"> la reseña de {r.nombre}</span>
                    </button>
                  )}
                  {r.estado !== "oculta" && (
                    <button type="button" className="btn peq" disabled={ocupado !== null} onClick={() => poner(r, "oculta")}>
                      Ocultar<span className="solo-lector"> la reseña de {r.nombre}</span>
                    </button>
                  )}
                </div>
              </li>
            );
          })}
        </ul>
      )}
      <p className="t3 nota-vista pie-lista">
        {plural(c.aprobada ?? 0, "publicada", "publicadas")} · {plural(c.oculta ?? 0, "oculta", "ocultas")} en total. Aquí se ven las que esperan y lo que revisaste en la última semana.
      </p>
    </div>
  );
}

function ListaSugerencias({ lista, recargar }: { lista: Sugerencia[]; recargar: () => Promise<void> }) {
  const [ocupado, setOcupado] = useState<string | null>(null);
  const [error, setError] = useState("");
  const leida = async (s: Sugerencia) => {
    setOcupado(s.id);
    setError("");
    try {
      await api.post(`/sugerencias/${s.id}/leida`);
      await recargar();
      window.requestAnimationFrame(() => document.getElementById(`sug-${s.id}`)?.focus());
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(null);
    }
  };
  if (lista.length === 0) return <p className="estado-vista t3">Cuando alguien del equipo deje una sugerencia desde su Sala, llega aquí.</p>;
  return (
    <div className="panel-tabla">
      {error && (
        <p className="error-form" role="alert">
          {error}
        </p>
      )}
      <ul className="lista-tarjetas">
        {lista.map((s) => (
          <li key={s.id} id={`sug-${s.id}`} tabIndex={-1} className={s.leida_en ? "leida" : undefined}>
            <div className="lt-cab">
              <b>{s.nombre ?? "Alguien del equipo"}</b>
              {s.leida_en ? <Etiqueta>Leída</Etiqueta> : <Etiqueta tono="info">Nueva</Etiqueta>}
              <span className="t3 lt-cuando">{haceCuanto(s.creada_en)}</span>
            </div>
            <p className="lt-texto">{s.texto}</p>
            {!s.leida_en && (
              <div className="fila-botones">
                <button type="button" className="btn peq" disabled={ocupado !== null} onClick={() => leida(s)}>
                  Marcar como leída<span className="solo-lector">: la sugerencia de {s.nombre ?? "alguien del equipo"}</span>
                </button>
              </div>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
