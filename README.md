# Control de Calidad de Agua

Monorepo universitario con Java 21, Spring Boot 4.2.0, arquitectura hexagonal modular, React + TypeScript y MySQL 8.4. Incluye dominio, persistencia, autenticación JWT y gestión REST de usuarios, localidades, cuerpos de agua, salidas y muestreos.

## Estructura

```text
backend-admin/           Dominio, casos de uso, adaptadores JPA y migraciones Flyway
file-service/            Servicio independiente de multimedia y metadatos persistentes
frontend-admin/          Aplicación administrativa/técnica React + TypeScript
frontend-public/         Portal ciudadano AquaControl de lectura pública
infrastructure/          Compose de ocho servicios, HTTPS y runner CI/CD independiente
docs/                    Diagramas, decisiones e instrucciones de verificación
.github/workflows/       CI hospedado y CD local con validación del SHA probado
pom.xml                  Agregador Maven de ambos servicios
package.json             Workspaces npm de ambos frontends
.env.example             Variables documentadas, sin contraseñas reales
```

Los documentos PDF y PNG originales se conservan en la raíz. Se implementan los módulos administrativos/técnicos, frontend-admin y frontend-public, proxy inverso, balanceador y TLS local. Se prepara CI/CD con GitHub Actions y runner Ubuntu separado. El runner fue registrado con autorización y conserva su identidad al recrearse; el primer commit/push y la ejecución real de CI/CD siguen pendientes. No se añaden análisis de pH, oxígeno o temperatura.

## Arquitectura y comportamiento

`backend-admin` implementa los módulos usuarios, localidades, cuerposagua, salidascampo, muestreos, archivos y publicaciones. Se completan publicaciones, portalpublico, reportes y dashboard con puertos de lectura y proyecciones JDBC. Los modelos del dominio son Java puro y los puertos no exponen entidades JPA. La aplicación coordina transacciones; infraestructura implementa repositorios, mapeos y configuración.

Flyway crea el esquema y Hibernate solo lo valida. El modelo tiene 18 tablas de negocio, dos vistas públicas y la tabla de historial Flyway. El backend guarda referencias y asociaciones de multimedia; `file-service` mantiene la propiedad de su almacenamiento y no comparte claves foráneas con el backend.

Las salidas con muestreos no pueden editarse ni eliminarse. Se validan asignaciones, roles, fechas, coordenadas y medidas. El caudal se calcula automáticamente y las consultas públicas solo devuelven muestreos publicados con publicación existente. La publicación requiere aprobación previa, ambos análisis completos y un administrador activo. La API de salidas de campo está disponible para administradores y técnicos autenticados. La API de muestreos permite borradores, análisis y revisión; la publicación por HTTP permite publicar, retirar y republicar con auditoría.

Los rangos de turbidez son provisionales: `<1`, `[1,5)`, `[5,10)`, `[10,50]`, `>50`. **La clasificación de turbidez no certifica la potabilidad del agua.**

## Autenticación y usuarios

Administradores y técnicos utilizan POST `/api/auth/login` con email/password. El backend verifica hash y estado ACTIVO y devuelve un JWT Bearer con una hora de duración por defecto. GET `/api/auth/me` devuelve el perfil propio. Solo un administrador puede crear, listar, editar, dar de baja y reactivar usuarios en `/api/usuarios`. PÚBLICO no es un rol de la base.

Las contraseñas nuevas usan BCrypt; los hashes PBKDF2 anteriores se conservan y se migran al login cuando su longitud permite BCrypt sin truncamiento. Cada petición comprueba estado y versión del usuario en MySQL; los JWT anteriores a una baja o edición dejan de funcionar.

Consultar [contratos, permisos y ejemplos](docs/seguridad/autenticacion.md) y [arquitectura de seguridad](docs/arquitectura/seguridad.md).

## Localidades y cuerpos de agua

Los administradores pueden registrar, editar, consultar y buscar departamentos, municipios, comunidades y cuerpos de agua. Las listas son paginadas y admiten filtros jerárquicos. Se normalizan nombres y se rechazan duplicados territoriales dentro de su ámbito. Los cuerpos incluyen fechas de auditoría y referencias multimedia; el almacenamiento físico sigue perteneciendo a file-service.

Rutas principales: `/api/departamentos`, `/api/municipios`, `/api/comunidades` y `/api/cuerpos-agua`. Se agregan `/api/departamentos/{id}/municipios` y `/api/municipios/{id}/comunidades`. Todas requieren un administrador autenticado. No se publican automáticamente en el portal.

Consultar [contratos y ejemplos](docs/api/localidades-y-cuerpos-agua.md), [decisiones de arquitectura](docs/arquitectura/localidades-y-cuerpos-agua.md) y [verificación](docs/verificacion-localidades.md).

## Requisitos y compilación

JDK 21, Node.js 24 LTS para los frontends y Docker Desktop con Compose v2 para MySQL/contenedores. Se incluyen Maven Wrapper en ambos servicios y el lockfile npm. Los tests unitarios del backend utilizan JUnit 5.14.5 y Mockito; no requieren MySQL.

Desde la raíz, en PowerShell:

```powershell
.ackend-admin\mvnw.cmd -f backend-admin/pom.xml verify -B -ntp
# Alternativa: compilar y verificar ambos servicios Java.
.ackend-admin\mvnw.cmd -f pom.xml verify -B -ntp
```

JAR: `backend-admin/target/backend-admin-0.0.1-SNAPSHOT.jar`. La primera compilación requiere Internet para descargar Maven/dependencias. En macOS/Linux usar `sh backend-admin/mvnw` y rutas equivalentes.

## Ejecutar AquaControl con HTTPS local

Se conservan ocho servicios y un proxy inverso independiente del balanceador. Solo reverse-proxy publica localhost80/443; TLS termina allí y la comunicación interna sigue por HTTP. Dominios: https://aquacontrol.test y https://admin.aquacontrol.test.

```powershell
# Desde la raíz, usando el .env local existente. No sobrescribir credenciales.
# OpenSSL se ejecuta en Docker temporal; no se instala en Windows.
.\infrastructure\scripts\generar-certificados.ps1
docker compose config --quiet
docker compose up -d --build
docker compose ps
.\infrastructure\scripts\verificar-https.ps1 -SinBuild
```

La CA y los certificados generados se ignoran en Git; solo scripts/configuraciones están versionados. CA válida existente se reutiliza y su clave queda cifrada/protegida con DPAPI y ACL. Nginx monta únicamente la pareja del servidor, nunca la clave CA.

**Configuración Windows completada con autorización:** ambos dominios están en hosts y la CA pública se instaló solo en CurrentUser Root. Edge aceptó HTTPS sin excepciones y Maps funcionó en ambos dominios, sin contenido mixto observado. Para otra computadora, generar su propia CA y seguir la guía Windows; no usar-k ni ignorar errores TLS.

[HTTPS y arquitectura](docs/infrastructure/ssl-tls.md) · [OpenSSL y comparación con ejemplo docente](docs/infrastructure/openssl.md) · [CA propia](docs/infrastructure/autoridad-certificadora.md) · [Windows](docs/infrastructure/configuracion-windows.md) · [Renovación](docs/infrastructure/renovacion-certificados.md) · [Resultados reales](docs/infrastructure/verificacion-https.md) · [Google Maps](docs/infrastructure/google-maps.md) · [Inventario](docs/infrastructure/archivos-etapa-tls.md).

Proyecto conservado: agua-stage2-verificacion. Volúmenes originales intactos: agua-stage2-verificacion_mysql_data y agua-stage2-verificacion_water-files. No se instalaron runner/CI/CD ni autoridades externas; los resultados HTTP de etapas anteriores son históricos.

## Verificar tablas y migraciones

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml exec mysql mysql -uagua_app -p agua
```

Ingresar la contraseña local cuando se solicite (ajustar usuario/base si se personalizaron). En MySQL:

```sql
SHOW TABLES;
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT table_name FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE';
SHOW TRIGGERS;
```

Se esperan 18 tablas de negocio, `flyway_schema_history`, dos vistas (`muestreos_publicados` y `analisis_publicados_vigentes`) y 37 triggers (protección de salidas, muestreos, análisis, referencias, historial y normalización de nombres). Las columnas de área, caudal y clasificación son generadas por MySQL.

## Pruebas de integración con MySQL real

No se publica MySQL para ejecutar la batería existente. La herramienta siguiente crea un contenedor temporal de tests, usa las redes actuales y retira ese contenedor al terminar:

```powershell
python -X utf8 infrastructure/scripts/verificar-seguridad-docker.py --todos
```

Ejecuta los tests Java normales y los67 IT MySQL de la etapa actual. Usa transacciones y limpia solo sus fixtures temporales. No elimina datos previos ni volúmenes. El Maven Wrapper del host continúa disponible para pruebas unitarias; una ejecución IDE contra MySQL externo requiere variables DB_* propias. No hay un proceso Java del host necesario para operar AquaControl.

## Proyectos conservados

```powershell
.ile-service\mvnw.cmd -f file-service/pom.xml verify
npm.cmd ci
npm.cmd run build
npm.cmd run lint
# Una terminal por frontend:
npm.cmd run dev:admin
npm.cmd run dev:public
```

Los comandos Vite anteriores son opcionales para desarrollar en5173/5174. El arranque normal usa el proxy HTTP único y los dominios .test. Para desarrollo opcional Vite, habilitar el overlay compose.diagnostics.yaml y usar VITE_DEV_API_TARGET=http://127.0.0.1:18088. Los puertos8091/8092/8093 solo se abren con ese overlay. Las variables VITE son públicas y no deben contener secretos.

## Salidas de campo

El administrador programa y gestiona `/api/salidas-campo`; el técnico consulta exclusivamente `/api/tecnico/salidas-campo`, usando su identidad JWT. Hay filtros, paginación, orden permitido y control de transiciones. V6 incorpora auditoría y convierte EN_CURSO a EN_PROGRESO conservando datos. La edición de planificación y la eliminación quedan bloqueadas con muestreos; el cambio de estado permite avanzar/cerrar sin cambiar asignaciones.

- [Contrato REST](docs/api/salidas-campo.md) y [peticiones HTTP](docs/http/salidas-campo.http).
- [Diagramas y decisiones](docs/diagramas/salidas-campo.md).
- [Verificación ejecutada](docs/verificacion-salidas-campo.md).
- [Archivos creados y modificados](docs/archivos-etapa-salidas-campo.md).

## Muestreos, turbidez y caudal

El técnico registra y corrige sus borradores/observados en `/api/tecnico/muestreos`; el administrador revisa en `/api/muestreos`. Enviar a revisión requiere turbidez y caudal completos. Se conserva un historial de actores, fechas y motivos. Aprobar no publica ni permite editar los valores originales del técnico.

- [Contrato REST y ejemplos](docs/api/muestreos.md).
- [Fórmulas, unidades y precisión](docs/arquitectura/analisis-agua.md).
- [Secuencia](docs/diagramas/flujo-muestreos.md) y [estados](docs/diagramas/estados-muestreo.md).
- [Peticiones HTTP](docs/http/muestreos.http).
- [Verificación y comandos](docs/verificacion-muestreos.md), [archivos de la etapa](docs/archivos-etapa-muestreos.md).

## Archivos y microservicio independiente

file-service valida y almacena imágenes JPEG/PNG/WEBP (10 MiB) y videos MP4/WEBM (100 MiB). Bytes y metadatos propios se publican juntos en el volumen `water-files`; no utiliza la base administrativa. Los usuarios acceden exclusivamente por backend-admin con JWT y permisos sobre el cuerpo/muestreo. El técnico solo carga o retira evidencias en BORRADOR/OBSERVADO. El administrador puede seleccionar una imagen principal de un cuerpo y consultar evidencias durante revisión.

La comunicación interna usa `http://file-service:8081`, `X-Service-Key`, timeouts y streaming con Range. El backend conserva asociaciones UUID y operaciones durables de compensación/borrado. Una caída puede responder 202 al borrar mientras la tarea completa la retirada física; no se reintentan cargas automáticamente. Las referencias de metadatos anteriores permanecen como históricas, sin inventar binarios.

```powershell
# Compilar cada servicio independientemente:
.\file-service\mvnw.cmd -f file-service/pom.xml verify -B -ntp
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml verify -B -ntp
# Reconstruir exclusivamente file-service conservando el volumen:
docker compose --env-file .env -f infrastructure/compose.yaml up -d --no-deps --build --force-recreate file-service
# Healthcheck desde el propio contenedor; no existe puerto público 8081:
docker compose --env-file .env -f infrastructure/compose.yaml exec file-service curl --fail http://127.0.0.1:8081/actuator/health
```

Mantener el nombre de proyecto Compose y ambos volúmenes `mysql_data` y `water-files`; no utilizar `down -v`. El directorio configurable debe quedar dentro del volumen o adaptar el montaje y sus permisos. El portal cuenta con API pública de lectura y publicaciones; frontend-admin consume esas APIs y frontend-public permite consultar esos resultados sin autenticación.

- [API, formatos y permisos](docs/api/file-service.md).
- [Arquitectura, configuración y consistencia](docs/arquitectura/microservicio-archivos.md).
- [Comunicación](docs/diagramas/comunicacion-microservicios.md) y [almacenamiento](docs/diagramas/almacenamiento-archivos.md).
- [Peticiones HTTP](docs/http/archivos.http).
- [Verificación y comandos](docs/verificacion-archivos.md), [inventario de la etapa](docs/archivos-etapa-file-service.md).

## Documentación

- [API de localidades y cuerpos de agua](docs/api/localidades-y-cuerpos-agua.md).
- [Verificación de localidades](docs/verificacion-localidades.md).
- [Archivos de esta etapa](docs/archivos-etapa-localidades.md).

- [Verificación de autenticación](docs/verificacion-autenticacion.md).
- [Archivos de autenticación](docs/archivos-etapa-autenticacion.md).
- [Modelo entidad-relación](docs/diagramas/modelo-er.md).
- [Modelo de dominio y reglas](docs/diagramas/modelo-dominio.md).
- [Persistencia, transacciones y decisiones](docs/arquitectura/base-de-datos.md).
- [ADR de persistencia](docs/adr/0002-dominio-persistencia.md).
- [Infraestructura](infrastructure/README.md).
- [Verificación de persistencia de la etapa anterior](docs/verificacion-persistencia.md).
- [Inventario de archivos](docs/archivos-etapa-persistencia.md).

El ADR 0001, el modelo preliminar y la verificación de inicialización permanecen como evidencia histórica de la etapa anterior.

## Publicaciones, portal público, reportes y dashboards

Implementados sin modificar frontends ni el almacenamiento de file-service. V9 conserva el historial de retiros/republicaciones y añade visibilidad multimedia privada por defecto. El último estado público se determina por fecha del muestreo vigente. Los artículos se entregan como texto plano.

Contratos: [publicaciones](docs/api/publicaciones.md), [portal público](docs/api/portal-publico.md), [reportes](docs/api/reportes.md), [dashboards](docs/api/dashboard.md). Decisiones: [API pública](docs/arquitectura/api-publica.md) y [flujo](docs/diagramas/flujo-publicacion.md). Ejemplos: [archivo HTTP](docs/http/publicaciones-y-consultas.http).

OpenAPI está deshabilitado por defecto: OPENAPI_ENABLED=true habilita /v3/api-docs para administradores autenticados. No se añade Swagger UI.

```powershell
# Desde la raíz, usando un .env local con secretos propios:
.\backend-admin\mvnw.cmd -f pom.xml verify -B -ntp
docker compose --env-file .env -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -f infrastructure/compose.yaml up -d --build
# No utilizar down -v: los volúmenes existentes conservan datos y archivos.
```

Las pruebas MySQL requieren configurar DB_URL, DB_USERNAME y DB_PASSWORD y ejecutar .\backend-admin\mvnw.cmd -f backend-admin/pom.xml -Pmysql-it verify. Detalles de lo realmente ejecutado: [verificación de esta etapa](docs/verificacion-publicaciones.md).

## Aplicación administrativa y técnica

Frontend en español con navegación por rol, dashboards, usuarios, localidades, cuerpos de agua con Google Maps, galerías protegidas, salidas, muestreos, revisión, publicaciones y reportes/CSV completos. Consume los contratos existentes; no incorpora datos ficticios ni cambios de backend. frontend-public se implementa en la etapa de portal ciudadano descrita abajo.

```powershell
# Node24 recomendado; instalar desde la raíz del monorepo.
npm ci
# Configurar frontend-admin/.env.local a partir de su .env.example.
# VITE_API_URL=/api y VITE_DEV_API_TARGET apuntan al backend local.
npm run dev:admin
# En otra terminal:
npm run typecheck --workspace frontend-admin
npm run lint --workspace frontend-admin
npm run test --workspace frontend-admin
npm run build --workspace frontend-admin
```

Abrir http://127.0.0.1:5173 e iniciar sesión con un usuario real. La sesión se conserva al refrescar mediante sessionStorage y se revalida con /api/auth/me; expira o se elimina al cerrar sesión. La clave Google Maps de navegador se configura solo localmente y debe restringirse por origen/API; no poner secretos internos en variables VITE. En operación Docker usar admin.aquacontrol.test mediante el proxy principal y resolución local de prueba; las rutas /api llegan directamente al backend. Vite solo se utiliza para desarrollo opcional.

[Instalación y decisiones](docs/frontend/frontend-admin.md) · [Rutas/contratos](docs/frontend/rutas.md) · [Componentes](docs/frontend/componentes.md) · [Sesión y seguridad](docs/frontend/autenticacion.md) · [Verificación ejecutada](docs/frontend/verificacion.md) · [Inventario](docs/frontend/archivos-etapa.md).

## Portal ciudadano AquaControl

Frontend público independiente, en español, con Google Maps, catálogo y filtros, resultados técnicos, historia gráfica, galerías, artículos, estadísticas y página educativa. Solo GET a los contratos públicos, sin JWT y sin acceso directo a file-service. Los rangos de turbidez son provisionales y no certifican potabilidad.

```powershell
npm ci
# Configurar frontend-public/.env.local según .env.example.
npm run dev:public
# Verificación:
npm run typecheck --workspace frontend-public
npm run lint --workspace frontend-public
npm run test --workspace frontend-public
npm run build --workspace frontend-public
```

Origen predeterminado http://127.0.0.1:5174. Durante la verificación se usó backend18088 y panel5178 porque5173 estaba ocupado por otra aplicación. La clave de navegador Google Maps se reutiliza solo en configuración local ignorada. En Docker usar aquacontrol.test mediante el proxy y el balanceador; los puertos8092/8093 solo pertenecen al overlay diagnóstico opcional. Una sola imagen sirve ambas instancias, con healthz, diagnóstico local configurable y adaptador GET del alcance público. No se configura el balanceador ni proxy principal.

[Instalación y Docker](docs/frontend/frontend-public.md) · [Rutas](docs/frontend/rutas-publicas.md) · [Mapa](docs/frontend/mapa-interactivo.md) · [Resultados/estadísticas](docs/frontend/visualizacion-resultados.md) · [Verificación ejecutada](docs/frontend/verificacion-publica.md) · [Inventario](docs/frontend/archivos-etapa-publica.md).

## CI/CD y runner Ubuntu (etapa actual)

Repositorio autorizado: https://github.com/MRHELLBOY-DC/Control-Calidad-Agua.git. CI usa GitHub-hosted; CD despliega exclusivamente el SHA de main con CI exitoso. El runner se ejecuta en Compose independiente, con Docker socket y registro persistente. El runner se registró posteriormente con autorización; no se realizó push. Ver [verificación del registro](docs/infrastructure/registro-runner.md).

```powershell
docker build -t aquacontrol-runner:2.338.2 infrastructure/runner
powershell -File infrastructure/scripts/preparar-runner.ps1
powershell -File infrastructure/scripts/verificar-runner.ps1
powershell -File infrastructure/scripts/probar-despliegue.ps1
```

La preparación rechaza sobrescribir privados existentes; ver su opción manual de sincronización. El runner actual ya está registrado y reinicia sin token; una instalación nueva requiere autorización y token temporal local de GitHub. No iniciar con token vacío esperando un registro automático. Detener el runner no detiene AquaControl.

Ver [CI/CD](docs/infrastructure/ci-cd.md), [registro y comandos del runner](infrastructure/runner/README.md), [despliegue](docs/infrastructure/despliegue-continuo.md), [rollback](docs/infrastructure/rollback.md) y [resultados reales](docs/infrastructure/pruebas-ci-cd.md). La actualización pública usa una ventana controlada por compatibilidad de assets; no se promete cero downtime.
