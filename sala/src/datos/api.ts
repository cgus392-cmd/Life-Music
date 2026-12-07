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

export const api = {
  get: <T>(ruta: string) => pedir<T>("GET", ruta),
  post: <T>(ruta: string, cuerpo?: unknown) => pedir<T>("POST", ruta, cuerpo),
};

// ── Lo que devuelve el servidor (equipo/src/index.js) ─────────────────────────

export type Rol = "duenio" | "supervisor" | "operaciones";

export interface Estado {
  ok: true;
  cerrada: boolean;
  hayDuenio: boolean;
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
}

// ── Bloque 2: el Resumen del dueño ────────────────────────────────────────────

export type TipoDecision = "solicitud" | "acta" | "pago" | "acceso" | "frente" | "idea" | "resenas";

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
