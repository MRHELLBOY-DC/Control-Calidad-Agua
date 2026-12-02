package com.agua.admin.cuerposagua.infrastructure.web.dto;

import com.agua.admin.cuerposagua.application.usecase.DetalleCuerpoAgua;
import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CuerpoAguaResponse(
    Long id,
    String nombre,
    String descripcion,
    TipoCuerpoAgua tipo,
    BigDecimal latitud,
    BigDecimal longitud,
    Long comunidadId,
    List<ArchivoReferenciaResponse> archivos,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn) {
  public static CuerpoAguaResponse de(DetalleCuerpoAgua d) {
    var c = d.cuerpo();
    return new CuerpoAguaResponse(
        c.id(),
        c.nombre(),
        c.descripcion(),
        c.tipo(),
        c.coordenadas().latitud(),
        c.coordenadas().longitud(),
        c.comunidadId(),
        d.archivos().stream().map(ArchivoReferenciaResponse::de).toList(),
        c.creadoEn(),
        c.actualizadoEn());
  }
}
