import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Pencil, ArchiveRestore, Archive, Eye } from "lucide-react";
import { api, get } from "../../../services/api";
import { useCatalogo, useCuerpos } from "../../../hooks/useCatalogos";
import { useAction } from "../../../hooks/useApi";
import type {
  Publicacion,
  PendientePublicacion,
  Pagina,
} from "../../../types/api";
import {
  publicacionSchema,
  type PublicacionValues,
} from "../schemas/publicacion";
import {
  PageHeader,
  DataTable,
  Pagination,
  StatusBadge,
  FilterPanel,
  DetailLink,
} from "../../../components/shared/data";
import { Field, SelectFilter } from "../../../components/shared/forms";
import {
  LoadingSpinner,
  ErrorState,
  ConfirmDialog,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { Modal } from "../../../components/ui/dialog";
import { fecha, etiqueta } from "../../../utils/format";
function PublicacionForm({
  item,
  onClose,
}: {
  item: Publicacion | null;
  onClose: () => void;
}) {
  const approved = useCatalogo<PendientePublicacion>(
    "/muestreos/pendientes-publicacion",
    !item,
  );
  const {
    register,
    handleSubmit,
    control,
    formState: { errors },
  } = useForm<PublicacionValues>({
    resolver: zodResolver(publicacionSchema),
    defaultValues: {
      muestreoId: item?.muestreoId || 0,
      titulo: item?.titulo || "",
      articulo: item?.articulo || "",
    },
  });
  const [titulo, articulo] = useWatch({
    control,
    name: ["titulo", "articulo"],
  });
  const save = useAction(
    async (v: PublicacionValues) =>
      (
        await api.request({
          method: item ? "PUT" : "POST",
          url: "/publicaciones" + (item ? "/" + item.id : ""),
          data: {
            ...(item ? {} : { muestreoId: v.muestreoId }),
            titulo: v.titulo,
            articulo: v.articulo.trim() || null,
          },
        })
      ).data,
    "Publicación guardada correctamente",
    onClose,
  );
  return (
    <form onSubmit={handleSubmit((v) => save.mutate(v))} noValidate>
      <div className="form-grid">
        {!item && (
          <Field label="Muestreo aprobado" error={errors.muestreoId?.message}>
            <select
              {...register("muestreoId", { valueAsNumber: true })}
              disabled={approved.isPending}
            >
              <option value="">Selecciona un análisis aprobado</option>
              {approved.data?.map((m) => (
                <option key={m.id} value={m.id}>
                  #{m.id} · {m.cuerpoAgua} · {fecha(m.fechaMuestreo)}
                </option>
              ))}
            </select>
          </Field>
        )}
        <Field label="Título" error={errors.titulo?.message}>
          <input {...register("titulo")} maxLength={200} />
        </Field>
        <Field
          label="Artículo informativo (opcional)"
          error={errors.articulo?.message}
          hint="Solo texto plano. No se admite HTML."
        >
          <textarea rows={6} maxLength={12000} {...register("articulo")} />
        </Field>
      </div>
      {approved.isError && <ErrorState error={approved.error} />}
      <section
        className="article-preview"
        aria-label="Vista previa de la publicación"
      >
        <span className="eyebrow">VISTA PREVIA · TEXTO PLANO</span>
        <h3>{titulo || "Título de la publicación"}</h3>
        <p>{articulo || "Sin artículo informativo."}</p>
        <small>La clasificación de turbidez no certifica potabilidad.</small>
      </section>
      <div className="form-actions">
        <Button variant="outline" onClick={onClose} disabled={save.isPending}>
          Cancelar
        </Button>
        <Button
          type="submit"
          disabled={save.isPending || (!item && approved.isPending)}
        >
          {save.isPending
            ? "Guardando…"
            : item
              ? "Guardar contenido"
              : "Publicar análisis"}
        </Button>
      </div>
    </form>
  );
}
function Detalle({ id }: { id: number }) {
  const q = useQuery({
    queryKey: ["publicacion-detalle", id],
    queryFn: ({ signal }) =>
      get<Publicacion>("/publicaciones/" + id, undefined, signal),
  });
  if (q.isPending) return <LoadingSpinner />;
  if (q.isError) return <ErrorState error={q.error} />;
  const p = q.data;
  return (
    <>
      <StatusBadge value={p.estado} />
      <article className="article-preview">
        <h3>{p.titulo}</h3>
        <p>{p.articulo || "Sin artículo informativo."}</p>
      </article>
      <DetailLink to={"/muestreos/" + p.muestreoId}>
        Ver resultados técnicos originales
      </DetailLink>
      <h3 className="subheading">Historial de acciones</h3>
      <ol className="timeline">
        {p.historial.map((h) => (
          <li key={h.id}>
            <span className="timeline-dot" />
            <div>
              <strong>{etiqueta(h.accion)}</strong>
              <small>
                {fecha(h.fecha)} · Administrador #{h.administradorId}
              </small>
              <p>{h.titulo}</p>
            </div>
          </li>
        ))}
      </ol>
    </>
  );
}
export default function PublicacionesPage() {
  const [page, setPage] = useState(0),
    [estado, setEstado] = useState(""),
    [cuerpo, setCuerpo] = useState("");
  const [editing, setEditing] = useState<Publicacion | null | undefined>(),
    [detail, setDetail] = useState<number | null>(null),
    [withdraw, setWithdraw] = useState<Publicacion | null>(null);
  const bodies = useCuerpos();
  const params = {
    page,
    size: 10,
    estado: estado || undefined,
    cuerpoAguaId: cuerpo || undefined,
  };
  const q = useQuery({
    queryKey: ["publicaciones", params],
    queryFn: ({ signal }) =>
      get<Pagina<Publicacion>>("/publicaciones", params, signal),
  });
  const state = useAction(
    async ({ id, action }: { id: number; action: "retirar" | "republicar" }) =>
      api.patch("/publicaciones/" + id + "/" + action),
    "Estado de publicación actualizado",
    () => setWithdraw(null),
  );
  return (
    <>
      <PageHeader
        title="Publicaciones"
        description="Comparte análisis revisados y conserva el historial de su difusión."
        action={
          <Button onClick={() => setEditing(null)}>
            <Plus size={18} />
            Publicar análisis
          </Button>
        }
      />
      <section className="panel">
        <FilterPanel>
          <SelectFilter
            label="Estado de publicación"
            value={estado}
            onChange={(v) => {
              setEstado(v);
              setPage(0);
            }}
          >
            <option value="PUBLICADA">Publicada</option>
            <option value="RETIRADA">Retirada</option>
          </SelectFilter>
          <SelectFilter
            label="Cuerpo de agua"
            value={cuerpo}
            onChange={(v) => {
              setCuerpo(v);
              setPage(0);
            }}
          >
            {bodies.data?.map((b) => (
              <option key={b.id} value={b.id}>
                {b.nombre}
              </option>
            ))}
          </SelectFilter>
        </FilterPanel>
        {q.isPending ? (
          <LoadingSpinner />
        ) : q.isError ? (
          <ErrorState error={q.error} />
        ) : (
          <>
            <DataTable
              rows={q.data.content}
              rowKey={(r) => r.id}
              columns={[
                {
                  key: "titulo",
                  label: "Publicación",
                  render: (r) => (
                    <div className="name-cell">
                      <strong>{r.titulo}</strong>
                      <small>Muestreo #{r.muestreoId}</small>
                    </div>
                  ),
                },
                {
                  key: "body",
                  label: "Cuerpo de agua",
                  render: (r) =>
                    bodies.data?.find((b) => b.id === r.cuerpoAguaId)?.nombre ||
                    "#" + r.cuerpoAguaId,
                },
                {
                  key: "estado",
                  label: "Estado",
                  render: (r) => <StatusBadge value={r.estado} />,
                },
                {
                  key: "fecha",
                  label: "Publicación",
                  render: (r) => fecha(r.publicadoEn),
                },
                {
                  key: "actions",
                  label: "Acciones",
                  render: (r) => (
                    <div className="row-actions">
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={"Ver publicación " + r.id}
                        onClick={() => setDetail(r.id)}
                      >
                        <Eye size={16} />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={"Editar publicación " + r.id}
                        onClick={() => setEditing(r)}
                      >
                        <Pencil size={16} />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        disabled={state.isPending}
                        aria-label={
                          (r.estado === "PUBLICADA"
                            ? "Retirar"
                            : "Republicar") +
                          " publicación " +
                          r.id
                        }
                        onClick={() =>
                          r.estado === "PUBLICADA"
                            ? setWithdraw(r)
                            : state.mutate({ id: r.id, action: "republicar" })
                        }
                      >
                        {r.estado === "PUBLICADA" ? (
                          <Archive size={16} />
                        ) : (
                          <ArchiveRestore size={16} />
                        )}
                      </Button>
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
      <Modal
        open={editing !== undefined}
        onOpenChange={(v) => !v && setEditing(undefined)}
        title={
          editing
            ? "Editar contenido informativo"
            : "Publicar análisis aprobado"
        }
        wide
        description="Los resultados técnicos permanecen sin modificaciones."
      >
        {editing !== undefined && (
          <PublicacionForm
            item={editing}
            onClose={() => setEditing(undefined)}
          />
        )}
      </Modal>
      <Modal
        open={!!detail}
        onOpenChange={(v) => !v && setDetail(null)}
        title="Detalle de publicación"
        wide
      >
        {detail && <Detalle id={detail} />}
      </Modal>
      <ConfirmDialog
        open={!!withdraw}
        onClose={() => setWithdraw(null)}
        onConfirm={() =>
          withdraw && state.mutate({ id: withdraw.id, action: "retirar" })
        }
        pending={state.isPending}
        title="Retirar publicación del portal"
        description="El análisis y sus evidencias dejarán de ser públicos. Se conservarán el registro y el historial de acciones."
      />
    </>
  );
}
