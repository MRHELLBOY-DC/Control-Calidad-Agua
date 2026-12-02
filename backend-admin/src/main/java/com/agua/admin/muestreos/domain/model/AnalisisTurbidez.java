package com.agua.admin.muestreos.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.domain.valueobject.ClasificacionTurbidez;
import java.math.BigDecimal;

public record AnalisisTurbidez(Long id, Long muestreoId, BigDecimal ntu) {
  public AnalisisTurbidez {
    identidad(id);
    referencia(muestreoId);
    new com.agua.admin.muestreos.domain.valueobject.MedicionTurbidez(ntu);
  }

  public ClasificacionTurbidez clasificacion() {
    return ClasificacionTurbidez.desde(ntu);
  }
}
