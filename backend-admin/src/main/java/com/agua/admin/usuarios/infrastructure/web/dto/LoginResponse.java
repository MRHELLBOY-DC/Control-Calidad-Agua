package com.agua.admin.usuarios.infrastructure.web.dto;

import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.domain.valueobject.*;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, LoginUser user) {
  public record LoginUser(Long id, String nombre, String email, Rol rol) {}

  public static LoginResponse de(TokenAcceso token, IdentidadUsuario u) {
    return new LoginResponse(
        token.valor(),
        "Bearer",
        token.expiresIn(),
        new LoginUser(u.id(), u.nombre(), u.email(), u.rol()));
  }

  @Override
  public String toString() {
    return "LoginResponse[REDACTADO]";
  }
}
