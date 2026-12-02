import type { ReactNode } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { render } from "@testing-library/react";
import {
  AxiosError,
  AxiosHeaders,
  isAxiosError,
  type AxiosResponse,
} from "axios";
import { api } from "../services/api";
import { session } from "../services/session";
import { AuthProvider } from "../features/auth/components/AuthProvider";
import { ToastProvider } from "../components/shared/feedback";
export interface Peticion {
  method: string;
  path: string;
  data: unknown;
  params: Record<string, string | number>;
  authorization?: string;
}
export function mockApi(handler: (r: Peticion) => unknown) {
  const calls: Peticion[] = [];
  session.set(null);
  api.defaults.adapter = async (config) => {
    const request: Peticion = {
      method: config.method?.toUpperCase() || "GET",
      path: config.url || "",
      data:
        typeof config.data === "string" ? JSON.parse(config.data) : config.data,
      params: config.params || {},
      authorization: config.headers.Authorization
        ? String(config.headers.Authorization)
        : undefined,
    };
    calls.push(request);
    let result: unknown;
    try {
      result = handler(request);
    } catch (e) {
      if (isAxiosError(e)) {
        e.config = config;
        if (e.response) e.response.config = config;
      }
      throw e;
    }
    const response: AxiosResponse = {
      data: result,
      status: 200,
      statusText: "OK",
      headers: {},
      config,
    };
    return response;
  };
  return calls;
}
export function httpError(status: number, detail?: string) {
  return new AxiosError(
    "HTTP " + status,
    "ERR_BAD_RESPONSE",
    undefined,
    undefined,
    {
      status,
      statusText: "Error",
      headers: {},
      config: { headers: new AxiosHeaders() },
      data: { status, detail },
    },
  );
}
export function renderApp(children: ReactNode, path = "/") {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const result = render(
    <QueryClientProvider client={client}>
      <ToastProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={[path]}>{children}</MemoryRouter>
        </AuthProvider>
      </ToastProvider>
    </QueryClientProvider>,
  );
  return { ...result, client };
}
export const page = <T,>(content: T[]) => ({
  content,
  page: 0,
  size: 100,
  totalElements: content.length,
  totalPages: content.length ? 1 : 0,
});
export const user = {
  id: 1,
  nombre: "Ana",
  apellido: "Ríos",
  email: "ana@agua.test",
  rol: "ADMINISTRADOR",
  estado: "ACTIVO",
  creadoEn: "2026-11-01T00:00:00",
  actualizadoEn: "2026-11-01T00:00:00",
};
export const tech = { ...user, id: 2, nombre: "Luis", rol: "TECNICO" };
export const body = {
  id: 10,
  nombre: "Río de prueba",
  descripcion: "Punto de monitoreo",
  tipo: "RIO",
  latitud: -17.78,
  longitud: -63.18,
  comunidadId: 100,
  archivos: [],
};
export const trip = {
  id: 20,
  descripcion: "Salida de prueba",
  fechaInicio: "2026-12-05",
  fechaFin: "2026-12-08",
  estado: "PROGRAMADA",
  administrador: user,
  tecnicos: [tech],
  cuerposAgua: [body],
  muestreosRegistrados: 0,
  creadoEn: "2026-11-01T00:00:00",
  actualizadoEn: "2026-11-01T00:00:00",
};
export const sample = {
  id: 30,
  salidaCampoId: 20,
  cuerpoAguaId: 10,
  tecnicoId: 2,
  fechaMuestreo: "2026-12-05T10:30:00",
  observaciones: "Registro de campo",
  estado: "PENDIENTE_REVISION",
  turbidez: { ntu: 12.5, clasificacion: "TURBIA" },
  caudal: {
    ancho: 5,
    profundidadMedia: 1.5,
    velocidadMedia: 0.8,
    areaTransversal: 7.5,
    caudal: 6,
  },
  archivos: [],
  historial: [],
  creadoEn: "2026-12-05T10:30:00",
  actualizadoEn: "2026-12-05T10:30:00",
};
export function catalogos(r: Peticion): unknown {
  if (r.path === "/auth/login")
    return { accessToken: "jwt-de-prueba", expiresIn: 3600, user };
  if (r.path === "/auth/me") return user;
  if (r.path === "/departamentos")
    return page([
      { id: 1, nombre: "Santa Cruz" },
      { id: 2, nombre: "Beni" },
    ]);
  if (r.path === "/municipios")
    return page(
      r.params.departamentoId === 2
        ? [{ id: 12, nombre: "Trinidad", departamentoId: 2 }]
        : [{ id: 11, nombre: "Porongo", departamentoId: 1 }],
    );
  if (r.path === "/comunidades")
    return page([{ id: 100, nombre: "Comunidad de prueba", municipioId: 11 }]);
  if (r.path === "/usuarios") return page([user, tech]);
  if (r.path === "/usuarios/2") return tech;
  if (r.path === "/cuerpos-agua") return page([body]);
  if (r.path === "/tecnico/salidas-campo") return page([trip]);
  if (r.path === "/salidas-campo/20" || r.path === "/tecnico/salidas-campo/20")
    return trip;
  if (r.path.endsWith("/archivos")) return [];
  if (r.path === "/muestreos/30" || r.path === "/tecnico/muestreos/30")
    return sample;
  if (r.path === "/muestreos/pendientes-publicacion")
    return page([
      {
        id: 30,
        cuerpoAguaId: 10,
        cuerpoAgua: body.nombre,
        fechaMuestreo: sample.fechaMuestreo,
        ntu: 12.5,
        clasificacion: "TURBIA",
        caudal: 6,
      },
    ]);
  throw new Error("Petición inesperada en test: " + r.method + " " + r.path);
}
