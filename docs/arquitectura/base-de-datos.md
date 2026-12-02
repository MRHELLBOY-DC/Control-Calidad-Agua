# Persistencia y decisiones de arquitectura

## Autoridad del esquema y servicios

Flyway es la única autoridad del DDL. Hibernate usa `ddl-auto=validate`, sin crear ni actualizar tablas. Spring Data JPA utiliza las entidades separadas de los records del dominio; cada módulo tiene un puerto y un adaptador de persistencia. El POM agregador y los wrappers existentes se conservan.

Solo `backend-admin` se conecta a este esquema. La entidad `Archivo` contiene el identificador externo, metadatos de referencia y un propietario. `file-service` sigue siendo dueño de los bytes, su almacenamiento y su futura autorización; no se incorporan a su base tablas, claves foráneas ni conexiones compartidas. Los metadatos del backend son una instantánea de referencia, no la autoridad sobre el archivo físico.

> La autenticación y autorización vigentes se documentan en [seguridad](seguridad.md).

## Migraciones

1. `V1__modelo_inicial.sql`: trece tablas de negocio, índices, claves, CHECK, columnas calculadas y vista pública.
2. `V2__proteger_salidas_con_muestreos.sql`: triggers para proteger salidas y asignaciones después de registrar muestreos; bloqueo del padre al insertar un muestreo.
3. `V3__lecturas_actuales_para_inmutabilidad.sql`: endurece los triggers de inmutabilidad con lecturas actuales `FOR UPDATE`, incluso si la transacción ya tenía un snapshot REPEATABLE READ.

Las migraciones aplicadas no deben editarse en instalaciones compartidas. Todo cambio posterior requiere otra versión. MySQL no ofrece rollback transaccional completo de DDL; un fallo parcial requiere revisar sus objetos antes de reparar Flyway. La aplicación tiene deshabilitado `clean` y no ejecuta reparación automática.

4. `V4__seguridad_usuarios.sql`: admite BCrypt además de los hashes PBKDF2 existentes y añade `token_version` para invalidar JWT anteriores.

5. `V5__localidades_y_auditoria_cuerpos.sql`: normalización territorial con preflight, fechas de auditoría en cuerpos de agua y triggers de nombres; ver [detalle](localidades-y-cuerpos-agua.md).

## Tipos, cálculos y trazabilidad

- IDs `BIGINT AUTO_INCREMENT`; un ID nulo en el dominio representa un objeto nuevo.
- Fechas de salida `DATE`. Fechas y horas `DATETIME(6)` tratadas como UTC, reloj inyectable y `hibernate.jdbc.time_zone=UTC`. Los futuros adaptadores HTTP deberán convertir offsets a UTC.
- Coordenadas `DECIMAL(10,7)`, latitud [-90,90] y longitud [-180,180].
- NTU `DECIMAL(18,6)`. Ancho, profundidad y velocidad `DECIMAL(12,6)`. Se rechazan entradas que excedan precisión/escala.
- Área `DECIMAL(24,12)` y caudal `DECIMAL(36,18)` generados por MySQL y calculados también en Java mediante BigDecimal sin redondeo intermedio.
- Enums almacenados como VARCHAR con restricciones CHECK y mapeo Hibernate explícito a VARCHAR.
- Correo único mediante índice y normalización en dominio; la collation insensible a mayúsculas añade protección al escribir SQL.
- Usuarios inactivos conservan identidad y relaciones históricas. Salidas y muestreos tienen versión optimista. No hay cascadas de eliminación del historial.

La precisión de ubicación exacta por muestreo contemplada en el boceto anterior queda pendiente: esta etapa implementa los campos solicitados, con coordenadas en el cuerpo de agua. Si se requiere conservar una ubicación distinta por muestreo, se añadirá mediante una migración y un nuevo objeto de valor asociado.

## Transacciones y concurrencia

Los casos de uso coordinan transacciones. Registrar un muestreo bloquea la salida con bloqueo pesimista y valida al técnico y al cuerpo. Editar o eliminar vuelve a consultar bajo bloqueo la existencia actual de muestreos. Los triggers refuerzan la regla para escrituras SQL directas y también protegen las tablas de asignación. Las claves compuestas de muestreos a ambas asignaciones impiden referencias fuera de la salida.

El caso interno de publicar bloquea el muestreo, exige APROBADO y comprueba ambos análisis y un administrador activo, inserta la publicación y cambia el estado en una transacción. La consulta pública requiere simultáneamente estado PUBLICADO y publicación existente, ordenada por fecha de muestreo e ID. La vista SQL aplica la misma condición; no equivale a autorización HTTP ni a un usuario SQL de solo lectura, que todavía no se implementan.

La integridad que compara varias filas (mínimos de técnicos/cuerpos por salida, análisis completos antes de publicar, prohibición de modificar análisis publicados) se valida en dominio/aplicación/adaptadores. Las restricciones SQL cubren claves, asignaciones, roles, unicidad, rangos e inmutabilidad de salidas. No se afirma que una cuenta SQL con permisos de escritura solo pueda ejecutar casos de uso.

## Contraseñas y configuración

La etapa de autenticación usa BCrypt para hashes nuevos y conserva la verificación PBKDF2-HMAC-SHA256 de los registros anteriores. V4 amplía el CHECK sin alterar migraciones aplicadas. La actualización de hash se realiza tras un login correcto cuando es compatible con los límites de BCrypt; ver [decisiones de seguridad](seguridad.md). No se almacenan contraseñas en texto plano ni se incluyen en respuestas HTTP.

Las credenciales se reciben mediante `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`. Docker mapea estas variables desde las `MYSQL_*` de `.env`; Maven/IDE requieren variables del proceso. No se versionan contraseñas reales y la aplicación no usa la cuenta root.

## Docker local

Compose prepara MySQL 8.4 y backend-admin con imagen multistage Java 21, usuario de runtime sin privilegios y dependencia `service_healthy`. El healthcheck comprueba una consulta autenticada, no solo un puerto abierto. El volumen nombrado `mysql_data` sobrevive a recreaciones y a `down` sin `-v`.

Hay una red `agua-interna` con `internal: true` para comunicación entre servicios y una red puente `acceso-local` para publicar puertos en localhost (necesaria para las pruebas desde Windows). No se publica el puerto en todas las interfaces. Esta segunda red permite salida del contenedor; no se presenta como aislamiento total de red.

MySQL local arranca con `--skip-log-bin` porque este Compose no configura replicación. Esto permite crear los triggers con el usuario de la base sin concederle SUPER. Un despliegue con binlog requiere definir su política de permisos de migración; no se implementa aquí.

## Pruebas

`verify` ejecuta pruebas unitarias JUnit 5 sin base de datos. `-Pmysql-it verify` añade pruebas MySQL con credenciales del proceso; usar una base dedicada. Las pruebas integradas levantan Spring programáticamente y controlan transacciones con rollback explícito. Esto conserva JUnit 5.14.5 solicitado: la SpringExtension de Spring 7.1 exige APIs de JUnit 6. No se cambia la versión de Spring Boot 4.2.0 ya existente ni se introduce H2 o Testcontainers.

Referencias: [Inicialización de datos con Spring Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html), [restricciones CHECK de MySQL](https://dev.mysql.com/doc/refman/8.4/en/create-table-check-constraints.html), [claves foráneas MySQL](https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html).

## Gestión de salidas: V6

Añade auditoría UTC de microsegundos y un índice compuesto estado/fecha_inicio/id. Convierte EN_CURSO a EN_PROGRESO, preservando IDs, asignaciones y muestreos. En registros antiguos la auditoría refleja el momento de migración, no una fecha histórica conocida. V1–V5 no se modifican.

La nueva versión del trigger de salida distingue la planificación del estado: con muestreos solo permite avanzar/cerrar sin cambiar campos ni asociaciones. El plan también queda cerrado en FINALIZADA/CANCELADA. El trigger de inserción de muestreos rechaza ambos estados terminales. Las otras protecciones de asignación y eliminación permanecen. Los cambios de estado usan un adaptador dedicado que no sustituye las colecciones JPA.

Editar, eliminar o cambiar estado bloquea la salida; el conteo de muestreos usa lectura actual con bloqueo, evitando un snapshot anterior de REPEATABLE READ. La creación/edición refresca y bloquea usuarios asignados para comprobar estado activo dentro de la transacción. Las páginas se consultan con EXISTS y asociaciones/conteos por lotes, sin paginar sobre fetch joins de colecciones.

El responsable original nunca cambia en PUT. Técnicos inactivos pueden permanecer como historial y no impiden cerrar una salida; toda nueva asignación requiere técnicos activos. [Contrato y reglas](../api/salidas-campo.md).

## Muestreos y revisión: V7

V7 añade auditoría a muestreos y la tabla revisiones_muestreo. Conserva las seis migraciones anteriores y migra PENDIENTE a PENDIENTE_REVISION. Incorpora APROBADO, guardas de transición/identidad, periodo de muestreo y protección de análisis/referencias fuera de BORRADOR/OBSERVADO. Se preservan todos los datos anteriores y se utilizan índices por técnico/salida/fecha y clasificación.

El dominio calcula con BigDecimal exacto; las columnas generadas de MySQL continúan contrastando área, caudal y clasificación. Los casos de uso registran historial con identidad autenticada en la misma transacción del estado. [Decisiones completas](analisis-agua.md), [API](../api/muestreos.md).

## Integración de archivos: V8

V8 añade gestionado a archivos, la selección de imagen principal y operaciones_archivo. Las referencias anteriores quedan históricas con gestionado=false. La relación compuesta (archivo_id,cuerpo_id) garantiza pertenencia de la imagen principal y su retirada al borrar la asociación. Las operaciones conservan UUID, recurso, actor, estado, intentos y tiempos para compensar cargas inciertas y reintentar borrados. No se modifican V1–V7.

file-service persiste sus propios metadatos JSON y bytes en otro volumen, sin conexión a esta base ni FK compartidas. [Consistencia y límites](microservicio-archivos.md).

## V9: publicaciones y lectura pública

V9__publicaciones_portal_y_auditoria.sql añade estado/actualización de publicación, visibilidad explícita archivos.publico (privado por defecto), acciones_publicacion y acciones_visibilidad_archivo. Resultado actual: 18 tablas de negocio más Flyway, 37 triggers y dos vistas. Índices por estado/fecha y cuerpo/fecha apoyan las consultas. Se conserva UNIQUE por muestreo y las migraciones anteriores intactas.

Las vistas exigen publicación vigente y estado de muestreo consistente. Las nuevas acciones administrativas conservan actor, fecha y snapshots; no permiten editar ni eliminar auditoría. Las referencias remotas siguen sin FK entre servicios. Ver [API pública](api-publica.md) para bloqueos y proyecciones.
