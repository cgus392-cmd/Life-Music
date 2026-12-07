// Cifras como se leen en Colombia: 9.161 (con punto de miles también en cuatro cifras, como la maqueta).
const entero = new Intl.NumberFormat("es-CO", { maximumFractionDigits: 0, useGrouping: "always" });

export const cifra = (n: number): string => entero.format(n);

// Una escala que se lee de un vistazo: el tope redondo (1, 2, 2,5 o 5 por potencia de 10) y sus tres marcas.
export function escala(max: number): { tope: number; marcas: number[] } {
  if (!(max > 0)) return { tope: 1, marcas: [0, 0.5, 1] };
  const p = 10 ** Math.floor(Math.log10(max));
  const tope = [1, 2, 2.5, 5, 10].map((k) => k * p).find((t) => t >= max) ?? 10 * p;
  return { tope, marcas: [0, tope / 2, tope] };
}

// Plata en pesos (sin centavos) o en dólares (con centavos): «$ 150.000», «US$ 25,00».
const formatos = new Map<string, Intl.NumberFormat>();
export function dinero(n: number, moneda: "COP" | "USD"): string {
  let f = formatos.get(moneda);
  if (!f) {
    const dec = moneda === "COP" ? 0 : 2;
    f = new Intl.NumberFormat("es-CO", { style: "currency", currency: moneda, minimumFractionDigits: dec, maximumFractionDigits: dec });
    formatos.set(moneda, f);
  }
  return f.format(n);
}
