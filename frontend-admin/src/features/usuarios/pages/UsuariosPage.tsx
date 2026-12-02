import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Pencil, UserRound, Power, Eye } from "lucide-react";
import type { Usuario, Rol } from "../../../types/api";
import { useUsuarios } from "../../../hooks/useCatalogos";
import { useAction } from "../../../hooks/useApi";
import { api } from "../../../services/api";
import { fecha, textoBusqueda } from "../../../utils/format";
import {
  PageHeader,
  DataTable,
  SearchInput,
  Pagination,
  FilterPanel,
  StatusBadge,
} from "../../../components/shared/data";
import { SelectFilter, Field } from "../../../components/shared/forms";
import {
  ConfirmDialog,
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { Modal } from "../../../components/ui/dialog";
function UsuarioForm({
  item,
  onClose,
}: {
  item: Usuario | null;
  onClose: () => void;
}) {
  const schema = z
    .object({
      nombre: z.string().trim().min(1, "Ingresa el nombre").max(100),
      apellido: z.string().trim().min(1, "Ingresa el apellido").max(100),
      email: z.email("Correo inválido").max(254),
      rol: z.enum(["ADMINISTRADOR", "TECNICO"]),
      password: z
        .string()
        .max(72)
        .refine(
          (v) => !v || new TextEncoder().encode(v).length <= 72,
          "Máximo 72 bytes",
        ),
    })
    .refine(
      (v) =>
        item ? !v.password || v.password.length >= 12 : v.password.length >= 12,
      {
        message: "La contraseña debe tener entre 12 y 72 caracteres",
        path: ["password"],
      },
    );
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      nombre: item?.nombre || "",
      apellido: item?.apellido || "",
      email: item?.email || "",
      rol: item?.rol || ("TECNICO" as Rol),
      password: "",
    },
  });
  const save = useAction(
    async (v: z.infer<typeof schema>) =>
      (
        await api.request({
          method: item ? "PUT" : "POST",
          url: "/usuarios" + (item ? "/" + item.id : ""),
          data: { ...v, password: v.password || undefined },
        })
      ).data,
    "Usuario guardado correctamente",
    onClose,
  );
  return (
    <form onSubmit={handleSubmit((v) => save.mutate(v))} noValidate>
      <div className="form-grid">
        <Field label="Nombre" error={errors.nombre?.message}>
          <input {...register("nombre")} />
        </Field>
        <Field label="Apellido" error={errors.apellido?.message}>
          <input {...register("apellido")} />
        </Field>
        <Field label="Correo electrónico" error={errors.email?.message}>
          <input type="email" autoComplete="off" {...register("email")} />
        </Field>
        <Field label="Rol" error={errors.rol?.message}>
          <select {...register("rol")}>
            <option value="TECNICO">Técnico</option>
            <option value="ADMINISTRADOR">Administrador</option>
          </select>
        </Field>
        <Field
          label={item ? "Nueva contraseña (opcional)" : "Contraseña"}
          error={errors.password?.message}
          hint={
            item
              ? "Déjala vacía para conservar la contraseña actual."
              : "Mínimo 12 caracteres; nunca se guarda en el navegador."
          }
        >
          <input
            type="password"
            autoComplete="new-password"
            {...register("password")}
          />
        </Field>
      </div>
      <div className="form-actions">
        <Button variant="outline" onClick={onClose} disabled={save.isPending}>
          Cancelar
        </Button>
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? "Guardando…" : "Guardar usuario"}
        </Button>
      </div>
    </form>
  );
}
export default function UsuariosPage() {
  const q = useUsuarios();
  const [search, setSearch] = useState("");
  const [rol, setRol] = useState("");
  const [estado, setEstado] = useState("");
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Usuario | null | undefined>();
  const [detail, setDetail] = useState<Usuario | null>(null);
  const [changing, setChanging] = useState<Usuario | null>(null);
  const status = useAction(
    async (u: Usuario) =>
      (
        await api.patch("/usuarios/" + u.id + "/estado", {
          estado: u.estado === "ACTIVO" ? "INACTIVO" : "ACTIVO",
        })
      ).data,
    "Estado del usuario actualizado",
    () => setChanging(null),
  );
  const rows = (q.data || []).filter(
    (u) =>
      (!rol || u.rol === rol) &&
      (!estado || u.estado === estado) &&
      textoBusqueda([u.nombre, u.apellido, u.email].join(" ")).includes(
        textoBusqueda(search),
      ),
  );
  return (
    <>
      <PageHeader
        title="Equipo de monitoreo"
        description="Administra los accesos y las personas que cuidan el agua."
        action={
          <Button onClick={() => setEditing(null)}>
            <Plus size={18} />
            Registrar usuario
          </Button>
        }
      />
      <section className="panel">
        <div className="list-toolbar">
          <SearchInput
            value={search}
            placeholder="Buscar por nombre o correo…"
            onChange={(v) => {
              setSearch(v);
              setPage(0);
            }}
          />
          <span className="muted">
            <UserRound size={17} />
            {q.data?.length ?? "…"} usuarios
          </span>
        </div>
        <FilterPanel>
          <SelectFilter
            label="Rol"
            value={rol}
            onChange={(v) => {
              setRol(v);
              setPage(0);
            }}
          >
            <option value="ADMINISTRADOR">Administrador</option>
            <option value="TECNICO">Técnico</option>
          </SelectFilter>
          <SelectFilter
            label="Estado"
            value={estado}
            onChange={(v) => {
              setEstado(v);
              setPage(0);
            }}
          >
            <option value="ACTIVO">Activo</option>
            <option value="INACTIVO">Inactivo</option>
          </SelectFilter>
        </FilterPanel>
        {q.isPending ? (
          <LoadingSpinner text="Cargando todas las páginas de usuarios…" />
        ) : q.isError ? (
          <ErrorState error={q.error} retry={() => q.refetch()} />
        ) : (
          <>
            <DataTable
              rows={rows.slice(page * 10, page * 10 + 10)}
              rowKey={(u) => u.id}
              columns={[
                {
                  key: "persona",
                  label: "Usuario",
                  render: (u) => (
                    <div className="person-cell">
                      <span className="avatar small">
                        {u.nombre[0]}
                        {u.apellido[0]}
                      </span>
                      <div>
                        <strong>
                          {u.nombre} {u.apellido}
                        </strong>
                        <small>{u.email}</small>
                      </div>
                    </div>
                  ),
                },
                {
                  key: "rol",
                  label: "Rol",
                  render: (u) =>
                    u.rol === "ADMINISTRADOR" ? "Administrador" : "Técnico",
                },
                {
                  key: "estado",
                  label: "Estado",
                  render: (u) => <StatusBadge value={u.estado} />,
                },
                {
                  key: "fecha",
                  label: "Registro",
                  render: (u) => fecha(u.creadoEn),
                },
                {
                  key: "acciones",
                  label: "Acciones",
                  render: (u) => (
                    <div className="row-actions">
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={"Ver usuario " + u.id}
                        onClick={() => setDetail(u)}
                      >
                        <Eye size={16} />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={"Editar usuario " + u.id}
                        onClick={() => setEditing(u)}
                      >
                        <Pencil size={16} />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={
                          (u.estado === "ACTIVO" ? "Desactivar" : "Reactivar") +
                          " usuario " +
                          u.id
                        }
                        onClick={() => setChanging(u)}
                      >
                        <Power size={16} />
                      </Button>
                    </div>
                  ),
                },
              ]}
            />
            <Pagination page={page} total={rows.length} onChange={setPage} />
          </>
        )}
      </section>
      <Modal
        open={editing !== undefined}
        onOpenChange={(v) => !v && setEditing(undefined)}
        title={editing ? "Editar usuario" : "Registrar usuario"}
        description="Los permisos se verifican también en el backend."
      >
        {editing !== undefined && (
          <UsuarioForm item={editing} onClose={() => setEditing(undefined)} />
        )}
      </Modal>
      <Modal
        open={!!detail}
        onOpenChange={(v) => !v && setDetail(null)}
        title="Detalle del usuario"
      >
        {detail && (
          <dl className="detail-grid">
            <dt>Nombre</dt>
            <dd>
              {detail.nombre} {detail.apellido}
            </dd>
            <dt>Correo</dt>
            <dd>{detail.email}</dd>
            <dt>Rol</dt>
            <dd>{detail.rol}</dd>
            <dt>Estado</dt>
            <dd>
              <StatusBadge value={detail.estado} />
            </dd>
            <dt>Actualizado</dt>
            <dd>{fecha(detail.actualizadoEn)}</dd>
          </dl>
        )}
      </Modal>
      <ConfirmDialog
        destructive={changing?.estado === "ACTIVO"}
        open={!!changing}
        onClose={() => setChanging(null)}
        onConfirm={() => changing && status.mutate(changing)}
        pending={status.isPending}
        title={
          changing?.estado === "ACTIVO"
            ? "Desactivar usuario"
            : "Reactivar usuario"
        }
        description={
          changing?.estado === "ACTIVO"
            ? "El usuario perderá acceso y sus sesiones dejarán de ser válidas."
            : "El usuario podrá volver a iniciar sesión."
        }
      />
    </>
  );
}
