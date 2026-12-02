import type { ReactNode } from "react";
import {
  ChevronLeft,
  ChevronRight,
  Search,
  SlidersHorizontal,
  ArrowUpRight,
} from "lucide-react";
import { Link } from "react-router-dom";
import { Button } from "../ui/button";
import { EmptyState } from "./feedback";
import { etiqueta } from "../../utils/format";
export function PageHeader({
  eyebrow = "GESTIÓN AMBIENTAL",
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
    <header className="page-header">
      <div>
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        {description && <p className="subtitle">{description}</p>}
      </div>
      {action && <div className="header-actions">{action}</div>}
    </header>
  );
}
export function StatCard({
  label,
  value,
  icon,
  note,
  accent = "blue",
}: {
  label: string;
  value: ReactNode;
  icon: ReactNode;
  note?: string;
  accent?: string;
}) {
  return (
    <article className="stat-card">
      <div className="stat-top">
        <span>{label}</span>
        <span className={"stat-icon " + accent}>{icon}</span>
      </div>
      <strong>{value}</strong>
      {note && <small>{note}</small>}
    </article>
  );
}
export function StatusBadge({ value }: { value: string }) {
  return (
    <span className={"badge badge-" + value.toLowerCase()}>
      <span className="status-dot" />
      {etiqueta(value)}
    </span>
  );
}
export function SearchInput({
  value,
  onChange,
  placeholder = "Buscar por nombre…",
}: {
  value: string;
  onChange: (v: string) => void;
  placeholder?: string;
}) {
  return (
    <div className="search-input">
      <Search size={18} />
      <input
        aria-label={placeholder}
        placeholder={placeholder}
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
    </div>
  );
}
export function FilterPanel({ children }: { children: ReactNode }) {
  return (
    <section className="filter-panel" aria-label="Filtros">
      <span className="filter-label">
        <SlidersHorizontal size={17} />
        Filtros
      </span>
      <div className="filter-fields">{children}</div>
    </section>
  );
}
export interface Column<T> {
  key: string;
  label: string;
  render: (row: T) => ReactNode;
}
export function DataTable<T>({
  columns,
  rows,
  rowKey,
}: {
  columns: Column<T>[];
  rows: T[];
  rowKey: (r: T) => string | number;
}) {
  return rows.length === 0 ? (
    <EmptyState />
  ) : (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c.key} scope="col">
                {c.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={rowKey(r)}>
              {columns.map((c) => (
                <td key={c.key}>{c.render(r)}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
export function Pagination({
  page,
  total,
  size = 10,
  onChange,
}: {
  page: number;
  total: number;
  size?: number;
  onChange: (p: number) => void;
}) {
  const pages = Math.ceil(total / size);
  return (
    <div className="pagination">
      <span>
        {total
          ? `${page * size + 1}–${Math.min((page + 1) * size, total)} de ${total} registros`
          : "0 registros"}
      </span>
      <div>
        <Button
          size="icon"
          variant="outline"
          aria-label="Página anterior"
          disabled={page === 0}
          onClick={() => onChange(page - 1)}
        >
          <ChevronLeft size={17} />
        </Button>
        <span>
          Página {page + 1} de {Math.max(1, pages)}
        </span>
        <Button
          size="icon"
          variant="outline"
          aria-label="Página siguiente"
          disabled={page + 1 >= pages}
          onClick={() => onChange(page + 1)}
        >
          <ChevronRight size={17} />
        </Button>
      </div>
    </div>
  );
}
export function DetailLink({
  to,
  children = "Ver detalle",
}: {
  to: string;
  children?: ReactNode;
}) {
  return (
    <Link className="text-link" to={to}>
      {children}
      <ArrowUpRight size={14} />
    </Link>
  );
}
export function Panel({
  title,
  children,
  action,
}: {
  title: string;
  children: ReactNode;
  action?: ReactNode;
}) {
  return (
    <section className="panel">
      <div className="panel-heading">
        <h2>{title}</h2>
        {action}
      </div>
      {children}
    </section>
  );
}
