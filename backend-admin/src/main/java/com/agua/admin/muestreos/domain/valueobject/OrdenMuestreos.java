package com.agua.admin.muestreos.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

public record OrdenMuestreos(Campo campo, Direccion direccion) {
  public enum Campo {
    ID,
    FECHA_MUESTREO,
    CREADO_EN,
    ACTUALIZADO_EN,
    ESTADO
  }

  public enum Direccion {
    ASC,
    DESC
  }

  public OrdenMuestreos {
    requerido(campo);
    requerido(direccion);
  }
}
