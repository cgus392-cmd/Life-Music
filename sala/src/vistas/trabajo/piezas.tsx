import type { GrupoPrueba, Marca, Rol } from "../../datos/api";

// Piezas de «Mi trabajo» (bloque 7): lo que ve la persona del equipo. Los estados van con palabras.

export const MARCA: Record<Marca, [texto: string, tono: string]> = {
  funciona: ["Funciona", "ok"],
  falla: ["Falla", "error"],
  "no-pude": ["No pude", ""],
};
export const POR_PROBAR: [texto: string, tono: string] = ["Por probar", "info"];

export const GRUPO: Record<GrupoPrueba, string> = {
  nuevo: "Lo nuevo de esta toma",
  siempre: "La ronda de siempre",
  volver: "Volver a probar",
};
export const ORDEN_GRUPOS: GrupoPrueba[] = ["nuevo", "siempre", "volver"];

// Lo que un punto necesita además del teléfono. Si no lo tiene, la persona marca «No pude».
export const REQUIERE: Record<string, string> = {
  tv: "Necesitas un TV con Chromecast o una pantalla para transmitir.",
  descargada: "Necesitas una canción descargada con letra por línea.",
  carro: "Necesitas el radio del carro.",
  "otro-telefono": "Necesitas otro Android que nunca haya tenido Life Music.",
  banda: "Necesitas a otra persona con Life Music para la Banda.",
};

export const nombreToma = (numero: number) => `prueba.${numero}`;

export const MARCAS_TELEFONO = ["Samsung", "Xiaomi", "Motorola", "Huawei", "Honor", "Oppo", "Realme", "Tecno", "Infinix", "Vivo", "Google", "OnePlus", "Nokia", "ZTE", "Alcatel", "Sony"];
export const VERSIONES_ANDROID = ["9", "10", "11", "12", "13", "14", "15", "16", "17"];

/**
 * «Lo que ves y lo que no» (maqueta A, 04-12): qué puede hacer la persona con cada cosa. Es el acceso mínimo de la
 * Ley 1581; quien lo hace cumplir es el servidor, no esta tabla.
 */
export function LoQueVes({ rol, pausa }: { rol: Rol; pausa: boolean }) {
  const filas: [que: string, como: string][] = [
    ["Tu hoja de pruebas", pausa ? "Leer (en pausa)" : "Marcar, a cualquier hora"],
    ["Tus incidencias", "Leer"],
    ["Tus sugerencias", "Escribir y leer"],
    ["Tu pago de apoyo", "Enviar tus datos y leer"],
    ["Tu historial y tus datos", "Leer, descargar y pedir cambios"],
  ];
  if (rol === "operaciones") {
    filas.push(["El Aguinaldo: apodos, luces y amigos", "Leer"], ["El monitoreo de los servicios", "Leer"]);
  }
  filas.push(["Los datos de otras personas y la bitácora del equipo", "Sin acceso"]);
  return (
    <section className="caja" aria-labelledby="t-lo-que-ves">
      <div className="tarjeta-cab">
        <h2 id="t-lo-que-ves">Lo que ves y lo que no</h2>
      </div>
      <div className="sep" />
      <dl className="lo-que-ves">
        {filas.map(([que, como]) => (
          <div key={que}>
            <dt>{que}</dt>
            <dd className={como === "Sin acceso" ? "t3" : "t2"}>{como}</dd>
          </div>
        ))}
      </dl>
      <p className="nota-tarjeta t3 tarjeta-cuerpo sin-arriba">Acceso mínimo por la Ley 1581. Lo hace cumplir el servidor.</p>
    </section>
  );
}
