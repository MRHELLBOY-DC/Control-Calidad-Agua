package com.agua.admin.usuarios.domain.port;

import com.agua.admin.usuarios.domain.valueobject.PasswordHash;

public interface PasswordVerifier {
  boolean coincide(char[] password, PasswordHash hash);

  boolean puedeMigrar(char[] password, PasswordHash hash);
}
