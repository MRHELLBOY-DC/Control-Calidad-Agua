# Archivos de la etapa de salidas de campo

Comparación SHA-256 con el inventario tomado antes de modificar el proyecto. El repositorio todavía no tiene un commit base; por ello no se atribuye todo su contenido sin seguimiento a esta etapa. Los archivos de tmp y los artefactos target se excluyen.

## Creados (32)

- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/service/ProgramacionSalidasService.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/service/ProgramacionSalidasService.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/CambiarEstadoSalidaCampoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/CambiarEstadoSalidaCampoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/CrearSalidaCampoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/CrearSalidaCampoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/DetalleSalidaCampo.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/DetalleSalidaCampo.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/EditarSalidaCampoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/EditarSalidaCampoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/EliminarSalidaCampoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/EliminarSalidaCampoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ListarSalidasCampoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ListarSalidasCampoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ListarSalidasTecnicoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ListarSalidasTecnicoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ObtenerSalidaCampoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ObtenerSalidaCampoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ObtenerSalidaTecnicoUseCase.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/application/usecase/ObtenerSalidaTecnicoUseCase.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/exception/AccesoSalidaDenegadoException.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/exception/AccesoSalidaDenegadoException.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/exception/SalidaBloqueadaException.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/exception/SalidaBloqueadaException.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/exception/TransicionSalidaInvalidaException.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/exception/TransicionSalidaInvalidaException.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/FiltroSalidasCampo.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/FiltroSalidasCampo.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/FiltroSalidasTecnico.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/FiltroSalidasTecnico.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/OrdenSalidas.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/OrdenSalidas.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/PlanSalida.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/PlanSalida.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/SalidaCampoController.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/SalidaCampoController.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/SalidaCampoTecnicoController.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/SalidaCampoTecnicoController.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/EstadoSalidaRequest.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/EstadoSalidaRequest.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/OrdenSalidaRequest.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/OrdenSalidaRequest.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/PlanSalidaRequest.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/PlanSalidaRequest.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/SalidaCampoResponse.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/web/dto/SalidaCampoResponse.java)
- [backend-admin/src/main/resources/db/migration/V6__gestion_salidas_campo.sql](../backend-admin/src/main/resources/db/migration/V6__gestion_salidas_campo.sql)
- [backend-admin/src/test/java/com/agua/admin/EstadosSalidaTest.java](../backend-admin/src/test/java/com/agua/admin/EstadosSalidaTest.java)
- [backend-admin/src/test/java/com/agua/admin/ProgramacionSalidasTest.java](../backend-admin/src/test/java/com/agua/admin/ProgramacionSalidasTest.java)
- [backend-admin/src/test/java/com/agua/admin/SalidasCampoHttpIT.java](../backend-admin/src/test/java/com/agua/admin/SalidasCampoHttpIT.java)
- [docs/api/salidas-campo.md](../docs/api/salidas-campo.md)
- [docs/archivos-etapa-salidas-campo.md](../docs/archivos-etapa-salidas-campo.md)
- [docs/diagramas/salidas-campo.md](../docs/diagramas/salidas-campo.md)
- [docs/http/salidas-campo.http](../docs/http/salidas-campo.http)
- [docs/verificacion-salidas-campo.md](../docs/verificacion-salidas-campo.md)

## Modificados (21)

- [README.md](../README.md)
- [backend-admin/src/main/java/com/agua/admin/cuerposagua/domain/port/CuerpoAguaRepository.java](../backend-admin/src/main/java/com/agua/admin/cuerposagua/domain/port/CuerpoAguaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/persistence/CuerpoAguaPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/cuerposagua/infrastructure/persistence/CuerpoAguaPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/MuestreoJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/muestreos/infrastructure/repository/MuestreoJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/model/SalidaCampo.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/model/SalidaCampo.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/port/SalidaCampoRepository.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/port/SalidaCampoRepository.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/EstadoSalida.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/domain/valueobject/EstadoSalida.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/entity/SalidaCampoEntity.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/entity/SalidaCampoEntity.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/mapper/SalidaCampoMapper.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/mapper/SalidaCampoMapper.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/persistence/SalidaCampoPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/persistence/SalidaCampoPersistenceAdapter.java)
- [backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/repository/SalidaCampoJpaRepository.java](../backend-admin/src/main/java/com/agua/admin/salidascampo/infrastructure/repository/SalidaCampoJpaRepository.java)
- [backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/ApiExceptionHandler.java](../backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/ApiExceptionHandler.java)
- [backend-admin/src/main/java/com/agua/admin/usuarios/domain/port/UsuarioRepository.java](../backend-admin/src/main/java/com/agua/admin/usuarios/domain/port/UsuarioRepository.java)
- [backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java](../backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java)
- [backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/persistence/UsuarioPersistenceAdapter.java](../backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/persistence/UsuarioPersistenceAdapter.java)
- [backend-admin/src/test/java/com/agua/admin/PersistenciaMySqlIT.java](../backend-admin/src/test/java/com/agua/admin/PersistenciaMySqlIT.java)
- [docs/arquitectura/base-de-datos.md](../docs/arquitectura/base-de-datos.md)
- [docs/arquitectura/seguridad.md](../docs/arquitectura/seguridad.md)
- [docs/diagramas/modelo-dominio.md](../docs/diagramas/modelo-dominio.md)
- [docs/diagramas/modelo-er.md](../docs/diagramas/modelo-er.md)
- [docs/seguridad/autenticacion.md](../docs/seguridad/autenticacion.md)

## Propósito

- Dominio: plan, filtros, orden, excepciones, transiciones, auditoría y reglas de acceso/bloqueo en el agregado existente.
- Aplicación: ocho contratos de caso de uso, servicio coordinador y proyección de detalle.
- Infraestructura: dos controladores, DTO, repositorio con filtros, adaptador transaccional, carga por lotes, configuración de permisos y errores. Se ampliaron los puertos existentes de usuarios y cuerpos para consultas por IDs.
- Persistencia: exclusivamente V6 nueva; V1–V5 intactas. El test anterior solo cambia su expectativa de versión a 6.
- Tests: dos suites unitarias y una suite HTTP/MySQL adicionales.
- Documentación: contrato, secuencia/estados, peticiones HTTP, verificación, inventario y actualización de modelos/seguridad/README.

No se modificaron frontends, file-service, POM, Dockerfile/Compose ni workflows. No se agregaron dependencias. El adaptador y las entidades de salidas existentes se ampliaron, sin duplicarlos.
