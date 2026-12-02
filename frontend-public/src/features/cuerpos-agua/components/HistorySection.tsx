import { useState } from "react";
import { Link } from "react-router-dom";
import { usePublicCollection } from "../../../hooks/usePublicData";
import type { Historico } from "../../../types/public";
import { fecha, numero } from "../../../utils/format";
import {
  TurbidityChart,
  FlowChart,
} from "../../../components/charts/HistoryCharts";
import {
  LoadingSkeleton,
  ErrorState,
  EmptyState,
} from "../../../components/shared/feedback";
import { WaterStatusBadge } from "../../../components/shared/WaterStatusBadge";
import { Pagination } from "../../../components/shared/data";
export function HistorySection({ id }: { id: number }) {
  const [from, setFrom] = useState(""),
    [to, setTo] = useState(""),
    [page, setPage] = useState(0);
  const valid = !from || !to || from <= to;
  const q = usePublicCollection<Historico>(
    "/cuerpos-agua/" + id + "/historial",
    {
      fechaInicio: from || undefined,
      fechaFin: to || undefined,
      sort: "fechaMuestreo,asc",
    },
    valid,
  );
  const rows = q.data
    ? [...q.data].sort(
        (a, b) =>
          a.fechaMuestreo.localeCompare(b.fechaMuestreo) ||
          a.publicacionId - b.publicacionId,
      )
    : [];
  return (
    <section className="history-section">
      <div className="history-filter">
        <div>
          <h2>Una mirada a través del tiempo</h2>
          <p>
            Solo mediciones con publicaciones vigentes, ordenadas por fecha de
            muestreo.
          </p>
        </div>
        <label>
          Desde
          <input
            type="date"
            value={from}
            onChange={(e) => {
              setFrom(e.target.value);
              setPage(0);
            }}
          />
        </label>
        <label>
          Hasta
          <input
            type="date"
            value={to}
            min={from || undefined}
            onChange={(e) => {
              setTo(e.target.value);
              setPage(0);
            }}
          />
        </label>
      </div>
      {!valid ? (
        <p className="form-error" role="alert">
          La fecha final no puede ser anterior a la inicial.
        </p>
      ) : q.isPending ? (
        <LoadingSkeleton
          text="Consultando todas las páginas del historial…"
          cards={2}
        />
      ) : q.isError ? (
        <ErrorState error={q.error} retry={() => q.refetch()} />
      ) : !rows.length ? (
        <EmptyState
          title="Sin mediciones publicadas en este período"
          text="Prueba con otro rango de fechas. Los valores ausentes no se representan como cero."
        />
      ) : (
        <>
          <p className="collection-note">
            {rows.length} mediciones publicadas incluidas en los gráficos.
          </p>
          <div className="charts-grid">
            <TurbidityChart rows={rows} />
            <FlowChart rows={rows} />
          </div>
          <div className="table-panel">
            <div className="table-scroll">
              <table>
                <caption>Historial de mediciones publicadas</caption>
                <thead>
                  <tr>
                    <th scope="col">Fecha de muestreo</th>
                    <th scope="col">Turbidez (NTU)</th>
                    <th scope="col">Clasificación</th>
                    <th scope="col">Caudal (m³/s)</th>
                    <th scope="col">Publicación</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.slice(page * 10, page * 10 + 10).map((r) => (
                    <tr key={r.publicacionId}>
                      <td>{fecha(r.fechaMuestreo)}</td>
                      <td>{numero(r.ntu, 6)}</td>
                      <td>
                        <WaterStatusBadge value={r.clasificacion} />
                      </td>
                      <td>{numero(r.caudal, 6)}</td>
                      <td>
                        <Link to={"/publicaciones/" + r.publicacionId}>
                          {r.titulo}
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={page}
              total={rows.length}
              size={10}
              onChange={setPage}
            />
          </div>
        </>
      )}
    </section>
  );
}
