import { useState, useEffect } from "react";
import {
  APIProvider,
  Map,
  AdvancedMarker,
  Pin,
  useMap,
  useApiLoadingStatus,
} from "@vis.gl/react-google-maps";
import { MapPin } from "lucide-react";
export interface Punto {
  latitud: number;
  longitud: number;
  nombre?: string;
  id?: number;
}
function FitBounds({ points }: { points: Punto[] }) {
  const map = useMap();
  useEffect(() => {
    if (!map || points.length < 2) return;
    const bounds = new google.maps.LatLngBounds();
    points.forEach((p) => bounds.extend({ lat: p.latitud, lng: p.longitud }));
    map.fitBounds(bounds, 50);
  }, [map, points]);
  return null;
}
function MapStatus({ onError }: { onError: () => void }) {
  const status = useApiLoadingStatus();
  useEffect(() => {
    if (status === "AUTH_FAILURE" || status === "FAILED") onError();
  }, [status, onError]);
  return null;
}
export function MapPicker({
  latitud,
  longitud,
  onChange,
  points = [],
}: {
  latitud: number;
  longitud: number;
  onChange?: (lat: number, lng: number) => void;
  points?: Punto[];
}) {
  const key = import.meta.env.VITE_GOOGLE_MAPS_API_KEY;
  const [error, setError] = useState(false);
  const [ready, setReady] = useState(false);
  useEffect(() => {
    if (ready || !key) return;
    const timer = setTimeout(() => setError(true), 25000);
    return () => clearTimeout(timer);
  }, [ready, key]);
  const valid =
    Number.isFinite(latitud) &&
    Number.isFinite(longitud) &&
    Math.abs(latitud) <= 90 &&
    Math.abs(longitud) <= 180;
  if (!key || error)
    return (
      <div className="map-fallback" role="status">
        <MapPin size={28} />
        <strong>
          {error
            ? "Google Maps no está disponible"
            : "Configura Google Maps para ver el mapa"}
        </strong>
        <p>
          Puedes{" "}
          {onChange
            ? "ingresar las coordenadas manualmente"
            : "consultar las coordenadas en el detalle"}
          .{" "}
          {error &&
            "Verifica la clave, facturación y los orígenes autorizados."}
        </p>
      </div>
    );
  return (
    <div className="map-wrap" data-map-ready={ready}>
      <APIProvider
        apiKey={key}
        language="es"
        region="BO"
        onError={() => setError(true)}
      >
        <MapStatus onError={() => setError(true)} />
        <Map
          onTilesLoaded={() => setReady(true)}
          defaultCenter={
            valid
              ? { lat: latitud, lng: longitud }
              : { lat: -17.78, lng: -63.18 }
          }
          defaultZoom={10}
          center={
            onChange && valid ? { lat: latitud, lng: longitud } : undefined
          }
          mapId={import.meta.env.VITE_GOOGLE_MAPS_MAP_ID || "DEMO_MAP_ID"}
          gestureHandling="cooperative"
          disableDefaultUI={false}
          onClick={(e) => {
            if (onChange && e.detail.latLng)
              onChange(e.detail.latLng.lat, e.detail.latLng.lng);
          }}
          style={{ width: "100%", height: "100%" }}
        >
          {onChange && valid ? (
            <AdvancedMarker
              position={{ lat: latitud, lng: longitud }}
              draggable
              onDragEnd={(e) =>
                e.latLng && onChange(e.latLng.lat(), e.latLng.lng())
              }
            >
              <Pin
                background="#0284C7"
                borderColor="#0369a1"
                glyphColor="white"
              />
            </AdvancedMarker>
          ) : (
            points.map((p, i) => (
              <AdvancedMarker
                key={p.id ?? i}
                position={{ lat: p.latitud, lng: p.longitud }}
                title={p.nombre}
              >
                <Pin
                  background="#059669"
                  borderColor="#047857"
                  glyphColor="white"
                />
              </AdvancedMarker>
            ))
          )}
          {!onChange && <FitBounds points={points} />}
        </Map>
      </APIProvider>
      {!ready && (
        <span className="map-loading" role="status">
          Cargando Google Maps…
        </span>
      )}
      {onChange && (
        <span className="map-tip">
          Haz clic o arrastra el marcador · También puedes ingresar coordenadas
        </span>
      )}
    </div>
  );
}
