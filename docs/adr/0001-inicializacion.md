# ADR 0001: estructura y límites de la inicialización

Estado: aceptado para la inicialización; detalles del dominio provisionales.

## Contexto

Proyecto universitario de control de calidad de agua. Se requiere lenguaje tipado en backend, microservicios, base relacional, pruebas de backend y una futura infraestructura con proxy, balanceador y persistencia. Se eligen las tecnologías indicadas por el equipo sin implementar todavía funcionalidades.

## Decisiones y consecuencias

1. **Monorepo** con dos servicios Java y dos aplicaciones React. Facilita coordinar cambios y documentación. Cada proyecto conserva su build independiente; npm workspaces y un reactor Maven permiten verificación conjunta. No se crea un repositorio remoto ni se hacen commits.
2. **Java 21 y Spring Boot 4.2.0** con Maven Wrapper. Las versiones Java y Boot quedan explícitas. Spring Initializr generó `4.2.0.RELEASE`, que no existe con ese sufijo en Maven Central; se normalizó a la versión publicada `4.2.0`. Solo se incluyen web MVC, validación y dependencias de pruebas del generador. No se introduce JPA, JDBC ni seguridad para evitar configuración prematura.
3. **Arquitectura hexagonal modular** dentro de `backend-admin`; `file-service` es un servicio independiente. Los límites por negocio evitan un microservicio por tabla. Separar archivos permite gestionar su almacenamiento y ciclo de vida. No se añaden CQRS, colas ni descubrimiento de servicios.
4. **React + TypeScript con Vite** para ambas interfaces. Dos builds separados permiten separar el portal público del panel. Se usa un lockfile npm en la raíz. No hay llamadas a API, router ni autenticación en las pantallas iniciales.
5. **MySQL relacional** como persistencia prevista del backend principal. Compose solo define la dependencia local, con volumen y puerto ligado a localhost. El modelo preliminar no implica migraciones ni conexión desde Spring en esta etapa.
6. **Nginx y Docker Compose** como infraestructura objetivo. Se documentan gateway, balanceador y dos réplicas públicas. La plantilla de Nginx es ilustrativa: faltan imágenes de aplicaciones, dominios y TLS. No se crean certificados, Dockerfiles de aplicaciones ni un despliegue completo durante esta inicialización.
7. **Configuración sin secretos**. `.env.example` deja contraseñas vacías; Compose exige completarlas. `.env`, claves, datos locales y salidas de compilación están ignorados. El prefijo `VITE_` representa información pública del navegador.
8. **Sin CI/CD activo**. `.github/workflows` contiene documentación. Las verificaciones son manuales y reproducibles; no hay credenciales de GitHub ni runners configurados.

## Decisiones pendientes

- Contratos REST y control de acceso, incluida publicación de multimedia.
- Detalle de la publicación y correcciones históricas.
- Cardinalidades definitivas de análisis por muestreo y cuerpos compartidos entre comunidades.
- Límites NTU sin solapamientos; alcance de pH, temperatura y oxígeno disuelto.
- Dominios, certificados válidos y construcción de imágenes en otra fase.

## Referencias

- Enunciado local: `Analisis de agua.pdf`, páginas 1 a 4.
- [Spring Initializr](https://start.spring.io/).
- [Maven Central: Spring Boot parent](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/4.2.0/).
- [Generación oficial con Vite](https://vite.dev/guide/).
