# Autenticación del frontend

POST /api/auth/login recibe email/password. Tras obtener accessToken/expiresIn se consulta GET /api/auth/me para obtener nombre, apellido, rol y estado actuales. Solo se aceptan usuarios activos. El rol determina el dashboard y el menú; ProtectedRoute y RoleGuard protegen las pantallas. El backend valida permisos y pertenencia en cada recurso, aunque el usuario manipule la URL.

El JWT se mantiene exclusivamente en una variable de módulo en memoria. No se usa localStorage, sessionStorage, IndexedDB ni cookies; tampoco se guarda la contraseña. Recargar o abrir otra pestaña requiere iniciar sesión. El servidor no ofrece refresh token ni logout remoto; cerrar sesión invalida el estado local y deja que el JWT anterior expire según el contrato existente. Cambios de rol/estado/token_version siguen sujetos a la validación del backend.

Axios añade Authorization: Bearer para llamadas al backend. Un temporizador usa expiresIn para cerrar sesión y avisar expiración. Un401 de recursos privados también borra sesión, cancela consultas y limpia QueryClient; un401 de login se muestra como credenciales inválidas. Se etiqueta la generación de sesión de la petición para que una respuesta401 tardía de una sesión anterior no cierre una sesión nueva. Al salir se limpia la caché de todas las consultas privadas y los blobs se revocan al desmontarse. No hay reintentos automáticos de mutaciones o cargas.

Esto reduce la persistencia accidental del JWT, pero no impide que JavaScript malicioso ejecutado en el mismo origen lea datos de una sesión activa. No se renderiza HTML arbitrario; los artículos son nodos de texto. Las variables VITE son públicas, incluida una clave de Google Maps destinada al navegador y restringida por origen/API. Las credenciales internas de file-service, MySQL y firma JWT nunca se incluyen en el frontend.

No se añaden parámetros token en URL de imágenes/videos. Axios obtiene el contenido con Bearer y genera URL blob revocable. Los videos completos se cargan bajo demanda; esta etapa no añade Service Worker para streaming autenticado. El límite configurable por video acota la memoria, pero puede ser significativo en móviles. El backend conserva su implementación Range.

Mensajes en español para400/401/403/404/409/413/415/500/503 y fallos de red. Detalles de negocio se muestran como texto, sin HTML; fallos del servidor usan mensajes genéricos. La producción con mismo origen y transporte TLS se configurará en la etapa de proxy/certificados, fuera del alcance actual.
