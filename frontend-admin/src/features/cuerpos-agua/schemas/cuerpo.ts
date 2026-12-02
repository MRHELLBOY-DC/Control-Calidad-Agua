import { z } from "zod";
export const cuerpoSchema = z.object({
  nombre: z.string().trim().min(1, "El nombre es obligatorio").max(150),
  descripcion: z
    .string()
    .trim()
    .min(1, "La descripción es obligatoria")
    .max(2000),
  tipo: z.enum(["RIO", "ARROYO", "LAGO", "HUMEDAL"]),
  comunidadId: z.number().positive("Selecciona una comunidad"),
  latitud: z.number().min(-90).max(90),
  longitud: z.number().min(-180).max(180),
});
export type CuerpoValues = z.infer<typeof cuerpoSchema>;
