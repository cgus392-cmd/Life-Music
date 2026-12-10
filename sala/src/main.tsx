import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { App } from "./App";
import { leerCodigoDelEnlace } from "./vistas/puerta/Pase";
import "./estilos/tokens.css";
import "./estilos/base.css";
import "./estilos/marco.css";
import "./estilos/paleta.css";
import "./estilos/menu.css";
import "./estilos/fuera.css";
import "./estilos/puerta.css";
import "./estilos/resumen.css";
import "./estilos/vistas.css";
import "./estilos/equipo.css";
import "./estilos/sistema.css";
import "./estilos/trabajo.css";
import "./estilos/movimiento.css";
import "./estilos/recorrido.css";
import "./estilos/accesible.css";

// Solo en desarrollo: ?tema=oscuro o ?tema=claro para revisar las capturas. En producción manda el aparato.
if (import.meta.env.DEV) {
  const tema = new URLSearchParams(window.location.search).get("tema");
  if (tema === "oscuro" || tema === "claro") document.documentElement.dataset.tema = tema;
}

// El código del enlace del pase (#pase=…) se lee una vez y se borra de la barra antes de pintar.
leerCodigoDelEnlace();

createRoot(document.getElementById("app")!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
