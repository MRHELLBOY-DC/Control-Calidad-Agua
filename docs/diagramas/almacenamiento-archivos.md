# Publicación y retirada de archivos

```mermaid
flowchart TD
    R[Entrada multipart] --> N[Nombre seguro y UUID controlado]
    N --> T[Copiar a staging con límite y SHA-256]
    T --> I[Inspeccionar imagen o contenedor real]
    I --> M[Escribir metadata.json junto al binario]
    M --> A{UUID sin objeto ni cancelación}
    A -->|Sí| P[Movimiento atómico a objects/UUID]
    A -->|Misma clave y contenido| E[Devolver objeto existente]
    A -->|Clave incompatible o cancelada| X[Rechazar 409 y limpiar staging]
    T -->|Error| C[Eliminar temporal]
    I -->|Error| C
    M -->|Error| C
    P --> L[Contenido autorizado mediante backend]
```

```mermaid
sequenceDiagram
    actor U as Usuario autorizado
    participant B as Backend
    participant DB as MySQL
    participant F as file-service
    participant V as Volumen
    U->>B: DELETE asociación
    B->>DB: Bloquear y validar pertenencia/editabilidad
    B->>DB: Retirar asociación + BORRADO_PENDIENTE
    B->>F: DELETE UUID + credencial de servicio
    alt file-service disponible
        F->>V: Persistir deleted/UUID.deleted
        F->>V: Retirar objeto a trash y limpiar
        F-->>B: 204
        B->>DB: COMPLETADA
        B-->>U: 204
    else No disponible o falla almacenamiento
        B-->>U: 202, borrado pendiente
        Note over B,DB: Estado durable, sin asociación accesible al usuario
        B->>F: Reintentar DELETE tras recuperación
        F->>V: Marca durable incluso si el UUID aún no existe
        B->>DB: COMPLETADA o CANCELADA
    end
```

Los metadatos y bytes activos se conservan en el mismo volumen nombrado. Al recrear el contenedor, el directorio activo vuelve a leerse; la recuperación limpia staging abandonado y trash. Las cancelaciones evitan cargas tardías. No se guardan bytes en MySQL ni se usan nombres del usuario como rutas.
