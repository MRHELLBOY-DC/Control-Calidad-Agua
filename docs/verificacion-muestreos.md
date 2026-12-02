# Verificación del módulo de muestreos

Fecha: 29 de noviembre de 2026. Windows/PowerShell, Java 21, Spring Boot 4.2.0 existente, JUnit 5.14.5, MySQL 8.4.13 y Docker Compose.

## Resultados ejecutados

| Verificación | Resultado |
|---|---|
| Baseline antes de ampliar el módulo | 119 unitarias, sin fallos |
| Backend `-Pmysql-it verify` final | Compilación, empaquetado, 169 unitarias y 52 integradas correctas |
| Regresión | Se mantienen las 119 unitarias y 41 integradas anteriores |
| Nuevas pruebas | 50 unitarias adicionales y 11 integradas adicionales |
| file-service `verify` | Compilación y 1 prueba correctas |
| Flyway | V7 aplicada sobre el esquema V6 del volumen de verificación; V1–V7 validadas |
| Hibernate | Validación del esquema completada con ddl-auto=validate |
| Esquema MySQL | 14 tablas de negocio + flyway_schema_history; 30 triggers |
| Docker Compose | config --quiet con código 0; build multistage y arranque correctos |
| HTTP en Docker | 43 peticiones con estados y contenido comprobados |

No hubo fallos, errores ni pruebas omitidas en las ejecuciones finales. Los informes XML están en backend-admin/target/surefire-reports, backend-admin/target/failsafe-reports y file-service/target/surefire-reports. Los logs de trabajo están en tmp y no se versionan. No se ejecutaron builds frontend en esta etapa; sus fuentes no se modificaron.

Las pruebas integradas usan MySQL real y JWT firmado obtenido mediante login. Los contextos Spring se inician programáticamente y se controla el rollback, conservando JUnit 5 sin SpringExtension de JUnit 6. Dos pruebas concurrentes confirman y limpian únicamente sus propias filas para comprobar transacciones realmente independientes.

## Cobertura comprobada

- Fronteras NTU solicitadas, negativos/nulos y clasificación del dominio, incluyendo 0.9, 4.9, 9.9 y 50.1.
- A = ancho × profundidad y Q = A × velocidad, ejemplo 5 × 1.5 × 0.8 = 6, velocidad cero, entradas obligatorias, dimensiones inválidas y productos decimales exactos.
- Borradores sin análisis; un análisis presente debe ser completo. Envío rechazado si falta alguno. Edición BORRADOR/OBSERVADO; estados posteriores protegidos.
- Usuario activo, asignaciones de salida/cuerpo, periodo completo de fechas y rechazo de nuevos registros en salidas canceladas/finalizadas.
- Propiedad del muestreo, suplantación mediante tecnicoId, roles, JWT ausente y no exposición pública. Un técnico asignado a la misma salida sigue sin ver el muestreo de otro.
- Envío, observación con motivo, corrección, reenvío y aprobación con historial de actor/fecha. El administrador no cambia las mediciones y no dispone de PUT de muestreo.
- Filtros geográficos, técnico, salida, fecha, estado y clasificación; páginas y orden permitido; varios muestreos del mismo cuerpo sin duplicar filas por asociaciones.
- Referencias multimedia, pertenencia exclusiva y retirada/conservación en PUT, sin subir bytes. En Docker se verificó que una referencia ya asociada provoque 409 y revierta íntegramente el segundo registro, manteniendo un solo muestreo en la salida.
- SQL generado de área/caudal contrastado con el dominio, triggers de inmutabilidad y salida bloqueada con cualquier muestreo.
- Concurrencia: el registrador mantiene bloqueada la salida mientras edición y eliminación esperan. Ambas transacciones habían leído cero muestreos; tras el commit del registrador, ambas rechazan la operación y el muestreo queda conservado.
- Lectura desactualizada: una transacción lee PENDIENTE_REVISION, otra confirma OBSERVADO, y la primera vuelve a obtener OBSERVADO mediante el puerto con lectura actual bajo bloqueo.

## Flujo real contra Docker

Se utilizó el proyecto existente aislado agua-stage2-verificacion, con tmp/auth.env, MySQL en 33316 y backend en 18088. Se inició sesión como administrador, se crearon dos técnicos y geografía/cuerpo/salida por REST, y se inició sesión como los técnicos. Las credenciales temporales se generaron en memoria y no se incluyen en documentos ni código.

El primer registro devolvió BORRADOR, NTU 12.5 → TURBIA, área 7.5 y caudal 6, ignorando resultados derivados y un tecnicoId falsos enviados por el cliente. Se envió, se observó administrativamente, se corrigió a NTU 5 → LIGERAMENTE_TURBIA, se reenvió y se aprobó. El historial tiene cuatro entradas. Se verificaron 401/403/404/409, filtros, edición bloqueada y el rollback de una solicitud fallida con archivo duplicado.

La comprobación SQL posterior confirmó APROBADO, fecha 2026-12-05 10:30:00, NTU 5.000000, área 7.500000000000, caudal 6.000000000000000000, cuatro revisiones y una referencia. La vista muestreos_publicados contiene cero filas para ese muestreo. La salida se dejó FINALIZADA y rechaza nuevos registros.

Se conservan para inspección estos registros de verificación (no son IDs de ejemplo para otras bases):

- tecnico1: `1235`
- tecnico2: `1236`
- departamento: `713`
- municipio: `711`
- comunidad: `711`
- cuerpo: `631`
- salida: `279`
- muestreo: `312`

Los contenedores permanecen activos. No se eliminó ningún volumen ni información anterior. Las pruebas con rollback y sus fixtures concurrentes se limpiaron; los registros anteriores corresponden exclusivamente a la demostración HTTP conservada.

## Correcciones y decisiones técnicas

Se reutilizaron modelos, entidades, tablas, repositorios, configuración JWT y servicio registrador anteriores. Se añadieron objetos de valor, ocho contratos de casos de uso, historial, consultas y dos controladores; no se creó otro servicio con reglas duplicadas. V1–V6 y las dependencias permanecen intactas.

La prueba del último instante del día detectó que el mapeo anterior LocalDateTime/Timestamp con calendario UTC desplazaba la fecha desde Windows. Se adoptó JDBC directo LocalDateTime en las fechas de muestreo y nuevas auditorías/revisiones. La prueba verifica tanto la respuesta como el valor SQL exacto 23:59:59.999999. No se modificó globalmente la conversión de otros módulos ni se desplazaron datos históricos.

La prueba con snapshot previo detectó que un refresco JPA no garantizaba obtener el estado actualizado. El adaptador descarta su instancia previa y carga mediante SELECT FOR UPDATE nativo. Los adaptadores de análisis/referencias reutilizan ese puerto. Las pruebas de concurrencia pasan con esa implementación.

Se mantienen identidades de salida/cuerpo/técnico. Cerrar una salida impide nuevos registros, pero permite completar o corregir registros BORRADOR/OBSERVADO existentes. La precisión decimal rechaza entradas que MySQL redondearía y conserva productos exactos. Los rangos NTU son provisionales y no certifican potabilidad. Consultar [decisiones y fórmulas](arquitectura/analisis-agua.md).

La prueba anterior de publicación interna ahora realiza envío y aprobación antes de publicar, para respetar la transición nueva; no se añadió publicación REST. La prueba anterior de registro de muestreo usa una fecha fija dentro del periodo en lugar del reloj actual. La expectativa del esquema cambia de seis a siete migraciones y de trece a catorce tablas. No se eliminaron pruebas anteriores.

## Reproducir

Desde la raíz, pruebas sin MySQL y compilación:

```powershell
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml verify -B -ntp
.\file-service\mvnw.cmd -f file-service/pom.xml verify -B -ntp
```

Configurar .env a partir de .env.example sin sobrescribir un archivo existente. Definir secretos locales para MySQL/JWT y, solo en una base vacía, el bootstrap del administrador según README:

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -f infrastructure/compose.yaml up -d --build
docker compose --env-file .env -f infrastructure/compose.yaml ps
docker compose --env-file .env -f infrastructure/compose.yaml logs --tail 100 backend-admin
```

Integración sobre una base MySQL dedicada, ajustando puerto/usuario/base (esta ejecución utilizó 33316):

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/agua?connectionTimeZone=UTC'
$env:DB_USERNAME = 'agua_app'
$taskPassword = Read-Host 'Contraseña MySQL de pruebas' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $taskPassword).Password
$env:BOOTSTRAP_ADMIN_ENABLED = 'false'
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml -Pmysql-it verify -B -ntp
Remove-Item Env:DB_PASSWORD
```

Ese comando ejecuta todas las pruebas anteriores y las nuevas, incluido el flujo JWT y los escenarios concurrentes. Para solo las nuevas integradas, conservando unitarias:

```powershell
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml -Pmysql-it '-Dit.test=MuestreosHttpIT' verify -B -ntp
```

Para repetir manualmente el flujo real, preparar una salida con sus técnicos/cuerpo y ejecutar en orden [muestreos.http](http/muestreos.http), sustituyendo tokens e IDs; contiene registro, envío, observación, corrección, reenvío, aprobación y rechazos. [Contrato API](api/muestreos.md).

Inspección de esquema y del resultado, ajustando el ID a la base utilizada:

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml exec mysql mysql -uagua_app -p agua
```

```sql
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SHOW TABLES;
SHOW TRIGGERS;
SELECT * FROM muestreos WHERE id = 312;
SELECT * FROM analisis_turbidez WHERE muestreo_id = 312;
SELECT * FROM analisis_caudal WHERE muestreo_id = 312;
SELECT * FROM revisiones_muestreo WHERE muestreo_id = 312 ORDER BY id;
```

Para consultar el entorno de esta ejecución, sustituir --env-file .env por --env-file tmp/auth.env y añadir -p agua-stage2-verificacion. Detener con down sin -v conserva el volumen. No se ejecutó clean/repair de Flyway.

## Errores pendientes y límites

No quedan errores funcionales conocidos ni pruebas fallidas de esta etapa. Maven mostró el aviso 401 de un repositorio externo configurado globalmente y Mockito el aviso de carga dinámica de agente en Java 21; no impidieron los builds y no se cambió la configuración global.

No se implementaron carga física/file-service, publicación definitiva, portal público, frontend, pH/oxígeno/temperatura, proxy, SSL ni CI/CD. No se efectuaron pruebas de carga ni un análisis exhaustivo de todos los órdenes posibles de concurrencia. [Inventario completo](archivos-etapa-muestreos.md).
