# Publicaciones, lectura pública y consultas administrativas

Los módulos publicaciones, portalpublico, reportes y dashboard mantienen dominio Java puro, puertos y servicios de aplicación. Infraestructura contiene JPA para escrituras transaccionales y proyecciones JDBC para lecturas agregadas, sin entidades JPA en respuestas. Se reutilizan usuarios, JWT, muestreos, archivos y RestClient existentes. No hay servicios ni bases adicionales.

V9 amplía publicaciones con estado/actualización, añade archivos.publico=false, acciones_publicacion y acciones_visibilidad_archivo, índices y vistas de lectura. Resultado: 18 tablas de negocio más flyway_schema_history, 37 triggers y dos vistas. V1–V8 se conservan. Flyway gestiona cambios y Hibernate valida; no se modifican migraciones ejecutadas.

Publicación y muestreo se cambian dentro de una transacción. Orden de bloqueo: salida → muestreo → publicación; se releen filas actuales con SELECT FOR UPDATE y se comprueba administrador activo con bloqueo compartido. La publicación se persiste antes de cambiar el estado del muestreo para satisfacer los triggers. Restricción UNIQUE(muestreo_id) arbitra duplicados concurrentes. No se editan resultados técnicos. Auditoría local atómica con actor autenticado, acción, fecha y contenido; triggers impiden editar/eliminar el historial y eliminar publicaciones.

La vista analisis_publicados_vigentes exige publicación PUBLICADA, muestreo PUBLICADO y ambos análisis. La selección del último usa ROW_NUMBER por cuerpo ordenado por fecha de muestreo e ID descendentes. No depende del orden de publicación. Lectura compuesta de detalle en transacción readOnly para snapshot consistente; listas y agregados evitan consultas por fila y uniones N:M que inflen conteos. No se introduce CQRS distribuido.

Seguridad: solo GET público; escrituras públicas denegadas. DTOs públicos propios y columnas explícitas. Los archivos generales tienen opt-in administrativo; evidencias dependen de publicación vigente. Autorización y pertenencia anteceden al streaming con Range a file-service; metadatos remotos/UUID y rutas nunca se incluyen. Credencial interna y red Docker se conservan. La autorización se evalúa al inicio de cada descarga, sin revocación retroactiva de bytes. Consistencia remota y compensaciones mantienen la implementación existente.

Artículos como texto plano (máximo12000 caracteres), título200; se rechaza HTML en altas/ediciones. Texto heredado se trata como texto, no HTML. El frontend futuro debe escapar contenido. No se almacenan credenciales en código.

OpenAPI JSON/YAML mediante springdoc-openapi-starter-webmvc-api 3.2.1 compatible con Boot4.2. Se activa con OPENAPI_ENABLED=true y requiere ADMINISTRADOR en /v3/api-docs, /v3/api-docs.yaml; por defecto deshabilitado, sin Swagger UI. Los GET públicos y login se documentan sin Bearer; demás operaciones usan Bearer. Referencia de compatibilidad: https://github.com/springdoc/springdoc-openapi/releases/tag/v3.2.1 .

La clasificación provisional de turbidez no certifica potabilidad. No se implementa frontend, Nginx, TLS, CI/CD ni nuevos parámetros fisicoquímicos.
