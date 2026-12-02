package com.agua.admin.usuarios.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.usuarios.domain.port.PasswordHasher;
import com.agua.admin.usuarios.domain.valueobject.PasswordHash;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Pbkdf2PasswordHasher implements PasswordHasher {
  private final SecureRandom random = new SecureRandom();

  public boolean coincide(char[] password, PasswordHash hash) {
    String[] partes = hash.valor().split("\\$");
    var spec = new PBEKeySpec(password, Base64.getDecoder().decode(partes[2]), 600000, 256);
    try {
      return java.security.MessageDigest.isEqual(
          Base64.getDecoder().decode(partes[3]),
          SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
    } catch (GeneralSecurityException ex) {
      throw new IllegalStateException("PBKDF2 no disponible", ex);
    } finally {
      spec.clearPassword();
    }
  }

  public PasswordHash cifrar(char[] password) {
    exigir(
        password != null && password.length >= 12, "La contrasena requiere al menos 12 caracteres");
    byte[] salt = new byte[32];
    random.nextBytes(salt);
    var spec = new PBEKeySpec(password, salt, 600000, 256);
    try {
      byte[] hash =
          SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
      return new PasswordHash(
          "pbkdf2-sha256$600000$"
              + Base64.getEncoder().encodeToString(salt)
              + "$"
              + Base64.getEncoder().encodeToString(hash));
    } catch (GeneralSecurityException ex) {
      throw new IllegalStateException("PBKDF2 no disponible", ex);
    } finally {
      spec.clearPassword();
    }
  }
}
