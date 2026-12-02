# Archivos de la etapa de muestreos

Inventario SHA-256 comparado con el estado anterior a esta etapa. El repositorio no tiene un commit base; este listado no atribuye los archivos anteriores sin seguimiento a la implementación actual. Se excluyen tmp y artefactos de compilación.

## Creados (39)

- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/AprobarMuestreoUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/AprobarMuestreoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ComandoMuestreo.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ComandoMuestreo.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/DetalleMuestreo.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/DetalleMuestreo.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/EditarMuestreoUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/EditarMuestreoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/EnviarMuestreoRevisionUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/EnviarMuestreoRevisionUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ListarMuestreosTecnicoUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ListarMuestreosTecnicoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ListarMuestreosUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ListarMuestreosUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ObservarMuestreoUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ObservarMuestreoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ObtenerMuestreoUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/ObtenerMuestreoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/RegistrarMuestreoUseCase.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/usecase/RegistrarMuestreoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/exception/AccesoMuestreoDenegadoException.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/exception/AccesoMuestreoDenegadoException.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/exception/MuestreoBloqueadoException.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/exception/MuestreoBloqueadoException.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/RevisionMuestreo.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/RevisionMuestreo.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/RevisionMuestreoRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/RevisionMuestreoRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/FiltroMuestreos.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/FiltroMuestreos.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/MedicionCaudal.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/MedicionCaudal.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/MedicionTurbidez.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/MedicionTurbidez.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/OrdenMuestreos.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/OrdenMuestreos.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/entity/RevisionMuestreoEntity.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/entity/RevisionMuestreoEntity.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/mapper/RevisionMuestreoMapper.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/mapper/RevisionMuestreoMapper.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/RevisionMuestreoPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/RevisionMuestreoPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/RevisionMuestreoJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/RevisionMuestreoJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/MuestreoController.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/MuestreoController.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/MuestreoTecnicoController.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/MuestreoTecnicoController.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/ConsultaMuestreosRequest.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/ConsultaMuestreosRequest.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/MuestreoRequest.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/MuestreoRequest.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/MuestreoResponse.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/MuestreoResponse.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/ObservarMuestreoRequest.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/web/dto/ObservarMuestreoRequest.java)
- [backend-admin/src/main/resources/db/migration/V7__muestreos_y_revisiones.sql](../backend-admin/src/main/resources/db/migration/V7__muestreos_y_revisiones.sql)
- [backend-admin/src/test/java/com/agua/admin/GestionMuestreosTest.java](../backend-admin/src/test/java/com/agua/admin/GestionMuestreosTest.java)
- [backend-admin/src/test/java/com/agua/admin/MuestreoDominioTest.java](../backend-admin/src/test/java/com/agua/admin/MuestreoDominioTest.java)
- [backend-admin/src/test/java/com/agua/admin/MuestreosHttpIT.java](../backend-admin/src/test/java/com/agua/admin/MuestreosHttpIT.java)
- [docs/api/muestreos.md](../docs/api/muestreos.md)
- [docs/archivos-etapa-muestreos.md](../docs/archivos-etapa-muestreos.md)
- [docs/arquitectura/analisis-agua.md](../docs/arquitectura/analisis-agua.md)
- [docs/diagramas/estados-muestreo.md](../docs/diagramas/estados-muestreo.md)
- [docs/diagramas/flujo-muestreos.md](../docs/diagramas/flujo-muestreos.md)
- [docs/http/muestreos.http](../docs/http/muestreos.http)
- [docs/verificacion-muestreos.md](../docs/verificacion-muestreos.md)

## Modificados (33)

- [README.md](../README.md)
- [backend-admin/src/main/java/com/agua/admin/archivos/domain/port/ArchivoRepository.java](../backend-admin/src/main/java/com/agua/admin/archivos/domain/port/ArchivoRepository.java)
- [backend-admin/src/main/java/com/agua/admin/archivos/infrastructure/persistence/ArchivoPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/archivos/infrastructure/persistence/ArchivoPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/archivos/infrastructure/repository/ArchivoJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/archivos/infrastructure/repository/ArchivoJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/application/service/RegistrarMuestreoService.java](../backend-admin/src/main/java/com/agua/admin/muestreos/application/service/RegistrarMuestreoService.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/AnalisisCaudal.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/AnalisisCaudal.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/AnalisisTurbidez.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/AnalisisTurbidez.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/Muestreo.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/model/Muestreo.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/AnalisisCaudalRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/AnalisisCaudalRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/AnalisisTurbidezRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/AnalisisTurbidezRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/MuestreoRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/port/MuestreoRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/EstadoMuestreo.java](../backend-admin/src/main/java/com/agua/admin/muestreos/domain/valueobject/EstadoMuestreo.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/entity/MuestreoEntity.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/entity/MuestreoEntity.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/mapper/MuestreoMapper.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/mapper/MuestreoMapper.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/AnalisisCaudalPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/AnalisisCaudalPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/AnalisisTurbidezPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/AnalisisTurbidezPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/MuestreoPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/persistence/MuestreoPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/AnalisisCaudalJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/AnalisisCaudalJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/AnalisisTurbidezJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/AnalisisTurbidezJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/MuestreoJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/MuestreoJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/ApiExceptionHandler.java](../backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/ApiExceptionHandler.java)
- [backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java](../backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java)
- [backend-admin/src/test/java/com/agua/admin/AnalisisCaudalTest.java](../backend-admin/src/test/java/com/agua/admin/AnalisisCaudalTest.java)
- [backend-admin/src/test/java/com/agua/admin/AnalisisTurbidezTest.java](../backend-admin/src/test/java/com/agua/admin/AnalisisTurbidezTest.java)
- [backend-admin/src/test/java/com/agua/admin/PersistenciaMySqlIT.java](../backend-admin/src/test/java/com/agua/admin/PersistenciaMySqlIT.java)
- [backend-admin/src/test/java/com/agua/admin/SalidaCampoTest.java](../backend-admin/src/test/java/com/agua/admin/SalidaCampoTest.java)
- [docs/api/salidas-campo.md](../docs/api/salidas-campo.md)
- [docs/arquitectura/base-de-datos.md](../docs/arquitectura/base-de-datos.md)
- [docs/arquitectura/seguridad.md](../docs/arquitectura/seguridad.md)
- [docs/diagramas/modelo-dominio.md](../docs/diagramas/modelo-dominio.md)
- [docs/diagramas/modelo-er.md](../docs/diagramas/modelo-er.md)
- [docs/http/salidas-campo.http](../docs/http/salidas-campo.http)
- [docs/seguridad/autenticacion.md](../docs/seguridad/autenticacion.md)

## Propósito y compatibilidad

- Dominio: se amplían Muestreo y EstadoMuestreo; se reutilizan análisis/clasificador y se añaden mediciones, filtros, orden, excepciones e historial.
- Aplicación: se amplía RegistrarMuestreoService existente; ocho contratos de caso de uso, comando y detalle.
- Persistencia: auditoría del muestreo, consultas por lotes/filtros, guardas actuales bajo bloqueo, adaptadores de revisiones y referencias.
- HTTP/seguridad: dos controladores, DTO y ampliación de reglas/errores existentes. Sin configuración JWT duplicada.
- Esquema: solo V7 nueva, sin tocar V1–V6 ni borrar información.
- Tests: dominio, Mockito, HTTP/JWT/MySQL y concurrencia. Se amplían fronteras/precisión en suites anteriores y se actualizan fixtures de periodo/revisión y expectativas de esquema.
- Documentación: API, precisión, secuencia, estados, colección HTTP, inventario y evidencia reproducible.

Frontends, file-service, infrastructure/Compose/Dockerfile, POM y workflows conservan sus hashes iniciales. No se añadieron dependencias ni se modificaron migraciones anteriores.
