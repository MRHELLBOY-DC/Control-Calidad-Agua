# Balanceador independiente

`load-balancer` usa nginx:1.30.8-alpine, sin puerto host, en frontend-network. Configuración: infrastructure/nginx/load-balancer/nginx.conf montada read-only. El proxy principal envía exclusivamente el frontend público; la API pública va directamente al backend. El balanceador nunca necesita MySQL ni file-service.

```nginx
upstream public_frontends {
    zone public_frontends 64k;
    server frontend-public-1:80 resolve max_fails=2 fail_timeout=10s;
    server frontend-public-2:80 resolve max_fails=2 fail_timeout=10s;
    keepalive 16;
}
```

Ambas instancias conservan una sola imagen compilada y no guardan estado de usuario. El upstream no usa IP fija ni afinidad de sesión. Resolver Docker127.0.0.11, valid=2s, resolver_timeout=2s y resolve renuevan las direcciones de contenedores. Se seleccionó una versión OSS que soporta resolve con zone; no depende de Nginx Plus. [Documentación primaria de upstream/resolve](https://nginx.org/en/docs/http/ngx_http_upstream_module.html).

## Algoritmos para la exposición

|Algoritmo|Cómo decide|Aplicación|
|---|---|---|
|Round Robin|Reparte sucesivamente según pesos, iguales por defecto|Elegido para dos SPA idénticas y sin estado|
|Least Connections|Selecciona el menor número de conexiones activas|Útil cuando las duraciones/cargas difieren mucho|
|IP Hash|Relaciona la IP cliente con una réplica|Afinidad; innecesaria aquí y puede concentrar tráfico con NAT|

Round Robin mantiene una configuración sencilla y aprovecha ambas réplicas. No requiere cookies ni sesiones persistentes. No se garantiza una alternancia visible al refrescar un navegador: hay caché, recursos adicionales y solicitudes simultáneas. Las pruebas usan solicitudes independientes y cuentan X-AquaControl-Instance. Si se eligiera IP Hash detrás de un proxy, habría que resolver correctamente la IP real desde un origen de confianza; usar ciegamente una cabecera del cliente sería inseguro.

## Reintentos y fallos

Solo GET/HEAD llegan al upstream estático; escrituras405 y rutas /api403. proxy_next_upstream considera error, timeout, invalid_header y502/503/504, con tries2 y presupuesto3s. Conexión1s y lectura10s. max_fails2/fail_timeout10s aplica comprobación **pasiva**: se observa el tráfico, no se hace un healthcheck activo del upstream. Los healthchecks Docker no actualizan directamente esta tabla.

La cabecera X-AquaControl-Instance de cada SPA se propaga sin cambios. PUBLIC_DIAGNOSTICS=false la desactiva en las dos instancias y requiere recrearlas, sin recompilar JS. No usar esa cabecera para autorización. X-Forwarded-* recibido del borde se conserva; Authorization/Cookie/X-Service-Key se eliminan de este camino público.

```mermaid
flowchart LR
  RP[Reverse proxy] --> LB[Load balancer Round Robin]
  LB --> P1[frontend-public-1]
  LB --> P2[frontend-public-2]
  I[Una imagen pública] -.-> P1
  I -.-> P2
```

El healthcheck interno127.0.0.1:8089/healthz mide el balanceador, no la disponibilidad de ambas SPA. [Resultados de fallos y recreación](tolerancia-fallos.md).
