package com.agua.admin.usuarios.domain.exception;

public class UsuarioNoEncontradoException extends RuntimeException {
  public UsuarioNoEncontradoException() {
    super("Usuario no encontrado");
  }
}
