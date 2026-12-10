import { useSyncExternalStore } from "react";

// La bienvenida de la primera vez (propuesta C, 09-12): sale una sola vez, al entrar a la Sala justo después de validar
// el pase. Como el pase sirve una sola vez, eso pasa una vez por persona. Vive en la memoria de la página, no en el
// navegador: la política (punto 9) dice que la Sala no guarda nada más en tu navegador que la sesión (y, desde la v3,
// la Apariencia). Si la persona recarga a mitad de la puerta, simplemente no la ve.

let recienLlegada = false;
const avisos = new Set<() => void>();
const avisar = () => avisos.forEach((f) => f());

export function marcarLlegada() {
  recienLlegada = true;
  avisar();
}

export function cerrarBienvenida() {
  recienLlegada = false;
  avisar();
}

export function useRecienLlegada(): boolean {
  return useSyncExternalStore(
    (f) => {
      avisos.add(f);
      return () => avisos.delete(f);
    },
    () => recienLlegada,
  );
}
