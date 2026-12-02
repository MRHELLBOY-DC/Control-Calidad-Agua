import { Link } from "react-router-dom";
import { ArrowUpRight, MapPinned, Leaf, ArrowRight } from "lucide-react";
import { Button } from "../../../components/ui/button";
export function HeroSection() {
  return (
    <section className="hero-section">
      <div className="container hero-grid">
        <div className="hero-copy">
          <span className="hero-label">
            <Leaf size={14} />
            CONOCER EL AGUA, CUIDAR EL FUTURO
          </span>
          <h1>
            Conoce el estado de nuestros <em>cuerpos de agua.</em>
          </h1>
          <p>
            Explora ríos, lagos, arroyos y humedales. Consulta mediciones
            revisadas y descubre lo que nos cuentan sobre nuestro entorno.
          </p>
          <div className="hero-actions">
            <Button asChild>
              <Link to="/cuerpos-agua">
                Explorar cuerpos de agua
                <ArrowUpRight size={18} />
              </Link>
            </Button>
            <Button asChild variant="outline">
              <Link to="/mapa">
                <MapPinned size={18} />
                Ver mapa interactivo
              </Link>
            </Button>
          </div>
          <Link to="/acerca" className="hero-footnote">
            Información ambiental al alcance de todos
            <ArrowRight size={14} />
          </Link>
        </div>
        <div className="hero-visual">
          <img
            src="/paisaje-agua.svg"
            alt="Ilustración propia de un río entre montañas y vegetación"
            fetchPriority="high"
          />
          <div className="hero-visual-label">
            <span className="live-dot" />
            <div>
              <strong>El agua conecta nuestro territorio</strong>
              <small>Observación · Ciencia · Comunidad</small>
            </div>
          </div>
          <span className="hero-art-caption">Ilustración del proyecto</span>
        </div>
      </div>
    </section>
  );
}
