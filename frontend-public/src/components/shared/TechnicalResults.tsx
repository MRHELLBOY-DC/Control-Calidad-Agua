import {
  Droplets,
  Waves,
  Ruler,
  Gauge,
  MoveHorizontal,
  Layers,
} from "lucide-react";
import type { Publicacion } from "../../types/public";
import { fecha, numero } from "../../utils/format";
import { WaterStatusBadge, WaterQualityScale } from "./WaterStatusBadge";
import { EmptyState, DataNotice } from "./feedback";
export function TechnicalResults({
  publication: p,
}: {
  publication: Publicacion | null;
}) {
  if (!p)
    return (
      <EmptyState
        title="Aún no hay resultados publicados"
        text="Este cuerpo de agua está registrado. Sus mediciones aparecerán cuando sean revisadas y publicadas por el equipo."
      />
    );
  return (
    <>
      <div className="result-grid">
        <article className="result-card">
          <span className="result-label">
            <Droplets size={19} />
            Turbidez
          </span>
          <strong>
            {numero(p.turbidez.ntu, 6)} <small>NTU</small>
          </strong>
          <WaterStatusBadge value={p.turbidez.clasificacion} />
          <p>
            Describe cuánto dispersan la luz las partículas presentes en el
            agua. NTU es la unidad utilizada para expresar esta medición.
          </p>
          <span className="measurement-date">
            Medición: {fecha(p.fechaMuestreo)}
          </span>
        </article>
        <article className="result-card flow-result">
          <span className="result-label">
            <Waves size={20} />
            Caudal
          </span>
          <strong>
            {numero(p.caudal.caudal, 6)} <small>m³/s</small>
          </strong>
          <p>
            Volumen de agua que atraviesa una sección por segundo. Un metro
            cúbico equivale a mil litros.
          </p>
          <span className="measurement-date">
            Resultado calculado y validado por el sistema.
          </span>
        </article>
      </div>
      <div className="dimensions-grid">
        {[
          [Ruler, "Ancho", p.caudal.ancho, "m"],
          [Layers, "Profundidad media", p.caudal.profundidadMedia, "m"],
          [Gauge, "Velocidad media", p.caudal.velocidadMedia, "m/s"],
          [MoveHorizontal, "Área transversal", p.caudal.areaTransversal, "m²"],
        ].map(([Icon, label, value, unit]) => {
          const I = Icon as typeof Ruler;
          return (
            <div key={String(label)}>
              <I size={18} />
              <span>{String(label)}</span>
              <strong>
                {numero(value as number, 6)} <small>{String(unit)}</small>
              </strong>
            </div>
          );
        })}
      </div>
      <WaterQualityScale value={p.turbidez.clasificacion} />
      <DataNotice />
    </>
  );
}
