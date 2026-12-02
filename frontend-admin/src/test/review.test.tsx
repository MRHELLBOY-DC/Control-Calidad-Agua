import { describe, it, expect } from "vitest";
import { screen, fireEvent, waitFor } from "@testing-library/react";
import { Routes, Route } from "react-router-dom";
import MuestreoDetailPage from "../features/muestreos/pages/MuestreoDetailPage";
import PublicacionesPage from "../features/publicaciones/pages/PublicacionesPage";
import { mockApi, renderApp, catalogos, sample, page } from "./helpers";
describe("Revisión y publicación administrativas", () => {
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
