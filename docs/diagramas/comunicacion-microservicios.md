# Comunicación y autorización de archivos

```mermaid
flowchart LR
    U[Administrador o técnico] -->|JWT Bearer| B[backend-admin :8080]
    B --> A[Rol, propiedad y estado del recurso]
    B -->|Asociaciones y operaciones persistentes| M[(MySQL backend)]
    B -->|REST, X-Service-Key, timeouts| F[file-service :8081 interno]
    F --> S[Inspección del contenido]
    F --> V[(water-files: bytes y metadatos JSON)]
    H[Healthcheck interno] -->|GET /actuator/health| F
    P[Visitante sin autenticación] -. sin acceso a archivos privados .-> B
```

Solo backend-admin publica su API para usuarios. file-service no tiene ports en Compose; expose no publica el puerto al host. Los servicios se comunican mediante http://file-service:8081 y la red agua-interna. file-service no consulta MySQL y puede reconstruirse sin reconstruir backend-admin.

```mermaid
sequenceDiagram
    actor T as Usuario autenticado
    participant B as Backend / casos de uso
    participant D as MySQL
    participant F as file-service
    participant V as Volumen local
    T->>B: POST multipart + JWT
    B->>D: Validar recurso y confirmar CARGANDO(UUID)
    B->>F: POST multipart + X-Service-Key + Idempotency-Key
    F->>F: Validar nombre, contenido y límites
    F->>V: Staging, metadata y publicación atómica
    F-->>B: UUID + metadatos
    B->>D: Bloquear/revalidar recurso y operación
    alt Permiso y asociación válidos
        B->>D: Asociación + COMPLETADA en una transacción
        B-->>T: 201 Created
    else Falla asociación, cambia estado o timeout
        B->>D: COMPENSAR persistente
        B->>F: DELETE UUID idempotente
        F->>V: Marca de cancelación y retirada del objeto
        B-->>T: Error sin referencia inválida
    end
    Note over B,F: Un recuperador reintenta DELETE si el servicio está caído
```

El finalizador y la recuperación bloquean la misma operación: una carga reclamada para compensación no puede asociarse después. Los permisos del recurso se revisan después de la transferencia, sin mantener bloqueos de MySQL durante la carga HTTP.
