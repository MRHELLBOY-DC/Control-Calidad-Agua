import { AlertCircle, SearchX, RefreshCw } from "lucide-react";
import { mensajeError } from "../../services/api";
import { Button } from "../ui/button";
export function LoadingSkeleton({
  text = "Consultando información publicada…",
  cards = 3,
}: {
  text?: string;
  cards?: number;
}) {
  return (
    <div className="loading-block" role="status" aria-live="polite">
      <p>{text}</p>
      <div className="skeleton-grid">
        {Array.from({ length: cards }, (_, i) => (
          <div className="skeleton-card" key={i}>
            <div />
            <span />
            <span />
          </div>
        ))}
      </div>
    </div>
  );
}
export function EmptyState({
  title = "Todavía no hay información publicada",
  text = "El equipo del proyecto compartirá resultados después de su revisión.",
}: {
  title?: string;
  text?: string;
}) {
  return (
    <div className="empty-state">
      <SearchX size={33} />
      <h3>{title}</h3>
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
    <div className="empty-state error-state" role="alert">
      <AlertCircle size={30} />
      <h3>No pudimos mostrar esta información</h3>
      <p>{mensajeError(error)}</p>
      {retry && (
        <Button variant="outline" onClick={retry}>
          <RefreshCw size={16} />
          Volver a intentar
        </Button>
      )}
    </div>
  );
}
export function DataNotice() {
  return (
    <p className="data-notice">
      <AlertCircle size={18} />
      <span>
        La turbidez y el caudal describen características del agua.{" "}
        <strong>Estos resultados no certifican su potabilidad.</strong>
      </span>
    </p>
  );
}
