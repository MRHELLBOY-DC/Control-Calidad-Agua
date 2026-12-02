package com.agua.admin.muestreos.domain.valueobject;

import com.agua.admin.muestreos.domain.exception.MuestreoBloqueadoException;

public enum EstadoMuestreo {
  BORRADOR,
  PENDIENTE_REVISION,
  OBSERVADO,
  APROBADO,
  PUBLICADO;

  /** Alias de codigo legado; no es un valor JSON ni un estado adicional. */
  @Deprecated public static final EstadoMuestreo PENDIENTE = PENDIENTE_REVISION;

  public boolean editable() {
    return this == BORRADOR || this == OBSERVADO;
  }

  public void exigirEditable() {
    if (!editable())
      throw new MuestreoBloqueadoException("Solo se editan muestreos BORRADOR u OBSERVADO");
  }

  public void exigirTransicion(EstadoMuestreo siguiente) {
    boolean valida =
        (this == BORRADOR || this == OBSERVADO) && siguiente == PENDIENTE_REVISION
            || this == PENDIENTE_REVISION && (siguiente == OBSERVADO || siguiente == APROBADO)
            || this == APROBADO && siguiente == PUBLICADO
            || this == PUBLICADO && siguiente == APROBADO;
    if (!valida) throw new MuestreoBloqueadoException("Transicion de muestreo no permitida");
  }
}
