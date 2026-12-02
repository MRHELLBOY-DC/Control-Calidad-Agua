# Versionado de imágenes

Etiquetas locales de CD usan el SHA Git completo:

- aquacontrol-backend:SHA
- aquacontrol-file-service:SHA
- aquacontrol-admin:SHA
- aquacontrol-public:SHA

No se requiere Docker Hub/GHCR. El SHA identifica el código aprobado; state asocia fecha y CI_RUN_ID. Ambas instancias públicas comparten el mismo tag y el smoke compara sus IDs efectivos. Solo frontend-public-1 construye; frontend-public-2 reutiliza. MySQL y Nginx conservan versiones existentes. El runner no se construye durante CD.

Los tags de verificación local `:cicd-verificacion` no representan un commit publicado y no reemplazaron los contenedores en ejecución. CD rechaza un release existente en vez de sobrescribirlo: investigar y respaldar un release fallido antes de reintentar explícitamente. No borrar automáticamente imágenes ni archivos de estado para forzar un reintento.

Reconstruir una imagen produce código nuevo. Recrear un contenedor sustituye su capa efímera. Un volumen conserva los datos aunque el contenedor se reemplace; eliminar el volumen destruye esa persistencia. MySQL y multimedia usan sus volúmenes originales; configuración Nginx viene del release versionado, certificados/variables de privados y registro del runner de su propio volumen. Es la respuesta al problema de actualizar sin perder datos/configuraciones.

Un registro privado de imágenes sería una alternativa futura para distribuir artefactos firmados; no forma parte de esta etapa. Cambiar el código de una imagen no cambia por sí solo un contenedor ya creado: necesita recreación controlada y healthchecks.
