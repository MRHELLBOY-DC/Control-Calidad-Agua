import type { ReactNode } from "react";
import { render } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { AxiosError, AxiosHeaders, isAxiosError } from "axios";
import { publicApi } from "../services/api";
import type {
  Archivo,
  CuerpoAgua,
  Publicacion,
  DetalleCuerpo,
  Estadisticas,
  Historico,
} from "../types/public";
export const image: Archivo = {
  id: 7,
  nombreOriginal: "rio.png",
  tipoMime: "image/png",
  tamano: 100,
  contenidoUrl: "/api/public/cuerpos-agua/1/archivos/7/contenido",
};
export const evidence: Archivo = {
  ...image,
  id: 8,
  contenidoUrl: "/api/public/publicaciones/1/archivos/8/contenido",
};
export const video: Archivo = {
  id: 9,
  nombreOriginal: "rio.webm",
  tipoMime: "video/webm",
  tamano: 400,
  contenidoUrl: "/api/public/publicaciones/1/archivos/9/contenido",
};
export const body: CuerpoAgua = {
  id: 1,
  nombre: "Río Piraí",
  tipo: "RIO",
  descripcion: "Punto de monitoreo de prueba",
  departamento: { id: 1, nombre: "Santa Cruz", padreId: null },
  municipio: { id: 11, nombre: "Porongo", padreId: 1 },
  comunidad: { id: 111, nombre: "Comunidad del río", padreId: 11 },
  latitud: -17.78,
  longitud: -63.18,
  imagenPrincipal: image,
  estado: "MUY_CLARA",
  fechaUltimoMuestreo: "2026-12-07T10:30:00",
  ultimaPublicacionId: 1,
};
export const publication: Publicacion = {
  id: 1,
  muestreoId: 1,
  cuerpoAguaId: 1,
  titulo: "Monitoreo del Río Piraí",
  articulo: "Mediciones revisadas del río.",
  formatoArticulo: "TEXTO_PLANO",
  publicadoEn: "2026-12-08T09:00:00",
  actualizadoEn: "2026-12-08T09:00:00",
  fechaMuestreo: "2026-12-07T10:30:00",
  turbidez: { ntu: 0, clasificacion: "MUY_CLARA" },
  caudal: {
    ancho: 5,
    profundidadMedia: 1.5,
    velocidadMedia: 0,
    areaTransversal: 7.5,
    caudal: 0,
  },
  archivos: [evidence, video],
};
export const history: Historico[] = [
  {
    publicacionId: 2,
    titulo: "Análisis anterior",
    fechaMuestreo: "2026-12-05T10:00:00",
    ntu: 12.5,
    clasificacion: "TURBIA",
    caudal: 6,
  },
  {
    publicacionId: 1,
    titulo: publication.titulo,
    fechaMuestreo: publication.fechaMuestreo,
    ntu: 0,
    clasificacion: "MUY_CLARA",
    caudal: 0,
  },
];
export const page = <T,>(content: T[]) => ({
  content,
  page: 0,
  size: 100,
  totalElements: content.length,
  totalPages: content.length ? 1 : 0,
});
export const detail: DetalleCuerpo = {
  cuerpo: body,
  ultimoAnalisis: publication,
  galeria: [image],
  historial: page(history),
};
export const stats: Estadisticas = {
  departamentos: 7,
  municipios: 12,
  comunidades: 18,
  cuerposAgua: 23,
  publicaciones: 5,
  cuerposConMuestreos: 4,
  distribucion: {
    MUY_CLARA: 1,
    CLARA: 1,
    LIGERAMENTE_TURBIA: 0,
    TURBIA: 1,
    MUY_TURBIA: 1,
    SIN_MUESTREOS: 19,
  },
};
export interface Peticion {
  method: string;
  path: string;
  params: Record<string, string | number>;
  authorization: unknown;
  withCredentials: boolean | undefined;
}
export function httpError(status: number) {
  return new AxiosError(
    "HTTP " + status,
    "ERR_BAD_RESPONSE",
    undefined,
    undefined,
    {
      data: { status },
      status,
      statusText: "Error",
      headers: {},
      config: { headers: new AxiosHeaders() },
    },
  );
}
export function mockApi(handler: (r: Peticion) => unknown | Promise<unknown>) {
  const calls: Peticion[] = [];
  publicApi.defaults.adapter = async (config) => {
    const r: Peticion = {
      method: config.method?.toUpperCase() || "GET",
      path: config.url || "",
      params: config.params || {},
      authorization: config.headers.Authorization,
      withCredentials: config.withCredentials,
    };
    calls.push(r);
    try {
      const data = await handler(r);
      return { data, status: 200, statusText: "OK", headers: {}, config };
    } catch (e) {
      if (isAxiosError(e)) e.config = config;
      throw e;
    }
  };
  return calls;
}
export function dataFor(r: Peticion): unknown {
  if (r.path === "/public/estadisticas") return stats;
  if (r.path === "/public/cuerpos-agua") return page([body]);
  if (r.path === "/public/cuerpos-agua/1") return detail;
  if (r.path === "/public/cuerpos-agua/1/galeria") return [image];
  if (r.path === "/public/cuerpos-agua/1/historial") return page(history);
  if (r.path === "/public/publicaciones") return page([publication]);
  if (r.path === "/public/publicaciones/1") return publication;
  if (r.path === "/public/departamentos")
    return page([
      { id: 1, nombre: "Santa Cruz", padreId: null },
      { id: 2, nombre: "Beni", padreId: null },
    ]);
  if (r.path === "/public/municipios")
    return page(
      r.params.departamentoId === "2"
        ? [{ id: 22, nombre: "Trinidad", padreId: 2 }]
        : [{ id: 11, nombre: "Porongo", padreId: 1 }],
    );
  if (r.path === "/public/comunidades")
    return page([{ id: 111, nombre: "Comunidad del río", padreId: 11 }]);
  throw new Error("Ruta no esperada en test: " + r.path);
}
export function renderPublic(children: ReactNode, path = "/") {
  const client = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
        refetchInterval: false,
        staleTime: 0,
        refetchOnWindowFocus: false,
        gcTime: Infinity,
      },
    },
  });
  return {
    ...render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={[path]}>{children}</MemoryRouter>
      </QueryClientProvider>,
    ),
    client,
  };
}
