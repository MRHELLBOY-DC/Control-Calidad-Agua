import {
  useDepartamentos,
  useMunicipios,
  useComunidades,
  useUsuarios,
  useCuerpos,
} from "../../hooks/useCatalogos";
import { FilterPanel } from "./data";
import { SelectFilter } from "./forms";
import type { Filtros, CuerpoAgua } from "../../types/api";
import { etiqueta } from "../../utils/format";
import { ErrorState } from "./feedback";
export function ResourceFilters({
  value,
  onChange,
  mode,
  tecnico = false,
  assignedBodies = [],
}: {
  value: Filtros;
  onChange: (v: Filtros) => void;
  mode: "salidas" | "muestreos" | "reportes";
  tecnico?: boolean;
  assignedBodies?: CuerpoAgua[];
}) {
  const d = useDepartamentos(!tecnico),
    m = useMunicipios(undefined, !tecnico),
    c = useComunidades(undefined, !tecnico),
    u = useUsuarios(!tecnico),
    b = useCuerpos(!tecnico);
  const set = (k: string, v: string) => {
    const next = { ...value, [k]: v || undefined };
    if (k === "departamentoId") {
      next.municipioId = undefined;
      next.comunidadId = undefined;
      next.cuerpoAguaId = undefined;
    }
    if (k === "municipioId") {
      next.comunidadId = undefined;
      next.cuerpoAguaId = undefined;
    }
    if (k === "comunidadId") next.cuerpoAguaId = undefined;
    onChange(next);
  };
  const state =
    mode === "salidas"
      ? ["PROGRAMADA", "EN_PROGRESO", "FINALIZADA", "CANCELADA"]
      : [
          "BORRADOR",
          "PENDIENTE_REVISION",
          "OBSERVADO",
          "APROBADO",
          "PUBLICADO",
        ];
  const start = mode === "reportes" ? "fechaInicio" : "fechaDesde",
    end = mode === "reportes" ? "fechaFin" : "fechaHasta";
  const bodies = tecnico
    ? assignedBodies
    : (b.data || []).filter(
        (x) =>
          (!value.comunidadId || x.comunidadId === Number(value.comunidadId)) &&
          (!value.municipioId ||
            c.data?.some(
              (y) =>
                y.id === x.comunidadId &&
                y.municipioId === Number(value.municipioId),
            )) &&
          (!value.departamentoId ||
            c.data?.some(
              (y) =>
                y.id === x.comunidadId &&
                m.data?.some(
                  (z) =>
                    z.id === y.municipioId &&
                    z.departamentoId === Number(value.departamentoId),
                ),
            )),
      );
  const error = d.error || m.error || c.error || u.error || b.error;
  return (
    <>
      {error && !tecnico && <ErrorState error={error} />}
      <FilterPanel>
        {!tecnico && (
          <>
            <SelectFilter
              label="Departamento"
              value={value.departamentoId}
              onChange={(v) => set("departamentoId", v)}
            >
              {d.data?.map((x) => (
                <option key={x.id} value={x.id}>
                  {x.nombre}
                </option>
              ))}
            </SelectFilter>
            <SelectFilter
              label="Municipio"
              value={value.municipioId}
              onChange={(v) => set("municipioId", v)}
            >
              {m.data
                ?.filter(
                  (x) =>
                    !value.departamentoId ||
                    x.departamentoId === Number(value.departamentoId),
                )
                .map((x) => (
                  <option key={x.id} value={x.id}>
                    {x.nombre}
                  </option>
                ))}
            </SelectFilter>
            <SelectFilter
              label="Comunidad"
              value={value.comunidadId}
              onChange={(v) => set("comunidadId", v)}
            >
              {c.data
                ?.filter(
                  (x) =>
                    (!value.municipioId ||
                      x.municipioId === Number(value.municipioId)) &&
                    (!value.departamentoId ||
                      m.data?.some(
                        (y) =>
                          y.id === x.municipioId &&
                          y.departamentoId === Number(value.departamentoId),
                      )),
                )
                .map((x) => (
                  <option key={x.id} value={x.id}>
                    {x.nombre}
                  </option>
                ))}
            </SelectFilter>
            <SelectFilter
              label="Técnico"
              value={value.tecnicoId}
              onChange={(v) => set("tecnicoId", v)}
            >
              {u.data
                ?.filter((x) => x.rol === "TECNICO")
                .map((x) => (
                  <option key={x.id} value={x.id}>
                    {x.nombre} {x.apellido}
                  </option>
                ))}
            </SelectFilter>
          </>
        )}
        {(mode !== "salidas" || !tecnico) && (
          <SelectFilter
            label="Cuerpo de agua"
            value={value.cuerpoAguaId}
            onChange={(v) => set("cuerpoAguaId", v)}
          >
            {bodies.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </SelectFilter>
        )}
        <SelectFilter
          label="Estado"
          value={value.estado}
          onChange={(v) => set("estado", v)}
        >
          {state.map((x) => (
            <option key={x} value={x}>
              {etiqueta(x)}
            </option>
          ))}
        </SelectFilter>
        <label className="filter-field">
          <span>Desde</span>
          <input
            type="date"
            value={value[start] || ""}
            onChange={(e) => set(start, e.target.value)}
          />
        </label>
        <label className="filter-field">
          <span>Hasta</span>
          <input
            type="date"
            min={String(value[start] || "")}
            value={value[end] || ""}
            onChange={(e) => set(end, e.target.value)}
          />
        </label>
      </FilterPanel>
    </>
  );
}
