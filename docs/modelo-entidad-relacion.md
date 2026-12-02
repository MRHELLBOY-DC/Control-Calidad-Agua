> Modelo preliminar histórico: consultar la [documentación implementada](diagramas/modelo-er.md). El texto inferior conserva el diseño de la inicialización.

# Modelo entidad-relación preliminar

Propuesta lógica de discusión. No crea tablas, migraciones, entidades JPA ni reglas ejecutables. Los identificadores y tipos definitivos se decidirán al implementar persistencia.

## Relaciones propuestas

```mermaid
erDiagram
    DEPARTAMENTO ||--o{ MUNICIPIO : contiene
    MUNICIPIO ||--o{ COMUNIDAD : contiene
    COMUNIDAD ||--o{ CUERPO_AGUA : agrupa
    SALIDA_CAMPO ||--o{ SALIDA_TECNICO : asigna
    USUARIO ||--o{ SALIDA_TECNICO : participa
    SALIDA_CAMPO ||--o{ SALIDA_CUERPO_AGUA : programa
    CUERPO_AGUA ||--o{ SALIDA_CUERPO_AGUA : incluye
    SALIDA_CAMPO ||--o{ MUESTREO : registra
    USUARIO ||--o{ MUESTREO : realiza
    CUERPO_AGUA ||--o{ MUESTREO : recibe
    MUESTREO ||--o| ANALISIS_TURBIDEZ : contiene
    MUESTREO ||--o| ANALISIS_CAUDAL : contiene
    MUESTREO ||--o| PUBLICACION : publica
    USUARIO ||--o{ PUBLICACION : revisa
    CUERPO_AGUA o|--o{ ARCHIVO_REFERENCIA : galeria
    MUESTREO o|--o{ ARCHIVO_REFERENCIA : evidencia

    USUARIO {
        bigint id PK
        string nombre
        string email UK
        string rol
        boolean activo
    }
    DEPARTAMENTO {
        bigint id PK
        string nombre
    }
    MUNICIPIO {
        bigint id PK
        bigint departamento_id FK
        string nombre
    }
    COMUNIDAD {
        bigint id PK
        bigint municipio_id FK
        string nombre
    }
    CUERPO_AGUA {
        bigint id PK
        bigint comunidad_id FK
        string nombre
        string tipo
        decimal latitud
        decimal longitud
    }
    SALIDA_CAMPO {
        bigint id PK
        datetime fecha_inicio
        datetime fecha_fin
        string descripcion
    }
    SALIDA_TECNICO {
        bigint salida_id PK,FK
        bigint tecnico_id PK,FK
    }
    SALIDA_CUERPO_AGUA {
        bigint salida_id PK,FK
        bigint cuerpo_agua_id PK,FK
    }
    MUESTREO {
        bigint id PK
        bigint salida_id FK
        bigint tecnico_id FK
        bigint cuerpo_agua_id FK
        datetime fecha_muestreo
        decimal latitud_sitio
        decimal longitud_sitio
        string observaciones
        string estado_revision
    }
    ANALISIS_TURBIDEZ {
        bigint muestreo_id PK,FK
        decimal ntu
    }
    ANALISIS_CAUDAL {
        bigint muestreo_id PK,FK
        decimal ancho_m
        decimal profundidad_media_m
        decimal velocidad_media_ms
        decimal caudal_m3s
    }
    PUBLICACION {
        bigint id PK
        bigint muestreo_id FK,UK
        bigint revisor_id FK
        datetime fecha_publicacion
        string titulo
        text articulo
    }
    ARCHIVO_REFERENCIA {
        bigint id PK
        string archivo_externo_id UK
        bigint cuerpo_agua_id FK
        bigint muestreo_id FK
        string descripcion
        int orden
    }
```

## Criterios de integridad previstos

- El público no constituye una fila de usuario ni un rol autenticado. Los roles internos serán ADMINISTRADOR y TECNICO. El diseño de credenciales se reserva a la fase de autenticación.
- Cada municipio pertenece a un departamento, cada comunidad a un municipio y, provisionalmente, cada cuerpo de agua a una comunidad. Si un río se comparte entre comunidades, habrá que sustituir esta última relación por una tabla intermedia.
- Una salida requiere inicio <= fin, descripción y al menos un técnico y un cuerpo de agua. Las tablas de asignación impiden duplicados mediante sus claves compuestas. El diagrama permite cero asignaciones durante la creación; un futuro caso de uso exigirá las asignaciones para completar la programación.
- Un muestreo se vincula a una salida, un cuerpo de agua programado y un técnico asignado. Se proponen claves foráneas compuestas `(salida_id, tecnico_id)` y `(salida_id, cuerpo_agua_id)` hacia las tablas de asignación, además de las relaciones mostradas.
- Guardar coordenadas del sitio en cada muestreo permite conservar la ubicación exacta histórica; las coordenadas generales del cuerpo de agua no sustituyen esta trazabilidad.
- Se propone como máximo un análisis de cada tipo por muestreo. Se permite registrar parcialmente; los requisitos para enviarlo a revisión se definirán antes de implementar. Si hay repeticiones o múltiples mediciones por muestra, la cardinalidad debe cambiar.
- Turbidez no negativa. La clasificación se derivará de NTU según una política de límites documentada y sin solapamientos, aún pendiente. No se guarda una segunda clasificación mutable independiente del valor.
- Caudal: `A = ancho × profundidad media`; `Q = A × velocidad media`. Ancho, profundidad y velocidad deben incluir unidades y precisión definidas. `caudal_m3s` es un resultado derivado que calculará el backend; el cliente no será su autoridad.
- No se permite editar o eliminar una salida después de registrar un muestreo. La baja de usuarios será lógica para mantener referencias históricas.
- Se proponen estados de revisión BORRADOR, PENDIENTE, OBSERVADO y PUBLICADO. Son una propuesta pendiente de validación, no reglas implementadas. Una publicación vincula un muestreo aprobado y su revisor; el artículo es opcional. Si se requieren artículos independientes o versiones, se separará el contenido editorial.
- El portal solo consultará publicaciones. El estado del cuerpo se propone desde el último muestreo publicado por fecha de muestreo, con desempate estable por identificador; un cuerpo sin publicaciones mostrará sin datos publicados. Esta interpretación evita exponer muestreos pendientes de revisión.
- Cada referencia de archivo tiene exactamente un propietario: cuerpo de agua o muestreo (restricción XOR). Las galerías generales y las evidencias técnicas quedan diferenciadas.

## Límite del servicio de archivos

Las 13 tablas del diagrama son una propuesta del backend principal. `ARCHIVO_REFERENCIA` almacena el identificador opaco devuelto por `file-service`, no una clave foránea entre bases de datos ni una ruta física. La unicidad supone un archivo asociado a un único propietario; se revisará si se permite reutilización.

El servicio de archivos será dueño de los bytes y sus metadatos: identificador externo, clave de almacenamiento, tipo MIME, tamaño y fecha de creación. Su almacenamiento final (metadatos relacionales o mecanismo alternativo) queda pendiente. No accederá a las tablas del backend. La autorización, publicación de multimedia y limpieza de archivos huérfanos requieren un contrato entre servicios en una etapa posterior.

## Pendientes del enunciado

La segunda banda de turbidez carece de límite inferior en el PDF y las bandas siguientes comparten extremos; deben definirse inclusividad y casos de frontera. pH, oxígeno disuelto y temperatura aparecen como investigación; no se presuponen entidades ni funcionalidades obligatorias en este primer modelo.
