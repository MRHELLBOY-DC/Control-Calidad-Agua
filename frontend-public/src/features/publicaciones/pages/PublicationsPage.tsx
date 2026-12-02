import { useSearchParams } from "react-router-dom";
import { usePublicPage } from "../../../hooks/usePublicData";
import { usePageMeta } from "../../../hooks/usePageMeta";
import type { Publicacion } from "../../../types/public";
import { PageHeader, Pagination } from "../../../components/shared/data";
import { PublicationCard } from "../../../components/shared/PublicationCard";
import {
  LoadingSkeleton,
  ErrorState,
  EmptyState,
  DataNotice,
} from "../../../components/shared/feedback";
export default function PublicationsPage() {
  usePageMeta(
    "Publicaciones",
    "Análisis revisados y artículos informativos publicados sobre nuestros cuerpos de agua.",
  );
  const [url, setUrl] = useSearchParams();
  const page = Math.max(0, Number(url.get("page")) || 0);
  const start = url.get("fechaInicio") || "",
    end = url.get("fechaFin") || "";
  const valid = !start || !end || start <= end;
  const sort =
    url.get("sort") === "fechaMuestreo,desc"
      ? "fechaMuestreo,desc"
      : "publicadoEn,desc";
  const q = usePublicPage<Publicacion>(
    "/publicaciones",
    {
      page,
      size: 6,
      sort,
      fechaInicio: start || undefined,
      fechaFin: end || undefined,
    },
    valid,
  );
  const change = (k: string, v: string) =>
    setUrl((prev) => {
      const next = new URLSearchParams(prev);
      if (v) next.set(k, v);
      else next.delete(k);
      if (k !== "page") next.delete("page");
      return next;
    });
  return (
    <div className="container page-space">
      <PageHeader
        title="Conocimiento que se comparte"
        description="Resultados revisados y artículos para comprender el monitoreo de nuestros cuerpos de agua."
      />
      <section
        className="publication-filters"
        aria-label="Filtros de publicaciones"
      >
        <label>
          Muestreos desde
          <input
            type="date"
            value={start}
            onChange={(e) => change("fechaInicio", e.target.value)}
          />
        </label>
        <label>
          Muestreos hasta
          <input
            type="date"
            value={end}
            min={start || undefined}
            onChange={(e) => change("fechaFin", e.target.value)}
          />
        </label>
        <label>
          Ordenar publicaciones
          <select
            aria-label="Ordenar publicaciones"
            value={sort}
            onChange={(e) => change("sort", e.target.value)}
          >
            <option value="publicadoEn,desc">Publicación más reciente</option>
            <option value="fechaMuestreo,desc">Medición más reciente</option>
          </select>
        </label>
      </section>
      {!valid ? (
        <p className="form-error" role="alert">
          La fecha final no puede ser anterior a la inicial.
        </p>
      ) : q.isPending ? (
        <LoadingSkeleton />
      ) : q.isError ? (
        <ErrorState error={q.error} retry={() => q.refetch()} />
      ) : !q.data.content.length ? (
        <EmptyState title="No hay publicaciones vigentes para esta consulta" />
      ) : (
        <>
          <p className="collection-note">
            {q.data.totalElements} publicaciones vigentes
          </p>
          <div className="publication-grid">
            {q.data.content.map((p) => (
              <PublicationCard key={p.id} publication={p} />
            ))}
          </div>
          <Pagination
            page={page}
            size={6}
            total={q.data.totalElements}
            onChange={(v) => change("page", String(v))}
          />
        </>
      )}
      <DataNotice />
    </div>
  );
}
