import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  Users,
  Waves,
  MapPinned,
  CalendarDays,
  ClipboardCheck,
  FileClock,
  Newspaper,
  Plus,
  FlaskConical,
  CheckCircle2,
  NotebookPen,
} from "lucide-react";
import { get } from "../../../services/api";
import { useAuth } from "../../auth/components/AuthProvider";
import type {
  DashboardAdmin,
  DashboardTecnico,
  ProximaSalida,
} from "../../../types/api";
import {
  PageHeader,
  StatCard,
  Panel,
  StatusBadge,
  DetailLink,
  DataTable,
} from "../../../components/shared/data";
import {
  LoadingSpinner,
  ErrorState,
  EmptyState,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { DistributionChart, Bars } from "../../../components/charts/Charts";
import { fecha, numero } from "../../../utils/format";
function Upcoming({
  salidas,
  tecnico,
}: {
  salidas: ProximaSalida[];
  tecnico: boolean;
}) {
  return !salidas.length ? (
    <EmptyState
      title="Sin próximas salidas"
      text="Aquí aparecerán las salidas programadas desde hoy."
    />
  ) : (
    <div className="upcoming-list">
      {salidas.map((s) => (
        <Link
          key={s.id}
          to={(tecnico ? "/tecnico" : "") + "/salidas-campo/" + s.id}
          className="upcoming-item"
        >
          <div className="date-tile">
            <CalendarDays size={22} />
          </div>
          <div>
            <strong>{s.descripcion}</strong>
            <small>
              {fecha(s.fechaInicio)} — {fecha(s.fechaFin)}
            </small>
          </div>
          <ArrowRight size={17} />
        </Link>
      ))}
    </div>
  );
}
export default function DashboardPage() {
  const { user } = useAuth();
  const tecnico = user?.rol === "TECNICO";
  const q = useQuery({
    queryKey: ["dashboard", user?.id],
    queryFn: ({ signal }) =>
      get<DashboardAdmin | DashboardTecnico>(
        tecnico ? "/tecnico/dashboard/resumen" : "/dashboard/resumen",
        undefined,
        signal,
      ),
  });
  if (q.isPending) return <LoadingSpinner />;
  if (q.isError)
    return <ErrorState error={q.error} retry={() => q.refetch()} />;
  const a = q.data as DashboardAdmin;
  const t = q.data as DashboardTecnico;
  const stats = tecnico
    ? ([
        ["Salidas asignadas", t.salidasAsignadas, CalendarDays],
        ["Salidas en progreso", t.salidasEnProgreso, MapPinned],
        ["Muestreos registrados", t.muestreosRegistrados, FlaskConical],
        ["En borrador", t.borradores, NotebookPen],
        ["Pendientes de revisión", t.pendientesRevision, FileClock],
        ["Con observaciones", t.observados, ClipboardCheck],
        ["Aprobados", t.aprobados, CheckCircle2],
        ["Publicados", t.publicados, Newspaper],
      ] as const)
    : ([
        ["Comunidades", a.comunidades, MapPinned],
        ["Cuerpos de agua", a.cuerposAgua, Waves],
        ["Técnicos activos", a.tecnicosActivos, Users],
        [
          "Salidas de campo",
          a.salidasProgramadas + a.salidasEnProgreso + a.salidasFinalizadas,
          CalendarDays,
        ],
        ["Pendientes de revisión", a.muestreosPendientesRevision, FileClock],
        ["Muestreos aprobados", a.muestreosAprobados, CheckCircle2],
        ["Muestreos publicados", a.muestreosPublicados, Newspaper],
      ] as const);
  return (
    <>
      <PageHeader
        eyebrow={
          tecnico ? "TU TRABAJO EN EL TERRITORIO" : "OBSERVATORIO AMBIENTAL"
        }
        title={tecnico ? "Mi actividad de campo" : "Panorama del monitoreo"}
        description={`Hola, ${user?.nombre}. ${tecnico ? "Consulta tus asignaciones y da seguimiento a tus muestreos." : "Información del territorio para tomar mejores decisiones."}`}
        action={
          <Button asChild>
            <Link
              to={tecnico ? "/tecnico/muestreos/nuevo" : "/salidas-campo/nueva"}
            >
              <Plus size={18} />
              {tecnico ? "Registrar muestreo" : "Programar salida"}
            </Link>
          </Button>
        }
      />
      <section className="welcome-banner">
        <div>
          <span className="pill-light">
            <span />
            DATOS DEL SISTEMA
          </span>
          <h2>
            {tecnico
              ? "Del territorio al conocimiento."
              : "Conocer el agua es el primer paso para cuidarla."}
          </h2>
          <p>
            {tecnico
              ? "Registra mediciones, adjunta evidencias y consulta las observaciones del equipo."
              : "Organiza el trabajo de campo, revisa resultados y comparte información con la comunidad."}
          </p>
        </div>
        <Waves className="banner-waves" size={150} strokeWidth={1} />
      </section>
      <div className="stats-grid">
        {stats.map(([label, value, Icon], i) => (
          <StatCard
            key={label}
            label={label}
            value={numero(value, 0)}
            icon={<Icon size={19} />}
            accent={i % 2 ? "green" : "blue"}
            note={
              label === "Salidas de campo"
                ? "Programadas, en progreso y finalizadas"
                : undefined
            }
          />
        ))}
      </div>
      {!tecnico && (
        <div className="dashboard-charts">
          <Panel title="Estado público de los cuerpos de agua">
            <DistributionChart values={a.distribucionCuerpos} />
            <p className="panel-note">
              Clasificación del último muestreo publicado vigente. No certifica
              potabilidad.
            </p>
          </Panel>
          <Panel title="Muestreos por estado de revisión">
            <Bars
              data={[
                { name: "Pendientes", value: a.muestreosPendientesRevision },
                { name: "Aprobados", value: a.muestreosAprobados },
                { name: "Publicados", value: a.muestreosPublicados },
              ]}
            />
            <p className="panel-note">
              Conteos actuales del sistema; borradores y observados no se
              incluyen en este gráfico.
            </p>
          </Panel>
        </div>
      )}
      <div className="dashboard-bottom">
        <Panel
          title={tecnico ? "Acciones de campo" : "Últimos muestreos"}
          action={
            <DetailLink to={tecnico ? "/tecnico/muestreos" : "/muestreos"}>
              Ver todos
            </DetailLink>
          }
        >
          {tecnico ? (
            <div className="quick-actions">
              <Link to="/tecnico/salidas-campo">
                <CalendarDays />
                <strong>Consultar mis asignaciones</strong>
                <span>Fechas y cuerpos de agua a evaluar</span>
              </Link>
              <Link to="/tecnico/muestreos?estado=OBSERVADO">
                <ClipboardCheck />
                <strong>Corregir observaciones</strong>
                <span>Revisa los comentarios de administración</span>
              </Link>
            </div>
          ) : (
            <DataTable
              rows={a.ultimosMuestreos}
              rowKey={(r) => r.id}
              columns={[
                {
                  key: "id",
                  label: "Muestreo",
                  render: (r) => (
                    <DetailLink to={"/muestreos/" + r.id}>#{r.id}</DetailLink>
                  ),
                },
                {
                  key: "cuerpo",
                  label: "Cuerpo de agua",
                  render: (r) => r.cuerpoAgua,
                },
                {
                  key: "fecha",
                  label: "Fecha",
                  render: (r) => fecha(r.fechaMuestreo),
                },
                {
                  key: "estado",
                  label: "Estado",
                  render: (r) => <StatusBadge value={r.estado} />,
                },
              ]}
            />
          )}
        </Panel>
        <Panel
          title="Próximas salidas"
          action={
            <DetailLink
              to={tecnico ? "/tecnico/salidas-campo" : "/salidas-campo"}
            >
              Agenda
            </DetailLink>
          }
        >
          <Upcoming salidas={q.data.proximasSalidas} tecnico={tecnico} />
        </Panel>
      </div>
    </>
  );
}
