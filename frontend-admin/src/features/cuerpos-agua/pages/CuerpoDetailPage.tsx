import { useState } from "react";
import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { get } from "../../../services/api";
import type { CuerpoAgua, Muestreo, Pagina } from "../../../types/api";
import {
  PageHeader,
  Panel,
  DataTable,
  StatusBadge,
  Pagination,
  DetailLink,
} from "../../../components/shared/data";
import {
  LoadingSpinner,
  ErrorState,
} from "../../../components/shared/feedback";
import { MapPicker } from "../../../components/maps/MapPicker";
import { MediaGallery } from "../../../components/shared/MediaGallery";
import { fecha, numero, etiqueta } from "../../../utils/format";
export default function CuerpoDetailPage() {
  const { id } = useParams();
  const [page, setPage] = useState(0);
  const q = useQuery({
    queryKey: ["cuerpo", id],
    queryFn: ({ signal }) =>
      get<CuerpoAgua>("/cuerpos-agua/" + id, undefined, signal),
  });
  const history = useQuery({
    queryKey: ["historial-cuerpo", id, page],
    queryFn: ({ signal }) =>
      get<Pagina<Muestreo>>(
        "/cuerpos-agua/" + id + "/muestreos",
        { page, size: 10 },
        signal,
      ),
  });
  if (q.isPending) return <LoadingSpinner />;
  if (q.isError) return <ErrorState error={q.error} />;
  const b = q.data;
  return (
    <>
      <PageHeader
        title={b.nombre}
        description={etiqueta(b.tipo) + " · Punto de monitoreo #" + b.id}
      />
      <div className="detail-columns">
        <Panel title="Información del cuerpo de agua">
          <p className="description-text">{b.descripcion}</p>
          <dl className="detail-grid">
            <dt>Comunidad</dt>
            <dd>#{b.comunidadId}</dd>
            <dt>Latitud</dt>
            <dd>{b.latitud}</dd>
            <dt>Longitud</dt>
            <dd>{b.longitud}</dd>
            <dt>Actualización</dt>
            <dd>{fecha(b.actualizadoEn)}</dd>
          </dl>
        </Panel>
        <MapPicker latitud={b.latitud} longitud={b.longitud} points={[b]} />
      </div>
      <Panel title="Galería multimedia">
        <p className="panel-note">
          Los archivos son privados por defecto. El globo habilita su consulta
          pública; la estrella selecciona la imagen principal.
        </p>
        <MediaGallery resource="cuerpo" id={b.id} editable />
      </Panel>
      <Panel title="Historial de muestreos">
        {history.isPending ? (
          <LoadingSpinner />
        ) : history.isError ? (
          <ErrorState error={history.error} />
        ) : (
          <>
            <DataTable
              rows={history.data.content}
              rowKey={(r) => r.id}
              columns={[
                {
                  key: "id",
                  label: "Muestreo",
                  render: (r) => (
                    <DetailLink to={"/muestreos/" + r.id}>#{r.id}</DetailLink>
                  ),
                },
                {
                  key: "fecha",
                  label: "Fecha",
                  render: (r) => fecha(r.fechaMuestreo),
                },
                {
                  key: "estado",
                  label: "Estado",
                  render: (r) => <StatusBadge value={r.estado} />,
                },
                {
                  key: "ntu",
                  label: "Turbidez (NTU)",
                  render: (r) => numero(r.turbidez?.ntu),
                },
                {
                  key: "q",
                  label: "Caudal (m³/s)",
                  render: (r) => numero(r.caudal?.caudal),
                },
              ]}
            />
            <Pagination
              page={page}
              total={history.data.totalElements}
              onChange={setPage}
            />
          </>
        )}
      </Panel>
    </>
  );
}
