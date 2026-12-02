import axios from "axios";
declare module "axios" {
  interface AxiosRequestConfig {
    sessionGeneration?: number;
  }
}
import { session } from "./session";
import type { Filtros, Pagina } from "../types/api";
const base = (import.meta.env.VITE_API_URL || "/api").replace(/\/+$/, "");
export const api = axios.create({ baseURL: base, timeout: 25000 });
api.interceptors.request.use((config) => {
  if (config.url?.startsWith("/api/") || /^https?:/i.test(config.url || ""))
    throw new Error("Ruta de API inválida");
  config.sessionGeneration = session.generation();
  if (session.get()) config.headers.Authorization = "Bearer " + session.get();
  return config;
});
api.interceptors.response.use(
  (r) => r,
  (error) => {
    if (
      axios.isAxiosError(error) &&
      error.response?.status === 401 &&
      !error.config?.url?.includes("/auth/login") &&
      error.config?.sessionGeneration === session.generation()
    )
      session.expire();
    return Promise.reject(error);
  },
);
export function mensajeError(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const status = error.response?.status;
    const messages: Record<number, string> = {
      400: "Revisa los campos y las reglas del formulario.",
      401: "La sesión expiró o las credenciales no son válidas.",
      403: "No tienes permiso para esta operación.",
      404: "El recurso no existe o no está disponible para tu usuario.",
      409: "La operación entra en conflicto con el estado actual del registro.",
      413: "El archivo supera el tamaño permitido.",
      415: "El contenido del archivo no tiene un formato admitido.",
      500: "El servidor no pudo completar la operación.",
      503: "El servicio no está disponible. Inténtalo nuevamente.",
    };
    const detail = error.response?.data?.detail;
    return (
      (typeof detail === "string" && status && status < 500
        ? detail
        : status
          ? messages[status]
          : null) || "No se pudo conectar con el servidor. Revisa tu conexión."
    );
  }
  return error instanceof Error
    ? error.message
    : "No se pudo completar la operación.";
}
export const get = async <T>(
  path: string,
  params?: Filtros,
  signal?: AbortSignal,
) => (await api.get<T>(path, { params, signal })).data;
export async function todas<T>(
  path: string,
  params: Filtros = {},
  signal?: AbortSignal,
): Promise<T[]> {
  const rows: T[] = [];
  let page = 0;
  let totalPages = 1;
  while (page < totalPages) {
    const r = await get<Pagina<T>>(
      path,
      { ...params, page, size: 100 },
      signal,
    );
    rows.push(...r.content);
    totalPages = r.totalPages;
    page++;
  }
  return rows;
}
