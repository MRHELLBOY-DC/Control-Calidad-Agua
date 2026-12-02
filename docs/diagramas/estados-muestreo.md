# Estados del muestreo

```mermaid
stateDiagram-v2
    [*] --> BORRADOR: Técnico asignado / registro
    BORRADOR --> PENDIENTE_REVISION: Técnico / ambos análisis completos
    PENDIENTE_REVISION --> OBSERVADO: Administrador / motivo obligatorio
    OBSERVADO --> PENDIENTE_REVISION: Técnico / corregir y reenviar
    PENDIENTE_REVISION --> APROBADO: Administrador / aprobar
    APROBADO --> PUBLICADO: Reservado / futura publicación
```

Solo BORRADOR y OBSERVADO permiten corregir fecha, observaciones, análisis y referencias. OBSERVADO mantiene su estado al guardar una corrección. Cada envío/revisión conserva actor y fecha en un historial inmutable; observar también conserva el motivo. No se acepta repetir o saltar estados. Los datos del técnico permanecen durante la decisión administrativa.

No hay endpoint de publicación. APROBADO y PUBLICADO no son editables por el técnico. Un registro privado nunca se incorpora al portal por haber sido aprobado.
