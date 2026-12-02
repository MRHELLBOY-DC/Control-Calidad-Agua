package com.agua.admin.usuarios.domain.exception;

public class ConflictoUsuarioException
    extends com.agua.admin.shared.domain.exception.ReglaNegocioException {
  public ConflictoUsuarioException(String mensaje) {
    super(mensaje);
  }
}
