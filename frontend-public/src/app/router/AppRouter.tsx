import { usePageMeta } from "../../hooks/usePageMeta";
import { lazy, Suspense } from "react";
import { BrowserRouter, Routes, Route, Link } from "react-router-dom";
import PublicLayout from "../../components/layout/PublicLayout";
import { LoadingSkeleton } from "../../components/shared/feedback";
const Home = lazy(() => import("../../features/inicio/pages/HomePage"));
const Catalog = lazy(
  () => import("../../features/cuerpos-agua/pages/CatalogPage"),
);
const Body = lazy(
  () => import("../../features/cuerpos-agua/pages/BodyDetailPage"),
);
const Map = lazy(() => import("../../features/mapa/pages/MapPage"));
const Publications = lazy(
  () => import("../../features/publicaciones/pages/PublicationsPage"),
);
const Publication = lazy(
  () => import("../../features/publicaciones/pages/PublicationDetailPage"),
);
const Statistics = lazy(
  () => import("../../features/estadisticas/pages/StatisticsPage"),
);
const About = lazy(() => import("../../features/inicio/pages/AboutPage"));
function NotFound() {
  usePageMeta(
    "Página no encontrada",
    "La página solicitada no está disponible. Explora el catálogo público de AquaControl.",
  );
  return (
    <div className="container not-found">
      <span className="eyebrow">404 · AQUACONTROL</span>
      <h1>Esta página no está disponible</h1>
      <p>Explora el catálogo o vuelve al inicio para continuar.</p>
      <Link className="text-link" to="/">
        Volver al inicio
      </Link>
    </div>
  );
}
export function PublicRoutes() {
  return (
    <Suspense
      fallback={
        <div className="container page-space">
          <LoadingSkeleton />
        </div>
      }
    >
      <Routes>
        <Route element={<PublicLayout />}>
          <Route index element={<Home />} />
          <Route path="cuerpos-agua" element={<Catalog />} />
          <Route path="cuerpos-agua/:id" element={<Body />} />
          <Route path="mapa" element={<Map />} />
          <Route path="publicaciones" element={<Publications />} />
          <Route path="publicaciones/:id" element={<Publication />} />
          <Route path="estadisticas" element={<Statistics />} />
          <Route path="acerca" element={<About />} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </Suspense>
  );
}
export default function AppRouter() {
  return (
    <BrowserRouter>
      <PublicRoutes />
    </BrowserRouter>
  );
}
