# Workflows de GitHub Actions

`ci.yml` se ejecuta por push a main, PR hacia main y manualmente. Todos los jobs usan ubuntu24.04 hospedado. Matrices crean jobs independientes para backend-admin, file-service, frontend-admin y frontend-public. MySQL8.4 es temporal, con base agua_ci y contraseña exclusiva desechable: nunca lee `.env` local. Habilita creación de triggers únicamente en esa instancia. Java21/Maven Wrapper, Node24/npm ci, TypeScript, ESLint, Vitest, build y failsafe usan los comandos reales del repositorio. Maven/npm disponen de caché; surefire/failsafe se publican siete días, sin secretos de despliegue.

`cd.yml` recibe workflow_run exitoso de AquaControl CI o dispatch manual con SHA completo. Un gate hospedado verifica conclusión, ruta ci.yml, repositorio origen/destino, evento push/manual, main y pertenencia del SHA a main. El job self-hosted solo recibe el SHA aprobado; checkout no conserva credenciales. deploy.sh vuelve a validar el recibo por API con token efímero `actions:read`. Un PR exitoso no despliega. Concurrency serializa CD; flock protege ejecuciones locales simultáneas.

Permisos: contents:read y actions:read; sin PAT ni permisos de escritura. Acciones oficiales checkout6.0.3, setup-java5.0.0, setup-node6.0.0 y upload-artifact6.0.0 fijadas por SHA obtenido de sus repositorios. actionlint1.7.12 se fija por digest. Actualizar estos pins de forma revisada. No usar pull_request_target para ejecutar código de forks.

## Activación pendiente

1. Revisar `.gitignore` y `git status`; jamás añadir `.env` o certificados privados.
2. Preparar commit inicial local y main con autorización. La URL origin ya está configurada.
3. Autorizar y realizar push a main.
4. En Settings → Environments crear `local`, restringir main y habilitar aprobación si el plan lo permite.
5. Registrar runner siguiendo su README. Revisar permisos Actions y protección de main.
6. Observar los jobs, artefactos y SHA de CD. Dispatch manual exige un CI exitoso previo del mismo SHA; no salta las pruebas.

Fuentes: [eventos workflow_run](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#workflow_run), [runner oficial](https://github.com/actions/runner/releases/tag/v2.338.2).
