// Cliente de la API de la Sala (Worker lifemusic-equipo, /equipo/api). Misma forma que usa la Sala vieja:
// cookie de sesión __Host- (la pone el servidor), POST con JSON y la cabecera x-equipo (defensa contra CSRF).
// En local, Vite reenvía /equipo/api al `wrangler dev` del Worker (vite.config.ts).

const API = "/equipo/api";

export class ErrorApi extends Error {
  constructor(
    public readonly codigo: string,
    public readonly estado: number,
    public readonly datos: Record<string, unknown> = {},
  ) {
    super(codigo);
  }
}

async function pedir<T>(metodo: "GET" | "POST", ruta: string, cuerpo?: unknown): Promise<T> {
  let r: Response;
  try {
    r = await fetch(API + ruta, {
      method: metodo,
      credentials: "include",
      cache: "no-store",
      headers: metodo === "POST" ? { "content-type": "application/json", "x-equipo": "1" } : {},
      body: metodo === "POST" ? JSON.stringify(cuerpo ?? {}) : null,
    });
  } catch {
    throw new ErrorApi("red", 0);
  }
  const datos = (await r.json().catch(() => ({}))) as Record<string, unknown>;
  if (!r.ok) throw new ErrorApi(typeof datos.error === "string" ? datos.error : "red", r.status, datos);
  return datos as T;
}

// Un archivo tal cual (el certificado bancario del pago de apoyo): el servidor revisa el tipo y los primeros bytes.
async function subir<T>(ruta: string, archivo: File): Promise<T> {
  let r: Response;
  try {
    r = await fetch(API + ruta, {
      method: "POST",
      credentials: "include",
      cache: "no-store",
      headers: { "content-type": archivo.type || "application/octet-stream", "x-equipo": "1" },
      body: archivo,
    });
  } catch {
    throw new ErrorApi("red", 0);
  }
  const datos = (await r.json().catch(() => ({}))) as Record<string, unknown>;
  if (!r.ok) throw new ErrorApi(typeof datos.error === "string" ? datos.error : "red", r.status, datos);
  return datos as T;
}

// Una descarga que el servidor manda como adjunto (los datos de la persona en JSON). Se baja con la sesión y se
// guarda con su nombre; si el servidor dice que no, llega como ErrorApi y no como una página rota.
async function bajar(ruta: string, nombre: string): Promise<void> {
  let r: Response;
  try {
    r = await fetch(API + ruta, { credentials: "include", cache: "no-store" });
  } catch {
    throw new ErrorApi("red", 0);
  }
  if (!r.ok) {
    const datos = (await r.json().catch(() => ({}))) as Record<string, unknown>;
    throw new ErrorApi(typeof datos.error === "string" ? datos.error : "red", r.status, datos);
  }
  const url = URL.createObjectURL(await r.blob());
  const a = document.createElement("a");
  a.href = url;
  a.download = nombre;
  document.body.append(a);
  a.click();
  a.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 10_000);
}

export const api = {
  get: <T>(ruta: string) => pedir<T>("GET", ruta),
  post: <T>(ruta: string, cuerpo?: unknown) => pedir<T>("POST", ruta, cuerpo),
  subir,
  bajar,
};

// ── Lo que devuelve el servidor (equipo/src/index.js) ─────────────────────────

export type Rol = "duenio" | "supervisor" | "operaciones";

export interface Estado {
  ok: true;
  cerrada: boolean;
  hayDuenio: boolean;
  /** Con contratación, el paso del medio de la puerta es el acta; sin ella, la política. */
  contratacion?: boolean;
  politicaVersion: number;
  politicaDesde: string | null; // AAAA-MM-DD: desde cuándo rige la versión vigente
  retencionMeses: number;
  estreno: string | null;
  responsable: { nombre: string | null; ciudad: string | null; correo: string | null };
}

export type MotivoJornada =
  | "duenio"
  | "jornada"
  | "terminada"
  | "pausa"
  | "antes-de-vigencia"
  | "vigencia-terminada"
  | "festivo"
  | "dia-libre"
  | "fuera-de-horario";

export interface Jornada {
  abierta: boolean;
  motivo: MotivoJornada;
  siguiente?: number | null;
  hasta?: number;
}

export interface Persona {
  id: string;
  nombre: string;
  rol: Rol;
  cargo: string;
  estado: string;
  numero: number | null;
  desde: string | null;
  hasta: string | null;
  dias: string | null;
  entrada: string | null;
  salida: string | null;
  jornada: Jornada;
  diaCargo: { dia: number; total: number } | null;
}

export interface Aparato {
  id: string;
  aparato: string;
  creada_en: number;
  vista_en: number;
  esta: boolean;
}

export interface Yo {
  ok: true;
  yo: Persona;
  sesionId: string;
  acta: { firmada: boolean; contrafirmada?: boolean; folio?: string };
  requisito: "acta" | "politica" | null;
  politica: { version: number; aceptada: number | null }; // la vigente y la última que aceptó esta persona
  contratacion: boolean;
  hoja: boolean;
  aparatos: Aparato[];
  hoy: string;
  semana: string;
  /** Recorrido guiado (10-12): lo que ya vio. null para CG o si el servidor aún no lo guarda (falta la migración). */
  recorrido?: EstadoRecorrido | null;
}

export interface EstadoRecorrido {
  vistas: string[];
  /** Dónde iba si cerró a la mitad (solo hasta que retome una vez). */
  pausa: string | null;
  retomado: boolean;
}

// ── Bloque 2: el Resumen del dueño ────────────────────────────────────────────

export type TipoDecision = "solicitud" | "acta" | "pago" | "acceso" | "frente" | "idea" | "resenas" | "incidencia";

// Bloque 9 · lo que la Sala vieja mostraba en la cabina (GET /incidencias, /notas, /revision, /accesos).
export type Gravedad = "alta" | "media" | "baja";
export interface IncidenciaEquipo {
  id: string;
  titulo: string;
  detalle: string | null;
  gravedad: Gravedad;
  abierta: 0 | 1;
  creada_en: number; // ms
  cerrada_en: number | null;
  autor: string | null;
  telefono: string | null; // del resultado de la hoja, si la abrió desde un punto
  punto: number | null;
  toma: number | null;
}
export interface NotaEquipo {
  id: string;
  titulo: string;
  texto: string | null;
  fijada: 0 | 1;
  creada_en: number;
}
export interface RevisionSemana {
  semana: string; // AAAA-Www
  hechos: { item: number; hecho_en: number; quien: string | null }[];
}
// «Publicar» (decisión 2 de la ficha): los releases que una sesión dejó en borrador en GitHub. GET /borradores.
export interface Borrador {
  id: string;
  tag: string;
  nombre: string | null;
  prueba: boolean;
  creado: number | null; // ms
  notas: string;
  archivos: { nombre: string; peso: number }[];
}
export interface DatosBorradores {
  conectado: boolean; // false: falta el secreto GITHUB_PUBLICAR en el Worker
  borradores: Borrador[];
}
export interface AccesoMio {
  id: string;
  plataforma: string;
  permiso: string | null;
  estado: "pedido" | "concedido";
  motivo: string | null;
  creado_en: number;
}

export interface Decision {
  tipo: TipoDecision;
  id: string;
  titulo: string;
  detalle?: string | null;
  de: string;
  desde: number; // ms
  vence?: string; // AAAA-MM-DD: plazo legal (Ley 1581)
  seccion: string; // id de la sección de la Sala donde se resuelve
  accion: string;
}

export interface EtapaAguinaldo {
  id: "inscripcion" | "ronda1" | "semifinal" | "final" | string;
  desde: number;
  hasta: number;
}

export interface VersionGithub {
  tag: string;
  nombre?: string | null;
  fecha: string;
  prueba: boolean;
  descargas: number;
}

export interface PuntoSerie {
  fecha: string; // AAAA-MM-DD
  valor: number;
}

export type EstadoFrente = "en-marcha" | "espera-cg" | "en-pausa" | "lista";

export interface Frente {
  id: string;
  nombre: string;
  version: string | null;
  estado: EstadoFrente;
  avance: string | null;
  espera: string | null;
  progreso: number;
  actualizado_en: number;
}

export interface Resumen {
  ok: true;
  aguinaldo: { luces: number; meta: number; participantes: number; actual: string | null; etapas: EtapaAguinaldo[] } | null;
  descargas: { total: number; versiones: VersionGithub[]; vieja?: number } | null; // vieja: hora de la última lectura buena, si GitHub no respondió
  serie: { luces: PuntoSerie[]; descargas: PuntoSerie[] };
  frentes: Frente[];
  hora: number;
}

export interface Servicio {
  id: string;
  nombre: string;
  detalle: string;
  ok: boolean;
  ms: number | null;
}

export interface Monitoreo {
  ok: true;
  servicios: Servicio[];
  /** Bloque 6: las bases de datos por dentro y la última vez que el reloj de cada hora anotó la serie. */
  interno?: { bases: (Servicio & { falta?: boolean })[]; reloj: number | null };
  hora: number;
}

// ── Bloque 3: Producción ──────────────────────────────────────────────────────

export interface Avance {
  id: string;
  titulo: string;
  detalle: string | null;
  hecho_en: number;
}

export interface FrenteDetalle {
  ok: true;
  frente: Frente & { sesion: string | null };
  historial: Avance[];
}

export interface Idea {
  id: string;
  numero: number;
  titulo: string;
  para_que: string | null;
  version: string | null;
  fase: number; // 1 a 6 (FASES)
  capa: number | null; // 1 a 4 (CAPAS)
  enlace: string | null;
  descartada: number;
  creada_en: number;
  actualizada_en: number;
  autor: string | null;
  responsable: string | null;
}

export interface Ideas {
  ok: true;
  ideas: Idea[];
  fases: string[];
  capas: string[];
  versionObjetivo: string | null;
}

export interface Toma {
  id: string;
  numero: number;
  version: string | null;
  apk: string | null;
  enlace?: string | null;
  creadaEn: number;
  cerradaEn?: number | null;
  publicadaEn: number | null;
  trae?: { id: string; titulo: string; capa: number | null }[];
  total?: number;
  conFalla?: number;
  sinProbar?: number;
  lista?: boolean;
  supervisores?: { nombre: string; total: number; funciona: number; falla: number; faltan: number }[];
}

export interface Sala {
  ok: true;
  toma: Toma | null;
  ultimaPublicada: Toma | null;
  frentes: (Frente & { sesion: string | null })[];
}

// ── Bloque 4: Comunidad ───────────────────────────────────────────────────────

export interface Participante {
  id: string;
  apodo: string;
  nombre?: string; // solo CG
  correo?: string; // solo CG
  codigo?: string; // solo CG
  etapa?: string;
  descalificado?: number;
  motivo?: string | null;
  inscrito_en?: string; // «AAAA-MM-DD HH:MM:SS» en UTC
  padrino: number | boolean;
  puntos: number;
  activos: number;
  espera?: number;
}

export interface Invitacion {
  aparato: string; // los 12 primeros de la huella del teléfono
  codigo: string;
  apodo: string | null;
  confirmada_en: string;
  minutos: number | null;
  dias: string | null; // «regalo» si la regaló CG
  activa_en: string | null;
  anulada: number;
}

export interface Aguinaldo {
  ok: true;
  etapas: { id: string; desde: string; hasta: string; pasan?: number | null }[];
  actual: string | null;
  etapaDePuntos?: string;
  luces?: number; // las que puso CG a mano (solo suben)
  meta: number;
  lucesPublicas: number; // lo que ve la gente en la app
  participantes: Participante[];
  invitaciones?: Invitacion[];
  ensayo?: boolean;
}

export interface Resena {
  id: string;
  notas: number;
  nombre: string;
  correo: string | null;
  comentario: string | null;
  estado: "pendiente" | "aprobada" | "oculta";
  creada_en: string;
}

export interface Resenas {
  ok: true;
  lista: Resena[];
  cuenta: Partial<Record<Resena["estado"], number>>;
}

export interface Sugerencia {
  id: string;
  texto: string;
  creada_en: number;
  leida_en: number | null;
  nombre: string | null;
}

// ── Bloque 5: Equipo ──────────────────────────────────────────────────────────

export interface PersonaEquipo extends Persona {
  acta: { id: string; folio: string; firmada_en: number; contrafirmada_en: number | null } | null;
  aparatos: number;
  ultimaVez: number | null;
  invitacion: { id: string; vence_en: number; vista_en: number | null } | null;
}

export interface Produccion {
  ok: true;
  personas: PersonaEquipo[];
  vacantes: number;
  porAprobar: { id: string; titulo: string; fase: number; version: string | null; autor: string | null }[];
  accesosPedidos: { id: string; plataforma: string; permiso: string | null; motivo: string | null; persona: string }[];
  solicitudes: { id: string; tipo: string; detalle: string | null; creada_en: number; persona: string }[];
  fallosHoy: number;
  responsable: { nombre: string; ciudad: string; correo: string };
}

export interface PaseImpreso {
  ok: true;
  codigo: string;
  enlace: string;
  venceEn: number;
  numero: number;
  nombre: string;
}

export interface ActaCompleta {
  id: string;
  folio: string;
  doc: { titulo: string; folio: string; version: number; terminos: [string, string][]; clausulas: [string, string][] };
  nombre: string;
  documento: string | null;
  firma: string; // SVG que arma el servidor; se muestra dentro de <img>, donde no corre nada
  firmaTipo: string | null;
  firmadaEn: number;
  aparato: string | null;
  huella: string;
  contrafirma: string | null;
  contrafirmadaEn: number | null;
  huellaFinal: string | null;
}

export interface Pago {
  id: string;
  monto: number;
  moneda: "COP" | "USD";
  concepto: string | null;
  aNombre: string | null;
  programadoEn: number;
  estado: "aprobado" | "pagado" | "anulado";
  pagadoEn: number | null;
}

export interface DatosPago {
  estado: "revision" | "aprobado" | "corregir";
  motivo: string | null;
  mayor: boolean;
  metodo: "llave" | "cuenta";
  certificado: boolean;
  enviadoEn: number;
  borrarEn: number | null;
  tipoId?: string;
  numeroId?: string;
  llaveTipo?: string;
  llave?: string;
  tipoCuenta?: string;
  cuenta?: string;
  banco?: string;
  titular?: string;
}

export interface PersonaPagos {
  id: string;
  nombre: string;
  rol: Rol;
  estado: string;
  numero: number | null;
  datos: DatosPago | null;
  pagos: Pago[];
}

// ── 2.2.0 · Canal de avisos (equipo/src/avisos.js) ──
export type TipoAviso = "novedad" | "evento" | "concurso" | "actualizacion";
export type EstadoAviso = "programado" | "vigente" | "vencido" | "retirado";
export interface Aviso {
  id: string;
  titulo: string;
  texto: string;
  tipo: TipoAviso;
  enlace: string | null; // https://lifemusic.app/… o pantalla:<nombre>
  desde: number;
  hasta: number;
  para: string; // todos | concurso | desde:<versionCode>
  notificar: boolean;
  creado_en: number;
  retirado_en: number | null;
  estado: EstadoAviso;
}
export interface TextoApp {
  clave: string;
  texto: string;
  cambiado_en: number;
}
export interface DatosAvisos {
  avisos: Aviso[];
  textos: TextoApp[];
  pantallas: string[];
  vidaCache: number;
}

// ── 2.2.0 · Reporte de fallas (equipo/src/fallas.js, base lifemusic-uso) ──
export interface GrupoFalla {
  firma: string;
  error: string;
  donde: string | null;
  codigo: number;
  version: string;
  veces: number;
  primera: number;
  ultima: number;
  resuelta_en: string | null;
  resuelta_cuando: number | null;
  reabierta: boolean;
}
export interface DatosFallas {
  grupos: GrupoFalla[];
  hoy: number;
  cupoDia: number;
  dias: number;
}
export interface EjemploFalla {
  id: number;
  recibida: number;
  ocurrio: number | null;
  version: string;
  modelo: string | null;
  android: string | null;
  sdk: number | null;
  pantalla: string | null;
  memoria: number | null;
  automatico: boolean;
  pila: string;
}
export interface DetalleFalla {
  grupo: GrupoFalla;
  ejemplos: EjemploFalla[];
  telefonos: number;
  modelos: { modelo: string | null; android: string | null; n: number }[];
  tope: number;
}

// ── 2.2.0 · Registro en línea: «Personas en la app» (equipo/src/registro.js, base lifemusic-uso) ──
export type FiltroPersonasApp = "en-linea" | "hoy" | "semana" | "con-nombre";
export interface PersonaApp {
  id: string;
  nombre: string | null;
  etiqueta: string; // el nombre o «Anónimo · 4F2A»
  enLinea: boolean;
  creada: number;
  visto: number;
  version: string | null;
  codigo: number | null;
  modelo: string | null;
  android: string | null;
  pais: string | null;
  pantalla: string | null; // solo si está en línea
  sonando: boolean;
  minutosHoy: number;
  escuchaHoy: number;
  funcionesHoy: Record<string, number>;
}
export interface ResumenUso {
  hoy: number;
  semana: number;
  conNombre: number;
  minutosHoy: number;
  escuchaHoy: number;
  versiones: { version: string | null; n: number }[];
  paises: { pais: string; n: number }[];
  funcionesHoy: { clave: string; n: number }[];
  compartidoHoy: { clave: string; n: number }[];
  hechoEn: number;
}
export interface DatosPersonasApp {
  filtro: FiltroPersonasApp;
  enLinea: { n: number; sonando: number };
  resumen: ResumenUso | null;
  personas: PersonaApp[];
  tope: number;
}
export interface DiaDeUso {
  dia: string;
  minutosApp: number;
  minutosEscucha: number;
  funciones: Record<string, number>;
  compartido: Record<string, number>;
  version: string | null;
}
export interface FichaPersonaApp {
  persona: PersonaApp & { permisoVersion: number | null; permisoEn: number | null };
  dias: DiaDeUso[];
  fallas: number;
}

// ── Bloque 6: Datos y legal, y Sistema ────────────────────────────────────────

export interface SolicitudDatos {
  id: string;
  tipo: "corregir" | "borrar";
  detalle: string | null;
  creada_en: number;
  respondida_en: number | null;
  persona: string;
  numero: number | null;
  vence: string; // AAAA-MM-DD: 15 días hábiles (Ley 1581, reclamos)
}

export interface AceptacionPolitica {
  version: number;
  en: number;
  aparato: string | null;
}

export interface DatosLegal {
  ok: true;
  solicitudes: SolicitudDatos[];
  personas: { id: string; nombre: string; numero: number | null; estado: string; aceptaciones: AceptacionPolitica[] }[];
  politica: { version: number; desde: string | null; retencionMeses: number };
  responsable: { nombre: string; ciudad: string; correo: string };
  hoy: string;
}

export interface AccesoPlataforma {
  id: string;
  plataforma: string;
  permiso: string | null;
  estado: "pedido" | "concedido";
  motivo: string | null;
  creado_en: number;
  actualizado_en: number;
  persona_id: string;
  persona: string;
  persona_estado: string;
}

export interface SesionEquipo {
  id: string;
  aparato: string | null;
  creada_en: number;
  vista_en: number;
  persona_id: string;
  persona: string;
  numero: number | null;
}

export interface DatosConexiones {
  ok: true;
  sesiones: SesionEquipo[];
  accesos: AccesoPlataforma[];
  personas: { id: string; nombre: string; numero: number | null }[];
}

export interface LineaBitacora {
  id: number;
  accion: string;
  detalle: string | null;
  aparato: string | null;
  creada_en: number;
  persona_id: string | null;
  persona: string | null;
}

export interface PaginaBitacora {
  ok: true;
  filas: LineaBitacora[];
  siguiente: number | null;
  personas?: { id: string; nombre: string; numero: number | null; rol: Rol }[];
}

// ── Bloque 7: Mi trabajo (la persona del equipo) ──────────────────────────────

export type Marca = "funciona" | "falla" | "no-pude";
export type GrupoPrueba = "nuevo" | "volver" | "siempre";

export interface PuntoHoja {
  id: string;
  orden: number;
  grupo: GrupoPrueba;
  titulo: string;
  pasos: string | null;
  espera: string | null;
  requiere: string | null; // tv | descargada | carro | otro-telefono | banda
  idea: string | null;
  capa: number | null;
  mio: { estado: Marca; nota: string | null; marcadoEn: number } | null;
}

export interface TomaHoja {
  id: string;
  numero: number;
  version: string | null;
  apk: string | null;
  trae: string | null; // el texto de la toma; las ideas van aparte, en «trae» de la hoja
  enlace: string | null;
  creadaEn: number;
  cerradaEn: number | null;
  publicadaEn: number | null;
}

export interface Telefono {
  marca: string;
  modelo: string;
  android: string;
}

export interface Hoja {
  ok: true;
  toma: TomaHoja | null;
  ultimaPublicada: TomaHoja | null;
  resumen: { total: number; funciona: number; falla: number; noPude: number; faltan: number } | null;
  telefono: Telefono | null;
  trae: { id: string; titulo: string; capa: number | null }[];
  pruebas: PuntoHoja[];
  historial: {
    numero: number;
    version: string | null;
    apk: string | null;
    creada_en: number;
    cerrada_en: number | null;
    publicada_en: number | null;
    total: number;
    funciona: number;
    falla: number;
    no_pude: number;
  }[];
  incidencias: { titulo: string; abierta: number; creada_en: number; cerrada_en: number | null; punto: number | null; toma: number | null }[];
}

export interface MiPago {
  ok: true;
  datos: (Pick<DatosPago, "estado" | "motivo" | "mayor" | "metodo" | "certificado" | "enviadoEn" | "borrarEn"> & { finales: string }) | null;
  pagos: (Pago & { creadoEn: number })[];
}

export interface MiSolicitud {
  id: string;
  tipo: "corregir" | "borrar";
  detalle: string | null;
  creada_en: number;
  respondida_en: number | null;
  vence: string; // AAAA-MM-DD
}
