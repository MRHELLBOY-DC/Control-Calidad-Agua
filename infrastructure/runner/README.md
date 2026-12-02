# Runner Ubuntu para AquaControl

Repositorio autorizado: https://github.com/MRHELLBOY-DC/Control-Calidad-Agua.git.
Compose independiente: `aquacontrol-ci`. Aplicación: `agua-stage2-verificacion`.

## Preparación desde PowerShell

```powershell
docker build -t aquacontrol-runner:2.338.2 infrastructure/runner
powershell -File infrastructure/scripts/preparar-runner.ps1
powershell -File infrastructure/scripts/verificar-runner.ps1
powershell -File infrastructure/scripts/probar-despliegue.ps1
```

Preparar copia solamente `.env`, certificado/clave DEL SERVIDOR, CA pública y clave pública Maps a `aquacontrol-deploy-private`. No copia CA.key ni modifica certificados originales. Si ya hay privados, rechaza sobrescribir; `-ActualizarPrivados` es una operación manual de sincronización tras revisión. La configuración privada debe incluir los nombres originales de proyecto y volúmenes. Los directorios tienen permisos 700; `.env` y registro tienen 600; clave servidor 640 con grupo Nginx101.

## Registro: procedimiento para una instalación nueva

En el repositorio real: Settings → Actions → Runners → New self-hosted runner → Linux x64. Copiar únicamente el token temporal a `infrastructure/runner/.env.runner`, nunca al chat/Git/Dockerfile. No es un PAT. Revisar URL y etiquetas. Crear environment `local`, restringirlo a main y configurar revisores según disponibilidad del plan de GitHub. Activar Actions solo para colaboradores confiables.

```powershell
docker compose -f infrastructure/runner/docker-compose.runner.yml up -d --build
docker compose -f infrastructure/runner/docker-compose.runner.yml ps
```

Tras registro exitoso, vaciar RUNNER_TOKEN del archivo local y recrear solo el runner:

```powershell
docker compose -f infrastructure/runner/docker-compose.runner.yml up -d --force-recreate --no-deps github-runner
docker compose -f infrastructure/runner/docker-compose.runner.yml stop github-runner
```

Reiniciar reutiliza `.runner`/`.credentials` en `aquacontrol-runner-data`. No usa `--replace` ni elimina registros al detenerse. Para registrar de nuevo, detener runner, eliminarlo explícitamente en Settings/Actions/Runners y respaldar el registro local antes de retirarlo; utilizar un token nuevo. No borrar volúmenes de la aplicación. Puede verificarse la configuración con `docker compose ... run --rm github-runner diagnostics` sin registrar nada.

Root inicial ajusta solamente el GID del socket y propiedad del directorio; runner y jobs se ejecutan con UID1001. Docker socket equivale a control elevado del motor. No hay DinD, dockerd, privileged ni socket TCP. No ejecutar forks ni PR externos aquí. Ubuntu incluye herramientas nativas; Java/Node de compilación viven en imágenes/CI. Node del runner ejecuta las acciones oficiales.

Runner2.338.2 tiene SHA256 oficial validado en build. CLI29.10.1, Compose5.8.1 y Buildx0.39.1 están fijados. `--disableupdate` exige actualizar periódicamente la imagen; GitHub puede dejar de aceptar runners antiguos. No confundir un contenedor saludable con un registro confirmado Online en GitHub.

## Corrección de persistencia

El listener resuelve el directorio real de su ejecutable. Por ello, la distribución se copia mediante rsync al volumen; no se enlaza bin/ hacia /opt. Los symlinks guardaban .runner/.credentials fuera del volumen y se perdían al recrear. La copia no usa --delete y conserva registro y _work. El registro inicial autorizado se reparó reemplazando una única vez el mismo nombre; el entrypoint normal sigue sin --replace.

El registro posterior autorizado y sus comprobaciones están en [registro del runner](../../docs/infrastructure/registro-runner.md). Las señales se gestionan con RUNNER_MANUALLY_TRAP_SIG y un período de apagado de60s para cerrar la sesión antes de recrear.
