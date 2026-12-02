package com.agua.admin;

import java.security.SecureRandom;
import java.util.Base64;

final class TestJwtSecret {
  static final String VALUE;

  static {
    byte[] bytes = new byte[32];
    new SecureRandom().nextBytes(bytes);
    VALUE = Base64.getEncoder().encodeToString(bytes);
  }
}
