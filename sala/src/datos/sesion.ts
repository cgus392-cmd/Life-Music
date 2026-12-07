import { useCallback, useEffect, useState } from "react";
import { ErrorApi, api, type Estado, type Yo } from "./api";

// En qué punto está quien abre la Sala. El servidor decide todo; aquí solo se elige qué pantalla mostrar.
export type Sesion =
  | { fase: "cargando" }
  | { fase: "sin-red"; reintentar: () => void }
  | { fase: "cerrada"; estado: Estado }
  | { fase: "arranque"; estado: Estado } // todavía no hay dueño: la primera entrada de CG
  | { fase: "puerta"; estado: Estado } // sin sesión: pase, enlazar aparato
  | { fase: "requisito"; estado: Estado; yo: Yo; requisito: "acta" | "politica" }
  | { fase: "dentro"; estado: Estado; yo: Yo };

export function useSesion(): { sesion: Sesion; recargar: () => void } {
  const [sesion, setSesion] = useState<Sesion>({ fase: "cargando" });
  const [vuelta, setVuelta] = useState(0);
  const recargar = useCallback(() => setVuelta((v) => v + 1), []);

  useEffect(() => {
    let vigente = true;
    (async () => {
      let estado: Estado;
      try {
        estado = await api.get<Estado>("/estado");
      } catch {
        if (vigente) setSesion({ fase: "sin-red", reintentar: recargar });
        return;
      }
      if (!estado.hayDuenio) {
        if (vigente) setSesion({ fase: "arranque", estado });
        return;
      }
      try {
        const yo = await api.get<Yo>("/yo");
        if (!vigente) return;
        if (yo.requisito) setSesion({ fase: "requisito", estado, yo, requisito: yo.requisito });
        else setSesion({ fase: "dentro", estado, yo });
      } catch (e) {
        if (!vigente) return;
        if (e instanceof ErrorApi && e.estado === 401) setSesion({ fase: "puerta", estado });
        else if (e instanceof ErrorApi && e.codigo === "sala-cerrada") setSesion({ fase: "cerrada", estado });
        else setSesion({ fase: "sin-red", reintentar: recargar });
      }
    })();
    return () => {
      vigente = false;
    };
  }, [vuelta, recargar]);

  return { sesion, recargar };
}
