# Mapa interactivo con Google Maps

Google Maps reemplaza expresamente Leaflet/OpenStreetMap por preferencia del usuario. Se utiliza @vis.gl/react-google-maps con Maps JavaScript API. La clave local ya utilizada en RestoSys/panel se copia únicamente al .env.local ignorado del portal. Se probaron tiles, encuadre, marcador y popup reales desde127.0.0.1:5174. La clave es visible en el navegador por diseño: restringir origen y API en Google Cloud. No se inspeccionaron ni cambiaron restricciones, cuotas o facturación. Referencia: https://developers.google.com/maps/api-security-best-practices .

/mapa inicia centrado en Bolivia (lat-16.29,lon-63.59,zoom5), luego encuadra todos los puntos consultados. Un único punto se centra con zoom11. Marcadores avanzados muestran nombre y clasificación, imagen principal autorizada y enlace al detalle. Se conserva atribución y controles de Google. Map ID propio configurable; DEMO_MAP_ID en desarrollo.

Filtros dependientes por departamento, municipio, comunidad, tipo y turbidez, persistidos en URL. El mapa consulta todas las páginas de100, con máximo dos solicitudes simultáneas por colección. El límite configurable5000 (máximo20000) produce error visible si se supera; no se dibuja la primera página como si fuera el conjunto completo. Cambios de total o IDs duplicados durante la consulta requieren actualizar. Hay cancelación al cambiar filtros, caché y Actualizar puntos.

Colecciones de hasta100 registros se revalidan cada30s mientras la página está activa. Colecciones mayores no descargan todas sus páginas repetidamente: actualización por filtros, foco o botón. No hay una proyección geográfica global adicional en backend; esta es una estrategia acotada para el volumen universitario actual.

Leyenda, etiquetas y popup incluyen texto; el color no es el único indicador:

| Estado backend | Nombre visible | Color |
|---|---|---|
| MUY_CLARA | Muy clara | Azul claro #38BDF8 |
| CLARA | Clara | Azul #0284C7 |
| LIGERAMENTE_TURBIA | Ligeramente turbia | Amarillo ocre #CA8A04 |
| TURBIA | Turbia | Naranja #EA580C |
| MUY_TURBIA | Muy turbia | Marrón #92400E |
| SIN_MUESTREOS | Sin muestreos | Gris #64748B |

Existe un listado accesible de todos los puntos con enlaces y estados. Coordenadas inválidas se informan en cantidad y los registros permanecen en el listado; no se omiten silenciosamente. Si falta clave o falla Google, el catálogo sigue accesible y se explica el error en español. No se usa el mapa para certificar potabilidad. La página de detalle reutiliza el componente para un solo cuerpo de agua.
