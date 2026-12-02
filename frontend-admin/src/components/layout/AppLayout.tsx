import { useState, useEffect, useRef } from "react";
import { NavLink, Outlet, useLocation } from "react-router-dom";
import {
  LayoutDashboard,
  Users,
  MapPinned,
  Map,
  Landmark,
  Waves,
  CalendarDays,
  FlaskConical,
  Newspaper,
  ChartNoAxesCombined,
  Droplets,
  ChevronLeft,
  Menu,
  LogOut,
  ShieldCheck,
  ChevronRight,
  Plus,
  X,
} from "lucide-react";
import { useAuth } from "../../features/auth/components/AuthProvider";
const adminLinks = [
  { to: "/dashboard", label: "Vista general", icon: LayoutDashboard },
  { to: "/usuarios", label: "Usuarios", icon: Users },
  { to: "/departamentos", label: "Departamentos", icon: Landmark },
  { to: "/municipios", label: "Municipios", icon: Map },
  { to: "/comunidades", label: "Comunidades", icon: MapPinned },
  { to: "/cuerpos-agua", label: "Cuerpos de agua", icon: Waves },
  { to: "/salidas-campo", label: "Salidas de campo", icon: CalendarDays },
  { to: "/muestreos", label: "Muestreos", icon: FlaskConical },
  { to: "/publicaciones", label: "Publicaciones", icon: Newspaper },
  { to: "/reportes", label: "Reportes", icon: ChartNoAxesCombined },
];
const techLinks = [
  { to: "/tecnico/dashboard", label: "Mi actividad", icon: LayoutDashboard },
  {
    to: "/tecnico/salidas-campo",
    label: "Mis salidas de campo",
    icon: CalendarDays,
  },
  { to: "/tecnico/muestreos", label: "Mis muestreos", icon: FlaskConical },
  { to: "/tecnico/muestreos/nuevo", label: "Registrar muestreo", icon: Plus },
];
export default function AppLayout() {
  const aside = useRef<HTMLElement>(null);
  const opener = useRef<HTMLButtonElement>(null);
  const { user, logout } = useAuth();
  const [collapsed, setCollapsed] = useState(false);
  const [mobile, setMobile] = useState(false);
  const location = useLocation();
  const links = user?.rol === "ADMINISTRADOR" ? adminLinks : techLinks;
  const title =
    [...links].reverse().find((x) => location.pathname.startsWith(x.to))
      ?.label || "Detalle";
  useEffect(() => {
    if (!mobile) return;
    const openerElement = opener.current;
    aside.current?.querySelector<HTMLElement>("a,button")?.focus();
    const trap = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setMobile(false);
        return;
      }
      if (e.key !== "Tab") return;
      const items = Array.from(
        aside.current?.querySelectorAll<HTMLElement>(
          "a[href],button:not([disabled])",
        ) || [],
      ).filter((x) => x.offsetParent !== null);
      const first = items[0],
        last = items.at(-1);
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault();
        last?.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first?.focus();
      }
    };
    document.addEventListener("keydown", trap);
    return () => {
      document.removeEventListener("keydown", trap);
      openerElement?.focus();
    };
  }, [mobile]);
  return (
    <div className={"app-shell " + (collapsed ? "sidebar-collapsed" : "")}>
      <a className="skip-link" href="#main-content">
        Saltar al contenido
      </a>
      {mobile && (
        <button
          className="sidebar-scrim"
          aria-label="Cerrar menú"
          onClick={() => setMobile(false)}
        />
      )}
      <aside
        ref={aside}
        className={"sidebar " + (mobile ? "sidebar-open" : "")}
        aria-label="Navegación principal"
      >
        <NavLink to={links[0].to} className="brand">
          <span className="brand-symbol">
            <Droplets size={25} />
          </span>
          <div>
            CALIDAD DEL AGUA<small>MONITOREO AMBIENTAL</small>
          </div>
        </NavLink>
        <button
          className="mobile-close icon-btn"
          onClick={() => setMobile(false)}
          aria-label="Cerrar menú"
        >
          <X />
        </button>
        <div className="workspace-label">
          ESPACIO {user?.rol === "ADMINISTRADOR" ? "ADMINISTRATIVO" : "TÉCNICO"}
        </div>
        <nav>
          {links.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to.endsWith("dashboard") || to.endsWith("muestreos")}
              title={collapsed ? label : undefined}
              onClick={() => setMobile(false)}
              className={({ isActive }) =>
                "nav-link " + (isActive ? "active" : "")
              }
            >
              <Icon size={19} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="environment-card">
            <Waves size={27} />
            <strong>Cuidamos lo que medimos.</strong>
            <span>Información para un mejor futuro del agua.</span>
          </div>
          <button
            className="collapse-button"
            onClick={() => setCollapsed(!collapsed)}
            aria-label={collapsed ? "Expandir menú" : "Contraer menú"}
          >
            <ChevronLeft size={18} />
            <span>Contraer menú</span>
          </button>
        </div>
      </aside>
      <div className="main-shell" inert={mobile}>
        <header className="topbar">
          <div className="breadcrumbs">
            <button
              ref={opener}
              className="mobile-menu icon-btn"
              onClick={() => setMobile(!mobile)}
              aria-label="Abrir menú"
              aria-expanded={mobile}
            >
              <Menu />
            </button>
            <span>Plataforma de monitoreo</span>
            <ChevronRight size={14} />
            <strong>{title}</strong>
          </div>
          <div className="topbar-user">
            <span className="secure-label">
              <ShieldCheck size={15} />
              Sesión segura
            </span>
            <div className="avatar">
              {user?.nombre.slice(0, 1)}
              {user?.apellido.slice(0, 1)}
            </div>
            <div className="user-text">
              <strong>
                {user?.nombre} {user?.apellido}
              </strong>
              <small>
                {user?.rol === "ADMINISTRADOR"
                  ? "Administrador"
                  : "Técnico de campo"}
              </small>
            </div>
            <button
              className="icon-btn logout"
              title="Cerrar sesión"
              aria-label="Cerrar sesión"
              onClick={logout}
            >
              <LogOut size={19} />
            </button>
          </div>
        </header>
        <main id="main-content" className="page-content" tabIndex={-1}>
          <Outlet />
        </main>
        <footer className="app-footer">
          <span>Sistema de Control de Calidad de Agua</span>
          <span>La turbidez no certifica la potabilidad del agua.</span>
        </footer>
      </div>
    </div>
  );
}
