import { AlertCircle, CheckCircle2, LoaderCircle, SearchX } from "lucide-react";
import { createContext, useContext, useState, type ReactNode } from "react";
import { mensajeError } from "../../services/api";
import { Button } from "../ui/button";
import { Modal } from "../ui/dialog";
const ToastContext = createContext<(s: string, error?: boolean) => void>(
  () => {},
);
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<
    { id: number; text: string; error: boolean }[]
  >([]);
  function notify(text: string, error = false) {
    const id = Date.now() + Math.random();
    setToasts((t) => [...t, { id, text, error }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 6000);
  }
  return (
    <ToastContext.Provider value={notify}>
      {children}
      <div className="toast-stack" aria-live="polite">
        {toasts.map((t) => (
          <div
            key={t.id}
            className={"toast " + (t.error ? "toast-error" : "")}
            role={t.error ? "alert" : "status"}
          >
            {t.error ? <AlertCircle size={20} /> : <CheckCircle2 size={20} />}
            <span>{t.text}</span>
            <button
              aria-label="Cerrar notificación"
              onClick={() => setToasts((v) => v.filter((x) => x.id !== t.id))}
            >
              ×
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}
// eslint-disable-next-line react-refresh/only-export-components
export const useToast = () => useContext(ToastContext);
export function LoadingSpinner({
  text = "Cargando información…",
}: {
  text?: string;
}) {
  return (
    <div className="feedback" role="status">
      <LoaderCircle className="spin" size={25} />
      <p>{text}</p>
    </div>
  );
}
export function ErrorState({
  error,
  retry,
}: {
  error: unknown;
  retry?: () => void;
}) {
  return (
    <div className="feedback error-state" role="alert">
      <AlertCircle size={26} />
      <h3>No pudimos completar la consulta</h3>
      <p>{mensajeError(error)}</p>
      {retry && (
        <Button variant="outline" onClick={retry}>
          Volver a intentar
        </Button>
      )}
    </div>
  );
}
export function EmptyState({
  title = "No hay registros",
  text = "Prueba con otros filtros o registra el primer elemento.",
  action,
}: {
  title?: string;
  text?: string;
  action?: ReactNode;
}) {
  return (
    <div className="feedback">
      <SearchX size={30} />
      <h3>{title}</h3>
      <p>{text}</p>
      {action}
    </div>
  );
}
export function ConfirmDialog({
  open,
  onClose,
  onConfirm,
  title,
  description,
  pending = false,
  destructive = true,
}: {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: string;
  description: string;
  pending?: boolean;
  destructive?: boolean;
}) {
  return (
    <Modal
      open={open}
      onOpenChange={(v) => !v && !pending && onClose()}
      title={title}
      description={description}
    >
      <div className="form-actions">
        <Button variant="outline" disabled={pending} onClick={onClose}>
          Cancelar
        </Button>
        <Button
          variant={destructive ? "destructive" : "default"}
          disabled={pending}
          onClick={onConfirm}
        >
          {pending ? "Procesando…" : "Confirmar"}
        </Button>
      </div>
    </Modal>
  );
}
