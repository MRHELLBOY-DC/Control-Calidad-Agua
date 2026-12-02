import { useState, useEffect, useRef } from "react";
import { NavLink, Link, Outlet, useLocation } from "react-router-dom";
import {
  Droplets,
  ArrowUpRight,
  Menu,
  X,
  Leaf,
  ArrowRight,
} from "lucide-react";
import { enlaceAdministrativo } from "../../utils/format";
const links = [
  ["/", "Inicio"],
  ["/cuerpos-agua", "Cuerpos de agua"],
  ["/mapa", "Mapa interactivo"],
  ["/publicaciones", "Publicaciones"],
  ["/estadisticas", "Estadísticas"],
  ["/acerca", "Acerca del proyecto"],
];
function Brand() {
  return (
    <Link to="/" className="brand" aria-label="AquaControl, inicio">
      <span className="brand-symbol">
        <Droplets size={27} />
      </span>
      <span>
        Aqua<span>Control</span>
        <small>CONOCER PARA CUIDAR</small>
      </span>
    </Link>
  );
}
export function PublicNavbar() {
  const [open, setOpen] = useState(false);
  const panel = useRef<HTMLDivElement>(null),
    opener = useRef<HTMLButtonElement>(null);
  const admin = enlaceAdministrativo();
  const location = useLocation();
  useEffect(() => {
    setOpen(false);
  }, [location.pathname]);
  useEffect(() => {
    if (!open) return;
    const trigger = opener.current;
    panel.current?.querySelector<HTMLElement>("a")?.focus();
    const key = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
      if (e.key === "Tab") {
        const items = Array.from(
          panel.current?.querySelectorAll<HTMLElement>("a,button") || [],
        ).filter((x) => x.offsetParent !== null);
        if (e.shiftKey && document.activeElement === items[0]) {
          e.preventDefault();
          items.at(-1)?.focus();
        } else if (!e.shiftKey && document.activeElement === items.at(-1)) {
          e.preventDefault();
          items[0]?.focus();
        }
      }
    };
    document.addEventListener("keydown", key);
    return () => {
      document.removeEventListener("keydown", key);
      trigger?.focus();
    };
  }, [open]);
  return (
    <>
      <div className="utility-bar">
        <div className="container">
          <span>
            <Leaf size={13} />
            Proyecto universitario de monitoreo ambiental
          </span>
          <span>Datos abiertos para comprender nuestro entorno</span>
        </div>
      </div>
      <header className="public-header">
        <div className="container navbar">
          <Brand />
          <nav className="desktop-nav" aria-label="Navegación principal">
            {links.map(([to, title]) => (
              <NavLink to={to} end={to === "/"} key={to}>
                {title}
              </NavLink>
            ))}
          </nav>
          {admin && (
            <a
              className="admin-link"
              href={admin}
              target="_blank"
              rel="noopener noreferrer"
            >
              Panel administrativo
              <ArrowUpRight size={15} />
            </a>
          )}
          <button
            ref={opener}
            className="mobile-menu icon-button"
            aria-label="Abrir navegación"
            aria-expanded={open}
            onClick={() => setOpen(!open)}
          >
            <Menu />
          </button>
        </div>
      </header>
      {open && (
        <div
          className="mobile-navigation"
          role="dialog"
          aria-modal="true"
          aria-label="Navegación pública"
          ref={panel}
        >
          <div className="mobile-nav-heading">
            <Brand />
            <button
              className="icon-button"
              aria-label="Cerrar navegación"
              onClick={() => setOpen(false)}
            >
              <X />
            </button>
          </div>
          <nav>
            {links.map(([to, title]) => (
              <NavLink
                to={to}
                end={to === "/"}
                key={to}
                onClick={() => setOpen(false)}
              >
                {title}
                <ArrowRight size={17} />
              </NavLink>
            ))}
          </nav>
          {admin && (
            <a href={admin} target="_blank" rel="noopener noreferrer">
              Panel administrativo
              <ArrowUpRight size={17} />
            </a>
          )}
        </div>
      )}
    </>
  );
}
export function PublicFooter() {
  return (
    <footer className="public-footer">
      <div className="container footer-grid">
        <div>
          <Brand />
          <p>
            Sistema de Control de Calidad de Agua.
            <br />
            Información del territorio para una comunidad mejor informada.
          </p>
          <span className="project-tag">
            Proyecto universitario · Identidad provisional
          </span>
        </div>
        <div>
          <h3>Explora el territorio</h3>
          <Link to="/cuerpos-agua">Cuerpos de agua</Link>
          <Link to="/mapa">Mapa interactivo</Link>
          <Link to="/publicaciones">Publicaciones</Link>
        </div>
        <div>
          <h3>Comprende los datos</h3>
          <Link to="/estadisticas">Estadísticas públicas</Link>
          <Link to="/acerca">Acerca del proyecto</Link>
          <p>La turbidez por sí sola no determina la potabilidad del agua.</p>
        </div>
      </div>
      <div className="container footer-bottom">
        <span>
          © {new Date().getFullYear()} AquaControl. Conocer para cuidar.
        </span>
        <span>No es un sistema de certificación sanitaria.</span>
      </div>
    </footer>
  );
}
export default function PublicLayout() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: "instant" });
  }, [pathname]);
  return (
    <>
      <a className="skip-link" href="#contenido">
        Saltar al contenido
      </a>
      <PublicNavbar />
      <main id="contenido" tabIndex={-1}>
        <Outlet />
      </main>
      <PublicFooter />
    </>
  );
}
