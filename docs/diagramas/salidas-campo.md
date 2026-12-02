# Programación de salidas de campo

## Creación

```mermaid
sequenceDiagram
    actor A as Administrador
    participant S as Spring Security / JWT
    participant C as SalidaCampoController
    participant U as CrearSalidaCampoUseCase
    participant D as SalidaCampo / PlanSalida
    participant P as Puertos de repositorio
    participant M as Adaptadores JPA / MySQL
    A->>S: POST /api/salidas-campo + Bearer + plan
    S->>S: Verificar JWT, usuario activo, versión y rol
    S->>C: Principal con ID verificado
    C->>U: crear(ID autenticado, plan)
    U->>P: Cargar administrador, técnicos y cuerpos
    P->>M: Consultas por IDs
    M-->>U: Modelos de dominio
    U->>D: Validar fechas, roles, activos y asignaciones únicas
    D-->>U: Nueva salida PROGRAMADA
    U->>P: guardar(salida)
    P->>M: Transacción: salida + ambas tablas intermedias
    M->>M: FK, CHECK, triggers, bloqueo de usuarios
    M-->>U: Salida persistida y auditoría
    U-->>C: Detalle con ubicación de cuerpos
    C-->>A: 201 Created + Location + detalle
```

## Estados

```mermaid
stateDiagram-v2
    [*] --> PROGRAMADA
    PROGRAMADA --> EN_PROGRESO
    PROGRAMADA --> CANCELADA
    EN_PROGRESO --> FINALIZADA
    EN_PROGRESO --> CANCELADA
    FINALIZADA --> [*]
    CANCELADA --> [*]
```

Repetir el estado es idempotente. Sin reapertura ni saltos de PROGRAMADA a FINALIZADA. Con muestreos se permite avanzar/cerrar, pero nunca cambiar la planificación ni eliminarla. Sin muestreos una salida terminal puede eliminarse.

## Modelo y límites

```mermaid
classDiagram
    class SalidaCampo {
        Long id
        String descripcion
        PeriodoSalida periodo
        EstadoSalida estado
        LocalDateTime creadoEn
        LocalDateTime actualizadoEn
        exigirEditable()
        exigirEliminable()
        exigirAsignado(tecnico)
        cambiarEstado(estado,ahora)
        validarMuestreo(tecnico,cuerpo)
    }
    Usuario "1" <-- "0..*" SalidaCampo : administrador
    SalidaCampo "0..*" --> "1..*" Usuario : tecnicos
    SalidaCampo "0..*" --> "1..*" CuerpoAgua : cuerpos
    SalidaCampo "1" --> "0..*" Muestreo : contiene
    ProgramacionSalidasService --> SalidaCampoRepository : puerto
    SalidaCampoPersistenceAdapter ..|> SalidaCampoRepository
    SalidaCampoPersistenceAdapter --> SalidaCampoEntity : mapper
```

Se reutilizan modelo, enum, puerto y tablas anteriores. Ocho interfaces de caso de uso son implementadas por un servicio transaccional; el dominio permanece sin Spring/JPA/HTTP. DTO independientes de entidades de persistencia. Los permisos se verifican en seguridad, aplicación y consulta del recurso. Consultas paginadas con EXISTS correlacionados y carga por lotes de asociaciones/conteos.

V6 convierte EN_CURSO a EN_PROGRESO sin recrear filas. El alias Java obsoleto EN_CURSO preserva compilación del código anterior, pero no es un quinto valor ni se acepta en JSON. Auditoría histórica se rellena con el momento de migración porque no existían fechas originales. Las migraciones V1–V5 permanecen intactas.
