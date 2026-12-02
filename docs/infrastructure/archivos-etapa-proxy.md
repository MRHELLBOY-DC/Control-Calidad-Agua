# Archivos de la etapa de proxy y balanceador

Comparación contra el inventario SHA256 anterior a esta etapa: **19 archivos creados y 15 modificados**. No se eliminaron archivos anteriores. El repositorio previo contiene archivos sin seguimiento, por lo que esta comparación separa las etapas mejor que git diff.

## Creados

- [docs/infrastructure/archivos-etapa-proxy.md](../../docs/infrastructure/archivos-etapa-proxy.md)
- [docs/infrastructure/arquitectura-despliegue.md](../../docs/infrastructure/arquitectura-despliegue.md)
- [docs/infrastructure/dominios-locales.md](../../docs/infrastructure/dominios-locales.md)
- [docs/infrastructure/nginx-load-balancer.md](../../docs/infrastructure/nginx-load-balancer.md)
- [docs/infrastructure/nginx-reverse-proxy.md](../../docs/infrastructure/nginx-reverse-proxy.md)
- [docs/infrastructure/pruebas-balanceo.md](../../docs/infrastructure/pruebas-balanceo.md)
- [docs/infrastructure/tolerancia-fallos.md](../../docs/infrastructure/tolerancia-fallos.md)
- [frontend-public/e2e/proxy-maps.mjs](../../frontend-public/e2e/proxy-maps.mjs)
- [frontend-public/e2e/proxy-transport.mjs](../../frontend-public/e2e/proxy-transport.mjs)
- [infrastructure/nginx/load-balancer/nginx.conf](../../infrastructure/nginx/load-balancer/nginx.conf)
- [infrastructure/nginx/reverse-proxy/conf.d/admin.conf](../../infrastructure/nginx/reverse-proxy/conf.d/admin.conf)
- [infrastructure/nginx/reverse-proxy/conf.d/default.conf](../../infrastructure/nginx/reverse-proxy/conf.d/default.conf)
- [infrastructure/nginx/reverse-proxy/conf.d/public.conf](../../infrastructure/nginx/reverse-proxy/conf.d/public.conf)
- [infrastructure/nginx/reverse-proxy/nginx.conf](../../infrastructure/nginx/reverse-proxy/nginx.conf)
- [infrastructure/nginx/reverse-proxy/proxy-headers.inc](../../infrastructure/nginx/reverse-proxy/proxy-headers.inc)
- [infrastructure/nginx/reverse-proxy/start.sh](../../infrastructure/nginx/reverse-proxy/start.sh)
- [infrastructure/scripts/probar-balanceo.ps1](../../infrastructure/scripts/probar-balanceo.ps1)
- [infrastructure/scripts/verificar-cabeceras.py](../../infrastructure/scripts/verificar-cabeceras.py)
- [infrastructure/scripts/verificar-proxy.py](../../infrastructure/scripts/verificar-proxy.py)

## Modificados

- [.env.example](../../.env.example)
- [README.md](../../README.md)
- [docs/infrastructure/docker-compose.md](../../docs/infrastructure/docker-compose.md)
- [docs/infrastructure/dockerfiles.md](../../docs/infrastructure/dockerfiles.md)
- [docs/infrastructure/google-maps.md](../../docs/infrastructure/google-maps.md)
- [docs/infrastructure/redes-docker.md](../../docs/infrastructure/redes-docker.md)
- [docs/infrastructure/variables-entorno.md](../../docs/infrastructure/variables-entorno.md)
- [docs/infrastructure/verificacion-docker.md](../../docs/infrastructure/verificacion-docker.md)
- [docs/infrastructure/volumenes.md](../../docs/infrastructure/volumenes.md)
- [frontend-admin/nginx.conf](../../frontend-admin/nginx.conf)
- [frontend-public/e2e/portal-real.mjs](../../frontend-public/e2e/portal-real.mjs)
- [frontend-public/nginx.conf](../../frontend-public/nginx.conf)
- [infrastructure/compose.diagnostics.yaml](../../infrastructure/compose.diagnostics.yaml)
- [infrastructure/compose.yaml](../../infrastructure/compose.yaml)
- [infrastructure/scripts/verificar-infraestructura.py](../../infrastructure/scripts/verificar-infraestructura.py)

## Alcance

Se añadieron dos servicios Nginx distintos, configuraciones read-only, enrutamiento por dominio, balanceo/DNS, logs seguros y herramientas de prueba. Se trasladaron puertos directos al overlay opcional de diagnóstico. El Compose raíz conserva su include canónico; las modificaciones de servicios están en infrastructure/compose.yaml.

Las fuentes funcionales de backend-admin, file-service y ambos frontends y todas las migraciones permanecen idénticas. Los cambios de frontend son exclusivamente configuración Nginx y soporte de pruebas reales por dominios. No hay cambios de biblioteca Google Maps, entidades, endpoints o contratos.

El .env local conserva secretos y volúmenes originales y cambia únicamente el enlace administrativo público y el puerto del proxy. Sigue ignorado por Git/.dockerignore. Se comprobó ausencia de sus credenciales y clave Maps en todos los archivos de esta lista. No se añaden TLS, CA, hosts, CI/CD ni runner.

[Resultados y comandos](pruebas-balanceo.md), [arquitectura implementada](arquitectura-despliegue.md).
