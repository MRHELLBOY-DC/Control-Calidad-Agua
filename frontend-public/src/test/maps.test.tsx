import { describe, it, expect, vi } from "vitest";
import { screen, fireEvent } from "@testing-library/react";
import type { ReactNode } from "react";
import { WaterBodyMap } from "../components/maps/WaterBodyMap";
import { renderPublic, body } from "./helpers";
vi.mock("@vis.gl/react-google-maps", () => ({
  useMap: () => null,
  useApiLoadingStatus: () => "LOADED",
  APIProvider: ({ children }: { children: ReactNode }) => <>{children}</>,
  Map: ({
    children,
    defaultCenter,
  }: {
    children: ReactNode;
    defaultCenter: { lat: number; lng: number };
  }) => (
    <div data-testid="map" data-center={JSON.stringify(defaultCenter)}>
      {children}
    </div>
  ),
  AdvancedMarker: ({
    title,
    children,
    onClick,
  }: {
    title: string;
    children: ReactNode;
    onClick: () => void;
  }) => (
    <button aria-label={title} onClick={onClick}>
      {children}
    </button>
  ),
  Pin: ({ background }: { background: string }) => (
    <span style={{ background }} />
  ),
  InfoWindow: ({
    children,
    headerContent,
  }: {
    children: ReactNode;
    headerContent: string;
  }) => <aside aria-label={headerContent}>{children}</aside>,
}));
describe("Google Maps público", () => {
  it("inicia en Bolivia y abre información de un marcador", () => {
    vi.stubEnv("VITE_GOOGLE_MAPS_API_KEY", "clave-unitaria");
    renderPublic(<WaterBodyMap bodies={[body]} />);
    expect(screen.getByTestId("map")).toHaveAttribute(
      "data-center",
      JSON.stringify({ lat: -16.29, lng: -63.59 }),
    );
    fireEvent.click(
      screen.getByRole("button", { name: "Río Piraí · Muy clara" }),
    );
    expect(
      screen.getByRole("complementary", { name: "Río Piraí" }),
    ).toHaveTextContent("Conocer este cuerpo de agua");
  });
  it("conserva consulta accesible cuando no hay clave", () => {
    vi.stubEnv("VITE_GOOGLE_MAPS_API_KEY", "");
    renderPublic(<WaterBodyMap bodies={[body]} />);
    expect(
      screen.getByText("El mapa no está disponible en este momento"),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "Explorar el catálogo" }),
    ).toBeInTheDocument();
  });
});
