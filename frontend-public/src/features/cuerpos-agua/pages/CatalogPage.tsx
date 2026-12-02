import { useState, useEffect } from "react";
import { useUrlFilters } from "../../../hooks/useUrlFilters";
import { usePublicPage } from "../../../hooks/usePublicData";
import { usePageMeta } from "../../../hooks/usePageMeta";
import type { CuerpoAgua } from "../../../types/public";
import {
  PageHeader,
  SearchInput,
  Pagination,
} from "../../../components/shared/data";
import { FilterPanel } from "../../../components/shared/FilterPanel";
import { WaterBodyGrid } from "../../../components/shared/WaterBodyCard";
import {
  LoadingSkeleton,
  ErrorState,
  DataNotice,
} from "../../../components/shared/feedback";
export default function CatalogPage() {
  usePageMeta(
    "Cuerpos de agua",
    "Catálogo público de ríos, arroyos, lagos y humedales, con filtros por ubicación, tipo y turbidez.",
  );
  const { filters, change, reset } = useUrlFilters();
  const [name, setName] = useState(filters.nombre);
  useEffect(() => {
    const timer = setTimeout(() => setName(filters.nombre), 300);
    return () => clearTimeout(timer);
  }, [filters.nombre]);
  const params = {
    ...filters,
    nombre: name,
    size: 9,
    sort: filters.sort || "nombre,asc",
  };
  const q = usePublicPage<CuerpoAgua>("/cuerpos-agua", params);
  return (
    <div className="container page-space">
      <PageHeader
        title="Cuerpos de agua"
        description="Explora el territorio y conoce las mediciones que han sido revisadas y publicadas."
      />
      <SearchInput
        value={String(filters.nombre || "")}
        onChange={(v) => change("nombre", v)}
      />
      <FilterPanel filters={filters} change={change} reset={reset} />
      {q.isPending ? (
        <LoadingSkeleton />
      ) : q.isError ? (
        <ErrorState error={q.error} retry={() => q.refetch()} />
      ) : (
        <>
          <div className="results-heading">
            <span>{q.data.totalElements} cuerpos de agua encontrados</span>
            {q.isFetching && (
              <small role="status">Actualizando resultados…</small>
            )}
          </div>
          <WaterBodyGrid bodies={q.data.content} />
          <Pagination
            page={Number(filters.page)}
            size={9}
            total={q.data.totalElements}
            onChange={(p) => change("page", String(p))}
          />
        </>
      )}
      <DataNotice />
    </div>
  );
}
