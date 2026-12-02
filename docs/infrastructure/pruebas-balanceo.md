# Pruebas reproducibles del proxy y balanceo

> Etapa HTTP anterior. El proxy actual termina TLS en443 y redirige80; ver [HTTPS vigente](ssl-tls.md) y [resultados TLS](verificacion-https.md). Los resultados HTTP siguientes se conservan como evidencia histórica.

Ejecutar desde la raíz en Windows, con Docker Desktop Linux y el .env local existente. No copiar otro .env sobre sus credenciales/volúmenes. Proyecto confirmado: agua-stage2-verificacion. Nginx de proxy/balanceador:1.30.8.

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose images
docker compose exec reverse-proxy nginx -t
docker compose exec load-balancer nginx -t
docker network ls
docker volume ls
```

Ambos nginx -t pasaron; ocho servicios saludables. Solo127.0.0.1:80 está publicado. Los volúmenes siguen siendo agua-stage2-verificacion_mysql_data y agua-stage2-verificacion_water-files. No se eliminaron datos ni volúmenes.

## Round Robin

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File infrastructure/scripts/probar-balanceo.ps1 -Requests 20
```

La opción de ejecución aplica solo al proceso del script; no cambia políticas del sistema. Usa curl.exe, desactiva proxies del entorno, no depende del navegador y lee la cabecera existente X-AquaControl-Instance.

Resultado real: 20 respuestas 200, **10 frontend-public-1 y 10 frontend-public-2**. Se recibieron ambas cabeceras; el valor no lo genera el balanceador. PUBLIC_DIAGNOSTICS=false permite deshabilitarlo; requiere recrear las SPA. Las pruebas que cuentan réplicas exigen diagnóstico activado.

```powershell
python -X utf8 infrastructure/scripts/verificar-proxy.py --fallos
python -X utf8 infrastructure/scripts/verificar-cabeceras.py
```

El primer script prueba seguridad HTTP, reparto, fallos y DNS; restaura servicios en finally. El segundo prueba cabeceras con las mismas configuraciones montadas read-only en una red temporal y un eco sintético. No añade endpoints de negocio, no publica puertos y elimina sus contenedores/red temporal al terminar.

## Seguridad y contratos comprobados

- Host desconocido 421; archivos ocultos 404 y actuadores 403.
- API administrativa/técnica desde dominio público 403.
- API pública GET sin JWT 200; un Bearer inválido del cliente se elimina en ese dominio.
- POST/PUT/PATCH/DELETE/OPTIONS sobre API pública 405.
- Perfil administrativo anónimo 401; el flujo autenticado conserva JWT.
- Rutas profundas de ambas SPA 200.
- Bordes reemplazan X-Real-IP/X-Forwarded-For/Proto/Host externos; LB conserva la cadena canónica sin otro salto.
- Range y JWT administrativo se verifican con valores sintéticos; credencial de servicio/Forwarded se eliminan.
- Logs de acceso no incluyen query, tokens ni cuerpos; se envía un marcador query y se comprueba su ausencia.

Los límites reales de archivos y la autorización siguen en Java. El E2E cargó imagen y video/evidencias por multipart, publicó el muestreo, reprodujo video206, rechazó archivo privado y retiró las publicaciones. Se mantuvieron las pruebas de 9 migraciones y hashes de una demostración de la etapa anterior.

## Flujo real y Maps sin hosts

Con Node 24, Python 3 y Edge para las herramientas de verificación opcionales:

```powershell
$env:E2E_ENV_FILE='.env'
$env:E2E_PROXY_URL='http://127.0.0.1'
$env:E2E_ADMIN_URL='http://admin.aquacontrol.test'
$env:E2E_PUBLIC_URL='http://aquacontrol.test'
npm run test:e2e --workspace frontend-public
node frontend-public/e2e/proxy-maps.mjs
```

Se registraron 43 respuestas públicas GET, sin JWT ni errores inesperados, pasando por el proxy. El flujo crea demostraciones identificables y conserva su auditoría: publicaciones retiradas, archivos privados, salida finalizada y técnico inactivo al terminar. No usar ese script sobre producción. También se comprobaron vistas 1440×1000 y 390×844.

## Regresión ejecutada

100 tests frontend (48+52),253 Java (219 backend+34 archivos) y67 IT MySQL: **420 casos únicos aprobados**. TypeScript y ESLint de ambos workspaces correctos. Los builds Docker compilaron ambos frontends; no requieren Vite en ejecución. Los tests de seguridad HTTP incluyen salud anónima y protección de endpoints.

```powershell
npm run typecheck --workspaces
npm run lint --workspaces
npm run test --workspaces
.\backend-admin\mvnw.cmd -f pom.xml verify -B -ntp
python -X utf8 infrastructure/scripts/verificar-seguridad-docker.py --todos
```

Resultados locales ignorados en tmp: nginx-balanceo-ps.log, nginx-proxy-resultados.json, nginx-cabeceras.json, nginx-e2e.log, public-e2e-resultados.json, nginx-mapas.json, nginx-persistencia-anterior.log, nginx-frontend-tests.log, nginx-java-tests.log y devops-mysql-it-todos.log. No contienen credenciales reales. [Tolerancia y tiempos observados](tolerancia-fallos.md), [inventario](archivos-etapa-proxy.md).

## Diagnóstico y privacidad de logs

Se recrearon ambas instancias con PUBLIC_DIAGNOSTICS=false:20 solicitudes200 sin X-AquaControl-Instance. Luego se restauró el valor local true y se observaron nuevamente las dos instancias. El .env local no fue sobrescrito para esta comprobación; se usó un entorno de proceso temporal.

La comprobación detectó inicialmente un segundo access log heredado del Nginx frontend. Se corrigió definiendo el access_log seguro dentro de cada server, que sustituye la herencia del formato predeterminado. Se repitieron las pruebas: el marcador de query no aparece en los logs de proxy, balanceador ni los tres frontends. No se registran cuerpos o credenciales.

Demostración nueva conservada: cuerpo1345, salida545, muestreo586, imagen268, video269, publicaciones63/64 retiradas. La demostración anterior usada para comparar hashes sigue siendo cuerpo1223/muestreo539; los identificadores completos y hashes permanecen en los resultados locales ignorados. No se expusieron resultados privados.

Sin errores pendientes detectados en las pruebas ejecutadas. No se configuraron hosts, TLS, CA, CI/CD o runner. Google Maps funcionó en los orígenes nuevos, pero las restricciones/cuotas de la cuenta no se auditaron ni cambiaron. No se probó alta carga, reinicio de Docker Desktop ni pérdida completa del host.
