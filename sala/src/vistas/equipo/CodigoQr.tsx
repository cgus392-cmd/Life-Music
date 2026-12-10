import { useEffect, useState } from "react";

// El QR del enlace del pase, para que la persona lo escanee si está al lado de CG. La librería (qrcode-generator, de
// Kazuhiko Arase, licencia MIT; la misma que usaba la Sala vieja) se baja solo al pedir el QR, así no pesa en la
// carga de la Sala. Se dibuja como un SVG propio: sin innerHTML y dentro de la CSP de /equipo.

interface Modulos {
  n: number;
  camino: string;
}

const MARGEN = 2; // módulos blancos alrededor (lo mínimo que piden los lectores)

async function armar(texto: string): Promise<Modulos> {
  const { default: qrcode } = await import("qrcode-generator");
  const qr = qrcode(0, "M");
  qr.addData(texto);
  qr.make();
  const n = qr.getModuleCount();
  let camino = "";
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) if (qr.isDark(y, x)) camino += `M${x + MARGEN} ${y + MARGEN}h1v1h-1z`;
  return { n, camino };
}

export function CodigoQr({ texto, etiqueta }: { texto: string; etiqueta: string }) {
  const [qr, setQr] = useState<Modulos | null>(null);
  const [fallo, setFallo] = useState(false);
  useEffect(() => {
    let vivo = true;
    armar(texto)
      .then((m) => vivo && setQr(m))
      .catch(() => vivo && setFallo(true));
    return () => {
      vivo = false;
    };
  }, [texto]);
  if (fallo) return <p className="t3">No se pudo dibujar el QR. Manda el enlace.</p>;
  if (!qr) return <p className="t3">Dibujando el QR…</p>;
  const lado = qr.n + MARGEN * 2;
  return (
    <svg className="qr" viewBox={`0 0 ${lado} ${lado}`} role="img" aria-label={etiqueta} shapeRendering="crispEdges">
      <rect width={lado} height={lado} fill="#fff" />
      <path d={qr.camino} fill="#111" />
    </svg>
  );
}
