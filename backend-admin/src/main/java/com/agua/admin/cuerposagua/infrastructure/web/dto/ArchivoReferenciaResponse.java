package com.agua.admin.cuerposagua.infrastructure.web.dto;

import com.agua.admin.archivos.domain.model.Archivo;
import java.time.LocalDateTime;

public record ArchivoReferenciaResponse(
    Long id,
    String archivoExternoId,
    String nombreOriginal,
    String tipoMime,
    long tamano,
    String referenciaAlmacenamiento,
    LocalDateTime registradoEn) {
  public static ArchivoReferenciaResponse de(Archivo a) {
    return new ArchivoReferenciaResponse(
        a.id(),
        a.archivoExternoId(),
        a.nombreOriginal(),
        a.tipoMime(),
        a.tamano(),
        a.referenciaAlmacenamiento(),
        a.registradoEn());
  }
}
