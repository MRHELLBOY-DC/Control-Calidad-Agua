import { useParams, Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { CalendarDays, ArrowUpRight, ChevronRight } from "lucide-react";
import { consultar } from "../../../services/api";
import type { Publicacion, DetalleCuerpo } from "../../../types/public";
import { fecha } from "../../../utils/format";
import { usePageMeta } from "../../../hooks/usePageMeta";
import { PublicImage } from "../../../components/shared/PublicImage";
import { TechnicalResults } from "../../../components/shared/TechnicalResults";
import { MediaGallery } from "../../../components/shared/MediaGallery";
import {
  LoadingSkeleton,
  ErrorState,
} from "../../../components/shared/feedback";
export default function PublicationDetailPage() {
  const { id } = useParams();
  const valid = !!id && /^[1-9]\d*$/.test(id);
  const q = useQuery({
    queryKey: ["public", "publicacion", id],
    queryFn: ({ signal }) =>
      consultar<Publicacion>("/publicaciones/" + id, {}, signal),
    enabled: valid,
  });
  const body = useQuery({
    queryKey: ["public", "cuerpo", q.data?.cuerpoAguaId],
    queryFn: ({ signal }) =>
      consultar<DetalleCuerpo>(
        "/cuerpos-agua/" + q.data!.cuerpoAguaId,
        {},
        signal,
      ),
    enabled: !!q.data && !q.isError,
  });
  usePageMeta(
    q.data?.titulo || "Publicación",
    "Artículo informativo y resultados técnicos de una publicación vigente de monitoreo de agua.",
  );
  if (!valid)
    return (
      <div className="container page-space">
        <ErrorState
          error={new Error("La publicación solicitada no es válida.")}
        />
      </div>
    );
  if (q.isPending || (!q.isError && q.isFetching && !q.isFetchedAfterMount))
    return (
      <div className="container page-space">
        <LoadingSkeleton text="Verificando la publicación vigente…" />
      </div>
    );
  if (q.isError)
    return (
      <div className="container page-space">
        <ErrorState error={q.error} retry={() => q.refetch()} />
        <Link className="text-link" to="/publicaciones">
          Volver a publicaciones
        </Link>
      </div>
    );
  const p = q.data;
  const cover =
    p.archivos.find((a) => a.tipoMime.startsWith("image/")) ||
    body.data?.cuerpo.imagenPrincipal;
  return (
    <article className="container page-space publication-detail">
      <nav className="breadcrumbs" aria-label="Ubicación">
        <Link to="/">Inicio</Link>
        <ChevronRight size={14} />
        <Link to="/publicaciones">Publicaciones</Link>
      </nav>
      <header>
        <span className="eyebrow">RESULTADOS REVISADOS Y PUBLICADOS</span>
        <h1>{p.titulo}</h1>
        <div className="article-meta">
          <span>
            <CalendarDays size={16} />
            Publicado el {fecha(p.publicadoEn)}
          </span>
          <span>Muestreo realizado el {fecha(p.fechaMuestreo)}</span>
        </div>
        <Link className="text-link" to={"/cuerpos-agua/" + p.cuerpoAguaId}>
          {body.data?.cuerpo.nombre || "Ver el cuerpo de agua asociado"}
          <ArrowUpRight size={16} />
        </Link>
      </header>
      <PublicImage
        file={cover}
        alt={p.titulo}
        className="article-cover"
        eager
      />
      <div className="article-text">
        <h2>Sobre este monitoreo</h2>
        <p className="plain-text">
          {p.articulo ||
            "Esta publicación comparte los resultados técnicos del muestreo. No se agregó un artículo informativo."}
        </p>
      </div>
      <h2 className="subsection-title">Resultados de la medición</h2>
      <TechnicalResults publication={p} />
      <h2 className="subsection-title">Evidencias del monitoreo publicado</h2>
      <MediaGallery files={p.archivos} />
    </article>
  );
}
