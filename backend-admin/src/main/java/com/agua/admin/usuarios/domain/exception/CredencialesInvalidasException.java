package com.agua.admin.usuarios.domain.exception;

public class CredencialesInvalidasException extends RuntimeException {
  public CredencialesInvalidasException() {
    super("Credenciales invalidas");
  }
}
