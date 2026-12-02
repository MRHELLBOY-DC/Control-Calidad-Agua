import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ArrowUpRight, CalendarDays } from "lucide-react";
import type { Publicacion, DetalleCuerpo } from "../../types/public";
import { consultar } from "../../services/api";
import { fecha, resumen } from "../../utils/format";
import { PublicImage } from "./PublicImage";
export function PublicationCard({
  publication: p,
}: {
  publication: Publicacion;
}) {
  // Una lectura compartida por cuerpo; no se consultan evidencias privadas ni un catálogo entero para una tarjeta.
  const body = useQuery({
    queryKey: ["public", "cuerpo", p.cuerpoAguaId],
    queryFn: ({ signal }) =>
      consultar<DetalleCuerpo>("/cuerpos-agua/" + p.cuerpoAguaId, {}, signal),
  });
  return (
    <article className="publication-card">
      <Link to={"/publicaciones/" + p.id} aria-label={"Leer " + p.titulo}>
        <PublicImage file={body.data?.cuerpo.imagenPrincipal} alt={p.titulo} />
      </Link>
      <div>
        <span className="article-category">MONITOREO PUBLICADO</span>
        <h3>
          <Link to={"/publicaciones/" + p.id}>{p.titulo}</Link>
        </h3>
        <p>{resumen(p.articulo)}</p>
        <Link className="body-reference" to={"/cuerpos-agua/" + p.cuerpoAguaId}>
          {body.data?.cuerpo.nombre || "Cuerpo de agua #" + p.cuerpoAguaId}
        </Link>
        <div className="article-bottom">
          <span>
            <CalendarDays size={14} />
            {fecha(p.publicadoEn)}
          </span>
          <Link to={"/publicaciones/" + p.id}>
            Leer publicación
            <ArrowUpRight size={15} />
          </Link>
        </div>
      </div>
    </article>
  );
}
