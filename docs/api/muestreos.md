# API de muestreos y análisis

Requiere JWT Bearer y usuario ACTIVO. El técnico responsable se obtiene de la identidad autenticada; enviar tecnicoId o estado en JSON no permite suplantarlo. No hay endpoints públicos, de borrado ni de publicación en esta etapa.

## Rutas

| Método | Ruta | Permiso |
|---|---|---|
| POST | `/api/tecnico/muestreos` | Técnico: registra BORRADOR, 201 + Location |
| GET | `/api/tecnico/muestreos` | Técnico: página propia |
| GET | `/api/tecnico/muestreos/{id}` | Técnico propietario |
| PUT | `/api/tecnico/muestreos/{id}` | Técnico propietario: BORRADOR/OBSERVADO |
| PATCH | `/api/tecnico/muestreos/{id}/enviar-revision` | Técnico propietario, ambos análisis completos |
| GET | `/api/tecnico/salidas-campo/{id}/muestreos` | Técnico asignado: solo sus muestreos |
| GET | `/api/muestreos` | Administrador: todos, paginados |
| GET | `/api/muestreos/{id}` | Administrador |
| PATCH | `/api/muestreos/{id}/aprobar` | Administrador: solo PENDIENTE_REVISION |
| PATCH | `/api/muestreos/{id}/observar` | Administrador: solo PENDIENTE_REVISION |
| GET | `/api/salidas-campo/{id}/muestreos` | Administrador |
| GET | `/api/cuerpos-agua/{id}/muestreos` | Administrador |

Las consultas, PUT y PATCH correctas devuelven 200. Una referencia padre inexistente en las listas anidadas devuelve 404. Un técnico asignado a una salida compartida no ve los muestreos de otros técnicos. No se acepta un ID consultante como autorización.

## Registro y edición

```json
{
  "salidaCampoId": 1,
  "cuerpoAguaId": 2,
  "fechaMuestreo": "2026-12-05T10:30:00",
  "observaciones": "Presencia visible de sedimentos",
  "turbidez": {"ntu": 12.5},
  "caudal": {"ancho": 5.0, "profundidadMedia": 1.5, "velocidadMedia": 0.8},
  "archivos": []
}
```

IDs ilustrativos. Salida, cuerpo y fecha son siempre obligatorios. La salida debe existir, el técnico activo debe estar asignado y el cuerpo debe pertenecer a esa salida. La fecha debe estar dentro del periodo, incluidos ambos días completos; precisión máxima de microsegundos. La fecha de muestreo es LocalDateTime sin zona, coherente con las fechas de la salida; no se convierte por la zona del host. Auditoría y revisiones se generan en UTC.

BORRADOR permite omitir ambos análisis o registrar solo uno. Cada análisis presente debe ser válido y completo: turbidez requiere ntu; caudal requiere sus tres medidas. No se guardan objetos de análisis con campos parciales nulos. Observaciones es opcional, máximo 2000 caracteres.

PUT reemplaza fecha, observaciones y análisis del muestreo. Un análisis omitido o null se elimina únicamente en BORRADOR/OBSERVADO. Salida, cuerpo y técnico son identidades estables y no pueden reasignarse. El estado OBSERVADO se conserva hasta un nuevo envío. El administrador no dispone de PUT ni puede cambiar las mediciones.

Una salida CANCELADA/FINALIZADA impide nuevos muestreos. Se permite corregir o completar un muestreo BORRADOR/OBSERVADO existente después de cerrar la salida, manteniendo su fecha dentro del periodo y su técnico activo. Registrar cualquier borrador ya bloquea la edición/eliminación de su salida.

Ejemplo de resultado (campos abreviados):

```json
{
  "id": 1,
  "salidaCampoId": 1,
  "cuerpoAguaId": 2,
  "tecnicoId": 3,
  "fechaMuestreo": "2026-12-05T10:30:00",
  "estado": "BORRADOR",
  "turbidez": {"id": 1, "muestreoId": 1, "ntu": 12.5, "clasificacion": "TURBIA"},
  "caudal": {"id": 1, "muestreoId": 1, "ancho": 5.0, "profundidadMedia": 1.5, "velocidadMedia": 0.8, "areaTransversal": 7.5, "caudal": 6.0},
  "archivos": [],
  "historial": []
}
```

La respuesta completa añade observaciones, creadoEn y actualizadoEn. Los resultados calculados se obtienen del dominio; clasificacion, areaTransversal y caudal enviados por el cliente se ignoran. No se exponen entidades JPA ni credenciales.

### Referencias multimedia

`archivos` contiene hasta 100 referencias únicas. Ejemplo de elemento:

```json
{"archivoExternoId":"id-del-servicio","nombreOriginal":"rio.jpg","tipoMime":"image/jpeg","tamano":12345,"referenciaAlmacenamiento":"files:id-del-servicio"}
```

Solo MIME image/* o video/* y tamaño no negativo. Omitir archivos/null conserva las referencias en PUT; [] las retira. Un identificador externo no puede pertenecer a otro cuerpo/muestreo ni moverse entre propietarios. Se guardan metadatos; no se suben bytes, no se abre la referencia y no se certifica que el archivo físico exista. No se añaden FK entre servicios.

## Revisión e historial

Enviar a revisión no requiere cuerpo JSON. Exige ambos análisis completos y válidos. BORRADOR/OBSERVADO → PENDIENTE_REVISION. El técnico no puede editar mientras espera revisión.

Observar requiere `{"motivo":"Confirmar la velocidad medida"}`; motivo obligatorio, 1–2000 caracteres sin espacios vacíos. Aprobar no requiere JSON. Solo PENDIENTE_REVISION admite OBSERVADO o APROBADO. La repetición de estas acciones es una transición inválida (409).

El historial conserva todos los envíos y revisiones, incluyendo responsableId, estadoAnterior, estadoNuevo, motivo y fecha; no sustituye las observaciones originales del técnico. Aprobar nunca altera NTU ni medidas de caudal. APROBADO/PUBLICADO son inmutables para el técnico. APROBADO → PUBLICADO está reservado para la futura API de publicaciones; no hay ruta para ejecutarlo aquí.

## Filtros y página

Administración: departamentoId, municipioId, comunidadId, cuerpoAguaId, tecnicoId, salidaCampoId, estado, clasificacion, fechaDesde, fechaHasta. Clasificación usa MUY_CLARA/CLARA/LIGERAMENTE_TURBIA/TURBIA/MUY_TURBIA. Los mismos filtros se admiten en consultas propias, pero tecnicoId siempre se reemplaza por el del JWT. Las rutas anidadas fijan su salida/cuerpo desde el path.

Fechas en yyyy-MM-dd, inclusivas sobre fechaMuestreo; no se permite desde > hasta. Los filtros territoriales se aplican al cuerpo efectivamente evaluado. Se permiten múltiples registros históricos del mismo cuerpo, incluso dentro de una misma salida.

`page=0`, `size=20` por defecto; tamaño 1–100. `sort=fechaMuestreo,desc`; campos permitidos: id, fechaMuestreo, creadoEn, actualizadoEn, estado. Dirección asc/desc y desempate por id. Se rechazan otros campos.

Página: `{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}`. Se cargan análisis, referencias e historial por lotes, sin multiplicar filas de la página.

## Errores

400: datos inválidos, fecha fuera del periodo, salida cerrada al registrar, análisis incompletos al enviar o filtro inválido. 401: token ausente/inválido o usuario inactivo. 403: rol sin permiso. 404: recurso inexistente o ajeno a un técnico. 409: estado no editable, transición inválida, salida bloqueada o archivo ya asociado. Se reutiliza ProblemDetail con status/title/detail.

[Solicitudes HTTP](../http/muestreos.http), [fórmulas y precisión](../arquitectura/analisis-agua.md), [secuencia](../diagramas/flujo-muestreos.md), [estados](../diagramas/estados-muestreo.md).

## Evolución: evidencias físicas

El microservicio de archivos ya dispone de cargas y contenido mediante endpoints dedicados del backend. Las referencias descriptivas anteriores se conservan sin asumir binarios. Para archivos gestionados, los PUT no sustituyen el flujo de carga/borrado y no pueden retirar sus metadatos. [API de archivos](file-service.md), [peticiones multipart](../http/archivos.http).
