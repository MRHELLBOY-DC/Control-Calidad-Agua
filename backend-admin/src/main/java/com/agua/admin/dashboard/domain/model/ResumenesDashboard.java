package com.agua.admin.dashboard.domain.model;

import java.time.*;
import java.util.*;

public final class ResumenesDashboard {
  private ResumenesDashboard() {}

  public record MuestreoReciente(
      Long id,
      Long cuerpoAguaId,
      String cuerpoAgua,
      Long tecnicoId,
      LocalDateTime fechaMuestreo,
      String estado) {}

  public record ProximaSalida(
      Long id, String descripcion, LocalDate fechaInicio, LocalDate fechaFin, String estado) {}

  public record Administrador(
      long departamentos,
      long municipios,
      long comunidades,
      long cuerposAgua,
      long tecnicosActivos,
      long salidasProgramadas,
      long salidasEnProgreso,
      long salidasFinalizadas,
      long muestreosPendientesRevision,
      long muestreosAprobados,
      long muestreosPublicados,
      Map<String, Long> distribucionCuerpos,
      List<MuestreoReciente> ultimosMuestreos,
      List<ProximaSalida> proximasSalidas) {
    public Administrador {
      distribucionCuerpos = Map.copyOf(distribucionCuerpos);
      ultimosMuestreos = List.copyOf(ultimosMuestreos);
      proximasSalidas = List.copyOf(proximasSalidas);
    }
  }

  public record Tecnico(
      long salidasAsignadas,
      long salidasEnProgreso,
      long muestreosRegistrados,
      long borradores,
      long pendientesRevision,
      long observados,
      long aprobados,
      long publicados,
      List<ProximaSalida> proximasSalidas) {
    public Tecnico {
      proximasSalidas = List.copyOf(proximasSalidas);
    }
  }
}
