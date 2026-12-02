import {
  ResponsiveContainer,
  LineChart,
  Line,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  Legend,
} from "recharts";
import type { ReporteMedicion } from "../../../types/api";
import { fecha } from "../../../utils/format";
export function ReportHistory({
  rows,
  field,
}: {
  rows: ReporteMedicion[];
  field: "ntu" | "caudal";
}) {
  const bodies = [
    ...new Map(rows.map((r) => [r.cuerpoAguaId, r.cuerpoAgua])).entries(),
  ];
  if (bodies.length > 5)
    return (
      <p className="notice">
        Selecciona hasta cinco cuerpos de agua para ver series históricas
        legibles. La tabla y el CSV incluyen todos los resultados filtrados.
      </p>
    );
  const data = [...rows]
    .sort(
      (a, b) =>
        a.fechaMuestreo.localeCompare(b.fechaMuestreo) ||
        a.muestreoId - b.muestreoId,
    )
    .map((r) => ({
      fecha: fecha(r.fechaMuestreo),
      ["b" + r.cuerpoAguaId]: r[field],
    }));
  const colors = ["#0284c7", "#059669", "#f59e0b", "#8b5cf6", "#64748b"];
  return (
    <div
      className="chart chart-wide"
      role="img"
      aria-label={
        "Evolución histórica de " +
        (field === "ntu" ? "turbidez (NTU)" : "caudal (m³/s)") +
        " por cuerpo de agua"
      }
    >
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={data} margin={{ right: 20, bottom: 10 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} />
          <XAxis dataKey="fecha" tick={{ fontSize: 10 }} />
          <YAxis tick={{ fontSize: 11 }} />
          <Tooltip />
          <Legend />
          {bodies.map(([id, name], i) => (
            <Line
              isAnimationActive={false}
              key={id}
              dataKey={"b" + id}
              name={name}
              stroke={colors[i]}
              strokeWidth={2}
              connectNulls
              dot={{ r: 3 }}
            />
          ))}
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
