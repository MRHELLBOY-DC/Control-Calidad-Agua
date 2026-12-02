import { useParams, useNavigate, Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { salidaSchema, type SalidaValues } from "../schemas/salida";
import { api, get } from "../../../services/api";
import { useUsuarios, useCuerpos } from "../../../hooks/useCatalogos";
import { useAction } from "../../../hooks/useApi";
import type { Salida } from "../../../types/api";
import { PageHeader } from "../../../components/shared/data";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { Field, FormSection } from "../../../components/shared/forms";
import { MultiSelect } from "../../../components/shared/MultiSelect";
import { Button } from "../../../components/ui/button";
function Form({ item }: { item: Salida | null }) {
  const navigate = useNavigate();
  const users = useUsuarios(),
    bodies = useCuerpos();
  const {
    register,
    handleSubmit,
    control,
    setValue,
    formState: { errors },
  } = useForm<SalidaValues>({
    resolver: zodResolver(salidaSchema),
    defaultValues: {
      descripcion: item?.descripcion || "",
      fechaInicio: item?.fechaInicio || "",
      fechaFin: item?.fechaFin || "",
      tecnicosIds: item?.tecnicos.map((t) => t.id) || [],
      cuerposAguaIds: item?.cuerposAgua.map((b) => b.id) || [],
    },
  });
  const [inicio, tecnicos, cuerpos] = useWatch({
    control,
    name: ["fechaInicio", "tecnicosIds", "cuerposAguaIds"],
  });
  const save = useAction(
    async (v: SalidaValues) =>
      (
        await api.request<Salida>({
          method: item ? "PUT" : "POST",
          url: "/salidas-campo" + (item ? "/" + item.id : ""),
          data: v,
        })
      ).data,
    "Salida de campo guardada",
    (r) => navigate("/salidas-campo/" + r.id),
  );
  if (users.isPending || bodies.isPending) return <LoadingSpinner />;
  if (users.isError || bodies.isError)
    return <ErrorState error={users.error || bodies.error} />;
  if (item && item.muestreosRegistrados > 0)
    return (
      <p className="notice">La salida tiene muestreos y no puede editarse.</p>
    );
  return (
    <form
      onSubmit={handleSubmit((v) => save.mutate(v))}
      className="panel form-panel"
      noValidate
    >
      <FormSection
        number="01"
        title="Planificación"
        description="Define la actividad y el período de muestreo."
      >
        <Field label="Descripción" error={errors.descripcion?.message}>
          <textarea rows={3} {...register("descripcion")} />
        </Field>
        <Field label="Fecha de inicio" error={errors.fechaInicio?.message}>
          <input type="date" {...register("fechaInicio")} />
        </Field>
        <Field label="Fecha de finalización" error={errors.fechaFin?.message}>
          <input type="date" min={inicio} {...register("fechaFin")} />
        </Field>
      </FormSection>
      <FormSection
        number="02"
        title="Equipo y puntos de monitoreo"
        description="Selecciona técnicos activos y cuerpos de agua existentes."
      >
        <MultiSelect
          label="Técnicos"
          options={users.data
            .filter((u) => u.rol === "TECNICO")
            .map((u) => ({
              id: u.id,
              label:
                u.nombre +
                " " +
                u.apellido +
                (u.estado === "INACTIVO" ? " (inactivo)" : ""),
              disabled: u.estado !== "ACTIVO",
            }))}
          value={tecnicos}
          onChange={(v) => setValue("tecnicosIds", v, { shouldValidate: true })}
          error={errors.tecnicosIds?.message}
        />
        <MultiSelect
          label="Cuerpos de agua"
          options={bodies.data.map((b) => ({
            id: b.id,
            label: b.nombre + " · #" + b.id,
          }))}
          value={cuerpos}
          onChange={(v) =>
            setValue("cuerposAguaIds", v, { shouldValidate: true })
          }
          error={errors.cuerposAguaIds?.message}
        />
      </FormSection>
      <div className="form-actions">
        <Button variant="outline" asChild>
          <Link to="/salidas-campo">Cancelar</Link>
        </Button>
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? "Guardando…" : "Guardar salida de campo"}
        </Button>
      </div>
    </form>
  );
}
export default function SalidaFormPage() {
  const { id } = useParams();
  const q = useQuery({
    queryKey: ["salida", id],
    queryFn: ({ signal }) =>
      get<Salida>("/salidas-campo/" + id, undefined, signal),
    enabled: !!id,
  });
  return (
    <>
      <PageHeader
        title={id ? "Editar salida de campo" : "Programar salida de campo"}
        description="Conecta al equipo con los puntos de monitoreo del territorio."
      />
      {id && q.isPending ? (
        <LoadingSpinner />
      ) : q.isError ? (
        <ErrorState error={q.error} />
      ) : id && q.data && ["FINALIZADA", "CANCELADA"].includes(q.data.estado) ? (
        <div className="panel">
          <p className="notice">
            Esta salida está cerrada y no puede editarse. Para programar otra
            actividad, crea una nueva salida de campo.
          </p>
          <Button variant="outline" asChild>
            <Link to={"/salidas-campo/" + id}>Volver al detalle</Link>
          </Button>
        </div>
      ) : (
        <Form key={id || "nueva"} item={q.data || null} />
      )}
    </>
  );
}
