# Decisiones de seguridad y compatibilidad

Se revisaron los modelos, repositorios, entidades JPA, Flyway y configuración existentes y se reejecutaron las 44 pruebas unitarias anteriores antes de modificar archivos. Se conserva Java 21, Spring Boot 4.2.0, JUnit 5, MySQL y la estructura modular. No se reconstruye ningún proyecto ni se modifican frontends o file-service.

## Dependencias

Se añaden el starter Security, el starter OAuth2 Resource Server (incluye el soporte JWT/Jose de Spring y Nimbus) y Spring Security Test. Validation ya existía y se reutiliza. No se introduce una segunda biblioteca JWT ni se fija una versión de Spring Security independiente del BOM existente.

## Límites hexagonales

- `domain`: identidad segura, versión de seguridad, hashes, estados y roles. Puertos UsuarioRepository, PasswordHasher, PasswordVerifier y TokenEmisor. Sin dependencias Spring/JPA/JWT.
- `application`: autenticar, emitir sesión y gestionar usuarios. Se reutiliza RegistrarUsuario. Las transacciones y los bloqueos permiten verificar/migrar credenciales y editar sin sobrescribir concurrentemente el usuario.
- `infrastructure.security`: integración con AuthenticationManager, JwtEncoder/Decoder y conversión JWT a autoridades actuales.
- `infrastructure.web`: DTO validados y controladores. UsuarioController tiene autorización por método además de reglas del filtro; el perfil toma el ID del JWT.
- `infrastructure.persistence`: repositorio existente ampliado y adaptador de contraseñas BCrypt con verificador PBKDF2 legado.

## Compatibilidad de datos

No se editan V1, V2 ni V3. V4 amplía el CHECK de hash para admitir BCrypt y añade `token_version` con valor inicial 0. No borra ni modifica hashes PBKDF2 ni crea cuentas.

El algoritmo nuevo es BCrypt con coste 12 y sal incorporada. El hash legado PBKDF2-HMAC-SHA256 sigue verificándose. Tras un login correcto se migra a BCrypt en transacción cuando la contraseña tiene al menos 12 caracteres y no supera 72 bytes UTF-8. Las contraseñas legadas fuera de esos límites siguen autenticando con PBKDF2, sin truncamiento ni migración automática; pueden actualizarse mediante edición administrativa. No es posible convertir un hash sin conocer la contraseña y no se realiza conversión masiva.

La comprobación SQL anterior que solo aceptaba PBKDF2 era coherente con la etapa 02; V4 la amplía como cambio de requisito. También se corrigió una descripción Maven con caracteres dañados. No se detectaron fallos funcionales en las 44 pruebas de la etapa anterior.

## Autorización y versión

Se usa el soporte Resource Server oficial para verificar Bearer JWT y se emiten tokens propios con NimbusJwtEncoder. La clave y parámetros se validan al arrancar. Hay denegación por defecto y no se confía en el rol enviado por el cliente o en un claim desactualizado. Las comprobaciones de estado/versión consultan la base de datos en cada petición.

La baja, reactivación y edición invalidan versiones anteriores. Los tokens no contienen hashes, contraseñas ni detalles de conexión. Las entidades JPA no se devuelven por HTTP. El error de login no diferencia usuario ausente, inactivo o contraseña errónea.

Localidades y salidas de campo ya disponen de API protegida. Las salidas de técnico se restringen al ID del JWT y a la asignación existente. Muestreos ya tienen registro y revisión autenticados, con propiedad por técnico; publicaciones y reportes siguen pendientes de endpoints; ver [autenticación](../seguridad/autenticacion.md) y [salidas de campo](../api/salidas-campo.md).

## Pruebas

Se mantienen JUnit 5 y los contextos programáticos. La nueva integración MockMvc usa `springSecurity()` de Spring Security Test con la cadena real y MySQL; no usa `@WithMockUser` para simular JWT ni depende de SpringExtension 7/JUnit 6. Los tests anteriores solo se actualizan para la nueva migración y para proporcionar una clave aleatoria local al contexto de prueba.

Referencias técnicas: [JWT Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html), [emisión de JWT propios](https://docs.spring.io/spring-security/reference/servlet/oauth2/), [almacenamiento de contraseñas](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html).

## Publicaciones y consultas

Solo GET /api/public/** es anónimo; cualquier escritura bajo ese prefijo se deniega. /api/publicaciones/**, /api/reportes/** y /api/dashboard/** requieren administrador. /api/tecnico/dashboard/resumen obtiene identidad del JWT. Recursos multimedia públicos comprueban asociación y visibilidad antes del proxy interno; retirar revoca solicitudes posteriores. Los artículos son texto plano, no HTML. OpenAPI deshabilitado por defecto; si se activa, /v3/api-docs y YAML exigen administrador. Ver [contrato público](../api/portal-publico.md).
