import { useState } from "react";
import type { Archivo } from "../../types/public";
import { mediaUrl } from "../../services/api";
export function PublicImage({
  file,
  alt,
  className = "",
  eager = false,
}: {
  file?: Archivo | null;
  alt: string;
  className?: string;
  eager?: boolean;
}) {
  const src = mediaUrl(file);
  const [failed, setFailed] = useState<string | null>(null);
  const usable = src && failed !== src;
  return (
    <div className={"public-image " + className}>
      <img
        src={usable ? src : "/paisaje-agua.svg"}
        alt={
          usable
            ? alt
            : "Ilustración de un paisaje acuático; sin fotografía pública disponible"
        }
        loading={eager ? "eager" : "lazy"}
        decoding="async"
        onError={() => src && setFailed(src)}
      />
      {!usable && (
        <span className="illustration-label">
          Ilustración · sin fotografía disponible
        </span>
      )}
    </div>
  );
}
