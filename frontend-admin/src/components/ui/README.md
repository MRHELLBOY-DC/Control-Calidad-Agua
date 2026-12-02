# UI institucional

Button y Modal siguen los patrones de shadcn/ui sobre Radix y se adaptan a la identidad del proyecto. El código se mantiene localmente para personalizarlo; no existe un paquete runtime shadcn/ui que deba instalarse.

components.json configura el estilo new-york, Tailwind4 y los alias @. Vite y TypeScript resuelven @/ hacia src/. Referencia: https://ui.shadcn.com/docs/installation/vite .

La composición propia conserva accesibilidad de Radix Dialog, variantes CVA y Slot. No se agregan componentes del registro que no utilice esta etapa.
