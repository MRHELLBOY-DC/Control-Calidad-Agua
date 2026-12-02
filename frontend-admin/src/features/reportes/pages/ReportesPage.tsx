import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Download } from "lucide-react";
import { todas } from "../../../services/api";
import type { Filtros, Indicadores, ReporteMedicion } from "../../../types/api";
import {
  PageHeader,
  Panel,
  DataTable,
  Pagination,
  type Column,
} from "../../../components/shared/data";
import { ResourceFilters } from "../../../components/shared/ResourceFilters";
import {
  LoadingSpinner,
  ErrorState,
  EmptyState,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { Bars, DistributionChart } from "../../../components/charts/Charts";
import { ReportHistory } from "../components/ReportHistory";
import { numero, fecha, etiqueta } from "../../../utils/format";
import { descargarCsv, aplanar } from "../../../utils/csv";
type Row = Record<string, unknown>;
const types = [
  "comunidades",
  "cuerpos-agua",
  "turbidez",
  "caudal",
  "salidas-campo",
  "tecnicos",
] as const;
type ReportType = (typeof types)[number];
const titles: Record<ReportType, string> = {
  comunidades: "Por comunidad",
  "cuerpos-agua": "Por cuerpo de agua",
  turbidez: "Turbidez",
  caudal: "Caudal",
  "salidas-campo": "Salidas de campo",
  tecnicos: "Por técnico",
};
function columns(type: ReportType): Column<Row>[] {
  if (type === "comunidades" || type === "cuerpos-agua")
    return [
      {
        key: "dep",
        label: "Departamento",
        render: (r) => String(r.departamento),
      },
      { key: "mun", label: "Municipio", render: (r) => String(r.municipio) },
      { key: "com", label: "Comunidad", render: (r) => String(r.comunidad) },
      ...(type === "cuerpos-agua"
        ? [
            {
              key: "body",
              label: "Cuerpo de agua",
              render: (r: Row) => String(r.cuerpoAgua),
            },
          ]
        : []),
      ...[
        "cuerposAgua",
        "salidasCampo",
        "muestreos",
        "analisisCompletos",
        "aprobados",
        "publicados",
        "promedioTurbidez",
        "promedioCaudal",
        "ultimoMuestreo",
      ].map((k) => ({
        key: k,
        label: (
          {
            cuerposAgua: "Cuerpos",
            salidasCampo: "Salidas",
            muestreos: "Muestreos",
            analisisCompletos: "Completos",
            aprobados: "Aprobados",
            publicados: "Publicados",
            promedioTurbidez: "Promedio NTU",
            promedioCaudal: "Promedio m³/s",
            ultimoMuestreo: "Último muestreo",
          } as Record<string, string>
        )[k],
        render: (r: Row) => {
          const v = (r.indicadores as Indicadores)[k];
          return k === "ultimoMuestreo"
            ? fecha(v as string | null)
            : numero(v as number | null, 6);
        },
      })),
    ];
  if (type === "turbidez" || type === "caudal")
    return [
      { key: "id", label: "Muestreo", render: (r) => "#" + r.muestreoId },
      {
        key: "body",
        label: "Cuerpo de agua",
        render: (r) => String(r.cuerpoAgua),
      },
      { key: "com", label: "Comunidad", render: (r) => String(r.comunidad) },
      { key: "tech", label: "Técnico", render: (r) => String(r.tecnico) },
      {
        key: "fecha",
        label: "Fecha",
        render: (r) => fecha(r.fechaMuestreo as string),
      },
      {
        key: "estado",
        label: "Estado",
        render: (r) => etiqueta(String(r.estado)),
      },
      {
        key: "value",
        label: type === "turbidez" ? "NTU" : "Caudal (m³/s)",
        render: (r) =>
          numero(r[type === "turbidez" ? "ntu" : "caudal"] as number | null, 6),
      },
      {
        key: "clase",
        label: "Clasificación",
        render: (r) =>
          r.clasificacion ? etiqueta(String(r.clasificacion)) : "Sin datos",
      },
      {
        key: "public",
        label: "Publicación vigente",
        render: (r) => (r.publicacionVigente ? "Sí" : "No"),
      },
    ];
  const keys =
    type === "salidas-campo"
      ? [
          "id",
          "descripcion",
          "fechaInicio",
          "fechaFin",
          "estado",
          "tecnicosAsignados",
          "cuerposAsignados",
          "muestreos",
          "aprobados",
          "publicados",
        ]
      : [
          "id",
          "nombre",
          "apellido",
          "estado",
          "salidasAsignadas",
          "muestreos",
          "borradores",
          "pendientesRevision",
          "observados",
          "aprobados",
          "publicados",
        ];
  const names: Record<string, string> = {
    id: "Código",
    descripcion: "Descripción",
    fechaInicio: "Inicio",
    fechaFin: "Fin",
    estado: "Estado",
    tecnicosAsignados: "Técnicos",
    cuerposAsignados: "Cuerpos",
    muestreos: "Muestreos",
    aprobados: "Aprobados",
    publicados: "Publicados",
    nombre: "Nombre",
    apellido: "Apellido",
    salidasAsignadas: "Salidas asignadas",
    borradores: "Borradores",
    pendientesRevision: "Pendientes",
    observados: "Observados",
  };
  return keys.map((k) => ({
    key: k,
    label: names[k],
    render: (r) =>
      k.startsWith("fecha")
        ? fecha(r[k] as string)
        : k === "estado"
          ? etiqueta(String(r[k]))
          : String(r[k] ?? "Sin datos"),
  }));
}
export default function ReportesPage() {
  const [type, setType] = useState<ReportType>("comunidades"),
    [filters, setFilters] = useState<Filtros>({}),
    [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ["reporte-completo", type, filters],
    queryFn: ({ signal }) => todas<Row>("/reportes/" + type, filters, signal),
  });
  const rows = q.data || [];
  const territorial = type === "comunidades" || type === "cuerpos-agua";
  const distribution: Record<string, number> = {};
  if (territorial)
    for (const row of rows)
      for (const [key, value] of Object.entries(
        (row.indicadores as Indicadores).distribucionTurbidez,
      ))
        distribution[key] = (distribution[key] || 0) + value;
  const bars = rows
    .slice(0, 12)
    .map((r) => ({
      name: String(
        territorial
          ? type === "comunidades"
            ? r.comunidad
            : r.cuerpoAgua
          : r.nombre || r.descripcion,
      ),
      value: Number(
        territorial ? (r.indicadores as Indicadores).muestreos : r.muestreos,
      ),
    }));
  return (
    <>
      <PageHeader
        title="Reportes de monitoreo"
        description="Explora los registros del territorio y distingue los análisis registrados de los publicados."
        action={
          <Button
            variant="outline"
            disabled={q.isPending || q.isError || q.isFetching || !rows.length}
            onClick={() =>
              descargarCsv(
                rows.map((r) => aplanar(r)),
                `reporte-${type}.csv`,
              )
            }
          >
            <Download size={17} />
            Exportar {rows.length || ""} registros a CSV
          </Button>
        }
      />
      <div className="report-tabs" role="group" aria-label="Tipo de reporte">
        {types.map((t) => (
          <button
            key={t}
            className={type === t ? "selected" : ""}
            aria-pressed={type === t}
            onClick={() => {
              setType(t);
              setPage(0);
            }}
          >
            {titles[t]}
          </button>
        ))}
      </div>
      <section className="panel">
        <ResourceFilters
          mode="reportes"
          value={filters}
          onChange={(v) => {
            setFilters(v);
            setPage(0);
          }}
        />
        {q.isPending ? (
          <LoadingSpinner text="Consultando todas las páginas del reporte…" />
        ) : q.isError ? (
          <ErrorState error={q.error} retry={() => q.refetch()} />
        ) : !rows.length ? (
          <EmptyState title="Sin datos para estos filtros" />
        ) : (
          <>
            <div className="report-summary">
              <strong>{rows.length} resultados filtrados</strong>
              <span>
                El CSV y los gráficos utilizan todas las páginas descargadas.
              </span>
            </div>
            <DataTable
              rows={rows.slice(page * 10, page * 10 + 10)}
              rowKey={(r) => Number(r.id || r.muestreoId)}
              columns={columns(type)}
            />
            <Pagination page={page} total={rows.length} onChange={setPage} />
          </>
        )}
      </section>
      {!!rows.length &&
        !q.isError &&
        (type === "turbidez" || type === "caudal" ? (
          <Panel title={"Evolución histórica de " + type}>
            <ReportHistory
              rows={rows as unknown as ReporteMedicion[]}
              field={type === "turbidez" ? "ntu" : "caudal"}
            />
            <p className="panel-note">
              Series por cuerpo de agua, ordenadas por realización del muestreo.
              Solo se representan mediciones existentes.
            </p>
          </Panel>
        ) : (
          <div className="dashboard-charts">
            <Panel
              title={
                "Muestreos " + (territorial ? "por territorio" : "por registro")
              }
            >
              <Bars data={bars} />
              <p className="panel-note">
                {rows.length > 12
                  ? "Se representan los primeros 12 resultados."
                  : "Datos del filtro actual."}{" "}
                Consulta el resto en la tabla o exportación completa.
              </p>
            </Panel>
            {territorial && (
              <Panel title="Distribución de turbidez registrada">
                <DistributionChart values={distribution} />
              </Panel>
            )}
          </div>
        ))}
      <p className="page-note">
        Aprobados y publicados son estados actuales diferentes. Los promedios
        sin mediciones se muestran como “Sin datos”, nunca como cero. Los
        conteos de cuerpos corresponden al catálogo territorial; las fechas
        filtran mediciones y salidas que se solapan con el período.
      </p>
    </>
  );
}
