package com.agua.admin.usuarios.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.util.Base64;

/** BCrypt nuevo y PBKDF2 legado; nunca texto plano. */
public record PasswordHash(String valor) {
  public PasswordHash {
    exigir(valor != null, "Hash obligatorio");
    if (!valor.matches("\\$2[aby]\\$1[0-6]\\$[./A-Za-z0-9]{53}")) {
      String[] partes = valor.split("\\$", -1);
      exigir(
          partes.length == 4 && partes[0].equals("pbkdf2-sha256") && partes[1].equals("600000"),
          "Formato de hash invalido");
      try {
        exigir(
            Base64.getDecoder().decode(partes[2]).length == 32
                && Base64.getDecoder().decode(partes[3]).length == 32,
            "Longitud de hash o sal invalida");
      } catch (IllegalArgumentException ex) {
        throw new com.agua.admin.shared.domain.exception.ReglaNegocioException("Hash invalido");
      }
    }
  }

  @Override
  public String toString() {
    return "[HASH REDACTADO]";
  }
}
