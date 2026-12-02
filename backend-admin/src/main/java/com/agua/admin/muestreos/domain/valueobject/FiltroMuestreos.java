package com.agua.admin.muestreos.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDate;

public record FiltroMuestreos(
    Long departamentoId,
    Long municipioId,
    Long comunidadId,
    Long cuerpoAguaId,
    Long tecnicoId,
    Long salidaCampoId,
    EstadoMuestreo estado,
    ClasificacionTurbidez clasificacion,
    LocalDate fechaDesde,
    LocalDate fechaHasta) {
  public FiltroMuestreos {
    for (Long id :
        new Long[] {
          departamentoId, municipioId, comunidadId, cuerpoAguaId, tecnicoId, salidaCampoId
        }) if (id != null) referencia(id);
    for (var fecha : new LocalDate[] {fechaDesde, fechaHasta})
      if (fecha != null)
        exigir(fecha.getYear() >= 1000 && fecha.getYear() <= 9999, "Fecha fuera del rango MySQL");
    exigir(
        fechaDesde == null || fechaHasta == null || !fechaHasta.isBefore(fechaDesde),
        "Rango de fechas invalido");
  }

  public FiltroMuestreos paraTecnico(Long id) {
    return new FiltroMuestreos(
        departamentoId,
        municipioId,
        comunidadId,
        cuerpoAguaId,
        referencia(id),
        salidaCampoId,
        estado,
        clasificacion,
        fechaDesde,
        fechaHasta);
  }

  public FiltroMuestreos porSalida(Long id) {
    return new FiltroMuestreos(
        departamentoId,
        municipioId,
        comunidadId,
        cuerpoAguaId,
        tecnicoId,
        referencia(id),
        estado,
        clasificacion,
        fechaDesde,
        fechaHasta);
  }

  public FiltroMuestreos porCuerpo(Long id) {
    return new FiltroMuestreos(
        departamentoId,
        municipioId,
        comunidadId,
        referencia(id),
        tecnicoId,
        salidaCampoId,
        estado,
        clasificacion,
        fechaDesde,
        fechaHasta);
  }
}
