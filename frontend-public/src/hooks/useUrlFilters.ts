import { useSearchParams } from "react-router-dom";
import type { Parametros } from "../types/public";
const allowed = [
  "nombre",
  "departamentoId",
  "municipioId",
  "comunidadId",
  "tipo",
  "clasificacion",
  "sort",
  "page",
];
export function useUrlFilters() {
  const [url, setUrl] = useSearchParams();
  const filters: Parametros = {};
  for (const key of allowed) {
    const v = url.get(key);
    if (v) filters[key] = v;
  }
  const page = Math.max(
    0,
    Number.isSafeInteger(Number(filters.page)) ? Number(filters.page) : 0,
  );
  function change(key: string, value: string) {
    setUrl((prev) => {
      const next = new URLSearchParams(prev);
      if (value) next.set(key, value);
      else next.delete(key);
      if (key !== "page") next.delete("page");
      if (key === "departamentoId") {
        next.delete("municipioId");
        next.delete("comunidadId");
      }
      if (key === "municipioId") next.delete("comunidadId");
      return next;
    });
  }
  const normalized: Parametros & { page: number } = { ...filters, page };
  return { filters: normalized, change, reset: () => setUrl({}) };
}
