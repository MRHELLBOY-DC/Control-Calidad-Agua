# API pública de lectura

Solo GET sin JWT bajo /api/public. Escrituras rechazadas; no existe rol PUBLICO almacenado. DTOs independientes sin correos, usuarios internos, observaciones privadas, UUID remotos ni rutas físicas.

| GET /api/public + ruta | Resultado |
|---|---|
| /departamentos | Página de id, nombre, padreId |
| /municipios | Página; departamentoId |
| /comunidades | Página; municipioId, departamentoId |
| /cuerpos-agua | Catálogo paginado |
| /cuerpos-agua/{id} | cuerpo, ultimoAnalisis, galeria, historial |
| /cuerpos-agua/{id}/historial | Puntos históricos paginados |
| /cuerpos-agua/{id}/galeria | Multimedia general expresamente pública |
| /publicaciones | Publicaciones vigentes paginadas |
| /publicaciones/{id} | Publicación vigente y evidencias |
| /estadisticas | Catálogo, publicaciones vigentes y distribución del último estado |
| /cuerpos-agua/{id}/archivos/{archivoId}/contenido | Multimedia general autorizada |
| /publicaciones/{id}/archivos/{archivoId}/contenido | Evidencia de publicación vigente |

Páginas: content, page, size, totalElements, totalPages. page inicia en 0; size 1..100, predeterminado 20. Catálogo: departamentoId, municipioId, comunidadId, tipo, clasificacion (incluye SIN_MUESTREOS), nombre; sort=id,nombre,tipo,fechaUltimoMuestreo con asc/desc. Publicaciones e historial: fechaInicio y fechaFin inclusivas referidas a realización del muestreo; filtros territoriales cuando aplican. Historial permite sort=fechaMuestreo,asc o desc y desempata por ID. El catálogo admite sort=nombre,asc. Las propiedades de orden no autorizadas producen 400.

Cuerpo: id, nombre, tipo, descripcion, departamento/municipio/comunidad (id,nombre,padreId), latitud, longitud, imagenPrincipal, estado, fechaUltimoMuestreo, ultimaPublicacionId. Sin análisis vigente: SIN_MUESTREOS, fechas y último análisis null. El último se elige por fechaMuestreo descendente e ID de muestreo descendente; retirar el más reciente recupera el anterior.

Detalle: ultimoAnalisis contiene titulo, articulo, formatoArticulo=TEXTO_PLANO, fechas, turbidez {ntu,clasificacion}, caudal {ancho,profundidadMedia,velocidadMedia,areaTransversal,caudal} y evidencias. historial contiene los primeros 20 puntos cronológicos; para el resto usar la ruta paginada. Punto histórico: publicacionId, titulo, fechaMuestreo, ntu, clasificacion, caudal. El listado de publicaciones devuelve archivos vacíos para evitar consultas por fila; el detalle los completa.

Multimedia pública: id numérico de asociación, nombreOriginal, tipoMime, tamano, contenidoUrl relativa. No se acepta un UUID remoto arbitrario. La galería general y la imagen principal son privadas por defecto. El administrador activa cada archivo mediante PATCH /api/cuerpos-agua/{id}/archivos/{archivoId}/visibilidad-publica con {"publico":true}; false revoca acceso. GET administrativo /api/cuerpos-agua/{id}/archivos-publicos devuelve los IDs visibles. Imagen principal privada se representa null. Las evidencias requieren publicación PUBLICADA y muestreo PUBLICADO; retirar devuelve 404 incluso con URL conocida.

Contenido admite Range (por ejemplo bytes=0-15, respuesta 206) y descargar=true. Se valida pertenencia y visibilidad antes de llamar a file-service. Nunca se publica su puerto. Una revocación afecta solicitudes siguientes; no puede recuperar bytes ya entregados ni cancelar una descarga autorizada previamente.

Los rangos de turbidez son provisionales: <1 MUY_CLARA; [1,5) CLARA; [5,10) LIGERAMENTE_TURBIA; [10,50] TURBIA; >50 MUY_TURBIA. La turbidez no certifica potabilidad. No se exponen borradores, observados, pendientes, aprobados sin publicar ni publicaciones retiradas.
