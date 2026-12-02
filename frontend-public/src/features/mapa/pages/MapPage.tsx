import { useUrlFilters } from "../../../hooks/useUrlFilters";
import { useCuerposCompletos } from "../../../hooks/usePublicData";
import { usePageMeta } from "../../../hooks/usePageMeta";
import { WaterBodyMap } from "../../../components/maps/WaterBodyMap";
import { PageHeader } from "../../../components/shared/data";
import { FilterPanel } from "../../../components/shared/FilterPanel";
import {
  LoadingSkeleton,
  ErrorState,
  EmptyState,
  DataNotice,
} from "../../../components/shared/feedback";
import { WaterStatusBadge } from "../../../components/shared/WaterStatusBadge";
import { Link } from "react-router-dom";
import { Button } from "../../../components/ui/button";
export default function MapPage() {
  usePageMeta(
    "Mapa interactivo",
    "Localiza cuerpos de agua y consulta la clasificación de su último muestreo publicado en Bolivia.",
  );
  const { filters, change, reset } = useUrlFilters();
  const params = {
    departamentoId: filters.departamentoId,
    municipioId: filters.municipioId,
    comunidadId: filters.comunidadId,
    tipo: filters.tipo,
    clasificacion: filters.clasificacion,
  };
  const q = useCuerposCompletos(params);
  return (
    <div className="container page-space">
      <PageHeader
        title="El agua en el territorio"
        description="Explora las ubicaciones registradas y selecciona un marcador para conocer sus resultados."
      >
        <Button
          variant="outline"
          disabled={q.isFetching}
          onClick={() => q.refetch()}
        >
          Actualizar puntos
        </Button>
      </PageHeader>
      <FilterPanel
        filters={filters}
        change={change}
        reset={reset}
        showSort={false}
      />
      {q.isPending ? (
        <LoadingSkeleton text="Consultando todas las páginas de los puntos del mapa…" />
      ) : q.isError ? (
        <ErrorState error={q.error} retry={() => q.refetch()} />
      ) : !q.data.length ? (
        <EmptyState
          title="No hay puntos para los filtros seleccionados"
          text="Prueba ampliando el territorio o cambiando la clasificación."
        />
      ) : (
        <>
          <p className="collection-note">
            {q.data.length} cuerpos de agua · Se incluyen todos los resultados
            de estos filtros.{q.isFetching ? " Actualizando puntos…" : ""}
          </p>
          <WaterBodyMap bodies={q.data} large />
          <details className="map-accessible-list">
            <summary>
              Consultar los {q.data.length} puntos en una lista accesible
            </summary>
            <ul>
              {q.data.map((b) => (
                <li key={b.id}>
                  <Link to={"/cuerpos-agua/" + b.id}>
                    {b.nombre} · {b.comunidad.nombre}
                  </Link>
                  <WaterStatusBadge value={b.estado} />
                </li>
              ))}
            </ul>
          </details>
        </>
      )}
      <DataNotice />
    </div>
  );
}
