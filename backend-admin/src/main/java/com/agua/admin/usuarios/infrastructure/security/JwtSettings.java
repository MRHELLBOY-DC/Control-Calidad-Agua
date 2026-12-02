package com.agua.admin.usuarios.infrastructure.security;

import java.util.Base64;
import org.springframework.core.env.Environment;

public record JwtSettings(byte[] clave, String issuer, String audience, long segundos) {
  public JwtSettings {
    clave = clave.clone();
    if (clave.length < 32
        || issuer == null
        || issuer.isBlank()
        || audience == null
        || audience.isBlank()
        || segundos < 60
        || segundos > 86400)
      throw new IllegalArgumentException(
          "Configuracion JWT invalida: clave >=32 bytes y TTL entre 60 y 86400 segundos");
  }

  @Override
  public byte[] clave() {
    return clave.clone();
  }

  @Override
  public String toString() {
    return "JwtSettings[REDACTADO]";
  }

  public static JwtSettings desde(Environment env) {
    try {
      return new JwtSettings(
          Base64.getDecoder().decode(env.getRequiredProperty("app.jwt.secret")),
          env.getRequiredProperty("app.jwt.issuer"),
          env.getRequiredProperty("app.jwt.audience"),
          Long.parseLong(env.getRequiredProperty("app.jwt.ttl-seconds")));
    } catch (RuntimeException ex) {
      throw new IllegalArgumentException(
          "Definir JWT_SECRET Base64 de al menos 32 bytes y configuracion JWT valida");
    }
  }
}
