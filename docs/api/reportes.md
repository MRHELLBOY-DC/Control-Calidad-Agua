# Reportes administrativos

Todos requieren JWT de ADMINISTRADOR activo. GET /api/reportes/comunidades y /comunidades/{id}, /cuerpos-agua, /turbidez, /caudal, /salidas-campo, /tecnicos. Listados paginados (page=0, size=20, máximo100), orden estable por ID o fecha/ID según el reporte.

Filtros: departamentoId, municipioId, comunidadId, cuerpoAguaId, tecnicoId, fechaInicio, fechaFin, estado. Rango inclusivo por fecha de realización del muestreo; fechaFin no anterior a fechaInicio. También se admiten nombre, tipo y clasificacion cuando corresponden al recurso. Ejemplo:

```http
GET /api/reportes/comunidades?departamentoId=1&fechaInicio=2026-01-01&fechaFin=2026-12-31&page=0&size=20
Authorization: Bearer {{adminToken}}
```

Territoriales: id, departamentoId/departamento, municipioId/municipio, comunidadId/comunidad, cuerpoAguaId/cuerpoAgua (null al agrupar comunidades), indicadores. Indicadores: cuerposAgua, salidasCampo, muestreos, analisisCompletos, aprobados, publicados, pendientesRevision, observados, borradores, turbidezRegistrados, caudalRegistrados, promedioTurbidez, promedioCaudal, ultimoMuestreo, distribucionTurbidez.

aprobados cuenta el estado actual APROBADO; publicados exige publicación vigente y estado PUBLICADO. analisisCompletos cuenta ambos análisis presentes. No sumar aprobados y publicados para obtener todos los registrados: existen borradores y revisión. Retirar devuelve el análisis al grupo aprobado.

Los cuerposAgua se cuentan sobre el catálogo territorial seleccionado, incluso sin mediciones en el intervalo. Las salidas se cuentan una vez por comunidad/cuerpo mediante sus asignaciones, con fechas que se solapan con el período solicitado; tecnicoId limita asignaciones. Los filtros de estado y clasificación limitan mediciones, no el catálogo ni las asignaciones. Una salida puede contarse en distintas comunidades; no sumar sus subtotales como si fueran salidas globales únicas.

Las mediciones se agregan una vez por muestreo, separadamente de las relaciones N:M. Promedios SQL decimales sobre valores presentes; un promedio sin datos es null, nunca cero. Cada promedio usa su cantidad turbidezRegistrados o caudalRegistrados; cero medido sí participa. Los reportes territoriales incluyen comunidades/cuerpos sin datos con contadores cero.

/turbidez y /caudal devuelven mediciones que tienen el análisis correspondiente, con muestreoId, cuerpoAguaId/cuerpoAgua, comunidadId/comunidad, tecnicoId/tecnico, fechaMuestreo, estado, ntu, clasificacion, ancho, profundidadMedia, velocidadMedia, areaTransversal, caudal y publicacionVigente. Valores de otro análisis ausente quedan null. /salidas-campo devuelve asignados y conteos de muestras por salida. /tecnicos devuelve técnicos incluso sin actividad (salidasAsignadas y conteos por estado); tecnicoId limita un técnico.

401 sin autenticación, 403 técnicos, 400 filtros inválidos, 404 comunidad inexistente.
