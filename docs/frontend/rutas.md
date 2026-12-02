# Rutas de frontend-admin

Todas las rutas salvo /login requieren sesión. / redirige al espacio según el rol. /sin-permiso informa denegación. Una recarga completa vuelve al login por la estrategia de sesión en memoria.

| Ruta | Rol | API principal real |
|---|---|---|
| /login | Sin sesión | POST /api/auth/login; GET /api/auth/me |
| /dashboard | ADMINISTRADOR | GET /api/dashboard/resumen |
| /usuarios | ADMINISTRADOR | /api/usuarios; /{id}; PATCH /{id}/estado |
| /departamentos | ADMINISTRADOR | /api/departamentos |
| /municipios | ADMINISTRADOR | /api/municipios |
| /comunidades | ADMINISTRADOR | /api/comunidades |
| /cuerpos-agua | ADMINISTRADOR | /api/cuerpos-agua |
| /cuerpos-agua/:id | ADMINISTRADOR | /api/cuerpos-agua/{id}, /archivos, /muestreos |
| /salidas-campo | ADMINISTRADOR | /api/salidas-campo |
| /salidas-campo/nueva | ADMINISTRADOR | POST /api/salidas-campo |
| /salidas-campo/:id/editar | ADMINISTRADOR | GET/PUT /api/salidas-campo/{id} |
| /salidas-campo/:id | ADMINISTRADOR | /api/salidas-campo/{id}; PATCH /estado; DELETE cuando se permite |
| /muestreos | ADMINISTRADOR | GET /api/muestreos |
| /muestreos/:id | ADMINISTRADOR | GET /api/muestreos/{id}; PATCH /aprobar o /observar |
| /publicaciones | ADMINISTRADOR | /api/publicaciones; /{id}/retirar; /{id}/republicar; /api/muestreos/pendientes-publicacion |
| /reportes | ADMINISTRADOR | /api/reportes/comunidades, cuerpos-agua, turbidez, caudal, salidas-campo, tecnicos |
| /tecnico/dashboard | TECNICO | GET /api/tecnico/dashboard/resumen |
| /tecnico/salidas-campo | TECNICO | GET /api/tecnico/salidas-campo |
| /tecnico/salidas-campo/:id | TECNICO | GET asignada y /muestreos propios |
| /tecnico/muestreos | TECNICO | GET /api/tecnico/muestreos |
| /tecnico/muestreos/nuevo | TECNICO | POST /api/tecnico/muestreos; salidaId opcional en URL del frontend |
| /tecnico/muestreos/:id/editar | TECNICO | PUT /api/tecnico/muestreos/{id} |
| /tecnico/muestreos/:id | TECNICO | GET detalle; PATCH /enviar-revision; /archivos |

Departamento → Municipio → Comunidad usa departamentoId/municipioId reales. Muestreos y salidas usan fechaDesde/fechaHasta; reportes usan fechaInicio/fechaFin. El cliente no envía tecnicoId para decidir alcance técnico. Las rutas técnicas nunca consultan listados administrativos de usuarios o localidades.

Contratos detallados: [usuarios/autenticación](../arquitectura/seguridad.md), [localidades/cuerpos](../api/localidades-y-cuerpos-agua.md), [salidas](../api/salidas-campo.md), [muestreos](../api/muestreos.md), [multimedia](../api/file-service.md), [publicaciones](../api/publicaciones.md), [reportes](../api/reportes.md), [dashboards](../api/dashboard.md). Se conservaron sus nombres de propiedades y reglas.
