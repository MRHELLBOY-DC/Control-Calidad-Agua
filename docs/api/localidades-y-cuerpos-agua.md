# API de localidades y cuerpos de agua

Todas las rutas de este documento requieren JWT Bearer de un usuario ACTIVO con rol ADMINISTRADOR. Sin autenticación devuelven 401; un técnico recibe 403. Se conserva el login existente en POST `/api/auth/login`. La información de estos catálogos no se publica automáticamente en el portal.

## Rutas

| Recurso | Crear | Editar | Obtener | Listar/buscar |
| --- | --- | --- | --- | --- |
| Departamentos | POST `/api/departamentos` | PUT `/api/departamentos/{id}` | GET `/api/departamentos/{id}` | GET `/api/departamentos?nombre=Santa` |
| Municipios | POST `/api/municipios` | PUT `/api/municipios/{id}` | GET `/api/municipios/{id}` | GET `/api/municipios?departamentoId=1` |
| Comunidades | POST `/api/comunidades` | PUT `/api/comunidades/{id}` | GET `/api/comunidades/{id}` | GET `/api/comunidades?departamentoId=1&municipioId=2` |
| Cuerpos de agua | POST `/api/cuerpos-agua` | PUT `/api/cuerpos-agua/{id}` | GET `/api/cuerpos-agua/{id}` | GET `/api/cuerpos-agua` con filtros |

También están implementadas GET `/api/departamentos/{id}/municipios` y GET `/api/municipios/{id}/comunidades`. Estas rutas comprueban que el padre exista; de lo contrario devuelven 404. Los filtros de las rutas planas se combinan con AND y pueden devolver una página vacía, incluso si el ID filtrado no existe.

POST devuelve 201 con Location y el recurso creado. PUT devuelve 200, conserva el ID y requiere el cuerpo completo de los datos editables. No hay borrado físico ni endpoints DELETE en esta etapa. Editar un ID inexistente devuelve 404 y no crea un registro.

## Paginación y búsquedas

Todas las listas aceptan `page` (base cero, predeterminado 0) y `size` (predeterminado 20, entre 1 y 100), con orden estable por ID ascendente:

```json
{
  "content": [{"id": 1, "nombre": "Santa Cruz"}],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

`nombre` es una búsqueda parcial, disponible en los cuatro listados y en las rutas anidadas. Se compactan espacios; una búsqueda vacía equivale a no aplicar filtro. La comparación usa la collation existente de MySQL, insensible a mayúsculas y acentos. `%`, `_` y `!` se tratan como caracteres literales, no comodines. Codificar los parámetros de URL una sola vez (por ejemplo un porcentaje literal como `%25`).

## Departamentos, municipios y comunidades

```json
{"nombre":"Santa Cruz"}
```

```json
{"nombre":"Warnes","departamentoId":1}
```

```json
{"nombre":"Comunidad Norte","municipioId":2}
```

Los nombres son obligatorios y admiten hasta 150 caracteres tras normalizar. Se aplica Unicode NFC y se compactan espacios Unicode, tabulaciones y saltos de línea a un espacio. Se conservan mayúsculas y acentos para mostrar el nombre. No se admiten nombres vacíos ni caracteres de control restantes.

Un departamento es único globalmente. Un municipio es único dentro de su departamento y una comunidad dentro de su municipio. Puede existir el mismo nombre en padres distintos. Los duplicados, también durante una edición o un cambio de padre, devuelven 409. Las referencias a departamento/municipio inexistentes devuelven 404.

Cambiar el departamento de un municipio o el municipio de una comunidad reubica su jerarquía actual y, por tanto, cambia los resultados de los filtros de sus descendientes. No se crean copias de estos registros ni se implementa una jerarquía histórica en esta etapa.

## Cuerpos de agua

```json
{
  "nombre": "Río Grande",
  "descripcion": "Punto de monitoreo de la comunidad",
  "tipo": "RIO",
  "latitud": -17.7833,
  "longitud": -63.1821,
  "comunidadId": 3,
  "archivos": [
    {
      "archivoExternoId": "referencia-imagen-001",
      "nombreOriginal": "rio.jpg",
      "tipoMime": "image/jpeg",
      "tamano": 12345,
      "referenciaAlmacenamiento": "files:referencia-imagen-001"
    }
  ]
}
```

Campos obligatorios: nombre, descripción (hasta 2000 caracteres), tipo, latitud, longitud y comunidadId. Los tipos admitidos son RIO, ARROYO, LAGO y HUMEDAL. Coordenadas inclusivas: latitud [-90,90], longitud [-180,180], con hasta siete decimales significativos tras eliminar ceros finales. La comunidad debe existir. No se impone unicidad del nombre del cuerpo de agua: dos sitios pueden compartir nombre y se distinguen por ID/ubicación.

La respuesta incluye los mismos campos más `id`, `creadoEn` y `actualizadoEn`, en UTC con precisión de microsegundos. Las fechas las establece el servidor; editar mantiene `creadoEn`. Cada referencia incluye además su ID local y `registradoEn`. Las listas también incluyen fechas y referencias, cargadas en lote por página.

Se pueden combinar todos los filtros:

```http
GET /api/cuerpos-agua?departamentoId=1&municipioId=2&comunidadId=3&nombre=Grande&tipo=RIO&page=0&size=20
```

Los IDs deben ser positivos y `tipo` debe corresponder a uno de los valores del enum. Los filtros se evalúan sobre las relaciones actuales de la comunidad y el municipio.

## Referencias multimedia

Se reutiliza la entidad `Archivo` y la tabla `archivos`. Solo se reciben metadatos de referencias: el backend no recibe bytes, no abre la referencia como ruta local, no descarga URLs ni modifica el almacenamiento físico de file-service. Todavía no comprueba la existencia física del identificador externo; esa integración corresponde a la etapa del servicio de archivos.

- Se admiten hasta 100 referencias por solicitud, de tipo MIME `image/*` o `video/*` y tamaño no negativo.
- Al crear, omitir `archivos` o enviar null equivale a una galería vacía.
- Al editar, omitir `archivos` o enviar null conserva las referencias actuales.
- Al editar, proporcionar una lista reemplaza la galería. Una lista vacía desvincula todas las referencias del cuerpo.
- Las referencias conservadas mantienen su ID local y fecha de registro; sus metadatos pueden actualizarse. Se devuelven por ID local ascendente, sin orden personalizado de galería.
- Desvincular elimina únicamente la fila de referencia del backend. No elimina imágenes ni videos físicos.
- Un identificador externo repetido en la solicitud devuelve 400. Si ya está asociado a otro cuerpo o muestreo, devuelve 409; no se reasigna automáticamente.
- Guardar el cuerpo y sincronizar su galería forman una única transacción. Un error revierte toda la operación.

## Errores

Se utiliza `application/problem+json` con mensajes sin detalles de SQL:

| Código | Motivo |
| --- | --- |
| 400 | JSON, nombre, tipo, coordenadas, referencias o paginación inválidos |
| 401 | Sin JWT válido, usuario inactivo o token invalidado |
| 403 | Usuario autenticado con rol distinto de ADMINISTRADOR |
| 404 | Recurso a editar/consultar o padre obligatorio inexistente |
| 409 | Duplicado dentro de su ámbito, archivo ocupado o conflicto de integridad concurrente |
