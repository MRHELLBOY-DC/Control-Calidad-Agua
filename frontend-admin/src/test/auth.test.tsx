import { useEffect } from "react";
import { describe, it, expect, vi } from "vitest";
import { screen, fireEvent, waitFor, act } from "@testing-library/react";
import { Route, Routes, useNavigate } from "react-router-dom";
import LoginPage from "../features/auth/pages/LoginPage";
import {
  ProtectedRoute,
  RoleGuard,
} from "../features/auth/components/ProtectedRoute";
import { useAuth } from "../features/auth/components/AuthProvider";
import { session } from "../services/session";
import { api, mensajeError, todas } from "../services/api";
import {
  mockApi,
  renderApp,
  catalogos,
  user,
  tech,
  httpError,
  page,
} from "./helpers";
function Profile() {
  const { user, logout } = useAuth();
  return (
    <>
      <h1>{user?.rol}</h1>
      <button onClick={logout}>Salir</button>
      <button onClick={() => void api.get("/fallo")}>Privado</button>
    </>
  );
}
function RoutesTest({ role = false }: { role?: boolean }) {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/dashboard" element={<Profile />} />
        <Route path="/tecnico/dashboard" element={<Profile />} />
        <Route element={<RoleGuard roles={["ADMINISTRADOR"]} />}>
          <Route path="/admin" element={<h1>Gestión administrativa</h1>} />
        </Route>
      </Route>
      <Route path="/sin-permiso" element={<h1>Sin permiso</h1>} />
      <Route path="/" element={role ? <LoginPage /> : <h1>Inicio</h1>} />
    </Routes>
  );
}
async function login() {
  fireEvent.change(screen.getByLabelText("Correo electrónico"), {
    target: { value: "ana@agua.test" },
  });
  fireEvent.change(screen.getByLabelText("Contraseña"), {
    target: { value: "contraseña-de-prueba" },
  });
  fireEvent.click(screen.getByRole("button", { name: "Iniciar sesión" }));
}
describe("Autenticación y rutas", () => {
  it("valida credenciales requeridas sin consultar el servidor", async () => {
    const calls = mockApi(catalogos);
    renderApp(<LoginPage />, "/login");
    fireEvent.click(screen.getByRole("button", { name: "Iniciar sesión" }));
    expect(
      await screen.findByText("Ingresa un correo válido"),
    ).toBeInTheDocument();
    expect(calls).toHaveLength(0);
  });
  it("muestra y oculta contraseña", () => {
    mockApi(catalogos);
    renderApp(<LoginPage />);
    fireEvent.click(screen.getByLabelText("Mostrar contraseña"));
    expect(screen.getByLabelText("Contraseña")).toHaveAttribute("type", "text");
  });
  it("inicia sesión, consulta /me y limpia caché al salir", async () => {
    const calls = mockApi(catalogos);
    const { client } = renderApp(<RoutesTest />, "/login");
    await login();
    expect(
      await screen.findByRole("heading", { name: "ADMINISTRADOR" }),
    ).toBeInTheDocument();
    expect(calls.map((c) => c.path)).toEqual(["/auth/login", "/auth/me"]);
    expect(session.get()).toBe("jwt-de-prueba");
    client.setQueryData(["datos-privados"], { valor: 1 });
    fireEvent.click(screen.getByText("Salir"));
    await waitFor(() =>
      expect(client.getQueryData(["datos-privados"])).toBeUndefined(),
    );
    expect(session.get()).toBeNull();
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });
  it("protege una ruta sin sesión", async () => {
    mockApi(catalogos);
    renderApp(<RoutesTest />, "/dashboard");
    expect(
      await screen.findByRole("button", { name: "Iniciar sesión" }),
    ).toBeInTheDocument();
  });
  it("redirige al espacio técnico según /me", async () => {
    mockApi((r) => (r.path === "/auth/me" ? tech : catalogos(r)));
    renderApp(<RoutesTest />, "/login");
    await login();
    expect(
      await screen.findByRole("heading", { name: "TECNICO" }),
    ).toBeInTheDocument();
  });
  it("rechaza acceso administrativo al técnico", async () => {
    mockApi((r) => (r.path === "/auth/me" ? tech : catalogos(r)));
    function NavigateAdmin() {
      const navigate = useNavigate();
      return (
        <button onClick={() => navigate("/admin")}>Área administrativa</button>
      );
    }
    renderApp(
      <>
        <NavigateAdmin />
        <RoutesTest />
      </>,
      "/login",
    );
    await login();
    await screen.findByRole("heading", { name: "TECNICO" });
    fireEvent.click(screen.getByText("Área administrativa"));
    expect(
      await screen.findByRole("heading", { name: "Sin permiso" }),
    ).toBeInTheDocument();
  });
  it("vence la sesión por expiresIn y borra los datos privados", async () => {
    vi.useFakeTimers();
    try {
      mockApi((r) =>
        r.path === "/auth/login"
          ? { accessToken: "token-corto", expiresIn: 1, user }
          : catalogos(r),
      );
      let signIn:
        ((email: string, password: string) => Promise<void>) | undefined;
      function Probe() {
        const auth = useAuth();
        useEffect(() => {
          signIn = auth.login;
        }, [auth.login]);
        return <span>{auth.user ? "Activa" : "Sin sesión"}</span>;
      }
      const { client } = renderApp(<Probe />);
      await act(async () => {
        await signIn!("ana@agua.test", "prueba");
      });
      expect(screen.getByText("Activa")).toBeInTheDocument();
      client.setQueryData(["privado"], 123);
      await act(async () => {
        await vi.advanceTimersByTimeAsync(1000);
      });
      expect(screen.getByText("Sin sesión")).toBeInTheDocument();
      expect(client.getQueryData(["privado"])).toBeUndefined();
      expect(session.get()).toBeNull();
    } finally {
      vi.useRealTimers();
    }
  });
  it("muestra error de login del servidor", async () => {
    mockApi((r) => {
      if (r.path === "/auth/login") throw httpError(401);
      return user;
    });
    renderApp(<LoginPage />);
    await login();
    expect(await screen.findByRole("alert")).toHaveTextContent(/credenciales/);
    expect(session.get()).toBeNull();
  });
  it("envía Bearer y elimina sesión ante 401 de un recurso", async () => {
    const calls = mockApi(() => {
      throw httpError(401);
    });
    session.set("token-prueba");
    const invalidate = vi.fn();
    const off = session.subscribe(invalidate);
    await expect(api.get("/privado")).rejects.toThrow();
    expect(session.get()).toBeNull();
    expect(invalidate).toHaveBeenCalledOnce();
    expect(calls[0].authorization).toBe("Bearer token-prueba");
    off();
  });
});
describe("API y exportaciones", () => {
  it.each([400, 401, 403, 404, 409, 500, 503])(
    "traduce HTTP %s a español",
    (status) => {
      expect(mensajeError(httpError(status))).not.toBe("HTTP " + status);
      expect(mensajeError(httpError(status)).length).toBeGreaterThan(15);
    },
  );
  it("recorre todas las páginas para no exportar un reporte parcial", async () => {
    const calls = mockApi((r) =>
      r.params.page === 0
        ? { ...page([{ id: 1 }]), totalPages: 2, totalElements: 2 }
        : page([{ id: 2 }]),
    );
    expect(await todas("/reportes/comunidades")).toEqual([
      { id: 1 },
      { id: 2 },
    ]);
    expect(calls.map((c) => c.params.page)).toEqual([0, 1]);
  });
});
