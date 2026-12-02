package com.agua.admin.usuarios.application.service;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.usuarios.application.usecase.GestionarUsuarios;
import com.agua.admin.usuarios.domain.exception.UsuarioNoEncontradoException;
import com.agua.admin.usuarios.domain.model.*;
import com.agua.admin.usuarios.domain.port.*;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarUsuariosService implements GestionarUsuarios {
  private final UsuarioRepository usuarios;
  private final PasswordHasher hasher;
  private final Clock clock;

  public GestionarUsuariosService(UsuarioRepository usuarios, PasswordHasher hasher, Clock clock) {
    this.usuarios = usuarios;
    this.hasher = hasher;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  @Transactional(readOnly = true)
  public Usuario consultar(Long id) {
    return usuarios.buscarPorId(id).orElseThrow(UsuarioNoEncontradoException::new);
  }

  @Transactional(readOnly = true)
  public PaginaUsuarios listar(int pagina, int tamano) {
    exigir(pagina >= 0 && tamano >= 1 && tamano <= 100, "Paginacion invalida");
    return usuarios.listar(pagina, tamano);
  }

  public Usuario editar(
      Long id, String nombre, String apellido, String email, Rol rol, char[] password) {
    try {
      var u = usuarios.bloquearPorId(id).orElseThrow(UsuarioNoEncontradoException::new);
      return usuarios.guardar(
          u.editar(
              nombre,
              apellido,
              new CorreoElectronico(email),
              rol,
              password == null ? u.passwordHash() : hasher.cifrar(password),
              ahora()));
    } finally {
      if (password != null) Arrays.fill(password, '\0');
    }
  }

  public Usuario cambiarEstado(Long id, EstadoUsuario estado) {
    var u = usuarios.bloquearPorId(id).orElseThrow(UsuarioNoEncontradoException::new);
    return usuarios.guardar(u.cambiarEstado(estado, ahora()));
  }
}
