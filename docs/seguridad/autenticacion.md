# Autenticación y gestión de usuarios

## Flujo de acceso

Administrador y técnico inician sesión en el mismo endpoint con correo y contraseña. No se envía el rol como credencial ni se elige en el login: se obtiene del usuario almacenado. El visitante público no inicia sesión y no es un rol de la base.

```mermaid
sequenceDiagram
    participant Cliente
    participant Security as Spring Security
    participant Login as Caso de uso AutenticarUsuario
    participant DB as MySQL
    participant JWT as Emisor JWT
    Cliente->>Security: POST /api/auth/login (email, password)
    Security->>Login: Validar credenciales
    Login->>DB: Usuario por correo normalizado con bloqueo
    Login->>Login: Verificar hash y estado ACTIVO
    opt Hash PBKDF2 compatible con BCrypt
        Login->>DB: Guardar BCrypt y nueva token_version
    end
    Login-->>Security: Identidad sin hash
    Security->>JWT: Emitir sesión de acceso
    JWT-->>Cliente: accessToken, Bearer, expiresIn, user
    Cliente->>Security: Authorization: Bearer token
    Security->>Security: Firma HS256, issuer, audience, iat y exp
    Security->>DB: Estado actual, rol y token_version
    Security-->>Cliente: Acceso según permisos o 401/403
```

Las peticiones no usan sesión, formulario, HTTP Basic ni cookies de autenticación. CSRF está desactivado para este contrato Bearer en cabecera. No se implementan refresh tokens, logout con lista de tokens ni recuperación de contraseña. La caducidad por defecto es 3600 segundos, configurable entre 60 y 86400.

## Endpoints implementados

| Método y ruta | Acceso | Resultado |
| --- | --- | --- |
| POST `/api/auth/login` | Sin token | 200 con JWT o 401 |
| GET `/api/auth/me` | Administrador o técnico activo | Perfil propio, 200 |
| POST `/api/usuarios` | Administrador | Alta, 201 y Location |
| GET `/api/usuarios?page=0&size=20` | Administrador | Lista paginada, máximo 100 por página |
| GET `/api/usuarios/{id}` | Administrador | Detalle, 200 o 404 |
| PUT `/api/usuarios/{id}` | Administrador | Editar datos, rol y contraseña opcional |
| PATCH `/api/usuarios/{id}/estado` | Administrador | Baja lógica o reactivación |

No hay registro público ni borrado físico. Los DTO de salida nunca incluyen hashes, contraseñas ni la versión interna de seguridad. Las solicitudes con contraseñas y las respuestas con tokens redactan su `toString`.

### Login

```http
POST /api/auth/login
Content-Type: application/json

{"email":"admin@agua.test","password":"tu-contraseña-local"}
```

```json
{
  "accessToken": "<JWT firmado>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {"id": 1, "nombre": "Administrador", "email": "admin@agua.test", "rol": "ADMINISTRADOR"}
}
```

El correo se normaliza a minúsculas y se eliminan espacios exteriores. Correo inexistente, contraseña errónea y usuario inactivo reciben el mismo error 401. Los campos inválidos o JSON inválido reciben 400. Se realiza una verificación señuelo para correos desconocidos; esto no sustituye un sistema de limitación de intentos, que queda fuera de esta etapa.

### Alta y edición

```json
{
  "nombre": "Ana",
  "apellido": "Pérez",
  "email": "ana@agua.test",
  "password": "una-contraseña-local",
  "rol": "TECNICO"
}
```

Enviar este cuerpo a POST `/api/usuarios` para crear o PUT `/api/usuarios/{id}` para editar. En PUT se puede omitir `password` o enviarlo como null para mantener el hash. El alta queda ACTIVA. La contraseña nueva requiere al menos 12 caracteres y como máximo 72 bytes UTF-8; se rechaza el exceso, sin truncamiento. El rol admite exclusivamente ADMINISTRADOR o TECNICO.

Un correo duplicado produce 409. Cambiar el rol de un usuario referenciado como técnico o administrador en el historial también produce 409: se preservan las claves foráneas compuestas de la etapa anterior. Editar nombre/apellido/correo no elimina el historial. Esta API no incorpora una política especial de último administrador; quien administre las cuentas debe conservar acceso administrativo.

### Baja y reactivación

```json
{"estado":"INACTIVO"}
```

Enviar a PATCH `/api/usuarios/{id}/estado`. Para reactivar, enviar ACTIVO. No se eliminan filas. Cada cambio de estado incrementa la versión de seguridad; reactivar no devuelve validez a los JWT anteriores. Repetir el mismo estado es idempotente. Editar un usuario también incrementa esa versión, incluidos cambios de contraseña y rol.

## Primer administrador

No se insertan cuentas ni contraseñas predeterminadas en migraciones. En una base sin usuarios se puede activar una sola vez:

```dotenv
BOOTSTRAP_ADMIN_ENABLED=true
BOOTSTRAP_ADMIN_EMAIL=admin@agua.test
BOOTSTRAP_ADMIN_PASSWORD=<contraseña local de 12 caracteres o más, máximo 72 bytes>
BOOTSTRAP_ADMIN_NOMBRE=Administrador
BOOTSTRAP_ADMIN_APELLIDO=Inicial
```

Definir los valores reales únicamente en `.env` ignorado por Git, iniciar Compose y después desactivar BOOTSTRAP_ADMIN_ENABLED. Si ya existe cualquier usuario, el bootstrap no crea ni modifica cuentas. Esta opción no recupera ni restablece contraseñas. Está pensada para el arranque inicial de la instancia de backend única de este Compose.

## JWT y revocación

La firma HS256 utiliza `JWT_SECRET`, obligatoria y sin valor por defecto: al menos 32 bytes aleatorios codificados en Base64. Se comprueban firma, algoritmo, issuer, audience, sub numérico positivo, iat, exp y versión. No se aceptan tokens sin expiración, vencidos o emitidos en el futuro. Las claves permanecen exclusivamente en backend/entorno, nunca bajo VITE_.

Claims emitidos: `sub` (ID), `iss`, `aud`, `iat`, `exp`, `jti`, `rol` y `ver`. El rol autorizado se consulta en MySQL y no se toma del claim como autoridad. Un usuario ausente, inactivo o con versión distinta obtiene 401 aunque la firma sea correcta. Cada petición autenticada requiere una lectura de usuario en MySQL: se elige revocación inmediata mediante estado/versión en lugar de aceptación completamente autónoma del JWT.

Las rutas nuevas se deniegan por defecto. Solo GET del espacio `/api/public/**` queda reservado para lectura anónima; los endpoints públicos de contenido todavía no están implementados y devuelven 404. La configuración no convierte automáticamente en públicos los datos internos. No se añade CORS para orígenes frontend ni proxy/TLS en esta etapa.

## Permisos de próximas etapas

| Funcionalidad | Administrador | Técnico | Visitante |
| --- | --- | --- | --- |
| Gestión de usuarios | Implementada | Solo perfil propio | Sin acceso |
| Localidades y cuerpos de agua | Gestión REST implementada | Sin acceso a los catálogos administrativos | Futuros endpoints de publicaciones |
| Salidas de campo | CRUD, estados y filtros implementados | Lista/detalle propios mediante JWT implementados | Sin acceso |
| Muestreos y análisis | Consulta, observación y aprobación implementadas; publicación futura | Registra/corrige/reenvía los propios dentro de sus asignaciones | Sin endpoints nuevos |
| Reportes | Consultar | Sin permiso previsto | Sin permiso previsto |

Salidas de campo, localidades y cuerpos ya tienen API. Los controladores técnicos de salidas obtienen el ID desde JWT y restringen la consulta al recurso asignado; un ID ajeno recibe 404. Muestreos/análisis ya disponen de API con identidad JWT y control de propiedad; aprobación no equivale a publicación. Publicaciones y reportes permanecen pendientes de endpoints.

## Probar desde PowerShell

```powershell
$taskLoginPassword = Read-Host 'Contraseña local' -AsSecureString
$body = @{ email='admin@agua.test'; password=[System.Net.NetworkCredential]::new('', $taskLoginPassword).Password } | ConvertTo-Json
$session = Invoke-RestMethod -Method Post -Uri 'http://localhost:18088/api/auth/login' -ContentType 'application/json' -Body $body
$headers = @{ Authorization = "Bearer $($session.accessToken)" }
Invoke-RestMethod -Uri 'http://localhost:18088/api/auth/me' -Headers $headers
Invoke-RestMethod -Uri 'http://localhost:18088/api/usuarios?page=0&size=20' -Headers $headers
```

Ajustar el puerto al `.env`. Las credenciales del ejemplo son valores introducidos localmente, no cuentas incluidas en el repositorio.

## Multimedia

Las cargas y descargas de usuarios pasan por backend-admin y sus permisos JWT sobre cada recurso. file-service solo acepta una credencial interna separada y no tiene puerto publicado. Ni la clave de servicio ni URLs directas deben entregarse al frontend. Las futuras publicaciones deberán autorizar el archivo explícitamente. [Contrato](../api/file-service.md).
