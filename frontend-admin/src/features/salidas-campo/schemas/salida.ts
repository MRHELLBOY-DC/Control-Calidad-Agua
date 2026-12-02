import { z } from "zod";
export const salidaSchema = z
  .object({
    descripcion: z
      .string()
      .trim()
      .min(1, "La descripción es obligatoria")
      .max(2000),
    fechaInicio: z.string().min(1, "Selecciona la fecha inicial"),
    fechaFin: z.string().min(1, "Selecciona la fecha final"),
    tecnicosIds: z.array(z.number()).min(1, "Selecciona al menos un técnico"),
    cuerposAguaIds: z
      .array(z.number())
      .min(1, "Selecciona al menos un cuerpo de agua"),
  })
  .refine((v) => v.fechaFin >= v.fechaInicio, {
    message: "La fecha final no puede ser anterior a la inicial",
    path: ["fechaFin"],
  });
export type SalidaValues = z.infer<typeof salidaSchema>;
