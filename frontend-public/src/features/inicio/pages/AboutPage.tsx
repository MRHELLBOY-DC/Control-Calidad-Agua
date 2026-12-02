import {
  Droplets,
  Gauge,
  ClipboardCheck,
  MapPinned,
  FlaskConical,
  Newspaper,
} from "lucide-react";
import { PageHeader } from "../../../components/shared/data";
import { DataNotice } from "../../../components/shared/feedback";
import { usePageMeta } from "../../../hooks/usePageMeta";
export default function AboutPage() {
  usePageMeta(
    "Acerca del proyecto",
    "Proyecto universitario para organizar, revisar y compartir información de monitoreo ambiental de cuerpos de agua.",
  );
  return (
    <div className="container page-space about-page">
      <PageHeader
        title="Conocer el agua para cuidar nuestro entorno"
        description="AquaControl es el nombre provisional de un proyecto universitario: Sistema de Control de Calidad de Agua. No representa a una institución gubernamental ni certifica condiciones sanitarias."
      />
      <section className="about-intro">
        <div>
          <span className="eyebrow">UN PROPÓSITO COMPARTIDO</span>
          <h2>Acercar la información ambiental a la comunidad</h2>
          <p>
            El sistema organiza el monitoreo de ríos, arroyos, lagos y
            humedales. Conecta el trabajo técnico de campo con la revisión
            administrativa y la difusión de resultados comprensibles.
          </p>
          <p>
            Observar cambios a través del tiempo puede apoyar el conocimiento
            del territorio y nuevas preguntas sobre el estado del agua. Los
            datos disponibles deben interpretarse en su contexto y con sus
            limitaciones.
          </p>
        </div>
        <img
          src="/paisaje-agua.svg"
          alt="Ilustración propia de un paisaje con vegetación y un río"
          loading="lazy"
        />
      </section>
      <section>
        <h2>Del territorio a la información pública</h2>
        <div className="process-grid">
          {[
            [
              MapPinned,
              "01",
              "Planificar",
              "Se asignan técnicos y cuerpos de agua a una salida de campo.",
            ],
            [
              FlaskConical,
              "02",
              "Observar y medir",
              "Los técnicos registran turbidez, caudal y evidencias de sus asignaciones.",
            ],
            [
              ClipboardCheck,
              "03",
              "Revisar",
              "Administración revisa los resultados y puede solicitar correcciones.",
            ],
            [
              Newspaper,
              "04",
              "Compartir",
              "Los análisis aprobados se publican. Una publicación retirada deja de estar disponible.",
            ],
          ].map(([Icon, n, title, text]) => {
            const I = Icon as typeof Droplets;
            return (
              <article key={String(n)}>
                <span className="process-number">{String(n)}</span>
                <I size={25} />
                <h3>{String(title)}</h3>
                <p>{String(text)}</p>
              </article>
            );
          })}
        </div>
      </section>
      <section className="interpretation">
        <h2>¿Cómo interpretar las mediciones?</h2>
        <div className="education-grid">
          <article>
            <Droplets size={27} />
            <h3>Turbidez: partículas y luz</h3>
            <p>
              Expresa cuánto dispersan la luz las partículas en suspensión. Se
              mide en NTU. Los rangos de clasificación del proyecto son
              provisionales y no son una norma sanitaria.
            </p>
          </article>
          <article>
            <Gauge size={27} />
            <h3>Caudal: volumen en movimiento</h3>
            <p>
              Se calcula a partir del ancho, profundidad media y velocidad
              media: A = ancho × profundidad y Q = A × velocidad. Se expresa en
              metros cúbicos por segundo.
            </p>
          </article>
          <article>
            <ClipboardCheck size={27} />
            <h3>Una perspectiva limitada</h3>
            <p>
              Las mediciones corresponden a un lugar y momento. No se incluyen
              todavía parámetros como pH, temperatura, oxígeno disuelto ni
              análisis microbiológicos. No permiten determinar por sí solas si
              el agua puede consumirse.
            </p>
          </article>
        </div>
      </section>
      <DataNotice />
    </div>
  );
}
