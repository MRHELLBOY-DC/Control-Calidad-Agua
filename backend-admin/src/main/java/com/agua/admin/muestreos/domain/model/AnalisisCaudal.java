package com.agua.admin.muestreos.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.math.BigDecimal;

public record AnalisisCaudal(
    Long id,
    Long muestreoId,
    BigDecimal ancho,
    BigDecimal profundidadMedia,
    BigDecimal velocidadMedia) {
  public AnalisisCaudal {
    identidad(id);
    referencia(muestreoId);
    new com.agua.admin.muestreos.domain.valueobject.MedicionCaudal(
        ancho, profundidadMedia, velocidadMedia);
  }

  public BigDecimal areaTransversal() {
    return new com.agua.admin.muestreos.domain.valueobject.MedicionCaudal(
            ancho, profundidadMedia, velocidadMedia)
        .areaTransversal();
  }

  public BigDecimal caudal() {
    return new com.agua.admin.muestreos.domain.valueobject.MedicionCaudal(
            ancho, profundidadMedia, velocidadMedia)
        .caudal();
  }
}
