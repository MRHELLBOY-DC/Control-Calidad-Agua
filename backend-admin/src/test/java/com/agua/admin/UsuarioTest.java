package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.usuarios.application.service.RegistrarUsuarioService;
import com.agua.admin.usuarios.domain.port.*;
import com.agua.admin.usuarios.domain.valueobject.*;
import com.agua.admin.usuarios.infrastructure.persistence.Pbkdf2PasswordHasher;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class UsuarioTest {
  @Test
  void normalizaCorreo() {
    assertEquals("ana@example.test", new CorreoElectronico(" Ana@EXAMPLE.test ").valor());
  }

  @Test
  void rechazaCorreoInvalido() {
    assertThrows(ReglaNegocioException.class, () -> new CorreoElectronico("no-es-correo"));
  }

  @Test
  void noAceptaPasswordEnTextoPlano() {
    assertThrows(ReglaNegocioException.class, () -> new PasswordHash("password-en-claro"));
  }

  @Test
  void hashesConSalDiferenteYRedactados() {
    var h = new Pbkdf2PasswordHasher();
    var a = h.cifrar("Password-de-prueba-123".toCharArray());
    var b = h.cifrar("Password-de-prueba-123".toCharArray());
    assertNotEquals(a.valor(), b.valor());
    assertFalse(a.valor().contains("Password"));
    assertEquals("[HASH REDACTADO]", a.toString());
  }

  @Test
  void rechazaDuplicadoSinPersistirNiCifrarYLimpiaPassword() {
    var repo = mock(UsuarioRepository.class);
    var h = mock(PasswordHasher.class);
    when(repo.existeCorreo(new CorreoElectronico("ana@example.test"))).thenReturn(true);
    char[] clave = "Password-de-prueba-123".toCharArray();
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new RegistrarUsuarioService(repo, h, Clock.systemUTC())
                .ejecutar("Ana", "Perez", "ana@example.test", clave, Rol.TECNICO));
    verifyNoInteractions(h);
    verify(repo, never()).guardar(any());
    assertArrayEquals(new char[clave.length], clave);
  }

  @Test
  void registroSoloEnviaHashAlPuerto() {
    var repo = mock(UsuarioRepository.class);
    var h = new Pbkdf2PasswordHasher();
    when(repo.guardar(any())).thenAnswer(i -> i.getArgument(0));
    char[] clave = "Password-de-prueba-123".toCharArray();
    var u =
        new RegistrarUsuarioService(repo, h, Clock.systemUTC())
            .ejecutar("Ana", "Perez", "ana@example.test", clave, Rol.TECNICO);
    assertTrue(u.passwordHash().valor().startsWith("pbkdf2-sha256$600000$"));
    assertArrayEquals(new char[clave.length], clave);
  }
}
