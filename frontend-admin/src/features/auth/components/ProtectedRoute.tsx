import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "./AuthProvider";
import type { Rol } from "../../../types/api";
export function ProtectedRoute() {
  const { user } = useAuth();
  const location = useLocation();
  return user ? (
    <Outlet />
  ) : (
    <Navigate to="/login" state={{ from: location.pathname }} replace />
  );
}
export function RoleGuard({ roles }: { roles: Rol[] }) {
  const { user } = useAuth();
  return user && roles.includes(user.rol) ? (
    <Outlet />
  ) : (
    <Navigate to="/sin-permiso" replace />
  );
}
