# Verificación Docker ejecutada — AquaControl

> Etapa anterior de seis servicios. La entrada normal actual usa ocho servicios y un solo puerto HTTP; consultar [arquitectura actual](arquitectura-despliegue.md) y [pruebas del proxy](pruebas-balanceo.md). Los puertos/comandos directos siguientes corresponden a desarrollo o diagnóstico histórico.

Ejecutada el 30 de noviembre de 2026 en Windows con Docker Desktop Linux/Compose 2.39.1. Proyecto existente **agua-stage2-verificacion**; no se tocaron contenedores de otros proyectos. Se revisaron los logs y los 100 tests de la etapa anterior, y se volvieron a ejecutar los tests en esta etapa.

## Estado final y acceso

|Servicio|Estado|Healthcheck|Puerto host|Puerto interno|
|---|---|---|---|---|
|mysql|running|healthy|Sin publicar|3306|
|backend-admin|running|healthy|Sin publicar|8080|
|file-service|running|healthy|Sin publicar|8081|
|frontend-admin|running|healthy|127.0.0.1:8091|80|
|frontend-public-1|running|healthy|127.0.0.1:8092|80|
|frontend-public-2|running|healthy|127.0.0.1:8093|80|

URLs: http://127.0.0.1:8091 (panel), http://127.0.0.1:8092 y http://127.0.0.1:8093 (portales). No se requiere npm run dev, Java del host ni puertos MySQL/backend expuestos. Los puertos 8091/8092/8093 estaban disponibles antes del arranque.

Ambas instancias públicas ejecutan exactamente `sha256:2565e847f79d8a199f42ad54c8834481e70d6d92597a2108ed0755358a583669`. Se compararon ID de imagen, HTML y estadísticas del mismo backend; sus cabeceras X-AquaControl-Instance son frontend-public-1 y frontend-public-2. La imagen se construye en un solo servicio y public-2 no tiene build.

## Comprobaciones realmente ejecutadas

|Prueba|Resultado|
|---|---|
|docker compose config --quiet|Correcto; también overlay diagnóstico y compatibilidad pública|
|docker compose build|Cuatro imágenes de aplicación construidas; un único build público|
|docker compose up -d --build|Sistema completo levantado desde raíz|
|docker compose up -d y espera de salud|Seis servicios saludables|
|docker compose ps/images, docker network ls/volume ls|Ejecutados y registrados en tmp|
|Tests frontend|100:48 administrativos +52 públicos, sin fallos|
|TypeScript de ambos workspaces|typecheck correcto y compilación tsc -b|
|ESLint ambos workspaces|Correcto, cero advertencias permitidas|
|Build Vite ambos workspaces|Correcto; también npm ci dentro de imágenes|
|Maven verify ambos servicios|219 tests backend +34 file-service:253 sin fallos|
|Integración MySQL completa|67 tests en8 clases, sin fallos; incluye11 de seguridad y la nueva comprobación de salud|
|Navegador contra Nginx8091/8092|Flujo de registro/revisión/publicación/retiro;43 respuestas públicas GET, sin JWT|
|Maps8091|Tiles y selección real de coordenadas en formulario, sin guardar cambios|
|Maps8092/8093|Tiles y marcador/popup reales en ambos orígenes|
|Responsive real|1440×1000 y390×844 sin desbordamiento, heredado y reejecutado en el flujo Docker|
|Multipart/imagen/video|Carga y visualización con servicios reales; video público 206 durante publicación|
|Range tras reconstrucción|206 y bytes0–15 de WEBM coinciden exactamente con el archivo original|
|Aislamiento|MySQL/file-service/backend sin PortBindings; SPA solo frontend-network y DNS sin acceso a mysql/file-service|
|Credencial interna|file-service rechaza 401 sin X-Service-Key; backend obtiene metadatos con credencial|
|Acceso privado|Contenido anónimo privado 404; ruta administrativa anónima 401; publicaciones retiradas 404|
|Escritura pública|POST público 405; ruta administrativa del Nginx público 404|
|Usuarios/permisos|Java como agua, Nginx como nginx; UID distinto de 0, cap_drop ALL y no-new-privileges|
|Secretos frontend|JWT/servicio/MySQL/bootstrap ausentes del entorno runtime y JS de las tres SPA|
|Maps compilado|Clave pública de navegador presente en ambos builds, sin imprimirla ni versionarla|
|Independencia|Se detuvo/recreó cada instancia por separado; la otra siguió devolviendo API 200 con el mismo contenedor|
|Persistencia|Hashes idénticos de cuerpo/muestreo/PNG/metadatos tras recrear ambos Java y reiniciar MySQL|
|Datos anteriores|IDs conservados en 16 tablas con ID;9 migraciones Flyway válidas, ninguna modificada|

No sumar ejecuciones repetidas del mismo test como casos adicionales. La batería única descrita comprende **420 pruebas**:100 frontend,253 Java normales y67 de integración MySQL. Se ejecutaron todos los IT existentes: BackendAdminApplication1, PersistenciaMySql7, CatalogosHttp13, SalidasCampoHttp10, MuestreosHttp11, MultimediaHttp6, PublicacionesPortalHttp8 y SeguridadHttp11. La ejecución focalizada previa de seguridad no se suma de nuevo.

## Datos de demostración y persistencia

El flujo E2E creó registros propios identificados como Portal y conservó su historial. IDs: técnico 2059, cuerpo 1223, salida 501, muestreo 539, imagen 246, video 247, evidencia 249, publicaciones 54/55.

El snapshot tomó hashes SHA256 de respuestas administrativas, metadatos y PNG, montajes de volúmenes y Flyway. Después se ejecutaron **up --build --no-deps --force-recreate** por separado para backend-admin/file-service, restart mysql y espera de salud. Los mismos IDs, hashes y volúmenes permanecieron; la imagen sigue accesible con JWT. También se comprobaron IDs anteriores a la etapa. Los tests IT revierten sus transacciones; no borran datos previos.

Estado de cierre de demostraciones: publicaciones RETIRADA, archivos generales privados, muestreos aprobados sin exposición pública, salida FINALIZADA y técnico INACTIVO. Se conservaron las demostraciones E2E y toda la información anterior. Los tests revierten sus transacciones y, en casos concurrentes, limpian únicamente sus propios registros temporales. No se eliminaron volúmenes. Se conservaron exactamente agua-stage2-verificacion_mysql_data y agua-stage2-verificacion_water-files.

Redes activas: agua-stage2-verificacion_frontend-network, _backend-network y _database-network. Las dos últimas internal:true. Redes antiguas se conservaron sin conexiones, sin limpiar recursos globales. Los seis servicios quedan ejecutándose al finalizar; no quedan contenedores temporales del test IT ni servidores Vite iniciados por esta etapa.

## Incidencias corregidas y límites

El panel devolvía503 en /api: ahora su Nginx comunica con backend por DNS, preserva multipart/JWT/Range y limita tamaño. El backend no tenía healthcheck: se incorporó Actuator exclusivamente de salud, con readiness DB y prueba de seguridad. Nginx no acepta la unidad Spring 101MB: el .envsh administrativo la normaliza a 101M antes de envsubst. Ambos runtimes frontend se cambiaron a usuario nginx y se comprobaron sin capacidades.

No hay fallos pendientes detectados en las verificaciones descritas. No se reinició Docker Desktop ni el equipo; restart unless-stopped quedó configurado, pero no se afirma haber probado ese reinicio. No se hizo auditoría formal de seguridad, carga masiva ni restauración de backups. Google Maps funcionó en los tres orígenes; no se inspeccionaron/modificaron restricciones o cuotas en Google Cloud Console. El responsable debe revisar la clave pública antes de otros orígenes. Tras recrear backend puede haber un breve fallo transitorio de API hasta renovar DNS/conexiones; no se ofrece continuidad sin cortes ni balanceador en esta etapa.

## Reproducir

Usar el .env local existente; no sobrescribirlo. Comandos desde la raíz:

```powershell
docker compose config --quiet
docker compose build
docker compose up -d --wait --wait-timeout 180
docker compose ps
docker compose images
docker network ls
docker volume ls
# Alternativa de arranque único:
docker compose up -d --build
```

Pruebas opcionales desde host (Node 24/Python3/Edge para navegador; Java 21 solo para Maven fuera de Docker):

```powershell
npm ci
npm run typecheck --workspaces
npm run lint --workspaces
npm run test --workspaces
npm run build
.\backend-admin\mvnw.cmd -f pom.xml verify -B -ntp
python -X utf8 infrastructure/scripts/verificar-seguridad-docker.py --todos
# Credenciales administrativas locales de verificación en .env; no activar bootstrap en base existente.
$env:E2E_ENV_FILE='.env'
$env:E2E_ADMIN_URL='http://127.0.0.1:8091'
$env:E2E_PUBLIC_URL='http://127.0.0.1:8092'
npm run test:e2e --workspace frontend-public
node frontend-public/e2e/infraestructura-real.mjs
python -X utf8 infrastructure/scripts/verificar-infraestructura.py snapshot
docker compose up -d --build --no-deps --force-recreate --wait backend-admin
docker compose up -d --build --no-deps --force-recreate --wait file-service
docker compose restart mysql
docker compose up -d --wait --wait-timeout 180
python -X utf8 infrastructure/scripts/verificar-infraestructura.py check
```

E2E crea demostraciones y conserva su auditoría; usar una instalación local de verificación, no datos de producción. Snapshot/check requiere tmp/public-e2e-ids.json generado por ese flujo y las credenciales administrativas locales válidas (BOOTSTRAP_ADMIN_EMAIL/PASSWORD se reutilizan solo para login de pruebas).

[Operación y actualización](docker-compose.md), [Dockerfiles](dockerfiles.md), [redes](redes-docker.md), [volúmenes](volumenes.md), [variables](variables-entorno.md), [Maps](google-maps.md), [inventario de archivos](archivos-modificados.md).

Evidencias locales ignoradas: tmp/devops-frontend-tests.log, devops-java-tests-final.log, devops-seguridad-it.log, devops-mysql-it-todos.log, devops-typecheck.log, devops-lint-final.log, devops-build-frontend.log, devops-build-final.log, devops-up-final.log, devops-check-final.log, devops-verificacion.json, devops-persistencia.json, devops-mapas.json, devops-replicas-independientes.json y public-e2e-resultados.json. Capturas: devops-mapa-admin.png, devops-mapa-public-1.png, devops-mapa-public-2.png y las capturas del flujo público. Los archivos de resultados no incluyen contraseñas/tokens ni la clave Maps.
