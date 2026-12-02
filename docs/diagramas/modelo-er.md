# Modelo entidad-relación implementado

Esquema del backend administrativo, gestionado por Flyway en MySQL 8.4. Los nombres de los atributos del diagrama se corresponden con las propiedades Java; las migraciones definen los nombres SQL en snake_case.

```mermaid
erDiagram
    DEPARTAMENTO ||--o{ MUNICIPIO : contiene
    MUNICIPIO ||--o{ COMUNIDAD : contiene
    COMUNIDAD ||--o{ CUERPO_AGUA : agrupa
    USUARIO ||--o{ SALIDA_CAMPO : administra
    SALIDA_CAMPO ||--|{ SALIDA_TECNICO : asigna
    USUARIO ||--o{ SALIDA_TECNICO : participa
    SALIDA_CAMPO ||--|{ SALIDA_CUERPO_AGUA : programa
    CUERPO_AGUA ||--o{ SALIDA_CUERPO_AGUA : incluye
    SALIDA_CAMPO ||--o{ MUESTREO : registra
    USUARIO ||--o{ MUESTREO : realiza
    CUERPO_AGUA ||--o{ MUESTREO : recibe
    MUESTREO ||--o| ANALISIS_TURBIDEZ : contiene
    MUESTREO ||--o| ANALISIS_CAUDAL : contiene
    MUESTREO ||--o{ REVISION_MUESTREO : historial
    USUARIO ||--o{ REVISION_MUESTREO : responsable
    MUESTREO ||--o| PUBLICACION : publica
    USUARIO ||--o{ PUBLICACION : revisa
    CUERPO_AGUA ||--o| IMAGEN_PRINCIPAL_CUERPO : selecciona
    ARCHIVO ||--o| IMAGEN_PRINCIPAL_CUERPO : principal
    USUARIO ||--o{ OPERACION_ARCHIVO : solicita
    MUESTREO o|--o{ ARCHIVO : evidencia
    CUERPO_AGUA o|--o{ ARCHIVO : galeria
    USUARIO {
        bigint id PK
        string nombre
        string apellido
        string correo
        string passwordHash
        string rol
        string estado
        datetime creadoEn
        datetime actualizadoEn
        bigint tokenVersion
    }
    DEPARTAMENTO {
        bigint id PK
        string nombre
    }
    MUNICIPIO {
        bigint id PK
        string nombre
        bigint departamentoId FK
    }
    COMUNIDAD {
        bigint id PK
        string nombre
        bigint municipioId FK
    }
    CUERPO_AGUA {
        bigint id PK
        string nombre
        string descripcion
        string tipo
        datetime creadoEn
        datetime actualizadoEn
        decimal latitud
        decimal longitud
        bigint comunidadId FK
    }
    SALIDA_CAMPO {
        bigint id PK
        string descripcion
        date fechaInicio
        date fechaFin
        string estado
        bigint administradorId FK
        bigint version
        string rolAdministrador "Constante ADMINISTRADOR"
        datetime creadoEn
        datetime actualizadoEn
    }
    MUESTREO {
        bigint id PK
        datetime fechaHora
        string observaciones
        bigint tecnicoId FK
        bigint cuerpoAguaId FK
        bigint salidaCampoId FK
        string estado
        bigint version
        datetime creadoEn
        datetime actualizadoEn
    }
    ANALISIS_TURBIDEZ {
        bigint id PK
        bigint muestreoId FK,UK
        decimal ntu
        string clasificacion
    }
    ANALISIS_CAUDAL {
        bigint id PK
        bigint muestreoId FK,UK
        decimal ancho
        decimal profundidadMedia
        decimal velocidadMedia
        decimal areaTransversal
        decimal caudal
    }
    ARCHIVO {
        bigint id PK
        string archivoExternoId
        string nombreOriginal
        string tipoMime
        bigint tamano
        string referenciaAlmacenamiento
        datetime registradoEn
        bigint muestreoId FK
        bigint cuerpoAguaId FK
        boolean gestionado
    }
    REVISION_MUESTREO {
        bigint id PK
        bigint muestreoId FK
        bigint responsableId FK
        string estadoAnterior
        string estadoNuevo
        string motivo
        datetime fecha
    }
    IMAGEN_PRINCIPAL_CUERPO {
        bigint cuerpoId PK,FK
        bigint archivoId FK
    }
    OPERACION_ARCHIVO {
        string id PK
        string recurso
        bigint recursoId
        bigint actorId FK
        string estado
        int intentos
        datetime creadoEn
        datetime actualizadoEn
        datetime proximoIntento
    }
    PUBLICACION {
        bigint id PK
        bigint muestreoId FK,UK
        string titulo
        string articulo
        bigint administradorId FK
        datetime publicadoEn
        string rolAdministrador "Constante ADMINISTRADOR"
    }
    SALIDA_TECNICO {
        bigint salidaId PK,FK
        bigint tecnicoId PK,FK
        string rolTecnico "Constante TECNICO"
    }
    SALIDA_CUERPO_AGUA {
        bigint salidaId PK,FK
        bigint cuerpoAguaId PK,FK
    }
```

## Restricciones relevantes

- Trece tablas de negocio, más `flyway_schema_history` y la vista `muestreos_publicados`.
- Correo único con collation insensible a mayúsculas; el dominio además lo normaliza. Nombres territoriales únicos dentro de su ámbito.
- Claves compuestas entre muestreos y ambas tablas de asignación impiden registrar un técnico o un cuerpo que no esté programado en esa salida.
- Las columnas constantes de rol y las claves a `(usuarios.id, usuarios.rol)` aseguran que los asignados sean técnicos y los responsables sean administradores, incluso escribiendo SQL directamente. No se permite cambiar el rol de un usuario referenciado; la baja lógica conserva sus datos históricos.
- Un muestreo admite como máximo un análisis de cada tipo. Puede carecer temporalmente de análisis mientras se completa; la publicación exige ambos. Esta es la interpretación operativa de 1:1 durante un proceso de registro por etapas.
- Una publicación por muestreo como máximo; el artículo es opcional. Su creación y el cambio de estado se realizan en una transacción.
- Cada archivo referencia exactamente un propietario: muestreo XOR cuerpo de agua. `archivoExternoId` es único; el servicio de archivos conserva los bytes. No hay claves entre bases de servicios.
- Clasificación, área y caudal son columnas generadas y de solo lectura en JPA. El dominio calcula los mismos valores.
- Los triggers impiden modificar la planificación o eliminar salidas con muestreos y modificar sus asignaciones; V6 permite avanzar/cerrar el estado sin alterar el plan. Las lecturas de la migración V3 son lecturas actuales con bloqueo, independientes de un snapshot anterior de REPEATABLE READ.

La obligatoriedad de al menos un técnico y un cuerpo por salida se valida en el agregado; una clave foránea no puede imponer ese mínimo sobre los hijos de una fila recién creada. El DDL evita huérfanos y duplicados. No se usan borrados en cascada sobre el historial.

V7 añade el historial inmutable y los estados PENDIENTE_REVISION/APROBADO. [Reglas y persistencia de análisis](../arquitectura/analisis-agua.md).

V8 registra operaciones distribuidas únicamente en el backend. Los metadatos físicos independientes de file-service se documentan en [almacenamiento](almacenamiento-archivos.md); no hay FK entre servicios.

## Publicaciones y visibilidad (V9)

```mermaid
erDiagram
    MUESTREOS ||--o| PUBLICACIONES : tiene
    PUBLICACIONES ||--o{ ACCIONES_PUBLICACION : conserva
    USUARIOS ||--o{ ACCIONES_PUBLICACION : administra
    CUERPOS_AGUA ||--o{ ARCHIVOS : galeria
    USUARIOS ||--o{ ACCIONES_VISIBILIDAD_ARCHIVO : autoriza
    PUBLICACIONES {
        bigint id PK
        bigint muestreo_id UK
        string estado "PUBLICADA o RETIRADA"
        datetime actualizado_en
    }
    ARCHIVOS {
        bigint id PK
        boolean publico "false por defecto"
        string archivo_externo_id "sin FK remota"
    }
```

Las acciones de visibilidad conservan el identificador de asociación como snapshot sin FK al archivo, para sobrevivir a su eliminación. Las evidencias heredan visibilidad de la publicación vigente; no se exponen con la bandera de galería. El dominio de publicaciones conserva reglas y estados, mientras reportes, dashboard y portal usan puertos de proyecciones de lectura.
