# Archivos: contrato interno y acceso de usuarios

## Acceso de usuarios mediante backend-admin

Usar JWT Bearer del backend. file-service no publica puerto al host y no acepta JWT de usuarios. Conocer un UUID o un ID de asociación no concede acceso.

| Método | Ruta | Permiso |
|---|---|---|
| POST | `/api/cuerpos-agua/{id}/archivos` | Administrador, multipart file |
| GET | `/api/cuerpos-agua/{id}/archivos` | Administrador, galería |
| GET | `/api/cuerpos-agua/{id}/archivos/{archivoId}/contenido` | Administrador, archivo del cuerpo |
| DELETE | `/api/cuerpos-agua/{id}/archivos/{archivoId}` | Administrador |
| PATCH | `/api/cuerpos-agua/{id}/imagen-principal` | Administrador |
| POST | `/api/tecnico/muestreos/{id}/archivos` | Técnico propietario, BORRADOR/OBSERVADO |
| GET | `/api/tecnico/muestreos/{id}/archivos` | Técnico propietario y asignado |
| GET | `/api/tecnico/muestreos/{id}/archivos/{archivoId}/contenido` | Técnico propietario y asignado |
| DELETE | `/api/tecnico/muestreos/{id}/archivos/{archivoId}` | Técnico propietario, BORRADOR/OBSERVADO |
| GET | `/api/muestreos/{id}/archivos` | Administrador, evidencias de revisión |
| GET | `/api/muestreos/{id}/archivos/{archivoId}/contenido` | Administrador |

`archivoId` es el ID numérico de asociación del backend. `archivoExternoId` es el UUID de file-service. No se aceptan IDs de técnicos enviados como autorización. Para descargar, añadir `?descargar=true` a contenido; de lo contrario se entrega inline. Los videos admiten Range de un único intervalo: `Range: bytes=0-1023` o `bytes=1024-` o `bytes=-1024`. Respuestas 200/206; rango inválido 416.

POST usa multipart/form-data con un campo llamado file y devuelve 201 + Location:

```json
{"id":123,"archivoExternoId":"550e8400-e29b-41d4-a716-446655440000","nombreOriginal":"rio.png","tipoMime":"image/png","tamano":245800,"registradoEn":"2026-12-05T10:30:00","gestionado":true}
```

Los IDs son ilustrativos. La galería del cuerpo devuelve `{"archivos":[],"imagenPrincipalId":null}`; las evidencias devuelven una lista. PATCH principal recibe `{"archivoId":123}` y devuelve 204. Solo se admite una imagen gestionada de ese cuerpo. `{"archivoId":null}` retira la selección. Eliminar la asociación principal también limpia esa selección mediante integridad referencial.

DELETE devuelve 204 si se completó o 202 si la asociación ya fue retirada y el borrado físico quedó pendiente. En ese caso el trabajo persistente se reintenta de forma idempotente. El contenido deja de ser accesible por las rutas del backend inmediatamente después de retirar la asociación.

No hay eliminación ordinaria de evidencias APROBADO/PUBLICADO, ni mutaciones administrativas de evidencias. Un técnico distinto recibe 404 aunque esté asignado a la misma salida. Los visitantes no pueden acceder y no se añaden rutas públicas.

### Compatibilidad de referencias anteriores

Las referencias existentes se conservan con gestionado=false; no se presume que exista un binario. Permanecen consultables como metadatos y contenido devuelve 404. No se activan por conocer un UUID. Para crear un archivo gestionado se debe subir por POST.

Los PUT anteriores de cuerpos/muestreos no pueden retirar ni cambiar los metadatos de un archivo gestionado: devuelven 409 y requieren el endpoint dedicado. Omitir archivos/null conserva referencias; enviar exactamente sus metadatos existentes también permite conservarlas. Esta protección evita saltarse el borrado físico y la compensación. Las referencias históricas mantienen el comportamiento anterior.

## API interna de file-service

Solo consumidores de confianza, con `X-Service-Key` configurada en ambos servicios, diferente de JWT_SECRET. GET /actuator/health no requiere la credencial, pero permanece dentro de la red Docker. No exponer este servicio al navegador ni incluir la clave en variables VITE_*.

| Método | Ruta | Resultado |
|---|---|---|
| POST | `/api/files` | Multipart file, 201 con metadatos |
| GET | `/api/files/{uuid}/metadata` | Metadatos, 200/404 |
| GET | `/api/files/{uuid}/content` | Inline, 200/206/416 |
| GET | `/api/files/{uuid}/download` | Attachment, 200/206/416 |
| DELETE | `/api/files/{uuid}` | 204 idempotente, incluso inexistente |
| GET | `/actuator/health` | Estado, sin detalles sensibles |

POST requiere `X-Upload-User` con el ID positivo del usuario que el backend autenticó. Puede incluir `Idempotency-Key` UUID, elegida por backend-admin para reservar el mismo identificador del archivo y de su operación persistente. Si falta, file-service genera UUID aleatorio. La clave no se recibe del cliente público. Repetirla con los mismos bytes/nombre/MIME/usuario devuelve el mismo archivo; reutilizarla con otro contenido devuelve 409.

DELETE crea una marca durable de cancelación incluso si el archivo aún no existe. Una carga con esa clave no puede publicarse después; esto resuelve la respuesta incierta de una carga que agotó su timeout. No se reintentan POST automáticamente.

Metadatos de salida: id UUID, nombreOriginal, tipoMime, extension, tamano, responsableId, fechaCreacion UTC y estado ACTIVO. No se entregan nombre interno, ruta física ni hash interno. Tras eliminar, metadata/content devuelven 404. Las marcas internas ELIMINADO sobreviven para impedir reutilizar una clave cancelada.

## Formatos, límites y errores

JPEG/JPG, PNG, WEBP, MP4 y WEBM. Imágenes: 10 MiB; videos: 100 MiB por defecto. También se limita la imagen a 25 millones de píxeles. Las firmas, la decodificación de imágenes y la estructura del contenedor se verifican, además de exigir coherencia entre extensión y MIME declarado. Se rechazan vacío, ejecutables, HTML, SVG, otros formatos, contenido incongruente y nombres con traversal/controladores de ruta o caracteres de control. No es un antivirus ni un transcodificador.

400: solicitud/nombre/archivo vacío. 401: falta credencial interna o JWT según servicio. 403: rol sin permiso. 404: recurso ajeno/inexistente. 409: asociación incompatible, estado no editable, cambio por PUT anterior o clave reutilizada/cancelada. 413: tamaño/píxeles. 415: formato/MIME/contenido no permitido. 503: servicio/almacenamiento no disponible. El backend devuelve 502 si un contenido remoto asociado no está disponible o la respuesta es incompatible. Se reutiliza ProblemDetail sin credenciales ni rutas internas.

Ejemplos y secuencia ejecutable: [archivo HTTP](../http/archivos.http). [Arquitectura, configuración y consistencia](../arquitectura/microservicio-archivos.md).
