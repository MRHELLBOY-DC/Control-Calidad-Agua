import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Play, Download, Trash2, Star, Globe, Lock } from "lucide-react";
import { api, get, mensajeError } from "../../services/api";
import type { Archivo } from "../../types/api";
import { useAction } from "../../hooks/useApi";
import {
  useToast,
  ConfirmDialog,
  EmptyState,
  ErrorState,
  LoadingSpinner,
} from "./feedback";
import { Button } from "../ui/button";
import { FileUploader } from "./FileUploader";
function ProtectedPreview({ path, file }: { path: string; file: Archivo }) {
  const video = file.tipoMime.startsWith("video/");
  const [enabled, setEnabled] = useState(!video);
  const [url, setUrl] = useState("");
  const q = useQuery({
    queryKey: ["media", path],
    queryFn: async ({ signal }) =>
      (
        await api.get<Blob>(path, {
          signal,
          responseType: "blob",
          timeout: 180000,
        })
      ).data,
    enabled,
    gcTime: 0,
    staleTime: Infinity,
  });
  useEffect(() => {
    if (!q.data) return;
    const object = URL.createObjectURL(q.data);
    setUrl(object);
    return () => {
      URL.revokeObjectURL(object);
      setUrl("");
    };
  }, [q.data]);
  if (!enabled)
    return (
      <div className="video-placeholder">
        <Play size={27} />
        <Button variant="outline" size="sm" onClick={() => setEnabled(true)}>
          Cargar video protegido
        </Button>
        <small>Se descargará para reproducir de forma segura.</small>
      </div>
    );
  if (q.isPending || (!q.isError && !url))
    return <LoadingSpinner text="Cargando archivo protegido…" />;
  if (q.isError)
    return (
      <div className="media-error" role="alert">
        {mensajeError(q.error)}
        <Button size="sm" variant="ghost" onClick={() => q.refetch()}>
          Reintentar
        </Button>
      </div>
    );
  return video ? (
    <video
      src={url}
      controls
      preload="metadata"
      aria-label={file.nombreOriginal}
    />
  ) : (
    <img src={url} alt={file.nombreOriginal} loading="lazy" />
  );
}
export function MediaGallery({
  resource,
  id,
  editable = false,
}: {
  resource: "cuerpo" | "muestreo-tecnico" | "muestreo-admin";
  id: number;
  editable?: boolean;
}) {
  const body = resource === "cuerpo";
  const base = body
    ? "/cuerpos-agua/" + id
    : resource === "muestreo-tecnico"
      ? "/tecnico/muestreos/" + id
      : "/muestreos/" + id;
  const [deleting, setDeleting] = useState<Archivo | null>(null);
  const toast = useToast();
  const q = useQuery({
    queryKey: ["galeria", base],
    queryFn: ({ signal }) =>
      get<
        Archivo[] | { archivos: Archivo[]; imagenPrincipalId: number | null }
      >(base + "/archivos", undefined, signal),
  });
  const flags = useQuery({
    queryKey: ["visibilidad", id],
    queryFn: ({ signal }) =>
      get<number[]>(base + "/archivos-publicos", undefined, signal),
    enabled: body,
  });
  const remove = useAction(
    async (f: Archivo) => (await api.delete(base + "/archivos/" + f.id)).status,
    "Archivo retirado; si el servicio está temporalmente caído, la eliminación física queda en cola.",
    () => setDeleting(null),
  );
  const main = useAction(
    async (f: Archivo) =>
      api.patch(base + "/imagen-principal", { archivoId: f.id }),
    "Imagen principal actualizada",
  );
  const visible = useAction(
    async (f: Archivo) =>
      api.patch(base + "/archivos/" + f.id + "/visibilidad-publica", {
        publico: !flags.data?.includes(f.id),
      }),
    "Visibilidad pública actualizada",
  );
  const files = q.data
    ? Array.isArray(q.data)
      ? q.data
      : q.data.archivos
    : [];
  const principal =
    q.data && !Array.isArray(q.data) ? q.data.imagenPrincipalId : null;
  async function download(f: Archivo) {
    try {
      const response = await api.get<Blob>(
        base + "/archivos/" + f.id + "/contenido",
        { params: { descargar: true }, responseType: "blob", timeout: 180000 },
      );
      const url = URL.createObjectURL(response.data);
      const a = document.createElement("a");
      a.href = url;
      a.download = f.nombreOriginal;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      toast(mensajeError(e), true);
    }
  }
  return (
    <>
      {editable && <FileUploader path={base + "/archivos"} />}{" "}
      {flags.isError && <ErrorState error={flags.error} />}{" "}
      {q.isPending ? (
        <LoadingSpinner />
      ) : q.isError ? (
        <ErrorState error={q.error} retry={() => q.refetch()} />
      ) : !files.length ? (
        <EmptyState
          title="Sin archivos asociados"
          text="Las fotografías y videos del recurso aparecerán aquí."
        />
      ) : (
        <div className="media-grid">
          {files.map((f) => (
            <article className="media-card" key={f.id}>
              {f.gestionado === false ? (
                <div className="media-error">
                  Referencia histórica: no hay contenido gestionado disponible.
                </div>
              ) : (
                <ProtectedPreview
                  file={f}
                  path={base + "/archivos/" + f.id + "/contenido"}
                />
              )}
              <div className="media-info">
                <strong title={f.nombreOriginal}>{f.nombreOriginal}</strong>
                <small>
                  {(f.tamano / 1048576).toFixed(2)} MB · {f.tipoMime}
                </small>
                <div className="row-actions">
                  <Button
                    variant="ghost"
                    size="icon"
                    disabled={f.gestionado === false}
                    aria-label={"Descargar " + f.nombreOriginal}
                    onClick={() => void download(f)}
                  >
                    <Download size={16} />
                  </Button>
                  {body && (
                    <>
                      <Button
                        variant="ghost"
                        size="icon"
                        disabled={
                          !f.tipoMime.startsWith("image/") ||
                          main.isPending ||
                          f.gestionado === false
                        }
                        aria-label={"Seleccionar principal " + f.id}
                        onClick={() => main.mutate(f)}
                      >
                        <Star
                          size={16}
                          fill={principal === f.id ? "#f59e0b" : "none"}
                          color={
                            principal === f.id ? "#d97706" : "currentColor"
                          }
                        />
                      </Button>
                      <Button
                        variant="ghost"
                        size="icon"
                        disabled={
                          flags.isPending ||
                          flags.isError ||
                          visible.isPending ||
                          f.gestionado === false
                        }
                        aria-label={
                          (flags.data?.includes(f.id)
                            ? "Ocultar del público "
                            : "Hacer público ") + f.id
                        }
                        onClick={() => visible.mutate(f)}
                      >
                        {flags.data?.includes(f.id) ? (
                          <Globe size={16} />
                        ) : (
                          <Lock size={16} />
                        )}
                      </Button>
                    </>
                  )}
                  {editable && (
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label={"Eliminar archivo " + f.id}
                      onClick={() => setDeleting(f)}
                    >
                      <Trash2 size={16} />
                    </Button>
                  )}
                </div>
                {body && (
                  <span className="media-visibility">
                    {flags.data?.includes(f.id)
                      ? "Visible en el portal público"
                      : "Privado"}
                    {principal === f.id ? " · Imagen principal" : ""}
                  </span>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
      <ConfirmDialog
        open={!!deleting}
        onClose={() => setDeleting(null)}
        onConfirm={() => deleting && remove.mutate(deleting)}
        pending={remove.isPending}
        title="Eliminar archivo asociado"
        description="Se retirará su asociación y se solicitará eliminar el archivo del almacenamiento."
      />
    </>
  );
}
