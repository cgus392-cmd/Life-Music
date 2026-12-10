import { useState, type RefObject } from "react";
import { api, type PersonaEquipo, type Produccion } from "../../datos/api";
import { haceCuanto } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { useDatos } from "../../datos/useDatos";
import { Enlace } from "../../marco/Marco";
import { BASE } from "../../rutas";
import { CabeceraVista, Estado } from "../comun";
import { Contrafirmar, VerActa } from "./piezas";

// Esperan tu luz verde (bloque 5): lo del equipo que solo CG destraba. Las actas que esperan su firma y los accesos
// que alguien pidió se resuelven aquí mismo; las ideas se deciden en Ideas, donde está su ficha completa.

export function LuzVerde({ titulo, alCambiar }: { titulo: RefObject<HTMLHeadingElement | null>; alCambiar: () => void }) {
  const lectura = useDatos<Produccion>("/produccion", 2 * 60_000);
  const datos = lectura.datos;
  // El aviso vive aquí y no en cada caja: al resolver lo último de una caja, la caja desaparece y el aviso seguiría.
  const [aviso, setAviso] = useState("");
  const volverAlTitulo = (id: string) =>
    window.requestAnimationFrame(() => (document.getElementById(id) ?? titulo.current)?.focus());
  const recargar = async () => {
    await lectura.recargar();
    alCambiar();
  };

  const actas = (datos?.personas ?? []).filter((p) => p.acta && !p.acta.contrafirmada_en && p.estado !== "terminada");
  // Lo que se resuelve aquí (lo mismo que cuenta la barra lateral). Las ideas cuentan en Ideas y aquí solo se recuerdan.
  const delEquipo = datos ? actas.length + datos.accesosPedidos.length : 0;

  return (
    <div className="vista">
      <CabeceraVista
        titulo="Esperan tu luz verde"
        refTitulo={titulo}
        sub={datos ? (delEquipo === 0 ? "Nada del equipo espera" : delEquipo === 1 ? "1 cosa del equipo espera" : `${delEquipo} cosas del equipo esperan`) : undefined}
      />
      {!datos ? (
        <Estado error={lectura.error} recargar={lectura.recargar} que="lo que espera tu luz verde" />
      ) : (
        <>
          <p className="t3 estado-accion" role="status">
            {aviso}
          </p>
          {delEquipo === 0 && (
            <section className="caja tarjeta">
              <p className="caja-vacia">
                Ninguna acta espera tu firma y nadie ha pedido accesos. Cuando algo del equipo necesite tu luz verde, llega aquí.
              </p>
            </section>
          )}
          {actas.length > 0 && <ActasPorFirmar actas={actas} nombreFirma={datos.responsable.nombre || "CG"} recargar={recargar} avisar={setAviso} volver={volverAlTitulo} />}
          {datos.accesosPedidos.length > 0 && <Accesos lista={datos.accesosPedidos} recargar={recargar} avisar={setAviso} volver={volverAlTitulo} />}
          {datos.porAprobar.length > 0 && <IdeasQueEsperan lista={datos.porAprobar} />}
        </>
      )}
    </div>
  );
}

interface Avisos {
  avisar: (texto: string) => void;
  volver: (id: string) => void;
}

function ActasPorFirmar({
  actas,
  nombreFirma,
  recargar,
  avisar,
  volver,
}: { actas: PersonaEquipo[]; nombreFirma: string; recargar: () => Promise<void> } & Avisos) {
  const [viendo, setViendo] = useState<string | null>(null);
  const [firmando, setFirmando] = useState<PersonaEquipo | null>(null);
  return (
    <section className="caja tarjeta" aria-labelledby="t-lv-actas">
      <div className="tarjeta-cab">
        <h2 id="t-lv-actas" tabIndex={-1}>
          Actas por firmar
        </h2>
      </div>
      <div className="sep" />
      <ul className="lista-decisiones">
        {actas.map((p) => (
          <li key={p.acta!.id}>
            <div className="decision-texto">
              <b>Contrafirmar el acta de {p.nombre}</b>
              <span className="t3">
                {p.cargo} · <span className="mono">{p.acta!.folio}</span> · firmó {haceCuanto(p.acta!.firmada_en)}
              </span>
            </div>
            <div className="fila-botones">
              <button type="button" className="btn peq" onClick={() => setViendo(p.acta!.id)}>
                Leer<span className="solo-lector"> el acta de {p.nombre}</span>
              </button>
              <button type="button" className="btn peq prim" onClick={() => setFirmando(p)}>
                Firmar<span className="solo-lector"> el acta de {p.nombre}</span>
              </button>
            </div>
          </li>
        ))}
      </ul>
      <VerActa id={viendo} abierto={viendo !== null} cambiar={(v) => !v && setViendo(null)} />
      <Contrafirmar
        acta={firmando?.acta ? { id: firmando.acta.id, folio: firmando.acta.folio, nombre: firmando.nombre } : null}
        abierto={firmando !== null}
        cambiar={(v) => !v && setFirmando(null)}
        nombreFirma={nombreFirma}
        alFirmar={async () => {
          const quien = firmando?.nombre ?? "";
          await recargar();
          avisar(`El acta de ${quien} quedó completa.`);
          volver("t-lv-actas");
        }}
      />
    </section>
  );
}

function Accesos({ lista, recargar, avisar, volver }: { lista: Produccion["accesosPedidos"]; recargar: () => Promise<void> } & Avisos) {
  const [ocupado, setOcupado] = useState<string | null>(null);
  const [error, setError] = useState("");
  const decidir = async (a: Produccion["accesosPedidos"][number], estado: "concedido" | "retirado") => {
    setOcupado(a.id);
    setError("");
    avisar("");
    try {
      await api.post(`/accesos/${a.id}/estado`, { estado });
      await recargar();
      avisar(estado === "concedido" ? `Listo: ${a.persona} ya tiene ${a.plataforma}.` : `No le diste ${a.plataforma} a ${a.persona}.`);
      volver("t-lv-accesos");
    } catch (e) {
      setError(mensajeDe(e));
    } finally {
      setOcupado(null);
    }
  };
  return (
    <section className="caja tarjeta" aria-labelledby="t-lv-accesos">
      <div className="tarjeta-cab">
        <h2 id="t-lv-accesos" tabIndex={-1}>
          Accesos pedidos
        </h2>
        <span className="t3 sub">Primero invítala en la plataforma; después márcalo aquí.</span>
      </div>
      <div className="sep" />
      <ul className="lista-decisiones">
        {lista.map((a) => (
          <li key={a.id}>
            <div className="decision-texto">
              <b>
                {a.persona} pide {a.plataforma}
              </b>
              <span className="t3">{[a.permiso, a.motivo].filter(Boolean).join(" · ") || "Sin detalle"}</span>
            </div>
            <div className="fila-botones">
              <button type="button" className="btn peq" disabled={ocupado !== null} onClick={() => decidir(a, "retirado")}>
                No<span className="solo-lector">, no darle {a.plataforma} a {a.persona}</span>
              </button>
              <button type="button" className="btn peq prim" disabled={ocupado !== null} onClick={() => decidir(a, "concedido")}>
                Ya la invité<span className="solo-lector"> a {a.plataforma}</span>
              </button>
            </div>
          </li>
        ))}
      </ul>
      {error && (
        <p className="error-form pie-lista" role="alert">
          {error}
        </p>
      )}
    </section>
  );
}

function IdeasQueEsperan({ lista }: { lista: Produccion["porAprobar"] }) {
  return (
    <section className="caja tarjeta" aria-labelledby="t-lv-ideas">
      <div className="tarjeta-cab">
        <h2 id="t-lv-ideas">Ideas para decidir</h2>
        <span className="t3 sub">Se deciden en Ideas, con su ficha completa.</span>
      </div>
      <div className="sep" />
      <ul className="lista-decisiones">
        {lista.map((i) => (
          <li key={i.id}>
            <div className="decision-texto">
              <b>{i.fase === 2 ? `Dar luz verde a «${i.titulo}»` : `Lanzar «${i.titulo}»`}</b>
              <span className="t3">
                {[i.autor, i.fase === 2 ? "planteamiento listo" : "probada, lista para lanzar", i.version && `para la ${i.version}`]
                  .filter(Boolean)
                  .join(" · ")}
              </span>
            </div>
            <Enlace a={`${BASE}ideas?f=${encodeURIComponent(i.id)}`} className="btn peq">
              Abrir<span className="solo-lector"> «{i.titulo}» en Ideas</span>
            </Enlace>
          </li>
        ))}
      </ul>
    </section>
  );
}
