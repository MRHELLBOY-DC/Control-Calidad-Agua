package com.agua.admin.muestreos.domain.exception;

public class AccesoMuestreoDenegadoException extends RuntimeException {
  public AccesoMuestreoDenegadoException() {
    super("Acceso denegado");
  }
}
