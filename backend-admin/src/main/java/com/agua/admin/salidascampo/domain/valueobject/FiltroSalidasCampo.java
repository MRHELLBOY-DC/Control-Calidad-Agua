package com.agua.admin.salidascampo.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDate;

public record FiltroSalidasCampo(
    Long departamentoId,
    Long municipioId,
    Long comunidadId,
    Long cuerpoAguaId,
    Long tecnicoId,
    EstadoSalida estado,
    LocalDate fechaDesde,
    LocalDate fechaHasta) {
  public FiltroSalidasCampo {
    if (departamentoId != null) referencia(departamentoId);
    if (municipioId != null) referencia(municipioId);
    if (comunidadId != null) referencia(comunidadId);
    if (cuerpoAguaId != null) referencia(cuerpoAguaId);
    if (tecnicoId != null) referencia(tecnicoId);
    if (fechaDesde != null && fechaHasta != null)
      exigir(!fechaHasta.isBefore(fechaDesde), "Rango de fechas invalido");
  }
}
