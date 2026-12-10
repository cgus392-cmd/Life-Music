// Íconos de trazo con las puntas redondas del logo (los mismos de la maqueta de Diseño).
// Son decorativos: el texto de al lado dice qué es. Por eso van con aria-hidden.

const TRAZOS = {
  resumen: <path d="M3 13h4l3-7 4 12 3-5h4" />,
  frentes: <path d="M4 6h16M4 12h10M4 18h13" />,
  ideas: <path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z" />,
  versiones: <path d="M12 3v12M7 10l5 5 5-5M5 21h14" />,
  aguinaldo: (
    <>
      <path d="M12 3l6 9h-3l4 6H5l4-6H6z" />
      <path d="M12 18v3" />
    </>
  ),
  resenas: <path d="M4 5h16v11H9l-5 4z" />,
  senal: (
    <>
      <rect x="8" y="3" width="8" height="18" rx="2" />
      <path d="M4.5 8.5a6 6 0 0 0 0 7M19.5 8.5a6 6 0 0 1 0 7" />
    </>
  ),
  fallas: (
    <>
      <path d="M12 4l9 16H3z" />
      <path d="M12 10v4M12 17v.5" />
    </>
  ),
  avisos: (
    <>
      <path d="M4 10v4h3l7 4V6l-7 4z" />
      <path d="M17.5 9a4 4 0 0 1 0 6M7 14l1.5 5h2.5l-1.2-4.3" />
    </>
  ),
  personas: (
    <>
      <circle cx="9" cy="8" r="3.5" />
      <path d="M3 20c.5-3.5 3-5.5 6-5.5s5.5 2 6 5.5M16 4.5a3.5 3.5 0 0 1 0 7M21 20c-.3-2.4-1.6-4.1-3.5-4.9" />
    </>
  ),
  pases: (
    <>
      <rect x="3" y="6" width="18" height="12" rx="2" />
      <path d="M8 10h5M8 14h8" />
    </>
  ),
  aprobar: <path d="M5 12.5l4.5 4.5L19 7" />,
  pagos: (
    <>
      <rect x="3" y="6" width="18" height="13" rx="2" />
      <path d="M3 10h18M7 15h4" />
    </>
  ),
  datos: <path d="M12 3l8 4v5c0 5-3.5 8-8 9-4.5-1-8-4-8-9V7z" />,
  monitoreo: <path d="M3 12h4l2-5 4 10 2-5h6" />,
  bitacora: (
    <>
      <path d="M6 3h9l4 4v14H6z" />
      <path d="M14 3v5h5M9 13h7M9 17h5" />
    </>
  ),
  buscar: (
    <>
      <circle cx="11" cy="11" r="6.5" />
      <path d="M16 16l4.5 4.5" />
    </>
  ),
  filtro: <path d="M4 6h16M7 12h10M10 18h4" />,
  mas: <path d="M5 12h14M12 5v14" />,
  flecha: <path d="M9 6l6 6-6 6" />,
  cerrar: <path d="M6 6l12 12M18 6L6 18" />,
  aparato: (
    <>
      <rect x="7" y="3" width="10" height="18" rx="2" />
      <path d="M11 17.5h2" />
    </>
  ),
  selector: <path d="M8 9l4-4 4 4M8 15l4 4 4-4" />,
  salir: <path d="M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4M10 8l-4 4 4 4M6 12h10" />,
  reloj: (
    <>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v5l3 2" />
    </>
  ),
  candado: (
    <>
      <rect x="5" y="11" width="14" height="10" rx="2" />
      <path d="M8 11V8a4 4 0 0 1 8 0v3" />
    </>
  ),
  conexiones: (
    <>
      <rect x="7" y="3" width="10" height="18" rx="2" />
      <path d="M11 18h2" />
    </>
  ),
  menu: <path d="M4 7h16M4 12h16M4 17h16" />,
  bandeja: (
    <>
      <path d="M3 13l3-8h12l3 8v6H3z" />
      <path d="M3 13h5l1.5 2.5h5L16 13h5" />
    </>
  ),
} as const;

export type IconoId = keyof typeof TRAZOS;

export function Icono({ id, tam = 16 }: { id: IconoId; tam?: number }) {
  return (
    <svg className="ico" viewBox="0 0 24 24" width={tam} height={tam} aria-hidden="true" focusable="false">
      {TRAZOS[id]}
    </svg>
  );
}
