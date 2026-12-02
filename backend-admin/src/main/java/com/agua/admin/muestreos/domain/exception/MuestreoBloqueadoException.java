package com.agua.admin.muestreos.domain.exception;

public class MuestreoBloqueadoException
    extends com.agua.admin.shared.domain.exception.ConflictoRecursoException {
  public MuestreoBloqueadoException(String mensaje) {
    super(mensaje);
  }
}
