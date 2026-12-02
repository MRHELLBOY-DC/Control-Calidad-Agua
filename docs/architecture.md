> Arquitectura: actualización de persistencia: consultar la [documentación implementada](arquitectura/base-de-datos.md). El texto inferior conserva el diseño de la inicialización.

# Arquitectura inicial

## Componentes y dependencias previstas

```mermaid
flowchart TD
  Browser[Navegador] --> Gateway[Nginx: proxy inverso y TLS futuro]
  Gateway --> LB[Balanceador Nginx]
  LB --> PublicA[Frontend público A]
  LB --> PublicB[Frontend público B]
  Gateway --> Admin[Frontend administrativo]
  Gateway --> API[backend-admin: API administrativa y pública]
  Gateway --> Files[file-service: API de archivos]
  API --> DB[(MySQL: volumen persistente)]
  Files --> Storage[(Volumen multimedia)]
```

Este diagrama describe el destino, no un despliegue disponible. Los frontends ejecutados en el navegador accederán a las rutas de API y archivos del gateway. Dos réplicas públicas proceden de una misma imagen. La plantilla Nginx combina proxy y balanceo para ilustrar rutas; el despliegue final separará ambos componentes para reproducir el diagrama del enunciado. Las rutas `/admin/`, `/api/` y `/files/` son propuestas, aún sin contrato de endpoints ni configuración del frontend para subrutas.

## Organización del backend

`backend-admin` reserva los módulos usuarios, localidades, cuerposagua, salidascampo, muestreos, publicaciones y reportes. `file-service` reserva archivos. Son paquetes de un servicio, no módulos Maven independientes ni microservicios por entidad.

- `domain`: futuras entidades de dominio, objetos de valor y reglas puras.
- `application`: futuros casos de uso y puertos de entrada/salida, dependientes del dominio.
- `infrastructure`: futuros controladores HTTP y adaptadores de persistencia, clientes y configuración.

Dirección: infraestructura -> aplicación -> dominio. Los adaptadores implementarán los puertos; el bootstrap Spring compondrá dependencias. Los `package-info.java` solo reservan y documentan la estructura; el cumplimiento de límites aún no está automatizado.

Cada servicio tiene POM, wrapper y arranque propios. El POM raíz agrega builds y no es el padre de los servicios; ambos heredan de Spring Boot con la misma versión. No existe dependencia Maven entre servicios.

## Responsabilidades futuras

| Actor | Responsabilidad |
| --- | --- |
| Administrador | Usuarios, localidades, cuerpos de agua, salidas, revisión, publicación y reportes |
| Técnico | Consulta de salidas asignadas y registro de muestreos |
| Visitante | Consulta anónima y de solo lectura de contenido publicado |

La autorización deberá aplicarse en el backend, incluido el filtro por técnico autenticado. `backend-admin` administrará datos de negocio y referencias opacas de archivos; `file-service` será propietario del almacenamiento multimedia. No habrá acceso directo de un servicio a las tablas del otro. Las reglas de acceso a archivos publicados y privados quedan pendientes; el servicio vacío actual no recibe subidas.

## Alcance pendiente

La revisión/publicación, validaciones, trazabilidad, permisos, persistencia y contratos HTTP se implementarán después del modelo. Se deben precisar los límites NTU, la política de corrección de muestreos publicados y el alcance de pH, oxígeno disuelto y temperatura. La base relacional propuesta es lógica, no contiene DDL ni entidades JPA.
