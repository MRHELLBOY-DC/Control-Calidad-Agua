import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "./AuthProvider";
import type { Rol } from "../../../types/api";
import { LoadingSpinner } from "../../../components/shared/feedback";
export function ProtectedRoute() {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) return <LoadingSpinner />;
  return user ? (
    <Outlet />
  ) : (
    <Navigate to="/login" state={{ from: location.pathname }} replace />
  );
}
export function RoleGuard({ roles }: { roles: Rol[] }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingSpinner />;
  return user && roles.includes(user.rol) ? (
    <Outlet />
  ) : (
    <Navigate to="/sin-permiso" replace />
  );
}
