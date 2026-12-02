package com.agua.admin.usuarios.application.service;

import com.agua.admin.usuarios.application.usecase.RegistrarUsuario;
import com.agua.admin.usuarios.domain.model.PoliticaCorreoUnico;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.PasswordHasher;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.CorreoElectronico;
import com.agua.admin.usuarios.domain.valueobject.EstadoUsuario;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RegistrarUsuarioService implements RegistrarUsuario {
  private final UsuarioRepository usuarios;
  private final PasswordHasher hasher;
  private final Clock clock;

  public RegistrarUsuarioService(UsuarioRepository usuarios, PasswordHasher hasher, Clock clock) {
    this.usuarios = usuarios;
    this.hasher = hasher;
    this.clock = clock;
  }

  /** Consume y limpia el array recibido; no retiene la contrasena original. */
  public Usuario ejecutar(String nombre, String apellido, String correo, char[] password, Rol rol) {
    try {
      var email = new CorreoElectronico(correo);
      new PoliticaCorreoUnico(usuarios).validarNuevo(email);
      var ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
      return usuarios.guardar(
          new Usuario(
              null,
              nombre,
              apellido,
              email,
              hasher.cifrar(password),
              rol,
              EstadoUsuario.ACTIVO,
              ahora,
              ahora));
    } finally {
      if (password != null) Arrays.fill(password, '\0');
    }
  }
}
