import { useState } from "react";
import { SearchInput } from "./data";
import { textoBusqueda } from "../../utils/format";
export function MultiSelect({
  label,
  options,
  value,
  onChange,
  error,
}: {
  label: string;
  options: { id: number; label: string; disabled?: boolean }[];
  value: number[];
  onChange: (v: number[]) => void;
  error?: string;
}) {
  const [search, setSearch] = useState("");
  return (
    <fieldset className="multi-select">
      <legend>
        {label} <span>{value.length} seleccionados</span>
      </legend>
      <SearchInput
        value={search}
        onChange={setSearch}
        placeholder={"Buscar en " + label.toLowerCase() + "…"}
      />
      <div className="multi-options">
        {options
          .filter((x) => textoBusqueda(x.label).includes(textoBusqueda(search)))
          .map((x) => (
            <label key={x.id}>
              <input
                type="checkbox"
                checked={value.includes(x.id)}
                disabled={x.disabled && !value.includes(x.id)}
                onChange={(e) =>
                  onChange(
                    e.target.checked
                      ? [...value, x.id]
                      : value.filter((id) => id !== x.id),
                  )
                }
              />
              <span>{x.label}</span>
            </label>
          ))}
        {!options.length && (
          <p className="muted">No hay opciones disponibles.</p>
        )}
      </div>
      {error && (
        <p className="field-error" role="alert">
          {error}
        </p>
      )}
    </fieldset>
  );
}
