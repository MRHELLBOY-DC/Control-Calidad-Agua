import { describe, it, expect } from "vitest";
import { clasificar, calcularCaudal, editable } from "../utils/mediciones";
import { cuerpoSchema } from "../features/cuerpos-agua/schemas/cuerpo";
import { salidaSchema } from "../features/salidas-campo/schemas/salida";
import {
  muestreoSchema,
  payloadMuestreo,
} from "../features/muestreos/schemas/muestreo";
import { publicacionSchema } from "../features/publicaciones/schemas/publicacion";
import { validarArchivo } from "../components/shared/FileUploader";
import { csvValue, crearCsv } from "../utils/csv";
describe("Previsualización de mediciones", () => {
  it.each([
    [0, "MUY_CLARA"],
    [0.9, "MUY_CLARA"],
    [1, "CLARA"],
    [4.9, "CLARA"],
    [5, "LIGERAMENTE_TURBIA"],
    [9.9, "LIGERAMENTE_TURBIA"],
    [10, "TURBIA"],
    [50, "TURBIA"],
    [50.1, "MUY_TURBIA"],
  ] as const)("clasifica %s NTU", (n, c) => expect(clasificar(n)).toBe(c));
  it("rechaza mediciones no numéricas o negativas", () => {
    expect(clasificar(-1)).toBeNull();
    expect(clasificar(NaN)).toBeNull();
  });
  it("calcula área y caudal del ejemplo del docente", () =>
    expect(calcularCaudal(5, 1.5, 0.8)).toEqual({
      areaTransversal: 7.5,
      caudal: 6,
    }));
  it("permite velocidad cero y rechaza dimensiones inválidas", () => {
    expect(calcularCaudal(5, 1, 0)?.caudal).toBe(0);
    expect(calcularCaudal(0, 1, 1)).toBeNull();
    expect(calcularCaudal(1, -1, 1)).toBeNull();
    expect(calcularCaudal(1, 1, -1)).toBeNull();
  });
  it("solo habilita borradores y observados", () => {
    expect(editable("BORRADOR")).toBe(true);
    expect(editable("OBSERVADO")).toBe(true);
    expect(editable("APROBADO")).toBe(false);
  });
});
describe("Validaciones y contratos", () => {
  const body = {
    nombre: "Río",
    descripcion: "Monitoreo",
    tipo: "RIO",
    latitud: -17.7,
    longitud: -63.1,
    comunidadId: 1,
  };
  it("valida fronteras de coordenadas", () => {
    expect(
      cuerpoSchema.safeParse({ ...body, latitud: 90, longitud: -180 }).success,
    ).toBe(true);
    expect(cuerpoSchema.safeParse({ ...body, latitud: 90.1 }).success).toBe(
      false,
    );
  });
  it("rechaza fechas y asignaciones vacías en salidas", () => {
    expect(
      salidaSchema.safeParse({
        descripcion: "Salida",
        fechaInicio: "2026-12-08",
        fechaFin: "2026-12-05",
        tecnicosIds: [2],
        cuerposAguaIds: [1],
      }).success,
    ).toBe(false);
    expect(
      salidaSchema.safeParse({
        descripcion: "Salida",
        fechaInicio: "2026-12-05",
        fechaFin: "2026-12-08",
        tecnicosIds: [],
        cuerposAguaIds: [1],
      }).success,
    ).toBe(false);
  });
  it("serializa borrador incompleto y no envía resultados calculados", () => {
    const v = muestreoSchema.parse({
      salidaCampoId: 1,
      cuerpoAguaId: 2,
      fechaMuestreo: "2026-12-05T10:30",
      observaciones: "",
      ntu: "",
      ancho: "",
      profundidadMedia: "",
      velocidadMedia: "",
    });
    expect(payloadMuestreo(v)).toEqual({
      salidaCampoId: 1,
      cuerpoAguaId: 2,
      fechaMuestreo: "2026-12-05T10:30:00",
      observaciones: "",
      turbidez: null,
      caudal: null,
    });
  });
  it("no envía análisis de caudal parcial", () =>
    expect(
      muestreoSchema.safeParse({
        salidaCampoId: 1,
        cuerpoAguaId: 2,
        fechaMuestreo: "2026-12-05T10:30",
        observaciones: "",
        ntu: 0,
        ancho: 5,
        profundidadMedia: "",
        velocidadMedia: 1,
      }).success,
    ).toBe(false));
  it("permite artículo vacío y rechaza HTML", () => {
    expect(
      publicacionSchema.safeParse({
        muestreoId: 1,
        titulo: "Monitoreo",
        articulo: "",
      }).success,
    ).toBe(true);
    expect(
      publicacionSchema.safeParse({
        muestreoId: 1,
        titulo: "Monitoreo",
        articulo: "<script>alert(1)</script>",
      }).success,
    ).toBe(false);
  });
  it("valida archivos vacíos, formato y tamaño", () => {
    expect(
      validarArchivo(new File([], "rio.png", { type: "image/png" })),
    ).toMatch(/vacíos/);
    expect(
      validarArchivo(new File(["html"], "rio.svg", { type: "image/svg+xml" })),
    ).toMatch(/Formato/);
    const big = new File(["x"], "rio.mp4", { type: "video/mp4" });
    Object.defineProperty(big, "size", { value: 104857601 });
    expect(validarArchivo(big)).toMatch(/límite/);
    expect(
      validarArchivo(new File(["png"], "rio.png", { type: "image/png" })),
    ).toBeNull();
  });
  it("exporta valores ausentes vacíos y neutraliza fórmulas CSV", () => {
    expect(csvValue(null)).toBe('""');
    expect(csvValue("=SUM(A1)")).toBe(`"'=SUM(A1)"`);
    expect(crearCsv([{ a: 'á, "b"', v: null }])).toContain('"á, ""b"""');
  });
});
