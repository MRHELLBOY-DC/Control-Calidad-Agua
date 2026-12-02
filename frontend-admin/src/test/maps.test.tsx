import { describe, it, expect, vi } from "vitest";
import { fireEvent, screen } from "@testing-library/react";
import type { ReactNode } from "react";
import { MapPicker } from "../components/maps/MapPicker";
import { renderApp } from "./helpers";
vi.mock("@vis.gl/react-google-maps", () => ({
  useMap: () => null,
  useApiLoadingStatus: () => "LOADED",
  APIProvider: ({ children }: { children: ReactNode }) => <>{children}</>,
  Map: ({
    children,
    onClick,
  }: {
    children: ReactNode;
    onClick: (e: { detail: { latLng: { lat: number; lng: number } } }) => void;
  }) => (
    <div>
      {children}
      <button
        onClick={() =>
          onClick({ detail: { latLng: { lat: -17.5, lng: -63.5 } } })
        }
      >
        Elegir coordenadas
      </button>
    </div>
  ),
  AdvancedMarker: ({
    onDragEnd,
    children,
  }: {
    children: ReactNode;
    onDragEnd?: (e: {
      latLng: { lat: () => number; lng: () => number };
    }) => void;
  }) => (
    <div>
      {children}
      <button
        onClick={() =>
          onDragEnd?.({ latLng: { lat: () => -17.6, lng: () => -63.6 } })
        }
      >
        Arrastrar marcador
      </button>
    </div>
  ),
  Pin: () => null,
}));
describe("Adaptador de mapas", () => {
  it("actualiza coordenadas por clic y arrastre", () => {
    vi.stubEnv("VITE_GOOGLE_MAPS_API_KEY", "clave-unitaria");
    const change = vi.fn();
    renderApp(<MapPicker latitud={-17.7} longitud={-63.1} onChange={change} />);
    fireEvent.click(screen.getByText("Elegir coordenadas"));
    expect(change).toHaveBeenCalledWith(-17.5, -63.5);
    fireEvent.click(screen.getByText("Arrastrar marcador"));
    expect(change).toHaveBeenCalledWith(-17.6, -63.6);
    vi.unstubAllEnvs();
  });
  it("permite trabajar sin clave mediante coordenadas manuales", () => {
    vi.stubEnv("VITE_GOOGLE_MAPS_API_KEY", "");
    renderApp(<MapPicker latitud={0} longitud={0} onChange={() => {}} />);
    expect(screen.getByText(/Puedes/)).toHaveTextContent(
      "coordenadas manualmente",
    );
    vi.unstubAllEnvs();
  });
});
