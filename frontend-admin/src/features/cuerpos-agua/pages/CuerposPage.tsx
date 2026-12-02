import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Plus, Pencil } from "lucide-react";
import { get } from "../../../services/api";
import type { CuerpoAgua, Pagina } from "../../../types/api";
import {
  useDepartamentos,
  useMunicipios,
  useComunidades,
} from "../../../hooks/useCatalogos";
import {
  PageHeader,
  DataTable,
  Pagination,
  SearchInput,
  FilterPanel,
  DetailLink,
} from "../../../components/shared/data";
import { SelectFilter } from "../../../components/shared/forms";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { Modal } from "../../../components/ui/dialog";
import { CuerpoForm } from "../components/CuerpoForm";
import { etiqueta } from "../../../utils/format";
export default function CuerposPage() {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [dep, setDep] = useState("");
  const [mun, setMun] = useState("");
  const [com, setCom] = useState("");
  const [tipo, setTipo] = useState("");
  const [editing, setEditing] = useState<CuerpoAgua | null | undefined>();
  const d = useDepartamentos();
  const m = useMunicipios();
  const c = useComunidades();
  const params = {
    nombre: search || undefined,
    departamentoId: dep || undefined,
    municipioId: mun || undefined,
    comunidadId: com || undefined,
    tipo: tipo || undefined,
    page,
    size: 10,
  };
  const q = useQuery({
    queryKey: ["cuerpos-agua", params],
    queryFn: ({ signal }) =>
      get<Pagina<CuerpoAgua>>("/cuerpos-agua", params, signal),
  });
  const community = c.data?.find((x) => x.id === editing?.comunidadId);
  const municipality = m.data?.find((x) => x.id === community?.municipioId);
  return (
    <>
      <PageHeader
        title="Cuerpos de agua"
        description="El territorio, sus fuentes de agua y el historial de su monitoreo."
        action={
          <Button onClick={() => setEditing(null)}>
            <Plus size={18} />
            Registrar cuerpo de agua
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
          <span className="muted">Catálogo ambiental</span>
        </div>
        <FilterPanel>
          <SelectFilter
            label="Departamento"
            value={dep}
            onChange={(v) => {
              setDep(v);
              setMun("");
              setCom("");
              setPage(0);
            }}
          >
            {d.data?.map((x) => (
              <option key={x.id} value={x.id}>
                {x.nombre}
              </option>
            ))}
          </SelectFilter>
          <SelectFilter
            label="Municipio"
            value={mun}
            onChange={(v) => {
              setMun(v);
              setCom("");
              setPage(0);
            }}
          >
            {m.data
              ?.filter((x) => !dep || x.departamentoId === Number(dep))
              .map((x) => (
                <option key={x.id} value={x.id}>
                  {x.nombre}
                </option>
              ))}
          </SelectFilter>
          <SelectFilter
            label="Comunidad"
            value={com}
            onChange={(v) => {
              setCom(v);
              setPage(0);
            }}
          >
            {c.data
              ?.filter(
                (x) =>
                  (!mun || x.municipioId === Number(mun)) &&
                  (!dep ||
                    m.data?.some(
                      (y) =>
                        y.id === x.municipioId &&
                        y.departamentoId === Number(dep),
                    )),
              )
              .map((x) => (
                <option key={x.id} value={x.id}>
                  {x.nombre}
                </option>
              ))}
          </SelectFilter>
          <SelectFilter
            label="Tipo"
            value={tipo}
            onChange={(v) => {
              setTipo(v);
              setPage(0);
            }}
          >
            {["RIO", "ARROYO", "LAGO", "HUMEDAL"].map((x) => (
              <option key={x} value={x}>
                {etiqueta(x)}
              </option>
            ))}
          </SelectFilter>
        </FilterPanel>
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
                  key: "nombre",
                  label: "Cuerpo de agua",
                  render: (r) => (
                    <div className="name-cell">
                      <strong>{r.nombre}</strong>
                      <small>#{r.id}</small>
                    </div>
                  ),
                },
                {
                  key: "tipo",
                  label: "Tipo",
                  render: (r) => (
                    <span className="type-chip">{etiqueta(r.tipo)}</span>
                  ),
                },
                {
                  key: "comunidad",
                  label: "Comunidad",
                  render: (r) =>
                    c.data?.find((x) => x.id === r.comunidadId)?.nombre ||
                    "#" + r.comunidadId,
                },
                {
                  key: "coords",
                  label: "Ubicación",
                  render: (r) => (
                    <span className="code">
                      {r.latitud}, {r.longitud}
                    </span>
                  ),
                },
                {
                  key: "acciones",
                  label: "Acciones",
                  render: (r) => (
                    <div className="row-actions">
                      <DetailLink to={"/cuerpos-agua/" + r.id} />
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={"Editar cuerpo " + r.id}
                        disabled={c.isPending || m.isPending}
                        onClick={() => setEditing(r)}
                      >
                        <Pencil size={16} />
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
        title={editing ? "Editar cuerpo de agua" : "Registrar cuerpo de agua"}
        wide
        description="Selecciona la localidad y ubica el punto de monitoreo."
      >
        {editing !== undefined && (
          <CuerpoForm
            item={editing}
            ubicacion={{
              departamentoId: municipality?.departamentoId || 0,
              municipioId: community?.municipioId || 0,
              comunidadId: editing?.comunidadId || 0,
            }}
            onClose={() => setEditing(undefined)}
          />
        )}
      </Modal>
    </>
  );
}
