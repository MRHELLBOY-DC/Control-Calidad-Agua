package com.agua.admin.archivos.domain.exception;

public class ServicioArchivosException extends RuntimeException {
  private final int estado;

  public ServicioArchivosException(int estado, String mensaje) {
    super(mensaje);
    this.estado = estado;
  }

  public int estado() {
    return estado;
  }
}
