import { estados, estadosOrden } from "../../utils/status";
import type { Clasificacion } from "../../types/public";
export function WaterStatusBadge({ value }: { value: Clasificacion }) {
  const status = estados[value] || estados.SIN_MUESTREOS;
  return (
    <span className={"water-badge status-" + value.toLowerCase()}>
      <span style={{ background: status.color }} />
      {status.label}
    </span>
  );
}
export function WaterQualityScale({ value }: { value: Clasificacion }) {
  return (
    <div className="quality-scale">
      <div
        className="quality-segments"
        aria-label="Escala provisional de turbidez"
      >
        {estadosOrden
          .filter((s) => s !== "SIN_MUESTREOS")
          .map((s) => (
            <div
              key={s}
              className={value === s ? "current" : ""}
              style={{ borderTopColor: estados[s].color }}
            >
              <span>{estados[s].label}</span>
              <small>{estados[s].description}</small>
              {value === s && <strong>Último resultado</strong>}
            </div>
          ))}
      </div>
      <p>
        Rangos provisionales. La clasificación no representa una certificación
        sanitaria.
      </p>
    </div>
  );
}
