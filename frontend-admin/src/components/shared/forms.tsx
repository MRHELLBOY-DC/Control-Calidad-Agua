import {
  Children,
  cloneElement,
  isValidElement,
  useId,
  type ReactNode,
  type ReactElement,
} from "react";
export function Field({
  label,
  error,
  children,
  hint,
}: {
  label: string;
  error?: string;
  children: ReactNode;
  hint?: string;
}) {
  const id = useId();
  const described =
    [error ? id + "-error" : "", hint ? id + "-hint" : ""]
      .filter(Boolean)
      .join(" ") || undefined;
  function controls(nodes: ReactNode): ReactNode {
    return Children.map(nodes, (node) => {
      if (!isValidElement(node)) return node;
      const element = node as ReactElement<{
        children?: ReactNode;
        id?: string;
        "aria-describedby"?: string;
        "aria-invalid"?: boolean;
      }>;
      if (["input", "select", "textarea"].includes(String(element.type)))
        return cloneElement(element, {
          id,
          "aria-describedby": described,
          "aria-invalid": !!error,
        });
      return element.props.children
        ? cloneElement(element, {}, controls(element.props.children))
        : element;
    });
  }
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {controls(children)}
      {error && (
        <small id={id + "-error"} role="alert" className="field-error">
          {error}
        </small>
      )}
      {hint && <small id={id + "-hint"}>{hint}</small>}
    </div>
  );
}
export function FormSection({
  number,
  title,
  description,
  children,
}: {
  number: string;
  title: string;
  description?: string;
  children: ReactNode;
}) {
  return (
    <section className="form-section">
      <div className="section-heading">
        <span>{number}</span>
        <div>
          <h2>{title}</h2>
          {description && <p>{description}</p>}
        </div>
      </div>
      <div className="form-grid">{children}</div>
    </section>
  );
}
export function SelectFilter({
  label,
  value,
  onChange,
  children,
  disabled = false,
}: {
  label: string;
  value?: string | number;
  onChange: (v: string) => void;
  children: ReactNode;
  disabled?: boolean;
}) {
  return (
    <label className="filter-field">
      <span>{label}</span>
      <select
        aria-label={label}
        disabled={disabled}
        value={value ?? ""}
        onChange={(e) => onChange(e.target.value)}
      >
        <option value="">Todos</option>
        {children}
      </select>
    </label>
  );
}
