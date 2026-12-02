# Tolerancia a fallos observada

> Etapa HTTP anterior. El proxy actual termina TLS en443 y redirige80; ver [HTTPS vigente](ssl-tls.md) y [resultados TLS](verificacion-https.md). Los resultados HTTP siguientes se conservan como evidencia histórica.

El balanceador utiliza fallos pasivos, dos intentos solo para GET/HEAD estáticos y DNS dinámico Docker. Docker healthchecks no reconfigura el upstream ni reinicia automáticamente un proceso solo por estar unhealthy. La política unless-stopped se conserva, pero una parada manual se respeta.

```mermaid
flowchart LR
  C[Navegador] --> R[Reverse proxy]
  R --> L[Load balancer]
  L -. intento fallido .-> P1[Public1 detenida]
  L --> P2[Public2 responde200]
  D[Docker DNS] -. resolve actualiza .-> L
```

## Pruebas controladas

Se detuvo cada réplica por separado. Mientras public-1 estaba detenida, public-2 atendió 12/12 solicitudes; se repitió a la inversa con 12/12 de public-1. **No se observaron respuestas fallidas al cliente en estas muestras.** Esto no garantiza cero errores en todas las cargas o fallos posibles.

Cada réplica volvió a recibir tráfico después de iniciarla y después de recrearla. Para demostrar DNS sin IP fija, se reservó temporalmente una dirección liberada mediante un contenedor efímero y asignación automática Docker; se verificó que la réplica recreada obtuvo una dirección distinta. Ese contenedor se retiró al terminar. No se reiniciaron ni recargaron proxy/balanceador para incorporar las direcciones nuevas; la otra réplica no se recreó.

Los detalles por solicitud, duración y recuperación observada están en tmp/nginx-proxy-resultados.json. Los tiempos dependen de DNS, fail_timeout, healthchecks y la cadencia de pruebas: la recuperación Docker/health y el tiempo hasta observar nuevamente ambas instancias no son la misma medición.

## Límites y operación

Si ambos frontends fallan, no queda réplica para entregar la SPA. Si falla el balanceador, el portal muestra503 genérico desde el borde; la API pública directa y el panel administrativo pueden continuar porque usan otras rutas. No hay una segunda instancia del proxy, balanceador, backend o MySQL. No se implementó alta disponibilidad completa ni automatización CI/CD.

```powershell
docker compose stop frontend-public-1
powershell -NoProfile -ExecutionPolicy Bypass -File infrastructure/scripts/probar-balanceo.ps1 -AllowSingle
docker compose up -d --no-deps --wait frontend-public-1
# Recreación independiente, sin volver a construir una segunda copia de la imagen:
docker compose up -d --no-deps --force-recreate --wait frontend-public-1
# Repetir con frontend-public-2.
```

Construir frontend-public-1 una sola vez y recrear ambas instancias cuando se actualice el JS. El balanceador y proxy renuevan DNS con resolve; durante una actualización secuencial pueden coexistir brevemente versiones diferentes. No usar reintentos non_idempotent ni añadir escrituras al camino balanceado.

## Persistencia

El proxy y balanceador solo tienen configuración de solo lectura y tmpfs efímero. No almacenan sesiones ni archivos de usuarios. Se verificaron los hashes del cuerpo, muestreo, PNG y metadatos de la etapa anterior a través del nuevo proxy, conservando exactamente los montajes originales y FlywayV1–V9. Los nuevos tests usan sus propios registros/transacciones; los datos previos se conservan.

No se probó reiniciar Docker Desktop, cortar energía, saturación de carga o restaurar un backup en esta etapa. No se afirma que esos escenarios estén validados.

## Tiempos y estados medidos

Tiempo de sondeo después de que Compose confirmó salud (no incluye el arranque completo del contenedor):

|Fase|Tiempo hasta observar ambas réplicas|Fallos al cliente durante el sondeo|
|---|---:|---:|
|frontend-public-1_reiniciada|4.542 s|0|
|frontend-public-1_recreada_dns|0.231 s|0|
|frontend-public-2_reiniciada|0.246 s|0|
|frontend-public-2_recreada_dns|0.2 s|0|
|balanceador_reiniciado|0.215 s|0|

Al detener el balanceador, el portal devolvió503 genérico, la API pública200 y el panel200. Se restauró el balanceador y ambas réplicas volvieron a recibir tráfico. No se perdió ni se modificó información de negocio en esas pruebas.
