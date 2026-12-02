package com.agua.admin.usuarios.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.usuarios.domain.port.*;
import com.agua.admin.usuarios.domain.valueobject.PasswordHash;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BcryptPasswordHasher implements PasswordHasher, PasswordVerifier {
  private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);
  private final Pbkdf2PasswordHasher legado = new Pbkdf2PasswordHasher();

  private int bytes(char[] password) {
    return StandardCharsets.UTF_8.encode(CharBuffer.wrap(password)).remaining();
  }

  public PasswordHash cifrar(char[] password) {
    exigir(
        password != null && password.length >= 12 && bytes(password) <= 72,
        "La contrasena requiere al menos 12 caracteres y como maximo 72 bytes UTF-8");
    return new PasswordHash(bcrypt.encode(CharBuffer.wrap(password)));
  }

  public boolean coincide(char[] password, PasswordHash hash) {
    if (password == null) return false;
    if (hash.valor().startsWith("pbkdf2-sha256$")) return legado.coincide(password, hash);
    return bytes(password) <= 72 && bcrypt.matches(CharBuffer.wrap(password), hash.valor());
  }

  public boolean puedeMigrar(char[] password, PasswordHash hash) {
    return hash.valor().startsWith("pbkdf2-sha256$")
        && password.length >= 12
        && bytes(password) <= 72;
  }
}
