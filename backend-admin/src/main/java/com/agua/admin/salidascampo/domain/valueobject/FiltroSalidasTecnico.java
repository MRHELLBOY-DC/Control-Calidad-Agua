package com.agua.admin.salidascampo.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDate;

public record FiltroSalidasTecnico(
    EstadoSalida estado, LocalDate fechaDesde, LocalDate fechaHasta) {
  public FiltroSalidasTecnico {
    if (fechaDesde != null && fechaHasta != null)
      exigir(!fechaHasta.isBefore(fechaDesde), "Rango de fechas invalido");
  }

  public FiltroSalidasCampo paraTecnico(Long id) {
    referencia(id);
    return new FiltroSalidasCampo(null, null, null, null, id, estado, fechaDesde, fechaHasta);
  }
}
