import { describe, it, expect, vi } from "vitest";
import {
  consultar,
  publicApi,
  mediaUrl,
  coleccionCompleta,
  mensajeError,
} from "../services/api";
import { mockApi, page, image, httpError } from "./helpers";
describe("Frontera de lectura pública", () => {
  it("elimina JWT y no utiliza credenciales de navegador", async () => {
    const calls = mockApi(() => ({ ok: true }));
    await publicApi.get("/public/estadisticas", {
      headers: {
        Authorization: "Bearer no-debe-enviarse",
        "X-Service-Key": "no-debe-enviarse",
      },
      withCredentials: true,
    });
    expect(calls[0].authorization).toBeUndefined();
    expect(calls[0].withCredentials).toBe(false);
  });
  it.each(["post", "put", "patch", "delete"] as const)(
    "rechaza %s antes de emitir una solicitud",
    async (method) => {
      const calls = mockApi(() => ({}));
      await expect(
        publicApi.request({ method, url: "/public/cuerpos-agua" }),
      ).rejects.toThrow(/únicamente consultas públicas/);
      expect(calls).toHaveLength(0);
    },
  );
  it.each([
    "/usuarios",
    "/auth/login",
    "/public/cuerpos-agua/../usuarios",
    "https://example.com/api/public/estadisticas",
  ])("rechaza rutas fuera del contrato: %s", async (path) => {
    const calls = mockApi(() => ({}));
    await expect(publicApi.get(path)).rejects.toThrow();
    expect(calls).toHaveLength(0);
  });
  it("resuelve multimedia solo por rutas autorizadas sin duplicar /api", () => {
    expect(mediaUrl(image)).toBe(
      "/api/public/cuerpos-agua/1/archivos/7/contenido",
    );
    expect(
      mediaUrl({
        ...image,
        contenidoUrl: "http://file-service:8081/api/files/uuid",
      }),
    ).toBeUndefined();
    expect(
      mediaUrl({ ...image, contenidoUrl: "javascript:alert(1)" }),
    ).toBeUndefined();
  });
  it("concatena la base una sola vez", async () => {
    const calls = mockApi(() => page([]));
    await consultar("/cuerpos-agua");
    expect(calls[0].path).toBe("/public/cuerpos-agua");
  });
  it("obtiene todas las páginas y conserva el orden", async () => {
    const calls = mockApi((r) => ({
      ...page([{ id: Number(r.params.page) + 1 }]),
      totalElements: 3,
      totalPages: 3,
      page: Number(r.params.page),
    }));
    expect(await coleccionCompleta("/cuerpos-agua")).toEqual([
      { id: 1 },
      { id: 2 },
      { id: 3 },
    ]);
    expect(calls.map((r) => r.params.page)).toEqual([0, 1, 2]);
  });
  it("limita concurrencia a dos solicitudes adicionales", async () => {
    let current = 0,
      max = 0;
    mockApi(async (r) => {
      current++;
      max = Math.max(max, current);
      await new Promise((resolve) => setTimeout(resolve, 5));
      current--;
      return {
        ...page([{ id: Number(r.params.page) }]),
        totalElements: 6,
        totalPages: 6,
      };
    });
    expect(await coleccionCompleta("/cuerpos-agua")).toHaveLength(6);
    expect(max).toBe(2);
  });
  it("no muestra un conjunto truncado al superar el límite", async () => {
    vi.stubEnv("VITE_COLLECTION_MAX_RECORDS", "100");
    const calls = mockApi(() => ({
      ...page([{ id: 1 }]),
      totalElements: 101,
      totalPages: 2,
    }));
    await expect(coleccionCompleta("/cuerpos-agua")).rejects.toThrow(
      /no se ha mostrado un conjunto parcial/,
    );
    expect(calls).toHaveLength(1);
  });
  it("rechaza duplicados cuando el catálogo cambia entre páginas", async () => {
    mockApi(() => ({ ...page([{ id: 1 }]), totalElements: 2, totalPages: 2 }));
    await expect(coleccionCompleta("/cuerpos-agua")).rejects.toThrow(
      /duplicados/,
    );
  });
  it("detecta cambios de total durante la paginación", async () => {
    mockApi((r) => ({
      ...page([{ id: 1 }]),
      totalElements: r.params.page === 0 ? 2 : 3,
      totalPages: 2,
    }));
    await expect(coleccionCompleta("/cuerpos-agua")).rejects.toThrow(
      /cambiaron/,
    );
  });
  it.each([400, 401, 403, 404, 500, 503])(
    "informa HTTP %s en español",
    (status) =>
      expect(mensajeError(httpError(status)).length).toBeGreaterThan(20),
  );
});
