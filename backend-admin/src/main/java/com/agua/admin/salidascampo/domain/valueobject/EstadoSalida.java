package com.agua.admin.salidascampo.domain.valueobject;

import com.agua.admin.salidascampo.domain.exception.TransicionSalidaInvalidaException;

public enum EstadoSalida {
  PROGRAMADA,
  EN_PROGRESO,
  FINALIZADA,
  CANCELADA;

  /** Alias de codigo para los usos internos anteriores; no es un quinto valor ni un valor JSON. */
  @Deprecated public static final EstadoSalida EN_CURSO = EN_PROGRESO;

  public boolean terminal() {
    return this == FINALIZADA || this == CANCELADA;
  }

  public void exigirTransicion(EstadoSalida destino) {
    if (destino == null) throw new TransicionSalidaInvalidaException("Estado destino obligatorio");
    if (destino == this) return;
    boolean valida =
        this == PROGRAMADA && (destino == EN_PROGRESO || destino == CANCELADA)
            || this == EN_PROGRESO && (destino == FINALIZADA || destino == CANCELADA);
    if (!valida) throw new TransicionSalidaInvalidaException("Transicion de estado no permitida");
  }
}
