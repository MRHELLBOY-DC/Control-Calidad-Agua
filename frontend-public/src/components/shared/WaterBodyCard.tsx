import { Link } from "react-router-dom";
import { MapPin, ArrowUpRight, CalendarDays } from "lucide-react";
import type { CuerpoAgua } from "../../types/public";
import { fecha, tipoNombre } from "../../utils/format";
import { PublicImage } from "./PublicImage";
import { WaterStatusBadge } from "./WaterStatusBadge";
import { EmptyState } from "./feedback";
export function WaterBodyCard({ body }: { body: CuerpoAgua }) {
  return (
    <article className="water-card">
      <Link
        to={"/cuerpos-agua/" + body.id}
        aria-label={"Conocer " + body.nombre}
      >
        <div className="card-cover">
          <PublicImage file={body.imagenPrincipal} alt={body.nombre} />
          <span className="type-chip">
            {tipoNombre[body.tipo] || body.tipo}
          </span>
        </div>
      </Link>
      <div className="card-content">
        <WaterStatusBadge value={body.estado} />
        <h3>
          <Link to={"/cuerpos-agua/" + body.id}>{body.nombre}</Link>
        </h3>
        <p className="location">
          <MapPin size={15} />
          {body.comunidad.nombre} · {body.municipio.nombre}
        </p>
        <span className="department-name">{body.departamento.nombre}</span>
        <div className="card-bottom">
          <span>
            <CalendarDays size={14} />
            {fecha(body.fechaUltimoMuestreo)}
          </span>
          <Link
            to={"/cuerpos-agua/" + body.id}
            aria-label={"Ver detalles de " + body.nombre}
          >
            Ver detalles
            <ArrowUpRight size={16} />
          </Link>
        </div>
      </div>
    </article>
  );
}
export function WaterBodyGrid({ bodies }: { bodies: CuerpoAgua[] }) {
  return bodies.length ? (
    <div className="water-grid">
      {bodies.map((body) => (
        <WaterBodyCard key={body.id} body={body} />
      ))}
    </div>
  ) : (
    <EmptyState
      title="No encontramos cuerpos de agua"
      text="Prueba cambiando los filtros o el nombre de tu búsqueda."
    />
  );
}
