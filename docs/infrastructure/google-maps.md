# Google Maps y los orígenes HTTPS

> Actualización posterior autorizada por el usuario: se agregó el bloque AquaControl a hosts con copia de seguridad y se instaló únicamente ca.crt en CurrentUser Root, verificando la huella. Ambos dominios resuelven normalmente a127.0.0.1 y responden HTTPS200 sin --resolve/--cacert. Edge aceptó ambos certificados sin excepciones TLS. Maps HTTPS, login y selección de coordenadas pasaron; no se observaron solicitudes HTTP ni avisos de contenido mixto en ese recorrido. No se modificó Google Cloud ni LocalMachine Root. Los pendientes de confianza/resolución que se describen más abajo corresponden al estado anterior a esta autorización.

Se conserva @vis.gl/react-google-maps y la clave de navegador local. Ambos Dockerfiles reciben la clave como BuildKit secret. Es pública en el JavaScript por diseño de Maps; nunca se usan JWT, contraseñas o credenciales de file-service en VITE. No se modificó Google Cloud Console.

Revisar restricciones de sitios web en la clave correspondiente e incorporar exactamente los orígenes usados:

```text
https://aquacontrol.test/*
https://admin.aquacontrol.test/*
```

Con puerto alternativo añadir también el puerto. Mantener Maps JavaScript API como API autorizada y cuotas apropiadas; no quitar restricciones para evitar un error. [Guía oficial de seguridad](https://developers.google.com/maps/api-security-best-practices).

La implementación y CSP se comprobaron en ambos dominios HTTP antes de activar TLS. La navegación HTTPS estricta está pendiente de instalar manualmente la CA en Windows. Por tanto **no se declara Google Maps probado en HTTPS todavía**, ni se afirma que la clave acepte esos orígenes nuevos. Después de confiar la CA ejecutar proxy-maps.mjs; si aparece RefererNotAllowedMapError, autorizar los dos patrones HTTPS anteriores en Google Cloud, no usar flags inseguros del navegador.

API/archivos se solicitan con rutas relativas, Maps utiliza HTTPS y PUBLIC_ADMIN_URL ya se compila como https://admin.aquacontrol.test. La CSP permite los recursos Google necesarios y blobs de imágenes/videos/workers; no se desactiva TLS ni se usa una política de nonce ficticia. Las APIs y los medios sí se probaron mediante HTTPS con CA explícita; eso no sustituye la comprobación visual de mapas/contenido mixto.

Rotar el valor de VITE_GOOGLE_MAPS_API_KEY requiere `docker compose build --no-cache frontend-admin frontend-public-1`, seguido de recrear ambos públicos y admin. BuildKit no invalida caché al cambiar un secret. Mantener la misma clave y agregar un origen autorizado normalmente no requiere recompilar. Cambiar PUBLIC_ADMIN_URL sí necesita rebuild público.

```powershell
# Solo después de configurar confianza Windows manualmente:
node frontend-public/e2e/proxy-maps.mjs
```

[Configuración Windows](configuracion-windows.md), [CSP de Maps](https://developers.google.com/maps/documentation/javascript/content-security-policy).
