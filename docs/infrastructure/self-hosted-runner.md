# Self-hosted runner

Ubuntu24.04 ofrece herramientas Linux compatibles con scripts Bash y las acciones oficiales. El Dockerfile instala dependencias y verifica SHA256 de Runner2.338.2. No requiere instalar el runner, Java o Node globalmente en Windows. El Compose separado impide que una actualización de la aplicación detenga su propio agente.

```mermaid
flowchart LR
  GitHub[GitHub Actions HTTPS] --> Agent[Ubuntu UID1001]
  Agent --> Socket[/var/run/docker.sock]
  Socket --> Engine[Docker Desktop Linux Engine]
  Engine --> App[8 servicios AquaControl]
  Agent --> Registro[(aquacontrol-runner-data)]
  Agent --> Releases[(aquacontrol-deploy)]
  Agent -->|solo lectura| Privados[(aquacontrol-deploy-private)]
```

Docker-outside-of-Docker usa CLI contra el motor existente. Docker-in-Docker ejecutaría otro motor, almacenamiento y redes separados; aquí no es necesario. El socket tiene GID detectado al iniciar, no permisos777. Root realiza bootstrap, luego gosu baja a UID1001. Las señales se propagan al grupo del listener; detener conserva el registro. La configuración persistente se valida contra el repositorio antes de reutilizarse.

Registro temporal pendiente: Settings → Actions → Runners → New self-hosted runner → Linux x64. Guardar token localmente sin versionarlo. Reinicios no requieren token nuevo; no usar `--replace`. Remover el token local después del registro y recrear runner para retirar su copia del entorno del contenedor. Para desregistrar, detener y retirar desde GitHub con autorización; respaldar antes de limpiar registro local.

En la preparación inicial no se registró ningún runner. Posteriormente el usuario autorizó el registro; ver [estado y persistencia](registro-runner.md). Tener la imagen y el diagnóstico Docker correcto no demuestra que GitHub lo vea Online. Ver [comandos](../../infrastructure/runner/README.md) y [seguridad](seguridad-runner.md).
