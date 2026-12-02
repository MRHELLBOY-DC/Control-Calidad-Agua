# Verificación de localidades y cuerpos de agua

Fecha: 2026-11-29. Entorno: Windows/PowerShell, Java 21.0.11, Spring Boot 4.2.0, JUnit 5 y MySQL 8.4.13.

## Resultados ejecutados

| Comprobación | Resultado |
| --- | --- |
| Baseline antes de modificar | 61 pruebas unitarias aprobadas |
| Pruebas unitarias finales del backend | 82 ejecutadas; 0 fallos, errores u omisiones |
| Pruebas de integración finales | 31 ejecutadas; 0 fallos, errores u omisiones |
| Casos nuevos de integración de catálogos | 13 sobre controladores, JWT real, JPA y MySQL |
| Compilación limpia del monorepo | backend-admin y file-service correctos; test existente de file-service aprobado |
| Docker Compose | Configuración validada y backend reconstruido con imagen multistage |
| Flyway | V1-V5 aplicadas con success=1; V1-V4 conservadas sin editar |
| Hibernate | Validación del esquema correcta |
| Esquema | 13 tablas de negocio y 17 triggers, sin tablas territoriales duplicadas |
| HTTP real en Docker | Jerarquía y cuerpo con galería creados con 201 |
| Nombres con acentos y mayúsculas | Duplicado 409 y búsqueda parcial correcta |
| Actualización y filtros | 200; combinación de los cinco filtros comprobada |
| Galería omitida y vacía | Omitir conserva referencias; [] las desvincula |
| Atomicidad real | Crear un cuerpo con archivo ocupado responde 409 y no deja el cuerpo insertado |
| Acceso anónimo | 401 para catálogos administrativos |
| Fuentes de frontends y file-service | Hashes sin cambios respecto al inicio |

El reactor se verificó con `-Pmysql-it clean verify`. El total es 113 pruebas del backend (82 unitarias + 31 integradas), más 1 de file-service. Los reportes quedan en target/surefire-reports y target/failsafe-reports, fuera del control de versiones.

## Cobertura nueva

- Normalización de espacios ASCII/Unicode y nombres NFC; validación de longitud y nombres vacíos.
- Unicidad territorial por ámbito, incluidas ediciones y cambios de padre.
- Referencias a padres existentes, recursos ausentes y ausencia de upsert accidental.
- Búsquedas parciales con espacios, mayúsculas, acentos y caracteres literales %, _ y !.
- Listados paginados y equivalencia de rutas planas/anidadas.
- Filtros combinados por departamento, municipio, comunidad, nombre y tipo.
- Coordenadas, enums, MIME, referencias repetidas, fechas y conservación del constructor de dominio anterior.
- Carga, conservación y reemplazo de galerías; exclusividad del propietario y limpieza de caché JPA tras desvincular.
- Acceso denegado a técnicos y visitantes en los cuatro catálogos.
- Normalización y unicidad también mediante SQL directo.

## Incidencias corregidas en las pruebas

El helper MockMvc codificaba por segunda vez consultas que ya contenían escapes de URL. Se corrigió usando URI explícita. También se detectaron literales Unicode dañados por lecturas con la codificación predeterminada de Windows: se corrigieron en las pruebas nuevas y en dos pruebas de autenticación anteriores, usando UTF-8 explícito. Esto permitió verificar realmente los casos con acentos y los límites de bytes de BCrypt. No se cambiaron los algoritmos ni el flujo de autenticación.

No quedan errores pendientes en compilación, pruebas, migraciones o arranque del entorno verificado. Persisten las advertencias no bloqueantes de metadatos adicionales de Flyway y agente Mockito en Java 21 observadas en las etapas anteriores.

## Verificación Docker

Se utilizó únicamente el stack aislado `agua-stage2-verificacion`, con MySQL en 33316 y backend en 18088, conservando su volumen y las credenciales locales de verificación. Se comprobó el login existente antes de ejecutar las operaciones nuevas. Las filas de comprobación HTTP se eliminaron por sus IDs exclusivamente en ese stack; las pruebas integradas usan rollback. No se modificaron otros contenedores ni bases del equipo.

Los archivos multimedia se verificaron como referencias y metadatos; no se implementó ni se afirma haber probado una subida física a file-service. La migración V5 ejecutó correctamente el preflight con los datos del stack. El escenario de una base antigua con colisiones requiere resolución explícita según las instrucciones de arquitectura; no se fusionan registros automáticamente.

Comandos y contratos: [README](../README.md), [API](api/localidades-y-cuerpos-agua.md) y [arquitectura](arquitectura/localidades-y-cuerpos-agua.md).

Al finalizar se detuvo únicamente el stack aislado de verificación mediante down, sin eliminar su volumen persistente.
