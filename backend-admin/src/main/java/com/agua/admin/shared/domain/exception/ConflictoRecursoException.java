package com.agua.admin.shared.domain.exception;

public class ConflictoRecursoException
    extends com.agua.admin.shared.domain.exception.ReglaNegocioException {
  public ConflictoRecursoException(String mensaje) {
    super(mensaje);
  }
}
