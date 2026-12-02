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
import { EmptyState } from "../shared/feedback";
import { etiqueta } from "../../utils/format";
const colors: Record<string, string> = {
  MUY_CLARA: "#38bdf8",
  CLARA: "#0284c7",
  LIGERAMENTE_TURBIA: "#059669",
  TURBIA: "#d97706",
  MUY_TURBIA: "#92400e",
  SIN_MUESTREOS: "#94a3b8",
};
export function DistributionChart({
  values,
}: {
  values: Record<string, number>;
}) {
  const data = Object.keys(colors)
    .filter((key) => key in values)
    .map((key) => ({ key, name: etiqueta(key), value: values[key] }));
  return !data.some((x) => x.value) ? (
    <EmptyState title="Sin datos de distribución" />
  ) : (
    <div
      className="chart"
      role="img"
      aria-label={data.map((d) => `${d.name}: ${d.value}`).join(", ")}
    >
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            isAnimationActive={false}
            data={data}
            dataKey="value"
            nameKey="name"
            innerRadius={62}
            outerRadius={90}
            paddingAngle={3}
            stroke="none"
          >
            {data.map((d) => (
              <Cell key={d.key} fill={colors[d.key]} />
            ))}
          </Pie>
          <Tooltip />
          <Legend iconType="circle" iconSize={8} />
        </PieChart>
      </ResponsiveContainer>
    </div>
  );
}
export function Bars({
  data,
  dataKey = "value",
  nameKey = "name",
  label = "Cantidad",
}: {
  data: Record<string, string | number | null>[];
  dataKey?: string;
  nameKey?: string;
  label?: string;
}) {
  return (
    <div
      className="chart"
      role="img"
      aria-label={
        label +
        ": " +
        data.map((d) => `${d[nameKey]} ${d[dataKey] ?? "sin dato"}`).join(", ")
      }
    >
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ left: 0, right: 16, bottom: 10 }}>
          <CartesianGrid
            strokeDasharray="3 3"
            vertical={false}
            stroke="#e2e8f0"
          />
          <XAxis
            dataKey={nameKey}
            tick={{ fontSize: 11 }}
            axisLine={false}
            tickLine={false}
          />
          <YAxis
            allowDecimals={false}
            tick={{ fontSize: 11 }}
            axisLine={false}
            tickLine={false}
          />
          <Tooltip />
          <Bar
            isAnimationActive={false}
            dataKey={dataKey}
            name={label}
            fill="#0284C7"
            radius={[5, 5, 0, 0]}
            maxBarSize={45}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
export function HistoryChart({
  data,
  valueKey,
  label,
}: {
  data: Record<string, string | number | null>[];
  valueKey: string;
  label: string;
}) {
  return (
    <div
      className="chart"
      role="img"
      aria-label={label + "; los valores ausentes no se interpolan"}
    >
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={data} margin={{ right: 20, left: 0, bottom: 10 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} />
          <XAxis dataKey="fecha" tick={{ fontSize: 10 }} />
          <YAxis tick={{ fontSize: 11 }} />
          <Tooltip />
          <Line
            isAnimationActive={false}
            dataKey={valueKey}
            name={label}
            stroke="#059669"
            strokeWidth={2}
            dot={{ r: 3 }}
            connectNulls={false}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
