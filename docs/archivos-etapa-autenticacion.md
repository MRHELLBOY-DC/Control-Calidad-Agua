# Archivos de autenticación y gestión de usuarios

Inventario respecto al contenido existente antes de esta etapa, registrado mediante hashes. El estado Git continúa mostrando archivos no rastreados de etapas previas porque no hay un commit base. No se reconstruyó ningún proyecto.

## Modificados

- `.env.example`
- `README.md`
- `backend-admin/pom.xml`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/model/PoliticaCorreoUnico.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/model/Usuario.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/port/UsuarioRepository.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/valueobject/PasswordHash.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/entity/UsuarioEntity.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/mapper/UsuarioMapper.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/persistence/Pbkdf2PasswordHasher.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/persistence/UsuarioPersistenceAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/repository/UsuarioJpaRepository.java`
- `backend-admin/src/main/resources/application.properties`
- `backend-admin/src/test/java/com/agua/admin/BackendAdminApplicationIT.java`
- `backend-admin/src/test/java/com/agua/admin/PersistenciaMySqlIT.java`
- `docs/arquitectura/base-de-datos.md`
- `docs/diagramas/modelo-dominio.md`
- `docs/diagramas/modelo-er.md`
- `infrastructure/README.md`
- `infrastructure/compose.yaml`

## Creados

- `backend-admin/src/main/java/com/agua/admin/shared/infrastructure/web/ApiExceptionHandler.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/application/service/AutenticarUsuarioService.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/application/service/CrearSesionService.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/application/service/GestionarUsuariosService.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/application/usecase/AutenticarUsuario.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/application/usecase/CrearSesion.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/application/usecase/GestionarUsuarios.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/exception/ConflictoUsuarioException.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/exception/CredencialesInvalidasException.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/exception/UsuarioNoEncontradoException.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/model/IdentidadUsuario.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/model/PaginaUsuarios.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/port/PasswordVerifier.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/port/TokenEmisor.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/domain/valueobject/TokenAcceso.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/AuthenticationConfiguration.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/BootstrapAdminConfiguration.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/JwtConfiguration.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/configuration/SecurityConfiguration.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/persistence/BcryptPasswordHasher.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/security/CredencialesAuthenticationProvider.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/security/JwtSettings.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/security/JwtTokenAdapter.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/security/UsuarioJwtConverter.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/AuthController.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/UsuarioController.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/CrearUsuarioRequest.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/EditarUsuarioRequest.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/EstadoUsuarioRequest.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/LoginRequest.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/LoginResponse.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/UsuarioResponse.java`
- `backend-admin/src/main/java/com/agua/admin/usuarios/infrastructure/web/dto/UsuariosPageResponse.java`
- `backend-admin/src/main/resources/db/migration/V4__seguridad_usuarios.sql`
- `backend-admin/src/test/java/com/agua/admin/AutenticacionTest.java`
- `backend-admin/src/test/java/com/agua/admin/JwtTest.java`
- `backend-admin/src/test/java/com/agua/admin/SeguridadHttpIT.java`
- `backend-admin/src/test/java/com/agua/admin/TestJwtSecret.java`
- `docs/archivos-etapa-autenticacion.md`
- `docs/arquitectura/seguridad.md`
- `docs/seguridad/autenticacion.md`
- `docs/verificacion-autenticacion.md`

No se eliminaron archivos existentes. V1-V3, frontends, file-service, POM raíz, wrappers, workflows y plantilla Nginx permanecen sin cambios. Se añadió una sola migración, V4. Los reportes target, imágenes Docker y secretos temporales no son fuentes versionables.
