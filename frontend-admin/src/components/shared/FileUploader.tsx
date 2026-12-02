import { useState, useRef } from "react";
import { UploadCloud, FileCheck2 } from "lucide-react";
import { useQueryClient } from "@tanstack/react-query";
import { api, mensajeError } from "../../services/api";
import { useToast } from "./feedback";
import { Button } from "../ui/button";
const formats: Record<string, string[]> = {
  "image/jpeg": ["jpg", "jpeg"],
  "image/png": ["png"],
  "image/webp": ["webp"],
  "video/mp4": ["mp4"],
  "video/webm": ["webm"],
};
// eslint-disable-next-line react-refresh/only-export-components
export function validarArchivo(file: File): string | null {
  if (!file.size) return "No se permiten archivos vacíos.";
  const ext = file.name.split(".").pop()?.toLowerCase() || "";
  if (!formats[file.type]?.includes(ext))
    return "Formato no permitido. Usa JPEG, PNG, WEBP, MP4 o WEBM.";
  const image = Number(import.meta.env.VITE_FILE_MAX_IMAGE_BYTES || 10485760),
    video = Number(import.meta.env.VITE_FILE_MAX_VIDEO_BYTES || 104857600);
  if (file.size > (file.type.startsWith("image/") ? image : video))
    return `El archivo supera el límite de ${Math.round((file.type.startsWith("image/") ? image : video) / 1048576)} MB.`;
  return null;
}
export function FileUploader({
  path,
  disabled = false,
  onDone,
}: {
  path: string;
  disabled?: boolean;
  onDone?: () => void;
}) {
  const [busy, setBusy] = useState(false),
    [progress, setProgress] = useState(0),
    [name, setName] = useState(""),
    [error, setError] = useState("");
  const input = useRef<HTMLInputElement>(null);
  const toast = useToast();
  const client = useQueryClient();
  async function upload(files: FileList | null) {
    if (!files?.length) return;
    const list = Array.from(files);
    const invalid = list
      .map((f) => ({ file: f, error: validarArchivo(f) }))
      .find((x) => x.error);
    if (invalid) {
      setError(invalid.file.name + ": " + invalid.error);
      if (input.current) input.current.value = "";
      return;
    }
    setBusy(true);
    setError("");
    try {
      for (const file of list) {
        setName(file.name);
        setProgress(0);
        const data = new FormData();
        data.append("file", file);
        await api.post(path, data, {
          timeout: 180000,
          onUploadProgress: (p) =>
            setProgress(p.total ? Math.round((p.loaded / p.total) * 100) : 0),
        });
      }
      toast("Archivos asociados correctamente");
      onDone?.();
    } catch (e) {
      setError(mensajeError(e));
      toast(mensajeError(e), true);
    } finally {
      setBusy(false);
      if (input.current) input.current.value = "";
      await client.invalidateQueries();
    }
  }
  return (
    <div className="upload-area">
      <UploadCloud size={28} />
      <div>
        <strong>Fotografías y videos del monitoreo</strong>
        <p>
          JPEG, PNG, WEBP · Imágenes hasta{" "}
          {Number(import.meta.env.VITE_FILE_MAX_IMAGE_BYTES || 10485760) /
            1048576}{" "}
          MB · Videos MP4/WEBM hasta{" "}
          {Number(import.meta.env.VITE_FILE_MAX_VIDEO_BYTES || 104857600) /
            1048576}{" "}
          MB
        </p>
      </div>
      <input
        ref={input}
        className="sr-only"
        type="file"
        aria-label="Seleccionar archivos"
        multiple
        accept="image/jpeg,image/png,image/webp,video/mp4,video/webm"
        disabled={busy || disabled}
        onChange={(e) => void upload(e.target.files)}
      />
      <Button
        variant="outline"
        disabled={busy || disabled}
        onClick={() => input.current?.click()}
      >
        <FileCheck2 size={17} />
        {busy ? "Subiendo…" : "Seleccionar archivos"}
      </Button>
      {busy && (
        <div className="upload-progress" role="status">
          <small>
            {name} ·{" "}
            {progress === 100
              ? "Validando contenido en el servidor…"
              : progress + "%"}
          </small>
          <progress max={100} value={progress} />
        </div>
      )}
      {error && (
        <p className="field-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
