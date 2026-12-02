package com.agua.admin.muestreos.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.math.BigDecimal;

/** Rangos provisionales del proyecto; no certifican potabilidad. */
public enum ClasificacionTurbidez {
  MUY_CLARA,
  CLARA,
  LIGERAMENTE_TURBIA,
  TURBIA,
  MUY_TURBIA;

  public static ClasificacionTurbidez desde(BigDecimal ntu) {
    decimal(ntu, 12, 6, "NTU");
    exigir(ntu.signum() >= 0, "NTU no puede ser negativo");
    if (ntu.compareTo(BigDecimal.ONE) < 0) return MUY_CLARA;
    if (ntu.compareTo(new BigDecimal("5")) < 0) return CLARA;
    if (ntu.compareTo(new BigDecimal("10")) < 0) return LIGERAMENTE_TURBIA;
    if (ntu.compareTo(new BigDecimal("50")) <= 0) return TURBIA;
    return MUY_TURBIA;
  }
}
