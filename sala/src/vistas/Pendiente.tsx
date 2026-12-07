import type { RefObject } from "react";
import type { Seccion } from "../rutas";

// Mientras la Sala se muda por bloques (orden de CG, 04-12): lo que todavía no está en la Sala nueva se sigue
// haciendo en la anterior, que vive en /equipo/anterior/ con la misma sesión. Va con enlace normal (carga completa).
export const SALA_ANTERIOR = "/equipo/anterior/";

export function Pendiente({ seccion, titulo }: { seccion: Seccion; titulo: RefObject<HTMLHeadingElement | null> }) {
  return (
    <section className="pendiente" aria-labelledby="titulo-seccion">
      <h1 id="titulo-seccion" ref={titulo} tabIndex={-1}>
        {seccion.titulo}
      </h1>
      <p className="t2">Esta parte todavía se maneja en la Sala anterior mientras termina la mudanza. Entras con la misma sesión, sin volver a poner el pase.</p>
      <p>
        <a className="btn prim" href={SALA_ANTERIOR}>
          Abrir en la Sala anterior
        </a>
      </p>
    </section>
  );
}
