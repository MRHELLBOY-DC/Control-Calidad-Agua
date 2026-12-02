import axios from "axios";
import type { Archivo, Pagina, Parametros } from "../types/public";
export const apiBase = (import.meta.env.VITE_API_URL || "/api").replace(
  /\/+$/,
  "",
);
// Instancia independiente: jamás importa sesión, interceptores o credenciales del panel.
export const publicApi = axios.create({
  baseURL: apiBase,
  timeout: 20000,
  withCredentials: false,
});
publicApi.interceptors.request.use((c) => {
  if (
    (c.method || "get").toLowerCase() !== "get" ||
    !/^\/public\/(?:departamentos|municipios|comunidades|estadisticas|cuerpos-agua(?:\/[1-9]\d*(?:\/(?:historial|galeria|archivos\/[1-9]\d*\/contenido))?)?|publicaciones(?:\/[1-9]\d*(?:\/archivos\/[1-9]\d*\/contenido)?)?)$/.test(
      c.url || "",
    )
  )
    throw new Error(
      "El portal permite únicamente consultas públicas de lectura.",
    );
  c.headers.delete("Authorization");
  c.headers.delete("X-Service-Key");
  c.auth = undefined;
  c.withCredentials = false;
  return c;
});
export const consultar = async <T>(
  ruta: string,
  params: Parametros = {},
  signal?: AbortSignal,
) => (await publicApi.get<T>("/public" + ruta, { params, signal })).data;
export function mensajeError(error: unknown) {
  if (axios.isAxiosError(error)) {
    const code = error.response?.status;
    if (code === 404)
      return "La información no está disponible o su publicación fue retirada.";
    if (code === 400)
      return "Revisa los filtros y el rango de fechas de tu consulta.";
    if (code === 401 || code === 403)
      return "Este recurso no está autorizado para consulta pública.";
    if (code === 503 || code === 500)
      return "La información no está disponible temporalmente. Inténtalo de nuevo.";
    return "No pudimos conectar con el servicio. Revisa tu conexión e inténtalo nuevamente.";
  }
  return error instanceof Error
    ? error.message
    : "No pudimos completar la consulta.";
}
export function mediaUrl(
  archivo: Archivo | null | undefined,
): string | undefined {
  const path = archivo?.contenidoUrl;
  if (
    !path ||
    !/^\/api\/public\/(cuerpos-agua|publicaciones)\/[1-9]\d*\/archivos\/[1-9]\d*\/contenido$/.test(
      path,
    )
  )
    return undefined;
  return apiBase + path.slice(4);
}
export const collectionLimit = () =>
  Math.min(
    20000,
    Math.max(100, Number(import.meta.env.VITE_COLLECTION_MAX_RECORDS) || 5000),
  );
// Dos solicitudes simultáneas como máximo. Fallo total explícito, nunca una colección parcial.
export async function coleccionCompleta<T>(
  ruta: string,
  params: Parametros = {},
  signal?: AbortSignal,
): Promise<T[]> {
  const first = await consultar<Pagina<T>>(
    ruta,
    { ...params, page: 0, size: 100 },
    signal,
  );
  if (first.totalElements > collectionLimit())
    throw new Error(
      `La consulta supera ${collectionLimit()} registros. Acota los filtros; no se ha mostrado un conjunto parcial.`,
    );
  const pages: Pagina<T>[] = [first];
  for (let i = 1; i < first.totalPages; i += 2) {
    const batch = await Promise.all(
      Array.from({ length: Math.min(2, first.totalPages - i) }, (_, k) =>
        consultar<Pagina<T>>(
          ruta,
          { ...params, page: i + k, size: 100 },
          signal,
        ),
      ),
    );
    pages.push(...batch);
  }
  if (
    pages.some((p) => p.totalElements !== first.totalElements) ||
    pages.reduce((n, p) => n + p.content.length, 0) !== first.totalElements
  )
    throw new Error(
      "Los datos cambiaron durante la consulta. Actualiza para obtener el conjunto completo.",
    );
  const rows = pages.flatMap((p) => p.content);
  const keys = rows.map((row) => {
    const item = row as { id?: unknown; publicacionId?: unknown };
    return item.id ?? item.publicacionId;
  });
  if (
    keys.every((key) => typeof key === "number") &&
    new Set(keys).size !== rows.length
  )
    throw new Error(
      "Los datos cambiaron durante la consulta. Actualiza para evitar registros duplicados.",
    );
  return rows;
}
