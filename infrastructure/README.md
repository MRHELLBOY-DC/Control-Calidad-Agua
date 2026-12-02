# Infraestructura de persistencia local

`compose.yaml` inicia MySQL 8.4 y backend-admin. La imagen Java se construye mediante `backend-admin/Dockerfile` multistage, reutiliza el Maven Wrapper y ejecuta con un usuario sin privilegios. El build de Docker omite ejecutar tests; ejecutar Maven `verify` para validarlos antes de construir.

Desde la raíz:

```powershell
Copy-Item .env.example .env
# Completar MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD y JWT_SECRET; ajustar puertos si están ocupados.
docker compose --env-file .env -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -f infrastructure/compose.yaml up -d --build
docker compose --env-file .env -f infrastructure/compose.yaml logs --tail 100 backend-admin
docker compose --env-file .env -f infrastructure/compose.yaml down
```

`down` conserva `mysql_data`. Reconstruir la imagen no elimina tablas. No cambiar el proyecto Compose ni eliminar su volumen para conservar los datos. Las credenciales de inicialización no se vuelven a aplicar al cambiar `.env` sobre un volumen existente.

La red `agua-interna` es interna de Docker; `acceso-local` permite publicar puertos ligados a `127.0.0.1` y realizar las pruebas desde el host. MySQL tiene healthcheck autenticado y el backend depende de su estado saludable. El backend recibe `DB_*` desde `MYSQL_*`. No se conecta como root.

La instancia local no usa replicación y desactiva el binlog para permitir que el usuario de la base cree los triggers de Flyway sin SUPER. La política de migraciones de un servidor externo debe revisarse según su configuración.

`nginx/gateway.conf.example` sigue siendo una plantilla inactiva de la etapa anterior. No se añade gateway, TLS, frontend ni file-service a este Compose.

Ver [README principal](../README.md) y [decisiones de persistencia](../docs/arquitectura/base-de-datos.md).

La seguridad requiere JWT_SECRET Base64 de al menos 32 bytes aleatorios, sin valor por defecto. El primer administrador se puede crear con las variables BOOTSTRAP_ADMIN_* únicamente sobre una tabla usuarios vacía. Ver [autenticación](../docs/seguridad/autenticacion.md).

## file-service

Compose añade file-service a agua-interna, con healthcheck y volumen water-files en /app/uploads. No publica puertos al host. Backend depende de su healthcheck y lo consume por nombre de servicio con FILE_SERVICE_KEY y timeouts. MySQL/mysql_data se conservan.

Completar FILE_SERVICE_KEY (mínimo 32 caracteres, diferente de JWT_SECRET) antes de ejecutar config/up. Reconstrucción independiente: `docker compose --env-file .env -f infrastructure/compose.yaml up -d --no-deps --build --force-recreate file-service`, desde la raíz. No ejecutar down -v. [Configuración y consistencia](../docs/arquitectura/microservicio-archivos.md).
