# Verificación de autenticación y usuarios

Fecha: 2026-11-29. JDK 21.0.11, Spring Boot 4.2.0, JUnit 5.14.5 y MySQL 8.4.13.

## Resultados ejecutados

| Comprobación | Resultado |
| --- | --- |
| Pruebas anteriores antes de modificar | 44 unitarias aprobadas |
| Pruebas unitarias finales del backend | 61 ejecutadas; sin fallos, errores u omisiones |
| Integración MySQL final | 18 ejecutadas; sin fallos, errores u omisiones |
| Integración anterior | 8 conservadas y aprobadas, adaptadas para V4 y clave efímera de pruebas |
| Integración HTTP nueva | 10 pruebas con MockMvc y cadena real de Spring Security sobre MySQL |
| Reactor Maven limpio | Ambos servicios compilados; test existente de file-service aprobado |
| Docker Compose | Configuración validada, imagen reconstruida y ambos servicios arrancados |
| Login HTTP real en Docker | 200, token Bearer con expiresIn=3600 |
| Perfil y listado administrativos en Docker | 200 con el token emitido |
| Listado anónimo en Docker | 401 |
| Flyway | V1-V4 con success=1; V1-V3 sin cambios de contenido |
| Hibernate | Esquema validado y EntityManagerFactory iniciada |
| Contraseña del bootstrap de verificación | Prefijo BCrypt $2a$12$, sin exponer el hash completo ni la contraseña |
| Frontends y file-service | Fuentes/configuraciones sin cambios por comparación de hashes |

Las 10 pruebas HTTP verifican: contrato de login (incluido correo con espacios exteriores y mayúsculas), anonimato denegado, errores uniformes, usuarios inactivos, perfil propio del técnico, prohibición de gestión/escalada por técnicos, creación/listado/consulta administrativa, duplicados 409, edición de contraseña con revocación del token previo, baja/reactivación sin resucitar tokens, validación de rol PUBLICO y Unicode, expiración y rutas públicas reservadas de solo lectura. Una prueba adicional dentro de ese total comprueba la actualización real de PBKDF2 a BCrypt tras el login.

Las pruebas unitarias incluyen límites previos del dominio, BCrypt/PBKDF2, rechazo de truncamiento a 72 bytes, migración de credenciales, versiones de seguridad, claims JWT, firma alterada, issuer/audience, expiración y autoridades basadas en la base de datos. Los contextos y claves de prueba se generan programáticamente; no se introduce SpringExtension/JUnit 6.

## Ejecución

Se ejecutó el reactor con `-Pmysql-it clean verify`, y después la verificación completa del backend con `-Pmysql-it verify` tras ajustar la normalización de correo en los DTO. Los reportes finales están en `backend-admin/target/surefire-reports` y `backend-admin/target/failsafe-reports`. La compilación Docker omite ejecutar pruebas; sus resultados se reportan por separado.

Para el arranque real se reutilizó exclusivamente el stack aislado `agua-stage2-verificacion` de la etapa anterior, puertos 33316 y 18088. Se verificó la actualización sobre el esquema existente y el bootstrap optativo en una tabla sin usuarios. Las credenciales aleatorias de verificación y el secreto se guardan solo en temporales ignorados, nunca en fuentes ni ejemplos versionados.

No quedan errores pendientes de compilación, pruebas, migraciones o arranque en el entorno verificado. Continúan las advertencias no bloqueantes de metadatos adicionales de Flyway y del agente Mockito en Java 21 ya observadas en la etapa anterior.

## Alcance

No se crearon endpoints de salidas, muestreos, localidades, publicaciones ni reportes. Sus permisos están documentados y las rutas no autorizadas se deniegan por defecto. GET del espacio público está reservado pero aún sin controladores de contenido. No se implementaron frontend, refresh tokens, recuperación de contraseña, proxy/TLS ni CI/CD.

Comandos y configuración: [README](../README.md), [autenticación](seguridad/autenticacion.md), [decisiones de seguridad](arquitectura/seguridad.md).

Al finalizar se detuvo únicamente el stack aislado de verificación, conservando su volumen persistente. No se modificaron los demás contenedores del equipo.
