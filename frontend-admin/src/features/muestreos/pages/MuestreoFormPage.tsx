import { useRef } from "react";
import {
  Link,
  useParams,
  useNavigate,
  useSearchParams,
} from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useCatalogo } from "../../../hooks/useCatalogos";
import { useAction } from "../../../hooks/useApi";
import { api, get } from "../../../services/api";
import type { Salida, Muestreo } from "../../../types/api";
import {
  muestreoSchema,
  payloadMuestreo,
  type MuestreoValues,
} from "../schemas/muestreo";
import {
  clasificar,
  calcularCaudal,
  editable,
} from "../../../utils/mediciones";
import { numero, fecha } from "../../../utils/format";
import { PageHeader, StatusBadge } from "../../../components/shared/data";
import { Field, FormSection } from "../../../components/shared/forms";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { MediaGallery } from "../../../components/shared/MediaGallery";
import { Button } from "../../../components/ui/button";
function Form({
  item,
  initialSalida,
  salidas,
}: {
  item: Muestreo | null;
  initialSalida: number;
  salidas: Salida[];
}) {
  const navigate = useNavigate();
  const savedId = useRef(item?.id);
  const {
    register,
    handleSubmit,
    control,
    setValue,
    setError,
    formState: { errors },
  } = useForm<MuestreoValues>({
    resolver: zodResolver(muestreoSchema),
    defaultValues: {
      salidaCampoId: item?.salidaCampoId || initialSalida,
      cuerpoAguaId: item?.cuerpoAguaId || 0,
      fechaMuestreo: item?.fechaMuestreo.slice(0, 16) || "",
      observaciones: item?.observaciones || "",
      ntu: item?.turbidez?.ntu ?? "",
      ancho: item?.caudal?.ancho ?? "",
      profundidadMedia: item?.caudal?.profundidadMedia ?? "",
      velocidadMedia: item?.caudal?.velocidadMedia ?? "",
    },
  });
  const values = useWatch({ control }) as MuestreoValues;
  const selected = salidas.find((s) => s.id === values.salidaCampoId);
  const clase = values.ntu === "" ? null : clasificar(values.ntu);
  const flow = [
    values.ancho,
    values.profundidadMedia,
    values.velocidadMedia,
  ].every((v) => v !== "")
    ? calcularCaudal(
        Number(values.ancho),
        Number(values.profundidadMedia),
        Number(values.velocidadMedia),
      )
    : null;
  const save = useAction(
    async ({ data, send }: { data: MuestreoValues; send: boolean }) => {
      const payload = payloadMuestreo(data);
      const response = await api.request<Muestreo>({
        method: savedId.current ? "PUT" : "POST",
        url:
          "/tecnico/muestreos" + (savedId.current ? "/" + savedId.current : ""),
        data: payload,
      });
      savedId.current = response.data.id;
      if (send) {
        try {
          await api.patch(
            "/tecnico/muestreos/" + savedId.current + "/enviar-revision",
          );
        } catch (e) {
          navigate("/tecnico/muestreos/" + savedId.current);
          throw e;
        }
      }
      return response.data;
    },
    "Muestreo guardado correctamente",
    (r) => navigate("/tecnico/muestreos/" + r.id),
  );
  function submit(send: boolean) {
    return handleSubmit((data) => {
      if (
        send &&
        (data.ntu === "" ||
          [data.ancho, data.profundidadMedia, data.velocidadMedia].some(
            (x) => x === "",
          ))
      ) {
        setError("root", {
          message:
            "Completa los análisis de turbidez y caudal para enviar a revisión.",
        });
        return;
      }
      save.mutate({ data, send });
    });
  }
  const numeric = { setValueAs: (v: string) => (v === "" ? "" : Number(v)) };
  if (item && !editable(item.estado))
    return <p className="notice">Este muestreo ya no admite edición.</p>;
  return (
    <form className="panel form-panel" onSubmit={submit(false)} noValidate>
      <FormSection
        number="01"
        title="Información del muestreo"
        description="El técnico responsable se obtiene de tu sesión. Las fechas del sistema se registran en UTC."
      >
        <Field label="Salida de campo" error={errors.salidaCampoId?.message}>
          <select
            value={values.salidaCampoId || ""}
            {...register("salidaCampoId", { valueAsNumber: true })}
            disabled={!!item}
            onChange={(e) => {
              setValue("salidaCampoId", Number(e.target.value), {
                shouldValidate: true,
              });
              setValue("cuerpoAguaId", 0);
            }}
          >
            <option value="">Selecciona una salida asignada</option>
            {salidas
              .filter(
                (s) =>
                  item?.salidaCampoId === s.id ||
                  !["FINALIZADA", "CANCELADA"].includes(s.estado),
              )
              .map((s) => (
                <option key={s.id} value={s.id}>
                  #{s.id} · {s.descripcion}
                </option>
              ))}
          </select>
        </Field>
        <Field label="Cuerpo de agua" error={errors.cuerpoAguaId?.message}>
          <select
            disabled={!selected || !!item}
            {...register("cuerpoAguaId", { valueAsNumber: true })}
          >
            <option value="">Selecciona un cuerpo asignado</option>
            {selected?.cuerposAgua.map((b) => (
              <option key={b.id} value={b.id}>
                {b.nombre}
              </option>
            ))}
          </select>
        </Field>
        <Field
          label="Fecha y hora del muestreo (UTC)"
          error={errors.fechaMuestreo?.message}
          hint={
            selected
              ? `Período: ${fecha(selected.fechaInicio)} a ${fecha(selected.fechaFin)}`
              : undefined
          }
        >
          <input
            type="datetime-local"
            min={selected?.fechaInicio + "T00:00"}
            max={selected?.fechaFin + "T23:59"}
            {...register("fechaMuestreo")}
          />
        </Field>
        <Field
          label="Observaciones de campo"
          error={errors.observaciones?.message}
        >
          <textarea rows={3} {...register("observaciones")} />
        </Field>
      </FormSection>
      <FormSection
        number="02"
        title="Análisis de turbidez"
        description="Clasificación provisional; no determina ni certifica la potabilidad del agua."
      >
        <Field label="Turbidez (NTU)" error={errors.ntu?.message}>
          <input
            type="number"
            min="0"
            step="any"
            placeholder="Ej. 12,5"
            {...register("ntu", numeric)}
          />
        </Field>
        <div className="measurement-preview">
          <span>Clasificación preliminar</span>
          {clase ? (
            <StatusBadge value={clase} />
          ) : (
            <strong>Ingresa una medición</strong>
          )}
          <small>El resultado definitivo lo calcula el servidor.</small>
        </div>
      </FormSection>
      <FormSection
        number="03"
        title="Análisis de caudal"
        description="A = ancho × profundidad media · Q = A × velocidad media."
      >
        <Field label="Ancho (m)" error={errors.ancho?.message}>
          <input
            type="number"
            min="0"
            step="any"
            {...register("ancho", numeric)}
          />
        </Field>
        <Field
          label="Profundidad media (m)"
          error={errors.profundidadMedia?.message}
        >
          <input
            type="number"
            min="0"
            step="any"
            {...register("profundidadMedia", numeric)}
          />
        </Field>
        <Field
          label="Velocidad media (m/s)"
          error={errors.velocidadMedia?.message}
        >
          <input
            type="number"
            min="0"
            step="any"
            {...register("velocidadMedia", numeric)}
          />
        </Field>
        <div className="measurement-preview">
          <span>Área transversal preliminar</span>
          <strong>
            {numero(flow?.areaTransversal, 6)} <small>m²</small>
          </strong>
        </div>
        <div className="measurement-preview highlight">
          <span>Caudal preliminar</span>
          <strong>
            {numero(flow?.caudal, 6)} <small>m³/s</small>
          </strong>
          <small>El backend calcula y valida el valor definitivo.</small>
        </div>
      </FormSection>
      <section className="form-section">
        <div className="section-heading">
          <span>04</span>
          <div>
            <h2>Evidencias multimedia</h2>
            <p>Fotografías y videos que respaldan el registro.</p>
          </div>
        </div>
        {item ? (
          <MediaGallery resource="muestreo-tecnico" id={item.id} editable />
        ) : (
          <p className="notice">
            Guarda primero el borrador. En su detalle podrás cargar fotografías
            y videos antes de enviarlo a revisión.
          </p>
        )}
      </section>
      {errors.root && (
        <p role="alert" className="inline-error">
          {errors.root.message}
        </p>
      )}
      <div className="form-actions">
        <Button variant="outline" asChild>
          <Link to="/tecnico/muestreos">Cancelar</Link>
        </Button>
        <Button type="submit" variant="outline" disabled={save.isPending}>
          Guardar borrador{item?.estado === "OBSERVADO" ? " corregido" : ""}
        </Button>
        <Button disabled={save.isPending} onClick={() => void submit(true)()}>
          {save.isPending ? "Guardando…" : "Guardar y enviar a revisión"}
        </Button>
      </div>
    </form>
  );
}
export default function MuestreoFormPage() {
  const { id } = useParams();
  const [params] = useSearchParams();
  const salidas = useCatalogo<Salida>("/tecnico/salidas-campo");
  const q = useQuery({
    queryKey: ["muestreo-editar", id],
    queryFn: ({ signal }) =>
      get<Muestreo>("/tecnico/muestreos/" + id, undefined, signal),
    enabled: !!id,
  });
  return (
    <>
      <PageHeader
        title={id ? "Editar muestreo" : "Registrar muestreo"}
        description="Del trabajo de campo a resultados verificables."
      />
      {salidas.isPending || (id && q.isPending) ? (
        <LoadingSpinner />
      ) : q.isError || salidas.isError ? (
        <ErrorState error={q.error || salidas.error} />
      ) : (
        <Form
          key={id || "nuevo"}
          item={q.data || null}
          initialSalida={Number(params.get("salidaId")) || 0}
          salidas={salidas.data || []}
        />
      )}
    </>
  );
}
