import { z } from "zod";
const medicion = z.union([
  z.literal(""),
  z.number().nonnegative("No puede ser negativo"),
]);
export const muestreoSchema = z
  .object({
    salidaCampoId: z.number().positive("Selecciona una salida"),
    cuerpoAguaId: z.number().positive("Selecciona un cuerpo de agua"),
    fechaMuestreo: z.string().min(1, "Selecciona fecha y hora"),
    observaciones: z.string().max(2000),
    ntu: medicion,
    ancho: medicion,
    profundidadMedia: medicion,
    velocidadMedia: medicion,
  })
  .superRefine((v, c) => {
    const inputs = [v.ancho, v.profundidadMedia, v.velocidadMedia];
    if (inputs.some((x) => x !== "") && inputs.some((x) => x === ""))
      c.addIssue({
        code: "custom",
        message: "Completa las tres mediciones de caudal o deja todas vacías",
        path: ["ancho"],
      });
    for (const key of ["ancho", "profundidadMedia"] as const)
      if (v[key] !== "" && v[key] <= 0)
        c.addIssue({
          code: "custom",
          message: "Debe ser mayor que cero",
          path: [key],
        });
  });
export type MuestreoValues = z.infer<typeof muestreoSchema>;
export function payloadMuestreo(v: MuestreoValues) {
  return {
    salidaCampoId: v.salidaCampoId,
    cuerpoAguaId: v.cuerpoAguaId,
    fechaMuestreo:
      v.fechaMuestreo.length === 16 ? v.fechaMuestreo + ":00" : v.fechaMuestreo,
    observaciones: v.observaciones,
    turbidez: v.ntu === "" ? null : { ntu: v.ntu },
    caudal:
      v.ancho === ""
        ? null
        : {
            ancho: v.ancho,
            profundidadMedia: v.profundidadMedia,
            velocidadMedia: v.velocidadMedia,
          },
  };
}
