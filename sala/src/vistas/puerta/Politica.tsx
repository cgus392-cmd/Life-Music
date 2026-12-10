import { useState, type ReactNode } from "react";
import { api, type Estado, type Yo } from "../../datos/api";
import { fechaLarga } from "../../datos/fechas";
import { mensajeDe } from "../../datos/mensajes";
import { Logo } from "../../marca/Logo";
import { useTituloPagina } from "../Fuera";
import { FranjaSaludo, MarcaSaludo, Partida, Pasos, TituloPuerta } from "./Partida";

// La política de datos y los términos de la Sala (Ley 1581 de 2012). VERSIÓN 2 (04-12-2026), aprobada por CG con
// la Sala nueva. El número de versión lo da el servidor (config politica_version); este texto y ese número cambian
// juntos el día que la Sala nueva reemplaza a la vieja. Cambiar este texto es sacar otra versión, no un ajuste de
// diseño. La versión 1 (la de la cabina) queda en la historia de git: web/equipo/equipo.js. Se lee sin sesión en
// /equipo/politica.

const Falta = ({ children }: { children: ReactNode }) => <span className="falta">{children}</span>;

// Lo que cambió en cada versión, para quien ya había aceptado una anterior (Decreto 1377 de 2013, art. 5).
const CAMBIOS: Record<number, string[]> = {
  2: [
  "La cabina ahora se llama Sala de control, y donde decía «Camilo» dice «CG».",
  "Se nombran datos que la Sala ya guardaba: los aparatos con que entras, tus aceptaciones y lo que escribes.",
  "Se suman los datos para el pago de apoyo, para quien los envía: cifrados y con borrado automático.",
  "Se dice quién puede ver tus datos y qué pasa cuando la política cambia.",
  ],
  3: [
  "Se nombra un dato que la Sala ya guardaba: las plataformas del equipo a las que tienes acceso y el motivo cuando pides una.",
  "Si eliges el tema o las animaciones en el menú de tu cuenta, esa preferencia se guarda en tu navegador. No dice nada de ti.",
  ],
};

export function TextoPolitica({ estado }: { estado: Estado | null }) {
  const r = estado?.responsable ?? { nombre: null, ciudad: null, correo: null };
  const correo = r.correo ?? <Falta>correo de contacto</Falta>;
  const meses = estado?.retencionMeses;
  const desde = estado?.politicaDesde;
  // El texto de la v3 (09-12) sale solo cuando CG la enciende: así el texto que se lee y el número de versión cambian
  // juntos, y quien aceptó la v2 la sigue viendo tal cual la aceptó.
  const v3 = (estado?.politicaVersion ?? 2) >= 3;
  return (
    <article className="documento" aria-labelledby="titulo-politica">
      <header className="documento-cab">
        <div>
          <p className="t3">Life Music · CG LABS · equipo</p>
          <h1 id="titulo-politica">Política de datos y términos de la Sala de control</h1>
        </div>
        <p className="documento-version">
          Versión {estado?.politicaVersion ?? 2}
          <br />
          vigente desde el {desde ? `${fechaLarga(desde)} de ${desde.slice(0, 4)}` : "día del cambio de Sala"}
        </p>
      </header>
      <p className="ley">Ley 1581 de 2012 · Decreto 1377 de 2013 (Decreto 1074 de 2015) · Ley 527 de 1999 · Ley 1273 de 2009</p>

      <h2>1. Quién responde por tus datos</h2>
      <p>
        CG LABS, a cargo de {r.nombre ?? <Falta>el responsable</Falta>} («CG»), en {r.ciudad ?? <Falta>su ciudad</Falta>}, Colombia.
        Para cualquier asunto de datos: {correo}.
      </p>

      <h2>2. Qué datos se guardan</h2>
      <ul>
        <li>Tu nombre y, si lo das, tu documento de identidad.</li>
        <li>El cargo, la vigencia y el horario de tu pase.</li>
        <li>Cada vez que aceptas esta política: la versión, la fecha y la hora, y el aparato.</li>
        <li>Si firmas un acta: tu firma, la fecha y la hora, y el tipo de aparato desde el que firmaste.</li>
        <li>
          Los aparatos donde abres la Sala: el navegador y el sistema (por ejemplo, «Chrome en Android»), cuándo entraste y
          cuándo la usaste por última vez.
        </li>
        <li>Tu actividad en la Sala: qué cambiaste y cuándo, y lo que escribes en ella (ideas, notas, incidencias, sugerencias y solicitudes).</li>
        {v3 && <li>Las plataformas del equipo a las que tienes acceso (por ejemplo, GitHub) y, si pides una, el motivo que escribes.</li>}
        <li>Si eres supervisor de ejecución: el teléfono con que pruebas (marca, modelo y versión de Android) y lo que marcas en tu hoja de pruebas.</li>
        <li>
          Si recibes un pago de apoyo y envías tus datos para el pago: el tipo y el número de tu documento, la llave o la cuenta,
          el banco, a nombre de quién está y, si aplica, el certificado bancario. También los pagos que CG registre: el monto,
          el concepto y las fechas.
        </li>
        <li>Una huella de tu conexión, solo para bloquear intentos de entrada fallidos. Se borra a las 24 horas.</li>
      </ul>

      <h2>3. Para qué</h2>
      <p>
        Para gestionar tu cargo temporal, darte y quitarte accesos, dejar constancia de lo que aceptaste o firmaste, mantener
        segura la Sala y, si aplica, hacer y registrar tus pagos de apoyo. La Sala no mueve dinero: solo guarda lo necesario
        para que CG haga el pago y tú veas en qué va. Nunca para publicidad. No se venden ni se comparten con nadie para otros
        fines.
      </p>

      <h2>4. Quién puede verlos</h2>
      <ul>
        <li>CG ve todo lo de esta lista, porque responde por ella.</li>
        <li>
          Las demás personas del equipo ven tu nombre, tu cargo y tu número de pase, y tu nombre junto a lo que publicas en las
          partes compartidas (ideas, notas e incidencias).
        </li>
        <li>Nadie más del equipo ve tu documento, tu firma, tus aparatos, tu teléfono de pruebas, tus datos de pago, tus pagos ni tus solicitudes.</li>
      </ul>

      <h2>5. Dónde se guardan</h2>
      <p>
        En los servicios de Cloudflare (Workers, D1 y KV), que actúan como encargado. Sus servidores pueden estar fuera de
        Colombia; todo viaja cifrado. Los datos para el pago y el certificado bancario se guardan, además, cifrados.
      </p>

      <h2>6. Cuánto tiempo</h2>
      <p>
        Mientras dure tu cargo y {meses === 12 || !meses ? "un año" : `${meses} meses`} después. Pasado ese plazo se borran, salvo
        que una ley obligue a conservarlos. Los datos para el pago y el certificado se borran solos antes: 30 días después de
        marcar el pago como enviado, o 60 días después de enviarlos si el pago no se hace.
      </p>

      <h2>7. Tus derechos</h2>
      <ul>
        <li>Conocer, actualizar y corregir tus datos.</li>
        <li>Pedir prueba de la autorización que diste.</li>
        <li>Saber para qué se usan.</li>
        <li>Revocar la autorización o pedir que se borren, cuando no haya un deber legal o contractual de guardarlos.</li>
        <li>Acceder a ellos gratis.</li>
        <li>Quejarte ante la Superintendencia de Industria y Comercio (SIC).</li>
      </ul>

      <h2>8. Cómo pedirlo</h2>
      <p>
        Desde «Tus datos» en la Sala o escribiendo a {correo}. Las consultas se responden en máximo 10 días hábiles y los
        reclamos en máximo 15.
      </p>

      <h2>9. Cookies</h2>
      <p>
        La Sala usa una sola cookie, la de la sesión, que hace falta para entrar.
        {v3 && " Si eliges el tema o las animaciones en el menú de tu cuenta, esa preferencia se guarda en tu navegador; no dice nada de ti."}
        {" "}No guarda nada más en tu navegador. No hay analítica, ni publicidad, ni rastreo. Las fuentes y las imágenes se
        sirven desde lifemusic.app.
      </p>

      <h2>10. Si esta política cambia</h2>
      <p>
        La Sala te lo avisa al entrar, te dice qué cambió y te pide aceptarla de nuevo antes de seguir. Cada versión que
        aceptas queda guardada con su fecha.
      </p>

      <h2>11. Términos de uso de la Sala</h2>
      <ul>
        <li>La Sala es solo para el trabajo de tu cargo.</li>
        <li>Tu pase y tu sesión son personales: no se prestan.</li>
        <li>Lo que ves aquí es confidencial, también después de terminar el cargo.</li>
        <li>CG puede cerrar cualquier acceso en cualquier momento.</li>
        <li>Entrar sin autorización es un delito (Ley 1273 de 2009, art. 269A).</li>
        <li>Rige la ley colombiana.</li>
      </ul>
    </article>
  );
}

// /equipo/politica: se lee sin entrar.
export function PaginaPolitica({ estado }: { estado: Estado | null }) {
  useTituloPagina("Política de datos");
  return (
    <div className="pagina-documento">
      <header className="pagina-documento-cab">
        <a href="/equipo/" className="volver">
          <Logo alto={20} />
        </a>
        <a href="/equipo/" className="btn peq">
          Volver a la Sala
        </a>
      </header>
      <TextoPolitica estado={estado} />
    </div>
  );
}

// «Tus datos, cuidados»: lo que la Sala guarda y lo que nunca hace, dicho con las palabras de esta misma política
// (puntos 2, 3 y 9). Si la política cambia, esto se revisa con ella. La propuesta de Diseño decía «nunca tus contactos
// ni tus fotos» y «nunca tus contraseñas»: la política no lo dice, así que no va.
const GUARDA = ["Tu nombre y tu cargo", "Los aparatos con que entras", "Lo que haces y escribes en la Sala"];
const NUNCA = ["Nada para publicidad", "No se venden ni se comparten", "Ni rastreo ni analítica"];

function GuardaNunca() {
  return (
    <div className="guarda-nunca">
      {(
        [
          ["Guarda", GUARDA],
          ["Nunca", NUNCA],
        ] as const
      ).map(([titulo, lista]) => (
        <div key={titulo}>
          <p className="guarda-nunca-titulo">{titulo}</p>
          <ul>
            {lista.map((t) => (
              <li key={t}>{t}</li>
            ))}
          </ul>
        </div>
      ))}
      <p className="t3 guarda-nunca-fuente">Así lo dice la política de datos, en los puntos 2, 3 y 9.</p>
    </div>
  );
}

// Sin contratación, para entrar basta aceptar la política: dos casillas, cada una aparte (Ley 1581).
// Si la persona ya había aceptado una versión anterior, la misma pantalla le dice qué cambió.
export function AceptarPolitica({ yo, entrar, salir }: { yo: Yo; entrar: () => void; salir: () => void }) {
  const { version, aceptada } = yo.politica;
  const actualiza = aceptada !== null && aceptada < version;
  const cambios = CAMBIOS[version] ?? [];
  const [autorizo, setAutorizo] = useState(false);
  const [mayor, setMayor] = useState(false);
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);

  const enviar = async () => {
    setEnviando(true);
    setError("");
    try {
      await api.post("/politica/aceptar", { autorizo, mayor });
      entrar();
    } catch (e) {
      setError(mensajeDe(e));
      setEnviando(false);
    }
  };

  const titulo = actualiza ? "Actualizamos la política de datos" : "Antes de entrar, tus datos";
  return (
    <Partida
      titulo={titulo}
      marca={
        <MarcaSaludo titular="Tus datos, cuidados." texto="Esto es lo que la Sala guarda de ti, y lo que nunca." chico>
          <GuardaNunca />
        </MarcaSaludo>
      }
      franja={<FranjaSaludo titular="Tus datos, cuidados." />}
    >
      {!actualiza && <Pasos actual={1} medio="Tus datos" />}
      <TituloPuerta>{titulo}</TituloPuerta>
      {actualiza ? (
        <>
          <p className="t2">
            Aceptaste la versión {aceptada}. La versión {version} trae estos cambios; léela completa y acéptala para seguir.
          </p>
          {cambios.length > 0 && (
            <ul className="lista-cambios">
              {cambios.map((c) => (
                <li key={c}>{c}</li>
              ))}
            </ul>
          )}
        </>
      ) : (
        <p className="t2">
          La Sala guarda tu nombre, los aparatos con que entras y lo que haces en ella, solo para tu trabajo en Life Music. Lee
          la política completa antes de aceptar.
        </p>
      )}
      <a className="enlace" href="/equipo/politica" target="_blank" rel="noopener">
        Leer la política de datos{actualiza ? ` (versión ${version})` : ""}
      </a>
      <div className="casillas">
        <label className="casilla">
          <input type="checkbox" checked={autorizo} onChange={(e) => setAutorizo(e.target.checked)} />
          <span>Autorizo que se traten mis datos según la versión {version} de la política de datos de la Sala (Ley 1581).</span>
        </label>
        <label className="casilla">
          <input type="checkbox" checked={mayor} onChange={(e) => setMayor(e.target.checked)} />
          <span>Soy mayor de edad.</span>
        </label>
      </div>
      {error && (
        <p className="error-form" role="alert">
          {error}
        </p>
      )}
      <div className="fila-botones">
        <button type="button" className="btn prim grande" disabled={!autorizo || !mayor || enviando} onClick={enviar}>
          {actualiza ? "Aceptar y seguir" : "Aceptar y entrar"}
        </button>
        <button type="button" className="btn grande" onClick={salir}>
          Salir por ahora
        </button>
      </div>
    </Partida>
  );
}
