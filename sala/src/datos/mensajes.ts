import { ErrorApi } from "./api";

// Qué decirle a la persona cuando el servidor dice que no. Cada mensaje dice qué pasó y qué hacer
// (ISO 9241-110, tolerancia a errores). Vienen de la Sala vieja; donde decía «cabina» ahora dice «Sala».

const MENSAJES: Record<string, string> = {
  "sala-cerrada": "La Sala está cerrada por ahora. CG avisa cuando vuelva a abrir.",
  "pase-invalido": "Ese pase no sirve: ya se usó, venció o fue anulado. Pídele uno nuevo a CG.",
  "codigo-invalido": "Ese código no sirve o ya venció. Genera otro desde el aparato donde ya entraste.",
  bloqueado: "Demasiados códigos equivocados desde esta conexión. Espera 15 minutos y vuelve a intentar.",
  "fuera-de-jornada": "Fuera de tu jornada la Sala es de solo lectura.",
  "acta-pendiente": "Primero tienes que aceptar las condiciones de tu cargo.",
  "sin-sesion": "Tu sesión se cerró. Vuelve a entrar con un pase.",
  permiso: "Tu cargo no permite hacer eso.",
  clave: "Esa no es la clave de arranque.",
  "ya-abierta": "La Sala ya tiene dueño.",
  "ya-firmada": "Esto ya quedó firmado. Recarga la página.",
  "sin-clave-de-arranque": "Falta poner la clave de arranque en el servidor (wrangler secret put ARRANQUE).",
  casillas: "Marca las casillas para poder seguir.",
  firma: "Falta tu firma.",
  nombre: "Escribe el nombre completo.",
  documento: "El documento solo puede tener números, letras, puntos y guiones.",
  correo: "Revisa el correo.",
  ciudad: "Escribe la ciudad.",
  campos: "Revisa los campos.",
  cuerpo: "La firma quedó muy pesada. Bórrala y fírmala de nuevo, más sencilla.",
  red: "No hay conexión con la Sala. Revisa tu internet.",
  titulo: "El título necesita al menos 4 letras.",
  capa: "Esa capa no existe.",
  "no-existe": "Eso ya no está. Recarga la página.",
  valor: "Escribe un número entero entre 0 y 100.000.",
  "solo-sube": "Las luces solo suben: escribe un número mayor que el de ahora.",
  motivo: "Escribe el motivo (al menos 3 letras). Solo lo ves tú.",
  cantidad: "Pon entre 1 y 1.000 luces o entre 1 y 10 amigos.",
  descalificado: "Esa persona está fuera del concurso. Primero devuélvela.",
  cerrado: "El concurso no está en ninguna etapa ahora mismo.",
  "ya-empezo": "El ensayo ya no se puede borrar: el concurso de verdad empezó.",
  "sin-comunidad": "La base de la comunidad no respondió. Intenta en un momento.",
  estado: "Ese estado no existe.",
  texto: "Escribe al menos 3 letras.",
  rol: "Elige el cargo: Supervisor u Operaciones.",
  vigencia: "Revisa las fechas: el final va después del inicio y el cargo dura máximo un año.",
  dias: "Elige al menos un día de lunes a viernes.",
  horario: "La hora de salida va después de la de entrada.",
  monto: "Escribe un monto mayor que cero.",
  moneda: "Elige la moneda: pesos o dólares.",
  fecha: "La fecha del pago va desde hoy y hasta dentro de un año.",
  concepto: "Revisa el concepto (máximo 120 letras).",
  "a-nombre": "Escribe a nombre de quién va el pago.",
};

export const mensajeDe = (e: unknown): string =>
  (e instanceof ErrorApi && MENSAJES[e.codigo]) || "Algo falló. Intenta de nuevo.";
