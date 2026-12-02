import { useLocalidades } from "../../hooks/usePublicData";
import type { Parametros } from "../../types/public";
import { estados, estadosOrden } from "../../utils/status";
import { tipoNombre } from "../../utils/format";
import { Button } from "../ui/button";
import { ErrorState } from "./feedback";
export function FilterPanel({
  filters,
  change,
  reset,
  showSort = true,
}: {
  filters: Parametros;
  change: (key: string, value: string) => void;
  reset: () => void;
  showSort?: boolean;
}) {
  const d = useLocalidades("departamentos"),
    m = useLocalidades(
      "municipios",
      { departamentoId: filters.departamentoId },
      !!filters.departamentoId,
    ),
    c = useLocalidades(
      "comunidades",
      { municipioId: filters.municipioId },
      !!filters.municipioId,
    );
  const error = d.error || m.error || c.error;
  return (
    <section className="filter-panel" aria-label="Filtros de cuerpos de agua">
      {error && <ErrorState error={error} />}
      <div className="filter-grid">
        <label>
          Departamento
          <select
            aria-label="Departamento"
            value={filters.departamentoId || ""}
            onChange={(e) => change("departamentoId", e.target.value)}
            disabled={d.isPending}
          >
            <option value="">Todos los departamentos</option>
            {d.data?.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </select>
        </label>
        <label>
          Municipio
          <select
            aria-label="Municipio"
            value={filters.municipioId || ""}
            onChange={(e) => change("municipioId", e.target.value)}
            disabled={!filters.departamentoId || m.isPending}
          >
            <option value="">Todos los municipios</option>
            {m.data?.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </select>
        </label>
        <label>
          Comunidad
          <select
            aria-label="Comunidad"
            value={filters.comunidadId || ""}
            onChange={(e) => change("comunidadId", e.target.value)}
            disabled={!filters.municipioId || c.isPending}
          >
            <option value="">Todas las comunidades</option>
            {c.data?.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </select>
        </label>
        <label>
          Tipo de cuerpo de agua
          <select
            aria-label="Tipo de cuerpo de agua"
            value={filters.tipo || ""}
            onChange={(e) => change("tipo", e.target.value)}
          >
            <option value="">Todos los tipos</option>
            {Object.entries(tipoNombre).map(([key, name]) => (
              <option key={key} value={key}>
                {name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Clasificación de turbidez
          <select
            aria-label="Clasificación de turbidez"
            value={filters.clasificacion || ""}
            onChange={(e) => change("clasificacion", e.target.value)}
          >
            <option value="">Todas las clasificaciones</option>
            {estadosOrden.map((key) => (
              <option key={key} value={key}>
                {estados[key].label}
              </option>
            ))}
          </select>
        </label>
        {showSort && (
          <label>
            Ordenar por
            <select
              aria-label="Ordenar por"
              value={filters.sort || "nombre,asc"}
              onChange={(e) => change("sort", e.target.value)}
            >
              <option value="nombre,asc">Nombre: A–Z</option>
              <option value="nombre,desc">Nombre: Z–A</option>
              <option value="fechaUltimoMuestreo,desc">
                Medición más reciente
              </option>
              <option value="tipo,asc">Tipo</option>
            </select>
          </label>
        )}
      </div>
      <div className="filter-bottom">
        <small>
          La clasificación se basa en el último muestreo publicado vigente.
        </small>
        <Button variant="ghost" size="sm" onClick={reset}>
          Limpiar filtros
        </Button>
      </div>
    </section>
  );
}
