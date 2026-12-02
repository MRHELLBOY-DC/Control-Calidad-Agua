package com.agua.admin.cuerposagua.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.math.BigDecimal;

public record Coordenadas(BigDecimal latitud, BigDecimal longitud) {
  public Coordenadas {
    decimal(latitud, 3, 7, "Latitud");
    decimal(longitud, 3, 7, "Longitud");
    exigir(latitud.abs().compareTo(new BigDecimal("90")) <= 0, "Latitud fuera de rango");
    exigir(longitud.abs().compareTo(new BigDecimal("180")) <= 0, "Longitud fuera de rango");
  }
}
