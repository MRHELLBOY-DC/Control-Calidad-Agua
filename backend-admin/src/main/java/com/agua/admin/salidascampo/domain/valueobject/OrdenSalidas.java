package com.agua.admin.salidascampo.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

public record OrdenSalidas(Campo campo, Direccion direccion) {
  public enum Campo {
    ID,
    FECHA_INICIO,
    FECHA_FIN,
    CREADO_EN,
    ACTUALIZADO_EN,
    ESTADO
  }

  public enum Direccion {
    ASC,
    DESC
  }

  public OrdenSalidas {
    requerido(campo);
    requerido(direccion);
  }
}
