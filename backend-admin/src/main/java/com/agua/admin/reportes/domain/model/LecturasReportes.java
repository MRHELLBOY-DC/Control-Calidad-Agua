package com.agua.admin.reportes.domain.model;

import java.math.BigDecimal;
import java.time.*;
import java.util.Map;

public final class LecturasReportes {
  private LecturasReportes() {}

  public record Indicadores(
      long cuerposAgua,
      long salidasCampo,
      long muestreos,
      long analisisCompletos,
      long aprobados,
      long publicados,
      long pendientesRevision,
      long observados,
      long borradores,
      long turbidezRegistrados,
      long caudalRegistrados,
      BigDecimal promedioTurbidez,
      BigDecimal promedioCaudal,
      LocalDateTime ultimoMuestreo,
      Map<String, Long> distribucionTurbidez) {
    public Indicadores {
      distribucionTurbidez = Map.copyOf(distribucionTurbidez);
    }
  }

  public record Territorial(
      Long id,
      Long departamentoId,
      String departamento,
      Long municipioId,
      String municipio,
      Long comunidadId,
      String comunidad,
      Long cuerpoAguaId,
      String cuerpoAgua,
      Indicadores indicadores) {}

  public record Medicion(
      Long muestreoId,
      Long cuerpoAguaId,
      String cuerpoAgua,
      Long comunidadId,
      String comunidad,
      Long tecnicoId,
      String tecnico,
      LocalDateTime fechaMuestreo,
      String estado,
      BigDecimal ntu,
      String clasificacion,
      BigDecimal ancho,
      BigDecimal profundidadMedia,
      BigDecimal velocidadMedia,
      BigDecimal areaTransversal,
      BigDecimal caudal,
      boolean publicacionVigente) {}

  public record Salida(
      Long id,
      String descripcion,
      LocalDate fechaInicio,
      LocalDate fechaFin,
      String estado,
      long tecnicosAsignados,
      long cuerposAsignados,
      long muestreos,
      long aprobados,
      long publicados) {}

  public record Tecnico(
      Long id,
      String nombre,
      String apellido,
      String estado,
      long salidasAsignadas,
      long muestreos,
      long borradores,
      long pendientesRevision,
      long observados,
      long aprobados,
      long publicados) {}
}
