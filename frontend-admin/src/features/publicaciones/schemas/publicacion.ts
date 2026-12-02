import { z } from "zod";
const texto = z
  .string()
  .refine(
    (v) => !/<\s*[/!?a-zA-Z]/.test(v),
    "Utiliza texto plano, sin etiquetas HTML",
  );
export const publicacionSchema = z.object({
  muestreoId: z.number().positive("Selecciona un muestreo aprobado"),
  titulo: texto.pipe(
    z.string().trim().min(1, "El título es obligatorio").max(200),
  ),
  articulo: texto.pipe(z.string().max(12000)),
});
export type PublicacionValues = z.infer<typeof publicacionSchema>;
