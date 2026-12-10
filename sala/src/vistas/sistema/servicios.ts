import type { Servicio } from "../../datos/api";

// Cómo se dice el estado de un servicio, igual en el Resumen y en Monitoreo. Siempre con palabras, nunca solo color.

export const LENTO_MS = 1000;

export function estadoServicio(s: Servicio & { falta?: boolean }): [texto: string, tono: string] {
  if (s.falta) return ["Sin conectar", "aviso"];
  if (!s.ok || s.ms === null) return ["No responde", "error"];
  if (s.ms >= LENTO_MS) return ["Lento", "aviso"];
  return ["Responde", "ok"];
}
