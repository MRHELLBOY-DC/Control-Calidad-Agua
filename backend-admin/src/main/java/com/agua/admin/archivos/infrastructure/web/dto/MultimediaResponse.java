package com.agua.admin.archivos.infrastructure.web.dto;

import com.agua.admin.archivos.domain.model.Archivo;
import java.time.LocalDateTime;

public record MultimediaResponse(
    Long id,
    String archivoExternoId,
    String nombreOriginal,
    String tipoMime,
    long tamano,
    LocalDateTime registradoEn,
    boolean gestionado) {
  public static MultimediaResponse de(Archivo a) {
    return new MultimediaResponse(
        a.id(),
        a.archivoExternoId(),
        a.nombreOriginal(),
        a.tipoMime(),
        a.tamano(),
        a.registradoEn(),
        a.gestionado());
  }
}
