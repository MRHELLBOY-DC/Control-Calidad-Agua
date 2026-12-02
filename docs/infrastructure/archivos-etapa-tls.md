# Archivos de la etapa TLS

Inventario SHA256 frente al estado anterior: **22 creados y 24 modificados**. No se eliminaron fuentes anteriores. El repositorio presenta archivos sin seguimiento; esta comparación distingue la etapa sin depender de git diff.

## Creados

- [backend-admin/src/test/java/com/agua/admin/ForwardedHeadersIT.java](../../backend-admin/src/test/java/com/agua/admin/ForwardedHeadersIT.java)
- [docs/infrastructure/archivos-etapa-tls.md](../../docs/infrastructure/archivos-etapa-tls.md)
- [docs/infrastructure/autoridad-certificadora.md](../../docs/infrastructure/autoridad-certificadora.md)
- [docs/infrastructure/configuracion-windows.md](../../docs/infrastructure/configuracion-windows.md)
- [docs/infrastructure/openssl.md](../../docs/infrastructure/openssl.md)
- [docs/infrastructure/renovacion-certificados.md](../../docs/infrastructure/renovacion-certificados.md)
- [docs/infrastructure/ssl-tls.md](../../docs/infrastructure/ssl-tls.md)
- [docs/infrastructure/verificacion-https.md](../../docs/infrastructure/verificacion-https.md)
- [frontend-public/e2e/verificar-https-browser.mjs](../../frontend-public/e2e/verificar-https-browser.mjs)
- [infrastructure/certs/config/ca.cnf](../../infrastructure/certs/config/ca.cnf)
- [infrastructure/certs/config/server.cnf](../../infrastructure/certs/config/server.cnf)
- [infrastructure/openssl/Dockerfile](../../infrastructure/openssl/Dockerfile)
- [infrastructure/openssl/generar.sh](../../infrastructure/openssl/generar.sh)
- [infrastructure/scripts/configurar-hosts.ps1](../../infrastructure/scripts/configurar-hosts.ps1)
- [infrastructure/scripts/generar-certificados.ps1](../../infrastructure/scripts/generar-certificados.ps1)
- [infrastructure/scripts/hosts-common.ps1](../../infrastructure/scripts/hosts-common.ps1)
- [infrastructure/scripts/https_client.py](../../infrastructure/scripts/https_client.py)
- [infrastructure/scripts/instalar-ca.ps1](../../infrastructure/scripts/instalar-ca.ps1)
- [infrastructure/scripts/test-hosts.ps1](../../infrastructure/scripts/test-hosts.ps1)
- [infrastructure/scripts/verificar-flujo-https.py](../../infrastructure/scripts/verificar-flujo-https.py)
- [infrastructure/scripts/verificar-https.ps1](../../infrastructure/scripts/verificar-https.ps1)
- [infrastructure/scripts/verificar-tls.py](../../infrastructure/scripts/verificar-tls.py)

## Modificados

- [.dockerignore](../../.dockerignore)
- [.env.example](../../.env.example)
- [.gitignore](../../.gitignore)
- [README.md](../../README.md)
- [backend-admin/src/main/resources/application.properties](../../backend-admin/src/main/resources/application.properties)
- [docs/infrastructure/arquitectura-despliegue.md](../../docs/infrastructure/arquitectura-despliegue.md)
- [docs/infrastructure/dominios-locales.md](../../docs/infrastructure/dominios-locales.md)
- [docs/infrastructure/google-maps.md](../../docs/infrastructure/google-maps.md)
- [docs/infrastructure/nginx-reverse-proxy.md](../../docs/infrastructure/nginx-reverse-proxy.md)
- [docs/infrastructure/pruebas-balanceo.md](../../docs/infrastructure/pruebas-balanceo.md)
- [docs/infrastructure/tolerancia-fallos.md](../../docs/infrastructure/tolerancia-fallos.md)
- [frontend-public/e2e/proxy-maps.mjs](../../frontend-public/e2e/proxy-maps.mjs)
- [frontend-public/e2e/proxy-transport.mjs](../../frontend-public/e2e/proxy-transport.mjs)
- [infrastructure/compose.yaml](../../infrastructure/compose.yaml)
- [infrastructure/nginx/reverse-proxy/conf.d/admin.conf](../../infrastructure/nginx/reverse-proxy/conf.d/admin.conf)
- [infrastructure/nginx/reverse-proxy/conf.d/default.conf](../../infrastructure/nginx/reverse-proxy/conf.d/default.conf)
- [infrastructure/nginx/reverse-proxy/conf.d/public.conf](../../infrastructure/nginx/reverse-proxy/conf.d/public.conf)
- [infrastructure/nginx/reverse-proxy/nginx.conf](../../infrastructure/nginx/reverse-proxy/nginx.conf)
- [infrastructure/nginx/reverse-proxy/proxy-headers.inc](../../infrastructure/nginx/reverse-proxy/proxy-headers.inc)
- [infrastructure/nginx/reverse-proxy/start.sh](../../infrastructure/nginx/reverse-proxy/start.sh)
- [infrastructure/scripts/probar-balanceo.ps1](../../infrastructure/scripts/probar-balanceo.ps1)
- [infrastructure/scripts/verificar-cabeceras.py](../../infrastructure/scripts/verificar-cabeceras.py)
- [infrastructure/scripts/verificar-infraestructura.py](../../infrastructure/scripts/verificar-infraestructura.py)
- [infrastructure/scripts/verificar-proxy.py](../../infrastructure/scripts/verificar-proxy.py)

## Material local excluido de Git

ca/ca.key, ca.crt, ca.srl, .ca-password.dpapi; server/aquacontrol.key, csr y crt; backups y posibles copias hosts. Solo certs/config/*.cnf queda elegible para versionar. .env real y resultados tmp siguen ignorados. .dockerignore excluye todo el material de certificados de los contextos de aplicación.

La CA se generó y permaneció cifrada con ACL/DPAPI; su instalación en Windows no se ejecutó. Nginx solo monta los dos archivos de servidor. Los certificados y claves generados no están en el índice Git. Se verificó ausencia de secretos .env y valores Maps en los archivos de esta lista.

No se alteraron modelos, casos de uso, controladores, migraciones o fuentes funcionales React. Se añadieron configuración de cabeceras nativas Tomcat y un IT; se conservaron redes, volúmenes, balanceador independiente y biblioteca Maps.

[Resultados](verificacion-https.md), [Windows pendiente](configuracion-windows.md), [renovación](renovacion-certificados.md).
