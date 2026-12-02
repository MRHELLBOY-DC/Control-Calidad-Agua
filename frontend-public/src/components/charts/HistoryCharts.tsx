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
import type { Historico } from "../../types/public";
import { fecha, numero } from "../../utils/format";
function HistoryChart({
  rows,
  field,
  title,
  unit,
  color,
}: {
  rows: Historico[];
  field: "ntu" | "caudal";
  title: string;
  unit: string;
  color: string;
}) {
  return (
    <section className="chart-panel">
      <h3>{title}</h3>
      <p>Fecha de realización del muestreo · {unit}</p>
      <div
        className="history-chart"
        role="img"
        aria-label={
          title +
          "; " +
          rows.length +
          " mediciones. Valores exactos en la tabla histórica."
        }
      >
        <ResponsiveContainer width="100%" height="100%">
          <LineChart
            data={rows}
            margin={{ left: 5, right: 25, top: 10, bottom: 10 }}
          >
            <CartesianGrid
              strokeDasharray="3 3"
              vertical={false}
              stroke="#e2e8f0"
            />
            <XAxis
              dataKey="fechaMuestreo"
              tickFormatter={fecha}
              minTickGap={25}
              tick={{ fontSize: 11 }}
            />
            <YAxis tick={{ fontSize: 11 }} unit={" " + unit} width={80} />
            <Tooltip
              labelFormatter={(v) => fecha(String(v))}
              formatter={(v) => [numero(Number(v), 6) + " " + unit, title]}
            />
            <Legend />
            <Line
              isAnimationActive={false}
              type="linear"
              dataKey={field}
              name={title + " (" + unit + ")"}
              stroke={color}
              strokeWidth={2.5}
              dot={{ r: 4 }}
              connectNulls={false}
            />
          </LineChart>
        </ResponsiveContainer>
      </div>
    </section>
  );
}
export function TurbidityChart({ rows }: { rows: Historico[] }) {
  return (
    <HistoryChart
      rows={rows}
      field="ntu"
      title="Evolución de turbidez"
      unit="NTU"
      color="#0284c7"
    />
  );
}
export function FlowChart({ rows }: { rows: Historico[] }) {
  return (
    <HistoryChart
      rows={rows}
      field="caudal"
      title="Evolución del caudal"
      unit="m³/s"
      color="#059669"
    />
  );
}
