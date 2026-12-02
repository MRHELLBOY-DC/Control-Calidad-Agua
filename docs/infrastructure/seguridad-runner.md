# Seguridad del runner académico

Acceder al socket Docker permite controlar el motor, montar directorios y obtener privilegios equivalentes a administración del host Linux de Docker Desktop. Ejecutar como usuario sin root limita errores, pero **no elimina ese poder del socket**. El contenedor no usa privileged ni socket TCP. Mantener el repositorio privado, colaboradores limitados y main protegida.

PRs y forks ejecutan CI exclusivamente hospedado. CD verifica repositorio exacto, evento, rama, SHA probado y origen. Sin pull_request_target ni ejecución de código externo sobre el runner. El gate hospedado precede al checkout self-hosted y deploy revalida el recibo. Permisos mínimos y actions oficiales fijadas por SHA. No publicar artefactos de despliegue con Compose resuelto, `.credentials`, `.env`, claves o certificados privados.

RUNNER_TOKEN es temporal de registro, no PAT ni JWT. Guardarlo solo localmente y retirarlo tras registro. GH_TOKEN del job es efímero y de lectura. Credenciales MySQL/JWT/file-service se conservan localmente en privados600. Los ejemplos no contienen valores reales. La clave Maps es pública en JS y requiere restricciones HTTPS/origen/API/cuotas; BuildKit evita ARG/historial, pero no oculta lo que el navegador necesita.

Nunca montar CA.key en Nginx/runner. Preparación solo copia CA pública y par del servidor. El runner puede administrar Nginx por Docker, así que también debe tratarse como componente de confianza con acceso alto a TLS. Respaldar privados en almacenamiento protegido; Docker Desktop no cifra por sí solo todos los datos de volúmenes.

Detener cuando no se utiliza:

```powershell
docker compose -f infrastructure/runner/docker-compose.runner.yml stop github-runner
```

Renovar periódicamente runner/acciones/paquetes e inspeccionar sus versiones antes del cambio. La imagen fija runner y CLI, pero dependencias del sistema obtienen parches de Ubuntu; reproducibilidad no significa congelar indefinidamente vulnerabilidades. Revisar logs sin imprimir variables completas ni encabezados Authorization.
