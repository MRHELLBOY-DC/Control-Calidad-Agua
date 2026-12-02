# Publicaciones administrativas

Requieren JWT de ADMINISTRADOR activo. El actor se obtiene del token, nunca de la solicitud.

| Método | Ruta | Contrato |
|---|---|---|
| GET | /api/muestreos/pendientes-publicacion | Aprobados completos sin publicación previa; page, size |
| POST | /api/publicaciones | muestreoId, titulo obligatorio (200), articulo opcional (12000) → 201 |
| GET | /api/publicaciones | cuerpoAguaId, estado, fechaInicio, fechaFin, page, size |
| GET | /api/publicaciones/{id} | Detalle e historial de acciones |
| PUT | /api/publicaciones/{id} | titulo, articulo; solo contenido informativo |
| PATCH | /api/publicaciones/{id}/retirar | Sin cuerpo; conserva registro e historial |
| PATCH | /api/publicaciones/{id}/republicar | Sin cuerpo; reutiliza ID |

```json
{"muestreoId":1,"titulo":"Monitoreo del Río Piraí","articulo":"Mediciones de turbidez y caudal. No certifican potabilidad."}
```

Respuesta: id, muestreoId, cuerpoAguaId, titulo, articulo, administradorId, publicadoEn, actualizadoEn, estado, historial. Los listados tienen historial vacío; el detalle incluye actor, acción, fecha y copia del contenido de cada acción. Orden de listado: publicadoEn e ID descendentes. Los filtros de fecha son de publicación y sus límites son inclusivos.

Publicar requiere APROBADO y ambos análisis completos. El muestreo pasa a PUBLICADO en la misma transacción. Retirar produce RETIRADA y devuelve el muestreo a APROBADO, conservándolo ineditable para el técnico. Republicar produce PUBLICADA/PUBLICADO; actualiza publicadoEn y registra auditoría, conservando el administrador creador original. La auditoría conserva las fechas y textos anteriores. Un muestreo solo admite una publicación, incluso retirada. Para restaurarla se usa republicar, no POST.

Errores: 400 contenido inválido; 401 sin JWT; 403 rol/usuario no autorizado; 404 recurso inexistente; 409 duplicado, análisis incompleto o transición inválida. No hay eliminación física ni edición de resultados técnicos. Artículos en TEXTO_PLANO, sin HTML arbitrario; el consumidor debe renderizarlos como texto, nunca mediante innerHTML.
