package com.agua.admin.publicaciones.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDate;

public record FiltroPublicaciones(
    Long cuerpoAguaId, EstadoPublicacion estado, LocalDate fechaInicio, LocalDate fechaFin) {
  public FiltroPublicaciones {
    if (cuerpoAguaId != null) referencia(cuerpoAguaId);
    exigir(
        fechaInicio == null || fechaFin == null || !fechaFin.isBefore(fechaInicio),
        "Fechas invalidas");
  }
}
