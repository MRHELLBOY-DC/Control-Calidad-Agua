# Archivos de la etapa CI/CD

Comparación SHA256 con snapshot previo; Git aún no tenía commits, por lo que status muestra todo el proyecto como untracked. También se configuró origin localmente. No se modificaron Docker Compose de la aplicación, Dockerfiles de negocio ni certificados.

|Estado|Archivo|
|---|---|
|Modificado|`.dockerignore`|
|Modificado|`.env.example`|
|Creado|`.github/actionlint.yaml`|
|Modificado|`.github/workflows/README.md`|
|Creado|`.github/workflows/cd.yml`|
|Creado|`.github/workflows/ci.yml`|
|Modificado|`.gitignore`|
|Modificado|`README.md`|
|Creado|`docs/infrastructure/ci-cd.md`|
|Creado|`docs/infrastructure/archivos-ci-cd.md`|
|Creado|`docs/infrastructure/despliegue-continuo.md`|
|Creado|`docs/infrastructure/docker-runner.md`|
|Creado|`docs/infrastructure/github-actions.md`|
|Creado|`docs/infrastructure/pruebas-ci-cd.md`|
|Creado|`docs/infrastructure/rollback.md`|
|Creado|`docs/infrastructure/seguridad-runner.md`|
|Creado|`docs/infrastructure/self-hosted-runner.md`|
|Creado|`docs/infrastructure/versionado-imagenes.md`|
|Creado|`infrastructure/runner/.dockerignore`|
|Creado|`infrastructure/runner/.env.runner.example`|
|Creado|`infrastructure/runner/Dockerfile`|
|Creado|`infrastructure/runner/README.md`|
|Creado|`infrastructure/runner/docker-compose.runner.yml`|
|Creado|`infrastructure/runner/entrypoint.sh`|
|Creado|`infrastructure/scripts/cicd-common.sh`|
|Creado|`infrastructure/scripts/deploy.sh`|
|Creado|`infrastructure/scripts/migration-fingerprint.py`|
|Creado|`infrastructure/scripts/preparar-runner.ps1`|
|Creado|`infrastructure/scripts/probar-despliegue.ps1`|
|Creado|`infrastructure/scripts/probar-mysql-ci.py`|
|Creado|`infrastructure/scripts/render-deployment.py`|
|Creado|`infrastructure/scripts/rollback.sh`|
|Creado|`infrastructure/scripts/smoke-test.sh`|
|Creado|`infrastructure/scripts/test-cicd-failures.py`|
|Creado|`infrastructure/scripts/test-cicd.py`|
|Creado|`infrastructure/scripts/verificar-runner.ps1`|
|Creado|`infrastructure/scripts/verify-ci-run.py`|

Actualización posterior autorizada: se corrigieron entrypoint.sh y la política de apagado del Compose runner, se actualizó su README y documentación de estado, y se creó `docs/infrastructure/registro-runner.md`.
