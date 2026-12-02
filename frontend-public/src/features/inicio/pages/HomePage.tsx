import { Link } from "react-router-dom";
import {
  MapPinned,
  Users,
  Waves,
  FlaskConical,
  ArrowRight,
  Droplets,
  Gauge,
  BookOpen,
  Compass,
} from "lucide-react";
import { useEstadisticas, usePublicPage } from "../../../hooks/usePublicData";
import type { CuerpoAgua, Publicacion } from "../../../types/public";
import { HeroSection } from "../components/HeroSection";
import {
  StatisticsCard,
  SectionHeading,
} from "../../../components/shared/data";
import { WaterBodyGrid } from "../../../components/shared/WaterBodyCard";
import { PublicationCard } from "../../../components/shared/PublicationCard";
import {
  LoadingSkeleton,
  ErrorState,
  EmptyState,
  DataNotice,
} from "../../../components/shared/feedback";
import { Button } from "../../../components/ui/button";
import { numero } from "../../../utils/format";
import { usePageMeta } from "../../../hooks/usePageMeta";
export default function HomePage() {
  usePageMeta(
    "Conoce nuestros cuerpos de agua",
    "Explora cuerpos de agua y consulta análisis publicados de turbidez y caudal. Proyecto universitario, sin certificación sanitaria.",
  );
  const stats = useEstadisticas(),
    bodies = usePublicPage<CuerpoAgua>("/cuerpos-agua", {
      page: 0,
      size: 3,
      sort: "fechaUltimoMuestreo,desc",
    }),
    publications = usePublicPage<Publicacion>("/publicaciones", {
      page: 0,
      size: 3,
      sort: "publicadoEn,desc",
    });
  return (
    <>
      <HeroSection />
      <section
        className="container stats-strip"
        aria-label="Indicadores del sistema"
      >
        {stats.isPending ? (
          <LoadingSkeleton cards={4} />
        ) : stats.isError ? (
          <ErrorState error={stats.error} retry={() => stats.refetch()} />
        ) : (
          <div className="stats-grid">
            {[
              [
                stats.data.departamentos,
                "Departamentos registrados",
                MapPinned,
              ],
              [stats.data.comunidades, "Comunidades registradas", Users],
              [stats.data.cuerposAgua, "Cuerpos de agua", Waves],
              [stats.data.publicaciones, "Análisis publicados", FlaskConical],
            ].map(([value, label, Icon]) => {
              const I = Icon as typeof Waves;
              return (
                <StatisticsCard
                  key={String(label)}
                  value={numero(value as number, 0)}
                  label={String(label)}
                  icon={<I size={23} />}
                />
              );
            })}
          </div>
        )}
      </section>
      <section className="container section-space">
        <SectionHeading
          eyebrow="EXPLORA NUESTRO ENTORNO"
          title="Cada cuerpo de agua tiene una historia"
          description="Conoce los puntos registrados y sus últimos resultados publicados."
          action={
            <Link className="text-link" to="/cuerpos-agua">
              Ver todo el catálogo
              <ArrowRight size={16} />
            </Link>
          }
        />
        {bodies.isPending ? (
          <LoadingSkeleton />
        ) : bodies.isError ? (
          <ErrorState error={bodies.error} retry={() => bodies.refetch()} />
        ) : (
          <WaterBodyGrid bodies={bodies.data.content} />
        )}
        <DataNotice />
      </section>
      <section className="map-invitation">
        <div className="container map-invitation-grid">
          <div className="map-invitation-icon" aria-hidden="true">
            <Compass size={96} strokeWidth={1} />
            <Waves size={100} strokeWidth={1} />
          </div>
          <div>
            <span className="eyebrow">UNA MIRADA AL TERRITORIO</span>
            <h2>Descubre el agua que nos rodea</h2>
            <p>
              Ubica los cuerpos de agua en el mapa, filtra por localidad y
              conoce la clasificación de su último muestreo publicado.
            </p>
            <Button asChild>
              <Link to="/mapa">
                <MapPinned size={18} />
                Explorar el mapa
                <ArrowRight size={16} />
              </Link>
            </Button>
          </div>
        </div>
      </section>
      <section className="container section-space">
        <SectionHeading
          eyebrow="INFORMACIÓN QUE SE COMPARTE"
          title="Lo más reciente del monitoreo"
          description="Análisis revisados y artículos para comprender los resultados."
          action={
            <Link to="/publicaciones" className="text-link">
              Todas las publicaciones
              <ArrowRight size={16} />
            </Link>
          }
        />
        {publications.isPending ? (
          <LoadingSkeleton />
        ) : publications.isError ? (
          <ErrorState
            error={publications.error}
            retry={() => publications.refetch()}
          />
        ) : !publications.data.content.length ? (
          <EmptyState title="Las próximas publicaciones aparecerán aquí" />
        ) : (
          <div className="publication-grid">
            {publications.data.content.map((p) => (
              <PublicationCard key={p.id} publication={p} />
            ))}
          </div>
        )}
      </section>
      <section className="education-section">
        <div className="container">
          <SectionHeading
            eyebrow="COMPRENDER PARA PARTICIPAR"
            title="Hablemos del agua"
            description="Conceptos sencillos para interpretar la información del portal."
          />
          <div className="education-grid">
            {[
              [
                Droplets,
                "¿Qué nos dice la turbidez?",
                "Las partículas en el agua dispersan la luz. La turbidez expresa esta característica y se mide en NTU.",
              ],
              [
                Gauge,
                "El movimiento del agua",
                "El caudal indica cuánto volumen de agua atraviesa una sección por segundo. Se expresa en m³/s.",
              ],
              [
                BookOpen,
                "Una medición, parte de la historia",
                "El monitoreo y su revisión ayudan a observar cambios. Estas mediciones por sí solas no determinan la potabilidad.",
              ],
            ].map(([Icon, title, text]) => {
              const I = Icon as typeof Waves;
              return (
                <article key={String(title)}>
                  <span>
                    <I size={25} />
                  </span>
                  <h3>{String(title)}</h3>
                  <p>{String(text)}</p>
                  <Link className="text-link" to="/acerca">
                    Conocer más
                    <ArrowRight size={15} />
                  </Link>
                </article>
              );
            })}
          </div>
        </div>
      </section>
    </>
  );
}
