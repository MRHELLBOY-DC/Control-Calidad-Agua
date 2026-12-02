# Verificación de publicaciones y consultas

Ejecutada el 29 de noviembre de 2026 en Windows, Java21, Maven Wrapper, MySQL8.4 y Docker. Se reutilizó el proyecto Docker agua-stage2-verificacion y sus volúmenes existentes, sin down -v ni borrado de registros anteriores.

| Verificación ejecutada | Resultado |
|---|---|
| backend-admin clean verify -Pmysql-it | BUILD SUCCESS: 219 unitarias y 66 integración MySQL, cero fallos/errores/omitidas |
| file-service verify | BUILD SUCCESS: 34 pruebas, cero fallos/errores/omitidas |
| Compose config --quiet | Válido |
| Compose build backend-admin y up de los tres servicios | Construcción y arranque correctos |
| Flyway | V1–V9 success=1; validación Hibernate correcta |
| Esquema consultado en MySQL | 18 tablas de negocio + Flyway, 37 triggers, dos vistas |
| Script HTTP reproducible | 75 peticiones verificadas; también se ejecutó una primera pasada de 75 |
| Red file-service | Sin puerto publicado al host |

Se verificaron login administrativo/técnico, dos técnicos, territorio, dos cuerpos y una salida con relaciones N:M. Se registraron tres muestreos (1,50.1 y0 NTU), Q=6 m³/s; los tres se enviaron a revisión y aprobaron, pero solo dos se publicaron. Publicar el más reciente primero y el antiguo después confirmó que el estado usa fecha de muestreo, no de publicación. Se verificaron promedios y conteos sin duplicación, filtros temporales/territoriales, cuerpos sin datos con promedio null, todas las rutas de reportes y aislamiento del dashboard técnico.

Se cargaron PNG/MP4 generales y WEBM como evidencia mediante file-service real. Antes de habilitar visibilidad, la imagen principal no aparece públicamente. Después se comprobaron bytes de descarga y respuesta206 Range de ambos videos. Evidencia ajena devuelve404; al retirar publicación su evidencia y detalle público devuelven404 y el cuerpo recupera el análisis anterior. Republicar conserva ID y restaura visibilidad. Escrituras públicas devuelven401 sin JWT y403 con JWT; técnicos no acceden a reportes ni publican. El detalle público no incluye usuarios, UUID, observaciones privadas ni referencias de almacenamiento.

Las ocho pruebas de integración nuevas también verifican OpenAPI habilitado con acceso administrativo, denegación a técnicos/anónimos y contratos públicos. En Docker permanece deshabilitado por defecto. Los tests usan un doble remoto para casos de lectura multimedia; la prueba HTTP adicional usa almacenamiento y comunicación REST reales.

Se corrigieron durante la verificación un import transaccional faltante y una prueba antigua con filtro global que contaba demostraciones de etapas anteriores. Esa prueba ahora limita su propia salida, conservando datos y validez del filtro. El clasificador de contenido informativo permite comparaciones como NTU < 5 mientras rechaza HTML. La ejecución final de ambas suites terminó sin errores. No hay errores pendientes detectados.

## Datos conservados

Última ejecución: tecnico1=2046, tecnico2=2047, departamento=1226, municipio=1224, comunidad=1224, cuerpo=1211, sinMuestreos=1212, salida=490, muestreo0=523, muestreo1=524, muestreo2=525, publicacion1=42, publicacion0=43, imagen=211, video=212, evidencia=213.

Ambas publicaciones de demostración se retiraron al terminar para no dejar análisis de prueba visibles. Sus muestreos quedan APROBADO; la salida FINALIZADA y los archivos/historial se conservan. Se pueden republicar los IDs indicados desde una sesión administrativa. Las galerías generales de prueba conservan su autorización explícita. No se escriben contraseñas ni tokens en informes.

## Reproducción

Desde la raíz, copie .env.example a .env y defina secretos locales propios. Para el script HTTP habilite BOOTSTRAP_ADMIN_ENABLED y configure BOOTSTRAP_ADMIN_EMAIL/BOOTSTRAP_ADMIN_PASSWORD de prueba; si ya existe el usuario, su contraseña debe coincidir. No cambie de nombre un proyecto Docker existente si quiere reutilizar sus volúmenes.

```powershell
# Compila ambos servicios y ejecuta pruebas sin MySQL:
.\backend-admin\mvnw.cmd -f pom.xml verify -B -ntp

# Instancia de verificación: use siempre el mismo nombre de proyecto.
docker compose --env-file .env -p agua-verificacion -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -p agua-verificacion -f infrastructure/compose.yaml up -d --build

# Crea demostraciones, comprueba 75 solicitudes y conserva historial.
# Cambie URL si BACKEND_ADMIN_PORT usa otro puerto.
python -X utf8 infrastructure/scripts/verificar-publicaciones.py --env-file .env --base-url http://127.0.0.1:8080 --project-name agua-verificacion
```

El script escribe únicamente IDs/resultados en tmp/publicaciones-smoke-ids.json y tmp/publicaciones-http-resultados.json (ignorados por Git). Requiere Python3 estándar, Docker y las muestras multimedia incluidas en file-service/src/test/resources/media. Cada ejecución crea datos nuevos, conserva los anteriores y retira sus propias publicaciones al finalizar. En caso de interrupción revise los IDs guardados; no elimina ni revierte demostraciones automáticamente.

Para repetir integración MySQL, detener el backend evita que su trabajador de compensaciones interfiera con los dobles de pruebas. Con MySQL iniciado:

```powershell
docker compose --env-file .env -p agua-verificacion -f infrastructure/compose.yaml stop backend-admin
$env:DB_URL='jdbc:mysql://localhost:3306/agua?connectionTimeZone=UTC'
# Sustituya puerto/base/usuario por los de su .env; no guardar secretos en Git.
$env:DB_USERNAME='agua_app'
$env:DB_PASSWORD='<contraseña local de MySQL>'
$env:BOOTSTRAP_ADMIN_ENABLED='false'
$env:FILE_SERVICE_ENABLED='false'
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml clean verify -Pmysql-it -B -ntp
docker compose --env-file .env -p agua-verificacion -f infrastructure/compose.yaml up -d backend-admin
```

Para esta ejecución se usaron los puertos18088/33316 y tmp/auth.env local ignorado. Los logs finales locales son tmp/publicaciones-final.log, tmp/publicaciones-files.log, tmp/publicaciones-build.log y tmp/publicaciones-smoke-repro.log. El [archivo HTTP](http/publicaciones-y-consultas.http) permite repetir operaciones individualmente. [Inventario completo](archivos-etapa-publicaciones.md).

Límites: no se midió carga masiva ni se certifica rendimiento a escala de producción. Revocar visibilidad no recupera bytes entregados previamente. Los textos son planos; la clasificación de turbidez es provisional y no certifica potabilidad. No se implementaron interfaces frontend ni componentes fuera de esta etapa.
