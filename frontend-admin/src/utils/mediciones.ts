import type { Clasificacion } from "../types/api";
export function clasificar(ntu: number): Clasificacion | null {
  if (!Number.isFinite(ntu) || ntu < 0) return null;
  if (ntu < 1) return "MUY_CLARA";
  if (ntu < 5) return "CLARA";
  if (ntu < 10) return "LIGERAMENTE_TURBIA";
  if (ntu <= 50) return "TURBIA";
  return "MUY_TURBIA";
}
export function calcularCaudal(
  ancho: number,
  profundidad: number,
  velocidad: number,
) {
  if (
    ![ancho, profundidad, velocidad].every(Number.isFinite) ||
    ancho <= 0 ||
    profundidad <= 0 ||
    velocidad < 0
  )
    return null;
  return {
    areaTransversal: ancho * profundidad,
    caudal: ancho * profundidad * velocidad,
  };
}
export const editable = (estado: string) =>
  ["BORRADOR", "OBSERVADO"].includes(estado);
