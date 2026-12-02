export function fecha(value: string | null | undefined) {
  return value
    ? new Intl.DateTimeFormat("es-BO", {
        dateStyle: "medium",
        timeZone: "UTC",
      }).format(
        new Date(
          value.endsWith("Z")
            ? value
            : value + (value.length === 10 ? "T12:00:00Z" : "Z"),
        ),
      )
    : "Sin análisis publicado";
}
export function numero(value: number | null | undefined, digits = 2) {
  return value == null
    ? "Sin datos"
    : new Intl.NumberFormat("es-BO", { maximumFractionDigits: digits }).format(
        value,
      );
}
export const tipoNombre: Record<string, string> = {
  RIO: "Río",
  ARROYO: "Arroyo",
  LAGO: "Lago",
  HUMEDAL: "Humedal",
};
export function resumen(text: string | null, max = 160) {
  if (!text?.trim())
    return "Consulta las mediciones de turbidez y caudal de este monitoreo.";
  return text.length > max ? text.slice(0, max).trimEnd() + "…" : text;
}
export function enlaceAdministrativo() {
  const url = import.meta.env.VITE_ADMIN_URL || "/admin";
  try {
    const parsed = new URL(url, window.location.origin);
    return ["http:", "https:"].includes(parsed.protocol) ? parsed.href : null;
  } catch {
    return null;
  }
}
