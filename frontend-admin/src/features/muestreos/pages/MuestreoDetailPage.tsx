import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Send, CheckCircle2, MessageSquare } from "lucide-react";
import { api, get } from "../../../services/api";
import { useAction } from "../../../hooks/useApi";
import { useAuth } from "../../auth/components/AuthProvider";
import type { Muestreo, Salida, Usuario } from "../../../types/api";
import {
  PageHeader,
  Panel,
  StatusBadge,
  DetailLink,
} from "../../../components/shared/data";
import { Field } from "../../../components/shared/forms";
import {
  LoadingSpinner,
  ErrorState,
  ConfirmDialog,
} from "../../../components/shared/feedback";
import { MediaGallery } from "../../../components/shared/MediaGallery";
import { Button } from "../../../components/ui/button";
import { Modal } from "../../../components/ui/dialog";
import { numero, fecha, etiqueta } from "../../../utils/format";
import { editable } from "../../../utils/mediciones";
const observationSchema = z.object({
  motivo: z.string().trim().min(1, "El motivo es obligatorio").max(2000),
});
function Observacion({ id, onClose }: { id: number; onClose: () => void }) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(observationSchema),
    defaultValues: { motivo: "" },
  });
  const save = useAction(
    async (v: z.infer<typeof observationSchema>) =>
      api.patch("/muestreos/" + id + "/observar", v),
    "Muestreo observado; el técnico podrá corregirlo",
    onClose,
  );
  return (
    <form onSubmit={handleSubmit((v) => save.mutate(v))}>
      <Field label="Motivo de la observación" error={errors.motivo?.message}>
        <textarea rows={5} autoFocus {...register("motivo")} />
      </Field>
      <div className="form-actions">
        <Button variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="submit" disabled={save.isPending}>
          Registrar observación
        </Button>
      </div>
    </form>
  );
}
export default function MuestreoDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const tecnico = user?.rol === "TECNICO";
  const base = (tecnico ? "/tecnico" : "") + "/muestreos";
  const [observing, setObserving] = useState(false);
  const [confirm, setConfirm] = useState<"enviar" | "aprobar" | null>(null);
  const q = useQuery({
    queryKey: ["muestreo", base, id],
    queryFn: ({ signal }) => get<Muestreo>(base + "/" + id, undefined, signal),
  });
  const trip = useQuery({
    queryKey: ["muestreo-salida", base, q.data?.salidaCampoId],
    queryFn: ({ signal }) =>
      get<Salida>(
        (tecnico ? "/tecnico" : "") + "/salidas-campo/" + q.data!.salidaCampoId,
        undefined,
        signal,
      ),
    enabled: !!q.data,
  });
  const tech = useQuery({
    queryKey: ["muestreo-tecnico", q.data?.tecnicoId],
    queryFn: ({ signal }) =>
      get<Usuario>("/usuarios/" + q.data!.tecnicoId, undefined, signal),
    enabled: !!q.data && !tecnico,
  });
  const action = useAction(
    async (v: "enviar" | "aprobar") =>
      api.patch(
        v === "enviar"
          ? base + "/" + id + "/enviar-revision"
          : "/muestreos/" + id + "/aprobar",
      ),
    "Estado del muestreo actualizado",
    () => setConfirm(null),
  );
  if (q.isPending) return <LoadingSpinner />;
  if (q.isError) return <ErrorState error={q.error} />;
  const m = q.data;
  const canEdit = tecnico && editable(m.estado);
  const name =
    trip.data?.cuerposAgua.find((b) => b.id === m.cuerpoAguaId)?.nombre ||
    "Cuerpo de agua #" + m.cuerpoAguaId;
  return (
    <>
      <PageHeader
        title={"Muestreo #" + m.id}
        description={name + " · " + fecha(m.fechaMuestreo)}
        action={
          canEdit ? (
            <>
              <Button asChild variant="outline">
                <Link to={base + "/" + m.id + "/editar"}>
                  <Pencil size={16} />
                  Editar registro
                </Link>
              </Button>
              <Button
                disabled={!m.turbidez || !m.caudal}
                onClick={() => setConfirm("enviar")}
              >
                <Send size={16} />
                Enviar a revisión
              </Button>
            </>
          ) : !tecnico && m.estado === "PENDIENTE_REVISION" ? (
            <>
              <Button variant="outline" onClick={() => setObserving(true)}>
                <MessageSquare size={17} />
                Observar
              </Button>
              <Button onClick={() => setConfirm("aprobar")}>
                <CheckCircle2 size={17} />
                Aprobar muestreo
              </Button>
            </>
          ) : null
        }
      />
      <div className="detail-columns">
        <Panel title="Información general">
          <dl className="detail-grid">
            <dt>Estado</dt>
            <dd>
              <StatusBadge value={m.estado} />
            </dd>
            <dt>Técnico</dt>
            <dd>
              {tecnico
                ? user?.nombre + " " + user?.apellido
                : tech.data
                  ? tech.data.nombre + " " + tech.data.apellido
                  : "Técnico #" + m.tecnicoId}
            </dd>
            <dt>Salida de campo</dt>
            <dd>
              <DetailLink
                to={
                  (tecnico ? "/tecnico" : "") +
                  "/salidas-campo/" +
                  m.salidaCampoId
                }
              >
                #{m.salidaCampoId}
              </DetailLink>
            </dd>
            <dt>Fecha/hora UTC</dt>
            <dd>{m.fechaMuestreo.replace("T", " ")}</dd>
          </dl>
          <h3 className="subheading">Observaciones de campo</h3>
          <p className="description-text">
            {m.observaciones || "Sin observaciones."}
          </p>
        </Panel>
        <Panel title="Resultados técnicos definitivos">
          <div className="result-hero">
            <div>
              <small>Turbidez</small>
              <strong>
                {numero(m.turbidez?.ntu, 6)} <span>NTU</span>
              </strong>
              {m.turbidez && <StatusBadge value={m.turbidez.clasificacion} />}
            </div>
            <div>
              <small>Caudal</small>
              <strong>
                {numero(m.caudal?.caudal, 6)} <span>m³/s</span>
              </strong>
            </div>
          </div>
          <dl className="detail-grid">
            <dt>Ancho</dt>
            <dd>{numero(m.caudal?.ancho, 6)} m</dd>
            <dt>Profundidad media</dt>
            <dd>{numero(m.caudal?.profundidadMedia, 6)} m</dd>
            <dt>Velocidad media</dt>
            <dd>{numero(m.caudal?.velocidadMedia, 6)} m/s</dd>
            <dt>Área transversal</dt>
            <dd>{numero(m.caudal?.areaTransversal, 6)} m²</dd>
          </dl>
          <p className="panel-note">
            La clasificación de turbidez es provisional y no certifica
            potabilidad. Administración no modifica los valores originales.
          </p>
        </Panel>
      </div>
      <Panel title="Evidencias del muestreo">
        <MediaGallery
          resource={tecnico ? "muestreo-tecnico" : "muestreo-admin"}
          id={m.id}
          editable={canEdit}
        />
      </Panel>
      <Panel title="Historial de revisión">
        {!m.historial.length ? (
          <p className="panel-note">
            Este muestreo todavía no tiene revisiones.
          </p>
        ) : (
          <ol className="timeline">
            {m.historial.map((r) => (
              <li key={r.id}>
                <span className="timeline-dot" />
                <div>
                  <strong>
                    {etiqueta(r.estadoAnterior)} → {etiqueta(r.estadoNuevo)}
                  </strong>
                  <small>
                    {fecha(r.fecha)} · Responsable #{r.responsableId}
                  </small>
                  {r.motivo && <p>{r.motivo}</p>}
                </div>
              </li>
            ))}
          </ol>
        )}
      </Panel>
      <Modal
        open={observing}
        onOpenChange={setObserving}
        title="Observar muestreo"
        description="Explica qué debe revisar o corregir el técnico."
      >
        {observing && (
          <Observacion id={m.id} onClose={() => setObserving(false)} />
        )}
      </Modal>
      <ConfirmDialog
        destructive={false}
        open={!!confirm}
        onClose={() => setConfirm(null)}
        onConfirm={() => confirm && action.mutate(confirm)}
        pending={action.isPending}
        title={
          confirm === "aprobar"
            ? "Aprobar muestreo"
            : "Enviar muestreo a revisión"
        }
        description={
          confirm === "aprobar"
            ? "Confirma que revisaste los análisis y las evidencias. La aprobación no publica el registro."
            : "El muestreo dejará de ser editable hasta que administración lo observe."
        }
      />
    </>
  );
}
