# Proxy inverso HTTP de AquaControl

> Etapa HTTP anterior. El proxy actual termina TLS en443 y redirige80; ver [HTTPS vigente](ssl-tls.md) y [resultados TLS](verificacion-https.md). Los resultados HTTP siguientes se conservan como evidencia histórica.

El servicio `reverse-proxy` es el único punto de entrada normal. Usa la imagen oficial `nginx:1.30.8-alpine`, independiente de `load-balancer`. El puerto 80 estaba libre en Windows y se publicó solo 127.0.0.1:80. No se editó hosts, no se configuró TLS ni se instalaron certificados.

## Configuración versionada

- infrastructure/nginx/reverse-proxy/nginx.conf: contexto HTTP, logs, DNS y upstreams.
- conf.d/public.conf: aquacontrol.test.
- conf.d/admin.conf: admin.aquacontrol.test.
- conf.d/default.conf: dominios desconocidos 421.
- proxy-headers.inc: cabeceras canónicas y timeouts.
- start.sh: valida FILE_MAX_REQUEST_SIZE recibido como PROXY_MAX_REQUEST_SIZE y genera únicamente /tmp/limits.conf.

Los archivos se montan read-only. El contenedor ejecuta nginx sin root, con cap_drop ALL, no-new-privileges y filesystem read-only; solo /tmp es tmpfs efímero. No se editan instalaciones/configuraciones dentro de contenedores en ejecución.

|Host|Ruta|Destino/resultado|
|---|---|---|
|aquacontrol.test|GET /api/public/**|backend-admin:8080, sin credenciales de navegador|
|aquacontrol.test|Otros métodos /api/public/**|405|
|aquacontrol.test|/api/ y /api|403, incluidos módulos administrativos/técnicos|
|aquacontrol.test|GET/HEAD de la SPA|load-balancer:80|
|admin.aquacontrol.test|/api/**|backend-admin:8080; JWT y permisos existentes|
|admin.aquacontrol.test|GET/HEAD de la SPA|frontend-admin:80|
|Desconocido|Cualquier ruta|421|

Se bloquean rutas de actuadores/documentación interna y archivos ocultos. Las rutas SPA profundas funcionan porque el frontend sigue sirviendo index.html. No se exponen file-service ni MySQL. El backend mantiene sus reglas: restringir rutas en Nginx no sustituye autorización de recursos.

## Cabeceras y confianza

El borde sobrescribe X-Real-IP y X-Forwarded-For con remote_addr; no agrega una identificación aportada por el cliente. X-Forwarded-Proto toma scheme y X-Forwarded-Host toma el Host del vhost permitido. Se elimina Forwarded y X-Service-Key. La API pública elimina también Authorization/Cookie. El dominio administrativo conserva Authorization Bearer; los tokens continúan validados por Spring.

El balanceador conserva esas cabeceras canónicas, evitando añadir un salto incorrecto o convertir el esquema a un valor del cliente. Solo es confiable detrás del borde en la red interna; otros contenedores de esa red siguen siendo servicios de confianza. No se usa X-Forwarded-For para conceder roles. Un test en red aislada reutiliza estos mismos archivos y un eco sintético para comprobar los valores recibidos, sin crear endpoints de diagnóstico en la aplicación.

## Archivos y errores

FILE_MAX_REQUEST_SIZE=101MB se normaliza a 101M para Nginx. Permite el límite de video 100MiB más el sobre multipart. La validación de formato/contenido/tamaño continúa en ambos servicios Java. El proxy administrativo no almacena la carga completa antes de enviarla: proxy_request_buffering off. Range e If-Range se preservan; proxy_buffering/cache deshabilitados mantienen streaming y privacidad. Timeouts: conexión 2s, lectura/envío 65s; lectura se mide entre operaciones, no como duración total del video.

El proxy principal **no reintenta peticiones**, incluyendo POST/PUT/PATCH/DELETE y cargas. Los errores 502/503/504 se convierten en 503 con mensaje genérico, sin direcciones internas. Los reintentos del balanceador solo aplican a GET/HEAD estáticos.

Se omite la versión del servidor con server_tokens off. Se agregan nosniff, Referrer-Policy strict-origin-when-cross-origin y X-Frame-Options SAMEORIGIN. No se agregó una CSP sin verificar ni HSTS en HTTP. Google Maps siguió funcionando en las pruebas.

## Salud y logs

`nginx -t` verifica la configuración montada. El healthcheck consulta127.0.0.1:8089/healthz **dentro** del contenedor; ese listener no se publica. Comprueba proceso/configuración, no todos los servicios aguas abajo.

Access logs JSON contienen método, URI sin query, código, tiempo y upstream seleccionado/estado/tiempo. No contienen cuerpos, Authorization, cookies, credencial interna, Referer o parámetros query. El error log usa nivel crit para evitar que los mensajes de error por petición incluyan la línea original con argumentos; los fallos de upstream se observan en el access log estructurado. Esto reduce detalle de errores por petición deliberadamente. Ambos Nginx frontend usan también logs sin query. No habilitar debug en entornos con credenciales.

```powershell
docker compose exec reverse-proxy nginx -t
docker compose logs --tail 30 reverse-proxy
```

[Arquitectura](arquitectura-despliegue.md), [balanceador](nginx-load-balancer.md), [pruebas](pruebas-balanceo.md).
