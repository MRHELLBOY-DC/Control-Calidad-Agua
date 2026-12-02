import type { Clasificacion } from "../types/public";
export const estados: Record<
  Clasificacion,
  { label: string; color: string; description: string }
> = {
  MUY_CLARA: {
    label: "Muy clara",
    color: "#38BDF8",
    description: "Menos de 1 NTU",
  },
  CLARA: {
    label: "Clara",
    color: "#0284C7",
    description: "Desde 1 hasta menos de 5 NTU",
  },
  LIGERAMENTE_TURBIA: {
    label: "Ligeramente turbia",
    color: "#CA8A04",
    description: "Desde 5 hasta menos de 10 NTU",
  },
  TURBIA: {
    label: "Turbia",
    color: "#EA580C",
    description: "Desde 10 hasta 50 NTU",
  },
  MUY_TURBIA: {
    label: "Muy turbia",
    color: "#92400E",
    description: "Mayor a 50 NTU",
  },
  SIN_MUESTREOS: {
    label: "Sin muestreos",
    color: "#64748B",
    description: "No hay análisis publicados vigentes",
  },
};
export const estadosOrden = Object.keys(estados) as Clasificacion[];
