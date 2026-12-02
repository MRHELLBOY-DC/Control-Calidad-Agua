# Verificación de la inicialización

Verificación realizada el 2026-11-29 en Windows / PowerShell, con JDK 21.0.11, Node.js 24.19.0 y npm 11.17.0.

| Comando desde la raíz | Resultado |
| --- | --- |
| `npm.cmd ci` | Instalación reproducible desde el lockfile; auditoría de instalación sin vulnerabilidades reportadas |
| `.\backend-admin\mvnw.cmd -f pom.xml verify -B -ntp` | Ambos servicios compilados y empaquetados; una prueba de carga de contexto por servicio |
| `npm.cmd run build` | Comprobación TypeScript y build Vite de ambos frontends correctos |
| `npm.cmd run lint` | Ambos frontends sin errores |
| `docker compose -f infrastructure/compose.yaml config --quiet` | Modelo Compose válido usando valores temporales de validación en variables del proceso |

La validación de Compose no levantó contenedores, no probó MySQL y no escribió contraseñas en archivos. La plantilla Nginx es documental y no se validó como despliegue operativo. Los tests de Spring verifican el contexto inicial; no son pruebas de negocio ni de conexión a la base de datos. No se implementaron funcionalidades para probar en esta etapa.

Los JAR resultantes quedan en `backend-admin/target/` y `file-service/target/`; los bundles web en cada `dist/`. Estas salidas y las dependencias instaladas se excluyen del control de versiones.
