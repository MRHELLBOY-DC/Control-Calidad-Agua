# Imágenes y construcción

> Etapa anterior de seis servicios. La entrada normal actual usa ocho servicios y un solo puerto HTTP; consultar [arquitectura actual](arquitectura-despliegue.md) y [pruebas del proxy](pruebas-balanceo.md). Los puertos/comandos directos siguientes corresponden a desarrollo o diagnóstico histórico.

|Componente|Build|Runtime|Usuario|
|---|---|---|---|
|backend-admin|Temurin21 JDK + Maven Wrapper|Temurin21 JRE Alpine + curl|agua|
|file-service|Temurin21 JDK + Maven Wrapper|Temurin21 JRE Alpine + curl|agua|
|frontend-admin|Node 24 Alpine + npm ci workspace|Nginx stable Alpine|nginx|
|frontend-public|Node 24 Alpine + npm ci workspace|Nginx stable Alpine|nginx|

Los Dockerfiles Java conservan Maven Wrapper y cache BuildKit /root/.m2; crean JAR con pruebas omitidas durante el build. Las pruebas se ejecutan expresamente por separado: no declarar que construir imagen ejecuta tests. Se conserva Java 21 y Boot 4.2.0. El backend agrega Actuator exclusivamente para salud; readiness incluye la consulta DB y no expone detalles. No se añadieron migraciones ni cambió la lógica del negocio.

Los frontends usan contexto raíz del monorepo, copian ambos manifiestos workspace y el lockfile, instalan únicamente el workspace necesario y compilan Vite. `.dockerignore` excluye .env/.env.local, node_modules, target, dist, tmp, salida y Git. No copiar un contexto de solo frontend-admin porque faltaría el lockfile/workspaces.

Los runtimes no contienen Node, Maven ni servidores de desarrollo. Nginx usa rutas SPA, compresión, caché larga para assets con hash y revalidación HTML. La plantilla se resuelve al arrancar; solo variables con prefijo ADMIN_ o PUBLIC_ se sustituyen, preservando las variables propias Nginx. El script administrativo .envsh se importa antes de envsubst y normaliza Spring 101MB a Nginx 101M. Scripts de Linux usan LF, también definido en .gitattributes.

Todos los procesos Java y Nginx de aplicación se ejecutan sin root y con no-new-privileges/cap_drop ALL. Nginx escribe solo sus ficheros de trabajo/configuración efímera; no persiste datos de aplicación. Docker usa su valor habitual ip_unprivileged_port_start=0 para poder escuchar en80 sin capacidades. MySQL utiliza el entrypoint oficial para preparar volumen/permisos y luego ejecuta mysqld como mysql. No hay modo privileged ni socket Docker montado.

Los healthchecks usan curl en imágenes Java y wget BusyBox en Nginx. Compose configura intervalos/start_period/retries propios; la salud del backend espera DB, no solamente proceso/puerto. file-service prepara /app/uploads como agua; el volumen conserva UID/GID existente. El directorio configurable debe permanecer en /app/uploads o debajo de él para estar persistido.

## API y streaming

El panel admite el límite de solicitud FILE_MAX_REQUEST_SIZE, Authorization Bearer, multipart, Range e If-Range; deshabilita buffering de petición/respuesta y caché de API. Público admite solo GET, elimina credenciales de usuario/internas, conserva Range y no almacena resultados privados. Se utiliza DNS Docker con resolver renovable, sin IP fija, y timeouts de conexión5s/respuesta65s. No se configura CORS adicional ni se accede a file-service desde navegador.

## Dos réplicas

Solo frontend-public-1 declara build. Ambas usan FRONTEND_PUBLIC_IMAGE y public-2 no vuelve a construir ni descarga otra etiqueta. PUBLIC_INSTANCE_ID cambia únicamente la cabecera de diagnóstico de cada contenedor, no el JS compilado. PUBLIC_DIAGNOSTICS=false la omite; en pruebas locales se habilita. No poner información sensible en ese identificador.

[Google Maps y build secret](google-maps.md). [Comandos Compose](docker-compose.md).
