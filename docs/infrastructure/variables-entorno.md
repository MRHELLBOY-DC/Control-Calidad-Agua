# Variables de entorno

> Etapa anterior de seis servicios. La entrada normal actual usa ocho servicios y un solo puerto HTTP; consultar [arquitectura actual](arquitectura-despliegue.md) y [pruebas del proxy](pruebas-balanceo.md). Los puertos/comandos directos siguientes corresponden a desarrollo o diagnóstico histórico.

La raíz .env es la fuente de Compose; está ignorada por Git y por .dockerignore. .env.example contiene nombres y valores no secretos. Spring no lee automáticamente el archivo .env cuando se ejecuta desde IDE; Compose sí inyecta las variables declaradas. No imprimir docker compose config sin --quiet ni docker inspect completo en un canal compartido, porque las variables de servicios contienen credenciales.

|Grupo|Variables|Uso|
|---|---|---|
|Proyecto/datos|COMPOSE_PROJECT_NAME, MYSQL_VOLUME_NAME, FILES_VOLUME_NAME|Conservar nombres originales|
|MySQL|MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD|Solo MySQL y credencial app al backend|
|JDBC|DB_URL, DB_USERNAME, DB_PASSWORD|Compose deriva jdbc:mysql://mysql:3306/... y MYSQL_USER/PASSWORD|
|JWT|JWT_SECRET, JWT_ISSUER, JWT_AUDIENCE, JWT_TTL_SECONDS|Backend; nombres existentes conservados|
|Bootstrap|BOOTSTRAP_ADMIN_ENABLED/EMAIL/PASSWORD/NOMBRE/APELLIDO|Primer administrador; no ADMIN_EMAIL/PASSWORD alternativos|
|Archivos|FILE_SERVICE_KEY, FILE_SERVICE_URL|Credencial existente, no FILE_SERVICE_TOKEN nuevo; DNS interno|
|Almacenamiento|FILE_STORAGE_PATH|/app/uploads o subdirectorio; volumen /app/uploads|
|Límites|FILE_MAX_IMAGE_BYTES, FILE_MAX_VIDEO_BYTES, FILE_MAX_IMAGE_PIXELS|10MiB,100MiB,25millones píxeles por defecto|
|Multipart|FILE_MAX_UPLOAD_SIZE, FILE_MAX_REQUEST_SIZE|100MB/101MB; mismo límite Nginx/panel|
|REST|FILE_CONNECT_TIMEOUT_MS, FILE_READ_TIMEOUT_MS|3000/60000ms|
|Recuperación|FILE_ABANDONED_SECONDS, FILE_RECOVERY_MS|300s/60000ms; trabajo compensatorio existente|
|Puertos|FRONTEND_ADMIN_PORT, FRONTEND_PUBLIC_1_PORT, FRONTEND_PUBLIC_2_PORT|8091/8092/8093 localhost|
|Diagnóstico opcional|MYSQL_PORT, BACKEND_ADMIN_PORT|Solo overlay diagnóstico;33316/18088|
|Imágenes|BACKEND_ADMIN_IMAGE, FILE_SERVICE_IMAGE, FRONTEND_ADMIN_IMAGE, FRONTEND_PUBLIC_IMAGE|Etiquetas; una sola pública|
|Portal|PUBLIC_ADMIN_URL, PUBLIC_DIAGNOSTICS|Enlace absoluto del navegador y cabecera opcional|
|Maps|VITE_GOOGLE_MAPS_API_KEY, VITE_GOOGLE_MAPS_MAP_ID|Build público en ambos frontends|
|Colecciones|VITE_COLLECTION_MAX_RECORDS|Límite público explícito5000; no truncar silenciosamente|
|OpenAPI|OPENAPI_ENABLED|false; acceso administrador si se habilita|

VITE_API_URL=/api se fija en los build args Compose. VITE_FILE_MAX_IMAGE_BYTES/VIDEO_BYTES se derivan de los límites backend y PUBLIC_ADMIN_URL se compila como VITE_ADMIN_URL. Las URLs API_UPSTREAM y los puertos internos8080/8081 son configuración interna del Compose; no confundir BACKEND_ADMIN_PORT host del overlay con el8080 interno fijo.

No se pasan secretos JWT/MySQL/servicio/bootstrap a los Dockerfiles frontend ni a su entorno runtime. La clave Maps es una credencial **pública de navegador**, no una excepción para incorporar secretos de servidores. Su visibilidad se controla mediante restricciones Google. No hay refresh tokens/sesiones privadas en el portal.

Cambiar un valor VITE requiere reconstruir la imagen. Para rotar la clave Maps entregada como secret, construir ambos frontends con --no-cache porque el contenido del secret no invalida por sí solo la caché de BuildKit. Cambiar un upstream o cabecera runtime requiere recrear el contenedor y no cambia el JS. NGINX_ENVSUBST_FILTER protege las variables Nginx de sustitución accidental. Los scripts rechazan upstreams con rutas/credenciales o identificadores mal formados.
