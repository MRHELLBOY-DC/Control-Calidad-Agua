import { useQuery } from "@tanstack/react-query";
import { consultar, coleccionCompleta } from "../services/api";
import type {
  CuerpoAgua,
  Localidad,
  Pagina,
  Parametros,
  Estadisticas,
} from "../types/public";
export function usePublicPage<T>(
  path: string,
  params: Parametros = {},
  enabled = true,
) {
  return useQuery({
    queryKey: ["public", "page", path, params],
    queryFn: ({ signal }) => consultar<Pagina<T>>(path, params, signal),
    enabled,
  });
}
export function usePublicCollection<T>(
  path: string,
  params: Parametros = {},
  enabled = true,
) {
  return useQuery({
    queryKey: ["public", "all", path, params],
    queryFn: ({ signal }) => coleccionCompleta<T>(path, params, signal),
    enabled,
    staleTime: 30000,
    refetchInterval: (query) =>
      (query.state.data?.length || 0) > 100 ? false : 30000,
  });
}
export const useEstadisticas = () =>
  useQuery({
    queryKey: ["public", "estadisticas"],
    queryFn: ({ signal }) =>
      consultar<Estadisticas>("/estadisticas", {}, signal),
  });
export const useCuerposCompletos = (params: Parametros = {}) =>
  usePublicCollection<CuerpoAgua>("/cuerpos-agua", {
    ...params,
    sort: "id,asc",
  });
export const useLocalidades = (
  tipo: "departamentos" | "municipios" | "comunidades",
  params: Parametros = {},
  enabled = true,
) => usePublicCollection<Localidad>("/" + tipo, params, enabled);
