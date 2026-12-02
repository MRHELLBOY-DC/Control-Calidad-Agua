package com.agua.admin.salidascampo.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDate;

public record PeriodoSalida(LocalDate inicio, LocalDate fin) {
  public PeriodoSalida {
    requerido(inicio);
    requerido(fin);
    exigir(!fin.isBefore(inicio), "La fecha final no puede ser anterior al inicio");
  }
}
