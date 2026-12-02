import { useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { todas } from "../../../services/api";
import type { Salida, Filtros } from "../../../types/api";
import { useAuth } from "../../auth/components/AuthProvider";
import {
  PageHeader,
  DataTable,
  Pagination,
  SearchInput,
  StatusBadge,
  DetailLink,
} from "../../../components/shared/data";
import { ResourceFilters } from "../../../components/shared/ResourceFilters";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { fecha, textoBusqueda } from "../../../utils/format";
export default function SalidasPage() {
  const { user } = useAuth();
  const tecnico = user?.rol === "TECNICO";
  const base = (tecnico ? "/tecnico" : "") + "/salidas-campo";
  const [filters, setFilters] = useState<Filtros>({});
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ["salidas", base, filters],
    queryFn: ({ signal }) =>
      todas<Salida>(base, { ...filters, sort: "fechaInicio,desc" }, signal),
  });
  const rows =
    q.data?.filter((r) =>
      textoBusqueda(r.descripcion).includes(textoBusqueda(search)),
    ) || [];
  return (
    <>
      <PageHeader
        title={tecnico ? "Mis salidas de campo" : "Salidas de campo"}
        description={
          tecnico
            ? "Consulta tus asignaciones y los cuerpos de agua que debes evaluar."
            : "Organiza las actividades de muestreo y acompaña su avance."
        }
        action={
          !tecnico && (
            <Button asChild>
              <Link to="/salidas-campo/nueva">
                <Plus size={18} />
                Programar salida
              </Link>
            </Button>
          )
        }
      />
      <section className="panel">
        <div className="list-toolbar">
          <SearchInput
            value={search}
            placeholder="Buscar en descripciones…"
            onChange={(v) => {
              setSearch(v);
              setPage(0);
            }}
          />
          <span className="muted">Orden: fecha de inicio más reciente</span>
        </div>
        <ResourceFilters
          value={filters}
          onChange={(v) => {
            setFilters(v);
            setPage(0);
          }}
          mode="salidas"
          tecnico={tecnico}
        />
        {q.isPending ? (
          <LoadingSpinner />
        ) : q.isError ? (
          <ErrorState error={q.error} retry={() => q.refetch()} />
        ) : (
          <>
            <DataTable
              rows={rows.slice(page * 10, page * 10 + 10)}
              rowKey={(r) => r.id}
              columns={[
                {
                  key: "desc",
                  label: "Actividad",
                  render: (r) => (
                    <div className="name-cell">
                      <strong>{r.descripcion}</strong>
                      <small>Salida #{r.id}</small>
                    </div>
                  ),
                },
                {
                  key: "fecha",
                  label: "Período",
                  render: (r) => (
                    <div className="name-cell">
                      <span>{fecha(r.fechaInicio)}</span>
                      <small>hasta {fecha(r.fechaFin)}</small>
                    </div>
                  ),
                },
                {
                  key: "estado",
                  label: "Estado",
                  render: (r) => <StatusBadge value={r.estado} />,
                },
                {
                  key: "equipo",
                  label: "Asignaciones",
                  render: (r) => (
                    <span>
                      {r.tecnicos.length} técnicos · {r.cuerposAgua.length}{" "}
                      cuerpos
                    </span>
                  ),
                },
                {
                  key: "mu",
                  label: "Muestreos",
                  render: (r) => r.muestreosRegistrados,
                },
                {
                  key: "acciones",
                  label: "Acciones",
                  render: (r) => <DetailLink to={base + "/" + r.id} />,
                },
              ]}
            />
            <Pagination page={page} total={rows.length} onChange={setPage} />
          </>
        )}
      </section>
    </>
  );
}
