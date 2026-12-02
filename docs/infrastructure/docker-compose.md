# Compose consolidado de AquaControl

> Etapa anterior de seis servicios. La entrada normal actual usa ocho servicios y un solo puerto HTTP; consultar [arquitectura actual](arquitectura-despliegue.md) y [pruebas del proxy](pruebas-balanceo.md). Los puertos/comandos directos siguientes corresponden a desarrollo o diagnóstico histórico.

La raíz contiene `docker-compose.yml`, que incluye la configuración canónica `infrastructure/compose.yaml`. No hay Vite ni procesos Java del host. Docker Desktop con contenedores Linux, Compose v2.24.4 o posterior (include y !override), BuildKit y acceso a registros Maven/npm son necesarios para construir. Se verificó Compose v2.39.1.

## Preparar Windows

Instalación nueva:

```powershell
Copy-Item .env.example .env
# Completar MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD, JWT_SECRET y FILE_SERVICE_KEY.
# Configurar clave de navegador Maps y bootstrap del primer administrador.
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

JWT_SECRET: 32 bytes aleatorios o más codificados Base64. FILE_SERVICE_KEY: otro secreto aleatorio de al menos 32 caracteres. Las contraseñas bootstrap deben cumplir las reglas existentes (12 caracteres mínimo, máximo 72 bytes UTF-8). El bootstrap solo opera cuando usuarios está vacía; después desactivarlo. No hay cuentas predeterminadas. Generar secretos con un generador criptográfico y guardarlos únicamente en el archivo local .env.

Instalación existente: **no sobrescribir .env**. Revisar `docker compose ls`, `docker inspect` y `docker volume ls`. Conservar proyecto, nombres físicos de volúmenes, secretos JWT/internos y credenciales MySQL originales. Cambiar MYSQL_PASSWORD en .env no cambia la contraseña de una base ya inicializada. Ver [volúmenes](volumenes.md). En esta máquina .env local conserva agua-stage2-verificacion y ambos volúmenes anteriores; no se incluyeron sus credenciales en documentación.

## Acceso

|Servicio|Host por defecto|Interno|Salud|
|---|---|---|---|
|frontend-admin|127.0.0.1:8091|80|/healthz|
|frontend-public-1|127.0.0.1:8092|80|/healthz|
|frontend-public-2|127.0.0.1:8093|80|/healthz|
|backend-admin|Sin publicar|8080|/actuator/health/readiness|
|file-service|Sin publicar|8081|/actuator/health|
|mysql|Sin publicar|3306|SELECT1 con usuario de aplicación|

Usar http://127.0.0.1:8091, :8092 y :8093. Cada frontend sirve archivos compilados y su API relativa `/api`. El servidor Nginx propio de la SPA reenvía la API al backend por DNS; no es el futuro proxy principal ni balanceador. Público solo GET `/api/public/**`; panel reenvía `/api/**`, preserva JWT y el backend autoriza los recursos.

```mermaid
flowchart LR
  Ciudadano --> P1[frontend-public-1 Nginx]
  Ciudadano --> P2[frontend-public-2 Nginx]
  Operador --> A[frontend-admin Nginx]
  Imagen[Una imagen pública compilada] -.-> P1
  Imagen -.-> P2
  P1 -->|GET API pública| B[backend-admin Java 21]
  P2 -->|GET API pública| B
  A -->|API con JWT| B
  B -->|JDBC Flyway| DB[(MySQL 8.4)]
  B -->|REST X-Service-Key| F[file-service Java 21]
  F --> V[(Binarios y metadata.json)]
```

## Operación

```powershell
docker compose config --quiet
docker compose build
docker compose up -d --wait --wait-timeout 180
docker compose ps
docker compose images
docker network ls
docker volume ls
docker compose logs --tail 80 backend-admin file-service
```

Las dependencias se comprueban mediante salud: MySQL y archivos antes del backend; backend antes de las SPA; public-1 antes de crear public-2. La salud Nginx comprueba su servidor estático, no sustituye una prueba API. `restart: unless-stopped` recupera procesos al reiniciar Docker, pero Docker no reinicia automáticamente un contenedor solo porque esté unhealthy ni reevalúa depends_on continuamente.

Diagnóstico opcional temporal, exclusivamente localhost:

```powershell
docker compose -f docker-compose.yml -f infrastructure/compose.diagnostics.yaml up -d --wait
# Backend18088 y MySQL33316 por defecto. Al terminar:
docker compose up -d --wait
```

No usar ese complemento en operación normal. En esta entrega la configuración final no publica esos puertos.

## Actualizar independientemente

```powershell
docker compose up -d --build --no-deps --wait backend-admin
docker compose up -d --build --no-deps --wait file-service
# Añadir --force-recreate para probar reemplazo aun con imagen sin cambios.
docker compose build frontend-public-1
# Un build; dos recreaciones controladas de la misma etiqueta.
docker compose up -d --no-deps --wait frontend-public-1
docker compose up -d --no-deps --wait frontend-public-2
docker compose images frontend-public-1 frontend-public-2
```

public-2 no tiene build y usa pull_policy:never: requiere la imagen construida por public-1 o cargada previamente. Etiquetas inmutables propias mediante FRONTEND_PUBLIC_IMAGE facilitan seleccionar una versión. Durante una actualización secuencial puede existir brevemente una versión antigua y una nueva; no se implementó despliegue atómico ni balanceador.

Detener/reanudar una instancia: `docker compose stop frontend-public-1` y `docker compose up -d --no-deps --wait frontend-public-1`. La otra conserva servicio. Para apagar el sistema, preferir `docker compose stop`; nunca eliminar volúmenes. [Resultados reales](verificacion-docker.md).

Referencia de modularización: [include de Docker Compose](https://docs.docker.com/compose/how-tos/multiple-compose-files/include/).

## Regresión con MySQL sin publicar puertos

`python -X utf8 infrastructure/scripts/verificar-seguridad-docker.py --todos` construye únicamente el target de tests Java, toma las credenciales del backend existente sin imprimirlas, conecta un contenedor temporal a las redes frontend/database y ejecuta Maven con el perfil mysql-it completo. Usa rollback y limpieza de sus propios fixtures; nunca volúmenes nuevos ni borrado de información anterior. El contenedor temporal se retira al terminar. Sin --todos se ejecuta solo SeguridadHttpIT. Es una herramienta de verificación local, no un runner CI instalado.
