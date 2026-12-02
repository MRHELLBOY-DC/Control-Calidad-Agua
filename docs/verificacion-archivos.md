# Verificación de file-service e integración multimedia

Fecha: 29 de noviembre de 2026. Java 21, Spring Boot 4.2.0 existente, Windows/PowerShell, Docker Desktop y MySQL 8.4.13.

## Ejecuciones finales

| Comprobación | Resultado ejecutado |
|---|---|
| Baseline antes de cambios | Reactor Maven correcto: backend 169 unitarias y file-service 1 prueba |
| Backend `-Pmysql-it verify` | Compilación/empaquetado, 190 unitarias y 58 integradas correctas |
| file-service `verify` | Compilación/empaquetado y 34 pruebas correctas |
| Regresión | Se conservan las 169 unitarias y 52 integradas previas del backend |
| Flyway | V8 aplicada y V1–V8 validadas sin alterar sus versiones anteriores |
| Esquema | 16 tablas de negocio + flyway_schema_history; 30 triggers |
| Compose config | Válido, exit code 0 |
| Docker builds | Ambas imágenes multistage compiladas |
| Runtime | MySQL healthy, file-service healthy, backend activo |
| Puerto file-service | Ningún puerto publicado al host, verificado con inspect |
| Usuario file-service | UID 100, no root, con escritura sobre el volumen |
| HTTP entre contenedores | 54 peticiones por backend verificadas |
| Reconstrucción independiente | file-service cambió de contenedor; backend conservó el mismo contenedor |
| Persistencia | Bytes, metadatos y principal disponibles tras reconstrucción sin eliminar volumen |

No hubo fallos, errores ni pruebas omitidas en las ejecuciones finales. Los XML están en target/surefire-reports de ambos módulos y backend-admin/target/failsafe-reports. Los logs/IDs temporales permanecen bajo tmp ignorado por Git. No se ejecutaron pruebas de frontend ni se cambió su código.

Al retomar el trabajo Docker estaba detenido. Se inició Docker Desktop y se restauró MySQL con su volumen; la ejecución que falló por indisponibilidad se repitió íntegramente con el entorno operativo. No se declara esa ejecución fallida como exitosa.

## Qué prueban las suites

file-service: cinco formatos reales y alias JPG/JPEG, vacío, tamaño durante copia y por formato, MIME/extensión incongruentes, HTML/SVG/ejecutables, imágenes y videos truncados, UUID, consulta, lectura, borrado idempotente, cancelación anterior a una carga tardía, traversal/nombres maliciosos, reinicio del adaptador, fallo de metadatos sin objeto activo/temporal, recuperación de staging, seguridad interna, descarga y Range 206/416. Se utilizan directorios temporales y fixtures pequeños generados para el proyecto; las pruebas Java no requieren FFmpeg/Python.

Backend: 16 pruebas Mockito del coordinador y 5 pruebas RestClient mediante un servidor HTTP local. Comprueban credencial interna, clave idempotente, ausencia de Bearer reenviado, respuesta/timeout/caída, ausencia de reintento POST y streaming Range. También se comprueban propiedad, principal, compensación y recuperación de borrados/cargas abandonadas.

Las 6 nuevas pruebas MySQL/JWT usan la cadena de seguridad y persistencia reales con un doble del puerto remoto para controlar fallos de asociación y comunicación. Comprueban principal y FK, cuerpo ajeno, técnico ajeno, permisos revocados entre transferencia y asociación, timeout, borrado pendiente recuperable y bloqueo de los PUT antiguos. Sus filas confirmadas se limpian exclusivamente por los IDs de sus propios fixtures. Las 52 pruebas integradas anteriores continúan pasando.

La prueba entre contenedores descrita a continuación usa el RestClient y file-service reales, no ese doble.

## Flujo real Docker

Se inició sesión como administrador y se crearon dos técnicos, geografía, cuerpos y una salida. Un técnico registró un muestreo con ambos análisis. Se subió PNG al cuerpo y se seleccionó como principal; se consultó y descargó con bytes idénticos al original. Se subió MP4 y se comprobó Range bytes=0-15 con respuesta 206 y los 16 bytes exactos.

Se subieron JPEG, WEBP y WEBM como evidencias. El administrador pudo consultar la galería; otro técnico no pudo listar, descargar ni borrar esas evidencias, aunque estaba asignado a la misma salida. Un visitante recibió 401 y un técnico no pudo acceder a los archivos administrativos del cuerpo. Consultar un archivo por otro cuerpo produjo 404.

Se eliminó una evidencia editable y su metadata interna pasó a 404. Un PNG declarado JPEG produjo 415 sin nueva asociación. Los PUT antiguos con archivos=[] produjeron 409 y conservaron los binarios gestionados. Se envió a revisión, se observó, se añadió evidencia en OBSERVADO, se reenvió y se aprobó. Agregar o borrar evidencia después de APROBADO produjo 409. La salida se dejó FINALIZADA.

Se detuvo realmente file-service. DELETE retiró la asociación y respondió 202; una nueva carga respondió 503 y quedó compensación pendiente. Al restaurarlo, se adelantó exclusivamente proximo_intento de esas filas de prueba para no esperar los 60 segundos de backoff. El recuperador confirmó la eliminación/compensación, y la metadata del archivo eliminado devolvió 404. No se reintentó ningún POST.

Se ejecutó `up -d --no-deps --build --force-recreate file-service`. El backend conservó su ID de contenedor. Tras la reconstrucción se comprobaron PNG, JPEG y Range MP4, metadata interna idéntica y la imagen principal; además el administrador descargó Range WEBM y se contrastaron sus bytes. El volumen se conservó. La API interna sin X-Service-Key devolvió 401 incluso para UUID conocido y no se publicaron puertos de file-service.

## Registros conservados para inspección

El entorno dedicado existente es agua-stage2-verificacion con tmp/auth.env: backend 18088, MySQL 33316 y file-service solo interno 8081. Se conservan estos registros nuevos de demostración:

- tecnico1: `1541`
- tecnico2: `1542`
- departamento: `906`
- municipio: `904`
- comunidad: `904`
- cuerpo: `844`
- otroCuerpo: `845`
- salida: `360`
- muestreo: `388`
- imagenAsociacion: `151`
- imagenUUID: `222f72c2-18f0-41b3-b944-9a268af67685`
- videoAsociacion: `152`
- videoUUID: `9ecd1bb1-bca3-46fb-a04d-9f7e183c19b5`
- evidenciaAsociacion: `153`
- evidenciaUUID: `8aa65161-e9b7-4974-ab31-468a8be13a35`

SHA-256 del PNG de demostración: `9631f27cc96e5414416a3745c13036ef97c1522ff2e27e7e2492d23b8b3c1e6a`.

No se guardaron tokens ni contraseñas de esos técnicos en la documentación. Los datos de etapas anteriores y los volúmenes existentes no se eliminaron. Los contenedores quedan activos.

## Reproducir compilación y pruebas

Desde la raíz:

```powershell
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml verify -B -ntp
.\file-service\mvnw.cmd -f file-service/pom.xml verify -B -ntp
# Alternativa de compilación y pruebas sin MySQL para ambos módulos:
.\backend-admin\mvnw.cmd -f pom.xml verify -B -ntp
```

Para integración usar una base dedicada y ajustar puerto/usuario/base; el proceso Spring no carga automáticamente .env:

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/agua?connectionTimeZone=UTC'
$env:DB_USERNAME = 'agua_app'
$taskPassword = Read-Host 'Contraseña MySQL de pruebas' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $taskPassword).Password
$env:BOOTSTRAP_ADMIN_ENABLED = 'false'
$env:FILE_SERVICE_ENABLED = 'false'
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml -Pmysql-it verify -B -ntp
Remove-Item Env:DB_PASSWORD
```

La integración nueva utiliza su doble explícito del puerto y no requiere que file-service esté iniciado. Su cliente HTTP se prueba adicionalmente con servidor local. Para verificar ambos servicios reales utilizar Compose y la colección HTTP.

## Docker y cargas manuales

Completar .env a partir de .env.example sin sobrescribir secretos existentes. FILE_SERVICE_KEY debe ser aleatoria, mínimo 32 caracteres y distinta de JWT_SECRET. Mantener las credenciales MySQL del volumen existente.

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -f infrastructure/compose.yaml up -d --build
docker compose --env-file .env -f infrastructure/compose.yaml ps
docker compose --env-file .env -f infrastructure/compose.yaml logs --tail 100 backend-admin file-service
```

Obtener JWT mediante POST /api/auth/login, preparar los IDs y seguir [archivos.http](http/archivos.http). Ejemplos PowerShell/curl con variables locales, sin guardar secretos en archivos HTTP:

```powershell
$taskBaseUrl = 'http://localhost:8080'
$taskAdminEmail = Read-Host 'Correo del administrador'
$taskAdminPassword = Read-Host 'Contraseña' -AsSecureString
$taskLogin = @{ email=$taskAdminEmail; password=[System.Net.NetworkCredential]::new('', $taskAdminPassword).Password } | ConvertTo-Json
$taskSession = Invoke-RestMethod -Method Post -Uri "$taskBaseUrl/api/auth/login" -ContentType 'application/json' -Body $taskLogin
$taskToken = $taskSession.accessToken
$taskCuerpoId = 1 # Sustituir por un cuerpo existente
$taskArchivo = curl.exe --fail-with-body -sS -H "Authorization: Bearer $taskToken" -F 'file=@file-service/src/test/resources/media/agua.png;type=image/png' "$taskBaseUrl/api/cuerpos-agua/$taskCuerpoId/archivos" | ConvertFrom-Json
New-Item -ItemType Directory -Force tmp | Out-Null
curl.exe --fail-with-body -H "Authorization: Bearer $taskToken" "$taskBaseUrl/api/cuerpos-agua/$taskCuerpoId/archivos/$($taskArchivo.id)/contenido?descargar=true" -o tmp/descarga.png
Get-FileHash tmp/descarga.png -Algorithm SHA256
```

Para evidencia usar el JWT del técnico propietario y cambiar la ruta a `/api/tecnico/muestreos/{id}/archivos`, con muestreo BORRADOR/OBSERVADO.

Reconstrucción independiente y prueba de persistencia:

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml up -d --no-deps --build --force-recreate file-service
docker compose --env-file .env -f infrastructure/compose.yaml exec file-service curl --fail http://127.0.0.1:8081/actuator/health
# Repetir descarga y Get-FileHash del mismo archivo; deben conservarse bytes y asociación.
```

No hay URL de file-service publicada al host. Su ejecución independiente fuera de Docker requiere FILE_SERVICE_KEY y FILE_STORAGE_PATH escribible, y su propio `mvnw spring-boot:run`; en ese caso configurar el backend con FILE_SERVICE_ENABLED=true y FILE_SERVICE_URL del proceso local.

Para usar los contenedores de esta ejecución, sustituir --env-file .env por --env-file tmp/auth.env y añadir -p agua-stage2-verificacion. Mantener ese nombre para reutilizar sus volúmenes. Nunca ejecutar down -v.

SQL diagnóstico dentro del MySQL administrativo:

```sql
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT id, recurso, recurso_id, estado, intentos, proximo_intento
FROM operaciones_archivo ORDER BY creado_en DESC;
SELECT id, archivo_externo_id, gestionado, cuerpo_agua_id, muestreo_id FROM archivos;
SELECT * FROM imagenes_principales_cuerpo;
```

## Decisiones y límites

Metadatos propios JSON + binario se publican mediante renombrado atómico en un único volumen, con un escritor local. Las asociaciones y la cola persistente pertenecen a MySQL del backend. La imagen principal tiene integridad referencial local. La comunicación no comparte JWT, rutas físicas, tablas ni FK entre servicios.

Se preservaron las referencias históricas como gestionado=false y se impidió que los PUT anteriores retiren/cambien archivos gestionados sin compensación. Se corrigió la representación del UUID en la consulta nativa VARCHAR y se validaron los estados de la operación con lectura actual bajo bloqueo.

La consistencia es eventual, no un commit distribuido. Una caída puede dejar bytes privados con trabajo de retirada pendiente; el recuperador necesita que servicio/almacenamiento vuelvan a estar disponibles. Las marcas de cancelación previenen publicación tardía. No se garantiza recuperación ante pérdida física del volumen; [arquitectura y límites completos](arquitectura/microservicio-archivos.md).

No quedan errores funcionales conocidos ni pruebas finales fallidas. Persisten avisos de Mockito/agente de Java 21 y del repositorio Maven externo configurado globalmente; no impidieron los builds. No se cambió la configuración global de Maven. No se implementaron frontend, portal público, publicaciones, reportes, proveedor externo, Nginx, SSL ni CI/CD, ni se efectuaron pruebas de carga/replicación horizontal.

[Inventario de archivos creados/modificados](archivos-etapa-file-service.md).
