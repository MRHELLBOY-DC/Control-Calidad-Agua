# Flujo y estados de publicación

```mermaid
sequenceDiagram
    actor A as Administrador
    participant C as API con JWT
    participant U as Caso de uso
    participant D as MySQL
    A->>C: POST /api/publicaciones
    C->>U: actor autenticado, muestreo, texto
    U->>U: Validar administrador activo y contenido
    U->>D: BEGIN; bloquear salida, muestreo
    D-->>U: Muestreo actual APROBADO y análisis completos
    U->>D: INSERT publicación PUBLICADA (UNIQUE muestreo)
    U->>D: UPDATE muestreo PUBLICADO
    U->>D: INSERT auditoría; COMMIT
    U-->>A: 201 publicación
    actor P as Visitante
    P->>C: GET /api/public/cuerpos-agua/{id}
    C->>D: Vista vigente; ordenar por fecha de muestreo
    D-->>P: DTO público sin datos privados
    A->>C: PATCH /api/publicaciones/{id}/retirar
    C->>D: Transacción: RETIRADA + APROBADO + auditoría
    P->>C: GET publicación retirada
    C-->>P: 404
```

```mermaid
stateDiagram-v2
    [*] --> PUBLICADA: APROBADO + análisis completos
    PUBLICADA --> RETIRADA: retirar / muestreo APROBADO
    RETIRADA --> PUBLICADA: republicar mismo ID / muestreo PUBLICADO
```

Editar texto conserva estado y resultados. Retirar no elimina historial. La galería general requiere visibilidad explícita independiente; las evidencias solo se ven durante PUBLICADA.
