import { useState } from "react";
import { describe, it, expect, vi } from "vitest";
import { screen, fireEvent, waitFor } from "@testing-library/react";
import { Routes, Route } from "react-router-dom";
import { LocalidadSelects } from "../components/shared/LocalidadSelects";
import { CuerpoForm } from "../features/cuerpos-agua/components/CuerpoForm";
import SalidaFormPage from "../features/salidas-campo/pages/SalidaFormPage";
import MuestreoFormPage from "../features/muestreos/pages/MuestreoFormPage";
import { FileUploader } from "../components/shared/FileUploader";
import { mockApi, renderApp, catalogos, body, trip, sample } from "./helpers";
vi.mock("../components/maps/MapPicker", () => ({
  MapPicker: ({
    onChange,
  }: {
    onChange?: (lat: number, lng: number) => void;
  }) => (
    <button type="button" onClick={() => onChange?.(-17.5, -63.5)}>
      Seleccionar punto del mapa
    </button>
  ),
}));
function Places() {
  const [value, setValue] = useState({
    departamentoId: 0,
    municipioId: 0,
    comunidadId: 0,
  });
  return <LocalidadSelects value={value} onChange={setValue} />;
}
function change(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}
async function selectPlaces() {
  await screen.findByRole("option", { name: "Santa Cruz" });
  change("Departamento", "1");
  await screen.findByRole("option", { name: "Porongo" });
  change("Municipio", "11");
  await screen.findByRole("option", { name: "Comunidad de prueba" });
  change("Comunidad", "100");
}
describe("Formularios conectados a contratos reales", () => {
  it("reinicia selectores descendientes al cambiar departamento", async () => {
    mockApi(catalogos);
    renderApp(<Places />);
    await selectPlaces();
    expect(screen.getByLabelText("Comunidad")).toHaveValue("100");
    change("Departamento", "2");
    expect(screen.getByLabelText("Municipio")).toHaveValue("");
    expect(screen.getByLabelText("Comunidad")).toHaveValue("");
    expect(screen.getByLabelText("Comunidad")).toBeDisabled();
    expect(
      await screen.findByRole("option", { name: "Trinidad" }),
    ).toBeInTheDocument();
  });
  it("registra cuerpo con coordenadas del marcador y comunidad", async () => {
    const calls = mockApi((r) =>
      r.method === "POST" && r.path === "/cuerpos-agua" ? body : catalogos(r),
    );
    const close = vi.fn();
    renderApp(
      <CuerpoForm
        item={null}
        ubicacion={{ departamentoId: 0, municipioId: 0, comunidadId: 0 }}
        onClose={close}
      />,
    );
    change("Nombre", "Río nuevo");
    change("Descripción", "Monitoreo comunitario");
    await selectPlaces();
    fireEvent.click(screen.getByText("Seleccionar punto del mapa"));
    expect(screen.getByLabelText("Latitud")).toHaveValue(-17.5);
    fireEvent.click(
      screen.getByRole("button", { name: "Guardar cuerpo de agua" }),
    );
    await waitFor(() => expect(close).toHaveBeenCalled());
    expect(calls.find((r) => r.method === "POST")?.data).toEqual({
      nombre: "Río nuevo",
      descripcion: "Monitoreo comunitario",
      tipo: "RIO",
      comunidadId: 100,
      latitud: -17.5,
      longitud: -63.5,
    });
  });
  it("registra salida con múltiples asignaciones sin inventar campos", async () => {
    const calls = mockApi((r) =>
      r.method === "POST" && r.path === "/salidas-campo" ? trip : catalogos(r),
    );
    renderApp(
      <Routes>
        <Route path="/nueva" element={<SalidaFormPage />} />
        <Route path="/salidas-campo/20" element={<h1>Salida guardada</h1>} />
      </Routes>,
      "/nueva",
    );
    await screen.findByRole("checkbox", { name: "Luis Ríos" });
    change("Descripción", "Monitoreo de prueba");
    change("Fecha de inicio", "2026-12-05");
    change("Fecha de finalización", "2026-12-08");
    fireEvent.click(screen.getByRole("checkbox", { name: "Luis Ríos" }));
    fireEvent.click(
      screen.getByRole("checkbox", { name: "Río de prueba · #10" }),
    );
    fireEvent.click(
      screen.getByRole("button", { name: "Guardar salida de campo" }),
    );
    expect(await screen.findByText("Salida guardada")).toBeInTheDocument();
    expect(calls.find((r) => r.method === "POST")?.data).toEqual({
      descripcion: "Monitoreo de prueba",
      fechaInicio: "2026-12-05",
      fechaFin: "2026-12-08",
      tecnicosIds: [2],
      cuerposAguaIds: [10],
    });
  });
  it("guarda un muestreo completo y solicita revisión con resultados solo del backend", async () => {
    const calls = mockApi((r) =>
      r.method === "POST" && r.path === "/tecnico/muestreos"
        ? sample
        : r.method === "PATCH"
          ? sample
          : catalogos(r),
    );
    renderApp(
      <Routes>
        <Route path="/nuevo" element={<MuestreoFormPage />} />
        <Route
          path="/tecnico/muestreos/30"
          element={<h1>Muestreo guardado</h1>}
        />
      </Routes>,
      "/nuevo?salidaId=20",
    );
    await screen.findByRole("option", { name: "Río de prueba" });
    change("Cuerpo de agua", "10");
    change("Fecha y hora del muestreo (UTC)", "2026-12-05T10:30");
    change("Turbidez (NTU)", "12.5");
    change("Ancho (m)", "5");
    change("Profundidad media (m)", "1.5");
    change("Velocidad media (m/s)", "0.8");
    expect(screen.getByText("Turbia")).toBeInTheDocument();
    fireEvent.click(
      screen.getByRole("button", { name: "Guardar y enviar a revisión" }),
    );
    expect(await screen.findByText("Muestreo guardado")).toBeInTheDocument();
    const data = calls.find((r) => r.method === "POST")?.data;
    expect(data).toMatchObject({
      turbidez: { ntu: 12.5 },
      caudal: { ancho: 5, profundidadMedia: 1.5, velocidadMedia: 0.8 },
    });
    expect(JSON.stringify(data)).not.toMatch(
      /clasificacion|areaTransversal|tecnicoId/,
    );
    expect(
      calls.some((r) => r.path === "/tecnico/muestreos/30/enviar-revision"),
    ).toBe(true);
  });
  it("no envía a revisión análisis incompletos", async () => {
    const calls = mockApi(catalogos);
    renderApp(<MuestreoFormPage />, "/?salidaId=20");
    await screen.findByRole("option", { name: "Río de prueba" });
    change("Cuerpo de agua", "10");
    change("Fecha y hora del muestreo (UTC)", "2026-12-05T10:30");
    fireEvent.click(
      screen.getByRole("button", { name: "Guardar y enviar a revisión" }),
    );
    expect(
      await screen.findByText(
        "Completa los análisis de turbidez y caudal para enviar a revisión.",
      ),
    ).toBeInTheDocument();
    expect(calls.some((r) => r.method === "POST")).toBe(false);
  });
  it("carga archivos como multipart en el backend y no en file-service", async () => {
    const calls = mockApi(() => ({ id: 1 }));
    renderApp(<FileUploader path="/cuerpos-agua/10/archivos" />);
    const file = new File(["png"], "rio.png", { type: "image/png" });
    fireEvent.change(screen.getByLabelText("Seleccionar archivos"), {
      target: { files: [file] },
    });
    expect(
      await screen.findByText("Archivos asociados correctamente"),
    ).toBeInTheDocument();
    expect(calls[0].path).toBe("/cuerpos-agua/10/archivos");
    expect(calls[0].data).toBeInstanceOf(FormData);
    expect((calls[0].data as FormData).get("file")).toBe(file);
  });
});
