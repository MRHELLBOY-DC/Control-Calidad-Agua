package com.agua.admin.usuarios.application.service;

import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.usuarios.application.usecase.AutenticarUsuario;
import com.agua.admin.usuarios.domain.exception.CredencialesInvalidasException;
import com.agua.admin.usuarios.domain.model.*;
import com.agua.admin.usuarios.domain.port.*;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AutenticarUsuarioService implements AutenticarUsuario {
  private final UsuarioRepository usuarios;
  private final PasswordHasher hasher;
  private final PasswordVerifier verifier;
  private final Clock clock;
  private final PasswordHash hashSenuelo;

  public AutenticarUsuarioService(
      UsuarioRepository usuarios, PasswordHasher hasher, PasswordVerifier verifier, Clock clock) {
    this.usuarios = usuarios;
    this.hasher = hasher;
    this.verifier = verifier;
    this.clock = clock;
    char[] aleatoria = UUID.randomUUID().toString().toCharArray();
    try {
      this.hashSenuelo = hasher.cifrar(aleatoria);
    } finally {
      Arrays.fill(aleatoria, '\0');
    }
  }

  public IdentidadUsuario ejecutar(String email, char[] password) {
    try {
      CorreoElectronico correo;
      try {
        correo = new CorreoElectronico(email);
      } catch (ReglaNegocioException ex) {
        verifier.coincide(password, hashSenuelo);
        throw new CredencialesInvalidasException();
      }
      var encontrado = usuarios.bloquearPorCorreo(correo);
      boolean coincide =
          verifier.coincide(password, encontrado.map(Usuario::passwordHash).orElse(hashSenuelo));
      if (encontrado.isEmpty() || !coincide || encontrado.get().estado() != EstadoUsuario.ACTIVO)
        throw new CredencialesInvalidasException();
      var u = encontrado.get();
      if (verifier.puedeMigrar(password, u.passwordHash())) {
        u =
            usuarios.guardar(
                u.editar(
                    u.nombre(),
                    u.apellido(),
                    u.correo(),
                    u.rol(),
                    hasher.cifrar(password),
                    LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS)));
      }
      return IdentidadUsuario.de(u);
    } finally {
      if (password != null) Arrays.fill(password, '\0');
    }
  }
}
