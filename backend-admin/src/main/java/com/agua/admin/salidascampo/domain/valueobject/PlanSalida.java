package com.agua.admin.salidascampo.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDate;
import java.util.*;

public record PlanSalida(
    String descripcion,
    LocalDate fechaInicio,
    LocalDate fechaFin,
    List<Long> tecnicosIds,
    List<Long> cuerposAguaIds) {
  public PlanSalida {
    descripcion = texto(descripcion, 2000, "Descripcion");
    new PeriodoSalida(fechaInicio, fechaFin);
    tecnicosIds = validar(tecnicosIds, "tecnicos");
    cuerposAguaIds = validar(cuerposAguaIds, "cuerpos de agua");
  }

  private static List<Long> validar(List<Long> ids, String campo) {
    exigir(
        ids != null && !ids.isEmpty() && ids.size() <= 100, "Debe asignar entre 1 y 100 " + campo);
    ids.forEach(com.agua.admin.shared.domain.valueobject.Validaciones::referencia);
    exigir(new HashSet<>(ids).size() == ids.size(), "Asignaciones duplicadas de " + campo);
    return List.copyOf(ids);
  }

  public PeriodoSalida periodo() {
    return new PeriodoSalida(fechaInicio, fechaFin);
  }
}
