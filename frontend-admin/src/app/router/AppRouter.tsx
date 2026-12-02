import { lazy, Suspense } from "react";
import { BrowserRouter, Routes, Route, Navigate, Link } from "react-router-dom";
import {
  ProtectedRoute,
  RoleGuard,
} from "../../features/auth/components/ProtectedRoute";
import { LoadingSpinner } from "../../components/shared/feedback";
import { PageHeader } from "../../components/shared/data";
const Layout = lazy(() => import("../../components/layout/AppLayout"));
const Login = lazy(() => import("../../features/auth/pages/LoginPage"));
const Dashboard = lazy(
  () => import("../../features/dashboard/pages/DashboardPage"),
);
const Usuarios = lazy(
  () => import("../../features/usuarios/pages/UsuariosPage"),
);
const Departamentos = lazy(
  () => import("../../features/departamentos/pages/DepartamentosPage"),
);
const Municipios = lazy(
  () => import("../../features/municipios/pages/MunicipiosPage"),
);
const Comunidades = lazy(
  () => import("../../features/comunidades/pages/ComunidadesPage"),
);
const Cuerpos = lazy(
  () => import("../../features/cuerpos-agua/pages/CuerposPage"),
);
const CuerpoDetail = lazy(
  () => import("../../features/cuerpos-agua/pages/CuerpoDetailPage"),
);
const Salidas = lazy(
  () => import("../../features/salidas-campo/pages/SalidasPage"),
);
const SalidaForm = lazy(
  () => import("../../features/salidas-campo/pages/SalidaFormPage"),
);
const SalidaDetail = lazy(
  () => import("../../features/salidas-campo/pages/SalidaDetailPage"),
);
const Muestreos = lazy(
  () => import("../../features/muestreos/pages/MuestreosPage"),
);
const MuestreoForm = lazy(
  () => import("../../features/muestreos/pages/MuestreoFormPage"),
);
const MuestreoDetail = lazy(
  () => import("../../features/muestreos/pages/MuestreoDetailPage"),
);
const Publicaciones = lazy(
  () => import("../../features/publicaciones/pages/PublicacionesPage"),
);
const Reportes = lazy(
  () => import("../../features/reportes/pages/ReportesPage"),
);
export function AppRoutes() {
  return (
    <Suspense fallback={<LoadingSpinner />}>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route element={<ProtectedRoute />}>
          <Route element={<Layout />}>
            <Route path="/" element={<Navigate to="/login" replace />} />
            <Route
              path="/sin-permiso"
              element={
                <>
                  <PageHeader
                    title="Acceso no autorizado"
                    description="Tu rol no tiene permiso para esta pantalla."
                  />
                  <Link to="/login" className="text-link">
                    Volver a mi espacio
                  </Link>
                </>
              }
            />
            <Route element={<RoleGuard roles={["ADMINISTRADOR"]} />}>
              <Route path="/dashboard" element={<Dashboard />} />
              <Route path="/usuarios" element={<Usuarios />} />
              <Route path="/departamentos" element={<Departamentos />} />
              <Route path="/municipios" element={<Municipios />} />
              <Route path="/comunidades" element={<Comunidades />} />
              <Route path="/cuerpos-agua" element={<Cuerpos />} />
              <Route path="/cuerpos-agua/:id" element={<CuerpoDetail />} />
              <Route path="/salidas-campo" element={<Salidas />} />
              <Route path="/salidas-campo/nueva" element={<SalidaForm />} />
              <Route
                path="/salidas-campo/:id/editar"
                element={<SalidaForm />}
              />
              <Route path="/salidas-campo/:id" element={<SalidaDetail />} />
              <Route path="/muestreos" element={<Muestreos />} />
              <Route path="/muestreos/:id" element={<MuestreoDetail />} />
              <Route path="/publicaciones" element={<Publicaciones />} />
              <Route path="/reportes" element={<Reportes />} />
            </Route>
            <Route element={<RoleGuard roles={["TECNICO"]} />}>
              <Route path="/tecnico/dashboard" element={<Dashboard />} />
              <Route path="/tecnico/salidas-campo" element={<Salidas />} />
              <Route
                path="/tecnico/salidas-campo/:id"
                element={<SalidaDetail />}
              />
              <Route path="/tecnico/muestreos" element={<Muestreos />} />
              <Route
                path="/tecnico/muestreos/nuevo"
                element={<MuestreoForm />}
              />
              <Route
                path="/tecnico/muestreos/:id/editar"
                element={<MuestreoForm />}
              />
              <Route
                path="/tecnico/muestreos/:id"
                element={<MuestreoDetail />}
              />
            </Route>
            <Route
              path="*"
              element={
                <>
                  <PageHeader
                    title="Página no encontrada"
                    description="La ruta solicitada no está disponible."
                  />
                  <Link to="/login">Volver a mi espacio</Link>
                </>
              }
            />
          </Route>
        </Route>
      </Routes>
    </Suspense>
  );
}
export default function AppRouter() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}
