import { MapPinned, Users, Waves, FlaskConical } from "lucide-react";
import {
  useEstadisticas,
  useCuerposCompletos,
  usePublicCollection,
} from "../../../hooks/usePublicData";
import { Button } from "../../../components/ui/button";
import { usePageMeta } from "../../../hooks/usePageMeta";
import type { Publicacion } from "../../../types/public";
import { tipoNombre, numero } from "../../../utils/format";
import {
  PageHeader,
  StatisticsCard,
  SectionHeading,
} from "../../../components/shared/data";
import {
  StatusDistribution,
  DistributionBars,
  PublicationTimeline,
} from "../../../components/charts/StatisticsCharts";
import {
  LoadingSkeleton,
  ErrorState,
  DataNotice,
} from "../../../components/shared/feedback";
export default function StatisticsPage() {
  usePageMeta(
    "Estadísticas públicas",
    "Indicadores respaldados por el catálogo completo y los análisis publicados vigentes del sistema.",
  );
  const stats = useEstadisticas(),
    bodies = useCuerposCompletos(),
    pubs = usePublicCollection<Publicacion>("/publicaciones", {
      sort: "fechaMuestreo,asc",
    });
  const typeMap = new Map<string, number>(),
    geoMap = new Map<string, number>(),
    timeMap = new Map<string, number>();
  bodies.data?.forEach((b) => {
    typeMap.set(b.tipo, (typeMap.get(b.tipo) || 0) + 1);
    geoMap.set(
      b.departamento.nombre,
      (geoMap.get(b.departamento.nombre) || 0) + 1,
    );
  });
  pubs.data?.forEach((p) => {
    const month = p.fechaMuestreo.slice(0, 7);
    timeMap.set(month, (timeMap.get(month) || 0) + 1);
  });
  const types = Object.entries(tipoNombre).map(([key, name]) => ({
      name,
      value: typeMap.get(key) || 0,
    })),
    geography = [...geoMap]
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([name, value]) => ({ name, value })),
    timeline = [...timeMap]
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([month, value]) => ({ month, value }));
  return (
    <div className="container page-space">
      <PageHeader
        title="Una mirada al monitoreo"
        description="Indicadores públicos para comprender el alcance del registro y los resultados compartidos con la comunidad."
      >
        <Button
          variant="outline"
          disabled={stats.isFetching || bodies.isFetching || pubs.isFetching}
          onClick={() =>
            void Promise.all([
              stats.refetch(),
              bodies.refetch(),
              pubs.refetch(),
            ])
          }
        >
          Actualizar indicadores
        </Button>
      </PageHeader>
      {stats.isPending ? (
        <LoadingSkeleton cards={4} />
      ) : stats.isError ? (
        <ErrorState error={stats.error} retry={() => stats.refetch()} />
      ) : (
        <>
          <div className="stats-grid">
            {[
              [stats.data.cuerposAgua, "Cuerpos de agua registrados", Waves],
              [stats.data.comunidades, "Comunidades registradas", Users],
              [
                stats.data.departamentos,
                "Departamentos registrados",
                MapPinned,
              ],
              [
                stats.data.publicaciones,
                "Análisis publicados vigentes",
                FlaskConical,
              ],
            ].map(([value, label, Icon]) => {
              const I = Icon as typeof Waves;
              return (
                <StatisticsCard
                  key={String(label)}
                  label={String(label)}
                  value={numero(value as number, 0)}
                  icon={<I size={23} />}
                />
              );
            })}
          </div>
          <section className="chart-panel spaced-panel">
            <SectionHeading
              title="Estado público de los cuerpos de agua"
              description="Clasificación del último muestreo publicado de cada cuerpo, o Sin muestreos cuando no hay uno vigente."
            />
            <StatusDistribution values={stats.data.distribucion} />
            <p className="chart-note">
              {stats.data.cuerposConMuestreos} cuerpos con al menos un muestreo
              publicado vigente. La turbidez no certifica potabilidad.
            </p>
          </section>
        </>
      )}
      {bodies.isPending ? (
        <LoadingSkeleton
          text="Consultando el catálogo completo para las distribuciones…"
          cards={2}
        />
      ) : bodies.isError ? (
        <ErrorState error={bodies.error} retry={() => bodies.refetch()} />
      ) : (
        <>
          <div className="charts-grid">
            <section className="chart-panel">
              <h2>Distribución por tipo</h2>
              <DistributionBars rows={types} label="Cuerpos de agua" />
            </section>
            <section className="chart-panel">
              <h2>Distribución por departamento</h2>
              <DistributionBars
                rows={geography}
                label="Cuerpos registrados"
                color="#059669"
              />
            </section>
          </div>
          <details className="distribution-table">
            <summary>
              Consultar los datos de la distribución geográfica (
              {geography.length} departamentos)
            </summary>
            <div className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th scope="col">Departamento</th>
                    <th scope="col">Cuerpos registrados</th>
                  </tr>
                </thead>
                <tbody>
                  {geography.map((row) => (
                    <tr key={row.name}>
                      <td>{row.name}</td>
                      <td>{row.value}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </details>
          <p className="collection-note">
            Distribuciones calculadas sobre los {bodies.data.length} registros
            del catálogo completo, no sobre una página.
          </p>
        </>
      )}
      <section className="chart-panel spaced-panel">
        <SectionHeading
          title="Los muestreos a través del tiempo"
          description="Cantidad de análisis vigentes por mes de realización del muestreo."
        />
        {pubs.isPending ? (
          <LoadingSkeleton cards={1} />
        ) : pubs.isError ? (
          <ErrorState error={pubs.error} retry={() => pubs.refetch()} />
        ) : (
          <>
            <PublicationTimeline rows={timeline} />
            <p className="chart-note">
              Se incluyen las {pubs.data.length} publicaciones vigentes
              consultadas en todas las páginas. No representa un registro
              histórico de retiros o republicaciones. Los meses sin registros no
              se completan con mediciones ficticias.
            </p>
          </>
        )}
      </section>
      <DataNotice />
    </div>
  );
}
