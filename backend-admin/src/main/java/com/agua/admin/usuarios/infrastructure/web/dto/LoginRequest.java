package com.agua.admin.usuarios.infrastructure.web.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(
    @NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 1024) String password) {
  public LoginRequest {
    email = email == null ? null : email.strip();
  }

  @Override
  public String toString() {
    return "LoginRequest[REDACTADO]";
  }
}
