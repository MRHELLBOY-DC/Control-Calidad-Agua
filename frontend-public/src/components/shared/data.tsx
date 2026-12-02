import type { ReactNode } from "react";
import { ChevronLeft, ChevronRight, Search } from "lucide-react";
import { Button } from "../ui/button";
export function PageHeader({
  eyebrow = "AGUA, TERRITORIO Y COMUNIDAD",
  title,
  description,
  children,
}: {
  eyebrow?: string;
  title: string;
  description: string;
  children?: ReactNode;
}) {
  return (
    <header className="page-heading">
      <span className="eyebrow">{eyebrow}</span>
      <h1>{title}</h1>
      <p>{description}</p>
      {children}
    </header>
  );
}
export function StatisticsCard({
  value,
  label,
  note,
  icon,
}: {
  value: ReactNode;
  label: string;
  note?: string;
  icon: ReactNode;
}) {
  return (
    <article className="statistics-card">
      <div className="statistics-icon">{icon}</div>
      <div>
        <strong>{value}</strong>
        <span>{label}</span>
        {note && <small>{note}</small>}
      </div>
    </article>
  );
}
export function SearchInput({
  value,
  onChange,
}: {
  value: string;
  onChange: (v: string) => void;
}) {
  return (
    <label className="public-search">
      <Search size={19} />
      <input
        type="search"
        value={value}
        placeholder="Busca un río, lago, arroyo o humedal…"
        aria-label="Buscar cuerpos de agua por nombre"
        onChange={(e) => onChange(e.target.value)}
      />
    </label>
  );
}
export function Pagination({
  page,
  size,
  total,
  onChange,
}: {
  page: number;
  size: number;
  total: number;
  onChange: (p: number) => void;
}) {
  const pages = Math.ceil(total / size);
  return (
    <nav className="pagination" aria-label="Paginación">
      <span>
        {total
          ? `${page * size + 1}–${Math.min((page + 1) * size, total)} de ${total} resultados`
          : "0 resultados"}
      </span>
      <div>
        <Button
          variant="outline"
          size="icon"
          aria-label="Página anterior"
          disabled={page === 0}
          onClick={() => onChange(page - 1)}
        >
          <ChevronLeft size={18} />
        </Button>
        <span>
          Página {page + 1} de {Math.max(1, pages)}
        </span>
        <Button
          variant="outline"
          size="icon"
          aria-label="Página siguiente"
          disabled={page + 1 >= pages}
          onClick={() => onChange(page + 1)}
        >
          <ChevronRight size={18} />
        </Button>
      </div>
    </nav>
  );
}
export function SectionHeading({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  action?: ReactNode;
}) {
  return (
    <div className="section-heading">
      <div>
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h2>{title}</h2>
        {description && <p>{description}</p>}
      </div>
      {action}
    </div>
  );
}
