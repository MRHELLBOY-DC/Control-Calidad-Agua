package com.agua.admin.muestreos.infrastructure.web.dto;

import com.agua.admin.cuerposagua.infrastructure.web.dto.ArchivoReferenciaResponse;
import com.agua.admin.muestreos.application.usecase.DetalleMuestreo;
import com.agua.admin.muestreos.domain.model.*;
import com.agua.admin.muestreos.domain.valueobject.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MuestreoResponse(
    Long id,
    Long salidaCampoId,
    Long cuerpoAguaId,
    Long tecnicoId,
    LocalDateTime fechaMuestreo,
    String observaciones,
    EstadoMuestreo estado,
    Turbidez turbidez,
    Caudal caudal,
    List<ArchivoReferenciaResponse> archivos,
    List<Revision> historial,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn) {
  public record Turbidez(
      Long id, Long muestreoId, BigDecimal ntu, ClasificacionTurbidez clasificacion) {
    static Turbidez de(AnalisisTurbidez t) {
      return t == null ? null : new Turbidez(t.id(), t.muestreoId(), t.ntu(), t.clasificacion());
    }
  }

  public record Caudal(
      Long id,
      Long muestreoId,
      BigDecimal ancho,
      BigDecimal profundidadMedia,
      BigDecimal velocidadMedia,
      BigDecimal areaTransversal,
      BigDecimal caudal) {
    static Caudal de(AnalisisCaudal c) {
      return c == null
          ? null
          : new Caudal(
              c.id(),
              c.muestreoId(),
              c.ancho(),
              c.profundidadMedia(),
              c.velocidadMedia(),
              c.areaTransversal(),
              c.caudal());
    }
  }

  public record Revision(
      Long id,
      Long responsableId,
      EstadoMuestreo estadoAnterior,
      EstadoMuestreo estadoNuevo,
      String motivo,
      LocalDateTime fecha) {
    static Revision de(RevisionMuestreo r) {
      return new Revision(
          r.id(), r.responsableId(), r.estadoAnterior(), r.estadoNuevo(), r.motivo(), r.fecha());
    }
  }

  public static MuestreoResponse de(DetalleMuestreo d) {
    var m = d.muestreo();
    return new MuestreoResponse(
        m.id(),
        m.salidaCampoId(),
        m.cuerpoAguaId(),
        m.tecnicoId(),
        m.fechaHora(),
        m.observaciones(),
        m.estado(),
        Turbidez.de(d.turbidez()),
        Caudal.de(d.caudal()),
        d.archivos().stream().map(ArchivoReferenciaResponse::de).toList(),
        d.historial().stream().map(Revision::de).toList(),
        m.creadoEn(),
        m.actualizadoEn());
  }
}
