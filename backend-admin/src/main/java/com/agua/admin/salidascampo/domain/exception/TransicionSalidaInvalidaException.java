package com.agua.admin.salidascampo.domain.exception;

public class TransicionSalidaInvalidaException
    extends com.agua.admin.shared.domain.exception.ConflictoRecursoException {
  public TransicionSalidaInvalidaException(String mensaje) {
    super(mensaje);
  }
}
