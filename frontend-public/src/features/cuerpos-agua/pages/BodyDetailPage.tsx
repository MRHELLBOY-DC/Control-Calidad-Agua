import { lazy, Suspense } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { MapPin, CalendarDays, ChevronRight, ArrowRight } from "lucide-react";
import { consultar } from "../../../services/api";
import type {
  DetalleCuerpo,
  Archivo,
  Publicacion,
} from "../../../types/public";
import { usePublicPage } from "../../../hooks/usePublicData";
import { usePageMeta } from "../../../hooks/usePageMeta";
import { fecha, tipoNombre } from "../../../utils/format";
import { PublicImage } from "../../../components/shared/PublicImage";
import { WaterStatusBadge } from "../../../components/shared/WaterStatusBadge";
import {
  LoadingSkeleton,
  ErrorState,
  DataNotice,
  EmptyState,
} from "../../../components/shared/feedback";
import { TechnicalResults } from "../../../components/shared/TechnicalResults";
import { MediaGallery } from "../../../components/shared/MediaGallery";
import { Tabs } from "../../../components/shared/Tabs";
import { PublicationCard } from "../../../components/shared/PublicationCard";
import { Pagination } from "../../../components/shared/data";
const History = lazy(() =>
  import("../components/HistorySection").then((m) => ({
    default: m.HistorySection,
  })),
);
const Map = lazy(() =>
  import("../../../components/maps/WaterBodyMap").then((m) => ({
    default: m.WaterBodyMap,
  })),
);
const tabItems = [
  { key: "resumen", label: "Información y resultados" },
  { key: "historial", label: "Historial de análisis" },
  { key: "galeria", label: "Galería multimedia" },
  { key: "publicaciones", label: "Publicaciones" },
];
export default function BodyDetailPage() {
  const { id } = useParams();
  const [url, setUrl] = useSearchParams();
  const tab = tabItems.some((t) => t.key === url.get("seccion"))
    ? url.get("seccion")!
    : "resumen";
  const valid = !!id && /^[1-9]\d*$/.test(id);
  const q = useQuery({
    queryKey: ["public", "cuerpo", Number(id)],
    queryFn: ({ signal }) =>
      consultar<DetalleCuerpo>("/cuerpos-agua/" + id, {}, signal),
    enabled: valid,
  });
  const gallery = useQuery({
    queryKey: ["public", "galeria", id],
    queryFn: ({ signal }) =>
      consultar<Archivo[]>("/cuerpos-agua/" + id + "/galeria", {}, signal),
    enabled: valid && tab === "galeria",
  });
  const page = Math.max(0, Number(url.get("paginaPublicaciones")) || 0);
  const related = usePublicPage<Publicacion>(
    "/publicaciones",
    { cuerpoAguaId: id, page, size: 6, sort: "fechaMuestreo,desc" },
    valid && tab === "publicaciones",
  );
  usePageMeta(
    q.data?.cuerpo.nombre || "Detalle de cuerpo de agua",
    "Ubicación, resultados publicados, evidencias e historial de calidad del agua. No certifica potabilidad.",
  );
  if (!valid)
    return (
      <div className="container page-space">
        <ErrorState
          error={new Error("El identificador del cuerpo de agua no es válido.")}
        />
      </div>
    );
  if (q.isPending || (!q.isError && q.isFetching && !q.isFetchedAfterMount))
    return (
      <div className="container page-space">
        <LoadingSkeleton text="Verificando la información pública vigente…" />
      </div>
    );
  if (q.isError)
    return (
      <div className="container page-space">
        <ErrorState error={q.error} retry={() => q.refetch()} />
      </div>
    );
  const { cuerpo: b, ultimoAnalisis: p } = q.data;
  return (
    <div className="container page-space">
      <nav className="breadcrumbs" aria-label="Ubicación">
        <Link to="/">Inicio</Link>
        <ChevronRight size={14} />
        <Link to="/cuerpos-agua">Cuerpos de agua</Link>
        <ChevronRight size={14} />
        <span>{b.nombre}</span>
      </nav>
      <header className="body-heading">
        <div>
          <span className="eyebrow">
            {tipoNombre[b.tipo]} · {b.departamento.nombre}
          </span>
          <h1>{b.nombre}</h1>
          <p>
            <MapPin size={17} />
            {b.comunidad.nombre} · {b.municipio.nombre} ·{" "}
            {b.departamento.nombre}
          </p>
        </div>
        <WaterStatusBadge value={b.estado} />
      </header>
      <PublicImage
        file={b.imagenPrincipal}
        alt={b.nombre}
        className="body-cover"
        eager
      />
      <div className="last-measurement">
        <CalendarDays size={18} />
        <span>
          Último muestreo publicado:{" "}
          <strong>{fecha(b.fechaUltimoMuestreo)}</strong>
        </span>
      </div>
      <Tabs
        items={tabItems}
        value={tab}
        onChange={(v) =>
          setUrl((prev) => {
            const next = new URLSearchParams(prev);
            next.set("seccion", v);
            return next;
          })
        }
      >
        {tab === "resumen" && (
          <>
            <div className="body-general">
              <section>
                <h2>Sobre este cuerpo de agua</h2>
                <p className="plain-text">{b.descripcion}</p>
                <dl className="geography-grid">
                  <div>
                    <dt>Departamento</dt>
                    <dd>{b.departamento.nombre}</dd>
                  </div>
                  <div>
                    <dt>Municipio</dt>
                    <dd>{b.municipio.nombre}</dd>
                  </div>
                  <div>
                    <dt>Comunidad</dt>
                    <dd>{b.comunidad.nombre}</dd>
                  </div>
                  <div>
                    <dt>Coordenadas</dt>
                    <dd>
                      {b.latitud}, {b.longitud}
                    </dd>
                  </div>
                </dl>
              </section>
              <Suspense fallback={<LoadingSkeleton cards={1} />}>
                <Map bodies={[b]} />
              </Suspense>
            </div>
            <div className="section-heading">
              <div>
                <span className="eyebrow">
                  DATOS DEL ÚLTIMO ANÁLISIS VIGENTE
                </span>
                <h2>Lo que nos cuenta la medición</h2>
              </div>
            </div>
            <TechnicalResults publication={p} />
            {p && (
              <section className="published-note">
                <span className="eyebrow">PUBLICACIÓN ASOCIADA</span>
                <h2>{p.titulo}</h2>
                <p className="plain-text">
                  {p.articulo ||
                    "Esta publicación contiene los resultados técnicos del monitoreo."}
                </p>
                <Link className="text-link" to={"/publicaciones/" + p.id}>
                  Leer publicación completa
                  <ArrowRight size={16} />
                </Link>
              </section>
            )}
          </>
        )}
        {tab === "historial" && (
          <Suspense fallback={<LoadingSkeleton cards={2} />}>
            <History id={b.id} />
          </Suspense>
        )}
        {tab === "galeria" && (
          <>
            <h2 className="subsection-title">Galería del cuerpo de agua</h2>
            {gallery.isPending ? (
              <LoadingSkeleton />
            ) : gallery.isError ? (
              <ErrorState
                error={gallery.error}
                retry={() => gallery.refetch()}
              />
            ) : (
              <MediaGallery files={gallery.data} />
            )}
            <h2 className="subsection-title">
              Evidencias del último análisis publicado
            </h2>
            <MediaGallery files={p?.archivos || []} />
            <DataNotice />
          </>
        )}
        {tab === "publicaciones" &&
          (related.isPending ? (
            <LoadingSkeleton />
          ) : related.isError ? (
            <ErrorState error={related.error} retry={() => related.refetch()} />
          ) : related.data?.content.length ? (
            <>
              <div className="publication-grid">
                {related.data.content.map((publication) => (
                  <PublicationCard
                    key={publication.id}
                    publication={publication}
                  />
                ))}
              </div>
              <Pagination
                page={page}
                size={6}
                total={related.data.totalElements}
                onChange={(v) =>
                  setUrl((prev) => {
                    const next = new URLSearchParams(prev);
                    next.set("paginaPublicaciones", String(v));
                    return next;
                  })
                }
              />
            </>
          ) : (
            <EmptyState />
          ))}
      </Tabs>
    </div>
  );
}
