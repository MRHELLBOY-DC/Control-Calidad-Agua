import { describe, it, expect } from "vitest";
import { screen, fireEvent, waitFor, within } from "@testing-library/react";
import { Routes, Route, useLocation } from "react-router-dom";
import HomePage from "../features/inicio/pages/HomePage";
import CatalogPage from "../features/cuerpos-agua/pages/CatalogPage";
import BodyDetailPage from "../features/cuerpos-agua/pages/BodyDetailPage";
import PublicationDetailPage from "../features/publicaciones/pages/PublicationDetailPage";
import PublicationsPage from "../features/publicaciones/pages/PublicationsPage";
import StatisticsPage from "../features/estadisticas/pages/StatisticsPage";
import { PublicRoutes } from "../app/router/AppRouter";
import {
  mockApi,
  dataFor,
  renderPublic,
  body,
  detail,
  publication,
  page,
  httpError,
  stats,
} from "./helpers";
function Location() {
  const l = useLocation();
  return <output aria-label="URL actual">{l.pathname + l.search}</output>;
}
describe("Páginas públicas con contratos reales", () => {
  it("renderiza inicio con indicadores de la API", async () => {
    const calls = mockApi(dataFor);
    renderPublic(<HomePage />);
    expect(
      await screen.findByText("Departamentos registrados"),
    ).toBeInTheDocument();
    expect(screen.getByText("23", { exact: true })).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "Explorar cuerpos de agua" }),
    ).toHaveAttribute("href", "/cuerpos-agua");
    expect(
      calls.every((c) => c.method === "GET" && c.path.startsWith("/public/")),
    ).toBe(true);
  });
  it("muestra error de conexión sin inventar estadísticas cero", async () => {
    mockApi((r) => {
      if (r.path === "/public/estadisticas") throw httpError(503);
      return dataFor(r);
    });
    renderPublic(<HomePage />);
    expect(await screen.findByRole("alert")).toHaveTextContent(/temporalmente/);
    expect(
      screen.queryByText("Departamentos registrados"),
    ).not.toBeInTheDocument();
  });
  it("busca por nombre y conserva filtros en la URL", async () => {
    const calls = mockApi(dataFor);
    renderPublic(
      <>
        <Location />
        <CatalogPage />
      </>,
      "/cuerpos-agua",
    );
    await screen.findByText("1 cuerpos de agua encontrados");
    fireEvent.change(screen.getByRole("searchbox"), {
      target: { value: "Piraí" },
    });
    await waitFor(() =>
      expect(
        calls.some(
          (c) =>
            c.path === "/public/cuerpos-agua" && c.params.nombre === "Piraí",
        ),
      ).toBe(true),
    );
    expect(screen.getByLabelText("URL actual")).toHaveTextContent(
      "nombre=Pira",
    );
  });
  it("reinicia municipio y comunidad cuando cambia departamento", async () => {
    const calls = mockApi(dataFor);
    renderPublic(
      <>
        <Location />
        <CatalogPage />
      </>,
      "/cuerpos-agua?departamentoId=1&municipioId=11&comunidadId=111",
    );
    await screen.findByRole("option", { name: "Comunidad del río" });
    fireEvent.change(screen.getByLabelText("Departamento"), {
      target: { value: "2" },
    });
    expect(screen.getByLabelText("Municipio")).toHaveValue("");
    expect(screen.getByLabelText("Comunidad")).toHaveValue("");
    expect(screen.getByLabelText("Comunidad")).toBeDisabled();
    expect(
      await screen.findByRole("option", { name: "Trinidad" }),
    ).toBeInTheDocument();
    expect(screen.getByLabelText("URL actual")).not.toHaveTextContent(
      "municipioId",
    );
    expect(
      calls.some(
        (c) =>
          c.path === "/public/municipios" && c.params.departamentoId === "2",
      ),
    ).toBe(true);
  });
  it("consulta la siguiente página del catálogo", async () => {
    const calls = mockApi((r) =>
      r.path === "/public/cuerpos-agua"
        ? {
            ...page(
              Number(r.params.page) === 1
                ? [{ ...body, id: 10, nombre: "Lago de la página dos" }]
                : Array.from({ length: 9 }, (_, i) => ({
                    ...body,
                    id: i + 1,
                    nombre: "Río " + (i + 1),
                  })),
            ),
            page: Number(r.params.page),
            size: 9,
            totalElements: 10,
            totalPages: 2,
          }
        : dataFor(r),
    );
    renderPublic(
      <>
        <Location />
        <CatalogPage />
      </>,
      "/cuerpos-agua",
    );
    await screen.findByText("10 cuerpos de agua encontrados");
    fireEvent.click(screen.getByRole("button", { name: "Página siguiente" }));
    expect(
      await screen.findByRole("heading", { name: "Lago de la página dos" }),
    ).toBeInTheDocument();
    expect(calls.some((c) => c.params.page === 1)).toBe(true);
    expect(screen.getByLabelText("URL actual")).toHaveTextContent("page=1");
  });
  it("informa un catálogo sin resultados", async () => {
    mockApi((r) => (r.path === "/public/cuerpos-agua" ? page([]) : dataFor(r)));
    renderPublic(<CatalogPage />);
    expect(
      await screen.findByText("No encontramos cuerpos de agua"),
    ).toBeInTheDocument();
  });
  it("muestra detalle y estado sin análisis publicados", async () => {
    mockApi((r) =>
      r.path === "/public/cuerpos-agua/1"
        ? {
            ...detail,
            cuerpo: {
              ...body,
              estado: "SIN_MUESTREOS",
              ultimaPublicacionId: null,
              fechaUltimoMuestreo: null,
            },
            ultimoAnalisis: null,
          }
        : dataFor(r),
    );
    renderPublic(
      <Routes>
        <Route path="/cuerpos-agua/:id" element={<BodyDetailPage />} />
      </Routes>,
      "/cuerpos-agua/1",
    );
    expect(
      await screen.findByText("Aún no hay resultados publicados"),
    ).toBeInTheDocument();
    expect(screen.getByText("Sin muestreos")).toBeInTheDocument();
  });
  it("consulta todo el historial y ofrece tabla complementaria", async () => {
    const calls = mockApi(dataFor);
    renderPublic(
      <Routes>
        <Route path="/cuerpos-agua/:id" element={<BodyDetailPage />} />
      </Routes>,
      "/cuerpos-agua/1?seccion=historial",
    );
    expect(
      await screen.findByText(
        "2 mediciones publicadas incluidas en los gráficos.",
      ),
    ).toBeInTheDocument();
    expect(screen.getByRole("table")).toHaveTextContent("Análisis anterior");
    expect(screen.getAllByRole("img", { name: /Evolución/ })).toHaveLength(2);
    expect(
      calls.some(
        (c) =>
          c.path === "/public/cuerpos-agua/1/historial" &&
          c.params.sort === "fechaMuestreo,asc",
      ),
    ).toBe(true);
  });
  it("acota historial por rango de fechas", async () => {
    const calls = mockApi(dataFor);
    renderPublic(
      <Routes>
        <Route path="/cuerpos-agua/:id" element={<BodyDetailPage />} />
      </Routes>,
      "/cuerpos-agua/1?seccion=historial",
    );
    await screen.findByRole("table");
    fireEvent.change(screen.getByLabelText("Desde"), {
      target: { value: "2026-12-05" },
    });
    await waitFor(() =>
      expect(
        calls.some(
          (c) =>
            c.path.endsWith("/historial") &&
            c.params.fechaInicio === "2026-12-05",
        ),
      ).toBe(true),
    );
  });
  it("consulta galería por el endpoint público autorizado", async () => {
    const calls = mockApi(dataFor);
    renderPublic(
      <Routes>
        <Route path="/cuerpos-agua/:id" element={<BodyDetailPage />} />
      </Routes>,
      "/cuerpos-agua/1?seccion=galeria",
    );
    expect(
      await screen.findByRole("heading", {
        name: "Galería del cuerpo de agua",
      }),
    ).toBeInTheDocument();
    await waitFor(() =>
      expect(
        calls.some((c) => c.path === "/public/cuerpos-agua/1/galeria"),
      ).toBe(true),
    );
  });
  it("renderiza artículo como texto y jamás como HTML arbitrario", async () => {
    mockApi((r) =>
      r.path === "/public/publicaciones/1"
        ? { ...publication, articulo: "<img src=x onerror=alert(1)>" }
        : dataFor(r),
    );
    const { container } = renderPublic(
      <Routes>
        <Route path="/publicaciones/:id" element={<PublicationDetailPage />} />
      </Routes>,
      "/publicaciones/1",
    );
    expect(
      await screen.findByText("<img src=x onerror=alert(1)>"),
    ).toBeInTheDocument();
    expect(container.querySelector('img[src="x"]')).toBeNull();
  });
  it("excluye una publicación retirada incluso con datos previos en caché", async () => {
    mockApi((r) =>
      r.path === "/public/publicaciones/1"
        ? Promise.reject(httpError(404))
        : dataFor(r),
    );
    const { client } = renderPublic(
      <Routes>
        <Route path="/publicaciones/:id" element={<PublicationDetailPage />} />
      </Routes>,
      "/publicaciones/1",
    );
    client.setQueryData(["public", "publicacion", "1"], publication);
    expect(await screen.findByRole("alert")).toHaveTextContent(
      "publicación fue retirada",
    );
    expect(
      screen.queryByText("Mediciones revisadas del río."),
    ).not.toBeInTheDocument();
  });
  it("lista publicaciones sin formularios administrativos", async () => {
    mockApi(dataFor);
    renderPublic(<PublicationsPage />);
    expect(
      await screen.findByRole("heading", { name: publication.titulo }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /Publicar|Aprobar|Eliminar/ }),
    ).toBeNull();
  });
  it("calcula distribuciones con todas las páginas del catálogo", async () => {
    const rows = Array.from({ length: 100 }, (_, i) => ({
      ...body,
      id: i + 1,
    }));
    mockApi((r) =>
      r.path === "/public/cuerpos-agua"
        ? {
            ...page(
              Number(r.params.page) === 0
                ? rows
                : [{ ...body, id: 101, tipo: "HUMEDAL" }],
            ),
            totalElements: 101,
            totalPages: 2,
          }
        : r.path === "/public/estadisticas"
          ? { ...stats, cuerposAgua: 101 }
          : dataFor(r),
    );
    renderPublic(<StatisticsPage />);
    expect(
      await screen.findByText(
        /Distribuciones calculadas sobre los 101 registros/,
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("img", { name: /Río 100.*Humedal 1/ }),
    ).toBeInTheDocument();
  });
  it("navega rutas y no ofrece gestión administrativa", async () => {
    mockApi(dataFor);
    renderPublic(<PublicRoutes />, "/");
    await screen.findByRole("heading", {
      name: "Conoce el estado de nuestros cuerpos de agua.",
    });
    const nav = screen.getByRole("navigation", {
      name: "Navegación principal",
    });
    fireEvent.click(
      within(nav).getByRole("link", { name: "Acerca del proyecto" }),
    );
    expect(
      await screen.findByRole("heading", {
        name: "Conocer el agua para cuidar nuestro entorno",
      }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Usuarios" })).toBeNull();
    expect(screen.queryByRole("button", { name: "Iniciar sesión" })).toBeNull();
  });
  it("presenta página404 para rutas administrativas", async () => {
    mockApi(dataFor);
    renderPublic(<PublicRoutes />, "/usuarios");
    expect(
      await screen.findByRole("heading", {
        name: "Esta página no está disponible",
      }),
    ).toBeInTheDocument();
  });
});
