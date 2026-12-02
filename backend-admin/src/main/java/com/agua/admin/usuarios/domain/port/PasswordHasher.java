package com.agua.admin.usuarios.domain.port;

import com.agua.admin.usuarios.domain.valueobject.PasswordHash;

public interface PasswordHasher {
  PasswordHash cifrar(char[] password);
}
