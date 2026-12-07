import { useCallback, useEffect, useRef, useState } from "react";
import { ErrorApi, api } from "./api";

export interface Lectura<T> {
  datos: T | null;
  error: string | null;
  actualizando: boolean;
  recargar: () => Promise<void>;
}

// Lee una ruta de la API y la vuelve a leer cada «cada» ms y al volver a la pestaña (si pasó más de un minuto).
// Al recargar se queda lo anterior en pantalla («actualizando»): sin parpadeos ni saltos.
export function useDatos<T>(ruta: string | null, cada = 5 * 60_000): Lectura<T> {
  const [datos, setDatos] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [actualizando, setActualizando] = useState(false);
  const ultima = useRef(0);
  const vuelta = useRef(0);

  const leer = useCallback(async () => {
    if (!ruta) return;
    const mia = ++vuelta.current;
    setActualizando(true);
    ultima.current = Date.now();
    try {
      const r = await api.get<T>(ruta);
      if (mia !== vuelta.current) return;
      setDatos(r);
      setError(null);
    } catch (e) {
      if (mia !== vuelta.current) return;
      setError(e instanceof ErrorApi ? e.codigo : "red");
    } finally {
      if (mia === vuelta.current) setActualizando(false);
    }
  }, [ruta]);

  useEffect(() => {
    if (!ruta) return;
    void leer();
    const reloj = window.setInterval(() => void leer(), cada);
    const alVolver = () => {
      if (document.visibilityState === "visible" && Date.now() - ultima.current > 60_000) void leer();
    };
    document.addEventListener("visibilitychange", alVolver);
    return () => {
      window.clearInterval(reloj);
      document.removeEventListener("visibilitychange", alVolver);
    };
  }, [ruta, cada, leer]);

  return { datos, error, actualizando, recargar: leer };
}
