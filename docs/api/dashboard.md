# Dashboards

GET /api/dashboard/resumen: ADMINISTRADOR activo. Devuelve departamentos, municipios, comunidades, cuerposAgua, tecnicosActivos, salidasProgramadas, salidasEnProgreso, salidasFinalizadas, muestreosPendientesRevision, muestreosAprobados, muestreosPublicados, distribucionCuerpos, ultimosMuestreos y proximasSalidas.

GET /api/tecnico/dashboard/resumen: TECNICO activo. Devuelve salidasAsignadas, salidasEnProgreso, muestreosRegistrados, borradores, pendientesRevision, observados, aprobados, publicados y proximasSalidas. Identidad exclusiva del JWT; tecnicoId enviado por cliente no cambia el alcance.

Próximas salidas: hasta cinco PROGRAMADA con fechaInicio >= hoy UTC, orden por fecha e ID. Últimos muestreos administrativos: hasta cinco, orden por realización e ID descendentes. La distribución de cuerpos usa su último análisis vigente o SIN_MUESTREOS; no cuenta todos los históricos como cuerpos diferentes. Aprobados y publicados son grupos actuales separados; publicados exige publicación vigente. Todos los conteos técnicos se restringen a su identidad o sus asignaciones mediante EXISTS para evitar duplicados.

Sin JWT:401. Rol incorrecto:403. Un técnico no puede consultar dashboard administrativo ni estadísticas de otro técnico. La API pública /api/public/estadisticas devuelve solo totales públicos, sin actividad privada de revisión ni usuarios.
