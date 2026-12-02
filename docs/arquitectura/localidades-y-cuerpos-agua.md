# Arquitectura de localidades y cuerpos de agua

Se revisaron los modelos, puertos, adaptadores, migraciones V1-V4, configuración JWT/Security y pruebas previas antes de modificar. Las 61 pruebas unitarias anteriores pasaron. Se reutilizan las mismas entidades de dominio y JPA y la tabla de referencias de archivos. No se añaden dependencias Maven ni se cambian versiones.

## Capas y responsabilidades

```mermaid
flowchart LR
    REST[Controladores y DTO validados] --> UC[Casos de uso transaccionales]
    UC --> Domain[Modelos y politicas Java puro]
    UC --> Ports[Puertos de repositorio existentes ampliados]
    Adapters[Adaptadores de persistencia] -. implementan .-> Ports
    Adapters --> Specs[Specifications y paginacion JPA]
    Adapters --> Mapper[Mappers existentes]
    Mapper --> Entities[Entidades JPA existentes]
    Specs --> DB[(MySQL)]
```

`NombreGeografico` centraliza NFC y normalización de espacios para las cuatro entidades. El dominio y los filtros no importan Spring, JPA ni tipos Page/Pageable. Una página genérica y un objeto de paginación permiten reutilizar las consultas sin depender del módulo de usuarios. Las Specifications están exclusivamente en infraestructura.

Los servicios territoriales comprueban la existencia de padres y duplicados antes de persistir. Los índices únicos existentes son la protección final ante escrituras concurrentes; los adaptadores traducen conflictos sin exponer SQL. La jerarquía se consulta con filtros AND, sin cargar todos los datos en memoria ni filtrar en el controlador.

## Cuerpo y galería

El cuerpo conserva sus datos y fechas de auditoría. Las referencias continúan siendo registros `Archivo`, con propietario exclusivo cuerpo XOR muestreo. `DetalleCuerpoAgua` es una proyección de lectura de aplicación, no una segunda entidad. Se cargan las referencias de los cuerpos de una página en una consulta en lote.

Editar un cuerpo toma un bloqueo pesimista para serializar su actualización y la sincronización de referencias. Se preservan fechas de creación y registro de referencias conservadas. El borrado de una referencia está limitado por ID y propietario; limpiar la galería no toca archivos físicos. El contexto JPA se limpia después de los borrados masivos para evitar devolver referencias eliminadas desde su caché.

La existencia y autorización del objeto físico en file-service todavía no se consultan: se almacenan referencias declaradas. No hay claves foráneas entre bases, nuevas entidades de archivo, cliente HTTP de archivos ni implementación de uploads en esta etapa.

## Migración V5

V1-V4 se conservan sin cambios. V5 añade creado_en/actualizado_en a cuerpos_agua, CHECK de fechas, índice por tipo/nombre y ocho triggers de normalización (INSERT/UPDATE sobre departamentos, municipios, comunidades y cuerpos_agua). Los nueve triggers anteriores permanecen: hay 17 en total y siguen existiendo 13 tablas de negocio.

Antes de modificar datos permanentes, una tabla temporal con índice único comprueba los nombres compactados dentro de sus ámbitos. También rechaza nombres que queden vacíos; para cuerpos se usa el ID como ámbito temporal para permitir nombres repetidos. Si aparecen colisiones históricas, falla sin fusionar ni eliminar localidades. Hay que resolver explícitamente esos datos antes de reparar/reintentar Flyway; no se incorpora reparación automática. La tabla temporal no queda en el esquema final.

Después se compactan los espacios de los nombres existentes. La collation utf8mb4_0900_ai_ci y los índices únicos originales siguen aplicando la unicidad por nombre y ámbito. Los triggers refuerzan la normalización también para escrituras SQL directas. La normalización NFC para presentación se realiza en Java.

Las fechas de cuerpos anteriores se inicializan con la fecha técnica de migración: no se pretende reconstruir una fecha histórica que no estaba almacenada. Para nuevas escrituras se usa el Clock UTC existente, con microsegundos. El esquema también ofrece valores por defecto y actualización de fecha para SQL directo. La fecha de creación no se actualiza por JPA. Se mantiene el constructor de dominio anterior para los usos internos existentes sin fechas explícitas; al persistir se completan desde el servidor.

## Seguridad y alcance

Se amplía únicamente la lista de rutas administrativas en la configuración Security existente y se añade autorización por método en los cuatro controladores. JWT, validación de usuario activo y revocación por versión no se duplican ni se modifican. Técnicos y visitantes no pueden enumerar ni modificar estos catálogos. El futuro portal seguirá consultando solamente publicaciones por sus endpoints específicos.

No se implementan borrados de localidades/cuerpos, endpoints de salidas o muestreos, frontend, proxy, certificados ni CI/CD. Los cambios de padre representan una reubicación de la jerarquía actual; no se introduce versionado territorial histórico.

Referencias técnicas: [Specifications de Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/jpa/specifications.html) y [REGEXP_REPLACE de MySQL](https://dev.mysql.com/doc/refman/8.4/en/regexp.html).

Se corrigieron literales Unicode dañados en dos pruebas de autenticación anteriores para que los casos de BCrypt prueben caracteres reales y no texto mal codificado. La implementación de autenticación permanece sin cambios; sus pruebas de regresión se ejecutaron de nuevo.
