# API de salidas de campo

Todas las rutas requieren `Authorization: Bearer <accessToken>`, obtenido en `POST /api/auth/login`. El responsable y el técnico consultante se obtienen del JWT y del usuario activo en la base. No hay acceso anónimo. Los endpoints de registro y revisión se documentan en [muestreos](muestreos.md).

## Administrador

| Método | Ruta | Resultado |
|---|---|---|
| POST | `/api/salidas-campo` | 201, detalle y Location |
| GET | `/api/salidas-campo` | 200, página administrativa |
| GET | `/api/salidas-campo/{id}` | 200, detalle |
| PUT | `/api/salidas-campo/{id}` | 200, reemplaza planificación |
| DELETE | `/api/salidas-campo/{id}` | 204, elimina si no tiene muestreos |
| PATCH | `/api/salidas-campo/{id}/estado` | 200, cambia estado |

POST y PUT reciben:

```json
{
  "descripcion": "Monitoreo de Santa Cruz",
  "fechaInicio": "2026-12-05",
  "fechaFin": "2026-12-08",
  "tecnicosIds": [2, 3],
  "cuerposAguaIds": [1, 2]
}
```

Los IDs son ilustrativos. Ambos conjuntos requieren entre 1 y 100 IDs positivos, únicos y existentes. Los técnicos deben ser TECNICO activos. Descripción: 1–2000 caracteres tras recortar extremos. Las fechas son obligatorias y fin >= inicio; se permiten fechas históricas. POST siempre genera PROGRAMADA y toma el administrador autenticado. PUT mantiene el creador y el estado. Campos extra como administradorId o estado no conceden control sobre esos valores.

PATCH recibe `{"estado":"EN_PROGRESO"}`. Transiciones: PROGRAMADA → EN_PROGRESO/CANCELADA; EN_PROGRESO → FINALIZADA/CANCELADA. Repetir el estado actual es idempotente. Los estados terminales no se reabren. La planificación de una salida finalizada o cancelada no puede editarse.

Con muestreos quedan bloqueados PUT, DELETE y cambios de asignaciones, incluso al intentar cambiar de estado. PATCH permite exclusivamente avanzar/cerrar el estado y actualizar auditoría; conserva descripción, fechas, creador, técnicos y cuerpos. FINALIZADA/CANCELADA impiden nuevos muestreos en el dominio y el trigger SQL. El registro interno previo continúa admitiendo PROGRAMADA por compatibilidad; su API se describe en [muestreos](muestreos.md).

### Filtros y paginación

`departamentoId`, `municipioId`, `comunidadId`, `cuerpoAguaId`, `tecnicoId`, `estado`, `fechaDesde`, `fechaHasta`, `page` (0 por defecto), `size` (20 por defecto, 1–100), `sort` (`fechaInicio,desc` por defecto).

Las fechas filtran por intersección inclusiva: fechaFin >= fechaDesde y fechaInicio <= fechaHasta. Desde no puede superar hasta. Los filtros geográficos combinados deben corresponder a un mismo cuerpo asignado; el técnico debe pertenecer a esa misma salida. Las subconsultas EXISTS evitan duplicados en filas y conteos.

Ejemplo: `GET /api/salidas-campo?departamentoId=1&tecnicoId=2&estado=PROGRAMADA&page=0&size=10&sort=fechaInicio,asc`.

Orden permitido: id, fechaInicio, fechaFin, creadoEn, actualizadoEn, estado, con asc/desc. Se añade ID como desempate. Otros campos se rechazan.

## Técnico

- `GET /api/tecnico/salidas-campo`: página de sus asignaciones.
- `GET /api/tecnico/salidas-campo/{id}`: exclusivamente un recurso asignado.

Filtros: estado, fechaDesde, fechaHasta y la misma paginación/orden. Enviar tecnicoId no cambia la identidad ni amplía el alcance. Un ID ajeno y uno inexistente devuelven el mismo 404. No puede acceder a rutas administrativas ni realizar mutaciones. El administrador no utiliza estas rutas exclusivas de técnico.

El detalle y cada elemento de página incluyen id, descripcion, fechaInicio, fechaFin, estado, administrador, tecnicos, cuerposAgua, muestreosRegistrados, creadoEn y actualizadoEn. Personas: id, nombre, apellido, estado. Cuerpos: id, nombre, descripcion, tipo, latitud, longitud, comunidadId. No se exponen hashes ni versiones de seguridad. El estado de la asignación coincide con el de la salida; no se introduce un estado por técnico.

Respuesta paginada: `{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}`. Auditoría UTC con precisión de microsegundos, generada por servidor.

## Errores

400: validación, asignaciones repetidas, rol/estado inválido del técnico o filtro incorrecto. 401: JWT ausente, inválido o usuario inactivo. 403: rol sin permisos. 404: referencia inexistente o salida ajena al técnico. 409: planificación bloqueada por muestreos/cierre o transición inválida. Se reutiliza el formato de error global del backend.

Ejemplos ejecutables: [archivo HTTP](../http/salidas-campo.http). [Diagramas y decisiones](../diagramas/salidas-campo.md).
