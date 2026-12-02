# Verificación HTTPS ejecutada

> Actualización posterior autorizada por el usuario: se agregó el bloque AquaControl a hosts con copia de seguridad y se instaló únicamente ca.crt en CurrentUser Root, verificando la huella. Ambos dominios resuelven normalmente a127.0.0.1 y responden HTTPS200 sin --resolve/--cacert. Edge aceptó ambos certificados sin excepciones TLS. Maps HTTPS, login y selección de coordenadas pasaron; no se observaron solicitudes HTTP ni avisos de contenido mixto en ese recorrido. No se modificó Google Cloud ni LocalMachine Root. Los pendientes de confianza/resolución que se describen más abajo corresponden al estado anterior a esta autorización.

Ejecutada el 30 de noviembre de 2026 en Windows/Docker Desktop. Proyecto confirmado: agua-stage2-verificacion. Se conservaron las tres redes y exactamente agua-stage2-verificacion_mysql_data / agua-stage2-verificacion_water-files. No se editaron otros proyectos, hosts o almacenes de confianza.

## Estado final

|Servicio|Estado/salud|Puerto host normal|
|---|---|---|
|reverse-proxy|running/healthy|127.0.0.1:80 y127.0.0.1:443|
|load-balancer|running/healthy|Ninguno|
|frontend-admin|running/healthy|Ninguno|
|frontend-public-1|running/healthy|Ninguno|
|frontend-public-2|running/healthy|Ninguno|
|backend-admin|running/healthy|Ninguno|
|file-service|running/healthy|Ninguno|
|mysql|running/healthy|Ninguno|

Los dos nuevos puertos pertenecen al mismo proxy; no existe un noveno servicio OpenSSL permanente. El healthcheck del proxy conserva HTTP interno loopback8089 sin redirección; nginx -t comprueba configuración/pareja de claves. El vencimiento se controla por herramientas de certificados, no se afirma que el healthcheck HTTP detecte por sí solo un certificado vencido.

## Certificado servido después de renovar

|Dato|Valor|
|---|---|
|Sujeto|CN=aquacontrol.test; O=AquaControl - Proyecto universitario|
|Emisor|CN=AquaControl Local CA|
|Emisión UTC|Nov 30 17:08:27 2026 GMT|
|Vencimiento UTC|Nov 30 17:08:27 2027 GMT|
|SAN|DNS:aquacontrol.test y DNS:*.aquacontrol.test|
|Servidor|RSA 2048, firma SHA-256, CA:FALSE, serverAuth|
|CA|RSA 4096 cifrada, SHA-256, CA:TRUE, pathlen0,3650 días|
|CA vence UTC|Nov 27 de 2036 a 16:55:34 GMT|
|Serie final|101656C1522F5F2F3B007FC834277A88C7234789|
|SHA256 del certificado DER servido|dc7665a692e30f282003775cb519533507c69670e6c25654c17d0747a2d75691|
|SHA256 CA pública DER|275a987a16686d31329f19f51f0c28b360865c5d255a8d67be140e7f44491e84|

La huella CA para este equipo, válida para el script manual instalar-ca, es:

```text
275A987A16686D31329F19F51F0C28B360865C5D255A8D67BE140E7F44491E84
```

En otro equipo generar una CA propia y usar su huella; no copiar esta como si fuera universal.

## Resultados realmente ejecutados

|Comprobación|Resultado|
|---|---|
|OpenSSL temporal Docker|Imagen Alpine 3.24.4 + OpenSSL; generación --rm/network none|
|CA/servidor|Firma, sujeto/emisor, fechas, SAN, CSR, propósito y correspondencia de claves correctos|
|Hostname raíz/admin|OpenSSL verify + propósito sslserver correctos; wildcard cubre admin|
|Nombres/uso inválidos|Nieto de admin y propósito sslclient rechazados|
|Otra CA|Cliente HTTPS rechazó cadena no confiable|
|TLS 1.2 y1.3|Handshakes reales correctos con CA verificada|
|TLS 1.0 y1.1|OpenSSL cliente recibió rechazo de versión de protocolo|
|HTTP a HTTPS|308 con ruta y query preservadas para ambos dominios|
|Dominios desconocidos|HTTP 421 y rechazo de SNI desconocido HTTPS|
|curl.exe Windows|HTTPS 200 en ambos dominios usando --resolve, --cacert y revocación best-effort local|
|Python/Playwright API|HTTPS 200 con CA explícita, SNI/nombre y validación activos; sin ignorar errores|
|API pública/privada|GET público 200, escrituras 405, rutas privadas 403 desde público y 401 sin JWT admin|
|Flujo real HTTPS|Login admin/técnico, localidades, cuerpo, salida, muestreo, evidencia, aprobación, publicación/retiro correctos|
|Multimedia|Imagen/descarga correctas, video 206 y 16 bytes exactos, privados 404|
|Cálculos|12.5 NTU clasificado TURBIA y caudal 6m³/s calculados por backend|
|Privacidad de muestras|Una medición posterior aprobada sin publicar no desplazó al último publicado|
|Round Robin HTTPS|20 solicitudes 200: 10 de cada instancia, misma imagen y mismo certificado en el borde|
|Caída individual|12/12 respuestas 200 de la réplica restante en cada prueba|
|Recreación con IP distinta|Ambas regresaron al upstream sin recargar balanceador; no hubo errores al cliente en esas muestras|
|Balanceador detenido|Portal 503 genérico; API pública 200 y panel 200; recuperación correcta|
|Cabeceras|Prueba TLS aislada descartó suplantación y conservó https, Host, JWT administrativo y Range|
|Logs|Marcador query ausente en logs de todos los Nginx; no cuerpos/credenciales|
|Generación repetida|CA y servidor válidos reutilizados, hashes idénticos|
|Renovación forzada|CA intacta, backup creado, nueva pareja válida servida tras nginx -t/reload, ocho IDs de contenedor sin cambios en ese momento|
|Windows scripts|8 casos de planificación hosts aprobados; configurar-hosts e instalar-ca solo -WhatIf|
|CSP/Maps antes de TLS|Tiles y selección de coordenadas correctos en ambos dominios HTTP con la nueva CSP|
|Navegador HTTPS estricto|**PENDIENTE**: ERR_CERT_AUTHORITY_INVALID en ambos dominios hasta confiar CA manualmente|

La tolerancia no prueba cero errores para toda carga o toda avería. El balanceador mantiene chequeos pasivos y DNS resolve; Docker healthchecks no reconfigura automáticamente upstreams. Los scripts temporales se retiraron; los ocho servicios quedan ejecutándose.

## Regresión

Se volvieron a ejecutar los 100 casos frontend (48+52),253 Java (219+34) y los 67 IT originales MySQL. Pasaron todos. Se agregó 1 IT de cabeceras nativas de Tomcat con proxy confiable/no confiable: **421 casos de suite aprobados en total**. Las8 comprobaciones del plan de hosts y los probes TLS son verificaciones adicionales, no se mezclan con ese total. TypeScript, ESLint y compilación Docker correctos.

No se repitió el flujo completo en navegador HTTPS sin confianza local; se ejecutó por API real HTTPS y se registró expresamente esa distinción. No se usó curl-k, ignoreHTTPSErrors, trust-all de Java/Python ni flags inseguros del navegador.

## Particularidad Schannel y revocación local

El comando curl.exe solo con --resolve/--cacert dio error 60: revocation status is unknown. La CA de práctica no publica CRL/OCSP. Se utilizó **--ssl-revoke-best-effort** únicamente en estas solicitudes locales: tolera puntos de distribución ausentes/offline, pero mantiene cadena, nombre, firma y fechas. No es-k ni una modificación global; tampoco demuestra revocación online. No se usó --ssl-no-revoke. [Semántica oficial curl](https://curl.se/docs/manpage.html#--ssl-revoke-best-effort).

```powershell
curl.exe --noproxy '*' --ssl-revoke-best-effort --resolve aquacontrol.test:443:127.0.0.1 --cacert infrastructure/certs/ca/ca.crt https://aquacontrol.test/
curl.exe --noproxy '*' --ssl-revoke-best-effort --resolve admin.aquacontrol.test:443:127.0.0.1 --cacert infrastructure/certs/ca/ca.crt https://admin.aquacontrol.test/
```

verificar-https.ps1 usa ese modo local por defecto; -RevocacionEstricta permite reproducir el comportamiento estricto de Schannel y su limitación sin CRL. Clientes OpenSSL/Python validaron la cadena/nombre con el fichero CA sin esa opción específica Windows.

## Correcciones de compatibilidad realizadas

Boot 4.2 no acepta native en la propiedad nueva: se utilizó WEB_SERVER, respaldado por su metadata y el IT real. La actualización de ACL se limita a DACL para no pedir SeSecurityPrivilege al renovar. Spring empieza a emitir HSTS por defecto cuando reconoce HTTPS; el borde filtra Strict-Transport-Security para no dejar una política anual en este entorno local. Se comprobó API HTTPS 200 sin esa cabecera. Ninguno de estos ajustes cambia modelos o reglas de negocio.

## Datos y pendientes

Demostración creada por el flujo TLS: cuerpo1588, salida632, muestreo677, imagen307, video308, evidencia310, publicación79. Se conservó la auditoría, publicación retirada, archivos generales privados, salida finalizada y técnico inactivo. No se eliminó información anterior ni volúmenes.

Pendientes por autorización/manual: modificar hosts mediante el script elevado; importar solo ca.crt en CurrentUser Root verificando huella; reiniciar navegador y probar candado/Google Maps/contenido mixto en HTTPS. Google Cloud no se modificó. Si rechaza los nuevos orígenes, permitir https://aquacontrol.test/* y https://admin.aquacontrol.test/* en la clave existente, conservando API restrictions/cuotas. No se afirma que esa configuración externa esté verificada.

No se detectaron otros fallos en los probes ejecutados. No se hicieron auditoría formal de seguridad, prueba de carga, revocación online, reinicio de Docker Desktop o restauración de backups.

## Reproducir desde Windows

```powershell
.\infrastructure\scripts\generar-certificados.ps1
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose exec reverse-proxy nginx -t
docker compose exec load-balancer nginx -t
.\infrastructure\scripts\verificar-https.ps1 -SinBuild
.\infrastructure\scripts\probar-balanceo.ps1 -Requests 20
python -X utf8 infrastructure/scripts/verificar-proxy.py --fallos --output tmp/tls-fallos-resultados.json
python -X utf8 infrastructure/scripts/verificar-flujo-https.py
python -X utf8 infrastructure/scripts/verificar-cabeceras.py
python -X utf8 infrastructure/scripts/verificar-tls.py
```

[Windows manual](configuracion-windows.md), [OpenSSL](openssl.md), [renovación](renovacion-certificados.md), [inventario](archivos-etapa-tls.md).

Evidencias locales ignoradas: tmp/tls-generacion.log, tls-reutilizacion.log, tls-renovacion.log, tls-renovacion-resultados.json, tls-certificado-resultados.json, tls-verificacion-ps.log, tls-balanceo-ps.log, tls-fallos-resultados.json, tls-flujo-resultados.json, tls-cabeceras.log, tls-csp-http-mapas.log, tls-browser-confianza.json, tls-frontend-tests.log, tls-java-tests.log, devops-mysql-it-todos.log y tls-node-api.log. Contienen información pública de certificados y resultados, nunca claves privadas/contraseñas/JWT.


Verificación posterior completa en navegador HTTPS: [resultados de la prueba integral](verificacion-integral-https.md). El pendiente de recorrido visual indicado históricamente queda resuelto.
