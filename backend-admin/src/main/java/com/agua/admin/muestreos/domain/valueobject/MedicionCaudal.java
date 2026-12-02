package com.agua.admin.muestreos.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.math.BigDecimal;

/** Entradas DECIMAL(12,6); productos exactos, sin redondeo intermedio. */
public record MedicionCaudal(
    BigDecimal ancho, BigDecimal profundidadMedia, BigDecimal velocidadMedia) {
  public MedicionCaudal {
    decimal(ancho, 6, 6, "Ancho");
    decimal(profundidadMedia, 6, 6, "Profundidad");
    decimal(velocidadMedia, 6, 6, "Velocidad");
    exigir(
        ancho.signum() > 0 && profundidadMedia.signum() > 0,
        "Ancho y profundidad deben ser mayores a cero");
    exigir(velocidadMedia.signum() >= 0, "Velocidad no puede ser negativa");
  }

  public BigDecimal areaTransversal() {
    return ancho.multiply(profundidadMedia);
  }

  public BigDecimal caudal() {
    return areaTransversal().multiply(velocidadMedia);
  }
}
