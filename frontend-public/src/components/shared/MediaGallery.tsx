import { useState, useEffect, useRef } from "react";
import {
  ChevronLeft,
  ChevronRight,
  Play,
  Expand,
  ImageOff,
} from "lucide-react";
import type { Archivo } from "../../types/public";
import { mediaUrl } from "../../services/api";
import { PublicImage } from "./PublicImage";
import { EmptyState } from "./feedback";
import { Modal } from "../ui/dialog";
import { Button } from "../ui/button";
function PublicVideo({ file }: { file: Archivo }) {
  const [play, setPlay] = useState(false),
    [error, setError] = useState(false);
  const video = useRef<HTMLVideoElement>(null);
  const src = mediaUrl(file);
  if (!src || error)
    return (
      <div className="media-unavailable" role="status">
        <ImageOff />
        <p>Este video ya no está disponible para consulta pública.</p>
      </div>
    );
  return (
    <div className="video-card">
      {play ? (
        <>
          <video
            ref={video}
            src={src}
            controls
            autoPlay
            playsInline
            preload="metadata"
            onError={() => setError(true)}
            aria-label={file.nombreOriginal}
          />
          <Button
            variant="ghost"
            size="sm"
            onClick={() =>
              video.current?.requestFullscreen?.().catch(() => setError(true))
            }
          >
            <Expand size={16} />
            Pantalla completa
          </Button>
        </>
      ) : (
        <button
          className="video-start"
          onClick={() => setPlay(true)}
          aria-label={"Reproducir " + file.nombreOriginal}
        >
          <Play size={29} />
          <strong>Reproducir video</strong>
          <span>{file.nombreOriginal}</span>
          <small>El video se carga solo cuando eliges reproducirlo.</small>
        </button>
      )}
    </div>
  );
}
export function MediaGallery({ files }: { files: Archivo[] }) {
  const photos = files.filter(
    (f) => f.tipoMime.startsWith("image/") && mediaUrl(f),
  );
  const videos = files.filter(
    (f) => f.tipoMime.startsWith("video/") && mediaUrl(f),
  );
  const [active, setActive] = useState<number | null>(null);
  const current = active == null ? null : photos[active];
  useEffect(() => {
    if (active == null) return;
    const key = (e: KeyboardEvent) => {
      if (e.key === "ArrowRight")
        setActive((v) => (v == null ? null : (v + 1) % photos.length));
      if (e.key === "ArrowLeft")
        setActive((v) =>
          v == null ? null : (v - 1 + photos.length) % photos.length,
        );
    };
    document.addEventListener("keydown", key);
    return () => document.removeEventListener("keydown", key);
  }, [active, photos.length]);
  if (!photos.length && !videos.length)
    return (
      <EmptyState
        title="Sin contenido multimedia público"
        text="Solo se muestran fotografías y videos expresamente autorizados o asociados a publicaciones vigentes."
      />
    );
  return (
    <>
      <div className="media-grid">
        {photos.map((f, i) => (
          <button
            key={f.id}
            className="photo-button"
            onClick={() => setActive(i)}
            aria-label={"Ampliar " + f.nombreOriginal}
          >
            <PublicImage file={f} alt={f.nombreOriginal} />
            <span>
              <Expand size={16} />
              {f.nombreOriginal}
            </span>
          </button>
        ))}
        {videos.map((f) => (
          <PublicVideo key={f.id} file={f} />
        ))}
      </div>
      <Modal
        open={!!current}
        onOpenChange={(v) => !v && setActive(null)}
        title={current?.nombreOriginal || "Fotografía del monitoreo"}
        wide
      >
        {current && (
          <>
            <img
              className="lightbox-image"
              src={mediaUrl(current)}
              alt={current.nombreOriginal}
            />
            <div className="lightbox-controls">
              <Button
                variant="outline"
                disabled={photos.length < 2}
                aria-label="Fotografía anterior"
                onClick={() =>
                  setActive((v) =>
                    v == null ? null : (v - 1 + photos.length) % photos.length,
                  )
                }
              >
                <ChevronLeft size={18} />
              </Button>
              <span>
                {(active ?? 0) + 1} de {photos.length}
              </span>
              <Button
                variant="outline"
                disabled={photos.length < 2}
                aria-label="Fotografía siguiente"
                onClick={() =>
                  setActive((v) => (v == null ? null : (v + 1) % photos.length))
                }
              >
                <ChevronRight size={18} />
              </Button>
            </div>
          </>
        )}
      </Modal>
    </>
  );
}
