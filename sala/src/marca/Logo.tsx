// Logo «La nota es el pulso» (Brand/logo/2026-10-22-nota-pulso). El trazo toma el color del texto
// para servir en claro y en oscuro; la cabeza de la nota es siempre coral #FF6B3D.

const TRAZO =
  "M28 31 Q28 22 21 18 Q13 14 12 8 V80 Q12 92 24 92 Q36 92 36 80 V58 Q36 42 49 42 Q62 42 62 58 V90 V58 Q62 42 75 42 Q88 42 88 58 V90";

export function Logo({ alto = 20, conNombre = true }: { alto?: number; conNombre?: boolean }) {
  const ancho = conNombre ? 330 : 112;
  return (
    <svg
      viewBox={`-12 0 ${ancho} 100`}
      height={alto}
      width={(alto * ancho) / 100}
      role="img"
      aria-label="Life Music"
      className="logo"
    >
      <path d={TRAZO} fill="none" stroke="currentColor" strokeWidth={9} strokeLinecap="round" strokeLinejoin="round" />
      <ellipse cx={2.5} cy={85} rx={11.5} ry={8.5} transform="rotate(-22 2.5 85)" fill="var(--cabeza)" />
      {conNombre && (
        <text x={112} y={80} fontFamily="Geist, sans-serif" fontWeight={650} fontSize={54} letterSpacing={-1.5} fill="currentColor">
          Life Music
        </text>
      )}
    </svg>
  );
}
