import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Plus, Pencil } from "lucide-react";
import { get } from "../../../services/api";
import {
  useCatalogo,
  useCuerpos,
  useUsuarios,
} from "../../../hooks/useCatalogos";
import { useAuth } from "../../auth/components/AuthProvider";
import type { Muestreo, Pagina, Filtros, Salida } from "../../../types/api";
import {
  PageHeader,
  DataTable,
  Pagination,
  StatusBadge,
  DetailLink,
} from "../../../components/shared/data";
import { ResourceFilters } from "../../../components/shared/ResourceFilters";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { fecha, numero } from "../../../utils/format";
import { editable } from "../../../utils/mediciones";
export default function MuestreosPage() {
  const { user } = useAuth();
  const tecnico = user?.rol === "TECNICO";
  const base = (tecnico ? "/tecnico" : "") + "/muestreos";
  const [search] = useSearchParams();
  const [filters, setFilters] = useState<Filtros>({
    estado: search.get("estado") || undefined,
  });
  const [page, setPage] = useState(0);
  const trips = useCatalogo<Salida>("/tecnico/salidas-campo", tecnico);
  const bodies = useCuerpos(!tecnico),
    users = useUsuarios(!tecnico);
  const assigned = [
    ...new Map(
      trips.data?.flatMap((s) => s.cuerposAgua).map((b) => [b.id, b]),
    ).values(),
  ];
  const bodyNames = tecnico ? assigned : bodies.data;
  const params = { ...filters, page, size: 10, sort: "fechaMuestreo,desc" };
  const q = useQuery({
    queryKey: ["muestreos", base, params],
    queryFn: ({ signal }) => get<Pagina<Muestreo>>(base, params, signal),
  });
  return (
    <>
      <PageHeader
        title={tecnico ? "Mis muestreos" : "Revisión de muestreos"}
        description={
          tecnico
            ? "Consulta tus registros, corrige observaciones y sigue su revisión."
            : "Revisa los resultados originales y las evidencias del trabajo de campo."
        }
        action={
          tecnico && (
            <Button asChild>
              <Link to="/tecnico/muestreos/nuevo">
                <Plus size={18} />
                Registrar muestreo
              </Link>
            </Button>
          )
        }
      />
      <section className="panel">
        <ResourceFilters
          value={filters}
          onChange={(v) => {
            setFilters(v);
            setPage(0);
          }}
          mode="muestreos"
          tecnico={tecnico}
          assignedBodies={assigned}
        />
        {q.isPending ? (
          <LoadingSpinner />
        ) : q.isError ? (
          <ErrorState error={q.error} retry={() => q.refetch()} />
        ) : (
          <>
            <DataTable
              rows={q.data.content}
              rowKey={(r) => r.id}
              columns={[
                {
                  key: "id",
                  label: "Registro",
                  render: (r) => (
                    <div className="name-cell">
                      <strong>#{r.id}</strong>
                      <small>{fecha(r.fechaMuestreo)}</small>
                    </div>
                  ),
                },
                {
                  key: "body",
                  label: "Cuerpo de agua",
                  render: (r) =>
                    bodyNames?.find((b) => b.id === r.cuerpoAguaId)?.nombre ||
                    "#" + r.cuerpoAguaId,
                },
                ...(!tecnico
                  ? [
                      {
                        key: "tecnico",
                        label: "Técnico",
                        render: (r: Muestreo) => {
                          const u = users.data?.find(
                            (u) => u.id === r.tecnicoId,
                          );
                          return u
                            ? u.nombre + " " + u.apellido
                            : "#" + r.tecnicoId;
                        },
                      },
                    ]
                  : []),
                {
                  key: "estado",
                  label: "Estado",
                  render: (r) => <StatusBadge value={r.estado} />,
                },
                {
                  key: "turbidez",
                  label: "Turbidez (NTU)",
                  render: (r) => numero(r.turbidez?.ntu),
                },
                {
                  key: "caudal",
                  label: "Caudal (m³/s)",
                  render: (r) => numero(r.caudal?.caudal),
                },
                {
                  key: "acciones",
                  label: "Acciones",
                  render: (r) => (
                    <div className="row-actions">
                      <DetailLink to={base + "/" + r.id} />
                      {tecnico && editable(r.estado) && (
                        <Button asChild size="icon" variant="ghost">
                          <Link
                            aria-label={"Editar muestreo " + r.id}
                            to={base + "/" + r.id + "/editar"}
                          >
                            <Pencil size={16} />
                          </Link>
                        </Button>
                      )}
                    </div>
                  ),
                },
              ]}
            />
            <Pagination
              page={page}
              total={q.data.totalElements}
              onChange={setPage}
            />
          </>
        )}
      </section>
    </>
  );
}
