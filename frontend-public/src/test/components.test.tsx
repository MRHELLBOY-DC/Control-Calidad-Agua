import { describe, it, expect } from "vitest";
import { screen, fireEvent } from "@testing-library/react";
import { WaterStatusBadge } from "../components/shared/WaterStatusBadge";
import { TechnicalResults } from "../components/shared/TechnicalResults";
import { MediaGallery } from "../components/shared/MediaGallery";
import { PublicImage } from "../components/shared/PublicImage";
import { estadosOrden, estados } from "../utils/status";
import { renderPublic, publication, evidence, image, video } from "./helpers";
describe("Información ciudadana y multimedia", () => {
  it.each(estadosOrden)("muestra nombre y color para %s", (value) => {
    renderPublic(<WaterStatusBadge value={value} />);
    expect(screen.getByText(estados[value].label)).toBeInTheDocument();
    expect(
      screen.getByText(estados[value].label).querySelector("span"),
    ).toHaveAttribute("style");
  });
  it("mantiene el cero real y las unidades técnicas", () => {
    renderPublic(<TechnicalResults publication={publication} />);
    expect(screen.getAllByText("0", { exact: false }).length).toBeGreaterThan(
      0,
    );
    expect(screen.getByText("NTU")).toBeInTheDocument();
    expect(screen.getByText("m³/s")).toBeInTheDocument();
    expect(
      screen.getByText(/Estos resultados no certifican/),
    ).toBeInTheDocument();
  });
  it("no transforma ausencia de análisis en mediciones cero", () => {
    const { container } = renderPublic(<TechnicalResults publication={null} />);
    expect(
      screen.getByText("Aún no hay resultados publicados"),
    ).toBeInTheDocument();
    expect(container.querySelector(".result-card")).toBeNull();
  });
  it("navega fotografías ampliadas por teclado", () => {
    const second = { ...evidence, nombreOriginal: "evidencia.png" };
    renderPublic(<MediaGallery files={[image, second]} />);
    fireEvent.click(screen.getByRole("button", { name: "Ampliar rio.png" }));
    expect(screen.getByRole("dialog")).toHaveTextContent("rio.png");
    fireEvent.keyDown(document, { key: "ArrowRight" });
    expect(screen.getByRole("dialog")).toHaveTextContent("evidencia.png");
    fireEvent.click(
      screen.getByRole("button", { name: "Fotografía anterior" }),
    );
    expect(screen.getByRole("dialog")).toHaveTextContent("rio.png");
  });
  it("no solicita ni monta el video antes de la intención de reproducción", () => {
    const { container } = renderPublic(<MediaGallery files={[video]} />);
    expect(container.querySelector("video")).toBeNull();
    fireEvent.click(
      screen.getByRole("button", { name: "Reproducir rio.webm" }),
    );
    const player = container.querySelector("video");
    expect(player).toHaveAttribute(
      "src",
      "/api/public/publicaciones/1/archivos/9/contenido",
    );
    expect(player).toHaveAttribute("preload", "metadata");
  });
  it("muestra alternativa propia y explica la falta de fotografía", () => {
    renderPublic(<PublicImage alt="Río" />);
    expect(screen.getByRole("img")).toHaveAttribute("src", "/paisaje-agua.svg");
    expect(
      screen.getByText("Ilustración · sin fotografía disponible"),
    ).toBeInTheDocument();
  });
  it("explica una galería vacía", () => {
    renderPublic(<MediaGallery files={[]} />);
    expect(
      screen.getByText("Sin contenido multimedia público"),
    ).toBeInTheDocument();
  });
});
