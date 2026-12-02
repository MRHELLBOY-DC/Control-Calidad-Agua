package com.agua.admin.muestreos.domain.valueobject;

import java.math.BigDecimal;

public record MedicionTurbidez(BigDecimal ntu) {
  public MedicionTurbidez {
    ClasificacionTurbidez.desde(ntu);
  }

  public ClasificacionTurbidez clasificacion() {
    return ClasificacionTurbidez.desde(ntu);
  }
}
