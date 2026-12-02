# Verificación de salidas de campo

Fecha: 29 de noviembre de 2026. Entorno: Windows/PowerShell, Java 21, Spring Boot 4.2.0 existente, Maven Wrapper y Docker Desktop con MySQL 8.4.13.

## Resultados ejecutados

| Comprobación | Resultado |
|---|---|
| Baseline antes de cambiar código | 82 pruebas unitarias del backend, sin fallos |
| Backend `-Pmysql-it verify` | 119 unitarias y 41 integradas, sin fallos ni omitidas |
| Nuevas pruebas unitarias | 37: dominio/estados (19) y aplicación/Mockito (18) |
| Nuevas pruebas HTTP/MySQL | 10: JWT real, endpoints, persistencia y restricciones |
| `file-service verify` | Compilación y 1 prueba, sin fallos |
| Docker Compose config | Válido, exit code 0 |
| Docker multistage y arranque | Backend y MySQL levantados; MySQL healthy |
| Conexión y esquema | Spring conectado a MySQL; Hibernate ddl-auto=validate completado |
| Flyway | V1–V6 exitosas; V6 aplicada sobre el volumen existente con datos V5 |
| Tablas y triggers | 13 tablas de negocio + flyway_schema_history; 17 triggers |
| HTTP contra Docker | 37 peticiones verificadas, incluidas las 2 eliminaciones de salidas de prueba |

Las 41 pruebas integradas incluyen las 31 anteriores. Las pruebas integradas usan una transacción por prueba y rollback. Los contextos se inician sin SpringExtension, conservando JUnit 5. Las peticiones MockMvc atraviesan la cadena real de Spring Security y usan JWT obtenido mediante login.

La prueba Docker inició sesión como administrador, creó dos técnicos por REST, inició sesión como cada técnico, registró geografía y dos cuerpos de agua, y programó dos salidas con asignaciones diferentes. Ambos técnicos solo obtuvieron su salida; consultar la ajena produjo 404. Las mutaciones del técnico produjeron 403 y el acceso anónimo 401. Se comprobaron filtros por departamento/municipio/comunidad/cuerpo/técnico/estado/fechas, paginación, edición administrativa y transiciones; reapertura produjo 409.

Se insertó además un fixture histórico en V5 con estado EN_CURSO, un técnico, un cuerpo y un muestreo. V6 lo convirtió a EN_PROGRESO conservando sus IDs y asociaciones (1/1/1). El cierre posterior mediante PATCH funcionó y conservó todo el plan; PUT y DELETE devolvieron 409. El fixture se eliminó después mediante sus IDs concretos y en orden de dependencias. Los demás fixtures de la prueba Docker también fueron eliminados; se conservó el administrador y el volumen, sin tocar datos ajenos.

Los tests HTTP también verifican asignaciones duplicadas/inexistentes/inactivas, rol incorrecto, fechas inválidas, filtros geográficos contradictorios, conteos sin duplicados, orden permitido, reasignación con revocación de acceso, historial con técnico inactivo y preservación del creador al editar otro administrador. FINALIZADA y CANCELADA rechazan muestreos mediante el caso interno existente y mediante SQL directo, comprobando el mensaje del trigger. No se creó ningún endpoint de muestreos para estas pruebas.

## Reproducir

Desde la raíz, sin base de datos:

```powershell
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml verify -B -ntp
.\file-service\mvnw.cmd -f file-service/pom.xml verify -B -ntp
```

Para Docker, completar `.env` a partir de `.env.example` con secretos locales y las variables indicadas en README. No sobrescribir un `.env` existente. Si la base está vacía, configurar el bootstrap del primer administrador; no se crea una cuenta predeterminada.

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -f infrastructure/compose.yaml up -d --build
docker compose --env-file .env -f infrastructure/compose.yaml ps
docker compose --env-file .env -f infrastructure/compose.yaml logs --tail 100 backend-admin
```

Para repetir integración, usar una base MySQL dedicada. El backend y las pruebas NO deben apuntar a datos compartidos durante verificaciones. Ajustar puerto, usuario y base:

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/agua?connectionTimeZone=UTC'
$env:DB_USERNAME = 'agua_app'
$taskPassword = Read-Host 'Contraseña MySQL de pruebas' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $taskPassword).Password
$env:BOOTSTRAP_ADMIN_ENABLED = 'false'
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml -Pmysql-it verify -B -ntp
Remove-Item Env:DB_PASSWORD
```

Flyway valida/aplica migraciones al iniciar el contexto de pruebas; no requiere un plugin Maven adicional ni comandos repair/clean. Los secretos JWT de los contextos de prueba se generan localmente y no se versionan.

Para consultar esquema y versiones:

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml exec mysql mysql -uagua_app -p agua
```

```sql
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
SHOW TABLES;
SHOW TRIGGERS;
SHOW CREATE TABLE salidas_campo;
```

Para repetir la verificación manual de permisos, usar [peticiones HTTP](http/salidas-campo.http): obtener dos tokens mediante login, crear salidas asignadas a técnicos distintos y configurar salidaId/salidaAjenaId según cada sesión. Deben obtenerse 200 para la propia y 404 para la ajena. Ver [contrato REST](api/salidas-campo.md) para los filtros y errores.

Esta ejecución utilizó el proyecto aislado existente `agua-stage2-verificacion`, `tmp/auth.env`, MySQL en 33316 y backend en 18088. Los secretos/logs/fixtures permanecen bajo tmp ignorado por Git. Los comandos con `.env` usan los puertos configurados allí, 3306/8080 por defecto. No se eliminaron volúmenes. Al finalizar, ambos contenedores de verificación permanecen activos y MySQL está healthy.

## Decisiones y pendientes

- Se reutilizaron tablas, dominio, mapper y repositorio; no se duplicaron modelos. Ocho interfaces de casos de uso comparten un servicio transaccional. Dominio Java puro; JPA y DTO separados.
- Estado separado del reemplazo de plan para permitir completar una salida con muestreos sin evadir su inmutabilidad. No hay reapertura. Con cero muestreos se permite eliminar una salida terminal.
- Identidad del JWT, roles y estado activo se comprueban en seguridad/aplicación; pertenencia se restringe en consulta y dominio. 404 uniforme para recurso técnico ajeno/inexistente.
- Filtros por intersección inclusiva de fechas y EXISTS correlacionados, carga por lotes y desempate por ID; no se multiplican resultados por relaciones N:M.
- Auditoría UTC, responsable original inmutable y hasta 100 asignaciones de cada tipo por petición. Usuarios inactivos siguen presentes como historial; nuevas asignaciones requieren activos.
- V6 migra EN_CURSO a EN_PROGRESO y añade auditoría sin modificar V1–V5. Las fechas históricas no conocidas se rellenan con el instante de migración. El alias Java obsoleto conserva usos internos previos; JSON solo admite los cuatro estados actuales.

No quedan errores funcionales conocidos de esta etapa. El entorno Maven mostró un aviso 401 de un repositorio externo configurado globalmente, sin impedir las compilaciones; Mockito muestra el aviso de carga dinámica del agente en Java 21. No se modificó la configuración global del equipo.

Los frontends, file-service, Compose/Dockerfile, POM y workflows se conservaron; se compararon hashes contra el inventario inicial. No se implementaron interfaces, endpoints de muestreo/análisis, archivos, publicaciones, reportes, Nginx, SSL ni CI/CD. Las verificaciones aquí descritas no incluyen pruebas de carga ni un análisis de concurrencia exhaustivo.
