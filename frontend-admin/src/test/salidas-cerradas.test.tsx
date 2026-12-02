import { describe, it, expect, vi } from "vitest";
import { screen } from "@testing-library/react";
import { Routes, Route } from "react-router-dom";
import SalidaDetailPage from "../features/salidas-campo/pages/SalidaDetailPage";
import SalidaFormPage from "../features/salidas-campo/pages/SalidaFormPage";
import { mockApi, renderApp, catalogos, page, trip } from "./helpers";

vi.mock("../components/maps/MapPicker", () => ({ MapPicker: () => null }));

describe.each(["FINALIZADA", "CANCELADA"])("Salida %s sin muestreos", (estado) => {
  it("bloquea editar sin impedir eliminar cuando no hay muestreos", async () => {
    mockApi((r) => {
      if (r.path === "/salidas-campo/20")
        return { ...trip, estado, muestreosRegistrados: 0 };
      if (r.path === "/salidas-campo/20/muestreos") return page([]);
      return catalogos(r);
    });
    renderApp(
      <Routes>
        <Route path="/salidas-campo/:id" element={<SalidaDetailPage />} />
      </Routes>,
      "/salidas-campo/20",
    );
    expect(await screen.findByRole("button", { name: "Editar" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Eliminar" })).toBeEnabled();
    expect(screen.getByText(/Esta salida está cerrada/)).toBeInTheDocument();
  });

  it("impide abrir el formulario por URL directa y no envía escrituras", async () => {
    const calls = mockApi((r) =>
      r.path === "/salidas-campo/20"
        ? { ...trip, estado, muestreosRegistrados: 0 }
        : catalogos(r),
    );
    renderApp(
      <Routes>
        <Route path="/salidas-campo/:id/editar" element={<SalidaFormPage />} />
      </Routes>,
      "/salidas-campo/20/editar",
    );
    expect(await screen.findByText(/Esta salida está cerrada/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Guardar salida de campo" })).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Volver al detalle" })).toHaveAttribute("href", "/salidas-campo/20");
    expect(calls.every((r) => r.method === "GET")).toBe(true);
  });
});
