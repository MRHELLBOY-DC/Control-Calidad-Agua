export function csvValue(v: unknown) {
  const s = v == null ? "" : String(v);
  return (
    '"' + (/^[\s]*[=+@-]/.test(s) ? "'" : "") + s.replaceAll('"', '""') + '"'
  );
}
export function crearCsv(rows: Record<string, unknown>[]) {
  const keys = [...new Set(rows.flatMap((r) => Object.keys(r)))];
  return (
    "\ufeff" +
    [
      keys.map(csvValue).join(","),
      ...rows.map((r) => keys.map((k) => csvValue(r[k])).join(",")),
    ].join("\r\n")
  );
}
export function descargarCsv(rows: Record<string, unknown>[], nombre: string) {
  const url = URL.createObjectURL(
    new Blob([crearCsv(rows)], { type: "text/csv;charset=utf-8" }),
  );
  const a = document.createElement("a");
  a.href = url;
  a.download = nombre;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
export function aplanar(
  row: Record<string, unknown>,
  prefix = "",
): Record<string, unknown> {
  return Object.fromEntries(
    Object.entries(row).flatMap(([k, v]) =>
      v && typeof v === "object" && !Array.isArray(v)
        ? Object.entries(
            aplanar(v as Record<string, unknown>, prefix + k + "."),
          )
        : [[prefix + k, v]],
    ),
  );
}
