import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Pencil, MapPinned } from "lucide-react";
import { api, get } from "../../../services/api";
import type { Localidad, Pagina } from "../../../types/api";
import { useAction } from "../../../hooks/useApi";
import { useDepartamentos, useMunicipios } from "../../../hooks/useCatalogos";
import {
  PageHeader,
  DataTable,
  Pagination,
  SearchInput,
  FilterPanel,
} from "../../../components/shared/data";
import { Field, SelectFilter } from "../../../components/shared/forms";
import {
  LocalidadSelects,
  type Ubicacion,
} from "../../../components/shared/LocalidadSelects";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { Modal } from "../../../components/ui/dialog";
import { Button } from "../../../components/ui/button";
type Kind = "departamentos" | "municipios" | "comunidades";
const titles = {
  departamentos: ["Departamentos", "departamento"],
  municipios: ["Municipios", "municipio"],
  comunidades: ["Comunidades", "comunidad"],
};
function LocalidadForm({
  kind,
  item,
  ubicacion,
  onClose,
}: {
  kind: Kind;
  item: Localidad | null;
  ubicacion: Ubicacion;
  onClose: () => void;
}) {
  const [place, setPlace] = useState(ubicacion);
  const schema = z
    .object({
      nombre: z.string().trim().min(1, "El nombre es obligatorio").max(150),
      parentId: z.number(),
    })
    .refine((v) => kind === "departamentos" || v.parentId > 0, {
      message: "Selecciona la localidad asociada",
      path: ["parentId"],
    });
  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      nombre: item?.nombre || "",
      parentId:
        kind === "municipios"
          ? ubicacion.departamentoId
          : ubicacion.municipioId,
    },
  });
  const save = useAction(
    async (v: z.infer<typeof schema>) =>
      (
        await api.request({
          method: item ? "PUT" : "POST",
          url: "/" + kind + (item ? "/" + item.id : ""),
          data: {
            nombre: v.nombre,
            ...(kind === "municipios"
              ? { departamentoId: v.parentId }
              : kind === "comunidades"
                ? { municipioId: v.parentId }
                : {}),
          },
        })
      ).data,
    "Localidad guardada correctamente",
    onClose,
  );
  return (
    <form onSubmit={handleSubmit((v) => save.mutate(v))} noValidate>
      <div className="form-grid">
        {kind !== "departamentos" && (
          <LocalidadSelects
            value={place}
            level={kind === "municipios" ? "departamento" : "municipio"}
            onChange={(v) => {
              setPlace(v);
              setValue(
                "parentId",
                kind === "municipios" ? v.departamentoId : v.municipioId,
                { shouldValidate: true },
              );
            }}
          />
        )}
        <Field label="Nombre" error={errors.nombre?.message}>
          <input
            autoFocus
            {...register("nombre")}
            placeholder={"Nombre del " + titles[kind][1]}
          />
        </Field>
        {errors.parentId && (
          <p className="field-error" role="alert">
            {errors.parentId.message}
          </p>
        )}
      </div>
      <div className="form-actions">
        <Button variant="outline" onClick={onClose} disabled={save.isPending}>
          Cancelar
        </Button>
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? "Guardando…" : "Guardar localidad"}
        </Button>
      </div>
    </form>
  );
}
export default function LocalidadesPage({ kind }: { kind: Kind }) {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [dep, setDep] = useState("");
  const [mun, setMun] = useState("");
  const [editing, setEditing] = useState<Localidad | null | undefined>(
    undefined,
  );
  const d = useDepartamentos(kind !== "departamentos");
  const m = useMunicipios(undefined, kind === "comunidades");
  const params = {
    nombre: search || undefined,
    ...(kind !== "departamentos" ? { departamentoId: dep || undefined } : {}),
    ...(kind === "comunidades" ? { municipioId: mun || undefined } : {}),
    page,
    size: 10,
  };
  const q = useQuery({
    queryKey: [kind, params],
    queryFn: ({ signal }) => get<Pagina<Localidad>>("/" + kind, params, signal),
  });
  const parent = kind === "municipios" ? d.data : m.data;
  const initial: Ubicacion = {
    departamentoId:
      editing?.departamentoId ||
      m.data?.find((x) => x.id === editing?.municipioId)?.departamentoId ||
      Number(dep),
    municipioId: editing?.municipioId || Number(mun),
    comunidadId: 0,
  };
  return (
    <>
      <PageHeader
        title={titles[kind][0]}
        description="Organiza el territorio donde se realiza el monitoreo del agua."
        action={
          <Button onClick={() => setEditing(null)}>
            <Plus size={18} />
            Registrar {titles[kind][1]}
          </Button>
        }
      />
      <section className="panel">
        <div className="list-toolbar">
          <SearchInput
            value={search}
            onChange={(v) => {
              setSearch(v);
              setPage(0);
            }}
          />
          <span className="muted">
            <MapPinned size={16} />
            Gestión territorial
          </span>
        </div>
        {kind !== "departamentos" && (
          <FilterPanel>
            <SelectFilter
              label="Departamento"
              value={dep}
              onChange={(v) => {
                setDep(v);
                setMun("");
                setPage(0);
              }}
            >
              {d.data?.map((x) => (
                <option value={x.id} key={x.id}>
                  {x.nombre}
                </option>
              ))}
            </SelectFilter>
            {kind === "comunidades" && (
              <SelectFilter
                label="Municipio"
                value={mun}
                onChange={(v) => {
                  setMun(v);
                  setPage(0);
                }}
              >
                {m.data
                  ?.filter((x) => !dep || x.departamentoId === Number(dep))
                  .map((x) => (
                    <option value={x.id} key={x.id}>
                      {x.nombre}
                    </option>
                  ))}
              </SelectFilter>
            )}
          </FilterPanel>
        )}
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
                  label: "Código",
                  render: (r) => <span className="code">#{r.id}</span>,
                },
                {
                  key: "nombre",
                  label: "Nombre",
                  render: (r) => <strong>{r.nombre}</strong>,
                },
                ...(kind === "departamentos"
                  ? []
                  : [
                      {
                        key: "parent",
                        label:
                          kind === "municipios" ? "Departamento" : "Municipio",
                        render: (r: Localidad) =>
                          parent?.find(
                            (p) => p.id === (r.departamentoId || r.municipioId),
                          )?.nombre || "Cargando…",
                      },
                    ]),
                {
                  key: "acciones",
                  label: "Acciones",
                  render: (r) => (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setEditing(r)}
                    >
                      <Pencil size={15} />
                      Editar
                    </Button>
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
        title={(editing ? "Editar " : "Registrar ") + titles[kind][1]}
        description="Los nombres se normalizan para evitar registros duplicados."
      >
        {editing !== undefined && (
          <LocalidadForm
            kind={kind}
            item={editing}
            ubicacion={initial}
            onClose={() => setEditing(undefined)}
          />
        )}
      </Modal>
    </>
  );
}
