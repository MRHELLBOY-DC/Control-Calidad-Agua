import { useState } from "react";
import { Link, useParams, useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Pencil, Trash2, Plus } from "lucide-react";
import { api, get } from "../../../services/api";
import { useAuth } from "../../auth/components/AuthProvider";
import { useAction } from "../../../hooks/useApi";
import type {
  Salida,
  Muestreo,
  Pagina,
  EstadoSalida,
} from "../../../types/api";
import {
  PageHeader,
  Panel,
  StatusBadge,
  DataTable,
  DetailLink,
  Pagination,
} from "../../../components/shared/data";
import {
  ConfirmDialog,
  ErrorState,
  LoadingSpinner,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { MapPicker } from "../../../components/maps/MapPicker";
import { fecha, etiqueta } from "../../../utils/format";
export default function SalidaDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const tecnico = user?.rol === "TECNICO";
  const base = (tecnico ? "/tecnico" : "") + "/salidas-campo";
  const [removing, setRemoving] = useState(false);
  const [next, setNext] = useState<EstadoSalida | null>(null);
  const [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ["salida", base, id],
    queryFn: ({ signal }) => get<Salida>(base + "/" + id, undefined, signal),
  });
  const samples = useQuery({
    queryKey: ["salida-muestreos", base, id, page],
    queryFn: ({ signal }) =>
      get<Pagina<Muestreo>>(
        base + "/" + id + "/muestreos",
        { page, size: 10 },
        signal,
      ),
  });
  const remove = useAction(
    async () => api.delete("/salidas-campo/" + id),
    "Salida eliminada",
    () => navigate("/salidas-campo"),
  );
  const state = useAction(
    async (estado: EstadoSalida) =>
      api.patch("/salidas-campo/" + id + "/estado", { estado }),
    "Estado de salida actualizado",
    () => setNext(null),
  );
  if (q.isPending) return <LoadingSpinner />;
  if (q.isError) return <ErrorState error={q.error} />;
  const s = q.data,
    locked = s.muestreosRegistrados > 0,
    closed = ["FINALIZADA", "CANCELADA"].includes(s.estado);
  const states: EstadoSalida[] =
    s.estado === "PROGRAMADA"
      ? ["EN_PROGRESO", "CANCELADA"]
      : s.estado === "EN_PROGRESO"
        ? ["FINALIZADA", "CANCELADA"]
        : [];
  return (
    <>
      <PageHeader
        title={"Salida de campo #" + s.id}
        description={s.descripcion}
        action={
          tecnico ? (
            !["FINALIZADA", "CANCELADA"].includes(s.estado) && (
              <Button asChild>
                <Link to={"/tecnico/muestreos/nuevo?salidaId=" + s.id}>
                  <Plus size={18} />
                  Registrar muestreo
                </Link>
              </Button>
            )
          ) : (
            <>
              <Button
                variant="outline"
                disabled={locked || closed}
                onClick={() => navigate("/salidas-campo/" + id + "/editar")}
              >
                <Pencil size={16} />
                Editar
              </Button>
              <Button
                variant="outline"
                disabled={locked}
                onClick={() => setRemoving(true)}
              >
                <Trash2 size={16} />
                Eliminar
              </Button>
            </>
          )
        }
      />
      {locked && !tecnico && (
        <p className="notice">
          Esta salida tiene {s.muestreosRegistrados} muestreos registrados. Su
          planificación y asignaciones no pueden editarse ni eliminarse.
        </p>
      )}
      {closed && !locked && !tecnico && (
        <p className="notice">
          Esta salida está cerrada y no puede editarse. Para programar otra
          actividad, crea una nueva salida de campo.
        </p>
      )}
      <div className="detail-columns">
        <Panel title="Planificación">
          <dl className="detail-grid">
            <dt>Estado</dt>
            <dd>
              <StatusBadge value={s.estado} />
            </dd>
            <dt>Inicio</dt>
            <dd>{fecha(s.fechaInicio)}</dd>
            <dt>Finalización</dt>
            <dd>{fecha(s.fechaFin)}</dd>
            <dt>Responsable</dt>
            <dd>
              {s.administrador.nombre} {s.administrador.apellido}
            </dd>
            <dt>Técnicos</dt>
            <dd>
              {s.tecnicos.map((t) => t.nombre + " " + t.apellido).join(", ")}
            </dd>
          </dl>
          {!tecnico && states.length > 0 && (
            <div className="form-actions">
              {states.map((x) => (
                <Button key={x} variant="outline" onClick={() => setNext(x)}>
                  {x === "CANCELADA"
                    ? "Cancelar salida"
                    : x === "EN_PROGRESO"
                      ? "Iniciar salida"
                      : "Finalizar salida"}
                </Button>
              ))}
            </div>
          )}
        </Panel>
        <MapPicker
          latitud={s.cuerposAgua[0]?.latitud ?? -17.78}
          longitud={s.cuerposAgua[0]?.longitud ?? -63.18}
          points={s.cuerposAgua}
        />
      </div>
      <Panel title="Cuerpos de agua asignados">
        <DataTable
          rows={s.cuerposAgua}
          rowKey={(r) => r.id}
          columns={[
            {
              key: "nombre",
              label: "Nombre",
              render: (r) => <strong>{r.nombre}</strong>,
            },
            { key: "tipo", label: "Tipo", render: (r) => etiqueta(r.tipo) },
            {
              key: "coords",
              label: "Coordenadas",
              render: (r) => r.latitud + ", " + r.longitud,
            },
            { key: "desc", label: "Descripción", render: (r) => r.descripcion },
          ]}
        />
      </Panel>
      <Panel
        title={
          tecnico ? "Mis muestreos en esta salida" : "Muestreos registrados"
        }
      >
        {samples.isPending ? (
          <LoadingSpinner />
        ) : samples.isError ? (
          <ErrorState error={samples.error} />
        ) : (
          <>
            <DataTable
              rows={samples.data.content}
              rowKey={(r) => r.id}
              columns={[
                {
                  key: "id",
                  label: "Muestreo",
                  render: (r) => (
                    <DetailLink
                      to={(tecnico ? "/tecnico" : "") + "/muestreos/" + r.id}
                    >
                      #{r.id}
                    </DetailLink>
                  ),
                },
                {
                  key: "fecha",
                  label: "Fecha",
                  render: (r) => fecha(r.fechaMuestreo),
                },
                {
                  key: "body",
                  label: "Cuerpo de agua",
                  render: (r) =>
                    s.cuerposAgua.find((b) => b.id === r.cuerpoAguaId)
                      ?.nombre || "#" + r.cuerpoAguaId,
                },
                {
                  key: "estado",
                  label: "Estado",
                  render: (r) => <StatusBadge value={r.estado} />,
                },
              ]}
            />
            <Pagination
              page={page}
              total={samples.data.totalElements}
              onChange={setPage}
            />
          </>
        )}
      </Panel>
      <ConfirmDialog
        open={removing}
        onClose={() => setRemoving(false)}
        onConfirm={() => remove.mutate()}
        pending={remove.isPending}
        title="Eliminar salida de campo"
        description="Solo es posible eliminar salidas que no tienen muestreos registrados."
      />
      <ConfirmDialog
        destructive={next === "CANCELADA"}
        open={!!next}
        onClose={() => setNext(null)}
        onConfirm={() => next && state.mutate(next)}
        pending={state.isPending}
        title="Cambiar estado de la salida"
        description={
          "El estado cambiará a " +
          etiqueta(next || "") +
          ". Las salidas finalizadas o canceladas no permiten nuevos muestreos."
        }
      />
    </>
  );
}
