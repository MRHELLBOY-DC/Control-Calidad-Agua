# Rollback seguro de imágenes

Rollback vuelve a imágenes anteriores conservadas localmente. No elimina, restaura ni retrocede datos SQL. State guarda previous/current/pending y configuración600 en volumen persistente. No podar imágenes mientras puedan ser necesarias para recuperación.

```mermaid
flowchart LR
  Error[Fallo actualización/smoke] --> Compatibilidad{Misma huella SQL?}
  Compatibilidad -->|sí| Anterior[Imágenes locales anteriores]
  Anterior --> Salud[Healthchecks y smoke]
  Salud --> Registro[Guardar rollbackDate y resultado]
  Compatibilidad -->|no| Manual[Intervención controlada y backup]
```

Si falla la actualización con esquema compatible, deploy libera su lock y llama rollback.sh; se actualizan los servicios con imágenes anteriores, incluidas ambas réplicas. Si falta una imagen o falla salud, se informa y se deja el estado para diagnóstico. Un rollback manual también comprueba compatibilidad con un pending incompleto. `failed-or-replaced.json` conserva estado reemplazado. Para ejecución manual una vez activado CD:

```powershell
docker compose -f infrastructure/runner/docker-compose.runner.yml run --rm --no-deps github-runner rollback
```

El entrypoint ajusta el grupo del socket y baja a UID1001 antes de ejecutar rollback. No invocar dos despliegues a la vez; flock y concurrency lo impiden. Antes del primer despliegue real no hay versión anterior CD y rollback rechaza actuar.

Los ensayos controlados ejecutan scripts reales contra Docker/API simulados en un Git temporal: CI fallido bloquea actualizaciones; build fallido deja contenedores; fallo de salud recupera imágenes anteriores. También se comprueba que una imagen y configuración sin cambios omiten la recreación. **No equivalen a una recuperación GitHub/live demostrada**, que queda pendiente del primer despliegue autorizado.
