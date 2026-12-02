# Microservicio de archivos

## Propiedad de datos y arquitectura

file-service es un proyecto Maven/Spring Boot independiente. Su dominio y sus puertos son Java puro. GestionarArchivos coordina inspección y almacenamiento; AlmacenArchivos permite sustituir el proveedor local por otro sin cambiar sus reglas. Infraestructura implementa almacenamiento, persistencia JSON, seguridad y HTTP. No tiene conexión MySQL ni comparte entidades, tablas o claves foráneas con backend-admin.

Se eligieron metadatos JSON propios en el volumen persistente junto a los binarios. Así no hace falta añadir una segunda base de datos para esta etapa y el servicio arranca aunque backend-admin/MySQL estén detenidos. Los binarios nunca se guardan en MySQL. El backend conserva exclusivamente referencias, asociaciones y trabajo pendiente de compensación.

El proveedor local admite un único escritor/instancia por volumen. No se plantea almacenamiento horizontal compartido ni bloqueo distribuido. La interfaz permite una implementación futura con otro proveedor; no se implementa almacenamiento externo.

## Validación y almacenamiento

El nombre original solo se usa como metadato y nombre de descarga validado. El nombre físico deriva del UUID y de la extensión detectada. El directorio base se configura mediante FILE_STORAGE_PATH. Se rechazan rutas absolutas, separadores, traversal, controles y nombres inválidos; los UUID se convierten a directorios controlados. No se sigue un enlace simbólico como directorio de objeto ni como archivo de contenido.

JPEG/PNG se decodifican con ImageIO y WEBP con el plugin TwelveMonkeys, con límite de píxeles antes de decodificar. Los videos se validan por firmas y estructura: MP4 requiere ftyp compatible, moov con manejador de video y mdat; WEBM requiere cabecera EBML con DocType webm, pistas VP8/VP9/AV1 y cluster. Se comprueban tamaños de bloques y límites de lectura. Esta validación identifica el formato y rechaza contenedores truncados/incongruentes; no decodifica todos los fotogramas, certifica todos los codecs ni sustituye un análisis antimalware.

El streaming se limita durante la copia; el tamaño declarado por el cliente no es la autoridad. No se carga un video entero en memoria para almacenarlo o transmitirlo. El límite de tamaño del formato se comprueba sobre los bytes recibidos. Servlet también limita la petición multipart y usa temporales en disco.

Distribución interna:

```text
/app/uploads/
  staging/upload-.../       Solo cargas no publicadas
  objects/<uuid>/
    <uuid>.<extension>      Binario
    metadata.json          UUID, nombre original/interno, MIME, extensión, tamaño,
                           referencia relativa, responsable, creación, estado, SHA-256
  deleted/<uuid>.deleted   Cancelación durable, nunca se vuelve a usar esa clave
  trash/<uuid>/            Eliminación física pendiente
```

Se termina el binario, se escribe el metadato y se publica el directorio entero mediante un movimiento atómico en el mismo volumen. No hay fallback a copia parcial si el proveedor no ofrece esa operación. Cualquier error anterior elimina el temporal. Al arrancar se recuperan temporales abandonados; por eso el volumen debe tener un único escritor.

Al eliminar se persiste primero la cancelación, se retira el objeto al área privada de borrado y se limpia. Si quedan bytes por error, la operación informa indisponibilidad para conservar su reintento; una tarea local y los siguientes intentos vuelven a limpiarlos. El objeto cancelado nunca se entrega. Las marcas pequeñas de cancelación se conservan; una política de purga requeriría demostrar que no hay solicitudes tardías que puedan reutilizarlas.

La publicación atómica protege ante errores de proceso y reinicios ordinarios; no se promete una transacción distribuida ni durabilidad frente a cualquier pérdida física de disco/energía. Copias de seguridad deben incluir el volumen y las asociaciones del backend.

## Comunicación y seguridad

backend-admin utiliza RestClient con HttpClient JDK, URL fija de configuración, timeout de conexión y respuesta y sin redirecciones. Nunca utiliza una URL enviada por el usuario ni referenciaAlmacenamiento para hacer peticiones. Solo envía X-Service-Key y X-Upload-User; no reenvía JWT al otro servicio. Las respuestas de contenido se transmiten con una lista permitida de cabeceras y soporte de un Range. No se materializa todo el contenido en el heap del backend.

file-service comprueba X-Service-Key con comparación constante, deshabilita sesiones/Basic/formulario y deniega otras rutas. Actuator solo expone health sin detalles. No se registran claves, JWT ni contenidos. La clave debe tener al menos 32 caracteres y ser distinta de JWT_SECRET. La red interna no sustituye esta autenticación.

Toda autorización de recurso se hace en el backend con el usuario JWT activo. El técnico debe ser propietario y estar asignado; solo BORRADOR/OBSERVADO admiten carga/borrado. Se bloquean salida y muestreo al cambiar asociaciones, serializando con revisión. El administrador solo consulta evidencias. Las rutas administrativas de cuerpo validan pertenencia y permiten seleccionar únicamente una imagen gestionada del mismo cuerpo.

Se usa Cache-Control: no-store y X-Content-Type-Options: nosniff. Los UUID no son enlaces públicos. Una futura API pública tendrá que autorizar la publicación antes de entregar contenido; aquí no se añade ninguna.

## Consistencia entre servicios

V8 añade archivos.gestionado, imagenes_principales_cuerpo y operaciones_archivo sin tocar V1–V7. Los metadatos anteriores siguen como referencias históricas sin inventar binarios. Una clave compuesta asegura que la imagen principal pertenezca al cuerpo; al retirar la asociación del archivo se limpia la selección por FK local. No hay FK hacia file-service.

Carga:

1. Se autentica/autoriza el recurso y se confirma CARGANDO con UUID de operación en una transacción local corta.
2. Se sube al servicio usando ese UUID como Idempotency-Key, fuera de la transacción/los bloqueos del recurso.
3. Se vuelve a bloquear y autorizar el recurso, y se lee la operación con SELECT FOR UPDATE actual. Se confirma la asociación y COMPLETADA en la misma transacción.
4. Si falla la asociación, cambia el estado/permiso durante la transferencia o hay respuesta incierta, queda COMPENSAR. Se intenta DELETE idempotente; si falla, el registro durable queda para recuperación. Una carga tardía encuentra la marca de cancelación y no puede reaparecer.

Borrado:

1. Se valida propiedad/editabilidad bajo bloqueo.
2. Se retira la asociación y se confirma BORRADO_PENDIENTE en la misma transacción.
3. Se intenta el borrado remoto; 204 al completar o 202 si está en cola. No se restaura una referencia que podría apuntar a bytes ya eliminados.

La tarea de recuperación busca compensaciones, borrados pendientes y cargas abandonadas. Reintenta exclusivamente DELETE, incrementa intentos y espera 60 segundos tras un fallo. CARGANDO abandonada se reclama como COMPENSAR antes de borrar, impidiendo que el finalizador cree una referencia después. Estados terminales son COMPLETADA/CANCELADA; llamadas DELETE repetidas no cambian una operación ya terminada.

El UUID se enlaza como texto en la consulta nativa sobre VARCHAR(36), evitando la representación binaria predeterminada de parámetros UUID de Hibernate. Se descarta la instancia JPA anterior antes de esa lectura actual, como en el módulo de muestreos.

No existe commit atómico entre MySQL y filesystem. Durante una caída puede haber bytes privados pendientes de retirada, pero tienen una operación persistente y no se sirven a usuarios sin asociación. La convergencia requiere que ambos servicios y el almacenamiento vuelvan a estar disponibles. Un borrado externo al flujo autorizado, pérdida de volumen o una credencial interna comprometida requiere intervención/restauración; no se elimina una referencia automáticamente por una indisponibilidad temporal. El despliegue no replica datos ni sustituye backups.

No hay reintentos automáticos de carga. Si el cliente público pierde la respuesta después de confirmar una asociación, debe consultar la galería antes de decidir si realiza una nueva carga; la idempotencia interna no convierte automáticamente solicitudes nuevas del cliente en una única operación.

## Configuración

| Variable | Valor/uso |
|---|---|
| FILE_SERVICE_ENABLED | true en Compose; false por defecto al ejecutar solo backend |
| FILE_SERVICE_URL | http://file-service:8081 dentro de Docker |
| FILE_SERVICE_KEY | Secreto compartido, obligatorio, mínimo 32 caracteres |
| FILE_STORAGE_PATH | /app/uploads en Compose |
| FILE_MAX_IMAGE_BYTES | 10485760 (10 MiB) |
| FILE_MAX_VIDEO_BYTES | 104857600 (100 MiB) |
| FILE_MAX_IMAGE_PIXELS | 25000000 |
| FILE_MAX_UPLOAD_SIZE | 100MB, límite multipart de ambos servicios |
| FILE_MAX_REQUEST_SIZE | 101MB, incluye sobrecarga multipart |
| FILE_CONNECT_TIMEOUT_MS | 3000 |
| FILE_READ_TIMEOUT_MS | 60000 |
| FILE_ABANDONED_SECONDS | 300, mantener mayor que los tiempos de transferencia/timeout previstos |
| FILE_RECOVERY_MS | 60000, intervalo del recuperador del backend |

Al aumentar el límite del video deben ajustarse también los límites multipart. Compose monta water-files en /app/uploads; una ruta personalizada debe estar dentro de ese volumen, o se deben adaptar explícitamente el montaje y sus permisos. El Dockerfile crea el directorio con propietario no root y Docker conserva sus permisos al inicializar el volumen. No se hace chown recursivo de volúmenes existentes.

El servicio usa Java 21 y build multistage. El runtime es JRE Alpine sin usuario root; curl se añade para healthcheck. Puede compilarse con su propio Maven Wrapper y reconstruirse con Compose --no-deps sin reconstruir el backend. No hay puerto publicado al host. Para desarrollo fuera de Docker, usar un directorio escribible y configurar la URL del backend hacia el proceso local; ese modo no es la exposición Compose.

Referencias primarias: [ImageIO y soporte WEBP](https://github.com/haraldk/TwelveMonkeys), [Range en Spring MVC](https://docs.spring.io/spring/reference/web/webmvc/mvc-range.html). [API y ejemplos](../api/file-service.md).
