import { useId } from "react";
import type { ReactNode } from "react";
export function Tabs({
  items,
  value,
  onChange,
  children,
}: {
  items: { key: string; label: string }[];
  value: string;
  onChange: (v: string) => void;
  children: ReactNode;
}) {
  const id = useId();
  return (
    <>
      <div
        className="public-tabs"
        role="tablist"
        aria-label="Información del cuerpo de agua"
      >
        {items.map((item, i) => (
          <button
            key={item.key}
            role="tab"
            id={id + "-" + item.key}
            aria-controls={id + "-panel"}
            aria-selected={value === item.key}
            tabIndex={value === item.key ? 0 : -1}
            onClick={() => onChange(item.key)}
            onKeyDown={(e) => {
              let n: number;
              if (e.key === "ArrowRight") n = (i + 1) % items.length;
              else if (e.key === "ArrowLeft")
                n = (i - 1 + items.length) % items.length;
              else if (e.key === "Home") n = 0;
              else if (e.key === "End") n = items.length - 1;
              else return;
              e.preventDefault();
              onChange(items[n].key);
              document.getElementById(id + "-" + items[n].key)?.focus();
            }}
          >
            {item.label}
          </button>
        ))}
      </div>
      <div
        id={id + "-panel"}
        role="tabpanel"
        aria-labelledby={id + "-" + value}
        tabIndex={0}
      >
        {children}
      </div>
    </>
  );
}
