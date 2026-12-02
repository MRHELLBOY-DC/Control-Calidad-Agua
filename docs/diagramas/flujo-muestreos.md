# Registro y revisión de muestreos

```mermaid
sequenceDiagram
    actor T as Técnico
    participant S as Spring Security / JWT
    participant C as Controlador
    participant U as Casos de uso existentes ampliados
    participant D as Dominio / mediciones
    participant P as Puertos y adaptadores JPA
    participant DB as MySQL
    actor A as Administrador
    T->>S: POST /api/tecnico/muestreos + Bearer
    S->>C: ID autenticado y rol TECNICO activo
    C->>U: registrar(ID, comando)
    U->>P: Bloquear salida / cargar técnico
    P->>DB: SELECT FOR UPDATE
    U->>D: Validar asignaciones, estado y periodo
    D->>D: Clasificar NTU, calcular A y Q
    U->>P: Guardar BORRADOR + análisis + referencias
    P->>DB: Transacción única + restricciones SQL
    C-->>T: 201 + resultados calculados
    T->>C: PATCH enviar-revision
    C->>U: Técnico autenticado y recurso propio
    U->>D: Exigir ambos análisis y transición válida
    U->>P: Estado PENDIENTE_REVISION + historial técnico
    A->>S: PATCH observar + motivo + Bearer
    S->>C: ID autenticado y rol ADMINISTRADOR activo
    C->>U: observar(ID, muestreo, motivo)
    U->>P: Bloquear salida y refrescar muestreo
    U->>D: Validar pendiente y motivo obligatorio
    U->>P: OBSERVADO + historial administrador
    C-->>T: Detalle con motivo e historial
    T->>C: PUT corrección / PATCH enviar-revision
    C->>U: Corregir y reenviar con identidad propia
    U->>P: Nuevos valores / PENDIENTE_REVISION + historial
    A->>C: PATCH aprobar
    C->>U: Aprobar sin cambiar las mediciones
    U->>P: APROBADO + historial administrador
    Note over T,DB: Publicación definitiva reservada para otra etapa
```

Los bloqueos serializan registro con edición/eliminación de salidas. Los cambios de muestreo se deciden sobre estado refrescado bajo bloqueo; las escrituras de análisis y referencias exigen estado editable. El frontend nunca determina las clasificaciones ni los productos finales.
