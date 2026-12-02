import {
  useDepartamentos,
  useMunicipios,
  useComunidades,
} from "../../hooks/useCatalogos";
import { ErrorState } from "./feedback";
import { Field } from "./forms";
export interface Ubicacion {
  departamentoId: number;
  municipioId: number;
  comunidadId: number;
}
export function LocalidadSelects({
  value,
  onChange,
  level = "comunidad",
}: {
  value: Ubicacion;
  onChange: (v: Ubicacion) => void;
  level?: "departamento" | "municipio" | "comunidad";
}) {
  const d = useDepartamentos();
  const m = useMunicipios(
    value.departamentoId || undefined,
    !!value.departamentoId && level !== "departamento",
  );
  const c = useComunidades(
    value.municipioId || undefined,
    !!value.municipioId && level === "comunidad",
  );
  const error = d.error || m.error || c.error;
  return (
    <>
      {error && <ErrorState error={error} />}
      <Field label="Departamento">
        <select
          value={value.departamentoId || ""}
          disabled={d.isLoading}
          onChange={(e) =>
            onChange({
              departamentoId: Number(e.target.value),
              municipioId: 0,
              comunidadId: 0,
            })
          }
        >
          <option value="">Selecciona un departamento</option>
          {d.data?.map((x) => (
            <option key={x.id} value={x.id}>
              {x.nombre}
            </option>
          ))}
        </select>
      </Field>
      {level !== "departamento" && (
        <Field label="Municipio">
          <select
            value={value.municipioId || ""}
            disabled={!value.departamentoId || m.isLoading}
            onChange={(e) =>
              onChange({
                ...value,
                municipioId: Number(e.target.value),
                comunidadId: 0,
              })
            }
          >
            <option value="">Selecciona un municipio</option>
            {m.data?.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </select>
        </Field>
      )}
      {level === "comunidad" && (
        <Field label="Comunidad">
          <select
            value={value.comunidadId || ""}
            disabled={!value.municipioId || c.isLoading}
            onChange={(e) =>
              onChange({ ...value, comunidadId: Number(e.target.value) })
            }
          >
            <option value="">Selecciona una comunidad</option>
            {c.data?.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </select>
        </Field>
      )}
    </>
  );
}
