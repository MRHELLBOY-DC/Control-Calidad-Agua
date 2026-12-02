package com.agua.files.archivos.domain.exception;

public class ArchivoException extends RuntimeException {
  public enum Motivo {
    INVALIDO,
    FORMATO,
    TAMANO,
    NO_ENCONTRADO,
    CONFLICTO,
    ALMACENAMIENTO
  }

  private final Motivo motivo;

  public ArchivoException(Motivo motivo, String mensaje) {
    super(mensaje);
    this.motivo = motivo;
  }

  public Motivo motivo() {
    return motivo;
  }
}
