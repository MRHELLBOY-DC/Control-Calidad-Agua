package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.usuarios.application.service.*;
import com.agua.admin.usuarios.domain.exception.*;
import com.agua.admin.usuarios.domain.model.*;
import com.agua.admin.usuarios.domain.port.*;
import com.agua.admin.usuarios.domain.valueobject.*;
import com.agua.admin.usuarios.infrastructure.persistence.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;

class AutenticacionTest {
  private final BcryptPasswordHasher hasher = new BcryptPasswordHasher();

  @Test
  void bcryptRealVerificaSinGuardarTextoPlano() {
    var hash = hasher.cifrar("Password-prueba-123".toCharArray());
    assertTrue(hash.valor().startsWith("$2a$12$"));
    assertTrue(hasher.coincide("Password-prueba-123".toCharArray(), hash));
    assertFalse(hasher.coincide("otro-password-123".toCharArray(), hash));
    assertEquals("[HASH REDACTADO]", hash.toString());
  }

  @Test
  void rechazaTruncamientoBcryptConUnicode() {
    assertThrows(ReglaNegocioException.class, () -> hasher.cifrar("á".repeat(37).toCharArray()));
  }

  @Test
  void compatibilidadPbkdf2() {
    var hash = new Pbkdf2PasswordHasher().cifrar("Password-prueba-123".toCharArray());
    assertTrue(hasher.coincide("Password-prueba-123".toCharArray(), hash));
    assertFalse(hasher.coincide("otro-password-123".toCharArray(), hash));
  }

  @Test
  void autenticaYMigraHashLegadoYLimpiaClave() {
    var repo = mock(UsuarioRepository.class);
    var u = Fixtures.usuario(2, Rol.TECNICO);
    var legacy = new Pbkdf2PasswordHasher().cifrar("Password-prueba-123".toCharArray());
    var antes =
        new Usuario(
            u.id(),
            u.nombre(),
            u.apellido(),
            u.correo(),
            legacy,
            u.rol(),
            u.estado(),
            u.creadoEn(),
            u.actualizadoEn());
    when(repo.bloquearPorCorreo(u.correo())).thenReturn(Optional.of(antes));
    when(repo.guardar(any())).thenAnswer(i -> i.getArgument(0));
    var servicio =
        new AutenticarUsuarioService(
            repo,
            hasher,
            hasher,
            Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
    char[] pwd = "Password-prueba-123".toCharArray();
    var identidad = servicio.ejecutar(u.correo().valor(), pwd);
    assertEquals(u.id(), identidad.id());
    assertEquals(1, identidad.tokenVersion());
    assertArrayEquals(new char[pwd.length], pwd);
    verify(repo).guardar(argThat(v -> v.passwordHash().valor().startsWith("$2a$12$")));
  }

  @Test
  void usuarioInactivoYDesconocidoProducenMismoError() {
    var repo = mock(UsuarioRepository.class);
    var verifier = mock(PasswordVerifier.class);
    var u = Fixtures.usuario(2, Rol.TECNICO);
    var inactivo =
        new Usuario(
            u.id(),
            u.nombre(),
            u.apellido(),
            u.correo(),
            u.passwordHash(),
            u.rol(),
            EstadoUsuario.INACTIVO,
            u.creadoEn(),
            u.actualizadoEn());
    when(repo.bloquearPorCorreo(u.correo())).thenReturn(Optional.of(inactivo));
    when(repo.bloquearPorCorreo(new CorreoElectronico("no@example.test")))
        .thenReturn(Optional.empty());
    when(verifier.coincide(any(), any())).thenReturn(true);
    var servicio =
        new AutenticarUsuarioService(
            repo,
            hasher,
            verifier,
            Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
    var a =
        assertThrows(
            CredencialesInvalidasException.class,
            () -> servicio.ejecutar(u.correo().valor(), "password-1234".toCharArray()));
    var otro =
        assertThrows(
            CredencialesInvalidasException.class,
            () -> servicio.ejecutar("no@example.test", "password-1234".toCharArray()));
    assertEquals(a.getMessage(), otro.getMessage());
    verify(repo, never()).guardar(any());
  }

  @Test
  void bajaYReactivacionNoRestauranVersionAnterior() {
    var u = Fixtures.usuario(2, Rol.TECNICO);
    var ahora = LocalDateTime.of(2026, 12, 1, 0, 0);
    var baja = u.cambiarEstado(EstadoUsuario.INACTIVO, ahora);
    var alta = baja.cambiarEstado(EstadoUsuario.ACTIVO, ahora);
    assertEquals(1, baja.tokenVersion());
    assertEquals(2, alta.tokenVersion());
  }

  @Test
  void edicionInvalidaVersionYConservaFechaCreacion() {
    var u = Fixtures.usuario(2, Rol.TECNICO);
    var editado =
        u.editar(
            "Otro",
            u.apellido(),
            u.correo(),
            u.rol(),
            u.passwordHash(),
            LocalDateTime.of(2026, 12, 1, 0, 0));
    assertEquals(1, editado.tokenVersion());
    assertEquals(u.creadoEn(), editado.creadoEn());
  }

  @Test
  void noTruncaPasswordAlVerificarYConservaLegadoLargo() {
    var hash = hasher.cifrar("a".repeat(72).toCharArray());
    assertFalse(hasher.coincide(("a".repeat(72) + "b").toCharArray(), hash));
    char[] larga = "á".repeat(50).toCharArray();
    var legado = new Pbkdf2PasswordHasher().cifrar(larga);
    assertTrue(hasher.coincide(larga, legado));
    assertFalse(hasher.puedeMigrar(larga, legado));
  }
}
