# HTTPS y terminación TLS de AquaControl

Solo reverse-proxy termina TLS. Los ocho servicios, redes y volúmenes originales se conservan. El proxy publica127.0.0.1:80 y127.0.0.1:443; MySQL, archivos, backend y balanceador permanecen sin puertos host normales. 443 estaba disponible y80 pertenecía al propio AquaControl.

```mermaid
flowchart LR
  W[Navegador Windows] -->|HTTPS TLS1.2 o1.3| R[reverse-proxy:443]
  H[Solicitud HTTP80] -->|308 misma ruta y query| R
  R -->|HTTP interno| A[frontend-admin]
  R -->|HTTP interno| L[load-balancer]
  L --> P1[frontend-public-1]
  L --> P2[frontend-public-2]
  R -->|HTTP API| B[backend-admin]
  B --> D[(MySQL y volumen original)]
  B --> F[file-service y volumen original]
```

## Configuración

Los vhosts HTTPS siguen separados por aquacontrol.test/admin.aquacontrol.test. Comparten el certificado raíz+wildcard, no un certificado por réplica. Únicamente se montan el archivo aquacontrol.crt y aquacontrol.key del servidor, read-only, con create_host_path:false. La clave CA y su contraseña nunca se montan en Nginx ni se incorporan a imágenes.

TLSv1.2/TLSv1.3 están permitidos;1.0/1.1 se rechazaron mediante OpenSSL. Se usan suites ECDHE-RSA con AES-GCM/ChaCha20 para 1.2 y las suites modernas de OpenSSL para1.3. Tickets deshabilitados; caché de sesiones en memoria. Nginx sigue como usuario nginx, sin capacidades, filesystem de solo lectura y tmpfs de trabajo. [Directivas oficiales Nginx](https://nginx.org/en/docs/http/ngx_http_ssl_module.html).

HTTP 308 se genera para los dos nombres literales permitidos, preservando$request_uri. No se construye la redirección desde un Host arbitrario. REVERSE_PROXY_HTTPS_PORT permite puerto alternativo y añade su sufijo. Dominios desconocidos HTTP 421; SNI HTTPS desconocido rechaza el handshake. No se habilita HSTS, preload ni TLS interno/mTLS. El borde elimina también el HSTS anual que Spring genera por defecto al reconocer un request seguro.

## Cabeceras

El borde sobrescribe Host, X-Real-IP, X-Forwarded-For, X-Forwarded-Proto/Host/Port. En HTTPS el esquema es https y el puerto externo443. El balanceador conserva esa cadena para archivos estáticos. API administrativa mantiene JWT; la pública elimina credenciales del cliente. No se reintentan escrituras/cargas.

Spring Boot 4.2 usa `server.request.header.forwarded.strategy=WEB_SERVER`, equivalente nativo de Tomcat. Se confía únicamente en los CIDR privados configurados y loopback de diagnóstico; no se usa una lista vacía que confíe en cualquiera. El backend no tiene puerto host normal. Se agregó un IT con socket real: proxy confiable produce esquema HTTPS/isSecure=true, host y puerto correctos; un origen no confiable no altera esos atributos. No se añadieron endpoints de producción ni cambió la autorización.

## CSP y contenido mixto

Se mantienen nosniff, Referrer-Policy y SAMEORIGIN. La CSP permite scripts propios y Maps desde maps.googleapis.com/maps.gstatic.com, imágenes/conexiones Google HTTPS, blobs multimedia/workers y estilos inline requeridos por Maps/React. Bloquea object, limita base/form y frame-ancestors. No permite scripts inline genéricos; permite unsafe-eval para compatibilidad Maps. Una política con nonce estricto sería una mejora posterior que requiere cambios de entrega HTML, no se presenta esta lista como protección XSS absoluta. [Guía CSP Maps](https://developers.google.com/maps/documentation/javascript/content-security-policy).

La política se probó con Maps en ambos orígenes HTTP antes de activar TLS. API/medios usan rutas relativas y el enlace administrativo compilado ahora es HTTPS. Las respuestas probadas no generaron Location HTTP. La navegación HTTPS, contenido mixto real y Maps en HTTPS quedan pendientes de confiar la CA en Windows; no se omitió la validación del navegador.

## Conceptos para la defensa

|Concepto|Explicación|
|---|---|
|HTTP / HTTPS|HTTPS protege el canal HTTP con TLS y valida identidad/cadena del servidor|
|SSL / TLS|SSL es el antecesor obsoleto; aquí se usa TLS 1.2/1.3 aunque se diga certificado SSL|
|OpenSSL|Herramientas y biblioteca criptográfica, ejecutadas aquí en Docker temporal|
|Clave privada|Secreto que permite firmar o demostrar identidad; nunca compartir/versionar|
|CSR|Solicitud firmada por la clave del servidor, que una CA convierte en certificado|
|SAN|Nombres DNS autorizados en el certificado; no basta depender solo del CN|
|Wildcard|*.aquacontrol.test cubre un nivel, no aquacontrol.test ni un nieto|
|Terminación TLS|Nginx descifra la conexión externa y reenvía HTTP en redes Docker privadas|
|CA local / pública|La local requiere instalar confianza en cada equipo; una pública ya tiene raíces distribuidas y no emite para.test|

[OpenSSL](openssl.md), [CA](autoridad-certificadora.md), [Windows](configuracion-windows.md), [resultados](verificacion-https.md).
