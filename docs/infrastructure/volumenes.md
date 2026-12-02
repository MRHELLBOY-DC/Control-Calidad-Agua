# Persistencia y conservación de datos

> Etapa anterior de seis servicios. La entrada normal actual usa ocho servicios y un solo puerto HTTP; consultar [arquitectura actual](arquitectura-despliegue.md) y [pruebas del proxy](pruebas-balanceo.md). Los puertos/comandos directos siguientes corresponden a desarrollo o diagnóstico histórico.

|Volumen lógico|Destino|Contenido|Nombre físico utilizado|
|---|---|---|---|
|mysql_data|/var/lib/mysql|Esquema, datos, Flyway y asociaciones|agua-stage2-verificacion_mysql_data|
|water-files|/app/uploads|Binarios y metadata.json de file-service|agua-stage2-verificacion_water-files|

Los nombres físicos se conservan explícitamente en .env local con MYSQL_VOLUME_NAME y FILES_VOLUME_NAME, junto con COMPOSE_PROJECT_NAME=agua-stage2-verificacion. En instalaciones nuevas, sin overrides, el nombre por defecto deriva de COMPOSE_PROJECT_NAME. No se creó una nueva base vacía en esta migración de infraestructura.

```mermaid
flowchart LR
  B[backend-admin recreable] --> DB[MySQL recreable]
  DB --> MV[(mysql_data existente)]
  B --> FS[file-service recreable]
  FS --> FV[(water-files existente)]
  FV --> BIN[UUID / contenido]
  FV --> META[UUID / metadata.json]
  P1[frontend-public-1] -.-> IMG[Una imagen estática inmutable]
  P2[frontend-public-2] -.-> IMG
```

file-service publica de forma atómica su directorio de archivo y metadatos. Ambos pertenecen al servicio y persisten juntos. Backend solo conserva UUID y asociaciones en MySQL. Borrar/recrear un contenedor no borra estos volúmenes; la capa interna no contiene información necesaria para conservar archivos.

## Antes de cambiar Compose

```powershell
docker compose ls
docker volume ls
docker inspect agua-stage2-verificacion-mysql-1 --format '{{json .Mounts}}'
docker inspect agua-stage2-verificacion-file-service-1 --format '{{json .Mounts}}'
```

Registrar los nombres originales antes de preparar .env. En instalaciones distintas usar sus nombres reales. Mantener credenciales MySQL existentes. Apuntar a otro volumen parece perder datos aunque el anterior aún exista. No utilizar down con eliminación de volúmenes, volume rm ni prune. No montar un volumen de otra aplicación sobre AquaControl.

Se verificó conservación de todos los IDs previamente registrados en 16 tablas con ID y las 9 migraciones. Para una nueva demostración se compararon SHA256 de cuerpo, muestreo, metadatos y PNG antes/después de recrear backend/file-service y reiniciar MySQL. No se eliminaron registros de pruebas: las publicaciones quedan retiradas y su auditoría permanece. Ver [resultados e identificadores](verificacion-docker.md).

## Repetir la prueba

```powershell
# Crear demostraciones mediante el flujo E2E documentado.
python -X utf8 infrastructure/scripts/verificar-infraestructura.py snapshot
docker compose up -d --build --no-deps --force-recreate --wait backend-admin
docker compose up -d --build --no-deps --force-recreate --wait file-service
docker compose restart mysql
docker compose up -d --wait --wait-timeout 180
python -X utf8 infrastructure/scripts/verificar-infraestructura.py check
```

El verificador exige el nombre esperado de la demostración; no modifica registros. El snapshot contiene hashes/IDs sin contraseñas y queda en tmp ignorado. Esta prueba no sustituye copias de seguridad/restauración. Respaldar MySQL de forma consistente y el volumen de archivos antes de cambios operativos importantes; no se hizo una prueba de restauración en esta etapa.
