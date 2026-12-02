# Archivos de la consolidación Docker

Comparación SHA256 contra el inventario anterior a esta etapa (tmp/devops-baseline.json). El repositorio original presenta archivos sin seguimiento, por lo que git diff por sí solo no separa las etapas. Se crearon **14 archivos** y se modificaron **16**. No se eliminaron archivos anteriores.

## Creados

- [docker-compose.yml](../../docker-compose.yml)
- [docs/infrastructure/archivos-modificados.md](../../docs/infrastructure/archivos-modificados.md)
- [docs/infrastructure/docker-compose.md](../../docs/infrastructure/docker-compose.md)
- [docs/infrastructure/dockerfiles.md](../../docs/infrastructure/dockerfiles.md)
- [docs/infrastructure/google-maps.md](../../docs/infrastructure/google-maps.md)
- [docs/infrastructure/redes-docker.md](../../docs/infrastructure/redes-docker.md)
- [docs/infrastructure/variables-entorno.md](../../docs/infrastructure/variables-entorno.md)
- [docs/infrastructure/verificacion-docker.md](../../docs/infrastructure/verificacion-docker.md)
- [docs/infrastructure/volumenes.md](../../docs/infrastructure/volumenes.md)
- [frontend-admin/docker/15-validate-admin-env.envsh](../../frontend-admin/docker/15-validate-admin-env.envsh)
- [frontend-public/e2e/infraestructura-real.mjs](../../frontend-public/e2e/infraestructura-real.mjs)
- [infrastructure/compose.diagnostics.yaml](../../infrastructure/compose.diagnostics.yaml)
- [infrastructure/scripts/verificar-infraestructura.py](../../infrastructure/scripts/verificar-infraestructura.py)
- [infrastructure/scripts/verificar-seguridad-docker.py](../../infrastructure/scripts/verificar-seguridad-docker.py)

## Modificados

- [.env.example](../../.env.example)
- [.gitattributes](../../.gitattributes)
- [.gitignore](../../.gitignore)
- [README.md](../../README.md)
- [backend-admin/Dockerfile](../../backend-admin/Dockerfile)
- [backend-admin/pom.xml](../../backend-admin/pom.xml)
- [backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java](../../backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java)
- [backend-admin/src/main/resources/application.properties](../../backend-admin/src/main/resources/application.properties)
- [backend-admin/src/test/java/com/agua/admin/SeguridadHttpIT.java](../../backend-admin/src/test/java/com/agua/admin/SeguridadHttpIT.java)
- [file-service/Dockerfile](../../file-service/Dockerfile)
- [frontend-admin/Dockerfile](../../frontend-admin/Dockerfile)
- [frontend-admin/nginx.conf](../../frontend-admin/nginx.conf)
- [frontend-public/Dockerfile](../../frontend-public/Dockerfile)
- [infrastructure/compose.public.yaml](../../infrastructure/compose.public.yaml)
- [infrastructure/compose.yaml](../../infrastructure/compose.yaml)
- [infrastructure/scripts/verificar-portal-publico-docker.py](../../infrastructure/scripts/verificar-portal-publico-docker.py)

## Alcance

Configuración Compose raíz con seis servicios; redes/volúmenes; Dockerfiles; Nginx administrativo con API; ejecución Nginx sin root; salud del backend y su prueba; utilidades de verificación y documentación. La clave Maps y credenciales solo permanecen en .env local ignorado. Se verificó ausencia de sus valores en todos los archivos de esta lista. .gitignore ya protegía .env y se amplió para cachés Python; .dockerignore conserva su protección existente sin cambios.

No se modificaron migraciones, modelos/casos de uso/controladores, fuentes frontend-admin/src, fuentes funcionales frontend-public/src ni fuentes file-service. Se conservan Google Maps, autenticación y permisos anteriores. Los resultados y capturas locales están en tmp ignorado. No se configuró proxy principal, balanceador, dominios, TLS, workflows ni runner.
