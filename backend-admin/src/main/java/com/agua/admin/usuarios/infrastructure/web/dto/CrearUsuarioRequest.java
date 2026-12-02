package com.agua.admin.usuarios.infrastructure.web.dto;

import com.agua.admin.usuarios.domain.valueobject.Rol;
import jakarta.validation.constraints.*;

public record CrearUsuarioRequest(
    @NotBlank @Size(max = 100) String nombre,
    @NotBlank @Size(max = 100) String apellido,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(min = 12, max = 72) String password,
    @NotNull Rol rol) {
  public CrearUsuarioRequest {
    email = email == null ? null : email.strip();
  }

  @Override
  public String toString() {
    return "CrearUsuarioRequest[REDACTADO]";
  }
}
