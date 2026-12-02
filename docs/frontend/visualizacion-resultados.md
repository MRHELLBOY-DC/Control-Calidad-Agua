# Resultados, historia y estadísticas públicas

Las mediciones vienen de publicaciones PUBLICADA con muestreo PUBLICADO y ambos análisis completos. El backend controla vigencia, asociaciones y permisos multimedia. El portal no consulta datos administrativos ni elige resultados privados para completar gráficos.

## Resultados técnicos

Turbidez en NTU y clasificación del backend; caudal en m³/s, ancho/profundidad en m, velocidad en m/s y área en m². No se recalculan valores definitivos en el navegador. Se muestran hasta6 decimales para lectura; los datos numéricos originales se utilizan en los gráficos. Un0 medido se muestra como0; un análisis ausente produce un estado informativo y nunca mediciones0 ficticias.

Rangos provisionales: NTU<1 MUY_CLARA; [1,5) CLARA; [5,10) LIGERAMENTE_TURBIA; [10,50] TURBIA; >50 MUY_TURBIA. Escala con texto/color y señal de último resultado. No clasifica agua como potable, segura o apta para consumo.

El último resultado público se toma del DTO del backend, por fecha de realización del muestreo, no por publicación. Retirar el último recupera el anterior vigente; retirar todos muestra SIN_MUESTREOS, fecha/resultado null y estado vacío.

## Historial

Se consulta todo el historial paginado vigente del cuerpo con filtros inclusivos fechaInicio/fechaFin. Dos gráficos Recharts separados (turbidezNTU y caudal m³/s), tooltip, leyenda, fecha de muestreo y tabla complementaria paginada localmente. Orden fecha de realización e ID de publicación como desempate de presentación. No se interpolan puntos inexistentes ni se agregan ceros para completar fechas.

Si se supera el límite de consulta, se solicita acotar fechas y no se dibuja un historial parcial. La respuesta del detalle solo incluye los primeros20 puntos; los gráficos utilizan la ruta específica completa.

## Estadísticas

/estadisticas del backend entrega totales de departamentos/municipios/comunidades/cuerpos registrados, publicaciones vigentes, cuerpos con muestras vigentes y distribución por último estado. Departamento registrado no equivale necesariamente a departamento monitoreado; se etiqueta correctamente.

Las distribuciones por tipo y departamento se calculan a partir de todas las páginas del catálogo, con tabla geográfica complementaria. La evolución muestra cantidad de publicaciones vigentes por mes de realización del muestreo, desde todas sus páginas. No se presenta como historial auditado de publicaciones retiradas o republicaciones, porque esa información no está expuesta públicamente. Los meses sin registros no se llenan con mediciones inventadas.

Los indicadores del servidor permanecen disponibles aunque falle una distribución derivada. El límite de colecciones se informa explícitamente y ninguna primera página se presenta como estadística global. Botón Actualizar indicadores reconsulta los conjuntos. Caché en memoria del navegador, sin estado de servidor por instancia.

## Artículos y multimedia

Texto plano renderizado mediante nodos React; nunca innerHTML o HTML arbitrario. Fotografías ampliables con alt y navegación de teclado, ilustración propia identificada si falta imagen. Videos no tienen src hasta pulsar Reproducir; HTML video recibe el endpoint público y solicita Range, sin blobs ni tokens. General del cuerpo requiere visibilidad administrativa explícita; evidencias requieren publicación vigente. Retirar o revocar produce404 en nuevas solicitudes; bytes ya entregados no pueden revocarse.

El portal revalida al entrar/foco y periódicamente en consultas pequeñas. La retirada concurrente puede reflejarse al siguiente refresco; ante404 no se muestra el artículo anterior de la caché. No existe canal push ni carga privada para mantener artificialmente el resultado anterior.
