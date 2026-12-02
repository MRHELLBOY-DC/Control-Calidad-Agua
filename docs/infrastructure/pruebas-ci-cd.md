# Verificación CI/CD local — 2 de diciembre de 2026

Esta verificación corresponde a la preparación inicial. El registro autorizado posterior y su prueba de persistencia se documentan en [registro del runner](registro-runner.md). Los pasos de token/registro marcados abajo eran pendientes en ese momento; commit/push y CD real siguen pendientes.

## Resultados ejecutados

| Verificación | Resultado real |
|---|---|
| Maven Wrapper Java21, backend-admin |219 tests, 0 fallos/errores/omitidos; verify y JAR correctos|
| Maven Wrapper Java21, file-service (Windows y Linux) |34 tests, 0 fallos/errores/omitidos; verify y JAR correctos|
| MySQL8.4 temporal aislado + Flyway/failsafe |68 IT, 0 fallos/errores/omitidos|
| npm ci, TypeScript, ESLint, ambos builds |Correctos con Node24.19.0|
| Vitest/RTL administrativo |48 tests aprobados|
| Vitest/RTL público |52 tests aprobados|
| Contratos CI/CD |11 aprobados: gate SHA/origen/evento, paths, LF y migraciones Windows/Linux|
| Fallos de despliegue, simulación aislada |4 aprobados: CI, build, salud/rollback y omitir servicios sin cambios|
| actionlint1.7.12 y Bash -n |Sin errores; etiquetas self-hosted declaradas|
| Dockerfiles runner y cuatro imágenes app |Construidos; pública construida una vez|
| Diagnóstico runner UID1001 |Docker Engine, CLI29.10.1 y Compose5.8.1 accesibles sin privileged/777|
| Bind desde Mountpoint real |`daemon-path-ok`, lectura entre contenedores verificada|
| Registro sin token |Rechazado con exit1; no se registró un runner|
| Compose app/runner, nginx -t ambos |Correctos|
| Smoke del sistema en ejecución |8 healthy, HTTPS/CA, HTTP308, público200, privado401/403, escritura pública bloqueada|
| Balanceo smoke HTTPS |20 respuestas200, cabeceras de ambas instancias y mismo imageID|
| Comunicación interna |Readiness con MySQL y file-service autenticado verificados|
| Datos/archivos anteriores |Persistencia íntegra, hashes conservados, streaming206, archivos privados404, clave interna inválida401|
| Secretos en índice Git |Índice vacío; .env, certificados y claves generadas excluidos de status|

**421 pruebas de aplicación distintas aprobadas** =219+34+68+48+52. Son420 anteriores más1 IT de cabeceras reenviadas agregado durante TLS. Integración vuelve a ejecutar los219 unitarios backend; no se cuentan dos veces. **15 pruebas nuevas CI/CD** se informan por separado, total436 casos distintos. Los ensayos de fallo ejecutan los scripts reales con Docker/API simulados en un Git temporal y sin socket; no prueban un rollback de producción en vivo.

Logs locales ignorados: tmp/cicd-java-tests.log, cicd-frontend-tests.log, cicd-mysql-tests.log, cicd-failsafe-reports/, cicd-contracts.log, cicd-failures.log, cicd-actionlint.log, cicd-runner-diagnostico.log, cicd-smoke.log, cicd-persistencia.log. La base temporal usó tmpfs; sus contenedores/red se retiraron. Nunca se usó .env ni la base desplegada para IT. El volumen de caché Maven no contiene datos de aplicación.

## Estado conservado

Ocho contenedores de agua-stage2-verificacion continúan running/healthy con sus IDs originales de esta etapa. reverse-proxy publica127.0.0.1:80/443; mysql/file-service/balanceador permanecen sin publicación. Redes frontend-network/backend-network/database-network conservadas. Volúmenes originales: agua-stage2-verificacion_mysql_data y agua-stage2-verificacion_water-files. Certificados y CA originales sin cambios. Las etiquetas candidatas :cicd-verificacion se construyeron sin desplegarlas.

Volúmenes adicionales independientes: aquacontrol-runner-data, aquacontrol-deploy y aquacontrol-deploy-private. aquacontrol-ci-maven-cache solo acelera pruebas. No se eliminaron volúmenes de AquaControl ni contenedores de otros proyectos.

## Pendiente de autorización/intervención

- Git empezó sin commits, rama master. Origin quedó configurado con la URL real proporcionada. La consulta remota no devolvió refs; no se inventó main ni se hizo push.
- Revisar primer commit/secretos, establecer main y autorizar su push. No ejecutar ciegamente git add de certificados o .env.
- Crear environment local protegido y obtener token temporal de Settings → Actions → Runners → New self-hosted runner → Linux x64. Guardarlo únicamente en .env.runner local. No enviarlo al chat.
- Autorizar registro e iniciar el runner. Actualmente no existe un runner AquaControl registrado/Online ni un proceso listener permanente.
- Verificar ejecución real de CI y CD sobre el SHA publicado, actualización de imágenes, rollback real y prueba visual del cambio. Estas verificaciones NO se declararon exitosas.
- Google Maps/JWT/flujo completo de revisión/publicación fueron probados en la etapa HTTPS anterior; no se repitió el E2E navegador en esta etapa. El frontend conserva Google Maps y las configuraciones HTTPS autorizadas. La comprobación actual sí verificó persistencia y contenido multimedia.
- Definir backup y aprobación privada por SHA para futuras migraciones; no hay restauración SQL automática.

## Reproducir comprobaciones sin desplegar

```powershell
npm ci
npm run typecheck --workspaces
npm run lint --workspaces
npm run test --workspaces
npm run build --workspaces
.\backend-admin\mvnw.cmd -f pom.xml -B -ntp verify
python infrastructure/scripts/probar-mysql-ci.py
python infrastructure/scripts/test-cicd.py
docker build -t aquacontrol-runner:2.338.2 infrastructure/runner
powershell -File infrastructure/scripts/verificar-runner.ps1
powershell -File infrastructure/scripts/probar-despliegue.ps1
docker compose config --quiet
docker compose ps
```

Antes del primer diagnóstico preparar privados una vez mediante preparar-runner.ps1; si existen no sobrescribirlos. Para repetir ensayos simulados Linux:

```powershell
$scripts=(Resolve-Path infrastructure/scripts).Path
docker run --rm --network none --mount "type=bind,source=$scripts,target=/scripts,readonly" --entrypoint python3 aquacontrol-runner:2.338.2 /scripts/test-cicd-failures.py
```

Para registro/inicio/detención ver [runner](../../infrastructure/runner/README.md). El despliegue real solo se habilita mediante recibo oficial de CI, nunca mediante una bandera local que omita pruebas.

[Archivos creados y modificados](archivos-ci-cd.md).

## Demostración real pendiente ante el docente

1. Desde el panel HTTPS registrar datos propios de prueba (cuerpo, salida, muestreo e imagen), guardar IDs y hash del archivo. No alterar registros reales.
2. Revisar los archivos de esta etapa y los secretos excluidos. Preparar el primer commit local y establecer main; no se hizo automáticamente.
3. Autorizar el push y ejecutarlo. Comprobar en Actions los jobs CI y sus reportes. Si fallan, el job deploy no debe iniciarse.
4. Registrar el runner con autorización/token temporal. Verlo Online; retirar token del archivo local y recrear solo el runner.
5. Crear un cambio visual pequeño revisable, commit y push autorizado a main. Registrar el SHA.
6. Confirmar que authorize/CD emplea exactamente ese SHA y el run CI exitoso; revisar tags y state/current.json en el volumen de despliegue. Las dos réplicas deben compartir imageID.
7. Consultar ambas webs HTTPS, cambio visual, los IDs y hash guardados, publicación/privacidad y HTTP206. Ejecutar smoke y comparar balanceo.
8. Probar rollback en una ventana controlada solo con esquema compatible. Una demostración de fallos reales se hará en rama/entorno de prueba; nunca introducir una prueba rota permanentemente en main.

No se ha ejecutado ninguno de los pushes o registros necesarios para esta demostración. Los ensayos automatizados de fallos descritos arriba son locales y simulados; no deben presentarse como ejecuciones de GitHub.
