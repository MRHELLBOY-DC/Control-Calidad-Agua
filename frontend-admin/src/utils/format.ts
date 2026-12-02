export const fecha = (value: string | null | undefined) =>
  value
    ? new Intl.DateTimeFormat("es-BO", {
        dateStyle: "medium",
        timeZone: "UTC",
      }).format(
        new Date(
          value.length === 10
            ? value + "T12:00:00Z"
            : value.endsWith("Z")
              ? value
              : value + "Z",
        ),
      )
    : "Sin registro";
export const numero = (value: number | null | undefined, digits = 2) =>
  value == null
    ? "Sin datos"
    : new Intl.NumberFormat("es-BO", { maximumFractionDigits: digits }).format(
        value,
      );
export const etiqueta = (s: string) =>
  s
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/^./, (c) => c.toUpperCase());
export function textoBusqueda(s: string) {
  return s
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim();
}
