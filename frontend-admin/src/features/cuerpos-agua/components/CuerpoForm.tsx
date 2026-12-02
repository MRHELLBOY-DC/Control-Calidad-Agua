import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { cuerpoSchema, type CuerpoValues } from "../schemas/cuerpo";
import type { CuerpoAgua } from "../../../types/api";
import { api } from "../../../services/api";
import { useAction } from "../../../hooks/useApi";
import { Field } from "../../../components/shared/forms";
import {
  LocalidadSelects,
  type Ubicacion,
} from "../../../components/shared/LocalidadSelects";
import { MapPicker } from "../../../components/maps/MapPicker";
import { Button } from "../../../components/ui/button";
export function CuerpoForm({
  item,
  ubicacion,
  onClose,
}: {
  item: CuerpoAgua | null;
  ubicacion: Ubicacion;
  onClose: () => void;
}) {
  const [place, setPlace] = useState(ubicacion);
  const {
    register,
    handleSubmit,
    control,
    setValue,
    formState: { errors },
  } = useForm<CuerpoValues>({
    resolver: zodResolver(cuerpoSchema),
    defaultValues: {
      nombre: item?.nombre || "",
      descripcion: item?.descripcion || "",
      tipo: item?.tipo || "RIO",
      comunidadId: item?.comunidadId || 0,
      latitud: item?.latitud ?? -17.78,
      longitud: item?.longitud ?? -63.18,
    },
  });
  const [lat, lng] = useWatch({ control, name: ["latitud", "longitud"] });
  const save = useAction(
    async (v: CuerpoValues) =>
      (
        await api.request<CuerpoAgua>({
          method: item ? "PUT" : "POST",
          url: "/cuerpos-agua" + (item ? "/" + item.id : ""),
          data: v,
        })
      ).data,
    "Cuerpo de agua guardado correctamente",
    onClose,
  );
  return (
    <form onSubmit={handleSubmit((v) => save.mutate(v))} noValidate>
      <div className="form-grid">
        <Field label="Nombre" error={errors.nombre?.message}>
          <input {...register("nombre")} />
        </Field>
        <Field label="Tipo de cuerpo de agua" error={errors.tipo?.message}>
          <select {...register("tipo")}>
            <option value="RIO">Río</option>
            <option value="ARROYO">Arroyo</option>
            <option value="LAGO">Lago</option>
            <option value="HUMEDAL">Humedal</option>
          </select>
        </Field>
        <Field label="Descripción" error={errors.descripcion?.message}>
          <textarea rows={3} {...register("descripcion")} />
        </Field>
        <LocalidadSelects
          value={place}
          onChange={(v) => {
            setPlace(v);
            setValue("comunidadId", v.comunidadId, { shouldValidate: true });
          }}
        />
        {errors.comunidadId && (
          <p className="field-error" role="alert">
            Selecciona una comunidad.
          </p>
        )}
        <Field label="Latitud" error={errors.latitud?.message}>
          <input
            type="number"
            step="any"
            min="-90"
            max="90"
            {...register("latitud", { valueAsNumber: true })}
          />
        </Field>
        <Field label="Longitud" error={errors.longitud?.message}>
          <input
            type="number"
            step="any"
            min="-180"
            max="180"
            {...register("longitud", { valueAsNumber: true })}
          />
        </Field>
      </div>
      <MapPicker
        latitud={lat}
        longitud={lng}
        onChange={(a, b) => {
          setValue("latitud", Number(a.toFixed(7)), { shouldValidate: true });
          setValue("longitud", Number(b.toFixed(7)), { shouldValidate: true });
        }}
      />
      <div className="form-actions">
        <Button variant="outline" onClick={onClose} disabled={save.isPending}>
          Cancelar
        </Button>
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? "Guardando…" : "Guardar cuerpo de agua"}
        </Button>
      </div>
    </form>
  );
}
