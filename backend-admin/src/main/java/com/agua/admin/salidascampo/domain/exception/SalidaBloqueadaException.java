package com.agua.admin.salidascampo.domain.exception;

public class SalidaBloqueadaException
    extends com.agua.admin.shared.domain.exception.ConflictoRecursoException {
  public SalidaBloqueadaException(String mensaje) {
    super(mensaje);
  }
}
