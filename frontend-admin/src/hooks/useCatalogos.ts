import { useQuery } from "@tanstack/react-query";
import { todas } from "../services/api";
import type { CuerpoAgua, Localidad, Usuario } from "../types/api";
export function useCatalogo<T>(
  path: string,
  enabled = true,
  params: Record<string, string | number | undefined> = {},
) {
  return useQuery({
    queryKey: ["catalogo", path, params],
    queryFn: ({ signal }) => todas<T>(path, params, signal),
    enabled,
    staleTime: 60000,
  });
}
export function useDepartamentos(enabled = true) {
  return useCatalogo<Localidad>("/departamentos", enabled);
}
export function useMunicipios(departamentoId?: number, enabled = true) {
  return useCatalogo<Localidad>("/municipios", enabled, { departamentoId });
}
export function useComunidades(municipioId?: number, enabled = true) {
  return useCatalogo<Localidad>("/comunidades", enabled, { municipioId });
}
export function useCuerpos(enabled = true) {
  return useCatalogo<CuerpoAgua>("/cuerpos-agua", enabled);
}
export function useUsuarios(enabled = true) {
  return useCatalogo<Usuario>("/usuarios", enabled);
}
