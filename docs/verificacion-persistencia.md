# Verificación de dominio y persistencia

Fecha: 2026-11-29. Entorno: Windows/PowerShell, JDK 21.0.11, Docker Desktop con motor Linux y MySQL 8.4.13 (imagen `mysql:8.4`).

## Comprobaciones ejecutadas

| Comprobación | Resultado observado |
| --- | --- |
| Compilación Maven del backend | Correcta; JAR ejecutable generado |
| Pruebas unitarias del backend | 44 ejecutadas, 0 fallos, 0 errores, 0 omitidas |
| Perfil `mysql-it` contra MySQL real | 8 pruebas ejecutadas, 0 fallos, 0 errores, 0 omitidas |
| Reactor Maven completo | backend-admin y file-service compilados; prueba de contexto existente de file-service aprobada |
| `docker compose config --quiet` | Configuración válida con valores locales de verificación |
| Imagen multistage Java 21 | Construida correctamente con el wrapper; runtime sin privilegios |
| MySQL y backend levantados | MySQL saludable y backend con Tomcat iniciado en puerto interno 8080 |
| Flyway | Versiones 1, 2 y 3 aplicadas y validadas, `success=1` |
| Hibernate `validate` | EntityManagerFactory inicializada sin diferencias de esquema |
| Inspección `information_schema` | 13 tablas de negocio, historial Flyway, vista pública y 9 triggers |
| Lectura/escritura JPA | Usuarios, localidades, cuerpos, salida, muestreo, análisis, archivos y publicación comprobados |
| Integridad SQL | Unicidad de correo, hashes, roles, fechas, coordenadas, asignaciones, propietario de archivos y 1:1 comprobados |
| Publicación | Borrador excluido, publicación con ambos análisis incluida y publicación incompleta rechazada |
| Fórmulas SQL/Java | Caudal y clasificación en límites NTU coincidentes |
| Persistencia del volumen | Dato de prueba conservado tras `down` sin `-v`, reconstrucción y nueva creación de contenedores; dato retirado después |
| Frontends y file-service | Hashes de fuentes/configuraciones sin cambios respecto al inicio |

Las pruebas integradas inician Spring programáticamente con JUnit 5 y revierten sus filas; no requieren H2 ni Testcontainers. El perfil normal de pruebas unitarias no necesita MySQL.

Se usó un proyecto Compose aislado `agua-stage2-verificacion`, puerto MySQL 33316 y backend 18088 porque los puertos habituales ya estaban ocupados. No se modificaron los otros stacks del equipo. La petición HTTP a `/` devolvió 404, esperado al no implementar controladores REST. El dato de comprobación del volumen no forma parte de una migración ni de los datos iniciales del sistema.

## Incidencias corregidas durante la verificación

- SpringExtension 7.1 requirió una API de JUnit 6. Se mantuvieron Spring Boot existente y JUnit 5 solicitado, con arranque programático de Spring y rollback explícito en las pruebas MySQL.
- MySQL con binlog rechazó crear triggers usando la cuenta de aplicación. Compose local ahora desactiva binlog, sin conceder SUPER al backend. La fila fallida se retiró únicamente en la base temporal de verificación antes de reejecutar la migración; no se introduce reparación automática en la aplicación.
- Una red exclusivamente `internal` no publicó los puertos hacia Windows. Se conservó la red interna de servicios y se añadió el puente para acceso local.

No quedan errores pendientes de compilación, pruebas, migraciones ni arranque en el entorno verificado. Maven emitió advertencias no bloqueantes por metadatos de repositorios adicionales de Flyway y Mockito por su agente dinámico en Java 21; las dependencias necesarias se resolvieron y los tests finalizaron correctamente.

## Reproducción

Consultar los comandos completos y la configuración de credenciales en el [README](../README.md). Resumen:

```powershell
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml verify -B -ntp
docker compose --env-file .env -f infrastructure/compose.yaml config --quiet
docker compose --env-file .env -f infrastructure/compose.yaml up -d --build
# Con DB_URL, DB_USERNAME y DB_PASSWORD exportadas hacia una base dedicada:
.\backend-admin\mvnw.cmd -f backend-admin/pom.xml -Pmysql-it clean verify -B -ntp
```

La verificación final también ejecutó el reactor completo con `-Pmysql-it clean verify`: 44 tests unitarios y 8 de integración del backend, más 1 test del file-service existente, sin fallos, errores ni omisiones. Al finalizar se detuvo únicamente el stack aislado de verificación con `down`, conservando su volumen.

Los reportes de las pruebas quedan en `backend-admin/target/surefire-reports` y `backend-admin/target/failsafe-reports`; no se versionan. No se implementó ni se afirma haber probado login, JWT, endpoints de negocio, interfaces nuevas, proxy/TLS, CI/CD ni parámetros de análisis excluidos.
