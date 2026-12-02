import { useState, useEffect, useMemo } from "react";
import { Link } from "react-router-dom";
import {
  APIProvider,
  Map,
  AdvancedMarker,
  Pin,
  InfoWindow,
  useMap,
  useApiLoadingStatus,
} from "@vis.gl/react-google-maps";
import { MapPin, ArrowUpRight } from "lucide-react";
import type { CuerpoAgua } from "../../types/public";
import { estados, estadosOrden } from "../../utils/status";
import { tipoNombre } from "../../utils/format";
import { PublicImage } from "../shared/PublicImage";
import { WaterStatusBadge } from "../shared/WaterStatusBadge";
function Fit({ bodies }: { bodies: CuerpoAgua[] }) {
  const map = useMap();
  useEffect(() => {
    if (!map || !bodies.length) return;
    if (bodies.length === 1) {
      map.setCenter({ lat: bodies[0].latitud, lng: bodies[0].longitud });
      map.setZoom(11);
      return;
    }
    const bounds = new google.maps.LatLngBounds();
    bodies.forEach((b) => bounds.extend({ lat: b.latitud, lng: b.longitud }));
    map.fitBounds(bounds, 55);
  }, [map, bodies]);
  return null;
}
function MapStatus({ onError }: { onError: () => void }) {
  const status = useApiLoadingStatus();
  useEffect(() => {
    if (status === "AUTH_FAILURE" || status === "FAILED") onError();
  }, [status, onError]);
  return null;
}
export function MapLegend() {
  return (
    <div className="map-legend" aria-label="Leyenda de turbidez">
      {estadosOrden.map((key) => (
        <span key={key}>
          <i style={{ background: estados[key].color }} />
          {estados[key].label}
        </span>
      ))}
    </div>
  );
}
export function WaterBodyMap({
  bodies,
  large = false,
}: {
  bodies: CuerpoAgua[];
  large?: boolean;
}) {
  const key = import.meta.env.VITE_GOOGLE_MAPS_API_KEY;
  const [error, setError] = useState(false),
    [ready, setReady] = useState(false),
    [selected, setSelected] = useState<number | null>(null);
  const active = bodies.find((b) => b.id === selected);
  const valid = useMemo(
    () =>
      bodies.filter(
        (b) =>
          Number.isFinite(b.latitud) &&
          Number.isFinite(b.longitud) &&
          Math.abs(b.latitud) <= 90 &&
          Math.abs(b.longitud) <= 180,
      ),
    [bodies],
  );
  const signature = valid
    .map((b) => b.id + ":" + b.latitud + ":" + b.longitud)
    .join("|");
  useEffect(() => {
    if (ready || !key) return;
    const timer = setTimeout(() => setError(true), 25000);
    return () => clearTimeout(timer);
  }, [ready, key]);
  return (
    <div className={"map-block " + (large ? "map-large" : "")}>
      {!key || error ? (
        <div className="map-fallback" role="status">
          <MapPin size={34} />
          <h3>El mapa no está disponible en este momento</h3>
          <p>
            Los cuerpos de agua y sus coordenadas siguen disponibles en el
            listado y sus detalles.
          </p>
          <Link to="/cuerpos-agua">
            Explorar el catálogo
            <ArrowUpRight size={17} />
          </Link>
        </div>
      ) : (
        <div className="google-map" data-map-ready={ready}>
          <APIProvider
            apiKey={key}
            language="es"
            region="BO"
            onError={() => setError(true)}
          >
            <MapStatus onError={() => setError(true)} />
            <Map
              defaultCenter={{ lat: -16.29, lng: -63.59 }}
              defaultZoom={5}
              mapId={import.meta.env.VITE_GOOGLE_MAPS_MAP_ID || "DEMO_MAP_ID"}
              gestureHandling="cooperative"
              onTilesLoaded={() => setReady(true)}
              style={{ width: "100%", height: "100%" }}
            >
              {valid.map((b) => (
                <AdvancedMarker
                  key={b.id}
                  position={{ lat: b.latitud, lng: b.longitud }}
                  title={b.nombre + " · " + estados[b.estado].label}
                  onClick={() => setSelected(b.id)}
                >
                  <Pin
                    background={estados[b.estado].color}
                    borderColor="#ffffff"
                    glyphColor="#ffffff"
                  />
                </AdvancedMarker>
              ))}
              <Fit key={signature} bodies={valid} />
              {active && (
                <InfoWindow
                  position={{ lat: active.latitud, lng: active.longitud }}
                  onCloseClick={() => setSelected(null)}
                  headerContent={active.nombre}
                >
                  <div className="map-info">
                    <PublicImage
                      file={active.imagenPrincipal}
                      alt={active.nombre}
                    />
                    <WaterStatusBadge value={active.estado} />
                    <p>
                      {tipoNombre[active.tipo]} · {active.comunidad.nombre}
                    </p>
                    <Link to={"/cuerpos-agua/" + active.id}>
                      Conocer este cuerpo de agua
                      <ArrowUpRight size={15} />
                    </Link>
                  </div>
                </InfoWindow>
              )}
            </Map>
          </APIProvider>
          {!ready && (
            <span className="map-loading" role="status">
              Cargando Google Maps…
            </span>
          )}
        </div>
      )}
      <MapLegend />
      {valid.length !== bodies.length && (
        <p className="collection-note">
          {bodies.length - valid.length} registros no tienen coordenadas
          válidas. Se conservan en el listado.
        </p>
      )}
    </div>
  );
}
