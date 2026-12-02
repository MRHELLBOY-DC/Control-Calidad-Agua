import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  LineChart,
  Line,
} from "recharts";
import type { Clasificacion } from "../../types/public";
import { estados, estadosOrden } from "../../utils/status";
import { EmptyState } from "../shared/feedback";
export function StatusDistribution({
  values,
}: {
  values: Record<Clasificacion, number>;
}) {
  const rows = estadosOrden.map((key) => ({
    key,
    name: estados[key].label,
    value: values[key] || 0,
  }));
  return rows.some((x) => x.value) ? (
    <div
      className="stat-chart"
      role="img"
      aria-label={rows.map((r) => r.name + ": " + r.value).join(", ")}
    >
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={rows}
            dataKey="value"
            nameKey="name"
            innerRadius={68}
            outerRadius={100}
            paddingAngle={2}
            stroke="none"
            isAnimationActive={false}
          >
            {rows.map((r) => (
              <Cell key={r.key} fill={estados[r.key].color} />
            ))}
          </Pie>
          <Tooltip />
          <Legend iconSize={9} iconType="circle" />
        </PieChart>
      </ResponsiveContainer>
    </div>
  ) : (
    <EmptyState title="Sin cuerpos de agua registrados" />
  );
}
export function DistributionBars({
  rows,
  label,
  color = "#0284c7",
}: {
  rows: { name: string; value: number }[];
  label: string;
  color?: string;
}) {
  return (
    <div
      className="stat-chart"
      role="img"
      aria-label={
        label + ": " + rows.map((r) => r.name + " " + r.value).join(", ")
      }
    >
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={rows} margin={{ bottom: 10, right: 15 }}>
          <CartesianGrid
            vertical={false}
            strokeDasharray="3 3"
            stroke="#e2e8f0"
          />
          <XAxis dataKey="name" tick={{ fontSize: 11 }} minTickGap={5} />
          <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
          <Tooltip />
          <Bar
            dataKey="value"
            name={label}
            fill={color}
            radius={[5, 5, 0, 0]}
            maxBarSize={48}
            isAnimationActive={false}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
export function PublicationTimeline({
  rows,
}: {
  rows: { month: string; value: number }[];
}) {
  return rows.length ? (
    <div
      className="stat-chart"
      role="img"
      aria-label="Muestreos con publicación vigente por mes de realización"
    >
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={rows} margin={{ bottom: 10, right: 20 }}>
          <CartesianGrid vertical={false} strokeDasharray="3 3" />
          <XAxis dataKey="month" tick={{ fontSize: 11 }} />
          <YAxis allowDecimals={false} />
          <Tooltip />
          <Legend />
          <Line
            dataKey="value"
            name="Análisis vigentes por mes de muestreo"
            stroke="#059669"
            strokeWidth={2.5}
            dot={{ r: 4 }}
            connectNulls={false}
            isAnimationActive={false}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  ) : (
    <EmptyState
      title="Todavía no hay una serie de publicaciones"
      text="Se mostrarán los meses que contienen muestreos publicados vigentes, sin inventar mediciones."
    />
  );
}
