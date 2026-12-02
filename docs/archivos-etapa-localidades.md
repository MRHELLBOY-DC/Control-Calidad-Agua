# Archivos de la etapa de localidades y cuerpos de agua

Inventario comparado con hashes registrados antes de modificar. No se reconstruyó ningún proyecto, no se duplicaron entidades y no se eliminaron archivos. El estado Git incluye archivos de etapas previas sin commit base; este inventario distingue los cambios de esta etapa.

## Modificados

- `README.md`
- `backend-admin/src/main/java/com/agua/admin/archivos/domain/port/ArchivoRepository.java`
- `backend-admin/src/main/java/com/agua/admin/archivos/infrastructure/persistence/ArchivoPersistenceAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/archivos/infrastructure/repository/ArchivoJpaRepository.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/domain/model/CuerpoAgua.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/domain/port/CuerpoAguaRepository.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/entity/CuerpoAguaEntity.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/mapper/CuerpoAguaMapper.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/persistence/CuerpoAguaPersistenceAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/repository/CuerpoAguaJpaRepository.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/domain/model/Comunidad.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/domain/model/Departamento.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/domain/model/Municipio.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/domain/port/ComunidadRepository.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/domain/port/DepartamentoRepository.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/domain/port/MunicipioRepository.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/persistence/ComunidadPersistenceAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/persistence/DepartamentoPersistenceAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/persistence/MunicipioPersistenceAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/repository/ComunidadJpaRepository.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/repository/DepartamentoJpaRepository.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/repository/MunicipioJpaRepository.java`
- `backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/ApiExceptionHandler.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java`
- `backend-admin/src/test/java/com/agua/admin/AutenticacionTest.java`
- `backend-admin/src/test/java/com/agua/admin/PersistenciaMySqlIT.java`
- `backend-admin/src/test/java/com/agua/admin/SeguridadHttpIT.java`
- `docs/arquitectura/base-de-datos.md`
- `docs/diagramas/modelo-dominio.md`
- `docs/diagramas/modelo-er.md`
- `docs/seguridad/autenticacion.md`

## Creados

- `.github/modernize/java-upgrade/.gitignore`
- `.github/modernize/java-upgrade/hooks/scripts/recordToolUse.ps1`
- `.github/modernize/java-upgrade/hooks/scripts/recordToolUse.sh`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/application/service/GestionarCuerposAguaService.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/application/usecase/ComandoCuerpoAgua.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/application/usecase/DetalleCuerpoAgua.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/application/usecase/GestionarCuerposAgua.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/domain/valueobject/FiltroCuerposAgua.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/domain/valueobject/ReferenciaMultimedia.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/web/CuerpoAguaController.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/web/dto/ArchivoReferenciaResponse.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/web/dto/CuerpoAguaRequest.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/web/dto/CuerpoAguaResponse.java`
- `backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/web/dto/ReferenciaMultimediaRequest.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/application/service/GestionarComunidadesService.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/application/service/GestionarDepartamentosService.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/application/service/GestionarMunicipiosService.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/application/usecase/GestionarComunidades.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/application/usecase/GestionarDepartamentos.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/application/usecase/GestionarMunicipios.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/ComunidadController.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/DepartamentoController.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/MunicipioController.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/dto/ComunidadRequest.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/dto/ComunidadResponse.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/dto/DepartamentoRequest.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/dto/DepartamentoResponse.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/dto/MunicipioRequest.java`
- `backend-admin/src/main/java/com/agua/admin/localidades/infrastructure/web/dto/MunicipioResponse.java`
- `backend-admin/src/main/java/com/agua/admin/shared/domain/exception/ConflictoRecursoException.java`
- `backend-admin/src/main/java/com/agua/admin/shared/domain/exception/RecursoNoEncontradoException.java`
- `backend-admin/src/main/java/com/agua/admin/shared/domain/model/Pagina.java`
- `backend-admin/src/main/java/com/agua/admin/shared/domain/valueobject/NombreGeografico.java`
- `backend-admin/src/main/java/com/agua/admin/shared/domain/valueobject/Paginacion.java`
- `backend-admin/src/main/java/com/agua/admin/shared/infrastructure/persistence/ConsultasCatalogo.java`
- `backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/dto/PaginaResponse.java`
- `backend-admin/src/main/resources/db/migration/V5__localidades_y_auditoria_cuerpos.sql`
- `backend-admin/src/test/java/com/agua/admin/CatalogosHttpIT.java`
- `backend-admin/src/test/java/com/agua/admin/GestionCuerposAguaTest.java`
- `backend-admin/src/test/java/com/agua/admin/GestionLocalidadesTest.java`
- `backend-admin/src/test/java/com/agua/admin/NombresGeograficosTest.java`
- `docs/api/localidades-y-cuerpos-agua.md`
- `docs/archivos-etapa-localidades.md`
- `docs/arquitectura/localidades-y-cuerpos-agua.md`
- `docs/verificacion-localidades.md`

Sin cambios en POM/dependencias, wrappers, configuración MySQL/JWT, Compose, Dockerfile, migraciones V1-V4, frontends, file-service, workflows ni Nginx. La configuración Security existente solo amplía las rutas administrativas permitidas; no se duplica autenticación. V5 es la única migración nueva. Los temporales, secretos y resultados target no se versionan.
