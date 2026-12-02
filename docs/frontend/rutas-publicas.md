# Rutas de AquaControl

No requieren autenticación. No hay rutas, formularios ni mutaciones de gestión administrativa. El enlace al panel abre una aplicación independiente.

| Ruta SPA | Propósito y API real |
|---|---|
| / | Inicio: /api/public/estadisticas, catálogo destacado paginado y publicaciones recientes |
| /cuerpos-agua | Catálogo: GET /api/public/cuerpos-agua |
| /cuerpos-agua/:id | GET /api/public/cuerpos-agua/{id}; historial, galería y publicaciones del cuerpo |
| /mapa | Catálogo completo filtrado para marcadores; Google Maps |
| /publicaciones | GET /api/public/publicaciones |
| /publicaciones/:id | GET /api/public/publicaciones/{id}; cuerpo asociado por su ID |
| /estadisticas | Estadísticas del servidor y distribuciones sobre catálogo/publicaciones completos |
| /acerca | Propósito, proceso, unidades y limitaciones |
| * | Página404 en español |

Localidades: GET /api/public/departamentos; /municipios?departamentoId=...; /comunidades?municipioId=.... DTO id,nombre,padreId. Se recorre la paginación de catálogos dependientes sin truncar a una página.

Catálogo: nombre, departamentoId, municipioId, comunidadId, tipo, clasificacion, page,size,sort. Página0,9 tarjetas. Orden permitido nombre/fechaUltimoMuestreo/tipo/id con asc/desc. Cambiar filtros reinicia página; cambiar padre geográfico elimina descendientes. Se conservan filtros en URL.

Detalle: {cuerpo,ultimoAnalisis,galeria,historial}. ultimoAnalisis puede ser null. Tabs usan seccion=resumen|historial|galeria|publicaciones. Historial GET /cuerpos-agua/{id}/historial con fechaInicio/fechaFin y sort=fechaMuestreo,asc; no se limita a los20 puntos incluidos en el detalle inicial. Galería se revalida mediante GET /cuerpos-agua/{id}/galeria. Relacionadas GET /publicaciones?cuerpoAguaId=...; su paginación usa paginaPublicaciones en la URL del frontend.

Publicaciones: página6, filtros de fechaInicio/fechaFin referidos a fecha del muestreo, sort=publicadoEn,desc o fechaMuestreo,desc. El orden de publicaciones no cambia el último estado del cuerpo, definido por backend según fecha de realización e ID de muestreo.

Contenido multimedia: GET /api/public/cuerpos-agua/{id}/archivos/{archivoId}/contenido y /api/public/publicaciones/{id}/archivos/{archivoId}/contenido. Solo rutas devueltas por DTO autorizado. Sin UUID ni acceso directo a file-service, sin JWT, con Range para video.

Error404 de publicación incluye retirada/no disponible; no se recupera el registro desde endpoints administrativos. Metadatos title/description cambian según ruta. El Nginx de la imagen resuelve actualización directa de rutas SPA y solo proxifica el alcance público GET.

Contratos fuente: [API pública backend](../api/portal-publico.md), PortalPublicoController.java y RespuestasPublicas.java. Se reutilizan sus propiedades, estados y unidades.
