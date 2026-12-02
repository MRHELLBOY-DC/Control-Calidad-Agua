package com.agua.admin.usuarios.domain.valueobject;

public record TokenAcceso(String valor, long expiresIn) {
  @Override
  public String toString() {
    return "[TOKEN REDACTADO]";
  }
}
