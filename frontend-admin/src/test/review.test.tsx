import { describe, it, expect } from "vitest";
import { screen, fireEvent, waitFor, within } from "@testing-library/react";
import { Routes, Route } from "react-router-dom";
import MuestreoDetailPage from "../features/muestreos/pages/MuestreoDetailPage";
import PublicacionesPage from "../features/publicaciones/pages/PublicacionesPage";
import { mockApi, renderApp, catalogos, sample, page, httpError } from "./helpers";
import type { Publicacion, AccionPublicacion } from "../types/api";

const publicacion: Publicacion = {
  id: 40,
  muestreoId: 30,
  cuerpoAguaId: 10,
  titulo: "Monitoreo comunitario",
  articulo: "Resultados de demostración, sin certificación de potabilidad.",
  administradorId: 1,
  publicadoEn: "2026-12-02T10:00:00",
  actualizadoEn: "2026-12-02T10:00:00",
  estado: "PUBLICADA",
  historial: [],
};
describe("Revisión y publicación administrativas", () => {
  it.each<AccionPublicacion["accion"]>(["PUBLICAR", "EDITAR", "RETIRAR", "REPUBLICAR"])(
    "abre y cierra el detalle del ojo con historial accion=%s del contrato real",
    async (accion) => {
      mockApi((r) => {
        if (r.path === "/publicaciones") return page([publicacion]);
        if (r.path === "/publicaciones/40") return {
          ...publicacion,
          historial: [{
            id: 1, publicacionId: 40, administradorId: 1, accion,
            fecha: "2026-12-02T10:00:00", estado: "PUBLICADA", titulo: publicacion.titulo, articulo: publicacion.articulo,
          }],
        } satisfies Publicacion;
        return catalogos(r);
      });
      renderApp(<PublicacionesPage />);
      fireEvent.click(await screen.findByRole("button", { name: "Ver publicación 40" }));
      const dialog = await screen.findByRole("dialog", { name: "Detalle de publicación" });
      const label = accion.charAt(0) + accion.slice(1).toLowerCase();
      expect(await within(dialog).findByText(label, { exact: true })).toBeInTheDocument();
      expect(within(dialog).getByText(publicacion.articulo!)).toBeInTheDocument();
      expect(within(dialog).getByRole("link", { name: "Ver resultados técnicos originales" })).toHaveAttribute("href", "/muestreos/30");
      fireEvent.click(within(dialog).getByRole("button", { name: "Cerrar diálogo" }));
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(screen.getByRole("button", { name: "Ver publicación 40" })).toBeEnabled();
    },
  );
  it("muestra detalle sin artículo ni acciones históricas sin bloquear la página", async () => {
    mockApi((r) => r.path === "/publicaciones" ? page([publicacion]) : r.path === "/publicaciones/40" ? { ...publicacion, articulo: null, historial: [] } : catalogos(r));
    renderApp(<PublicacionesPage />);
    fireEvent.click(await screen.findByRole("button", { name: "Ver publicación 40" }));
    const dialog = await screen.findByRole("dialog", { name: "Detalle de publicación" });
    expect(await within(dialog).findByText("Sin artículo informativo.")).toBeInTheDocument();
    expect(within(dialog).getByText("Historial de acciones")).toBeInTheDocument();
  });
  it("muestra un error de consulta dentro del detalle y permite cerrarlo", async () => {
    mockApi((r) => {
      if (r.path === "/publicaciones") return page([publicacion]);
      if (r.path === "/publicaciones/40") throw httpError(503);
      return catalogos(r);
    });
    renderApp(<PublicacionesPage />);
    fireEvent.click(await screen.findByRole("button", { name: "Ver publicación 40" }));
    const dialog = await screen.findByRole("dialog", { name: "Detalle de publicación" });
    expect(await within(dialog).findByText(/El servicio no está disponible/)).toBeInTheDocument();
    fireEvent.click(within(dialog).getByRole("button", { name: "Cerrar diálogo" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });
  it("exige motivo para observar y no modifica resultados técnicos", async () => {
    const calls = mockApi((r) =>
      r.method === "PATCH" ? sample : catalogos(r),
    );
    renderApp(
      <Routes>
        <Route path="/muestreos/:id" element={<MuestreoDetailPage />} />
      </Routes>,
      "/muestreos/30",
    );
    fireEvent.click(await screen.findByRole("button", { name: "Observar" }));
    fireEvent.click(
      screen.getByRole("button", { name: "Registrar observación" }),
    );
    expect(
      await screen.findByText("El motivo es obligatorio"),
    ).toBeInTheDocument();
    expect(calls.some((r) => r.method === "PATCH")).toBe(false);
    fireEvent.change(screen.getByLabelText("Motivo de la observación"), {
      target: { value: "Confirmar lectura de turbidez" },
    });
    fireEvent.click(
      screen.getByRole("button", { name: "Registrar observación" }),
    );
    await waitFor(() =>
      expect(calls.some((r) => r.path === "/muestreos/30/observar")).toBe(true),
    );
    expect(calls.find((r) => r.method === "PATCH")?.data).toEqual({
      motivo: "Confirmar lectura de turbidez",
    });
  });
  it("aprueba solo después de confirmar la revisión", async () => {
    const calls = mockApi((r) =>
      r.method === "PATCH" ? sample : catalogos(r),
    );
    renderApp(
      <Routes>
        <Route path="/muestreos/:id" element={<MuestreoDetailPage />} />
      </Routes>,
      "/muestreos/30",
    );
    fireEvent.click(
      await screen.findByRole("button", { name: "Aprobar muestreo" }),
    );
    expect(calls.some((r) => r.method === "PATCH")).toBe(false);
    fireEvent.click(screen.getByRole("button", { name: "Confirmar" }));
    await waitFor(() =>
      expect(calls.some((r) => r.path === "/muestreos/30/aprobar")).toBe(true),
    );
  });
  it("publica un aprobado con texto opcional sin interpretar HTML", async () => {
    const calls = mockApi((r) =>
      r.path === "/publicaciones"
        ? r.method === "GET"
          ? page([])
          : { id: 40 }
        : catalogos(r),
    );
    renderApp(<PublicacionesPage />);
    fireEvent.click(screen.getByRole("button", { name: "Publicar análisis" }));
    await screen.findByRole("option", { name: /#30 · Río de prueba/ });
    fireEvent.change(screen.getByLabelText("Muestreo aprobado"), {
      target: { value: "30" },
    });
    fireEvent.change(screen.getByLabelText("Título"), {
      target: { value: "Monitoreo comunitario" },
    });
    fireEvent.change(screen.getByLabelText("Artículo informativo (opcional)"), {
      target: { value: "El análisis no certifica potabilidad." },
    });
    expect(
      screen.getByLabelText("Vista previa de la publicación"),
    ).toHaveTextContent("Monitoreo comunitario");
    fireEvent.click(screen.getByRole("button", { name: "Publicar análisis" }));
    await waitFor(() =>
      expect(calls.some((r) => r.method === "POST")).toBe(true),
    );
    expect(calls.find((r) => r.method === "POST")?.data).toEqual({
      muestreoId: 30,
      titulo: "Monitoreo comunitario",
      articulo: "El análisis no certifica potabilidad.",
    });
  });
});
