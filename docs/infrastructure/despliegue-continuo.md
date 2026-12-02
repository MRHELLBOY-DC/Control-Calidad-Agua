# Despliegue continuo local

`deploy.sh` exige DEPLOY_SHA completo, CI_RUN_ID y token efímero GH_TOKEN de Actions. No admite un modo que omita CI. Comprueba recibo oficial, checkout limpio, Docker/Compose, volúmenes y TLS. Archiva exclusivamente el commit probado a un release inmutable; resuelve Compose usando privados y genera imágenes SHA. Una construcción fallida ocurre antes de actualizar servicios.

Registra current/previous/pending con SHA, imágenes/configuración, fecha, CI y huella de migraciones. La primera actualización conserva IDs inmutables de imágenes anteriores y compara SQL del JAR en ejecución con el nuevo SQL. El baseline inicial usa la configuración versionada entrante para Nginx: revisar compatibilidad en este primer cambio de propiedad del despliegue. No se promete restaurar automáticamente configuraciones host anteriores desconocidas.

Actualiza file-service, backend y admin cuando cambia su ID de imagen o configuración de ejecución; espera salud. La primera transición desde el despliegue manual recrea estos servicios para establecer el baseline. No ejecuta up mysql ni recrea el runner. Las dos réplicas públicas se actualizan secuencialmente con la misma imagen. **Existe ventana controlada de indisponibilidad del HTML público**: se detiene temporalmente el balanceador para evitar mezclar assets Vite entre versiones. La API pública y el panel mantienen sus rutas independientes; backend puede tener interrupción al recrearse. No hay garantía de cero downtime. Clientes con una pestaña antigua pueden necesitar recarga al cambiar los hashes. Retención multi-versión de assets sería una mejora posterior.

```mermaid
sequenceDiagram
  participant CD
  participant Docker
  participant LB
  participant P1
  participant P2
  CD->>Docker: Construir cuatro imágenes SHA antes de actualizar
  CD->>LB: Abrir ventana: detener balanceador
  CD->>P1: Actualizar y esperar salud
  CD->>P2: Misma imagen, actualizar y esperar salud
  CD->>LB: Iniciar y verificar nginx
  CD->>Docker: Smoke HTTPS/CA + 20 solicitudes
```

Migraciones Flyway nunca se reescriben. Si cambia la huella SQL, se exige `/private/schema-approval-SHA` no vacío, preparado manualmente tras backup y revisión de compatibilidad. No se genera ese archivo automáticamente. El rollback automático queda bloqueado si cambió el esquema. Aplicar expand/contract y planificar una ventana para cambios incompatibles.

La configuración diaria después de activar CD se administra desde state/releases. No alternar a ciegas `docker compose up` del checkout Windows con CD, pues el Compose raíz usa tags local y montajes distintos. Para inspección general usar labels/proyecto; para actualización/rollback usar los scripts del release registrado. No ejecutar limpieza de volúmenes ni restauraciones SQL automáticas.
